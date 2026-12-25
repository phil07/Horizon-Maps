## Unreleased

### New
- Das Wohnmobil ist als Fahrzeug zurück (Einstellungen > Routen und Fahrzeug): mit Höhe, Breite, Länge, Gewicht und Achslast in 100-kg-Schritten. Routen meiden zu niedrige, zu schmale und zu schwache Strecken, Lkw-Fahrverbote gelten nicht.
  EN: The motorhome is back as a vehicle (Settings > Routes & vehicle): with height, width, length, weight and axle weight in steps of 100 kg. Routes avoid ways that are too low, too narrow or too weak, and lorry bans don't apply.
- Stellplätze, Ver- und Entsorgung und Autogas finden, in der Nähe und entlang der Route, wenn ein Wohnmobil eingestellt ist.
  EN: Find pitches, water & waste and LPG, nearby and along the route, with a motorhome set.

### Improved
- Lkw und Wohnmobil: Die App warnt jetzt auch vor Straßen mit zu niedriger Achslast. Beim Lkw lässt sich die Achslast ab 1 t einstellen.
  EN: Lorry and motorhome: the app now also warns about roads with too low an axle weight limit. For a lorry the axle weight can be set from 1 t.

### Fixed
- Sicherungen aus älteren Versionen lassen sich wieder einspielen, mit Wohnmobil-Maßen und GPX-Fahrten. Die Verbindung zum Akku-Widget bleibt dabei erhalten.
  EN: Backups from older versions can be restored again, with motorhome sizes and GPX tracks. The link to the battery widget stays as it is.
- Mehrere Autos: Der Verbrauch eines Autos aus einer früheren App-Version wurde bei jedem Autowechsel erneut umgerechnet. Das passiert nicht mehr.
  EN: Several cars: the consumption of a car from an earlier version of the app was converted again each time you switched cars. That no longer happens.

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
