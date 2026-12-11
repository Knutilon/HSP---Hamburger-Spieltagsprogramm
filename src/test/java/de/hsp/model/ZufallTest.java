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

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Zufällige Spieltage in allen Systemen: Stand, Spielende und Speichern bleiben stimmig. */
class ZufallTest {

    @Test
    void zufaelligeSpieltage() throws Exception {
        Random r = new Random(4711);
        java.nio.file.Path d = java.nio.file.Files.createTempDirectory("hspz");
        Speicher sp = new Speicher(d);
        for (int n = 0; n < 2000; n++) {
            Spielsystem sys = Spielsystem.values()[r.nextInt(Spielsystem.values().length)];
            Spieltag t = new Spieltag();
            t.setzeSystem(sys);
            for (boolean h : new boolean[] {true, false}) {
                Mannschaft m = t.mannschaft(h);
                int anz = r.nextInt(sys.spieler(h) + 2);
                for (int i = 0; i < anz; i++) m.neuerSpieler("S" + i + ", V", "1." + (r.nextInt(8) + 1), r.nextInt(6) == 0);
                for (int i = 0; i < sys.anzahlDoppel(); i++) m.doppel.add(new int[] {r.nextInt(anz + 1), r.nextInt(anz + 1)});
            }
            t.gestartet = r.nextBoolean();
            for (Spiel s : t.spiele) {
                int k = r.nextInt(6);
                if (k == 0) continue;
                if (k == 1) { s.kampflos = r.nextBoolean() ? 'A' : 'B'; continue; }
                while (s.siegerNachSaetzen() == 0 && r.nextInt(8) > 0) s.punkt(r.nextBoolean() ? 'A' : 'B');
            }
            int[] p = t.punkte();
            int sieg = sys.siegpunkte();
            if (sieg > 0) assertTrue(p[0] <= sieg && p[1] <= sieg, sys + " " + p[0] + ":" + p[1]);
            assertTrue(p[0] + p[1] <= sys.anzahlSpiele());
            if (t.beendet() && p[0] == p[1]) assertTrue(sys.unentschiedenMoeglich(), sys.toString());
            t.pruefe();
            de.hsp.web.LiveServer.stand(t, "x");
            if (n % 100 == 0) {
                sp.speichereSpieltage(java.util.List.of(t));
                Spieltag u = sp.ladeSpieltage().get(0);
                assertArrayEquals(t.punkte(), u.punkte());
                assertEquals(t.zustand(), u.zustand());
            }
        }
    }
}
