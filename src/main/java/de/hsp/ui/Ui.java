/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Kleine Bausteine für die Oberfläche. Texte werden nie abgekürzt: Beschriftungen brechen um, Knöpfe behalten ihre Breite. */
public final class Ui {
    private Ui() {
    }

    public static Label label(String t, String... klassen) {
        Label l = new Label(t);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.getStyleClass().addAll(klassen);
        return l;
    }

    /** Kurze Beschriftung, die nie schmaler als ihr Text wird. */
    public static Label fest(String t, String... klassen) {
        Label l = new Label(t);
        l.setMinWidth(Region.USE_PREF_SIZE);
        l.getStyleClass().addAll(klassen);
        return l;
    }

    public static Button knopf(String t, Runnable r, String... klassen) {
        Button b = new Button(t);
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.getStyleClass().addAll(klassen);
        b.setOnAction(e -> r.run());
        return b;
    }

    public static FlowPane leiste(Node... n) {
        FlowPane f = new FlowPane(8, 8, n);
        f.setAlignment(Pos.CENTER_LEFT);
        return f;
    }

    public static VBox karte(Node... n) {
        VBox v = new VBox(8, n);
        v.getStyleClass().add("card");
        return v;
    }

    public static HBox zeile(double abstand, Node... n) {
        HBox h = new HBox(abstand, n);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    public static Region fueller() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    public static ScrollPane scroll(Node n) {
        ScrollPane s = new ScrollPane(n);
        s.setFitToWidth(true);
        s.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return s;
    }

    /** Segmentierte Auswahl aus Umschaltknöpfen. */
    public static HBox segmente(ToggleGroup g, ToggleButton... t) {
        HBox h = new HBox();
        for (int i = 0; i < t.length; i++) {
            t[i].setToggleGroup(g);
            t[i].setMinWidth(Region.USE_PREF_SIZE);
            t[i].getStyleClass().add("segment");
            if (i == 0) t[i].getStyleClass().add("first");
            if (i == t.length - 1) t[i].getStyleClass().add("last");
            h.getChildren().add(t[i]);
        }
        // eine Auswahl bleibt immer gesetzt
        g.selectedToggleProperty().addListener((o, alt, neu) -> {
            if (neu == null && alt != null) g.selectToggle(alt);
        });
        return h;
    }

    public static String joinNichtLeer(String sep, String... t) {
        StringBuilder b = new StringBuilder();
        for (String s : t) {
            if (s == null || s.isBlank()) continue;
            if (b.length() > 0) b.append(sep);
            b.append(s);
        }
        return b.toString();
    }

    public static Insets rand(double v) {
        return new Insets(v);
    }

    public static Label pruefMarke(boolean ok) {
        Label l = new Label(ok ? "✓" : "!");
        l.getStyleClass().add(ok ? "ok-mark" : "warn-mark");
        l.setMinSize(18, 18);
        return l;
    }
}
