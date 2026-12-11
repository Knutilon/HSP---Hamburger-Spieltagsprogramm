/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.web;

import de.hsp.model.Json;
import de.hsp.model.Spieltag;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Überträgt Änderungen im Hintergrund: je Spieltag nur den neuesten Stand (jeder Punkt geht sofort raus,
 * aufgestaute Stände werden zusammengefasst). Löschungen werden gemerkt und nachgeholt, bis der Server sie bestätigt.
 */
public final class LiveSync {
    /** Zugangsdaten: Adresse, Schlüssel, Ausrichter. */
    public record Zugang(String adresse, String schluessel, String ausrichter) {
        boolean gueltig() {
            return adresse != null && !adresse.isBlank() && schluessel != null && !schluessel.isBlank();
        }
    }

    private final LiveServer server = new LiveServer();
    private final ExecutorService arbeiter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "HSP-Live");
        t.setDaemon(true);
        return t;
    });
    private final Map<String, String> wartend = new LinkedHashMap<>();
    private final Set<String> loeschen = new LinkedHashSet<>();
    private final Supplier<Zugang> zugang;
    private final Consumer<String> meldung;
    private final Consumer<Set<String>> loeschenGeaendert;
    private boolean laeuft;

    public LiveSync(Supplier<Zugang> zugang, Set<String> offeneLoeschungen, Consumer<String> meldung, Consumer<Set<String>> loeschenGeaendert) {
        this.zugang = zugang;
        this.meldung = meldung;
        this.loeschenGeaendert = loeschenGeaendert;
        loeschen.addAll(offeneLoeschungen);
    }

    public LiveServer server() {
        return server;
    }

    /** Aktuellen Stand vormerken (Aufruf im Oberflächen-Thread; der Stand wird sofort als Text festgehalten). */
    public void sende(Spieltag t, String ausrichter) {
        if (!t.live) return;
        String json = Json.schreibe(LiveServer.stand(t, ausrichter));
        synchronized (this) {
            wartend.put(t.id, json);
        }
        anstossen();
    }

    public void loesche(String id) {
        synchronized (this) {
            wartend.remove(id);
            loeschen.add(id);
        }
        loeschenGeaendert.accept(offeneLoeschungen());
        anstossen();
    }

    public synchronized Set<String> offeneLoeschungen() {
        return new LinkedHashSet<>(loeschen);
    }

    public void anstossen() {
        synchronized (this) {
            if (laeuft) return;
            laeuft = true;
        }
        arbeiter.submit(this::arbeite);
    }

    private void arbeite() {
        while (true) {
            String id;
            String json = null;
            boolean del;
            synchronized (this) {
                if (!loeschen.isEmpty()) {
                    id = loeschen.iterator().next();
                    del = true;
                } else if (!wartend.isEmpty()) {
                    id = wartend.keySet().iterator().next();
                    json = wartend.remove(id);
                    del = false;
                } else {
                    laeuft = false;
                    return;
                }
            }
            Zugang z = zugang.get();
            if (z == null || !z.gueltig()) {
                synchronized (this) {
                    laeuft = false;
                }
                meldung.accept("Live-Übertragung: Adresse und Ausrichter-Schlüssel im Reiter „Webserver“ eintragen.");
                return;
            }
            LiveServer.Antwort a = del ? server.loesche(z.adresse(), z.schluessel(), id) : server.sendeRoh(z.adresse(), z.schluessel(), z.ausrichter(), id, json);
            if (a.ok()) {
                if (del) {
                    synchronized (this) {
                        loeschen.remove(id);
                    }
                    loeschenGeaendert.accept(offeneLoeschungen());
                    meldung.accept("Spieltag auf dem Live-Server gelöscht.");
                } else {
                    meldung.accept("Live-Stand übertragen um " + java.time.LocalTime.now().withNano(0) + " Uhr.");
                }
            } else {
                if (!del) {
                    synchronized (this) {
                        wartend.putIfAbsent(id, json);
                    }
                }
                meldung.accept("Live-Übertragung: " + a.meldung() + " Neuer Versuch bei der nächsten Änderung.");
                synchronized (this) {
                    laeuft = false;
                }
                return;
            }
        }
    }
}
