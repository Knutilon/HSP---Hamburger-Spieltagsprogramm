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
import de.hsp.model.Mannschaft;
import de.hsp.model.Spiel;
import de.hsp.model.Spieler;
import de.hsp.model.Spielsystem;
import de.hsp.model.Spieltag;
import de.hsp.report.Spielbericht;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/** Ein geöffneter Spieltag mit den Unter-Reitern „Spiel“, „Aufstellung“ und „Live-Erfassung“. */
public final class SpieltagView {
    private final HspApp app;
    private final Spieltag t;
    private final BorderPane wurzel = new BorderPane();
    private final Label titel = Ui.label("", "h1");
    private final Label stand = Ui.fest("", "stand");
    private final Label zustand = Ui.label("", "muted");
    private final ToggleButton tabSpiel = new ToggleButton("Spiel");
    private final ToggleButton tabAuf = new ToggleButton("Aufstellung");
    private final ToggleButton tabLive = new ToggleButton("Live-Erfassung");
    private final FlowPane aktionen = Ui.leiste();

    // Aufstellung
    private final VBox[] einzelBox = {new VBox(6), new VBox(6)};
    private final VBox[] doppelBox = {new VBox(6), new VBox(6)};
    private final VBox pruefBox = new VBox(6);
    private final FlowPane startLeiste = Ui.leiste();

    // Live-Erfassung
    private final VBox zaehlerBox = new VBox(10);
    private final VBox folgeBox = new VBox(0);
    /** 0.3.0 (#7): offene Zähler, höchstens drei. */
    private final List<Spiel> aktive = new ArrayList<>();
    static final int MAX_ZAEHLER = 3;
    private javafx.animation.Timeline uhr;

    public SpieltagView(HspApp app, Spieltag t) {
        this.app = app;
        this.t = t;
    }

    public Node wurzel() {
        ToggleGroup g = new ToggleGroup();
        Node seg = Ui.segmente(g, tabSpiel, tabAuf, tabLive);
        // 0.4.0 (#11): Zurück-Link über dem Titel, darunter Werkzeugleiste: Reiter links, Aktionen und Live-Gruppe rechts
        Button zurueck = Ui.knopf("← Alle Spieltage", app::zeigeSpieltage, "zurueck-link");
        VBox kopfText = new VBox(2, titel, zustand);
        HBox.setHgrow(kopfText, Priority.ALWAYS);
        kopfText.setMinWidth(0);
        zustand.setWrapText(true);
        HBox kopfZeile = new HBox(16, kopfText, stand);
        kopfZeile.setAlignment(Pos.BOTTOM_LEFT);
        aktionen.setAlignment(Pos.CENTER_RIGHT);
        aktionen.setMinWidth(0);
        HBox.setHgrow(aktionen, Priority.ALWAYS);
        HBox werkzeug = new HBox(10, seg, aktionen);
        werkzeug.setAlignment(Pos.CENTER_LEFT);
        werkzeug.getStyleClass().add("werkzeugleiste");
        VBox kopf = new VBox(8, zurueck, kopfZeile, werkzeug);
        kopf.setPadding(new Insets(10, 24, 8, 24));
        wurzel.setTop(kopf);
        g.selectedToggleProperty().addListener((o, a, n) -> zeige());
        g.selectToggle(t.heim.meldung.isEmpty() && t.heim.name.isBlank() ? tabSpiel : t.gestartet ? tabLive : tabAuf);
        aktualisiereKopf();
        return wurzel;
    }

    private void zeige() {
        if (tabSpiel.isSelected()) wurzel.setCenter(Ui.scroll(spiel()));
        else if (tabAuf.isSelected()) wurzel.setCenter(Ui.scroll(aufstellung()));
        else wurzel.setCenter(live());
    }

    private void geaendert() {
        if (t.aufdeckenFallsNoetig()) {
            app.meldung("Das erste Doppel hat begonnen – beide Doppelaufstellungen sind jetzt aufgedeckt (auch auf der Live-Seite).");
        }
        app.geaendert(t);
        aktualisiereKopf();
    }

    private void aktualisiereKopf() {
        String h = t.heim.name.isBlank() ? "Heim" : t.heim.name;
        String gName = t.gast.name.isBlank() ? "Gast" : t.gast.name;
        titel.setText(h + " – " + gName);
        int[] p = t.punkte();
        int[] s = t.saetze();
        int[] b = t.baelle();
        stand.setText(p[0] + " : " + p[1]);
        zustand.setText(Ui.joinNichtLeer(" · ", t.liga, t.spieltagNr.isBlank() ? "" : t.spieltagNr + ". Spieltag",
                t.datum == null ? "" : t.datum.format(SpieltageView.DATUM) + (t.uhrzeit.isBlank() ? "" : ", " + t.uhrzeit + " Uhr"),
                t.system().anzeige(), t.zustand(), "Sätze " + s[0] + " : " + s[1], "Bälle " + b[0] + " : " + b[1]));
        aktionen.getChildren().setAll(Ui.knopf("Spielbericht (PDF)", this::bericht));
        CheckBox liveCb = new CheckBox("Live übertragen");
        liveCb.getStyleClass().add("schalter");
        liveCb.setSelected(t.live);
        liveCb.setMinWidth(Region.USE_PREF_SIZE);
        liveCb.selectedProperty().addListener((o, a, n) -> {
            t.live = n;
            if (!n) app.liveAus(t);
            geaendert();
        });
        HBox kapsel = new HBox(2, liveCb);
        kapsel.setAlignment(Pos.CENTER_LEFT);
        kapsel.getStyleClass().add("kapsel");
        kapsel.setMinWidth(Region.USE_PREF_SIZE);
        aktionen.getChildren().add(kapsel);
        if (t.live) {
            String link = app.liveLink(t);
            if (link.isEmpty()) {
                Label hinweis = Ui.label("Adresse des Live-Servers im Reiter „Webserver“ eintragen.", "muted");
                hinweis.setWrapText(true);
                aktionen.getChildren().add(hinweis);
            } else {
                Region trenner = new Region();
                trenner.getStyleClass().add("kapsel-trenner");
                kapsel.getChildren().addAll(trenner, Ui.knopf("Link kopieren", () -> app.kopiere(link), "kapsel-knopf"),
                        Ui.knopf("QR-Code", () -> qrCode(link), "kapsel-knopf"));
            }
        }
    }

    /** 0.3.0 (#6): großer QR-Code zum Abscannen vom Bildschirm, dazu der A4-Aushang. */
    private void qrCode(String link) {
        de.hsp.web.QrCode q = de.hsp.web.QrCode.encode(link);
        int n = q.size() + 8;
        double modul = Math.max(4, Math.floor(360.0 / n));
        javafx.scene.canvas.Canvas c = new javafx.scene.canvas.Canvas(n * modul, n * modul);
        var gc = c.getGraphicsContext2D();
        gc.setFill(javafx.scene.paint.Color.WHITE);
        gc.fillRect(0, 0, c.getWidth(), c.getHeight());
        gc.setFill(javafx.scene.paint.Color.BLACK);
        for (int y = 0; y < q.size(); y++) {
            for (int x = 0; x < q.size(); x++) {
                if (q.get(x, y)) gc.fillRect((x + 4) * modul, (y + 4) * modul, modul, modul);
            }
        }
        javafx.scene.control.Dialog<Void> d = new javafx.scene.control.Dialog<>();
        d.setTitle("QR-Code zur Live-Seite");
        d.initOwner(app.stage());
        Label l = Ui.label(link, "h3");
        Button aushang = Ui.knopf("QR-Code-Aushang (PDF)", () -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("QR-Code-Aushang speichern");
            fc.setInitialFileName(("QR-Code " + t.heim.name + " - " + t.gast.name).replaceAll("[\\\\/:*?\"<>|]", "").strip() + ".pdf");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
            File f = fc.showSaveDialog(app.stage());
            if (f == null) return;
            try {
                de.hsp.report.QrAushang.schreibe(t, link, app.einstellung("ausrichter.name", ""), app.logo(), f.toPath());
                app.getHostServices().showDocument(f.toURI().toString());
            } catch (IOException | RuntimeException e) {
                app.fehler("Der Aushang konnte nicht gespeichert werden: " + e.getMessage());
            }
        }, "prim");
        VBox v = new VBox(12, c, l, Ui.leiste(aushang, Ui.knopf("Link kopieren", () -> app.kopiere(link))));
        v.setAlignment(Pos.CENTER);
        v.setPadding(new Insets(12));
        d.getDialogPane().setContent(v);
        d.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CLOSE);
        if (wurzel.getScene() != null) d.getDialogPane().getStylesheets().setAll(wurzel.getScene().getStylesheets());
        d.showAndWait();
    }

    private void bericht() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Spielbericht speichern");
        String name = ("Spielbericht " + t.heim.name + " - " + t.gast.name).replaceAll("[\\\\/:*?\"<>|]", "").strip();
        fc.setInitialFileName(name + ".pdf");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File f = fc.showSaveDialog(app.stage());
        if (f == null) return;
        try {
            Spielbericht.schreibe(t, app.einstellung("ausrichter.name", ""), app.logo(), f.toPath());
            app.meldung("Spielbericht gespeichert: " + f.getAbsolutePath());
            app.getHostServices().showDocument(f.toURI().toString());
        } catch (IOException | RuntimeException e) {
            app.fehler("Der Spielbericht konnte nicht gespeichert werden: " + e.getMessage());
        }
    }

    // =====================================================================================
    // Unter-Reiter „Spiel“
    // =====================================================================================

    private TextField feld(String wert, String prompt, java.util.function.Consumer<String> setze) {
        TextField f = new TextField(wert);
        f.setPromptText(prompt);
        f.textProperty().addListener((o, a, n) -> {
            setze.accept(n.strip());
            geaendert();
        });
        return f;
    }

    private Node spiel() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setMinWidth(150);
        g.getColumnConstraints().addAll(c0, c1);
        int r = 0;
        g.addRow(r++, Ui.fest("Liga / Staffel"), feld(t.liga, "z. B. Bezirksliga Herren", v -> t.liga = v));
        g.addRow(r++, Ui.fest("Spieltag"), feld(t.spieltagNr, "z. B. 7", v -> t.spieltagNr = v));
        DatePicker dp = new DatePicker(t.datum);
        dp.setPromptText("TT.MM.JJJJ");
        dp.valueProperty().addListener((o, a, n) -> {
            t.datum = n;
            geaendert();
        });
        g.addRow(r++, Ui.fest("Datum"), dp);
        g.addRow(r++, Ui.fest("Beginn"), feld(t.uhrzeit, "z. B. 14:00", v -> t.uhrzeit = v));
        g.addRow(r++, Ui.fest("Spielort"), feld(t.spielort, "Halle und Anschrift", v -> t.spielort = v));
        g.addRow(r++, Ui.fest("Spielnummer"), feld(t.spielnummer, "falls vorhanden", v -> t.spielnummer = v));
        g.addRow(r++, Ui.fest("Heim (A)"), feld(t.heim.name, "Mannschaft des Gastgebers", v -> t.heim.name = v));
        g.addRow(r++, Ui.fest("Gast (B)"), feld(t.gast.name, "Gastmannschaft", v -> t.gast.name = v));

        ComboBox<Spielsystem> sys = new ComboBox<>();
        sys.getItems().addAll(Spielsystem.values());
        sys.setValue(t.system());
        sys.setMaxWidth(Double.MAX_VALUE);
        Label beschr = Ui.label(t.system().beschreibung(), "muted");
        sys.valueProperty().addListener((o, a, n) -> {
            if (n == null || n == t.system()) return;
            if (!t.setzeSystem(n)) {
                app.fehler("Das Spielsystem lässt sich nicht mehr ändern, weil schon Ergebnisse erfasst sind.");
                sys.setValue(a);
                return;
            }
            beschr.setText(n.beschreibung());
            geaendert();
        });
        g.addRow(r++, Ui.fest("Spielsystem"), new VBox(4, sys, beschr));
        TextArea bem = new TextArea(t.bemerkung);
        bem.setPrefRowCount(3);
        bem.setWrapText(true);
        bem.setPromptText("Erscheint unter „Bemerkungen“ im Spielbericht");
        bem.textProperty().addListener((o, a, n) -> {
            t.bemerkung = n;
            app.geaendert(t);
        });
        g.addRow(r, Ui.fest("Bemerkung"), bem);
        VBox v = new VBox(14, Ui.karte(g),
                Ui.leiste(Ui.knopf("Weiter zur Aufstellung", () -> tabAuf.setSelected(true), "prim")));
        v.setPadding(new Insets(6, 24, 24, 24));
        return v;
    }

    // =====================================================================================
    // Unter-Reiter „Aufstellung“
    // =====================================================================================

    private Node aufstellung() {
        VBox heim = team(true);
        VBox gast = team(false);
        // nebeneinander, bei schmalem Fenster untereinander
        FlowPane teams = new FlowPane(16, 16, heim, gast);
        teams.setPrefWrapLength(900);
        heim.setPrefWidth(495);
        gast.setPrefWidth(495);
        heim.setMinWidth(470);
        gast.setMinWidth(470);
        aktualisiereAufstellung();
        VBox pr = Ui.karte(Ui.label("Regelprüfung", "h2"), pruefBox);
        VBox v = new VBox(14, startLeiste, teams, pr);
        v.setPadding(new Insets(6, 24, 24, 24));
        return v;
    }

    private VBox team(boolean heim) {
        Mannschaft m = t.mannschaft(heim);
        String n = m.name.isBlank() ? (heim ? "Heim" : "Gast") : m.name;
        VBox meldung = new VBox(6);
        Runnable[] fuelle = new Runnable[1];
        fuelle[0] = () -> {
            meldung.getChildren().clear();
            List<Spieler> sortiert = new ArrayList<>(m.meldung);
            for (Spieler s : sortiert) meldung.getChildren().add(spielerZeile(heim, m, s, fuelle[0]));
        };
        fuelle[0].run();
        Button neu = Ui.knopf("Spieler hinzufügen", () -> {
            long stamm = m.meldung.stream().filter(s -> !s.ersatz).count();
            m.neuerSpieler("", "1." + (stamm + 1), false);
            fuelle[0].run();
            geaendert();
            aktualisiereAufstellung();
        });
        neu.setDisable(t.einzelGesperrt() && m.einzel(t.system(), heim).size() >= t.system().spieler(heim));
        VBox k = Ui.karte(
                Ui.zeile(8, Ui.label(n, "h2"), Ui.fueller(), Ui.fest(heim ? "Heim · A" : "Gast · B", "muted")),
                Ui.label("Mannschaftsmeldung – Name, Rang laut Meldung (z. B. 1.3), Ersatz, anwesend", "h3"),
                meldung, Ui.leiste(neu),
                Ui.label(t.system().freieReihenfolge() ? "Einzel – Reihenfolge frei (mit ↑ ↓ ändern)"
                        : "Einzel – Reihenfolge der Mannschaftsmeldung (HSP sortiert, Ersatz an letzter Stelle)", "h3"),
                einzelBox[heim ? 0 : 1],
                Ui.label(t.system().platzziffer() ? "Doppel – Doppel 1 frei, Doppel 2 und 3 nach Platzziffer (PZ)" : "Doppel – Zusammensetzung frei", "h3"),
                doppelBox[heim ? 0 : 1]);
        return k;
    }

    private Node spielerZeile(boolean heim, Mannschaft m, Spieler s, Runnable neuAufbauen) {
        boolean gesperrt = t.einzelGesperrt();
        CheckBox auf = new CheckBox();
        auf.setSelected(s.aufgestellt);
        auf.setTooltip(new Tooltip("Aufgestellt"));
        auf.selectedProperty().addListener((o, a, n) -> {
            s.aufgestellt = n;
            geaendert();
            aktualisiereAufstellung();
        });
        if (gesperrt) {
            int anz = m.einzel(t.system(), heim).size();
            boolean nachbesetzen = !s.aufgestellt && anz < t.system().spieler(heim) && t.positionNachbesetzbar(heim, anz + 1);
            auf.setDisable(!nachbesetzen);
        }
        TextField name = new TextField(s.name);
        name.setPromptText("Nachname, Vorname");
        HBox.setHgrow(name, Priority.ALWAYS);
        name.setMinWidth(170);
        name.textProperty().addListener((o, a, n) -> {
            s.name = n.strip();
            geaendert();
            aktualisiereAufstellung();
        });
        TextField rang = new TextField(s.rang);
        rang.setPromptText("Rang");
        rang.setPrefColumnCount(3);
        rang.setMinWidth(58);
        rang.setMaxWidth(70);
        rang.textProperty().addListener((o, a, n) -> {
            s.rang = n.strip();
            geaendert();
            aktualisiereAufstellung();
        });
        CheckBox ersatz = new CheckBox("Ersatz");
        ersatz.setSelected(s.ersatz);
        ersatz.setMinWidth(Region.USE_PREF_SIZE);
        ersatz.selectedProperty().addListener((o, a, n) -> {
            s.ersatz = n;
            geaendert();
            aktualisiereAufstellung();
        });
        CheckBox da = new CheckBox("anwesend");
        da.setSelected(s.anwesend);
        da.setMinWidth(Region.USE_PREF_SIZE);
        da.selectedProperty().addListener((o, a, n) -> {
            s.anwesend = n;
            geaendert();
            aktualisiereAufstellung();
        });
        Button weg = Ui.knopf("×", () -> {
            m.meldung.remove(s);
            m.doppel.forEach(d -> {
                if (d[0] == s.id) d[0] = 0;
                if (d[1] == s.id) d[1] = 0;
            });
            m.freieFolge.remove((Integer) s.id);
            neuAufbauen.run();
            geaendert();
            aktualisiereAufstellung();
        });
        weg.setTooltip(new Tooltip("Spieler aus der Meldung entfernen"));
        if (gesperrt && s.aufgestellt) {
            name.setDisable(true);
            rang.setDisable(true);
            ersatz.setDisable(true);
            weg.setDisable(true);
        }
        HBox h = Ui.zeile(8, auf, name, rang, ersatz, da, weg);
        return h;
    }

    private void aktualisiereAufstellung() {
        Spielsystem sys = t.system();
        for (int k = 0; k < 2; k++) {
            boolean heim = k == 0;
            Mannschaft m = t.mannschaft(heim);
            // Einzel
            VBox e = einzelBox[k];
            e.getChildren().clear();
            List<Spieler> l = m.einzel(sys, heim);
            for (int i = 0; i < sys.spieler(heim); i++) {
                Spieler s = i < l.size() ? l.get(i) : null;
                Label b = Ui.fest((heim ? "A" : "B") + (i + 1), "badge", heim ? "x" : "gast");
                Label nm = s == null ? Ui.label("nicht besetzt", "muted")
                        : Ui.label(s.name + "  ·  " + (s.ersatz ? "Ersatz " : "Meldung ") + s.rang + (s.anwesend ? "" : "  ·  noch nicht anwesend"));
                HBox z = Ui.zeile(8, b, nm);
                HBox.setHgrow(nm, Priority.ALWAYS);
                if (s != null && sys.freieReihenfolge() && !t.einzelGesperrt()) {
                    final int pos = i;
                    Button hoch = Ui.knopf("↑", () -> verschiebe(m, heim, pos, -1));
                    hoch.setTooltip(new Tooltip("Nach oben"));
                    hoch.setDisable(i == 0);
                    Button runter = Ui.knopf("↓", () -> verschiebe(m, heim, pos, 1));
                    runter.setTooltip(new Tooltip("Nach unten"));
                    runter.setDisable(i == l.size() - 1);
                    z.getChildren().addAll(hoch, runter);
                }
                e.getChildren().add(z);
            }
            // Doppel
            VBox d = doppelBox[k];
            d.getChildren().clear();
            int n = sys.anzahlDoppel();
            while (m.doppel.size() < n) m.doppel.add(new int[2]);
            if (m.doppelAbgegeben && !t.doppelAufgedeckt) {
                VBox verdeckt = new VBox(6, Ui.label("Doppelaufstellung verdeckt abgegeben", "h2"),
                        Ui.label("Die Doppel werden erst gezeigt, wenn beide Mannschaften abgegeben haben und „Beide aufdecken“ gedrückt ist.", "muted"),
                        Ui.leiste(Ui.knopf("Doppel ändern", () -> {
                            m.doppelAbgegeben = false;
                            geaendert();
                            aktualisiereAufstellung();
                        })));
                verdeckt.getStyleClass().add("note");
                d.getChildren().add(verdeckt);
            } else {
                List<Spieler> wahl = new ArrayList<>(sys.platzziffer() ? l : m.meldung.stream()
                        .filter(s -> s.aufgestellt && !s.name.isBlank()).sorted(Mannschaft.MELDUNG).toList());
                for (int i = 0; i < n; i++) d.getChildren().add(doppelZeile(m, heim, i, wahl));
                List<int[]> folge = m.doppelInFolge(sys, heim);
                StringBuilder f = new StringBuilder();
                for (int i = 0; i < folge.size(); i++) {
                    if (f.length() > 0) f.append(" · ");
                    f.append("D").append(i + 1).append(": ").append(folge.get(i) == null ? "frei" : m.doppelName(folge.get(i)));
                    int eingetragen = folge.get(i) == null ? i : m.doppel.indexOf(folge.get(i));
                    if (eingetragen != i) f.append(" (eingetragen als Doppel ").append(eingetragen + 1).append(")");
                }
                d.getChildren().add(Ui.label("Spielreihenfolge: " + f, "muted"));
                if (!t.doppelAufgedeckt && !t.doppelGesperrt()) {
                    d.getChildren().add(Ui.leiste(Ui.knopf("Doppel verdeckt abgeben", () -> {
                        List<Integer> halb = m.halbeDoppel(sys.anzahlDoppel());
                        if (!halb.isEmpty()) {
                            app.fehler("Bei Doppel " + (halb.get(0) + 1) + " fehlt der Partner. Bitte ergänzen oder das Doppel ganz leeren.");
                            return;
                        }
                        m.doppelAbgegeben = true;
                        geaendert();
                        aktualisiereAufstellung();
                    })));
                }
            }
        }
        // Prüfung
        pruefBox.getChildren().clear();
        for (Spieltag.Pruefung p : t.pruefe()) {
            Label l = Ui.label(p.text());
            HBox.setHgrow(l, Priority.ALWAYS);
            HBox z = Ui.zeile(8, Ui.pruefMarke(p.ok()), l);
            z.setAlignment(Pos.TOP_LEFT);
            pruefBox.getChildren().add(z);
        }
        // Start und Aufdecken
        startLeiste.getChildren().clear();
        boolean mind = t.heim.einzel(sys, true).size() >= sys.mindeststaerke() && t.gast.einzel(sys, false).size() >= sys.mindeststaerke();
        if (!t.doppelAufgedeckt) {
            Button auf = Ui.knopf("Beide aufdecken", () -> {
                t.doppelAufgedeckt = true;
                geaendert();
                aktualisiereAufstellung();
            });
            auf.setTooltip(new Tooltip("Zeigt beide Doppelaufstellungen – spätestens beim ersten Doppel deckt HSP selbst auf."));
            startLeiste.getChildren().add(auf);
        } else {
            startLeiste.getChildren().add(Ui.fest("Doppel aufgedeckt", "chip", "lauf"));
        }
        if (!t.gestartet) {
            Button start = Ui.knopf("Spieltag starten", () -> {
                for (boolean h : new boolean[] {true, false}) {
                    Mannschaft m = t.mannschaft(h);
                    String n = m.name.isBlank() ? (h ? "Heim" : "Gast") : m.name;
                    List<Integer> halb = m.halbeDoppel(sys.anzahlDoppel());
                    if (!halb.isEmpty()) {
                        app.fehler(n + ": Bei Doppel " + (halb.get(0) + 1) + " fehlt der Partner. Bitte ergänzen oder das Doppel ganz leeren.");
                        return;
                    }
                    if (m.doppelFehlen(sys, h)) {
                        if (!app.frage("Weniger Doppel?", n + " hat nur " + m.vollstaendigeDoppel() + " von " + m.moeglicheDoppel(sys, h)
                                + " möglichen Doppeln eingetragen. Fehlende Doppel werden kampflos für den Gegner gewertet, sobald sie an der Reihe sind "
                                + "(die eingetragenen stehen auf den Plätzen 1, 2 …).", "So spielen")) {
                            return;
                        }
                        m.wenigerDoppel = true;
                    }
                }
                t.gestartet = true;
                geaendert();
                tabLive.setSelected(true);
            }, "prim");
            start.setDisable(!mind);
            startLeiste.getChildren().add(start);
            if (!mind) startLeiste.getChildren().add(Ui.label("Start ab Mindeststärke (" + sys.mindeststaerke() + " Spieler je Mannschaft).", "muted"));
            if (!t.doppelAufgedeckt) startLeiste.getChildren().add(Ui.label("Die Doppel sind noch verdeckt – HSP deckt sie spätestens beim ersten Doppel auf.", "muted"));
        } else {
            startLeiste.getChildren().add(Ui.fest("Spieltag gestartet", "chip", "lauf"));
            startLeiste.getChildren().add(Ui.knopf("Zur Live-Erfassung", () -> tabLive.setSelected(true), "prim"));
        }
    }

    private void verschiebe(Mannschaft m, boolean heim, int pos, int richtung) {
        List<Spieler> l = m.einzel(t.system(), heim);
        List<Integer> ids = new ArrayList<>();
        for (Spieler s : l) ids.add(s.id);
        int ziel = pos + richtung;
        if (ziel < 0 || ziel >= ids.size()) return;
        Integer x = ids.get(pos);
        ids.set(pos, ids.get(ziel));
        ids.set(ziel, x);
        m.freieFolge.clear();
        m.freieFolge.addAll(ids);
        geaendert();
        aktualisiereAufstellung();
    }

    private Node doppelZeile(Mannschaft m, boolean heim, int i, List<Spieler> wahl) {
        int[] d = m.doppel.get(i);
        ComboBox<Spieler> a = spielerWahl(wahl, m.spieler(d[0]));
        ComboBox<Spieler> b = spielerWahl(wahl, m.spieler(d[1]));
        Label pz = Ui.fest("", "muted");
        Runnable setze = () -> {
            d[0] = a.getValue() == null ? 0 : a.getValue().id;
            d[1] = b.getValue() == null ? 0 : b.getValue().id;
            geaendert();
            aktualisiereAufstellung();
        };
        a.setOnAction(e -> setze.run());
        b.setOnAction(e -> setze.run());
        boolean gesperrt = t.doppelGesperrt();
        a.setDisable(gesperrt);
        b.setDisable(gesperrt);
        if (t.system().platzziffer()) {
            int p = m.platzziffer(t.system(), heim, d);
            pz.setText(p == 0 ? "PZ –" : "PZ " + p);
        }
        HBox.setHgrow(a, Priority.ALWAYS);
        HBox.setHgrow(b, Priority.ALWAYS);
        if (m.halbeDoppel(t.system().anzahlDoppel()).contains(i)) {
            (d[0] > 0 ? b : a).getStyleClass().add("falsch");
            pz.setText("Partner fehlt");
            pz.getStyleClass().setAll("label", "warn-text");
        }
        return Ui.zeile(8, Ui.fest("Doppel " + (i + 1), "h3"), a, Ui.fest("/"), b, pz);
    }

    private ComboBox<Spieler> spielerWahl(List<Spieler> wahl, Spieler wert) {
        ComboBox<Spieler> c = new ComboBox<>();
        c.getItems().add(null);
        c.getItems().addAll(wahl);
        if (wert != null && !wahl.contains(wert)) c.getItems().add(wert);
        c.setValue(wert);
        c.setMaxWidth(Double.MAX_VALUE);
        c.setMinWidth(120);
        c.setPromptText("frei");
        javafx.util.Callback<javafx.scene.control.ListView<Spieler>, ListCell<Spieler>> f = lv -> new ListCell<>() {
            @Override
            protected void updateItem(Spieler s, boolean leer) {
                super.updateItem(s, leer);
                setText(leer ? null : s == null ? "frei" : s.kurz());
            }
        };
        c.setCellFactory(f);
        c.setButtonCell(f.call(null));
        return c;
    }

    // =====================================================================================
    // Unter-Reiter „Live-Erfassung“
    // =====================================================================================

    private Node live() {
        fuelleFolge();
        fuelleZaehler();
        Label hilfe = Ui.label("Sätze eingeben als „11:7“ oder kurz „7“ (Heim gewinnt 11:7) bzw. „-7“ (Gast gewinnt 7:11). "
                + "„Weiteres“ › „läuft“ markiert ein begonnenes Spiel, „Punkt für Punkt“ öffnet den Zähler – jeder Punkt geht sofort an die Live-Seite.", "muted");
        // 0.3.0 (#8): Zähler bleiben oben stehen, nur die Spielfolge scrollt
        VBox folgeKarte = Ui.karte(Ui.label("Spielfolge", "h2"), hilfe, folgeBox);
        VBox liste = new VBox(folgeKarte);
        liste.setPadding(new Insets(0, 24, 24, 24));
        VBox oben = new VBox(10, zaehlerBox);
        oben.setPadding(new Insets(6, 24, 10, 24));
        // bei kleinem Fenster nehmen die Zähler höchstens gut die Hälfte der Höhe ein (dann scrollen sie selbst)
        javafx.scene.control.ScrollPane obenScroll = new javafx.scene.control.ScrollPane(oben);
        obenScroll.setFitToWidth(true);
        obenScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        obenScroll.prefViewportHeightProperty().bind(oben.heightProperty());
        obenScroll.maxHeightProperty().bind(wurzel.heightProperty().multiply(0.55));
        obenScroll.setMinHeight(0);
        BorderPane v = new BorderPane();
        v.setTop(obenScroll);
        v.setCenter(Ui.scroll(liste));
        starteUhr();
        if (!t.gestartet) {
            VBox n = new VBox(6, Ui.label("Der Spieltag ist noch nicht gestartet.", "h2"),
                    Ui.label("Ergebnisse lassen sich trotzdem eintragen. Mit „Spieltag starten“ (Unter-Reiter „Aufstellung“) "
                            + "werden unbesetzte Plätze kampflos gewertet."),
                    Ui.leiste(Ui.knopf("Zur Aufstellung", () -> tabAuf.setSelected(true))));
            n.getStyleClass().add("note");
            oben.getChildren().add(0, n);
        }
        return v;
    }

    /** 0.3.0 (#10): einmal je Sekunde den Auszeit-Countdown erneuern, solange eine Auszeit läuft. */
    private void starteUhr() {
        if (uhr != null) uhr.stop();
        uhr = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> {
            if (wurzel.getScene() == null) {
                uhr.stop();
                return;
            }
            long jetzt = System.currentTimeMillis();
            boolean laeuft = false;
            for (Spiel x : aktive) laeuft |= x.auszeitRest('A', jetzt) > 0 || x.auszeitRest('B', jetzt) > 0
                    || (x.auszeitSeitA != 0 && jetzt - x.auszeitSeitA < 62_000) || (x.auszeitSeitB != 0 && jetzt - x.auszeitSeitB < 62_000);
            if (laeuft) fuelleZaehler();
        }));
        uhr.setCycleCount(javafx.animation.Animation.INDEFINITE);
        uhr.play();
    }

    /** Name mit Aufschlagpunkt und Auszeit-Zeichen (Zähler und Spielfolge). */
    private Node nameMitZeichen(Spiel s, char seite, String name, String klasse) {
        HBox h = new HBox(6);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMaxWidth(Region.USE_PREF_SIZE);
        h.setMinWidth(Region.USE_PREF_SIZE);
        if (s.live()) {
            Label dot = Ui.fest("●", "aufschlag");
            dot.setVisible(s.aufschlag() == seite);
            dot.setTooltip(new Tooltip("Aufschlag"));
            h.getChildren().add(dot);
        }
        h.getChildren().add(Ui.fest(name, klasse));
        long jetzt = System.currentTimeMillis();
        int rest = s.auszeitRest(seite, jetzt);
        int satz = seite == 'A' ? s.auszeitA : s.auszeitB;
        if (rest > 0) {
            h.getChildren().add(Ui.fest("⏱ Auszeit läuft " + rest / 60 + ":" + String.format("%02d", rest % 60), "auszeit-laeuft"));
        } else if (satz > 0) {
            h.getChildren().add(Ui.fest("Auszeit Satz " + satz, "auszeit"));
        }
        return h;
    }

    private void fuelleFolge() {
        folgeBox.getChildren().clear();
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(0);
        String[] kopf = {"Nr.", "Paarung", "Heim", "Gast", "1.", "2.", "3.", "4.", "5.", "Ergebnis", "Tisch", ""};
        for (int i = 0; i < kopf.length; i++) g.add(Ui.fest(kopf[i], "h3"), i, 0);
        int r = 1;
        int sieg = t.system().siegpunkte();
        for (Spiel s : t.spiele) {
            boolean aus = t.nichtAusgetragen(s);
            List<Node> zellen = new ArrayList<>();
            zellen.add(Ui.fest(String.valueOf(s.nr), "muted"));
            zellen.add(Ui.fest(s.paarung.code(), "ergebnis"));
            String nh = t.name(s, true);
            String ng = t.name(s, false);
            zellen.add(nh.isEmpty() ? Ui.fest("–") : nameMitZeichen(s, 'A', nh, "x"));
            zellen.add(ng.isEmpty() ? Ui.fest("–") : nameMitZeichen(s, 'B', ng, "x"));
            if (aus) {
                Label l = Ui.fest("nicht ausgetragen (Spielende nach dem " + sieg + ". Punkt)", "muted");
                g.add(zellen.get(0), 0, r);
                g.add(zellen.get(1), 1, r);
                g.add(zellen.get(2), 2, r);
                g.add(zellen.get(3), 3, r);
                g.add(l, 4, r, 8, 1);
                r++;
                continue;
            }
            char w = t.sieger(s);
            boolean kl = w != 0 && t.kampflosGewertet(s);
            List<TextField> felder = new ArrayList<>();
            for (int k = 0; k < 5; k++) {
                TextField f = new TextField(k < s.saetze.size() ? s.saetze.get(k)[0] + ":" + s.saetze.get(k)[1] : "");
                f.setPrefWidth(52);
                f.setMinWidth(52);
                f.getStyleClass().add("satz");
                f.setDisable(s.live() || kl);
                felder.add(f);
                zellen.add(kl ? null : f);
            }
            if (kl) g.add(Ui.fest("kampflos", "muted"), 4, r, 5, 1);
            for (TextField f : felder) {
                f.focusedProperty().addListener((o, a, n) -> {
                    if (!n) uebernimmSaetze(s, felder);
                });
                f.setOnAction(e -> uebernimmSaetze(s, felder));
            }
            Label erg = Ui.fest(w == 0 ? (s.live() ? "live · " + s.laufend[0] + ":" + s.laufend[1] : s.begonnen ? "läuft" : "")
                    : (kl ? (w == 'A' ? "3:0" : "0:3") : s.saetzeA() + ":" + s.saetzeB()),
                    w == 'A' ? "sieg-a" : w == 'B' ? "sieg-b" : "muted");
            zellen.add(erg);
            TextField tisch = new TextField(s.tisch);
            tisch.setPrefWidth(44);
            tisch.setMinWidth(44);
            tisch.textProperty().addListener((o, a, n) -> {
                s.tisch = n.strip();
                app.geaendert(t);
            });
            zellen.add(tisch);
            javafx.scene.control.CheckMenuItem laeuft = new javafx.scene.control.CheckMenuItem("läuft (am Tisch begonnen)");
            laeuft.setSelected(s.begonnen && w == 0);
            laeuft.setDisable(w != 0 || s.live());
            laeuft.setOnAction(e -> {
                s.begonnen = laeuft.isSelected();
                geaendert();
                fuelleFolge();
            });
            int im = aktive.indexOf(s);
            Button pfp = Ui.knopf(im >= 0 ? "im Zähler " + (im + 1) : "Punkt für Punkt", () -> {
                if (aktive.contains(s) || aktive.size() >= MAX_ZAEHLER) return;
                aktive.add(s);
                fuelleZaehler();
                fuelleFolge();
            });
            if (im >= 0) pfp.getStyleClass().add("im-zaehler");
            boolean voll = im < 0 && aktive.size() >= MAX_ZAEHLER;
            pfp.setDisable(w != 0 || t.frei(s, true) || t.frei(s, false) || voll);
            if (voll) {
                javafx.scene.control.Tooltip.install(pfp, new Tooltip("Höchstens drei Zähler gleichzeitig – erst einen schließen"));
            }
            MenuButton mehr = new MenuButton("Weiteres");
            mehr.setMinWidth(Region.USE_PREF_SIZE);
            MenuItem kh = new MenuItem("Heim gewinnt kampflos");
            kh.setOnAction(e -> kampflos(s, 'A'));
            MenuItem kg = new MenuItem("Gast gewinnt kampflos");
            kg.setOnAction(e -> kampflos(s, 'B'));
            MenuItem zu = new MenuItem("Ergebnis löschen");
            zu.setOnAction(e -> {
                if (app.frage("Ergebnis löschen?", "Spiel " + s.nr + " (" + s.paarung.code() + "): alle Sätze und Punkte werden gelöscht.", "Löschen")) {
                    s.zuruecksetzen();
                    aktive.remove(s);
                    geaendert();
                    fuelleZaehler();
                    fuelleFolge();
                }
            });
            mehr.getItems().addAll(laeuft, new javafx.scene.control.SeparatorMenuItem(), kh, kg, zu);
            pfp.setVisible(w == 0);
            zellen.add(Ui.zeile(6, pfp, mehr));
            for (int i = 0; i < zellen.size(); i++) if (zellen.get(i) != null) g.add(zellen.get(i), i, r);
            HBox hintergrund = new HBox();
            hintergrund.getStyleClass().add("zeile");
            if (s.live()) hintergrund.getStyleClass().add("live");
            else if (s.begonnen && w == 0) hintergrund.getStyleClass().add("lauf");
            g.add(hintergrund, 0, r, zellen.size(), 1);
            hintergrund.toBack();
            GridPane.setMargin(zellen.get(0), new Insets(5, 0, 5, 6));
            r++;
        }
        javafx.scene.control.ScrollPane quer = new javafx.scene.control.ScrollPane(g);
        quer.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        quer.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        quer.setFitToHeight(true);
        quer.minViewportHeightProperty().bind(g.heightProperty());
        quer.setMinWidth(0);
        folgeBox.getChildren().add(quer);
    }

    private void kampflos(Spiel s, char seite) {
        s.zuruecksetzen();
        s.kampflos = seite;
        aktive.remove(s);
        geaendert();
        fuelleZaehler();
        fuelleFolge();
    }

    private void uebernimmSaetze(Spiel s, List<TextField> felder) {
        if (s.live()) return;
        List<int[]> neu = new ArrayList<>();
        boolean fehler = false;
        for (TextField f : felder) {
            f.getStyleClass().remove("falsch");
            String x = f.getText().strip();
            if (x.isEmpty()) continue;
            int[] v = Spiel.leseSatz(x);
            if (v == null) {
                f.getStyleClass().add("falsch");
                fehler = true;
            } else {
                neu.add(v);
            }
        }
        if (fehler) {
            app.meldung("Ungültiger Satz – erlaubt sind z. B. 11:7, 12:10, 7 oder -7.");
            return;
        }
        // nicht mehr als zum Sieg nötig
        int a = 0;
        int b = 0;
        List<int[]> gueltig = new ArrayList<>();
        for (int[] v : neu) {
            if (a == 3 || b == 3) break;
            gueltig.add(v);
            if (v[0] > v[1]) a++; else b++;
        }
        if (gleich(gueltig, s.saetze)) return;
        s.saetze.clear();
        s.saetze.addAll(gueltig);
        if (!gueltig.isEmpty()) s.begonnen = true;
        s.kampflos = 0;
        geaendert();
        javafx.application.Platform.runLater(this::fuelleFolge);
    }

    private static boolean gleich(List<int[]> x, List<int[]> y) {
        if (x.size() != y.size()) return false;
        for (int i = 0; i < x.size(); i++) if (x.get(i)[0] != y.get(i)[0] || x.get(i)[1] != y.get(i)[1]) return false;
        return true;
    }

    private void fuelleZaehler() {
        zaehlerBox.getChildren().clear();
        aktive.removeIf(x -> t.sieger(x) != 0 && !x.live());
        if (aktive.isEmpty()) return;
        boolean kompakt = aktive.size() >= 3;
        HBox reihe = new HBox(12);
        for (int i = 0; i < aktive.size(); i++) {
            Node k = zaehlerKarte(aktive.get(i), i + 1, kompakt);
            HBox.setHgrow(k, Priority.ALWAYS);
            reihe.getChildren().add(k);
        }
        zaehlerBox.getChildren().add(reihe);
        if (aktive.size() >= MAX_ZAEHLER) {
            zaehlerBox.getChildren().add(Ui.label("Höchstens drei Zähler gleichzeitig – für ein weiteres Spiel erst einen Zähler schließen.", "muted"));
        }
    }

    private Node zaehlerKarte(Spiel s, int nr, boolean kompakt) {
        if (s.laufend == null && s.siegerNachSaetzen() == 0) {
            s.laufend = new int[2];
            s.begonnen = true;
            geaendert();
        }
        String na = t.name(s, true);
        String nb = t.name(s, false);
        // 0.4.0 (#12): kurze Bezeichnung als kleine Überschrift; Namen nur noch über dem Stand und auf den +1-Knöpfen
        String ka = (s.paarung.doppel() ? "Doppel" : "Spieler") + " 1";
        String kb = (s.paarung.doppel() ? "Doppel" : "Spieler") + " 2";
        Label kopf = Ui.label("Spiel " + s.nr + " · " + s.paarung.code() + (s.tisch.isBlank() ? "" : " · Tisch " + s.tisch), "h3");
        Label saetze = Ui.label("Satz " + (s.saetze.size() + 1) + (s.saetze.isEmpty() ? "" : " · Sätze " + s.saetzeText()), "muted");
        Label pa = Ui.fest(s.laufend == null ? "–" : String.valueOf(s.laufend[0]), kompakt ? "zaehler-klein" : "zaehler");
        Label pb = Ui.fest(s.laufend == null ? "–" : String.valueOf(s.laufend[1]), kompakt ? "zaehler-klein" : "zaehler");
        // 0.4.1: Zählknöpfe etwa 75 % so groß wie bisher
        Button plusA = Ui.knopf("+1 " + na, () -> punkt(s, 'A'), "prim", kompakt ? "zaehl-klein" : "zaehl");
        Button plusB = Ui.knopf("+1 " + nb, () -> punkt(s, 'B'), "prim", kompakt ? "zaehl-klein" : "zaehl");
        for (Button x : List.of(plusA, plusB)) {
            x.setWrapText(true);
            x.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            x.setAlignment(Pos.CENTER);
            x.setMinWidth(0);
            x.setMaxWidth(Double.MAX_VALUE);
            x.setMinHeight(Region.USE_PREF_SIZE);
            HBox.setHgrow(x, Priority.ALWAYS);
        }
        VBox seiteA = new VBox(2, Ui.fest(ka.toUpperCase(), "seiten-titel"), nameMitZeichen(s, 'A', na, "h2"), pa);
        VBox seiteB = new VBox(2, Ui.fest(kb.toUpperCase(), "seiten-titel"), nameMitZeichen(s, 'B', nb, "h2"), pb);
        seiteA.setAlignment(Pos.CENTER);
        seiteB.setAlignment(Pos.CENTER);
        HBox.setHgrow(seiteA, Priority.ALWAYS);
        HBox.setHgrow(seiteB, Priority.ALWAYS);
        HBox stand = new HBox(8, seiteA, Ui.fest(":", kompakt ? "zaehler-klein" : "zaehler"), seiteB);
        stand.setAlignment(Pos.CENTER);
        HBox knoepfe = new HBox(10, plusA, plusB);

        ToggleGroup g = new ToggleGroup();
        ToggleButton ea = new ToggleButton(ka);
        ToggleButton eb = new ToggleButton(kb);
        HBox seg = Ui.segmente(g, ea, eb);
        if (s.ersterAufschlag == 'A') g.selectToggle(ea);
        else if (s.ersterAufschlag == 'B') g.selectToggle(eb);
        // 0.4.0: bleibt änderbar – bei einem Fehler umstellen, der Aufschlag wird ab dem aktuellen Stand neu berechnet
        boolean begonnen = s.laufend != null && s.laufend[0] + s.laufend[1] > 0;
        g.selectedToggleProperty().addListener((o, a, n) -> {
            if (n == null) return;
            s.ersterAufschlag = n == ea ? 'A' : 'B';
            geaendert();
            fuelleZaehler();
            fuelleFolge();
        });
        long jetzt = System.currentTimeMillis();
        Button ausA = Ui.knopf("Auszeit " + ka, () -> {
            s.auszeit('A', System.currentTimeMillis());
            geaendert();
            fuelleZaehler();
            fuelleFolge();
        });
        ausA.setDisable(s.auszeitA > 0);
        Button ausB = Ui.knopf("Auszeit " + kb, () -> {
            s.auszeit('B', System.currentTimeMillis());
            geaendert();
            fuelleZaehler();
            fuelleFolge();
        });
        ausB.setDisable(s.auszeitB > 0);
        Button zurueck = Ui.knopf(kompakt ? "Punkt zurück" : "Letzten Punkt zurück", () -> {
            s.punktZurueck();
            geaendert();
            fuelleZaehler();
            fuelleFolge();
        });
        // 0.4.1: Schließen als kleines ✕ oben rechts in der Kachel
        Button schliessen = Ui.knopf("✕", () -> {
            if (s.laufend != null && s.laufend[0] + s.laufend[1] == 0 && s.saetze.isEmpty()) s.laufend = null;
            aktive.remove(s);
            geaendert();
            fuelleZaehler();
            fuelleFolge();
        });
        FlowPane aufschlag = Ui.leiste(Ui.fest(kompakt ? "Erster Aufschlag:" : "Erster Aufschlag im Satz:"), seg);
        if (!kompakt) aufschlag.getChildren().add(Ui.label(begonnen
                ? "bei einem Fehler umstellen – der Aufschlag wird ab dem aktuellen Stand neu berechnet"
                : "danach Wechsel alle 2 Punkte, ab 10 : 10 nach jedem Punkt", "muted"));
        schliessen.getStyleClass().add("schliessen-x");
        schliessen.setTooltip(new Tooltip("Zähler schließen"));
        schliessen.setAccessibleText("Zähler schließen");
        FlowPane titelLeiste = Ui.leiste(Ui.fest("● live · Zähler " + nr, "chip", "live"), kopf);
        HBox.setHgrow(titelLeiste, Priority.ALWAYS);
        titelLeiste.setMinWidth(0);
        HBox titel = new HBox(8, titelLeiste, schliessen);
        titel.setAlignment(Pos.TOP_LEFT);
        VBox k = Ui.karte(titel, saetze, stand, knoepfe, aufschlag, Ui.leiste(ausA, ausB, zurueck));
        k.getStyleClass().add("zaehler-karte");
        k.setMinWidth(260);
        k.setPrefWidth(kompakt ? 330 : 480);
        return k;
    }

    private void punkt(Spiel s, char seite) {
        s.punkt(seite);
        geaendert();
        if (s.siegerNachSaetzen() != 0) {
            aktive.remove(s);
            app.meldung("Spiel " + s.nr + " beendet: " + s.saetzeA() + ":" + s.saetzeB() + " (" + s.saetzeText() + ").");
        }
        fuelleZaehler();
        fuelleFolge();
    }

}
