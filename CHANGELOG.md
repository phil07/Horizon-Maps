## Unreleased

### New
- Routen ohne Schlüssel und ohne Kartendownload gibt es jetzt auch in Deutschland, weiten Teilen Westeuropas und Asien. Die App lädt nur die Straßen, die eine Fahrt braucht.
  EN: Routes with no key and nothing downloaded now work in Germany, most of western Europe and Asia too. The app gets just the roads a trip needs.
- Blitzer aus einer weltweiten Liste: Sie sind sofort da, auch ohne Empfang, und auf deiner Route bei jeder Zoomstufe zu sehen.
  EN: Speed cameras from a worldwide list: they are there at once, with no signal too, and on your route they show at every zoom.

### Improved
- Offline-Routen meiden jetzt Maut, Fähren, Autozüge und unbefestigte Straßen, wenn du das eingestellt hast.
  EN: Offline routes now avoid tolls, ferries, car trains and unpaved roads when you've chosen that.
- Bremsschwellen: eine Warnung mit Schild rechtzeitig davor, bei mehreren hintereinander nur eine.
  EN: Speed bumps: one warning with a sign in good time, and only one for several in a row.
- Größere Knöpfe bei „Schnellere Route gefunden“, klarere Karten für andere Routen und besser lesbarer Abschnittsblitzer.
  EN: Bigger buttons on "Faster route found", clearer cards on other routes, and average speed checks that are easier to read.
- Warnungen sehen mit und ohne Route gleich aus, bei Blitzern mit Entfernung.
  EN: Warnings look the same with and without a route, with the distance for speed cameras.

### Fixed
- Offline-Routen zu autofreien Plätzen enden an der nächsten befahrbaren Straße, statt zu scheitern.
  EN: Offline routes to car-free squares end at the nearest street you can drive to instead of failing.
- Android Auto: Nach vielem An- und Abstecken bleibt kein Speicher mehr belegt, und Wahrzeichen und Schatten lassen sich weiter umschalten.
  EN: Android Auto: plugging in and out many times no longer keeps memory in use, and landmarks and shadows can still be switched.
- Android 8: Die App stürzt nicht mehr ab, wenn die Stimme über den Handylautsprecher kommt.
  EN: Android 8: the app no longer closes when the voice comes from the phone's speaker.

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
