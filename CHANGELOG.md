## Unreleased

### Improved
- Regen auf der Karte: Die Tropfen haben jetzt die Farbe von Wasser, tagsüber blassblau und nachts tiefblau.
  EN: Rain on the map: the drops now have the colour of water, pale blue by day and deep blue at night.
- Android Auto: Liegt eine andere App über der Karte, arbeitet das Handy deutlich weniger, und die Karte läuft beim Zurückkehren sofort flüssig.
  EN: Android Auto: with another app over the map, the phone does much less work, and the map is smooth straight away when you go back to it.
- Weniger Akkuverbrauch: Die App weckt das Handy nicht mehr ständig, während du eine andere App nutzt, und die Streckenleiste wird nur noch neu gezeichnet, wenn sich ihr Pfeil bewegt.
  EN: Battery: the app no longer keeps waking the phone while you use another app, and the route bar is only drawn again when its arrow moves.
- Flüssigere Fahrt: Karte und Abbiegekarte machen beim Fahren weniger unnötige Arbeit, das hilft vor allem langsameren Geräten.
  EN: Smoother driving: the map and the turn card do less needless work as you drive, which helps slower devices most.

### Fixed
- Lange Strecken: Die Suche nach einer schnelleren Route hält den Bildschirm nicht mehr kurz an.
  EN: Long trips: looking for a faster route no longer freezes the screen for a moment.
- Android Auto: Nach dem Abstecken lief der Teil für das Autodisplay im Hintergrund weiter und verbrauchte Akku. Jetzt hört er ganz auf.
  EN: Android Auto: after unplugging, the car screen's part of the app carried on in the background and used battery. It now stops completely.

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
