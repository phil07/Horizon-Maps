## Unreleased

### Improved
- API-Schlüssel kommen jetzt verschlüsselt in die Sicherung. Lege dafür einmal ein Passwort fest: Einstellungen > Info und Sicherung. Ohne Passwort bleiben sie aus der Sicherung heraus.
  EN: API keys now go into the backup encrypted. Set a password for that once: Settings > About & backup. Without one they stay out of the backup.
- Neue Fassungen der Bausteine für Android Auto, die Karte, die Offline-Routen und die Oberfläche.
  EN: New versions of the parts for Android Auto, the map, offline routes and the screens.
- „Straße sperren“, „Straßenfoto“, „Park+Ride“ und „Kartenfehler“ stehen auf der Ortskarte in einer eigenen Zeile und sind gleich zu sehen.
  EN: "Shut the road off", "Street photo", "Park+Ride" and "Map mistake" have a row of their own on a place's card, so they're seen straight away.

### Fixed
- Routenauswahl in Android Auto: Die Ankunftszeit steht jetzt auch auf Deutsch da.
  EN: Route choice in Android Auto: the arrival time is now written in your language.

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
