/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Ein Mannschaftsspieltag (Begegnung Heim gegen Gast). */
public final class Spieltag {
    public String id = UUID.randomUUID().toString();
    public String liga = "";
    public String spieltagNr = "";
    public LocalDate datum = LocalDate.now();
    public String uhrzeit = "14:00";
    public String spielort = "";
    public String spielnummer = "";
    private Spielsystem system = Spielsystem.SECHSER_PAARKREUZ;
    public final Mannschaft heim = new Mannschaft();
    public final Mannschaft gast = new Mannschaft();
    public final List<Spiel> spiele = new ArrayList<>();
    /** „Spieltag starten“ gedrückt. */
    public boolean gestartet;
    /** Beide Doppelaufstellungen aufgedeckt. */
    public boolean doppelAufgedeckt;
    public String bemerkung = "";
    /** Auf den Live-Server übertragen. */
    public boolean live;

    public Spieltag() {
        erzeugeSpiele();
    }

    public Spielsystem system() {
        return system;
    }

    /** Wechselt das Spielsystem; nur möglich, solange kein Spiel ein Ergebnis hat. */
    public boolean setzeSystem(Spielsystem s) {
        if (s == system) return true;
        if (spiele.stream().anyMatch(Spiel::hatErgebnis)) return false;
        system = s;
        erzeugeSpiele();
        return true;
    }

    void setzeSystemRoh(Spielsystem s) {
        system = s;
        erzeugeSpiele();
    }

    private void erzeugeSpiele() {
        spiele.clear();
        int i = 1;
        for (Spielsystem.Paarung p : system.folge()) spiele.add(new Spiel(i++, p));
    }

    public Mannschaft mannschaft(boolean heimSeite) {
        return heimSeite ? heim : gast;
    }

    // ---------- Namen in der Spielfolge ----------

    public String name(Spiel s, boolean heimSeite) {
        Mannschaft m = mannschaft(heimSeite);
        int pos = heimSeite ? s.paarung.posA() : s.paarung.posB();
        if (s.paarung.doppel()) {
            int[] d = m.doppelInFolge(system, heimSeite).get(pos - 1);
            return d == null ? "" : m.doppelName(d);
        }
        Spieler sp = m.aufPosition(system, heimSeite, pos);
        return sp == null ? "" : sp.kurz();
    }

    /** Die Seite ist nicht besetzt (Platz frei bzw. Doppel fehlt). */
    public boolean frei(Spiel s, boolean heimSeite) {
        return name(s, heimSeite).isEmpty();
    }

    /**
     * 0.2.0 (#3): Ein Spiel ist aufgerufen, wenn alle Spiele davor begonnen haben bzw. entschieden sind. Erst dann wird
     * eine unbesetzte Seite kampflos gewertet (nicht schon beim Start).
     */
    public boolean aufgerufen(Spiel s) {
        boolean ok = true;
        for (Spiel g : spiele) {
            if (g == s) return ok;
            boolean erledigt = g.hatErgebnis() || (ok && gestartet && frei(g, true) != frei(g, false));
            ok = ok && erledigt;
            if (!ok) return false;
        }
        return ok;
    }

    /** Sieger eines Spiels: nach Sätzen, kampflos oder – bei einer unbesetzten Seite, sobald das Spiel aufgerufen ist – für den Gegner. */
    public char sieger(Spiel s) {
        char k = s.siegerNachSaetzen();
        if (k != 0) return k;
        if (!gestartet || !aufgerufen(s)) return 0;
        boolean fa = frei(s, true);
        boolean fb = frei(s, false);
        if (fa && !fb) return 'B';
        if (fb && !fa) return 'A';
        return 0;
    }

    public boolean kampflosGewertet(Spiel s) {
        return s.kampflos != 0 || (s.siegerNachSaetzen() == 0 && sieger(s) != 0);
    }

    // ---------- Stand ----------

    /** Punkte {Heim, Gast} der gewerteten Spiele bis zum Spielende. */
    public int[] punkte() {
        int a = 0;
        int b = 0;
        for (Spiel s : gewertet()) {
            char w = sieger(s);
            if (w == 'A') a++; else if (w == 'B') b++;
        }
        return new int[] {a, b};
    }

    /** Spiele bis einschließlich des Spiels, mit dem der Siegpunkt erreicht wurde. */
    public List<Spiel> gewertet() {
        List<Spiel> l = new ArrayList<>();
        int a = 0;
        int b = 0;
        int sieg = system.siegpunkte();
        for (Spiel s : spiele) {
            if (sieg > 0 && (a >= sieg || b >= sieg)) break;
            l.add(s);
            char w = sieger(s);
            if (w == 'A') a++; else if (w == 'B') b++;
        }
        return l;
    }

    /** Spiele, die nach dem Spielende nicht mehr ausgetragen werden. */
    public boolean nichtAusgetragen(Spiel s) {
        return !gewertet().contains(s);
    }

    public int[] saetze() {
        int a = 0;
        int b = 0;
        for (Spiel s : gewertet()) {
            if (kampflosGewertet(s)) {
                if (sieger(s) == 'A') a += 3; else b += 3;
            } else {
                a += s.saetzeA();
                b += s.saetzeB();
            }
        }
        return new int[] {a, b};
    }

    public int[] baelle() {
        int a = 0;
        int b = 0;
        for (Spiel s : gewertet()) {
            if (kampflosGewertet(s)) continue;
            for (int[] x : s.saetze) {
                a += x[0];
                b += x[1];
            }
        }
        return new int[] {a, b};
    }

    public boolean beendet() {
        int[] p = punkte();
        int sieg = system.siegpunkte();
        if (sieg > 0 && (p[0] >= sieg || p[1] >= sieg)) return true;
        return spiele.stream().allMatch(s -> sieger(s) != 0);
    }

    /** "beendet · Heim gewinnt 9 : 5", "beendet · unentschieden 8 : 8", "läuft" oder "geplant". */
    public String zustand() {
        int[] p = punkte();
        if (beendet()) {
            if (p[0] == p[1]) return "beendet · unentschieden " + p[0] + " : " + p[1];
            return "beendet · " + (p[0] > p[1] ? heim.name : gast.name) + " gewinnt " + p[0] + " : " + p[1];
        }
        if (gestartet || spiele.stream().anyMatch(Spiel::hatErgebnis)) return "läuft · " + p[0] + " : " + p[1];
        return "geplant";
    }

    /** 0.2.0 (#4): Sobald ein Doppel begonnen hat, sind beide Doppelaufstellungen aufgedeckt. Liefert true, wenn gerade aufgedeckt. */
    public boolean aufdeckenFallsNoetig() {
        if (doppelAufgedeckt || !doppelGesperrt()) return false;
        doppelAufgedeckt = true;
        return true;
    }

    // ---------- Sperren (WO 4.2 und 5.3) ----------

    /** Einzelaufstellung gesperrt, sobald das erste Einzel begonnen hat. */
    public boolean einzelGesperrt() {
        return spiele.stream().anyMatch(s -> !s.paarung.doppel() && s.hatErgebnis());
    }

    /** Doppelaufstellung gesperrt, sobald das erste Doppel begonnen hat. */
    public boolean doppelGesperrt() {
        return spiele.stream().anyMatch(s -> s.paarung.doppel() && s.hatErgebnis());
    }

    /** Ein freier Platz darf noch besetzt werden, solange kein Spiel dieser Position begonnen hat. */
    public boolean positionNachbesetzbar(boolean heimSeite, int pos) {
        for (Spiel s : spiele) {
            if (s.paarung.doppel()) continue;
            int p = heimSeite ? s.paarung.posA() : s.paarung.posB();
            if (p == pos && (s.hatErgebnis() || (gestartet && sieger(s) != 0 && s.siegerNachSaetzen() == 0 && gewertetVorher(s)))) {
                return false;
            }
        }
        return true;
    }

    private boolean gewertetVorher(Spiel s) {
        // Ein kampflos gewertetes Spiel gilt als aufgerufen, wenn ein späteres Spiel schon begonnen hat.
        for (Spiel t : spiele) if (t.nr > s.nr && t.hatErgebnis()) return true;
        return false;
    }

    // ---------- Regelprüfung ----------

    public record Pruefung(boolean ok, String text) { }

    public List<Pruefung> pruefe() {
        List<Pruefung> l = new ArrayList<>();
        Spielsystem sys = system;
        if (sys.freieReihenfolge()) {
            l.add(new Pruefung(true, "Einzelreihenfolge frei wählbar (" + sys.anzeige() + ")."));
        } else {
            l.add(new Pruefung(true, "Einzel in der Reihenfolge der Mannschaftsmeldung; Ersatzspieler stehen hinten (HSP sortiert selbst)."));
        }
        for (boolean h : new boolean[] {true, false}) {
            Mannschaft m = mannschaft(h);
            String n = m.name.isBlank() ? (h ? "Heim" : "Gast") : m.name;
            int anz = m.einzel(sys, h).size();
            if (anz < sys.mindeststaerke()) {
                l.add(new Pruefung(false, n + ": nur " + anz + " Spieler aufgestellt – Mindeststärke " + sys.mindeststaerke() + "."));
            } else if (anz < sys.spieler(h)) {
                l.add(new Pruefung(true, n + ": " + (sys.spieler(h) - anz) + " Platz/Plätze frei, Mindeststärke (" + sys.mindeststaerke()
                        + ") erreicht; frei bleibende Plätze sind nachbesetzbar, bis ein Spiel dieser Position begonnen hat."));
            }
            long zuViel = m.meldung.stream().filter(s -> s.aufgestellt && !s.name.isBlank()).count() - sys.spieler(h);
            if (zuViel > 0) {
                l.add(new Pruefung(false, n + ": " + zuViel + " Spieler mehr aufgestellt als Plätze – die letzten in Meldungsreihenfolge spielen nicht."));
            }
            for (Spieler s : m.einzel(sys, h)) {
                if (!s.anwesend) {
                    l.add(new Pruefung(false, n + ": " + s.kurz() + " ist noch nicht anwesend. Spielt er gar nicht mit, gilt die Aufstellung als falsch (WO 4.1)."));
                }
            }
            // Doppel
            List<Integer> ids = new ArrayList<>();
            boolean doppelt = false;
            for (int[] d : m.doppel) {
                if (!Mannschaft.vollstaendig(d)) continue;
                for (int id : d) {
                    if (ids.contains(id)) doppelt = true;
                    ids.add(id);
                }
            }
            if (doppelt) l.add(new Pruefung(false, n + ": ein Spieler steht in zwei Doppeln (WO 5.5)."));
            for (int i : m.halbeDoppel(sys.anzahlDoppel())) {
                l.add(new Pruefung(false, n + ": Doppel " + (i + 1) + " – Partner fehlt."));
            }
            long voll = m.vollstaendigeDoppel();
            if (m.doppelFehlen(sys, h) && m.halbeDoppel(sys.anzahlDoppel()).isEmpty()) {
                l.add(new Pruefung(false, n + ": nur " + voll + " von " + m.moeglicheDoppel(sys, h) + " möglichen Doppeln eingetragen – "
                        + "fehlende Doppel werden kampflos gewertet. Beim Start fragt HSP nach, ob das so gewollt ist."));
            } else if (voll < sys.anzahlDoppel()) {
                l.add(new Pruefung(voll > 0, n + ": " + voll + " von " + sys.anzahlDoppel() + " Doppeln – "
                        + (voll == 0 ? "noch keine Doppelaufstellung." : "die Doppel stehen auf den Plätzen 1"
                        + (voll > 1 ? " bis " + voll : "") + ", die übrigen bleiben frei (WO 5.4).")));
            }
            if (sys.platzziffer() && voll >= 3) {
                StringBuilder b = new StringBuilder();
                List<int[]> f = m.doppelInFolge(sys, h);
                for (int i = 0; i < f.size(); i++) {
                    if (f.get(i) == null) continue;
                    if (b.length() > 0) b.append(", ");
                    b.append("D").append(i + 1).append(" PZ ").append(m.platzziffer(sys, h, f.get(i)));
                }
                l.add(new Pruefung(true, n + ": Doppel 2 und 3 nach Platzziffer geordnet (" + b + ")."));
            }
            for (int[] d : m.doppel) {
                if (!Mannschaft.vollstaendig(d)) continue;
                for (int id : d) {
                    Spieler s = m.spieler(id);
                    if (s != null && !sys.freieReihenfolge() && m.position(sys, h, id) == 0 && sys.platzziffer()) {
                        l.add(new Pruefung(false, n + ": " + s.kurz() + " steht im Doppel, aber nicht in der Einzelaufstellung (Platzziffer fehlt)."));
                    }
                }
            }
        }
        if (!doppelAufgedeckt) {
            l.add(new Pruefung(true, "Doppelaufstellungen werden verdeckt abgegeben und mit „Beide aufdecken“ gleichzeitig gezeigt."));
        }
        l.add(new Pruefung(true, "Einzelaufstellung änderbar bis zum ersten Einzel, Doppel bis zum ersten Doppel – danach gesperrt."));
        return l;
    }
}
