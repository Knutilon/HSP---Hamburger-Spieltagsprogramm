/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.model;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ModellTest {

    static Spieltag sechser() {
        Spieltag t = new Spieltag();
        t.heim.name = "TSV Elbinsel II";
        t.gast.name = "SC Fleetenkamp";
        String[] h = {"Hansen, Ole", "Brandt, Jonas", "Claussen, Finn", "Petersen, Lukas", "Dierks, Emil", "Engels, Lasse"};
        for (int i = 0; i < h.length; i++) t.heim.neuerSpieler(h[i], "1." + (i + 1), false);
        t.heim.neuerSpieler("Wulf, Henrik", "3.2", true);
        String[] g = {"Grothe, Malte", "Jansen, Niklas", "Krüger, Paul", "Lorenz, Jannis", "Meyer, Ben", "Nagel, Erik"};
        for (int i = 0; i < g.length; i++) t.gast.neuerSpieler(g[i], "1." + (i + 1), false);
        return t;
    }

    static void satz(Spiel s, String... e) {
        for (String x : e) s.saetze.add(Spiel.leseSatz(x));
    }

    @Test
    void spielfolgenUndSpielende() {
        assertEquals(16, Spielsystem.SECHSER_PAARKREUZ.anzahlSpiele());
        assertEquals(3, Spielsystem.SECHSER_PAARKREUZ.anzahlDoppel());
        assertEquals(12, Spielsystem.VIERER_PAARKREUZ.anzahlSpiele());
        assertEquals(10, Spielsystem.BUNDESSYSTEM.anzahlSpiele());
        assertEquals(14, Spielsystem.WERNER_SCHEFFLER.anzahlSpiele());
        assertEquals(7, Spielsystem.SWAYTHLING.anzahlSpiele());
        assertEquals(5, Spielsystem.CORBILLON.anzahlSpiele());
        for (Spielsystem s : List.of(Spielsystem.BRAUNSCHWEIGER_33, Spielsystem.BRAUNSCHWEIGER_43, Spielsystem.BRAUNSCHWEIGER_34, Spielsystem.BRAUNSCHWEIGER_44)) {
            assertEquals(10, s.anzahlSpiele());
            assertTrue(s.unentschiedenMoeglich());
        }
        assertTrue(Spielsystem.SECHSER_PAARKREUZ.unentschiedenMoeglich());
        assertTrue(Spielsystem.VIERER_PAARKREUZ.unentschiedenMoeglich());
        assertTrue(Spielsystem.WERNER_SCHEFFLER.unentschiedenMoeglich());
        assertTrue(Spielsystem.BUNDESSYSTEM.unentschiedenMoeglich());
        assertFalse(Spielsystem.SWAYTHLING.unentschiedenMoeglich());
        assertFalse(Spielsystem.CORBILLON.unentschiedenMoeglich());
        // Spieler-Positionen nie größer als die Mannschaftsstärke
        for (Spielsystem s : Spielsystem.values()) {
            for (Spielsystem.Paarung p : s.folge()) {
                if (p.doppel()) continue;
                assertTrue(p.posA() <= s.spieler(true) && p.posB() <= s.spieler(false), s + " " + p);
            }
        }
    }

    @Test
    void satzEingabe() {
        assertArrayEquals(new int[] {11, 7}, Spiel.leseSatz("7"));
        assertArrayEquals(new int[] {7, 11}, Spiel.leseSatz("-7"));
        assertArrayEquals(new int[] {12, 10}, Spiel.leseSatz("10"));
        assertArrayEquals(new int[] {13, 15}, Spiel.leseSatz("-13"));
        assertArrayEquals(new int[] {11, 9}, Spiel.leseSatz("11:9"));
        assertNull(Spiel.leseSatz("11:10"));
        assertNull(Spiel.leseSatz("14:10"));
        assertNull(Spiel.leseSatz("x"));
    }

    @Test
    void einzelNachMeldungErsatzHinten() {
        Spieltag t = sechser();
        t.heim.meldung.get(3).aufgestellt = false; // Petersen (1.4) fehlt
        List<Spieler> e = t.heim.einzel(t.system(), true);
        assertEquals(6, e.size());
        assertEquals("Dierks", e.get(3).kurz());
        assertEquals("Wulf", e.get(5).kurz());
        // Ersatz trotz kleinerem Rang hinten
        t.heim.meldung.get(6).rang = "0.1";
        assertEquals("Wulf", t.heim.einzel(t.system(), true).get(5).kurz());
    }

    @Test
    void platzziffer() {
        Spieltag t = sechser();
        Mannschaft h = t.heim;
        // Positionen: Hansen1 Brandt2 Claussen3 Petersen4 Dierks5 Engels6 ; IDs 1..6
        h.doppel.add(new int[] {1, 6}); // D1 frei: PZ 7
        h.doppel.add(new int[] {4, 5}); // PZ 9
        h.doppel.add(new int[] {2, 3}); // PZ 5 -> muss auf Platz 2
        List<int[]> f = h.doppelInFolge(t.system(), true);
        assertEquals(1, f.get(0)[0]);
        assertEquals(5, h.platzziffer(t.system(), true, f.get(1)));
        assertEquals(9, h.platzziffer(t.system(), true, f.get(2)));
        // gleiche Platzziffer 7: 2/5 (bester Platz 2) vor 3/4 (bester Platz 3)
        h.doppel.clear();
        h.doppel.add(new int[] {1, 6});
        h.doppel.add(new int[] {3, 4});
        h.doppel.add(new int[] {2, 5});
        f = h.doppelInFolge(t.system(), true);
        assertEquals(7, h.platzziffer(t.system(), true, f.get(1)));
        assertEquals(2, Math.min(f.get(1)[0], f.get(1)[1]));
    }

    @Test
    void zuWenigeDoppel() {
        Spieltag t = sechser();
        t.heim.doppel.add(new int[] {1, 2});
        t.heim.doppel.add(new int[] {0, 0});
        t.heim.doppel.add(new int[] {3, 4});
        List<int[]> f = t.heim.doppelInFolge(t.system(), true);
        assertNotNull(f.get(0));
        assertNotNull(f.get(1));
        assertNull(f.get(2));
    }

    @Test
    void spielendeUndUnentschieden() {
        Spieltag t = sechser();
        t.gestartet = true;
        for (int i = 0; i < 9; i++) satz(t.spiele.get(i), "5", "5", "5");
        assertTrue(t.beendet());
        assertEquals(9, t.punkte()[0]);
        assertTrue(t.nichtAusgetragen(t.spiele.get(9)));
        // Unentschieden 8:8
        Spieltag u = sechser();
        u.gestartet = true;
        for (int i = 0; i < 16; i++) satz(u.spiele.get(i), i % 2 == 0 ? "5" : "-5", i % 2 == 0 ? "5" : "-5", i % 2 == 0 ? "5" : "-5");
        assertTrue(u.beendet());
        assertArrayEquals(new int[] {8, 8}, u.punkte());
        assertTrue(u.zustand().contains("unentschieden"));
        // Braunschweiger: alle 10 Spiele, auch nach 6 Siegen
        Spieltag b = new Spieltag();
        b.setzeSystem(Spielsystem.BRAUNSCHWEIGER_33);
        for (int i = 0; i < 6; i++) satz(b.spiele.get(i), "5", "5", "5");
        assertFalse(b.beendet());
    }

    @Test
    void kampflosBeiFreiemPlatz() {
        Spieltag t = sechser();
        t.gast.meldung.get(5).aufgestellt = false; // B6 frei
        t.gestartet = true;
        Spiel a5b6 = t.spiele.get(7);
        assertEquals(5, a5b6.paarung.posA());
        assertEquals(6, a5b6.paarung.posB());
        assertEquals(0, t.sieger(a5b6), "erst kampflos, wenn das Spiel an der Reihe ist");
        for (int i = 0; i < 7; i++) t.spiele.get(i).begonnen = true;
        assertEquals('A', t.sieger(a5b6));
        assertTrue(t.kampflosGewertet(a5b6));
        assertEquals(3, t.saetze()[0]); // nur A5-B6 ist schon aufgerufen, A6-B6 (Spiel 15) noch nicht
    }

    @Test
    void sperren() {
        Spieltag t = sechser();
        assertFalse(t.einzelGesperrt());
        satz(t.spiele.get(0), "5", "5", "5");
        assertTrue(t.doppelGesperrt());
        assertFalse(t.einzelGesperrt());
        t.spiele.get(3).begonnen = true;
        assertTrue(t.einzelGesperrt());
        assertFalse(t.setzeSystem(Spielsystem.BUNDESSYSTEM));
    }

    @Test
    void punktFuerPunktUndAufschlag() {
        Spiel s = new Spiel(1, new Spielsystem.Paarung(false, 1, 1));
        s.ersterAufschlag = 'A';
        s.punkt('A');
        assertEquals('A', s.aufschlag());
        s.punkt('B');
        assertEquals('B', s.aufschlag());
        for (int i = 0; i < 9; i++) { s.punkt('A'); s.punkt('B'); }
        // 10:10 → Wechsel nach jedem Punkt
        assertEquals(10, s.laufend[0]);
        char x = s.aufschlag();
        s.punkt('A');
        assertNotEquals(x, s.aufschlag());
        s.punkt('A');
        assertEquals(1, s.saetze.size());
        assertArrayEquals(new int[] {12, 10}, s.saetze.get(0));
        assertEquals('B', s.ersterAufschlag);
        s.punktZurueck();
        assertEquals(0, s.saetze.size());
        assertEquals(11, s.laufend[0]);
    }

    @Test
    void aufschlagNachtraeglichKorrigieren() {
        // 0.4.0: „Erster Aufschlag“ bleibt änderbar; der Aufschlag wird ab dem aktuellen Stand neu berechnet
        Spiel s = new Spiel(1, new Spielsystem.Paarung(true, 1, 1));
        s.ersterAufschlag = 'A';
        s.punkt('A');
        s.punkt('A');
        s.punkt('B');
        assertEquals('B', s.aufschlag());
        s.ersterAufschlag = 'B';
        assertEquals('A', s.aufschlag());
        s.punkt('B');
        assertEquals('B', s.aufschlag());
    }

    @Test
    void regelpruefung() {
        Spieltag t = sechser();
        t.gast.meldung.get(4).anwesend = false;
        t.heim.doppel.add(new int[] {1, 2});
        t.heim.doppel.add(new int[] {2, 3});
        List<Spieltag.Pruefung> p = t.pruefe();
        assertTrue(p.stream().anyMatch(x -> !x.ok() && x.text().contains("zwei Doppeln")));
        assertTrue(p.stream().anyMatch(x -> !x.ok() && x.text().contains("Meyer")));
    }

    @Test
    void speichernUndLaden() throws Exception {
        Path d = Files.createTempDirectory("hsp");
        Speicher sp = new Speicher(d);
        Spieltag t = sechser();
        t.liga = "Bezirksliga \"Herren\"";
        t.heim.doppel.add(new int[] {1, 6});
        satz(t.spiele.get(0), "11:9", "-7", "12:10", "5");
        t.spiele.get(1).punkt('A');
        sp.speichereSpieltage(List.of(t));
        Spieltag u = sp.ladeSpieltage().get(0);
        assertEquals(t.liga, u.liga);
        assertEquals(t.id, u.id);
        assertEquals(7, u.heim.meldung.size());
        assertTrue(u.heim.meldung.get(6).ersatz);
        assertEquals("11:9, 7:11, 12:10, 11:5", u.spiele.get(0).saetzeText());
        assertEquals(1, u.spiele.get(1).laufend[0]);
        assertEquals(8, u.heim.neuerSpieler("X", "", false).id);
    }

    @Test
    void halbesDoppelRueckt_nicht_auf_und_wirdGemeldet() {
        Spieltag t = sechser();
        Mannschaft g = t.gast;
        g.doppel.add(new int[] {1, 2});
        g.doppel.add(new int[] {3, 0});      // Partner fehlt
        g.doppel.add(new int[] {5, 6});
        java.util.List<int[]> f = g.doppelInFolge(t.system(), false);
        assertNull(f.get(1), "Doppel 2 bleibt leer");
        assertEquals(5, f.get(2)[0], "Doppel 3 bleibt auf Platz 3");
        assertEquals(java.util.List.of(1), g.halbeDoppel(3));
        assertTrue(t.pruefe().stream().anyMatch(p -> !p.ok() && p.text().contains("Doppel 2 – Partner fehlt")));
        g.doppel.set(1, new int[] {0, 0});
        assertTrue(g.doppelFehlen(t.system(), false));
        g.wenigerDoppel = true;
        assertFalse(g.doppelFehlen(t.system(), false));
        assertEquals(5, g.doppelInFolge(t.system(), false).get(1)[0], "bestätigt: Doppel rückt auf Platz 2");
    }

    @Test
    void doppelWerdenBeimErstenDoppelAufgedeckt() {
        Spieltag t = sechser();
        assertFalse(t.aufdeckenFallsNoetig());
        t.spiele.get(0).punkt('A');
        assertTrue(t.aufdeckenFallsNoetig());
        assertTrue(t.doppelAufgedeckt);
    }

    @Test
    void auszeitNurEinmalUndCountdown() {
        Spiel s = new Spiel(1, new Spielsystem.Paarung(false, 1, 1));
        s.auszeit('A', 1000);
        s.auszeit('A', 50_000);
        assertEquals(1, s.auszeitA);
        assertEquals(1000, s.auszeitSeitA);
        assertEquals(60, s.auszeitRest('A', 1000));
        assertEquals(15, s.auszeitRest('A', 46_000));
        assertEquals(0, s.auszeitRest('A', 62_000));
        assertEquals(0, s.auszeitRest('B', 2000));
    }
}
