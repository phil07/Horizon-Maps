## Unreleased

### New
- Vollbild am Handy: Quer gehalten können Karten und Knöpfe jetzt bis an den Rand rücken. Schalte dafür in den Einstellungen unter Bildschirm „Im Querformat die Kamera freihalten“ aus.
  EN: Full screen on a phone: held sideways, the cards and buttons can go right to the edge. Turn off Settings › Screen & theme › Keep clear of the camera when sideways.

### Improved
- Meldungen anderer Fahrer: Beim Antippen steht jetzt „Von Horizon“, damit klar ist, aus welcher App sie kommen.
  EN: Other drivers' reports: tap one on the map and it now says "From Horizon", so it's clear which app it came from.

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
