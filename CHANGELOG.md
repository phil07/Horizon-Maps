## Unreleased

### Fixed
- Die Zugangsdaten für den britischen Spritpreisdienst „Fuel Finder“ werden jetzt wie alle anderen Schlüssel verschlüsselt gespeichert und stehen nicht mehr lesbar im Backup. Hast du sie eingetragen und ein Backup weitergegeben, lass dir dort neue ausstellen.
  EN: The access details for the UK's Fuel Finder price service are now stored encrypted like every other key, and are no longer readable in a backup. If you entered them and shared a backup, get new ones from the service.
- Die Karte beendet beim Schließen jetzt auch das Laden von Bäumen und Wahrzeichen im Hintergrund.
  EN: Closing the map now also stops trees and landmarks loading in the background.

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
