/*
 * HSP – Hamburger Spieltags-Programm
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hsp;

import de.hsp.model.Speicher;
import de.hsp.model.Spieltag;
import de.hsp.ui.SpieltageView;
import de.hsp.ui.SpieltagView;
import de.hsp.ui.Ui;
import de.hsp.web.LiveServer;
import de.hsp.web.LiveSync;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** HSP – Hamburger Spieltags-Programm: Hauptfenster mit den Reitern Spieltag, Webserver, Ausrichter und Programm. */
public class HspApp extends Application {
    public static final String VERSION = "0.4.1";

    private final Speicher speicher = Speicher.standard();
    private final List<Spieltag> spieltage = new ArrayList<>();
    private Map<String, String> einstellungen;
    private LiveSync live;
    private Stage stage;
    private Scene scene;
    private final BorderPane inhalt = new BorderPane();
    private final Label statuszeile = Ui.label("", "muted");
    private ToggleButton navSpieltag;
    private Spieltag offen;

    public static void main(String[] args) {
        java.util.Locale.setDefault(java.util.Locale.GERMANY);
        launch(args);
    }

    @Override
    public void start(Stage s) {
        stage = s;
        java.util.Locale.setDefault(java.util.Locale.GERMANY);
        einstellungen = speicher.ladeEinstellungen();
        try {
            spieltage.addAll(speicher.ladeSpieltage());
        } catch (IOException | RuntimeException e) {
            fehler("Die gespeicherten Spieltage konnten nicht gelesen werden: " + e.getMessage()
                    + "\nEine Sicherung liegt als spieltage.json.bak im Datenordner " + speicher.ordner() + ".");
        }
        Set<String> offeneLoeschungen = new LinkedHashSet<>();
        for (String id : einstellung("live.loeschen", "").split(",")) if (!id.isBlank()) offeneLoeschungen.add(id.strip());
        live = new LiveSync(() -> new LiveSync.Zugang(einstellung("live.adresse", ""), einstellung("live.schluessel", ""), einstellung("ausrichter.name", "")),
                offeneLoeschungen,
                m -> Platform.runLater(() -> statuszeile.setText(m)),
                ids -> Platform.runLater(() -> {
                    einstellungen.put("live.loeschen", String.join(",", ids));
                    speichereEinstellungen();
                }));
        if (!offeneLoeschungen.isEmpty()) live.anstossen();

        BorderPane root = new BorderPane();
        root.setTop(kopf());
        root.setCenter(inhalt);
        HBox fuss = new HBox(statuszeile);
        fuss.setPadding(new Insets(4, 20, 6, 20));
        root.setBottom(fuss);
        scene = new Scene(root, 1180, 760);
        darstellung();
        s.setTitle("HSP – Hamburger Spieltags-Programm " + VERSION);
        for (int g : new int[] {16, 32, 64, 128, 256}) {                    // 0.2.0 (#2): Programmsymbol
            var in = getClass().getResourceAsStream("/de/hsp/ui/hsp-" + g + ".png");
            if (in != null) s.getIcons().add(new javafx.scene.image.Image(in));
        }
        s.setScene(scene);
        s.setMinWidth(640);
        s.setMinHeight(420);
        zeigeSpieltage();
        s.show();
    }

    private void darstellung() {
        scene.getStylesheets().setAll(getClass().getResource("/de/hsp/ui/hsp.css").toExternalForm());
        if ("dunkel".equals(einstellung("darstellung", "hell"))) {
            scene.getStylesheets().add(getClass().getResource("/de/hsp/ui/hsp-dunkel.css").toExternalForm());
        }
    }

    private Node kopf() {
        ToggleGroup g = new ToggleGroup();
        navSpieltag = new ToggleButton("Spieltag");
        ToggleButton web = new ToggleButton("Webserver");
        ToggleButton aus = new ToggleButton("Ausrichter");
        ToggleButton prog = new ToggleButton("Programm");
        for (ToggleButton t : List.of(navSpieltag, web, aus, prog)) {
            t.setToggleGroup(g);
            t.getStyleClass().setAll("nav");
            t.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        }
        g.selectToggle(navSpieltag);
        g.selectedToggleProperty().addListener((o, a, n) -> {
            if (n == null) {
                g.selectToggle(a);
                return;
            }
            if (n == navSpieltag) {
                if (offen != null && spieltage.contains(offen)) zeigeSpieltag(offen); else zeigeSpieltage();
            } else if (n == web) {
                inhalt.setCenter(Ui.scroll(webserver()));
            } else if (n == aus) {
                inhalt.setCenter(Ui.scroll(ausrichter()));
            } else {
                inhalt.setCenter(Ui.scroll(programm()));
            }
        });
        Label brand = Ui.fest("HSP", "brand");
        Label unter = Ui.label("Hamburger Spieltags-Programm", "muted");
        javafx.scene.image.ImageView logo = new javafx.scene.image.ImageView();
        var in = getClass().getResourceAsStream("/de/hsp/ui/hsp-128.png");
        if (in != null) logo.setImage(new javafx.scene.image.Image(in, 40, 40, true, true));
        logo.setFitWidth(40);
        logo.setFitHeight(40);
        FlowPane nav = new FlowPane(2, 2, navSpieltag, web, aus, prog);
        HBox.setHgrow(nav, Priority.ALWAYS);
        nav.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        HBox h = new HBox(12, logo, new VBox(0, brand, unter), nav);
        h.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        h.getStyleClass().add("app-header");
        return h;
    }

    // ---------- Spieltage ----------

    public List<Spieltag> spieltage() {
        return spieltage;
    }

    public void zeigeSpieltage() {
        offen = null;
        inhalt.setCenter(new SpieltageView(this).wurzel());
    }

    public void zeigeSpieltag(Spieltag t) {
        offen = t;
        if (navSpieltag != null && !navSpieltag.isSelected()) navSpieltag.setSelected(true);
        inhalt.setCenter(new SpieltagView(this, t).wurzel());
    }

    public Spieltag neuerSpieltag() {
        Spieltag t = new Spieltag();
        t.spielort = einstellung("ausrichter.spielort", "");
        t.live = "ja".equals(einstellung("live.standard", "nein"));
        spieltage.add(0, t);
        geaendert(t);
        return t;
    }

    public void loesche(Spieltag t) {
        spieltage.remove(t);
        speichere();
        if (t.live) live.loesche(t.id);
    }

    /** Nach jeder Änderung: speichern und (falls eingeschaltet) live übertragen. */
    public void geaendert(Spieltag t) {
        speichere();
        if (t != null && t.live) live.sende(t, einstellung("ausrichter.name", ""));
    }

    public void liveAus(Spieltag t) {
        live.loesche(t.id);
    }

    private void speichere() {
        try {
            speicher.speichereSpieltage(spieltage);
        } catch (IOException e) {
            statuszeile.setText("Speichern fehlgeschlagen: " + e.getMessage());
        }
    }

    public String liveLink(Spieltag t) {
        String a = einstellung("live.adresse", "");
        return a.isBlank() ? "" : LiveServer.link(a, t);
    }

    public void kopiere(String text) {
        ClipboardContent c = new ClipboardContent();
        c.putString(text);
        Clipboard.getSystemClipboard().setContent(c);
        statuszeile.setText("In die Zwischenablage kopiert: " + text);
    }

    public void meldung(String t) {
        statuszeile.setText(t);
    }

    public Stage stage() {
        return stage;
    }

    public String einstellung(String k, String std) {
        String v = einstellungen.get(k);
        return v == null ? std : v;
    }

    public void setzeEinstellung(String k, String v) {
        einstellungen.put(k, v);
        speichereEinstellungen();
    }

    private void speichereEinstellungen() {
        try {
            speicher.speichereEinstellungen(einstellungen);
        } catch (IOException e) {
            statuszeile.setText("Einstellungen konnten nicht gespeichert werden: " + e.getMessage());
        }
    }

    public Path logo() {
        String p = einstellung("ausrichter.logo", "");
        return p.isBlank() ? null : Path.of(p);
    }

    public void fehler(String t) {
        Alert a = new Alert(Alert.AlertType.ERROR, t, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("HSP");
        a.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        a.showAndWait();
    }

    public boolean frage(String titel, String t, String ja) {
        ButtonType j = new ButtonType(ja, javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType n = new ButtonType("Abbrechen", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, t, j, n);
        a.setHeaderText(titel);
        a.setTitle("HSP");
        a.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        if (scene != null) a.getDialogPane().getStylesheets().setAll(scene.getStylesheets());
        return a.showAndWait().orElse(n) == j;
    }

    // ---------- Reiter Webserver, Ausrichter, Programm ----------

    private TextField feld(String k, String prompt) {
        TextField f = new TextField(einstellung(k, ""));
        f.setPromptText(prompt);
        f.textProperty().addListener((o, a, n) -> setzeEinstellung(k, n.strip()));
        return f;
    }

    private GridPane formular() {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(10);
        javafx.scene.layout.ColumnConstraints c0 = new javafx.scene.layout.ColumnConstraints();
        c0.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.ColumnConstraints c1 = new javafx.scene.layout.ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        c1.setMinWidth(160);
        g.getColumnConstraints().addAll(c0, c1);
        return g;
    }

    private VBox seite(String titel, String unter, Node... n) {
        VBox v = new VBox(14);
        v.setPadding(new Insets(16, 24, 24, 24));
        v.getChildren().add(new VBox(2, Ui.label(titel, "h1"), Ui.label(unter, "muted")));
        v.getChildren().addAll(Arrays.asList(n));
        return v;
    }

    private Node webserver() {
        GridPane g = formular();
        TextField adr = feld("live.adresse", "z. B. https://hts-livescoring.de");
        PasswordField key = new PasswordField();
        key.setText(einstellung("live.schluessel", ""));
        key.setPromptText("Ausrichter-Schlüssel vom Betreiber des Live-Servers");
        key.textProperty().addListener((o, a, n) -> setzeEinstellung("live.schluessel", n.strip()));
        g.addRow(0, Ui.fest("Adresse"), adr);
        g.addRow(1, Ui.fest("Ausrichter-Schlüssel"), key);
        CheckBox std = new CheckBox("Neue Spieltage automatisch live übertragen");
        std.setSelected("ja".equals(einstellung("live.standard", "nein")));
        std.selectedProperty().addListener((o, a, n) -> setzeEinstellung("live.standard", n ? "ja" : "nein"));
        Label erg = Ui.label("", "muted");
        var test = Ui.knopf("Verbindung testen", () -> {
            erg.setText("Prüfe …");
            String a = einstellung("live.adresse", "");
            String k = einstellung("live.schluessel", "");
            Thread th = new Thread(() -> {
                LiveServer.Antwort r = live.server().teste(a, k);
                Platform.runLater(() -> erg.setText(r.meldung()));
            }, "HSP-Test");
            th.setDaemon(true);
            th.start();
        });
        int offenAnz = live.offeneLoeschungen().size();
        Node nach = offenAnz == 0 ? Ui.label("Keine Löschungen offen.", "muted")
                : Ui.leiste(Ui.label(offenAnz + " gelöschte Spieltage warten darauf, auch auf dem Live-Server gelöscht zu werden.", "muted"),
                Ui.knopf("Jetzt nachholen", live::anstossen));
        VBox info = new VBox(6,
                Ui.label("So funktioniert die Live-Seite", "h2"),
                Ui.label("Jeder Spieltag bekommt eine eigene, nicht erratbare Adresse (Reiter „Spieltag“ › „Link kopieren“). "
                        + "Es gibt keine Übersicht über Spieltage – weder öffentlich noch für Ausrichter oder den Betreiber. "
                        + "Wer den Link nicht hat, findet den Spieltag nicht; Suchmaschinen nehmen die Seite nicht auf."),
                Ui.label("Übertragen werden Liga, Termin, Mannschaften, Aufstellung (nur Nachnamen, Doppel erst nach dem Aufdecken), "
                        + "Spielfolge, Sätze und bei „Punkt für Punkt“ jeder Punkt. Die Mannschaftsmeldung mit Rängen bleibt in HSP."),
                Ui.label("Wird ein Spieltag in HSP gelöscht, löscht HSP ihn auch auf dem Live-Server. "
                        + "Ist der Server gerade nicht erreichbar, holt HSP das Löschen später nach."),
                Ui.label("Der Live-Server braucht dafür die Seite „Mannschaftsspieltag“ (HTS-Live-Server ab der Version mit HTS-Issue #223). "
                        + "Ältere Server melden beim Übertragen „kennt Mannschaftsspieltage noch nicht“.", "muted"));
        info.getStyleClass().add("note");
        return seite("Webserver", "Live-Übertragung auf den HTS-Live-Server",
                Ui.karte(g, std, Ui.leiste(test, erg)), Ui.karte(Ui.label("Offene Löschungen", "h2"), nach), info);
    }

    private Node ausrichter() {
        GridPane g = formular();
        g.addRow(0, Ui.fest("Name des Ausrichters"), feld("ausrichter.name", "Verein, der den Spieltag ausrichtet"));
        g.addRow(1, Ui.fest("Spielort (Vorschlag)"), feld("ausrichter.spielort", "Halle und Anschrift, wird bei neuen Spieltagen eingetragen"));
        Label logo = Ui.label(einstellung("ausrichter.logo", "").isBlank() ? "Kein Logo gewählt." : einstellung("ausrichter.logo", ""), "muted");
        var waehlen = Ui.knopf("Logo wählen", () -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Logo des Ausrichters (PNG oder JPG)");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Bilder", "*.png", "*.jpg", "*.jpeg"));
            var f = fc.showOpenDialog(stage);
            if (f != null) {
                setzeEinstellung("ausrichter.logo", f.getAbsolutePath());
                logo.setText(f.getAbsolutePath());
            }
        });
        var weg = Ui.knopf("Logo entfernen", () -> {
            setzeEinstellung("ausrichter.logo", "");
            logo.setText("Kein Logo gewählt.");
        });
        g.addRow(2, Ui.fest("Logo"), new VBox(6, Ui.leiste(waehlen, weg), logo));
        return seite("Ausrichter", "Erscheint im Spielbericht und auf der Live-Seite", Ui.karte(g),
                Ui.label("Das Logo steht oben rechts im Spielbericht (PDF). Verbands- und Sponsorenlogos werden nicht übernommen.", "muted"));
    }

    private Node programm() {
        ToggleGroup g = new ToggleGroup();
        ToggleButton hell = new ToggleButton("Hell");
        ToggleButton dunkel = new ToggleButton("Dunkel");
        HBox seg = Ui.segmente(g, hell, dunkel);
        g.selectToggle("dunkel".equals(einstellung("darstellung", "hell")) ? dunkel : hell);
        g.selectedToggleProperty().addListener((o, a, n) -> {
            if (n == null) return;
            setzeEinstellung("darstellung", n == dunkel ? "dunkel" : "hell");
            darstellung();
        });
        Path ordner = speicher.ordner();
        var oeffnen = Ui.knopf("Datenordner öffnen", () -> {
            try {
                Files.createDirectories(ordner);
                getHostServices().showDocument(ordner.toUri().toString());
            } catch (IOException e) {
                meldung("Datenordner nicht erreichbar: " + e.getMessage());
            }
        });
        return seite("Programm", "HSP " + VERSION,
                Ui.karte(Ui.label("Darstellung", "h2"), seg),
                Ui.karte(Ui.label("Daten", "h2"), Ui.label("Spieltage und Einstellungen liegen in " + ordner
                        + " (spieltage.json, mit Sicherung spieltage.json.bak)."), oeffnen),
                Ui.karte(Ui.label("Über HSP", "h2"),
                        Ui.label("HSP – Hamburger Spieltags-Programm, Version " + VERSION + ". Schwesterprogramm zur Hamburger Turniersoftware (HTS)."),
                        Ui.label("Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg. Freie Software unter der GNU Affero General Public License 3.0 "
                                + "(Datei LICENSE.txt). Verwendet JavaFX (GPL 2 mit Classpath-Ausnahme) und Apache PDFBox (Apache License 2.0)."),
                        Ui.knopf("Projektseite öffnen", () -> getHostServices().showDocument("https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm"))));
    }
}
