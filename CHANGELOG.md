## Unreleased

### New
- Android Auto richtet sich nach dem Lenkrad: Bei Linkslenkern sind die Karten rechts und das Tempo links bei dir. Auf Touchscreens stehen Übersicht, andere Routen und Melden in einer schmalen Leiste links. Umstellen unter Einstellungen › Android Auto › Kartenpositionen auf dem Autodisplay.
  EN: Android Auto follows the steering wheel: with left-hand drive the cards are on the right and the speed is on the left, next to you. On a touchscreen, the route overview, other routes and report buttons are in a slim strip on the left. Change it in Settings › Android Auto › Card positions on the car screen.
- Fahrt am Handy für Android Auto speichern: Sie bleibt auf dem Handy sichtbar, und das Auto bietet sie 12 Stunden lang beim Verbinden mit Start und Nicht jetzt an.
  EN: Save a trip on the phone for Android Auto: it stays in view on the phone, and for 12 hours the car offers it with Start and Not now when it connects.
- Ausfahrten ohne Nummer zeigen den Namen der Anschlussstelle, zum Beispiel in Polen.
  EN: Motorway exits with no number show the junction's name, as in Poland.
- Android Auto: eigene Größe für die Karte mit der Ankunftszeit.
  EN: Android Auto: a size of its own for the arrival time's card.

### Improved
- Startpunkt ändern: neue Seite mit deinen Orten, und mit dem Kreuz zurück zu deinem Standort.
  EN: Changing the start: a new page with your places, and a cross to go back to where you are.
- Google-Play-Version: Mikrofon in der Suchleiste von Android Auto.
  EN: Google Play version: a microphone on Android Auto's search bar.

### Fixed
- Android Auto: Bei großen Karten wird die Ankunftszeit nicht mehr abgeschnitten, und auf niedrigen Displays überdecken sich die Karten nicht mehr.
  EN: Android Auto: with big cards the arrival time is no longer cut off, and on short screens the cards no longer overlap.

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
