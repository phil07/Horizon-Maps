## Unreleased

### New
- Mit dem Auto schließen: Auf Wunsch schließt sich die App auf dem Handy etwa 10 Sekunden, nachdem Android Auto getrennt wurde, und beendet die Fahrt. Einschaltbar unter „Android Auto“.
  EN: Close with the car: if you like, the app on your phone closes and ends its trip about 10 seconds after Android Auto disconnects. Switched on under "Android Auto".

### Improved
- Die Nadel für Ziel und Stopps bleibt auf dem Ort selbst, während die Route zu seiner Einfahrt führt.
  EN: The pin of the destination and stops stays on the place itself, while the route takes you to its entrance.
- „Ähnlicher Verkehr“ steht bei anderen Routen nur noch, wenn es für beide Live-Verkehr gibt.
  EN: Other routes only say "Similar traffic" when there's live traffic for both.
- Katalanische und niederländische Texte klingen natürlicher.
  EN: Catalan and Dutch wording reads more naturally.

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
