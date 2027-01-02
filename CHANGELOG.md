## Unreleased

### Improved
- Mautpreise in Portugal auf dem Stand von 2027, auch für die beiden Tejo-Brücken in Lissabon. Lissabon–Porto kostet jetzt 26,00 €.
  EN: Toll prices in Portugal are now those of 2027, including the two Tagus bridges in Lisbon. Lisbon to Porto now costs €26.00.

### Fixed
- Portugal: Auf der A3 ab Porto waren 55 Cent zu wenig eingerechnet.
  EN: Portugal: 55 cents were missing on the A3 from Porto.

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
