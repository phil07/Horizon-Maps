## Unreleased

### New
- Android Auto: Die Suche hat jetzt eine Mikrofon-Taste. Dafür muss das Mikrofon am Handy erlaubt sein (Einstellungen › Android Auto).
  EN: Android Auto: the search screen now has a microphone button. The microphone has to be allowed on the phone for it (Settings › Android Auto).

### Fixed
- Nach einem Kreisverkehr zeigt die Abbiegekarte gleich das nächste Manöver und nicht weiter den Kreisverkehr.
  EN: After a roundabout, the turn card shows the next turn straight away instead of still showing the roundabout.
- Die Spuranzeige fehlt nicht mehr, wenn die Straßendaten bei schlechtem Empfang erst spät geladen werden.
  EN: Lane guidance no longer goes missing when the road data loads late on a poor signal.
- Sprachansagen nutzen die Stimme aus dem eingestellten Land, wenn sie installiert ist, etwa brasilianisches statt europäisches Portugiesisch.
  EN: Spoken directions use the voice of the country you've set when it is installed, for example Brazilian rather than European Portuguese.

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
