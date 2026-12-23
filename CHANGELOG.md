## Unreleased

### New
- Unwetterwarnungen sind wieder da: Die App sagt amtliche Warnungen für die nächste Stunde der Route an, jede einmal. Sie kommen vom Deutschen Wetterdienst, in Österreich von GeoSphere Austria, dazu für die Schweiz, Slowenien und Teile Frankreichs.
  EN: Severe weather warnings are back: the app says official warnings for the next hour of the route, each once. They come from Germany's weather service, in Austria from GeoSphere Austria, and there are some for Switzerland, Slovenia and parts of France.
- Verkehrsmeldungen der Autobahn GmbH und aus den Niederlanden (NDW), ohne Schlüssel: Unfälle, Staus, Sperrungen und Baustellen auf deiner Route. Baustellen stehen nur auf der Abbiegekarte, ohne Ansage.
  EN: Traffic reports from Germany's Autobahn GmbH and the Netherlands (NDW), without a key: accidents, jams, closures and roadworks on your route. Roadworks are only a line on the turn card, without a voice warning.
- Falschfahrer-Meldungen bis 30 km voraus auf deutschen Autobahnen und der Hinweis auf die Rettungsgasse im Autobahnstau.
  EN: Reports of wrong-way drivers up to 30 km ahead on German motorways, and a reminder of the rescue lane in motorway jams.
- Tempolimit aus allen Quellen: Steht die Tempolimit-Quelle auf „Auto“, vergleicht die App Route, OpenStreetMap, TomTom, Mapbox, HERE, Straßenfotos von Mapillary und in den Niederlanden Rijkswaterstaat und zeigt das wahrscheinlichste. Die Schlüssel für HERE und Mapillary sind freiwillig und stehen unter Einstellungen > Schlüssel und Konten.
  EN: Speed limits from every source: with the speed limit source on Auto, the app compares the route, OpenStreetMap, TomTom, Mapbox, HERE, Mapillary's street photos and, in the Netherlands, Rijkswaterstaat, and shows the most likely limit. The keys for HERE and Mapillary are optional, in Settings > Keys & accounts.
- Tempolimits in Baustellen auf deutschen Autobahnen: das gemeldete Limit, sonst die üblichen 80 km/h und 100 km/h kurz davor.
  EN: Speed limits at roadworks on German motorways: the reported one, otherwise the usual 80 km/h, and 100 km/h just before.
- Tempolimits mit Uhrzeit, zum Beispiel 30 nachts, gelten nur noch zu diesen Zeiten. In heruntergeladenen Gebieten fehlen diese Angaben noch.
  EN: Speed limits for certain hours, such as 30 at night, only apply at those times. Downloaded areas don't have these yet.

### Fixed
- Anders als in der früheren Version: Gesperrte Ausfahrten und erst geplante Sperrungen zählen nicht mehr als gesperrte Autobahn, und Baustellen nur zu ihren Zeiten.
  EN: Unlike in the earlier version, closed exits and closures that are only planned no longer count as a closed motorway, and roadworks only count during their hours.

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
