## Unreleased

### New
- Amtliche Warnungen auf der Strecke: Hochwasser, Großbrände, Gefahrstoffe und Ähnliches in Deutschland (Einstellungen > Warnungen).
  EN: Official warnings on the way: floods, big fires, hazardous substances and the like in Germany (Settings > Alerts).
- Raststätten entlang der Route: in Deutschland mit Rastplätzen der Autobahn GmbH, Pkw- und Lkw-Stellplätzen, Toiletten, Duschen und Gastronomie.
  EN: Services along the route: in Germany with the motorway company's rest areas, room for cars and lorries, toilets, showers and food.
- Sehenswertes in der Nähe oder entlang der Route, mit kurzer Beschreibung aus Wikipedia.
  EN: Sights nearby or along the route, with a short description from Wikipedia.
- Ortskarte: Pegelstand großer Flüsse in Deutschland, wenn ein Pegel in der Nähe ist.
  EN: Place card: the water level of big rivers in Germany, when a gauge is close by.

### Fixed
- Karte: Bäume bleiben beim Verschieben dieselben, und ihr Schmuck sitzt richtig.
  EN: Map: trees stay the same as the map moves, and their decorations line up with them.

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
