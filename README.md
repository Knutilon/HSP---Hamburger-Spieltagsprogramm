# HSP – Hamburger Spieltags-Programm

Schwesterprogramm zur [Hamburger Turniersoftware (HTS)](https://github.com/Knutilon/Hamburger-Turniersoftware---HTS):
Mannschaftsspieltage im Tischtennis vorbereiten, die Aufstellung nach Wettspielordnung prüfen, Ergebnisse
satzweise oder Punkt für Punkt erfassen und live auf den HTS-Live-Server übertragen. Am Ende entsteht der
Spielbericht als PDF.

## Stand

Planung. Der Designvorschlag (vom Nutzer am 11.12.2026 gutgeheißen) liegt als Design-Canvas vor:
https://claude.ai/artifact/Y6NZcjhSrzbAiMFf9Agxtz

Die Gegenstelle auf dem Live-Server (Seite „Mannschaftsspieltag“, nur per Direktlink) wird in HTS umgesetzt,
siehe HTS-Issue #223.

## Geplanter Umfang

- Reiter Webserver, Ausrichter, Programm, Spieltag (Unter-Reiter Spiel, Aufstellung, Live-Erfassung)
- Spielsysteme: Sechser-Paarkreuz, Vierer-Paarkreuz (HTTV), Bundessystem, Werner-Scheffler, Braunschweiger
  (3er/4er), Corbillon-Cup, Swaythling-Cup; Unentschieden bei gerader Spielanzahl
- Aufstellungsregeln nach WO Abschnitt 4 und 5 (Meldungsreihenfolge, Platzziffer, verdeckte Doppelabgabe)
- Live-Übertragung: Zustände „läuft“ und „live“, Aufschlag, Auszeiten
- Spielbericht-PDF nach HTTV-Spielformular, Braunschweiger und Bundessystem

## Lizenz

GNU Affero General Public License 3.0, wie HTS (siehe `LICENSE`).
