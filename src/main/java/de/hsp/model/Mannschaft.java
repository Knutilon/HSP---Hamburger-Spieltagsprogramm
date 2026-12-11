/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Eine Mannschaft eines Spieltags mit Mannschaftsmeldung, Einzel- und Doppelaufstellung. */
public final class Mannschaft {
    public String name = "";
    public final List<Spieler> meldung = new ArrayList<>();
    /** Doppel in der Reihenfolge der Eingabe: je Eintrag zwei Spieler-IDs, -1 = frei. */
    public final List<int[]> doppel = new ArrayList<>();
    /** Freie Reihenfolge (Corbillon/Swaythling): Spieler-IDs in gewünschter Reihenfolge. */
    public final List<Integer> freieFolge = new ArrayList<>();
    /** Doppelaufstellung verdeckt abgegeben. */
    public boolean doppelAbgegeben;
    private int naechsteId = 1;

    public Spieler neuerSpieler(String name, String rang, boolean ersatz) {
        Spieler s = new Spieler(naechsteId++, name, rang, ersatz);
        meldung.add(s);
        return s;
    }

    void merkeId(int id) {
        naechsteId = Math.max(naechsteId, id + 1);
    }

    public Spieler spieler(int id) {
        for (Spieler s : meldung) if (s.id == id) return s;
        return null;
    }

    /** Meldungsreihenfolge: Stammspieler nach Rang, Ersatzspieler dahinter (WO 4.1). */
    public static final Comparator<Spieler> MELDUNG = Comparator.<Spieler>comparingInt(s -> s.ersatz ? 1 : 0)
            .thenComparing((a, b) -> Spieler.vergleicheRang(a.rang, b.rang));

    /** Einzelaufstellung: aufgestellte Spieler in Meldungsreihenfolge (bzw. frei gewählter Folge), höchstens max Plätze. */
    public List<Spieler> einzel(Spielsystem sys, boolean heim) {
        List<Spieler> l = new ArrayList<>();
        for (Spieler s : meldung) if (s.aufgestellt && s.name != null && !s.name.isBlank()) l.add(s);
        if (sys.freieReihenfolge()) {
            l.sort(Comparator.comparingInt(s -> {
                int i = freieFolge.indexOf(s.id);
                return i < 0 ? 1000 + meldung.indexOf(s) : i;
            }));
        } else {
            l.sort(MELDUNG);
        }
        int max = sys.spieler(heim);
        return l.size() > max ? new ArrayList<>(l.subList(0, max)) : l;
    }

    /** Position (1-basiert) eines Spielers in der Einzelaufstellung, 0 = nicht aufgestellt. */
    public int position(Spielsystem sys, boolean heim, int id) {
        List<Spieler> e = einzel(sys, heim);
        for (int i = 0; i < e.size(); i++) if (e.get(i).id == id) return i + 1;
        return 0;
    }

    public Spieler aufPosition(Spielsystem sys, boolean heim, int pos) {
        List<Spieler> e = einzel(sys, heim);
        return pos >= 1 && pos <= e.size() ? e.get(pos - 1) : null;
    }

    static boolean vollstaendig(int[] d) {
        return d != null && d[0] > 0 && d[1] > 0 && d[0] != d[1];
    }

    /** Platzziffer eines Doppels (Summe der Plätze laut Einzelaufstellung), 0 wenn unvollständig. */
    public int platzziffer(Spielsystem sys, boolean heim, int[] d) {
        if (!vollstaendig(d)) return 0;
        int a = position(sys, heim, d[0]);
        int b = position(sys, heim, d[1]);
        return a > 0 && b > 0 ? a + b : 0;
    }

    /**
     * Doppel in Spielreihenfolge (WO 5): vollständige Doppel rücken nach vorn (zu wenige Doppel → die hinteren Plätze bleiben frei);
     * im Sechser-Paarkreuz bleibt Doppel 1 wie gewählt, Doppel 2 und 3 werden nach Platzziffer geordnet
     * (gleiche Platzziffer: das Doppel mit dem höchsteingestuften Spieler auf Platz 2).
     */
    public List<int[]> doppelInFolge(Spielsystem sys, boolean heim) {
        int n = sys.anzahlDoppel();
        List<int[]> voll = new ArrayList<>();
        for (int[] d : doppel) if (vollstaendig(d)) voll.add(d);
        if (sys.platzziffer() && voll.size() > 2) {
            List<int[]> rest = new ArrayList<>(voll.subList(1, voll.size()));
            rest.sort(Comparator.<int[]>comparingInt(d -> platzziffer(sys, heim, d))
                    .thenComparingInt(d -> Math.min(pos0(sys, heim, d[0]), pos0(sys, heim, d[1]))));
            voll = new ArrayList<>(List.of(voll.get(0)));
            voll.addAll(rest);
        }
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < n; i++) out.add(i < voll.size() ? voll.get(i) : null);
        return out;
    }

    private int pos0(Spielsystem sys, boolean heim, int id) {
        int p = position(sys, heim, id);
        return p == 0 ? 99 : p;
    }

    public String doppelName(int[] d) {
        if (!vollstaendig(d)) return "";
        Spieler a = spieler(d[0]);
        Spieler b = spieler(d[1]);
        return (a == null ? "?" : a.kurz()) + " / " + (b == null ? "?" : b.kurz());
    }
}
