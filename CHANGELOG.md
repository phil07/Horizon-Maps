## Unreleased

### Improved
- Straßenname unter dem Pfeil: Er passt seine Größe auf dem Handy jetzt von selbst an den Bildschirm an und ist damit auf scharfen Displays viel besser lesbar. Unter „Größe des Straßennamens“ lässt er sich weiter verändern.
  EN: Road name under the arrow: on the phone it now suits its size to the screen by itself, so it's much easier to read on sharp displays. "Road name size" still changes it.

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
