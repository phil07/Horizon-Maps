## Unreleased

### New
- Baustellen- und Sperrungsschilder antippen: Eine Karte zeigt Straße, Entfernung, Länge und, wenn die Quelle es angibt, bis wann es gilt. Du kannst das Schild auch für einen Tag ausblenden. Selbst gesperrte Straßen lassen sich dort wieder freigeben. Auf dem Handy und in Android Auto.
  EN: Tap a roadworks or closure sign: a card shows the road, how far away it is, how long it is and, where the source says, when it ends. You can also hide the sign for a day. Roads you shut off yourself can be opened again there. On the phone and in Android Auto.

### Fixed
- Wie stark ein Stau aufhält, liest die App von TomTom wieder richtig und färbt die Route danach.
  EN: How badly a jam holds you up is read from TomTom correctly again, and the route is coloured by it.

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
