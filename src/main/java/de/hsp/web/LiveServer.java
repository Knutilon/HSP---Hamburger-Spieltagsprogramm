/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.web;

import de.hsp.HspApp;
import de.hsp.model.Json;
import de.hsp.model.Mannschaft;
import de.hsp.model.Spiel;
import de.hsp.model.Spieler;
import de.hsp.model.Spieltag;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Überträgt Spieltage an den HTS-Live-Server (Seite „Mannschaftsspieltag“, HTS-Issue #223).
 * <ul>
 *   <li>{@code PUT <Adresse>/api/spieltage/<ID>} – Stand als JSON (nur Nachnamen, keine Mannschaftsmeldung)</li>
 *   <li>{@code DELETE <Adresse>/api/spieltage/<ID>} – Spieltag löschen</li>
 *   <li>{@code GET <Adresse>/api/status} – Verbindung testen</li>
 * </ul>
 * Es gibt bewusst keine Listen-Abfrage: ein Spieltag ist nur über seinen Direktlink {@code <Adresse>/spieltag/<ID>} erreichbar.
 */
public final class LiveServer {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static String normalisiere(String adresse) {
        String a = adresse == null ? "" : adresse.strip();
        while (a.endsWith("/")) a = a.substring(0, a.length() - 1);
        if (!a.isEmpty() && !a.contains("://")) a = "https://" + a;
        return a;
    }

    public static String link(String adresse, Spieltag t) {
        return normalisiere(adresse) + "/spieltag/" + t.id;
    }

    /** Ergebnis einer Anfrage: Erfolg und Meldung für den Nutzer. */
    public record Antwort(boolean ok, String meldung) { }

    public Antwort teste(String adresse, String schluessel) {
        try {
            HttpRequest r = HttpRequest.newBuilder(URI.create(normalisiere(adresse) + "/api/status")).timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + (schluessel == null ? "" : schluessel.strip())).GET().build();
            int c = http.send(r, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (c / 100 == 2) return new Antwort(true, "Verbindung in Ordnung.");
            if (c == 401 || c == 403) return new Antwort(false, "Der Server hat den Ausrichter-Schlüssel abgelehnt.");
            return new Antwort(false, "Der Server antwortet mit Fehler " + c + ".");
        } catch (IOException | IllegalArgumentException e) {
            return new Antwort(false, "Server nicht erreichbar: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Antwort(false, "Abgebrochen.");
        }
    }

    public Antwort sende(String adresse, String schluessel, String ausrichter, Spieltag t) {
        return sendeRoh(adresse, schluessel, ausrichter, t.id, Json.schreibe(stand(t, ausrichter)));
    }

    public Antwort sendeRoh(String adresse, String schluessel, String ausrichter, String id, String json) {
        return anfrage("PUT", adresse, schluessel, ausrichter, id, json);
    }

    public Antwort loesche(String adresse, String schluessel, String id) {
        Antwort a = anfrage("DELETE", adresse, schluessel, null, id, null);
        // schon gelöscht oder nie hochgeladen gilt als erledigt
        return a.ok() || a.meldung().contains("404") ? new Antwort(true, "gelöscht") : a;
    }

    private Antwort anfrage(String methode, String adresse, String schluessel, String ausrichter, String id, String body) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(normalisiere(adresse) + "/api/spieltage/" + id))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + (schluessel == null ? "" : schluessel.strip()))
                    .header("X-HSP-Version", HspApp.VERSION);
            if (ausrichter != null && !ausrichter.isBlank()) b.header("X-HTS-Ausrichter", ascii(ausrichter));
            if (body != null) {
                b.header("Content-Type", "application/json; charset=utf-8")
                        .method(methode, HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
            } else {
                b.method(methode, HttpRequest.BodyPublishers.noBody());
            }
            int c = http.send(b.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
            if (c / 100 == 2) return new Antwort(true, "übertragen");
            if (c == 401 || c == 403) return new Antwort(false, "Ausrichter-Schlüssel abgelehnt (" + c + ").");
            if (c == 404 && body != null) {
                return new Antwort(false, "Der Live-Server kennt Mannschaftsspieltage noch nicht (404) – bitte den Server aktualisieren.");
            }
            return new Antwort(false, "Fehler " + c + " vom Server.");
        } catch (IOException | IllegalArgumentException e) {
            return new Antwort(false, "Server nicht erreichbar: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Antwort(false, "Abgebrochen.");
        }
    }

    /** Kopfzeilen dürfen nur ASCII enthalten: Umlaute als %XX (UTF-8) kodieren. */
    static String ascii(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", " ");
    }

    /** Was die Live-Seite zeigt: Kopf, Stand, Aufstellung (nur Nachnamen) und Spielfolge. */
    public static Map<String, Object> stand(Spieltag t, String ausrichter) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("format", 1);
        m.put("id", t.id);
        m.put("ausrichter", ausrichter == null ? "" : ausrichter);
        m.put("liga", t.liga);
        m.put("spieltag", t.spieltagNr);
        m.put("datum", t.datum == null ? "" : t.datum.toString());
        m.put("uhrzeit", t.uhrzeit);
        m.put("spielort", t.spielort);
        m.put("system", t.system().anzeige());
        m.put("heim", t.heim.name);
        m.put("gast", t.gast.name);
        int[] p = t.punkte();
        int[] s = t.saetze();
        int[] b = t.baelle();
        m.put("punkte", List.of(p[0], p[1]));
        m.put("saetze", List.of(s[0], s[1]));
        m.put("baelle", List.of(b[0], b[1]));
        m.put("zustand", t.zustand());
        m.put("beendet", t.beendet());
        m.put("aufstellungHeim", aufstellung(t, true));
        m.put("aufstellungGast", aufstellung(t, false));
        List<Object> sp = new ArrayList<>();
        for (Spiel x : t.spiele) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("nr", x.nr);
            e.put("paarung", x.paarung.code());
            boolean verdeckt = x.paarung.doppel() && !t.doppelAufgedeckt;
            e.put("heim", verdeckt ? "" : t.name(x, true));
            e.put("gast", verdeckt ? "" : t.name(x, false));
            e.put("saetze", x.saetzeText());
            List<Object> sl = new ArrayList<>();                                   // 0.3.0 (#5): Sätze als Liste
            for (int[] st : x.saetze) sl.add(List.of(st[0], st[1]));
            e.put("satzliste", sl);
            if (x.auszeitA != 0) {                                                 // 0.3.0 (#10): Auszeiten
                e.put("auszeitA", x.auszeitA);
                e.put("auszeitSeitA", java.time.Instant.ofEpochMilli(x.auszeitSeitA).toString());
            }
            if (x.auszeitB != 0) {
                e.put("auszeitB", x.auszeitB);
                e.put("auszeitSeitB", java.time.Instant.ofEpochMilli(x.auszeitSeitB).toString());
            }
            char w = t.sieger(x);
            e.put("ergebnis", w == 0 ? "" : t.kampflosGewertet(x) ? (w == 'A' ? "3:0" : "0:3") : x.saetzeA() + ":" + x.saetzeB());
            e.put("kampflos", w != 0 && t.kampflosGewertet(x));
            e.put("sieger", w == 0 ? "" : String.valueOf(w));
            String z = t.nichtAusgetragen(x) ? "nicht ausgetragen" : w != 0 ? "fertig" : x.live() ? "live" : x.begonnen ? "läuft" : "offen";
            e.put("zustand", z);
            if (x.live()) {
                e.put("punkt", x.laufend[0] + ":" + x.laufend[1]);
                e.put("satz", x.saetze.size() + 1);
                e.put("aufschlag", x.aufschlag() == 0 ? "" : String.valueOf(x.aufschlag()));
            }
            e.put("tisch", x.tisch);
            sp.add(e);
        }
        m.put("spiele", sp);
        return m;
    }

    private static Map<String, Object> aufstellung(Spieltag t, boolean heim) {
        Mannschaft ma = t.mannschaft(heim);
        Map<String, Object> m = new LinkedHashMap<>();
        List<Object> e = new ArrayList<>();
        List<Spieler> l = ma.einzel(t.system(), heim);
        for (int i = 0; i < t.system().spieler(heim); i++) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("pos", (heim ? "A" : "B") + (i + 1));
            x.put("name", i < l.size() ? l.get(i).kurz() : "");
            x.put("ersatz", i < l.size() && l.get(i).ersatz);
            e.add(x);
        }
        m.put("einzel", e);
        List<Object> d = new ArrayList<>();
        if (t.doppelAufgedeckt) {
            List<int[]> f = ma.doppelInFolge(t.system(), heim);
            for (int i = 0; i < f.size(); i++) {
                d.add(Map.of("pos", "D" + (i + 1), "name", f.get(i) == null ? "" : ma.doppelName(f.get(i))));
            }
        }
        m.put("doppel", d);
        return m;
    }
}
