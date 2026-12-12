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
import java.util.List;

/** Ein Spiel der Spielfolge mit Satzergebnissen und (bei „Punkt für Punkt“) dem laufenden Satz. */
public final class Spiel {
    public final int nr;
    public final Spielsystem.Paarung paarung;
    /** Abgeschlossene Sätze, je {Punkte Heim, Punkte Gast}. */
    public final List<int[]> saetze = new ArrayList<>();
    /** Laufender Satz bei Punkt-für-Punkt-Erfassung (null = keiner). */
    public int[] laufend;
    /** Gespielte Punkte des laufenden Satzes ('A' oder 'B'), für „Letzten Punkt zurück“ und den Aufschlag. */
    public final StringBuilder punkte = new StringBuilder();
    /** Erster Aufschlag im laufenden Satz: 'A', 'B' oder 0 (noch nicht gewählt). */
    public char ersterAufschlag;
    /** Auszeit genommen: Satznummer (1-basiert) oder 0. */
    public int auszeitA;
    public int auszeitB;
    /** 0.3.0 (#10): Zeitpunkt der Auszeit (Millisekunden seit 1970), 0 = keine. */
    public long auszeitSeitA;
    public long auszeitSeitB;
    /** Am Tisch begonnen, aber noch kein Ergebnis („läuft“). */
    public boolean begonnen;
    public String tisch = "";
    /** Kampflos gewonnen von 'A' oder 'B' (Nichtantreten); 0 = nein. */
    public char kampflos;

    public Spiel(int nr, Spielsystem.Paarung p) {
        this.nr = nr;
        this.paarung = p;
    }

    public static boolean satzFertig(int a, int b) {
        return (a >= 11 || b >= 11) && Math.abs(a - b) >= 2;
    }

    public int saetzeA() {
        return (int) saetze.stream().filter(s -> s[0] > s[1]).count();
    }

    public int saetzeB() {
        return (int) saetze.stream().filter(s -> s[1] > s[0]).count();
    }

    /** Sieger nach Sätzen ('A'/'B') oder 0. Kampflos zählt 3:0. */
    public char siegerNachSaetzen() {
        if (kampflos != 0) return kampflos;
        if (saetzeA() >= 3) return 'A';
        if (saetzeB() >= 3) return 'B';
        return 0;
    }

    public boolean live() {
        return laufend != null;
    }

    /** Ein Punkt für 'A' oder 'B'; beendet den Satz bei 11 mit 2 Punkten Vorsprung. */
    public void punkt(char seite) {
        if (siegerNachSaetzen() != 0) return;
        if (laufend == null) laufend = new int[2];
        begonnen = true;
        if (seite == 'A') laufend[0]++; else laufend[1]++;
        punkte.append(seite);
        if (satzFertig(laufend[0], laufend[1])) {
            saetze.add(laufend);
            char naechster = ersterAufschlag == 'A' ? 'B' : ersterAufschlag == 'B' ? 'A' : 0;
            laufend = siegerNachSaetzen() != 0 ? null : new int[2];
            punkte.setLength(0);
            ersterAufschlag = naechster;
        }
    }

    public void punktZurueck() {
        if (laufend != null && punkte.length() > 0) {
            char s = punkte.charAt(punkte.length() - 1);
            punkte.setLength(punkte.length() - 1);
            if (s == 'A') laufend[0]--; else laufend[1]--;
        } else if (!saetze.isEmpty() && (laufend == null || (laufend[0] == 0 && laufend[1] == 0))) {
            int[] letzter = saetze.remove(saetze.size() - 1);
            char s = letzter[0] > letzter[1] ? 'A' : 'B';
            if (s == 'A') letzter[0]--; else letzter[1]--;
            laufend = letzter;
            // Punktfolge des Satzes ist nicht mehr bekannt: Aufschlag ab hier nach Punktstand berechnen
            punkte.setLength(0);
            for (int i = 0; i < letzter[0] + letzter[1]; i++) punkte.append('?');
            ersterAufschlag = ersterAufschlag == 'A' ? 'B' : ersterAufschlag == 'B' ? 'A' : 0;
        }
    }

    /** Wer schlägt im laufenden Satz auf ('A'/'B'), 0 wenn der erste Aufschlag nicht gewählt ist. */
    public char aufschlag() {
        if (laufend == null || ersterAufschlag == 0) return 0;
        int n = laufend[0] + laufend[1];
        int wechsel = n < 20 ? n / 2 : 10 + (n - 20);
        return wechsel % 2 == 0 ? ersterAufschlag : (ersterAufschlag == 'A' ? 'B' : 'A');
    }

    public void zuruecksetzen() {
        saetze.clear();
        laufend = null;
        punkte.setLength(0);
        ersterAufschlag = 0;
        auszeitA = auszeitB = 0;
        auszeitSeitA = auszeitSeitB = 0;
        begonnen = false;
        kampflos = 0;
    }

    /** 0.3.0 (#10): Auszeit nehmen (eine je Seite und Spiel). */
    public void auszeit(char seite, long jetzt) {
        int satz = saetze.size() + 1;
        if (seite == 'A' && auszeitA == 0) {
            auszeitA = satz;
            auszeitSeitA = jetzt;
        } else if (seite == 'B' && auszeitB == 0) {
            auszeitB = satz;
            auszeitSeitB = jetzt;
        }
    }

    /** 0.3.0 (#10): Restsekunden der laufenden Auszeit dieser Seite (0 = keine läuft). */
    public int auszeitRest(char seite, long jetzt) {
        long seit = seite == 'A' ? auszeitSeitA : auszeitSeitB;
        if (seit == 0) return 0;
        long rest = 60 - (jetzt - seit) / 1000;
        return rest > 0 && rest <= 60 ? (int) rest : 0;
    }

    public boolean hatErgebnis() {
        return !saetze.isEmpty() || laufend != null || kampflos != 0 || begonnen;
    }

    /** Satzergebnisse als Text, z. B. "11:7, 9:11, 11:5". */
    public String saetzeText() {
        StringBuilder b = new StringBuilder();
        for (int[] s : saetze) {
            if (b.length() > 0) b.append(", ");
            b.append(s[0]).append(':').append(s[1]);
        }
        return b.toString();
    }

    /**
     * Liest einen Satz: "11:7", "7" (Heim gewinnt 11:7) oder "-7" (Gast gewinnt 7:11), bei Verlängerung entsprechend 12:10 usw.
     * Liefert null bei leerer oder ungültiger Eingabe.
     */
    public static int[] leseSatz(String t) {
        if (t == null) return null;
        t = t.trim().replace(" ", "");
        if (t.isEmpty()) return null;
        try {
            int[] s;
            if (t.contains(":")) {
                String[] p = t.split(":");
                if (p.length != 2) return null;
                s = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1])};
            } else {
                boolean gast = t.startsWith("-");
                int v = Math.abs(Integer.parseInt(t));
                int w = Math.max(11, v + 2);
                s = gast ? new int[] {v, w} : new int[] {w, v};
            }
            return s[0] >= 0 && s[1] >= 0 && satzFertig(s[0], s[1])
                    && (Math.max(s[0], s[1]) == 11 || Math.abs(s[0] - s[1]) == 2) ? s : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
