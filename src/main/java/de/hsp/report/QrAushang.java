/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.report;

import de.hsp.model.Spieltag;
import de.hsp.web.QrCode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** 0.3.0 (#6): A4-Aushang mit großem QR-Code zum Live-Link eines Spieltags. */
public final class QrAushang {
    private static final PDType1Font N = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font B = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    private QrAushang() {
    }

    public static void schreibe(Spieltag t, String link, String ausrichter, Path logo, Path ziel) throws IOException {
        try (PDDocument d = new PDDocument()) {
            PDPage p = new PDPage(PDRectangle.A4);
            d.addPage(p);
            float w = PDRectangle.A4.getWidth();
            float h = PDRectangle.A4.getHeight();
            try (PDPageContentStream cs = new PDPageContentStream(d, p)) {
                float top = h - 60;
                if (logo != null && Files.isRegularFile(logo)) {
                    try {
                        PDImageXObject img = PDImageXObject.createFromFile(logo.toString(), d);
                        float f = Math.min(150 / (float) img.getWidth(), 70 / (float) img.getHeight());
                        cs.drawImage(img, (w - img.getWidth() * f) / 2, top - img.getHeight() * f, img.getWidth() * f, img.getHeight() * f);
                        top -= img.getHeight() * f + 20;
                    } catch (IOException | RuntimeException e) {
                        // ohne Logo
                    }
                }
                mitte(cs, B, 28, w, top - 20, "Live-Ergebnisse");
                String heim = t.heim.name.isBlank() ? "Heim" : t.heim.name;
                String gast = t.gast.name.isBlank() ? "Gast" : t.gast.name;
                mitte(cs, B, 20, w, top - 56, heim + " – " + gast);
                String zeile = t.liga + (t.spieltagNr.isBlank() ? "" : " · " + t.spieltagNr + ". Spieltag")
                        + (t.datum == null ? "" : " · " + t.datum.format(DateTimeFormatter.ofPattern("EE dd.MM.yyyy", Locale.GERMANY)))
                        + (t.uhrzeit.isBlank() ? "" : ", " + t.uhrzeit + " Uhr");
                mitte(cs, N, 13, w, top - 80, zeile);
                QrCode q = QrCode.encode(link);
                float groesse = 330;
                float m = groesse / (q.size() + 8);
                float qx = (w - groesse) / 2;
                float qy = top - 110 - groesse;
                cs.setNonStrokingColor(0f, 0f, 0f);
                for (int y = 0; y < q.size(); y++) {
                    for (int x = 0; x < q.size(); x++) {
                        if (q.get(x, y)) cs.addRect(qx + (x + 4) * m, qy + groesse - (y + 5) * m, m, m);
                    }
                }
                cs.fill();
                mitte(cs, B, 13, w, qy - 20, link);
                mitte(cs, N, 12, w, qy - 46, "QR-Code mit der Handykamera scannen – Spielstand, Aufstellung und Sätze live.");
                if (ausrichter != null && !ausrichter.isBlank()) mitte(cs, N, 11, w, qy - 66, "Ausrichter: " + ausrichter);
                mitte(cs, N, 8, w, 34, "Erstellt mit HSP – Hamburger Spieltags-Programm");
            }
            d.save(ziel.toFile());
        }
    }

    private static void mitte(PDPageContentStream cs, PDType1Font f, float s, float w, float y, String t) throws IOException {
        String x = Spielbericht.sicher(f, t);
        float g = Spielbericht.passend(f, s, x, w - 80);
        float b = Spielbericht.breite(f, g, x);
        cs.beginText();
        cs.setFont(f, g);
        cs.newLineAtOffset((w - b) / 2, y);
        cs.showText(x);
        cs.endText();
    }
}
