# ZWISCHENSTAND – HSP

Stand 12.12.2026: Version 0.4.1.

Bauen (Sitzung): `/home/claude/work/hsp-build.sh` (kompiliert gegen fat-linux, Tests mit JUnit-Ersatz),
Pakete: `/home/claude/work/hsp-pack.sh x.y.z` (JREs aus den HTS-Paketvorlagen /home/claude/rel112),
Version an drei Stellen: HspApp.VERSION, pom.xml, /home/claude/work/hsp-manifest.txt. Screenshots:
/home/claude/work/hspshot/run.sh <Breite> <Höhe> l|d (Demo-Spieltag, Ausgabe in out/).
Release-Link: `python3 -I /home/claude/work/relurl-hsp.py x.y.z`.

## Umgesetzt in 0.4.1

#14 Zähler: +1-Knöpfe .zaehl (16,5 px / 42 px) bzw. .zaehl-klein (12,5 px / 35 px) statt gross/mittel; Schließen als
„✕“ (.schliessen-x, Tooltip „Zähler schließen“) oben rechts in der Titelzeile der Kachel, unten entfallen.

## Umgesetzt in 0.4.0

#11 Kopf des Spieltags (SpieltagView.wurzel: Zurück-Link-Knopf „zurueck-link“, Titelzeile, Werkzeugleiste mit
Trennlinie; aktionen rechtsbündig, Kapsel „kapsel“ mit CheckBox als Schalter „schalter“ + Link kopieren/QR-Code);
#12 Zähler: kleine Überschrift „Spieler/Doppel 1/2“ (.seiten-titel), Namen nur über dem Stand und auf +1 (zentriert,
umbrechend), Erster Aufschlag/Auszeit mit kurzer Bezeichnung; #13 „Erster Aufschlag“ bleibt nach dem ersten Punkt
änderbar (Spiel.aufschlag rechnet ab aktuellem Stand neu). Screenshots: Schritt „liveein“ (run.sh schreibt
live.adresse). Tests 21. nuScore (#9) auf Wunsch des Nutzers nicht in 0.4.0, jetzt Feature-Sammlung 0.5.0.

## Umgesetzt in 0.3.0

#7 bis zu drei Zähler (SpieltagView.aktive, MAX_ZAEHLER = 3, kompakte Karten ab drei); #8 Zähler oben fest (eigene
ScrollPane, höchstens 55 % der Höhe), Spielfolge scrollt; #10 HSP-Teil: Spiel.auszeit/auszeitRest/auszeitSeitA/B
(gespeichert), Countdown per Timeline, Aufschlagpunkt und Auszeit-Zeichen in Zähler und Spielfolge, Live-JSON auszeitA/B
+ auszeitSeitA/B; #6 QR-Code (de.hsp.web.QrCode aus HTS, Dialog mit Canvas, report.QrAushang A4); #5 HSP-Teil:
Live-JSON „satzliste“. Anzeige auf der Live-Seite (#5, #10, Farben) baut HTS (HTS-Feature-Sammlung 3–5). Tests 20.

## Umgesetzt in 0.2.0

Spielbericht nach den drei Formularen (Spielbericht.formular: HTTV hoch, Braunschweiger quer, Bundessystem quer;
gemeinsame Tabellen-Zeichnung mit Zellen, Spannen, Farben, Schrift wird bei Platzmangel kleiner statt abgekürzt);
#2 Programmsymbol (Ressourcen hsp-16…256.png, Fenster und Kopf, Pakete HSP.png/.ico/.icns, OFL-Montserrat.txt);
#3 Mannschaft.halbeDoppel/moeglicheDoppel/doppelFehlen/wenigerDoppel, kein Aufrücken bei halbem Doppel,
Spieltag.aufgerufen (kampflos erst, wenn alle Spiele davor begonnen haben), Rückfrage beim Start, rote Markierung;
#4 Spieltag.aufdeckenFallsNoetig beim ersten Doppel, „Beide aufdecken“ jederzeit. Tests 17.

## Umgesetzt in 0.1.0

Programmgerüst (Reiter Spieltag/Webserver/Ausrichter/Programm, hell/dunkel), Spieltage-Liste mit Suche, Unter-Reiter
Spiel/Aufstellung/Live-Erfassung; alle Spielsysteme mit Spielfolge (DTTB-WO E 6 bzw. Spielformulare), Spielende,
Unentschieden; Aufstellungsregeln (Ergänzung 5: Meldungsreihenfolge, Ersatz hinten, anwesend, Platzziffer,
zu wenige Doppel, kein Spieler in zwei Doppeln, verdeckte Abgabe/Aufdecken, Sperren, Mindeststärke, Regelprüfung);
Live-Erfassung Satzergebnis und Punkt für Punkt (Aufschlag, Auszeit, Punkt zurück), kampflos, nicht ausgetragen;
Spielbericht-PDF (einheitliches A4-Layout); Live-Übertragung PUT/DELETE /api/spieltage/<ID> mit Nachholen von
Löschungen (#1, nur Direktlink, keine Liste). Tests: 15 (Modell, Zufall 2000 Spieltage, PDF, Live mit Testserver).

## Feature-Sammlung für 0.5.0 (für „kompilieren“ verfügbar – wird beim nächsten „kompilieren“ komplett umgesetzt)

(Nutzer 19.12.2026: Feature-Sammlung = alles, was beim „kompilieren“ umgesetzt wird; zurückgestellte Punkte stehen im
Backlog darunter.)

1. NUSCORE AUTOMATISCH AUSFÜLLEN (Nutzer 12.12.2026, Issue #9; laut Nutzer duldet der Verband das): Im Unter-Reiter
   „Spiel“ Felder „nuScore-Spielcode“ (bzw. Link zur Partie) und die PINs beider Mannschaften. HSP überträgt
   Aufstellung und Ergebnisse per eingebautem Browser (Automatisierung der nuScore-Web-App wie ein Mensch: Spielcode
   laden, PIN, Aufstellung wählen, Sätze je Spiel eintragen) – laufend oder nach Spielende. ABSENDEN/UNTERSCHREIBEN
   BLEIBT BEIM MENSCHEN: nach Spielende Knopf „nuScore zum Unterschreiben aufrufen“ öffnet die ausgefüllte Partie im
   Browser, beide Mannschaftsführer prüfen und unterschreiben dort selbst. PINs nur vorübergehend: verschlüsselt bzw.
   nur im Arbeitsspeicher/separater Datei bis Spielende, danach automatisch gelöscht (nie in spieltage.json, nie im
   Spielbericht, nie an den Live-Server). Namensabgleich mit der nuScore-Meldung (bei Abweichung nachfragen).
   Bricht die Automatisierung ab (nuScore geändert, offline), klare Meldung und Übertragungshilfe als Ersatz:
   Ansicht in nuScore-Reihenfolge zum Abtippen. Technik: Playwright/Chromium wäre zu groß fürs Paket – prüfen,
   ob JavaFX-WebView reicht (eingebettet, ohne Zusatz) oder der Standardbrowser mit Hilfsskript.

## Backlog – NICHT kompilieren (Nutzer 19.12.2026: bei keinem „kompilieren“ berücksichtigen, bis ein Punkt ausdrücklich in die Feature-Sammlung geholt wird)

(derzeit leer)

## Erledigt aus der Feature-Sammlung 0.4.0 (Text zum Nachlesen)

2. KOPF DES SPIELTAGS NEU ORDNEN (Nutzer 12.12.2026, Issue #11, Vorschlag im Design-Canvas): „Alle Spieltage“ als
   schlichter Zurück-Link oben links über dem Titel; Titel/Angaben links, Stand rechts wie bisher; darunter
   Werkzeugleiste mit Trennlinie: Reiter links, rechts „Spielbericht (PDF)“ und eine Kapsel „Live übertragen“
   (Schalter statt Häkchen) | „Link kopieren“ | „QR-Code“ (ohne Live nur der Schalter; fehlt die Server-Adresse,
   Hinweis daneben). Alles gleich hoch und mittig; bei Platzmangel rutscht die rechte Gruppe als Ganzes rechtsbündig
   in die nächste Zeile, nichts mit „…“ kürzen. Prüfen bei 1093 × 614 und 911 × 512, hell und dunkel.
3. ZÄHLER: KLEINE ÜBERSCHRIFT STATT NAMEN AUF DEN KNÖPFEN (Nutzer 12.12.2026, Issue #12, Variante A im Canvas):
   Über dem Namen jeder Seite klein „Doppel 1“ / „Doppel 2“ bzw. im Einzel „Spieler 1“ / „Spieler 2“ (links Heim,
   rechts Gast); Name über dem Punktstand (Aufschlagpunkt und Auszeit-Zeichen wie bisher). NUR der +1-Knopf trägt
   den Namen („+1 Testing / Hestin“; beide Knöpfe gleich breit, lange Namen umbrechen statt „…“, Nutzer 12.12.2026);
   alle anderen Knöpfe nur mit der kurzen Bezeichnung: „Erster Aufschlag: Doppel 1 | Doppel 2“,
   „Auszeit Doppel 1“ / „Auszeit Doppel 2“ (Einzel: „Spieler 1/2“). Für 1–3 Zähler, hell und dunkel, 1093 × 614 und
   911 × 512 prüfen.
4. (Fehler, Issue #13) „Erster Aufschlag“ nach dem ersten Punkt nicht mehr änderbar – jetzt korrigierbar.

## Erledigt aus der Feature-Sammlung 0.3.0 (Text zum Nachlesen)

1. LIVE-SEITE: SÄTZE WIE BEI HTS ALS SPIELKARTE (Nutzer 11.12.2026, Issue #5): Statt „11:5, 11:3“ als Text je Spiel
   eine Karte wie auf der HTS-Live-Seite – Heim und Gast untereinander, Sieger hellgrün/fett, je Satz eine Spalte
   (gewonnene Punkte fett), rechts die Sätze groß; Fußzeile „Spiel n · A1 – B2“ bzw. „läuft · Tisch n“ / „● live ·
   Satz 3“ mit aktuellem Punktstand als rote Spalte und Aufschlag ●; kampflos/nicht ausgetragen entsprechend. Handy:
   Karten untereinander; Desktop: Karten im Raster (oder Tabelle mit Satzspalten). HSP schickt zusätzlich
   "satzliste":[[11,5],…]; die Seite selbst baut HTS (de.hts.web.Spieltage) – Eintrag auch in der HTS-Feature-Sammlung.
2. QR-CODE FÜR DEN LIVE-LINK (Nutzer 11.12.2026, Issue #6): Beim geöffneten Spieltag neben „Link kopieren“ ein Knopf
   „QR-Code“ – Fenster mit großem QR-Code des Direktlinks (zum Abscannen vom Bildschirm) und „QR-Code-Aushang (PDF)“:
   A4-Blatt mit großem QR-Code, Heim – Gast, Liga/Spieltag, Datum, Adresse als Text und Logo des Ausrichters, zum
   Aushängen in der Halle (wie der QR-Code-Aushang in HTS). QR-Erzeugung ohne neue Bibliothek: de.hts.web.QrCode aus
   HTS übernehmen (gleiche Lizenz). Nur sichtbar, wenn „Live übertragen“ an und die Adresse eingetragen ist.
3. BIS ZU DREI ZÄHLER GLEICHZEITIG (Nutzer 12.12.2026, Issue #7, Entwürfe „4 · Vorschlag: zwei Zähler“ und „4 ·
   Vorschlag: drei Zähler“ im Design-Canvas, beide gutgeheißen): Bis zu DREI Spiele „Punkt für Punkt“ zugleich (drei
   Tische), mehr nicht. Bei drei Zählern kompaktere Karten (Knöpfe „Punkt zurück“, „Schließen“). Zwei Zählerkarten nebeneinander
   (bei schmalem Fenster untereinander), je mit „● live · Zähler 1/2“, Spiel/Paarung/Tisch, Satz und Sätzen,
   großem Punktstand mit Aufschlagpunkt, „+1 Name“, Auszeit je Seite, „Letzten Punkt zurück“, „Zähler schließen“.
   In der Spielfolge zeigen beide Spiele rot „im Zähler 1/2“ mit Punktstand; sind beide Zähler belegt, ist
   „Punkt für Punkt“ bei den übrigen Spielen gesperrt, sobald drei Zähler offen sind (Hinweis „erst einen Zähler
   schließen“). Beide Zähler
   übertragen jeden Punkt sofort.
4. SPIELFOLGE SCROLLT FÜR SICH (Nutzer 12.12.2026, Issue #8): Während ein oder zwei Zähler offen sind, bleiben die
   Zähler oben stehen und nur die Spielfolge darunter scrollt (eigene Scrollleiste), damit man beim Erfassen
   die übrigen Spiele sehen und bedienen kann, ohne die Zähler aus dem Blick zu verlieren.
6. AUFSCHLAG UND AUSZEITEN AUF DER LIVE-SEITE (Nutzer 12.12.2026, Issue #10, Entwurf „5 · Vorschlag: Aufschlag und
   Auszeiten auf der Live-Seite“ im Design-Canvas): In der Spielkarte (#5) grüner Punkt vor dem Namen, der gerade
   aufschlägt; „Auszeit Satz n“ als umrandetes Zeichen am Namen (bleibt bis Spielende); während der laufenden Minute
   orange gefüllt „⏱ Auszeit läuft“. HSP schickt zusätzlich je Seite auszeit (Satz) und den Zeitpunkt (auszeitSeit,
   ISO-Zeit), den Aufschlag schickt es schon. Die Anzeige baut der HTS-Live-Server (Eintrag in der HTS-Feature-Sammlung).
   Ergänzung (Nutzer 12.12.2026): AUCH IN HSP AUF DER ERFASSUNGSSEITE (Live-Erfassung) gleich darstellen – in den
   Zählerkarten grüner Aufschlagpunkt am Namen, nach „Auszeit …“ 60 Sekunden „⏱ Auszeit läuft 0:47“ (Countdown, orange),
   danach „Auszeit Satz n“ umrandet am Namen; in der Spielfolge bei den live erfassten Spielen ebenfalls Aufschlagpunkt
   und Auszeit-Zeichen neben den Namen.

## Erledigt aus der Feature-Sammlung 0.2.0 (Text zum Nachlesen)


Spielformulare umgesetzt in 0.2.0; Live-Seite auf dem Server seit HTS 1.19.0.

1. LIVE-SERVER: SEITE „MANNSCHAFTSSPIELTAG“ FÜR HSP (Issue #223, Nutzer 11.12.2026; Design-Canvas
   https://claude.ai/artifact/Y6NZcjhSrzbAiMFf9Agxtz – vom Nutzer 11.12.2026 gutgeheißen): Seite nur per Direktlink (nicht erratbare
   Kennung, noindex, nicht auf der Startseite), Liga/Spieltag/Datum, Heim – Gast mit Siegen/Sätzen/Bällen, Spielfolge
   nach Spielsystem, laufende Spiele, Aufstellungen; Upload mit Ausrichter-Schlüssel (eigene API /api/spieltage/<ID>).
   Das Programm HSP (Hamburger Spieltags-Programm: Reiter Spieltag, Webserver, Ausrichter, Programm; Spielsysteme
   6er Paarkreuz, 4er Bundessystem und Werner-Scheffler, 3er Braunschweiger (4 Varianten) und mod. Swaythling-Cup,
   2er Corbillon-Cup; Aufstellung 2–6 Spieler + Doppel; Live-Erfassung mit Synchronisation) kommt in ein EIGENES
   Git-Projekt (https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm, seit 11.12.2026).
   Ergänzung 11.12.2026: Ergebniserfassung je Spiel wahlweise „Satzergebnis“ (nur Satzstände, Zustand „läuft“) oder
   „Punkt für Punkt“ (Zähler mit „+1“ je Seite, „Letzten Punkt zurück“, Aufschlaganzeige, Satzende bei 11 mit 2 Punkten
   Vorsprung automatisch; jeder Punkt geht sofort an die Live-Seite, Zustand „live“ mit rotem Punkt). Live-Seite zeigt
   „live · 7:5 · Satz 3“ bzw. „läuft · Tisch n“.
   Ergänzung 2: Ein geöffneter Spieltag hat Unter-Reiter „Spiel“ (Liga, Termin, Mannschaften, Spielsystem),
   „Aufstellung“ und „Live-Erfassung“ (plus „← Alle Spieltage“); die Aufstellung steht damit im eigenen Unter-Reiter,
   keine zusätzliche Kurzansicht über der Spielfolge. Punkt für Punkt: „Erster Aufschlag im Satz“ wählbar (mit dem ersten Punkt festgelegt; danach Wechsel
   alle 2 Punkte, ab 10:10 nach jedem Punkt, Anzeige ●). Auszeit je Spieler/Partei („Auszeit Fiedler“, „Auszeit
   Meyer“) – jede Seite einmal je Spiel, danach „Auszeit … genommen (Satz n)“.
   Ergänzung 3: Spielbericht-Export (PDF, A4) nach den Spielformularen des Nutzers (Uploads 11.12.2026; ohne
   Sponsoren-/Verbandslogos, stattdessen Logo des Ausrichters): (a) HTTV-Spielformular hoch für Sechser-Paarkreuz,
   Vierer-Paarkreuz (HTTV-Folge D A1:B2, D A2:B1, 8 Einzel, D A2:B2, D A1:B1) und Swaythling-Cup – benutzte Spalte
   hervorgehoben; (b) Braunschweiger-Formular quer mit vier Spalten 3er-3er (Mod. Schwedisches Liga-System), 4er-3er,
   3er-4er (Braunschweiger), 4er-4er (Mod. Bundessystem), benutzte Spalte rot; (c) Bundessystem-Formular quer.
   Spielende laut Formular: Corbillon 3. Punkt, Swaythling 4., Bundessystem 6., Vierer-Paarkreuz 7., Werner-Scheffler
   8., Sechser-Paarkreuz 9.; Braunschweiger: alle 10 Spiele. Nicht ausgetragene Spiele: „nicht ausgetragen
   (Spielende nach dem n. Punkt)“.
   Ergänzung 4: UNENTSCHIEDEN ist möglich (Systeme mit gerader Spielzahl: Sechser-Paarkreuz 8:8, Vierer-Paarkreuz 6:6,
   Werner-Scheffler 7:7, Bundessystem und Braunschweiger 5:5; nicht bei Swaythling-Cup und Corbillon-Cup). Der Spieltag
   endet dann nach dem letzten Spiel; Anzeige „unentschieden“ in HSP, auf der Live-Seite und im Spielbericht
   („Sieger/Unentschieden“ bzw. Kästchen „unentschieden“).
   Ergänzung 5: AUFSTELLUNGSREGELN nach WO (Abschnitte 4 Einzelaufstellung, 5 Doppelaufstellung) beim Eingeben prüfen:
   Mannschaftsmeldung je Mannschaft (Rang 1.1 …, Ersatzspieler) als Grundlage; Einzel automatisch in Meldungsreihenfolge,
   Ausfall → Aufrücken, Ersatz an letzter Stelle (nicht bei Corbillon- und Swaythling-Cup); Häkchen „anwesend“ (Begrüßung)
   je Spieler; Ausfall (nicht mitgewirkt, nicht anwesend) → Hinweis „falsche Aufstellung“ im Bericht. Einzelaufstellung
   änderbar bis zum ersten Einzel, dann gesperrt; freie letzte Plätze nachbesetzbar, solange kein Spiel dieser Position
   begonnen hat; Mindeststärke zum Start. Doppel: frei, nur im Sechser-Paarkreuz D2/D3 nach Platzziffer (Summe der Plätze;
   gleich → Doppel mit dem höchsten Spieler auf 2), automatisch sortiert; nur zwei Doppel → Plätze 1 und 2 (Paarkreuz) bzw.
   nur ein Doppel → Platz 1 (Bundes-, Werner-Scheffler-System, Braunschweiger 4er-4er); kein Spieler in zwei Doppeln,
   jedes Doppel in derselben Besetzung (Schlussdoppel = Doppel 1); Doppelaufstellung verdeckt abgeben und gleichzeitig
   aufdecken; Doppel änderbar bis zum ersten Doppel (bei Systemen, die mit Einzeln beginnen, bis nach dem letzten Einzel
   davor); Nichtantreten eines bei der Doppelabgabe Anwesenden → Doppel kampflos für den Gegner, sonst Hinweis „falsche
   Aufstellung“. Regelprüfung als Liste mit ✓/! unter der Aufstellung. Was HSP nicht entscheiden kann (z. B.
   Spielberechtigung), nur als Hinweis.

2. SPIELTAG LÖSCHEN = AUCH LIVE LÖSCHEN (Nutzer 11.12.2026): Wird ein Spieltag in HSP gelöscht, entfernt HSP ihn ohne
   Rückfrage auch vom Live-Server (wie bei HTS-Turnieren seit 1.18.0). Ist der Server nicht erreichbar, merkt sich HSP
   das Löschen und holt es bei der nächsten Verbindung nach. KEINE ÜBERSICHT über Spieltage – weder öffentlich noch
   für Ausrichter oder Betreiber (Nutzer 11.12.2026): Ein Spieltag ist nur über seinen direkten Link erreichbar (nicht
   erratbare Kennung, noindex, nicht auf der Startseite); HSP löscht über die Kennung, die es selbst kennt. Server-Seite:
   HTS #223 (DELETE /api/spieltage/<ID> mit Ausrichter-Schlüssel, keine Listen-Abfrage).
3. PROGRAMMSYMBOL (Nutzer 11.12.2026, Vorschlag C aus dem Design-Canvas): HSP-Logo angelehnt an HTS – Schläger-P (roter
   Belag im Bogen des P) und geteilte Linie Heim : Gast. Dateien liegen in dist/symbole (HSP.svg, HSP.png 512 px,
   HSP.ico, HSP.icns; Schrift Montserrat ExtraBold als Umrisse, SIL OFL). Beim Kompilieren: Fenstersymbol
   (stage.getIcons, PNG in den Ressourcen), Logo im Kopf der Oberfläche neben „HSP“, Symbole in die Pakete
   (wie HTS: HSP.png/.ico/.icns), Lizenzhinweis Montserrat in dist/Lizenzen/LIESMICH.txt.
4. BUG: FEHLENDER DOPPELPARTNER → SOFORT KAMPFLOS (Nutzer 11.12.2026, Screenshot): Gast hatte 6 Spieler, aber bei
   Doppel 2 nur „mu / frei“ eingetragen. HSP zählt das als nur zwei vollständige Doppel, schiebt „bist / du“ auf
   Platz 2 und wertet Doppel 3 nach dem Start sofort kampflos 3:0. Regelkonform wäre das nur, wenn wirklich nur zwei
   Doppel möglich sind. Lösung: (a) „Spieltag starten“ bzw. „Doppel verdeckt abgeben“ nur, wenn jede Mannschaft so viele
   vollständige Doppel hat, wie ihre anwesenden Spieler erlauben – sonst Hinweis „Doppel 2: Partner fehlt“ (rote
   Markierung am Auswahlfeld); ausdrücklich „nur zwei Doppel“ bestätigen, wenn gewollt. (b) Ein fehlendes Spiel erst
   kampflos werten, wenn es an der Reihe ist (alle vorherigen Spiele begonnen) bzw. per „Weiteres › kampflos“, nicht
   schon beim Start. (c) Unvollständige Doppel nicht umsortieren, solange die Aufstellung noch offen ist; die Anzeige
   „Spielreihenfolge“ kennzeichnet ein verschobenes Doppel.
5. BUG: DOPPEL BLEIBEN LIVE VERDECKT, OBWOHL SIE SCHON SPIELEN (Nutzer 11.12.2026, Screenshot Live-Seite): „Spieltag
   starten“ und die Erfassung der Doppel gehen, ohne dass „Beide aufdecken“ gedrückt wurde (der Knopf ist nur aktiv,
   wenn beide Mannschaften „verdeckt abgegeben“ haben). Die Live-Seite zeigt dann „Doppel noch verdeckt“, während die
   Doppel laufen; aufdecken geht danach nicht mehr, weil die Doppel gesperrt sind. Lösung: Spätestens beim Start des
   ersten Doppels (läuft, Punkt für Punkt, Satz eingetragen) bzw. bei „Spieltag starten“ deckt HSP beide
   Doppelaufstellungen automatisch auf (Hinweis in der Statuszeile); „Beide aufdecken“ bleibt auch nach Sperre der
   Doppel möglich; „Spieltag starten“ weist darauf hin, wenn noch nicht aufgedeckt ist.
