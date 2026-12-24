# Hinweise für Claude (HSP – Hamburger Spieltags-Programm)

Schwesterprogramm zu HTS (https://github.com/Knutilon/Hamburger-Turniersoftware---HTS). Antworten an den Nutzer auf Deutsch.

## Arbeitsablauf (wie bei HTS)

- Neue Wünsche: als Punkt in die Feature-Sammlung in `ZWISCHENSTAND.md` und als GitHub-Issue (Label „Feature“ bzw.
  „bug“), dann committen und pushen. Umgesetzt wird erst auf „kompilieren“.
- Zwei Listen (Nutzer 19.12.2026): „Feature-Sammlung“ = wird beim „kompilieren“ umgesetzt; „Backlog“ = zurückgestellt,
  NICHT kompilieren, nur auf Zuruf in die Feature-Sammlung holen.
- „kompilieren“: Feature-Sammlung umsetzen, Version hochzählen, bauen, testen, README „Neu in x.y.z“ und
  `ZWISCHENSTAND.md` nachführen, Commit „HSP x.y.z“ (mit „Closes #…“), pushen, Pakete an den Nutzer schicken.
- Releases kann Claude nicht selbst anlegen: dem Nutzer den vorausgefüllten Link
  `https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm/releases/new?tag=vX.Y.Z&target=main&title=HSP%20X.Y.Z&body=…`
  (Text aus „Neu in x.y.z“ plus Download-Hinweis, URL-kodiert) in einem Codeblock nennen; er lädt die Pakete hoch.
- Die Gegenstelle auf dem Live-Server (Seite „Mannschaftsspieltag“) gehört zu HTS (Issue #223).
- Designvorschläge in einen Design-Canvas (aktueller Stand: https://claude.ai/artifact/Y6NZcjhSrzbAiMFf9Agxtz).

- Bau- und Packskripte (`hsp-build.sh`, `hsp-pack.sh`, `relurl-hsp.py`) liegen im HTS-Repository im Ordner `werkzeuge/`
  (Anleitung: `werkzeuge/LIESMICH.md`); in einer neuen Sitzung zuerst dort `einrichten.sh` ausführen.

## Oberfläche

- Texte nie mit „…“ abkürzen; bei Platzmangel umbrechen oder scrollen (wie HTS).
- Prüfen bei 1366 × 768 mit Windows-Skalierung 125 % und 150 %.
- Dunkelmodus immer mitdenken (Nutzer 17.12.2026): jede Änderung hell UND dunkel (hsp-dunkel.css), Screenshots und
  Designvorschläge immer in beiden Fassungen.

## Datenschutz

- Keine echten Spielerdaten (Mannschaftsmeldungen, Spielberichte) ins Repository; für Tests nur erfundene Namen.
- Keine fremden Logos (Verbände, Sponsoren) in Spielbericht-Vorlagen.
