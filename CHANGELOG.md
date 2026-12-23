## Unreleased

### Improved
- Tag und Nacht in Android Auto lässt sich jetzt auch am Handy einstellen (Einstellungen › Android Auto), zum Beispiel nach Sonnenzeiten. Hattest du früher „Sonnenzeiten auf Android Auto“ an, gilt das wieder.
  EN: Day and night on Android Auto can now be set on the phone too (Settings › Android Auto), for example by sun times. If you had "Sun times on Android Auto" on before, it applies again.
- Bei der Ersteinrichtung steht jetzt dabei, dass der API-Schlüssel von TomTom kommt.
  EN: First-time setup now says that the API key is a TomTom key.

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
