## Unreleased

### New
- Spritpreis am Tankstopp: Ist eine Tankstelle ein Stopp deiner Route, steht der Preis für deine Sorte ab 1 km davor auf der Abbiegekarte und an der Tankstelle auf der Karte „Stopp erreicht“. Abschaltbar unter „Tanken und Laden“.
  EN: Price at a fuel stop: when a petrol station is a stop on your route, your fuel's price is on the turn card from 1 km before it, and on the "Stop reached" card once you're there. It can be switched off in the fuel settings.
- GPX-Wegpunkte: Tippe einen Wegpunkt auf der Karte eines GPX-Tracks an, und die App plant die Route direkt dorthin.
  EN: GPX waypoints: tap a waypoint on a GPX track's card and the app plans the route straight to it.
- Spritpreise in Malaysia: die staatlichen Preise für RON95, RON97 und Diesel, ohne Schlüssel.
  EN: Fuel prices in Malaysia: the government's prices for RON95, RON97 and diesel, with no key needed.
- Toiletten in Großbritannien: Tausende mehr aus der Toilet Map, mit Angaben wie kostenlos, barrierefrei oder Wickeltisch.
  EN: Toilets in the UK: thousands more from the Toilet Map, and which are free, accessible or have baby changing.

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
