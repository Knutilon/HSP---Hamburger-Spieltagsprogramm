/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.report;

import static org.junit.jupiter.api.Assertions.*;

import de.hsp.model.Json;
import de.hsp.model.Spiel;
import de.hsp.model.Spielsystem;
import de.hsp.model.Spieltag;
import de.hsp.web.LiveServer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class BerichtTest {

    static Spieltag beispiel(Spielsystem sys) {
        Spieltag t = new Spieltag();
        t.setzeSystem(sys);
        t.liga = "Bezirksliga Herren";
        t.spieltagNr = "7";
        t.heim.name = "TSV Elbinsel II";
        t.gast.name = "SC Fleetenkamp";
        for (int i = 1; i <= sys.spieler(true); i++) t.heim.neuerSpieler("Heimspieler" + i + ", Ole", "1." + i, false);
        for (int i = 1; i < sys.spieler(false); i++) t.gast.neuerSpieler("Gastspieler" + i + ", Ben", "1." + i, false);
        for (int i = 0; i < sys.anzahlDoppel(); i++) {
            t.heim.doppel.add(new int[] {2 * i + 1, 2 * i + 2});
            t.gast.doppel.add(new int[] {2 * i + 1, 2 * i + 2});
        }
        t.gestartet = true;
        t.doppelAufgedeckt = true;
        for (Spiel s : t.spiele) {
            s.saetze.add(Spiel.leseSatz("8"));
            s.saetze.add(Spiel.leseSatz("-9"));
            s.saetze.add(Spiel.leseSatz("10"));
            s.saetze.add(Spiel.leseSatz("5"));
        }
        return t;
    }

    @Test
    void pdfFuerAlleSysteme() throws Exception {
        for (Spielsystem sys : Spielsystem.values()) {
            Spieltag t = beispiel(sys);
            Path p = Files.createTempFile("bericht", ".pdf");
            Spielbericht.schreibe(t, "TSV Elbinsel – Abteilung Tischtennis", null, p);
            try (PDDocument d = Loader.loadPDF(p.toFile())) {
                String text = new PDFTextStripper().getText(d);
                String titel = switch (Spielbericht.formular(sys)) {
                    case HTTV -> "Spielbericht Mannschaftskampf";
                    case BRAUNSCHWEIGER -> "Braunschweiger System";
                    case BUNDESSYSTEM -> "Mannschaftsspielformular";
                };
                assertTrue(text.contains(titel), sys.name());
                assertTrue(text.contains("TSV Elbinsel II"), sys.name());
                if (sys.siegpunkte() > 0) assertTrue(text.contains("nicht ausgetragen") || t.spiele.size() == t.gewertet().size(), sys.name());
                assertTrue(text.contains("Sieger") || text.contains("Unentschieden"), sys.name());
            }
        }
    }

    @Test
    void liveStandOhneMeldungUndVerdeckteDoppel() {
        Spieltag t = beispiel(Spielsystem.SECHSER_PAARKREUZ);
        t.doppelAufgedeckt = false;
        String j = Json.schreibe(LiveServer.stand(t, "Verein"));
        assertFalse(j.contains("Ole"), "keine Vornamen");
        assertFalse(j.contains("\"1.1\""), "keine Ränge");
        Map<?, ?> m = (Map<?, ?>) Json.lies(j);
        List<?> sp = (List<?>) m.get("spiele");
        assertEquals("", ((Map<?, ?>) sp.get(0)).get("heim"));
        assertEquals("Heimspieler1", ((Map<?, ?>) sp.get(3)).get("heim"));
        assertEquals("https://x.de/spieltag/" + t.id, LiveServer.link("x.de/", t));
    }

    @Test
    void satzlisteUndAuszeitenImLiveStand() {
        Spieltag t = beispiel(Spielsystem.SECHSER_PAARKREUZ);
        Spiel s = t.spiele.get(0);
        s.auszeit('B', 1_800_000_000_000L);
        Map<?, ?> m = (Map<?, ?>) Json.lies(Json.schreibe(LiveServer.stand(t, "Verein")));
        Map<?, ?> e = (Map<?, ?>) ((List<?>) m.get("spiele")).get(0);
        assertEquals(4, ((List<?>) e.get("satzliste")).size());
        assertEquals(List.of(11L, 8L), ((List<?>) e.get("satzliste")).get(0));
        assertEquals(5L, e.get("auszeitB"), "nach 4 Sätzen ist Satz 5 dran");
        assertEquals("2027-01-15T08:00:00Z", e.get("auszeitSeitB"));
        assertNull(e.get("auszeitA"));
    }

    @Test
    void qrAushang() throws Exception {
        Spieltag t = beispiel(Spielsystem.SECHSER_PAARKREUZ);
        Path p = Files.createTempFile("qr", ".pdf");
        QrAushang.schreibe(t, "https://hts-livescoring.de/spieltag/" + t.id, "Verein", null, p);
        try (PDDocument d = Loader.loadPDF(p.toFile())) {
            String text = new PDFTextStripper().getText(d);
            assertTrue(text.contains("Live-Ergebnisse"));
            assertTrue(text.contains(t.id));
        }
    }
}
