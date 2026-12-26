## Unreleased

### Improved
- Regen auf der Karte: weiche, durchsichtige Tropfen, die die Karte dahinter verzerren, in der Ferne klein und langsam, nah groß und schnell. Sehr langsame Geräte zeigen einfache graue Tropfen. Der Schalter für gläserne Tropfen entfällt.
  EN: Rain on the map: soft, see-through drops that bend the map behind them, small and slow far off, big and quick close to you. Very slow devices show simple grey drops. The Glassy raindrops switch is gone.
- Morgendämmerung: Die Karte hat jetzt eigene kühle Morgenfarben mit rosa Sonnenlicht auf den Gebäuden und sieht nicht mehr fast wie die Nacht aus.
  EN: Dawn: the map now has its own cool early-morning colours with pink sunlight on the buildings, and no longer looks almost like night.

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
