## Unreleased

### Fixed
- In Ländern, die TomTom nicht unterstützt (Japan, China, Nord- und Südkorea, palästinensische Gebiete, Westsahara und Spitzbergen), konnten Routen mit TomTom-Schlüssel quer über Häuser verlaufen und weit vor dem Ziel enden. Sie werden jetzt auf den Straßen von OpenStreetMap geplant, auch zu Fuß und mit dem Rad, ohne Live-Verkehr.
  EN: In countries TomTom doesn't cover (Japan, China, North and South Korea, the Palestinian territories, Western Sahara and Svalbard), routes with a TomTom key could run across houses and end far from the destination. They are now planned on OpenStreetMap's roads, on foot and by bike too, without live traffic.
- Routen zu einem Flughafen enden jetzt am Terminal statt an der Straße, die der Landebahn am nächsten liegt.
  EN: Routes to an airport now end at the terminal instead of the road nearest to the runway.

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
