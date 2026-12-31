## Unreleased

### New
- Pause am Zwischenstopp: Stehst du an einem Stopp etwa 20 Sekunden, schweigen die Abbiegehinweise, und die App sucht keine neue Route. Beim Losfahren geht es von selbst weiter, oder du tippst auf „Weiter zum nächsten Stopp“. Gilt auch an Ladestopps, auf dem Handy und in Android Auto. Abschaltbar unter „Ankunft“.
  EN: Pause at stops: once you've stood at a stop for about 20 seconds, the directions go quiet and the app looks for no new route. It carries on by itself when you drive off, or press "Continue to the next stop". Charging stops too, on the phone and on Android Auto. Can be switched off under "Arriving".
- Tankstellenmarken: Wähle deine Marken unter „Tanken und Laden“. Sie stehen in den Listen zuerst und werden beim Tankvorschlag bevorzugt. Mit „Nur meine Marken zeigen“ verschwinden andere Tankstellen auch von der Karte, „Alle“ in der Liste holt sie vorübergehend zurück.
  EN: Petrol station brands: choose yours under "Fuel & charging". They come first in the lists and are preferred for the suggested fuel stop. With "Only show my brands" other stations leave the map too, and "All" in the list brings them back for now.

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
