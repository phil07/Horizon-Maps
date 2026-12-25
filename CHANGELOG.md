## Unreleased

### Fixed
- Mehrere Fahrzeuge: Ein Lkw aus einer früheren App-Version behält beim Wechsel die eingestellten Maße.
  EN: Several vehicles: a lorry from an earlier version of the app keeps the sizes you set when you switch to it.
- Wohnmobil: Es wird keine Online-Route mehr angezeigt, bei der die Maße nicht berücksichtigt werden konnten.
  EN: Motorhome: an online route that couldn't take its size into account is no longer shown.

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
