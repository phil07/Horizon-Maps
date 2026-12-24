## Unreleased

### New
- Routen ohne Download und ohne Schlüssel: Die App lädt nur die Straßen, die eine Fahrt braucht, und behält sie für später. Bisher gibt es Straßen für Großbritannien, Australien und Ozeanien. Weitere Länder kommen ohne App-Update dazu, sobald ihre Dateien fertig sind. Über mobile Daten fragt die App ab 10 MB vorher (Einstellungen > Offline-Karten).
  EN: Routes with nothing downloaded and no key: the app gets just the roads a trip needs and keeps them for later. So far there are roads for Great Britain, Australia and Oceania. Other countries follow with no app update as soon as their files are ready. On mobile data it asks before a download of more than 10 MB (Settings > Offline maps).
- Freie Ladesäulen live für Großbritannien (MFG EV Power und Clenergy EV). Finnland, die Niederlande und Frankreich folgen ohne App-Update, sobald ihre Daten bereitstehen. Auch die Planung der Ladestopps nutzt diese Ladesäulen.
  EN: Live chargers for Great Britain (MFG EV Power and Clenergy EV). Finland, the Netherlands and France follow with no app update once their data is there. Charging stops are planned with these chargers too.

### Improved
- Suche ohne Schlüssel: Straßen, Hausnummern, Geschäfte, Tankstellen und Parkplätze kommen aus kleinen Dateien für deine Gegend. Das geht schneller und klappt später auch ohne Empfang. Bisher für Großbritannien, weitere Länder folgen.
  EN: Search without a key: streets, house numbers, businesses, fuel and parking come from small files for your area. That is quicker, and works later with no signal. Great Britain so far, other countries follow.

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
