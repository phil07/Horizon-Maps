## Unreleased

### Improved
- Straßenname auf Android Auto: Ein langer Name steht jetzt auf zwei Zeilen oder wird gekürzt, wenn zwischen den Karten wenig Platz ist. Bisher verschwand er dort.
  EN: Road name on Android Auto: a long name now goes on two lines or is shortened where the cards leave little room. It used to disappear there.
- Aufgeräumtere Bildschirme: Abgeschnittene, gequetschte und überlappende Texte und Knöpfe sind behoben, vor allem auf kleinen Handys, hochkant stehenden Geräten und mit großer Schrift.
  EN: Tidier screens: fixed cut-off, squeezed and overlapping words and buttons, mostly on small phones, upright devices and with large text.
- Weniger Speicherverbrauch: Karte und Fahrt von Android Auto werden nach dem Trennen vollständig freigegeben.
  EN: Less memory used: the map and trip from Android Auto are fully cleared after unplugging.
- Datenschutz: Gesuchte Adressen und Gesprochenes stehen nicht mehr im Geräteprotokoll.
  EN: Privacy: addresses you search for and words you say no longer go into the device log.

### Fixed
- Wer einen Kartendownload startete und sofort wieder stoppte, konnte damit die App zum Absturz bringen.
  EN: Starting a map download and stopping it again at once could close the app.
- Große Offline-Karten lassen sich jetzt auch laden, wenn das Handy eine Sprache mit eigenen Ziffern nutzt, etwa Persisch oder Marathi.
  EN: Large offline maps can now also be downloaded on phones set to a language with its own digits, such as Persian or Marathi.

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
