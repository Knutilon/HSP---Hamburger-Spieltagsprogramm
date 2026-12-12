# HSP – Hamburger Spieltags-Programm

Schwesterprogramm zur [Hamburger Turniersoftware (HTS)](https://github.com/Knutilon/Hamburger-Turniersoftware---HTS):
Mannschaftsspieltage im Tischtennis vorbereiten, die Aufstellung nach Wettspielordnung prüfen, Ergebnisse
satzweise oder Punkt für Punkt erfassen und live auf den HTS-Live-Server übertragen. Am Ende entsteht der
Spielbericht als PDF.

## Neu in 0.4.1

- Zähler: die +1-Knöpfe sind etwa 75 % so groß wie bisher; geschlossen wird ein Zähler mit dem kleinen ✕ oben rechts
  in seiner Kachel – unten bleiben nur Auszeit und „Punkt zurück“, die Spielfolge bekommt mehr Platz.

## Neu in 0.4.0

- Neuer Kopf beim Spieltag: „← Alle Spieltage“ als Link über dem Titel; darunter links die Reiter, rechts
  „Spielbericht (PDF)“ und eine Gruppe aus Schalter „Live übertragen“, „Link kopieren“ und „QR-Code“.
- Zähler: über den Namen klein „Spieler 1 / Spieler 2“ bzw. „Doppel 1 / Doppel 2“; die Namen stehen nur noch über dem
  Stand und auf den großen +1-Knöpfen, „Erster Aufschlag“ und „Auszeit“ nennen die kurze Bezeichnung.
- Aufschlag korrigierbar: „Erster Aufschlag“ bleibt auch nach dem ersten Punkt änderbar; der Aufschlag (Wechsel alle
  2 Punkte, ab 10 : 10 nach jedem Punkt) wird ab dem aktuellen Stand neu berechnet.

## Neu in 0.3.0

- Bis zu drei Spiele gleichzeitig „Punkt für Punkt“: Zählerkarten nebeneinander (Zähler 1 bis 3), in der Spielfolge
  „im Zähler 1 … 3“; mehr als drei gleichzeitig sind gesperrt.
- Die Zähler bleiben oben stehen, nur die Spielfolge darunter scrollt (bei kleinem Fenster nehmen die Zähler höchstens
  gut die Hälfte der Höhe ein).
- Aufschlag und Auszeiten: grüner Aufschlagpunkt am Namen, nach „Auszeit …“ eine Minute Countdown „Auszeit läuft“,
  danach „Auszeit Satz n“ – im Zähler und in der Spielfolge; beides geht auch an die Live-Seite.
- QR-Code zum Live-Link: Knopf „QR-Code“ beim Spieltag, dazu ein A4-Aushang (PDF) für die Halle.
- An die Live-Seite gehen die Sätze zusätzlich als Liste (für die Spielkarten auf dem Live-Server).

## Neu in 0.2.0

- Spielbericht nach den Spielformularen: HTTV-Spielformular (hoch) für Sechser-Paarkreuz, Vierer-Paarkreuz und
  mod. Swaythling-Cup mit grün hervorgehobener Spalte; Braunschweiger System (quer) mit den vier Spalten 3er-3er,
  4er-3er, 3er-4er, 4er-4er, benutzte Spalte rot; Mannschaftsspielformular (quer) für Bundessystem,
  Werner-Scheffler-System und Corbillon-Cup. Oben steht das Logo des Ausrichters.
- Eigenes Programmsymbol (Schläger-P, Heim : Gast) im Fenster, im Kopf der Oberfläche und in den Paketen.
- Doppel: Fehlt bei einem Doppel der Partner, markiert HSP das Feld rot („Partner fehlt“), nichts rückt auf, und
  Abgeben bzw. Starten gehen erst nach dem Ergänzen. Weniger Doppel, als die Spieler erlauben, fragt HSP beim Start nach.
- Unbesetzte Plätze werden erst kampflos gewertet, wenn das Spiel an der Reihe ist – nicht schon beim Start.
- Spätestens beim ersten Doppel deckt HSP beide Doppelaufstellungen auf (auch auf der Live-Seite); „Beide aufdecken“
  geht jederzeit.

## Neu in 0.1.0

- Erste Version mit den Reitern Spieltag, Webserver, Ausrichter und Programm (hell und dunkel).
- Spieltage anlegen, suchen, öffnen und löschen; ein geöffneter Spieltag hat die Unter-Reiter Spiel, Aufstellung
  und Live-Erfassung.
- Spielsysteme mit Spielfolge und Spielende: Sechser-Paarkreuz, Vierer-Paarkreuz (HTTV), Bundessystem,
  Werner-Scheffler-System, Braunschweiger System (3er/3er, 4er/3er, 3er/4er, 4er/4er), mod. Swaythling-Cup,
  Corbillon-Cup; Unentschieden bei gerader Spielzahl.
- Aufstellung nach WO: Mannschaftsmeldung mit Rang, Ersatz und „anwesend“; Einzel automatisch in
  Meldungsreihenfolge (Ersatz hinten, bei Corbillon/Swaythling frei); Doppel mit Platzziffer im Sechser-Paarkreuz;
  verdeckte Doppelabgabe mit „Beide aufdecken“; Sperren ab dem ersten Einzel bzw. Doppel; Regelprüfung mit ✓ und !.
- Live-Erfassung: Sätze kurz eingeben („7“ = 11:7, „-7“ = 7:11) oder Punkt für Punkt mit Aufschlaganzeige,
  Auszeit je Seite und „Letzten Punkt zurück“; kampflose Spiele; nicht mehr nötige Spiele werden als
  „nicht ausgetragen“ gezeigt.
- Spielbericht als PDF mit Aufstellungen, Sätzen, Stand, Ergebnis, Bemerkungen und Logo des Ausrichters.
- Live-Übertragung an den HTS-Live-Server (Direktlink je Spieltag, keine Übersicht); Löschen in HSP löscht auch
  live und wird nachgeholt, wenn der Server nicht erreichbar war. Der Server braucht dafür die Seite
  „Mannschaftsspieltag“ (HTS-Issue #223).

## Starten

Windows: `hsp-<Version>-windows.zip` entpacken und „HSP starten.bat“ ausführen. Linux: `hsp-<Version>-linux.tar.gz`
entpacken und „HSP starten.sh“ ausführen. macOS (M-Chip): `hsp-<Version>-macos.tar.gz` entpacken, beim ersten Mal
Rechtsklick auf „HSP starten.command“ → „Öffnen“. Java ist jeweils enthalten.

Die Daten liegen im Ordner „HSP“ im Benutzerordner (`spieltage.json`, `einstellungen.json`).

## Kurzanleitung

1. **Spieltag › Neuer Spieltag**, im Unter-Reiter **Spiel** Liga, Termin, Mannschaften und Spielsystem eintragen.
2. **Aufstellung:** je Mannschaft die Mannschaftsmeldung erfassen (Name, Rang wie „1.3“, Ersatz, anwesend) und die
   Spieler des Tages ankreuzen. HSP ordnet die Einzel. Doppel wählen, „Doppel verdeckt abgeben“, dann
   „Beide aufdecken“ und „Spieltag starten“.
3. **Live-Erfassung:** Sätze eintragen oder „Punkt für Punkt“ öffnen. Über „Weiteres“ lassen sich Spiele als
   „läuft“ markieren, kampflos werten oder zurücksetzen.
4. **Spielbericht (PDF)** speichern und unterschreiben lassen.
5. Für die Live-Seite im Reiter **Webserver** Adresse und Ausrichter-Schlüssel eintragen, beim Spieltag
   den Schalter „Live übertragen“ einschalten und „Link kopieren“ weitergeben.

## Lizenz

GNU Affero General Public License 3.0 oder später (siehe `LICENSE`, `NOTICE` und `dist/Lizenzen`).
