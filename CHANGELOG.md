## Unreleased

### New
- Töne statt Ansagen: Unter Einstellungen › Ton und Sprache gibt es bei den Ansagen die Auswahl „Ton vor Abbiegungen“. Vor jeder Abbiegung kommt dann nur ein kurzer Ton, Warnungen werden weiter gesprochen.
  EN: Chimes for turns: a new choice for spoken guidance. A short chime before each turn, while warnings are still spoken.
- Android Auto: Während die Navigation im Auto läuft, zeigt das Handy alle kommenden Abbiegungen als Liste. Mit dem Kreuz schließt du sie.
  EN: Android Auto: while the car navigates, the phone lists every turn still to come. The cross puts the list away.
- Ist die nächste Abbiegung noch mindestens fünf Minuten entfernt, steht auf der Abbiegekarte, wie lange es bis dorthin dauert und wann du dort bist.
  EN: When the next turn is five minutes away or more, the turn card says how long that is and when you get there.
- Android Auto: Für den Handy-Akku kannst du jetzt Position und Größe wählen.
  EN: Android Auto: choose where the phone's battery level shows, and its size.

### Improved
- Andere Apps wie Launcher können die Suche direkt öffnen, mit dem leeren Link „geo:0,0?q=“.
  EN: Other apps such as launchers can open the search straight away, with the empty link geo:0,0?q=.

### Fixed
- Android Auto: Das Melden-Dreieck bleibt auch bei Tag gelb.
  EN: Android Auto: the report triangle stays yellow by day too.

## 1.0.246 — 2026-10-28

### Improved in-app updates
- Show the installed and available app versions in the update prompt.
- Display release notes in the update prompt when the release provides them.
- Show download progress as a percentage and downloaded/total megabytes.
- Improve update failure messages, including checksum verification failures, timeouts, and cancellations.
- Only open the APK in a browser when the device has no download service, avoiding a browser fallback that could bypass checksum verification after other download failures.
- Keep update detection working if `version.json` is missing or malformed by falling back to the version number in the release title or notes.

## Historical versions

Earlier builds were published by replacing assets on the single `app` release. Their original release notes and assets may not be recoverable from GitHub Releases. The new versioned-release history starts with the first successful publish using this workflow.
