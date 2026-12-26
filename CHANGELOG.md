## Unreleased

### New
- Maut in Japan und Taiwan: Die Routenauswahl zeigt, was die Autobahnen auf der Strecke ungefähr kosten, ohne Schlüssel. In Japan zählen auch Stadtautobahnen, die Tokyo Bay Aqua-Line und die Brücken nach Shikoku mit. Rabatte sind nicht eingerechnet.
  EN: Tolls in Japan and Taiwan: the route choice shows about what the motorways on the way cost, with no key. In Japan that includes the city expressways, the Tokyo Bay Aqua-Line and the bridges to Shikoku. Discounts aren't counted.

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
