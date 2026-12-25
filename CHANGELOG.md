## Unreleased

### New
- Straßen selbst sperren: Halte auf der Karte auf eine Straße und tippe auf „Straße sperren“. Deine Routen meiden sie dann, auf Zeit oder dauerhaft.
  EN: Shut roads off yourself: hold on a road on the map and tap "Shut the road off". Your routes then keep off it, for a while or for good.
- Park+Ride: Die Ortskarte zeigt Parkplätze vor der Stadt mit Bus oder Bahn ab dort und deiner Ankunftszeit.
  EN: Park+Ride: a place's card shows car parks outside the town, with the bus or train from there and when you arrive.
- Straßenfoto und Bewertungen zu einem Ort, sofern es dort welche gibt.
  EN: A street photo and reviews of a place, where there are any.
- Kartenfehler direkt an OpenStreetMap melden, ohne Konto.
  EN: Report map mistakes straight to OpenStreetMap, with no account.
- Anzeige für die Windschutzscheibe: nächste Abbiegung, Tempo und Limit gespiegelt. Du findest sie während der Fahrt im Menü unter „Scheibe“.
  EN: Windscreen display: the next turn, speed and limit mirrored. It's in the menu while driving, under "Windscreen".
- Gespeicherte Orte auf mehreren Geräten über deine eigene Nextcloud oder einen WebDAV-Speicher. Einrichten unter Einstellungen > Orte und Fahrten.
  EN: Saved places on several devices through your own Nextcloud or WebDAV storage. Set it up in Settings > Places & trips.
- Plus Codes in der Suche, zum Beispiel „4HPG+X6 München“.
  EN: Plus codes in the search, for example "4HPG+X6 München".
- Android Auto: eigene Größe für die Routenauswahl.
  EN: Android Auto: a size of its own for the route choice.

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
