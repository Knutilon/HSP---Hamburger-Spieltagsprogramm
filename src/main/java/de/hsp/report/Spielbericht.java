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
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/**
 * Spielbericht als PDF nach den Spielformularen (0.2.0):
 * <ul>
 *   <li>HTTV-Spielformular (A4 hoch) für Sechser-Paarkreuz, Vierer-Paarkreuz und mod. Swaythling-Cup – benutzte Spalte grün</li>
 *   <li>Braunschweiger System (A4 quer) mit den vier Spalten 3er-3er, 4er-3er, 3er-4er, 4er-4er – benutzte Spalte rot</li>
 *   <li>Mannschaftsspielformular (A4 quer) für Bundessystem, Werner-Scheffler-System und Corbillon-Cup</li>
 * </ul>
 * Statt Verbands- oder Sponsorenlogos steht das Logo des Ausrichters im Formular.
 */
public final class Spielbericht {
    private static final PDType1Font N = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font B = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDType1Font I = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD_OBLIQUE);
    private static final float[] GRUEN = {0.913f, 0.965f, 0.941f};
    private static final float[] ROT = {0.776f, 0.157f, 0.157f};
    private static final float[] ROT_HELL = {0.992f, 0.910f, 0.914f};
    private static final float[] GRAU = {0.95f, 0.95f, 0.95f};

    /** Welches Formular zu einem Spielsystem gehört. */
    public enum Formular { HTTV, BRAUNSCHWEIGER, BUNDESSYSTEM }

    public static Formular formular(Spielsystem s) {
        return switch (s) {
            case SECHSER_PAARKREUZ, VIERER_PAARKREUZ, SWAYTHLING -> Formular.HTTV;
            case BRAUNSCHWEIGER_33, BRAUNSCHWEIGER_43, BRAUNSCHWEIGER_34, BRAUNSCHWEIGER_44 -> Formular.BRAUNSCHWEIGER;
            case BUNDESSYSTEM, WERNER_SCHEFFLER, CORBILLON -> Formular.BUNDESSYSTEM;
        };
    }

    private PDDocument doc;
    private PDPageContentStream cs;
    private float hoehe;
    private Spieltag t;
    private String ausrichter;
    private Path logo;

    private Spielbericht() {
    }

    public static void schreibe(Spieltag t, String ausrichter, Path logo, Path ziel) throws IOException {
        Spielbericht s = new Spielbericht();
        s.t = t;
        s.ausrichter = ausrichter == null ? "" : ausrichter;
        s.logo = logo;
        try (PDDocument d = new PDDocument()) {
            s.doc = d;
            switch (formular(t.system())) {
                case HTTV -> s.httv();
                case BRAUNSCHWEIGER -> s.braunschweiger();
                case BUNDESSYSTEM -> s.bundessystem();
            }
            s.cs.close();
            d.save(ziel.toFile());
        }
    }

    // =========================================================================================
    // A: HTTV-Spielformular (A4 hoch)
    // =========================================================================================

    private static final Spielsystem[] HTTV_SPALTEN = {Spielsystem.SECHSER_PAARKREUZ, Spielsystem.VIERER_PAARKREUZ, Spielsystem.SWAYTHLING};

    private void httv() throws IOException {
        seite(PDRectangle.A4);
        float x0 = 36;
        float b = 595 - 72;
        logoBox(x0, 34, 80, 80);
        text(B, 19, x0 + 92, 52, "Spielbericht Mannschaftskampf");
        kaestchen(x0 + 92, 64, true);
        text(N, 10, x0 + 104, 72, "Punkt-Spiel");
        kaestchen(x0 + 180, 64, false);
        text(N, 10, x0 + 192, 72, "Pokal-Spiel");
        float y = 84;
        float[] w = {(b - 92) * 0.5f, (b - 92) * 0.5f};
        zellen(x0 + 92, y, new float[] {w[0], w[1]}, 30, new Zelle[] {
            new Zelle("Datum: " + datum(), false), new Zelle("Spielraum: " + t.spielort, false)});
        zellen(x0 + 92, y + 30, new float[] {w[0], w[1]}, 30, new Zelle[] {
            new Zelle("Spielnummer: " + t.spielnummer, false), new Zelle("Spielklasse/Staffel: " + staffel(), false)});
        y = 156;
        float halb = (b - 30) / 2;
        linie(x0, y + 3, x0 + halb);
        linie(x0 + halb + 30, y + 3, x0 + b);
        textIn(B, 12, x0, y - 4, name(true), halb);
        textIn(B, 12, x0 + halb + 30, y - 4, name(false), halb);
        text(N, 9, x0, y + 11, "Gastgeber (A)");
        text(N, 9, x0 + halb + 30, y + 11, "Gast (B)");
        y += 22;
        // Aufstellung
        Spielsystem sys = t.system();
        float[] lw = {32, halb - 32 - 64, 64, 32, halb - 32 - 64, 64};
        // Spalten auf ganze Breite verteilen (mittlerer Abstand 30 → in die Namensspalten)
        lw[1] += 15;
        lw[4] += 15;
        y = zeile(x0, y, lw, 15, kopf("Mannschaft A", "", "Spieler-Nr.", "Mannschaft B", "", "Spieler-Nr."));
        List<Spieler> ea = t.heim.einzel(sys, true);
        List<Spieler> eb = t.gast.einzel(sys, false);
        for (int i = 0; i < Math.max(sys.spieler(true), sys.spieler(false)); i++) {
            Spieler a = i < ea.size() ? ea.get(i) : null;
            Spieler g = i < eb.size() ? eb.get(i) : null;
            y = zeile(x0, y, lw, 14, new Zelle[] {
                new Zelle(i < sys.spieler(true) ? "A " + (i + 1) : "", true), new Zelle(a == null ? (i < sys.spieler(true) ? "nicht besetzt" : "") : a.name, false),
                new Zelle(a == null ? "" : rang(a), false).mitte(),
                new Zelle(i < sys.spieler(false) ? "B " + (i + 1) : "", true), new Zelle(g == null ? (i < sys.spieler(false) ? "nicht besetzt" : "") : g.name, false),
                new Zelle(g == null ? "" : rang(g), false).mitte()});
        }
        List<int[]> da = t.heim.doppelInFolge(sys, true);
        List<int[]> db = t.gast.doppelInFolge(sys, false);
        for (int i = 0; i < sys.anzahlDoppel(); i++) {
            y = zeile(x0, y, lw, 14, new Zelle[] {
                new Zelle("D A" + (i + 1), true), new Zelle(doppel(t.heim, da.get(i)), false), new Zelle("", false),
                new Zelle("D B" + (i + 1), true), new Zelle(doppel(t.gast, db.get(i)), false), new Zelle("", false)});
        }
        y += 8;
        // Spielfolge mit drei Systemspalten
        float[] sw = {52, 52, 52, b - 52 * 3 - 5 * 32 - 34 - 34};
        float nameW = sw[3] / 2;
        float[] gw = {52, 52, 52, nameW, nameW, 32, 32, 32, 32, 32, 34, 34};
        Zelle[] k = kopf("Sechser-Paarkreuz", "Vierer-Paarkreuz", "Swaythling-Cup", "A", "B", "1. Satz", "2. Satz", "3. Satz", "4. Satz", "5. Satz", "Sätze", "Spiele");
        for (int c = 0; c < 3; c++) if (HTTV_SPALTEN[c] == sys) k[c].hinter = GRUEN;
        y = zeile(x0, y, gw, 18, k);
        int max = 16;
        int[] stand = new int[2];
        for (int i = 0; i < max; i++) {
            Zelle[] z = new Zelle[12];
            for (int c = 0; c < 3; c++) {
                List<Spielsystem.Paarung> f = HTTV_SPALTEN[c].folge();
                z[c] = new Zelle(i < f.size() ? httvCode(f.get(i)) : "––", HTTV_SPALTEN[c] == sys).mitte();
                if (HTTV_SPALTEN[c] == sys) z[c].hinter = GRUEN; else z[c].grau = true;
            }
            spielZellen(z, 3, i, stand);
            y = zeile(x0, y, gw, 15, z);
        }
        y += 6;
        y = ergebnisZeile(x0, y, b);
        y += 10;
        text(N, 9, x0, y + 8, "Einheitliche Spielkleidung:");
        text(N, 9, x0, y + 20, "Mannschaft A");
        kaestchen(x0 + 70, y + 12, false);
        text(N, 9, x0 + 82, y + 20, "ja");
        kaestchen(x0 + 100, y + 12, false);
        text(N, 9, x0 + 112, y + 20, "nein");
        text(N, 9, x0, y + 32, "Mannschaft B");
        kaestchen(x0 + 70, y + 24, false);
        text(N, 9, x0 + 82, y + 32, "ja");
        kaestchen(x0 + 100, y + 24, false);
        text(N, 9, x0 + 112, y + 32, "nein");
        unterschriften(x0 + 160, y + 34, b - 160, "Unterschrift Mannschaftsführer A", "Unterschrift Mannschaftsführer B");
        y += 46;
        y = bemerkungen(x0, y, b);
        fuss(x0, "Layout nach dem HTTV-Spielformular · benutzte Spalte grün hervorgehoben");
    }

    private static String httvCode(Spielsystem.Paarung p) {
        return (p.doppel() ? "D " : "E ") + "A" + p.posA() + ":B" + p.posB();
    }

    // =========================================================================================
    // B: Braunschweiger System (A4 quer)
    // =========================================================================================

    private static final Spielsystem[] BRAUN_SPALTEN = {Spielsystem.BRAUNSCHWEIGER_33, Spielsystem.BRAUNSCHWEIGER_43,
        Spielsystem.BRAUNSCHWEIGER_34, Spielsystem.BRAUNSCHWEIGER_44};
    private static final String[] BRAUN_KOPF = {"3er - 3er", "4er - 3er", "3er - 4er", "4er - 4er"};

    private void braunschweiger() throws IOException {
        seite(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
        float x0 = 36;
        float b = 842 - 72;
        Spielsystem sys = t.system();
        text(B, 15, x0, 44, "Mannschaftsspiel");
        float x = x0 + 150;
        x = textMitBreite(N, 10, x, 44, "Spielort: ", B, t.spielort) + 18;
        x = textMitBreite(N, 10, x, 44, "am: ", B, datum()) + 18;
        textRechts(N, 10, x0 + b, 44, staffel());
        text(N, 12, x0, 68, "Braunschweiger System");
        float bt = (b - 170 - 20) / 2;
        linie(x0 + 170, 70, x0 + 170 + bt);
        linie(x0 + 190 + bt, 70, x0 + b);
        textIn(B, 12, x0 + 170, 66, "Mannschaft A: " + name(true), bt);
        textIn(B, 12, x0 + 190 + bt, 66, "Mannschaft B: " + name(false), bt);
        // Aufstellungen links und rechts, Logo in der Mitte
        float bw = 250;
        float yl = aufstellungKasten(x0, 84, bw, true);
        float yr = aufstellungKasten(x0 + b - bw, 84, bw, false);
        logoBox(x0 + b / 2 - 55, 96, 110, 110);
        float y = Math.max(yl, yr) + 10;
        // Spielfolge
        float namW = (b - 4 * 58 - 5 * 38 - 2 * 40) / 2;
        float[] gw = {58, 58, 58, 58, namW, namW, 38, 38, 38, 38, 38, 40, 40};
        Zelle[] k1 = new Zelle[13];
        for (int c = 0; c < 4; c++) {
            k1[c] = new Zelle(BRAUN_KOPF[c], true).mitte();
            k1[c].hinter = BRAUN_SPALTEN[c] == sys ? ROT : new float[] {0.878f, 0.639f, 0.651f};
            k1[c].weiss = true;
        }
        String[] rest = {"Mannschaft A", "Mannschaft B", "1. Satz", "2. Satz", "3. Satz", "4. Satz", "5. Satz", "Sätze", "Stand"};
        for (int c = 0; c < rest.length; c++) k1[4 + c] = new Zelle(rest[c], true).mitte();
        y = zeile(x0, y, gw, 16, k1);
        int[] stand = new int[2];
        for (int i = 0; i < 10; i++) {
            Zelle[] z = new Zelle[13];
            for (int c = 0; c < 4; c++) {
                Spielsystem.Paarung p = BRAUN_SPALTEN[c].folge().get(i);
                String code = p.doppel() ? "DA" + p.posA() + " - DB" + p.posB() : "A" + p.posA() + " - B" + p.posB();
                z[c] = new Zelle(code, BRAUN_SPALTEN[c] == sys).mitte();
                if (BRAUN_SPALTEN[c] == sys) z[c].hinter = ROT_HELL; else z[c].grau = true;
            }
            spielZellen(z, 4, i, stand);
            y = zeile(x0, y, gw, 16, z);
        }
        y += 8;
        text(N, 8, x0, y + 8, "Keine Einwände gegen die Spielverhältnisse.");
        textMitte(B, 10, x0 + b / 2, y + 8, "Es kommen immer alle Spiele zur Austragung");
        int[] p = t.punkte();
        int[] s = t.saetze();
        textRechts(B, 10, x0 + b, y + 8, "Endergebnis " + p[0] + " : " + p[1] + " · Sätze " + s[0] + " : " + s[1]);
        y += 22;
        y = ergebnisZeile(x0, y, b);
        unterschriften(x0, y + 34, b * 0.6f, "Unterschrift Heimverein", "Unterschrift Gastverein");
        y += 46;
        y = bemerkungen(x0, y, b);
        fuss(x0, "Layout nach dem Spielformular Braunschweiger System · benutzte Spalte rot hervorgehoben ("
                + BRAUN_KOPF[java.util.Arrays.asList(BRAUN_SPALTEN).indexOf(sys)] + ")");
    }

    private float aufstellungKasten(float x, float y, float w, boolean heim) throws IOException {
        Spielsystem sys = t.system();
        Mannschaft m = t.mannschaft(heim);
        String l = heim ? "A" : "B";
        textMitte(B, 11, x + w / 2, y + 10, "Mannschaft " + l + " (" + sys.spieler(heim) + " Spieler)");
        textMitte(N, 9, x + w / 2, y + 22, "Einzel");
        y += 26;
        List<Spieler> e = m.einzel(sys, heim);
        for (int i = 0; i < sys.spieler(heim); i++) {
            Zelle a = new Zelle(l + (i + 1), true);
            a.hinter = ROT;
            a.weiss = true;
            y = zeile(x, y, new float[] {32, w - 32}, 14, new Zelle[] {a, new Zelle(i < e.size() ? e.get(i).name : "nicht besetzt", false)});
        }
        textMitte(N, 9, x + w / 2, y + 11, "Doppel");
        y += 14;
        List<int[]> d = m.doppelInFolge(sys, heim);
        for (int i = 0; i < d.size(); i++) {
            Zelle a = new Zelle("D" + l + (i + 1), true);
            a.hinter = ROT;
            a.weiss = true;
            y = zeile(x, y, new float[] {32, w - 32}, 14, new Zelle[] {a, new Zelle(doppel(m, d.get(i)), false)});
        }
        return y;
    }

    // =========================================================================================
    // C: Mannschaftsspielformular (A4 quer) – Bundessystem, Werner-Scheffler, Corbillon
    // =========================================================================================

    private void bundessystem() throws IOException {
        seite(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));
        float x0 = 60;
        float b = 842 - 120;
        Spielsystem sys = t.system();
        text(I, 16, x0, 48, "Mannschaftsspielformular");
        String unter = switch (sys) {
            case WERNER_SCHEFFLER -> "4er-Mannschaft (Werner-Scheffler-System)";
            case CORBILLON -> "2er-Mannschaft (Corbillon-Cup-System)";
            default -> "4er-Mannschaft (Bundessystem)";
        };
        text(I, 11, x0, 63, unter);
        text(I, 11, x0, 77, staffel());
        logoBox(x0 + b - 160, 30, 160, 64);
        float y = 104;
        float x = x0;
        x = textMitBreite(B, 10, x, y, "Gastgeber: ", B, name(true)) + 40;
        x = textMitBreite(B, 10, x, y, "Gast: ", B, name(false)) + 40;
        textMitBreite(B, 10, x, y, "Datum: ", B, datum());
        y += 10;
        float aw = b * 0.8f;
        float[] lw = {64, aw / 2 - 64, 64, aw / 2 - 64};
        y = zeile(x0, y, lw, 15, new Zelle[] {new Zelle("", false), new Zelle("Aufstellung Gastgeber", true), new Zelle("", false), new Zelle("Aufstellung Gast", true)});
        List<Spieler> ea = t.heim.einzel(sys, true);
        List<Spieler> eb = t.gast.einzel(sys, false);
        for (int i = 0; i < Math.max(sys.spieler(true), sys.spieler(false)); i++) {
            y = zeile(x0, y, lw, 14, new Zelle[] {new Zelle(String.valueOf(i + 1), false).mitte(),
                new Zelle(i < ea.size() ? ea.get(i).name : "nicht besetzt", false), new Zelle(String.valueOf(i + 1), false).mitte(),
                new Zelle(i < eb.size() ? eb.get(i).name : "nicht besetzt", false)});
        }
        List<int[]> da = t.heim.doppelInFolge(sys, true);
        List<int[]> db = t.gast.doppelInFolge(sys, false);
        for (int i = 0; i < sys.anzahlDoppel(); i++) {
            y = zeile(x0, y, lw, 14, new Zelle[] {new Zelle("Doppel " + (i + 1), false), new Zelle(doppel(t.heim, da.get(i)), false),
                new Zelle("Doppel " + (i + 1), false), new Zelle(doppel(t.gast, db.get(i)), false)});
        }
        y += 10;
        float namW = (b - 70 - 5 * 46 - 2 * 42) / 2;
        float[] gw = {70, namW, namW, 46, 46, 46, 46, 46, 42, 42};
        Zelle[] k = kopf("Nr", "Gastgeber", "Gast", "1. Satz", "2. Satz", "3. Satz", "4. Satz", "5. Satz", "Sätze", "Pkt.");
        y = zeile(x0, y, gw, 16, k);
        int[] stand = new int[2];
        float zh = sys.anzahlSpiele() > 10 ? 14 : 16;
        for (int i = 0; i < sys.anzahlSpiele(); i++) {
            Spielsystem.Paarung p = sys.folge().get(i);
            Zelle[] z = new Zelle[10];
            z[0] = new Zelle(p.doppel() ? "DP " + p.posA() + " - DP " + p.posB() : p.posA() + " - " + p.posB(), true).mitte();
            spielZellen(z, 1, i, stand);
            y = zeile(x0, y, gw, zh, z);
        }
        y += 8;
        int[] pk = t.punkte();
        boolean unent = t.beendet() && pk[0] == pk[1];
        String sieger = !t.beendet() ? "Ergebnis: noch nicht beendet – Zwischenstand " + pk[0] + " : " + pk[1]
                : unent ? "Ergebnis: unentschieden " + pk[0] + " : " + pk[1]
                : "Ergebnis: Sieger " + (pk[0] > pk[1] ? name(true) : name(false)) + " mit " + Math.max(pk[0], pk[1]) + " : " + Math.min(pk[0], pk[1]) + " Punkten";
        textIn(B, 10, x0, y + 8, sieger, b - 120);
        kaestchen(x0 + b - 100, y, unent);
        text(B, 10, x0 + b - 88, y + 8, "unentschieden");
        y += 16;
        text(B, 10, x0, y + 8, "Protest wurde nicht eingelegt");
        unterschriften(x0, y + 40, 600, "Unterschrift Gastgeber", "Unterschrift Gast");
        y += 52;
        y = bemerkungen(x0, y, b);
        fuss(x0, "Layout nach dem HTTV-Mannschaftsspielformular (" + sys.anzeige() + ")");
    }

    // =========================================================================================
    // Gemeinsame Teile
    // =========================================================================================

    /** Füllt ab Spalte {@code ab}: A, B, fünf Sätze, Sätze, Stand – für Spiel Nummer i der Spielfolge. */
    private void spielZellen(Zelle[] z, int ab, int i, int[] stand) {
        Spiel s = i < t.spiele.size() ? t.spiele.get(i) : null;
        for (int k = ab; k < z.length; k++) z[k] = new Zelle("", false);
        if (s == null) return;
        if (t.nichtAusgetragen(s)) {
            z[ab] = new Zelle("nicht ausgetragen (Spielende nach dem " + t.system().siegpunkte() + ". Punkt)", false);
            z[ab].kursiv = true;
            z[ab].span = 2;
            for (int k = ab; k < z.length; k++) if (z[k] != null && k != ab) z[k].hinter = GRAU;
            z[ab].hinter = GRAU;
            return;
        }
        z[ab] = new Zelle(name(s, true), false);
        z[ab + 1] = new Zelle(name(s, false), false);
        char w = t.sieger(s);
        boolean kl = w != 0 && t.kampflosGewertet(s);
        for (int k = 0; k < 5; k++) {
            String v = kl ? (k == 0 ? "kampflos" : "") : k < s.saetze.size() ? s.saetze.get(k)[0] + ":" + s.saetze.get(k)[1] : "";
            z[ab + 2 + k] = new Zelle(v, false).mitte();
        }
        if (kl) z[ab + 2].span = 5;
        if (w != 0) {
            if (w == 'A') stand[0]++; else stand[1]++;
            z[ab + 7] = new Zelle(kl ? (w == 'A' ? "3:0" : "0:3") : s.saetzeA() + ":" + s.saetzeB(), true).mitte();
            if (ab + 8 < z.length) z[ab + 8] = new Zelle(stand[0] + ":" + stand[1], true).mitte();
        }
    }

    /** Spieler- bzw. Doppelname für den Bericht (Einzel mit Vornamen). */
    private String name(Spiel s, boolean heim) {
        Mannschaft m = t.mannschaft(heim);
        int pos = heim ? s.paarung.posA() : s.paarung.posB();
        if (s.paarung.doppel()) {
            int[] d = m.doppelInFolge(t.system(), heim).get(pos - 1);
            return d == null ? "" : m.doppelName(d);
        }
        Spieler sp = m.aufPosition(t.system(), heim, pos);
        return sp == null ? "" : sp.name;
    }

    private float ergebnisZeile(float x, float y, float b) throws IOException {
        int[] p = t.punkte();
        int[] s = t.saetze();
        String text;
        if (!t.beendet()) text = "Spiel noch nicht beendet – Zwischenstand " + p[0] + " : " + p[1] + " Punkte · Sätze " + s[0] + " : " + s[1];
        else if (p[0] == p[1]) text = "Sieger/Unentschieden: unentschieden mit " + p[0] + " : " + p[1] + " Punkten · Sätze " + s[0] + " : " + s[1];
        else text = "Sieger/Unentschieden: " + (p[0] > p[1] ? name(true) : name(false)) + " mit " + Math.max(p[0], p[1]) + " : "
                + Math.min(p[0], p[1]) + " Punkten · Sätze " + (p[0] > p[1] ? s[0] + " : " + s[1] : s[1] + " : " + s[0]);
        return zeile(x, y, new float[] {b}, 20, new Zelle[] {new Zelle(text, true)});
    }

    private float bemerkungen(float x, float y, float b) throws IOException {
        List<String> l = new ArrayList<>();
        for (Spieltag.Pruefung p : t.pruefe()) if (!p.ok()) l.add(p.text());
        if (!t.bemerkung.isBlank()) l.add(t.bemerkung);
        if (l.isEmpty()) return y;
        float unten = hoehe - 30;
        text(B, 9, x, y + 8, "Bemerkungen");
        y += 12;
        for (String s : l) {
            for (String z : umbrechen(N, 8, "• " + s, b)) {
                if (y + 10 > unten) return y;
                text(N, 8, x, y + 8, z);
                y += 10;
            }
        }
        return y;
    }

    private void unterschriften(float x, float y, float b, String l, String r) throws IOException {
        float w = (b - 30) / 2;
        linie(x, y, x + w);
        linie(x + w + 30, y, x + b);
        text(N, 8, x, y + 10, l);
        text(N, 8, x + w + 30, y + 10, r);
    }

    private void fuss(float x, String t2) throws IOException {
        textIn(N, 7, x, hoehe - 16, "Erstellt mit HSP – Hamburger Spieltags-Programm · " + t2, 700);
    }

    private void logoBox(float x, float y, float w, float h) throws IOException {
        if (logo != null && Files.isRegularFile(logo)) {
            try {
                PDImageXObject img = PDImageXObject.createFromFile(logo.toString(), doc);
                float f = Math.min(w / img.getWidth(), h / img.getHeight());
                float iw = img.getWidth() * f;
                float ih = img.getHeight() * f;
                cs.drawImage(img, x + (w - iw) / 2, hoehe - y - (h + ih) / 2, iw, ih);
                return;
            } catch (IOException | RuntimeException e) {
                // nicht lesbar: Platzhalter
            }
        }
        if (!ausrichter.isBlank()) {
            List<String> z = umbrechen(B, 9, ausrichter, w - 8);
            float yy = y + h / 2 - z.size() * 5.5f + 8;
            for (String s : z) {
                textMitte(B, 9, x + w / 2, yy, s);
                yy += 11;
            }
        }
    }

    private String staffel() {
        String s = t.liga;
        if (!t.spieltagNr.isBlank()) s += (s.isBlank() ? "" : " · ") + t.spieltagNr + ". Spieltag";
        return s;
    }

    private String datum() {
        String d = t.datum == null ? "" : t.datum.format(DateTimeFormatter.ofPattern("EE dd.MM.yyyy", Locale.GERMANY));
        return d + (t.uhrzeit.isBlank() ? "" : ", " + t.uhrzeit + " Uhr");
    }

    private String name(boolean heim) {
        String n = t.mannschaft(heim).name;
        return n.isBlank() ? (heim ? "Heim" : "Gast") : n;
    }

    private static String rang(Spieler s) {
        return (s.ersatz ? "Ersatz " : "") + s.rang;
    }

    private static String doppel(Mannschaft m, int[] d) {
        return d == null ? "nicht besetzt" : m.doppelName(d);
    }

    // ---------- Zeichnen ----------

    /** Eine Tabellenzelle. */
    private static final class Zelle {
        final String text;
        final boolean fett;
        boolean mitte;
        boolean kursiv;
        boolean grau;
        boolean weiss;
        float[] hinter;
        int span = 1;

        Zelle(String text, boolean fett) {
            this.text = text == null ? "" : text;
            this.fett = fett;
        }

        Zelle mitte() {
            mitte = true;
            return this;
        }
    }

    private static Zelle[] kopf(String... t) {
        Zelle[] z = new Zelle[t.length];
        for (int i = 0; i < t.length; i++) z[i] = new Zelle(t[i], true).mitte();
        return z;
    }

    private void seite(PDRectangle r) throws IOException {
        PDPage p = new PDPage(r);
        doc.addPage(p);
        cs = new PDPageContentStream(doc, p);
        cs.setLineWidth(0.6f);
        hoehe = r.getHeight();
    }

    private void zellen(float x, float y, float[] w, float h, Zelle[] z) throws IOException {
        zeile(x, y, w, h, z);
    }

    /** Zeichnet eine Tabellenzeile (oben y) mit Rahmen; liefert die Unterkante. */
    private float zeile(float x, float y, float[] w, float h, Zelle[] z) throws IOException {
        float cx = x;
        for (int i = 0; i < w.length; i++) {
            Zelle c = z[i];
            float cw = w[i];
            int span = c == null ? 1 : Math.max(1, c.span);
            for (int k = 1; k < span && i + k < w.length; k++) cw += w[i + k];
            if (c != null && c.hinter != null) {
                cs.setNonStrokingColor(c.hinter[0], c.hinter[1], c.hinter[2]);
                cs.addRect(cx, hoehe - y - h, cw, h);
                cs.fill();
                cs.setNonStrokingColor(0f, 0f, 0f);
            }
            cs.setStrokingColor(0.1f, 0.1f, 0.1f);
            cs.addRect(cx, hoehe - y - h, cw, h);
            cs.stroke();
            if (c != null && !c.text.isEmpty()) {
                PDType1Font f = c.kursiv ? I : c.fett ? B : N;
                float gr = h >= 18 ? 9.5f : 8.5f;
                if (c.grau) cs.setNonStrokingColor(0.45f, 0.45f, 0.45f);
                else if (c.weiss) cs.setNonStrokingColor(1f, 1f, 1f);
                else cs.setNonStrokingColor(0f, 0f, 0f);
                float gs = passend(f, gr, c.text, cw - 6);
                float tw = breite(f, gs, c.text);
                float tx = c.mitte ? cx + (cw - tw) / 2 : cx + 3;
                rohText(f, gs, tx, y + h / 2 + gs * 0.35f, c.text);
                cs.setNonStrokingColor(0f, 0f, 0f);
            }
            cx += cw;
            i += span - 1;
        }
        return y + h;
    }

    private void kaestchen(float x, float y, boolean an) throws IOException {
        cs.addRect(x, hoehe - y - 9, 9, 9);
        cs.stroke();
        if (an) {
            cs.moveTo(x + 1.5f, hoehe - y - 1.5f);
            cs.lineTo(x + 7.5f, hoehe - y - 7.5f);
            cs.moveTo(x + 7.5f, hoehe - y - 1.5f);
            cs.lineTo(x + 1.5f, hoehe - y - 7.5f);
            cs.stroke();
        }
    }

    private void linie(float x1, float y, float x2) throws IOException {
        cs.moveTo(x1, hoehe - y);
        cs.lineTo(x2, hoehe - y);
        cs.stroke();
    }

    private void text(PDType1Font f, float s, float x, float y, String t) throws IOException {
        rohText(f, s, x, y, t);
    }

    private void textIn(PDType1Font f, float s, float x, float y, String t, float w) throws IOException {
        rohText(f, passend(f, s, t, w), x, y, t);
    }

    private void textMitte(PDType1Font f, float s, float x, float y, String t) throws IOException {
        rohText(f, s, x - breite(f, s, t) / 2, y, t);
    }

    private void textRechts(PDType1Font f, float s, float x, float y, String t) throws IOException {
        rohText(f, s, x - breite(f, s, t), y, t);
    }

    /** „Beschriftung: Wert“ – liefert das rechte Ende. */
    private float textMitBreite(PDType1Font f1, float s, float x, float y, String a, PDType1Font f2, String b) throws IOException {
        rohText(f1, s, x, y, a);
        float x2 = x + breite(f1, s, a);
        rohText(f2, s, x2, y, b);
        return x2 + breite(f2, s, b);
    }

    private void rohText(PDType1Font f, float s, float x, float y, String t) throws IOException {
        cs.beginText();
        cs.setFont(f, s);
        cs.newLineAtOffset(x, hoehe - y);
        cs.showText(sicher(f, t));
        cs.endText();
    }

    /** Schriftgröße, bei der der Text in die Breite passt (nie abkürzen, notfalls kleiner bis 4,5 pt). */
    static float passend(PDType1Font f, float s, String t, float w) {
        float br = breite(f, s, t);
        return br > w && br > 0 ? Math.max(4.5f, s * w / br) : s;
    }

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
