/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.ui;

import de.hsp.HspApp;
import de.hsp.model.Spieltag;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Reiter „Spieltag“: Liste aller Spieltage. */
public final class SpieltageView {
    static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("EE dd.MM.yyyy", Locale.GERMANY);
    private final HspApp app;
    private final VBox liste = new VBox(10);
    private final TextField suche = new TextField();

    public SpieltageView(HspApp app) {
        this.app = app;
    }

    public Node wurzel() {
        suche.setPromptText("Spieltag suchen (Liga, Mannschaft, Datum)");
        suche.setPrefColumnCount(26);
        suche.textProperty().addListener((o, a, n) -> fuelle());
        HBox.setHgrow(suche, Priority.ALWAYS);
        FlowPane kopf = Ui.leiste(Ui.knopf("Neuer Spieltag", () -> app.zeigeSpieltag(app.neuerSpieltag()), "prim"), suche);
        VBox v = new VBox(14, new VBox(2, Ui.label("Spieltage", "h1"),
                Ui.label("Mannschaftsspieltage anlegen, aufstellen und live erfassen", "muted")), kopf, liste);
        v.setPadding(new Insets(16, 24, 24, 24));
        fuelle();
        return Ui.scroll(v);
    }

    private void fuelle() {
        liste.getChildren().clear();
        String f = suche.getText() == null ? "" : suche.getText().strip().toLowerCase(Locale.ROOT);
        int n = 0;
        for (Spieltag t : app.spieltage()) {
            String such = (t.liga + " " + t.heim.name + " " + t.gast.name + " " + (t.datum == null ? "" : t.datum.format(DATUM))).toLowerCase(Locale.ROOT);
            if (!f.isEmpty() && !such.contains(f)) continue;
            liste.getChildren().add(zeile(t));
            n++;
        }
        if (n == 0) {
            liste.getChildren().add(Ui.label(app.spieltage().isEmpty()
                    ? "Noch keine Spieltage. Mit „Neuer Spieltag“ geht es los."
                    : "Kein Spieltag passt zur Suche.", "muted"));
        }
    }

    private Node zeile(Spieltag t) {
        String kopf = Ui.joinNichtLeer(" · ", t.liga, t.spieltagNr.isBlank() ? "" : t.spieltagNr + ". Spieltag",
                (t.datum == null ? "" : t.datum.format(DATUM)) + (t.uhrzeit.isBlank() ? "" : ", " + t.uhrzeit + " Uhr"));
        Label k = Ui.label(kopf.isBlank() ? "Neuer Spieltag – noch ohne Angaben" : kopf, "muted");
        String heim = t.heim.name.isBlank() ? "Heim" : t.heim.name;
        String gast = t.gast.name.isBlank() ? "Gast" : t.gast.name;
        Label paar = Ui.label(heim + " – " + gast, "h2");
        String z = t.zustand();
        Label chip = Ui.fest(z, "chip", z.startsWith("läuft") ? "lauf" : "x");
        Label sys = Ui.label(t.system().anzeige() + (t.live ? " · live übertragen" : ""), "muted");
        VBox links = new VBox(3, k, paar, Ui.leiste(chip, sys));
        HBox.setHgrow(links, Priority.ALWAYS);
        links.setMinWidth(0);
        FlowPane knoepfe = Ui.leiste(Ui.knopf("Öffnen", () -> app.zeigeSpieltag(t), "prim"),
                Ui.knopf("Löschen", () -> {
                    if (app.frage("Spieltag löschen?", heim + " – " + gast + " wird gelöscht"
                            + (t.live ? " – auch auf dem Live-Server." : "."), "Löschen")) {
                        app.loesche(t);
                        fuelle();
                    }
                }, "gefahr"));
        knoepfe.setAlignment(Pos.CENTER_RIGHT);
        knoepfe.setMaxWidth(260);
        HBox h = new HBox(12, links, knoepfe);
        h.setAlignment(Pos.CENTER_LEFT);
        VBox c = Ui.karte(h);
        c.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) app.zeigeSpieltag(t);
        });
        return c;
    }
}
