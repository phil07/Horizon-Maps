## Unreleased

### New
- Akkustand über das Hersteller-Konto: Die App holt Akkustand, Reichweite und Ladestatus wieder direkt bei BMW und Mini, bei Volvo oder über Smartcar (viele Marken). Du findest das unter Einstellungen > Tanken und Laden > Ihr Elektroauto. Du brauchst dafür eigene, kostenlose Entwicklerschlüssel; eine frühere Anmeldung bei BMW oder Volvo kann weiter gelten.
  EN: Battery level from the car maker's account: the app again gets the battery level, range and charging state straight from BMW and Mini, from Volvo, or through Smartcar (many brands). You'll find it in Settings > Fuel & charging > Your electric car. It needs your own free developer keys; an earlier sign-in with BMW or Volvo may still work.
- Lädt das Auto, zeigt die Akku-Anzeige die restliche Ladezeit, wenn der Hersteller sie meldet.
  EN: While the car is charging, the battery display shows the charging time left when the maker reports it.

### Improved
- Das Widget hat weiter Vorrang. Ein Wert vom Hersteller zählt nur, wenn das Auto ihn später gemeldet hat als den bekannten, damit ein alter Stand keinen neueren ersetzt.
  EN: The widget still comes first. A level from the maker only counts when the car reported it later than the one already known, so an old level doesn't replace a newer one.
- Beim Wechsel des Anbieters werden die alte Anmeldung und die alten Schlüssel gelöscht.
  EN: Changing the provider deletes the old sign-in and the old keys.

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
