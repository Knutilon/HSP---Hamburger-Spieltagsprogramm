/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.report;

import de.hsp.model.Mannschaft;
import de.hsp.model.Spiel;
import de.hsp.model.Spieler;
import de.hsp.model.Spielsystem;
import de.hsp.model.Spieltag;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** Spielbericht als PDF (A4 hoch): Kopf, Aufstellungen, Spielfolge mit Sätzen, Ergebnis, Bemerkungen, Unterschriften. */
public final class Spielbericht {
    private static final PDType1Font NORMAL = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font FETT = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final float RAND = 40;

    private PDPageContentStream cs;
    private PDDocument doc;
    private float y;

    private Spielbericht() {
    }

    public static void schreibe(Spieltag t, String ausrichter, Path logo, Path ziel) throws IOException {
        new Spielbericht().erzeuge(t, ausrichter, logo, ziel);
    }

    private void erzeuge(Spieltag t, String ausrichter, Path logo, Path ziel) throws IOException {
        try (PDDocument d = new PDDocument()) {
            doc = d;
            neueSeite();
            float b = PDRectangle.A4.getWidth() - 2 * RAND;
            float logoB = 0;
            if (logo != null && Files.isRegularFile(logo)) {
                try {
                    PDImageXObject img = PDImageXObject.createFromFile(logo.toString(), d);
                    float h = 50;
                    float w = Math.min(120, img.getWidth() * h / Math.max(1, img.getHeight()));
                    cs.drawImage(img, RAND + b - w, y - h + 12, w, h);
                    logoB = w + 10;
                } catch (IOException | RuntimeException e) {
                    // Logo nicht lesbar: Bericht ohne Logo
                }
            }
            text(FETT, 18, RAND, y, "Spielbericht Mannschaftskampf");
            y -= 18;
            String datum = t.datum == null ? "" : t.datum.format(DateTimeFormatter.ofPattern("EE dd.MM.yyyy", java.util.Locale.GERMANY));
            zeile(NORMAL, 10, join(" · ", t.liga, t.spieltagNr.isBlank() ? "" : t.spieltagNr + ". Spieltag", datum + (t.uhrzeit.isBlank() ? "" : ", " + t.uhrzeit + " Uhr")), b - logoB);
            zeile(NORMAL, 10, join(" · ", t.spielort.isBlank() ? "" : "Spielraum: " + t.spielort,
                    t.spielnummer.isBlank() ? "" : "Spielnummer: " + t.spielnummer, "Spielsystem: " + t.system().anzeige(),
                    ausrichter == null || ausrichter.isBlank() ? "" : "Ausrichter: " + ausrichter), b - logoB);
            y -= 10;
            // Mannschaften
            float halb = (b - 20) / 2;
            textIn(FETT, 13, RAND, y, t.heim.name, halb);
            textIn(FETT, 13, RAND + halb + 20, y, t.gast.name, halb);
            y -= 12;
            text(NORMAL, 9, RAND, y, "Gastgeber (A)");
            text(NORMAL, 9, RAND + halb + 20, y, "Gast (B)");
            y -= 16;
            float y0 = y;
            float ya = aufstellung(t, true, RAND, halb);
            y = y0;
            float yb = aufstellung(t, false, RAND + halb + 20, halb);
            y = Math.min(ya, yb) - 12;
            spielfolge(t, b);
            ergebnis(t, b);
            bemerkungen(t, b);
            unterschriften(b);
            cs.close();
            d.save(ziel.toFile());
        }
    }

    private float aufstellung(Spieltag t, boolean heim, float x, float w) throws IOException {
        Mannschaft m = t.mannschaft(heim);
        Spielsystem sys = t.system();
        List<Spieler> e = m.einzel(sys, heim);
        float[] sp = {x, x + 28, x + w - 60};
        tabKopf(new String[] {"Platz", "Name", "Meldung"}, sp, w, x);
        for (int i = 0; i < sys.spieler(heim); i++) {
            Spieler s = i < e.size() ? e.get(i) : null;
            zelle(sp, w, x, (heim ? "A" : "B") + (i + 1), s == null ? "nicht besetzt" : s.name, s == null ? "" : (s.ersatz ? "Ersatz " : "") + s.rang);
        }
        List<int[]> f = m.doppelInFolge(sys, heim);
        for (int i = 0; i < f.size(); i++) {
            String pz = sys.platzziffer() && f.get(i) != null ? "PZ " + m.platzziffer(sys, heim, f.get(i)) : "";
            zelle(sp, w, x, "D" + (i + 1), f.get(i) == null ? "nicht besetzt" : m.doppelName(f.get(i)), pz);
        }
        return y;
    }

    private void spielfolge(Spieltag t, float b) throws IOException {
        float[] sp = {RAND, RAND + 22, RAND + 78, RAND + 178, RAND + 278, RAND + 306, RAND + 334, RAND + 362, RAND + 390, RAND + 418, RAND + 456};
        String[] kopf = {"Nr.", "Paarung", "Heim", "Gast", "1.", "2.", "3.", "4.", "5.", "Sätze", "Stand"};
        brauche(18 * (t.spiele.size() + 2));
        tabKopf(kopf, sp, b, RAND);
        int a = 0;
        int g = 0;
        int sieg = t.system().siegpunkte();
        for (Spiel s : t.spiele) {
            if (t.nichtAusgetragen(s)) {
                zelle(new float[] {sp[0], sp[1], sp[2]}, b, RAND, String.valueOf(s.nr), s.paarung.code(),
                        "nicht ausgetragen (Spielende nach dem " + sieg + ". Punkt)");
                continue;
            }
            char w = t.sieger(s);
            if (w == 'A') a++; else if (w == 'B') g++;
            String[] z = new String[11];
            z[0] = String.valueOf(s.nr);
            z[1] = s.paarung.code();
            z[2] = t.name(s, true);
            z[3] = t.name(s, false);
            boolean kl = w != 0 && t.kampflosGewertet(s);
            for (int k = 0; k < 5; k++) z[4 + k] = kl && k == 0 ? "kampflos" : k < s.saetze.size() ? s.saetze.get(k)[0] + ":" + s.saetze.get(k)[1] : "";
            z[9] = w == 0 ? "" : kl ? (w == 'A' ? "3:0" : "0:3") : s.saetzeA() + ":" + s.saetzeB();
            z[10] = w == 0 ? "" : a + ":" + g;
            zelle(sp, b, RAND, z);
        }
        y -= 8;
    }

    private void ergebnis(Spieltag t, float b) throws IOException {
        brauche(40);
        int[] p = t.punkte();
        int[] s = t.saetze();
        int[] ba = t.baelle();
        String sieger;
        if (!t.beendet()) sieger = "Spiel noch nicht beendet – Zwischenstand " + p[0] + " : " + p[1];
        else if (p[0] == p[1]) sieger = "Unentschieden " + p[0] + " : " + p[1];
        else sieger = "Sieger: " + (p[0] > p[1] ? t.heim.name : t.gast.name) + " mit " + Math.max(p[0], p[1]) + " : " + Math.min(p[0], p[1]) + " Punkten";
        rahmen(RAND, y - 24, b, 30);
        textIn(FETT, 12, RAND + 6, y - 8, sieger, b - 12);
        text(NORMAL, 9, RAND + 6, y - 20, "Sätze " + s[0] + " : " + s[1] + " · Bälle " + ba[0] + " : " + ba[1]);
        y -= 40;
    }

    private void bemerkungen(Spieltag t, float b) throws IOException {
        List<String> l = new ArrayList<>();
        for (Spieltag.Pruefung p : t.pruefe()) if (!p.ok()) l.add(p.text());
        if (!t.bemerkung.isBlank()) l.add(t.bemerkung);
        if (l.isEmpty()) return;
        brauche(30);
        text(FETT, 10, RAND, y, "Bemerkungen");
        y -= 13;
        for (String s : l) for (String z : umbrechen(NORMAL, 9, "• " + s, b)) zeile(NORMAL, 9, z, b);
        y -= 6;
    }

    private void unterschriften(float b) throws IOException {
        brauche(50);
        y -= 30;
        float w = (b - 40) / 3;
        String[] t = {"Unterschrift Mannschaftsführer A", "Unterschrift Mannschaftsführer B", "Unterschrift Oberschiedsrichter (falls vorhanden)"};
        for (int i = 0; i < 3; i++) {
            float x = RAND + i * (w + 20);
            cs.moveTo(x, y);
            cs.lineTo(x + w, y);
            cs.stroke();
            textIn(NORMAL, 8, x, y - 10, t[i], w);
        }
        text(NORMAL, 7, RAND, 24, "Erstellt mit HSP – Hamburger Spieltags-Programm");
    }

    // ---------- Hilfen ----------

    private void neueSeite() throws IOException {
        if (cs != null) cs.close();
        PDPage p = new PDPage(PDRectangle.A4);
        doc.addPage(p);
        cs = new PDPageContentStream(doc, p);
        cs.setLineWidth(0.5f);
        y = PDRectangle.A4.getHeight() - RAND;
    }

    private void brauche(float h) throws IOException {
        if (y - h < 60) neueSeite();
    }

    private void tabKopf(String[] t, float[] sp, float b, float x0) throws IOException {
        brauche(30);
        cs.setNonStrokingColor(0.91f, 0.96f, 0.94f);
        cs.addRect(x0, y - 4, b, 14);
        cs.fill();
        cs.setNonStrokingColor(0f, 0f, 0f);
        for (int i = 0; i < t.length; i++) text(FETT, 8, sp[i] + 2, y, t[i]);
        y -= 14;
    }

    private void zelle(float[] sp, float b, float x0, String... t) throws IOException {
        brauche(14);
        for (int i = 0; i < t.length; i++) {
            // leere Nachbarzellen dürfen mitbenutzt werden
            int j = i + 1;
            while (j < t.length && (t[j] == null || t[j].isEmpty())) j++;
            float w = (j < sp.length && j < t.length ? sp[j] : x0 + b) - sp[i] - 4;
            if (j >= t.length && t.length < sp.length) w = x0 + b - sp[i] - 4;
            textIn(NORMAL, 8.5f, sp[i] + 2, y, t[i] == null ? "" : t[i], w);
        }
        cs.setStrokingColor(0.8f, 0.8f, 0.8f);
        cs.moveTo(x0, y - 4);
        cs.lineTo(x0 + b, y - 4);
        cs.stroke();
        cs.setStrokingColor(0f, 0f, 0f);
        y -= 14;
    }

    private void rahmen(float x, float yy, float w, float h) throws IOException {
        cs.addRect(x, yy, w, h);
        cs.stroke();
    }

    private void zeile(PDType1Font f, float s, String t, float w) throws IOException {
        for (String z : umbrechen(f, s, t, w)) {
            brauche(s + 4);
            text(f, s, RAND, y, z);
            y -= s + 3;
        }
    }

    private void text(PDType1Font f, float s, float x, float yy, String t) throws IOException {
        cs.beginText();
        cs.setFont(f, s);
        cs.newLineAtOffset(x, yy);
        cs.showText(sicher(f, t));
        cs.endText();
    }

    static String join(String sep, String... t) {
        StringBuilder b = new StringBuilder();
        for (String s : t) {
            if (s == null || s.isBlank()) continue;
            if (b.length() > 0) b.append(sep);
            b.append(s);
        }
        return b.toString();
    }

    /** Zeichen, die die Standardschrift nicht kennt, ersetzen. */
    static String sicher(PDType1Font f, String t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length(); ) {
            int c = t.codePointAt(i);
            String ch = new String(Character.toChars(c));
            try {
                f.encode(ch);
                b.append(ch);
            } catch (IOException | IllegalArgumentException e) {
                b.append('?');
            }
            i += Character.charCount(c);
        }
        return b.toString();
    }

    static float breite(PDType1Font f, float s, String t) {
        try {
            return f.getStringWidth(sicher(f, t)) / 1000 * s;
        } catch (IOException e) {
            return t.length() * s * 0.5f;
        }
    }

    /** Text in eine Spalte einpassen: bei Platzmangel kleinere Schrift, nie abkürzen. */
    private void textIn(PDType1Font f, float s, float x, float yy, String t, float w) throws IOException {
        float br = breite(f, s, t);
        float g = br > w && br > 0 ? Math.max(4.5f, s * w / br) : s;
        text(f, g, x, yy, t);
    }

    static List<String> umbrechen(PDType1Font f, float s, String t, float w) {
        List<String> out = new ArrayList<>();
        StringBuilder z = new StringBuilder();
        for (String wort : t.split(" ")) {
            String probe = z.length() == 0 ? wort : z + " " + wort;
            if (breite(f, s, probe) > w && z.length() > 0) {
                out.add(z.toString());
                z = new StringBuilder(wort);
            } else {
                z = new StringBuilder(probe);
            }
        }
        if (z.length() > 0) out.add(z.toString());
        return out;
    }
}
