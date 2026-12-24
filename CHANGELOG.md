## Unreleased

### New
- England: Sperrungen, Baustellen und Staus ohne TomTom-Schlüssel, aus den amtlichen Daten von National Highways. Die App warnt davor und zeigt sie auf der Karte. Ist eine Sperrung geplant, aber noch nicht bestätigt, steht dort „Straße evtl. gesperrt“.
  EN: England: closures, roadworks and queues with no TomTom key, from National Highways' official data. The app warns you and shows them on the map. Where a closure is planned but not confirmed yet, it says "Road may be closed".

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
