## Unreleased

### New
- Ganze Fahrten in der Suche: „Zuhause zum Supermarkt“ oder „von Köln nach Bonn“ eingeben oder sagen. Die App zeigt passende Ziele ab dort und plant die Route.
  EN: Whole trips in the search bar: type or say "home to supermarket" or "from London to Brighton". The app lists the places to go from there and plans the route.
- Tasten einer Bluetooth-Fernbedienung, eines Lenker-Controllers oder einer Tastatur bekommen je eine Aufgabe: zoomen, Karte zentrieren, melden, stummschalten, letzte Ansage wiederholen oder nach Hause. Zu finden unter „Layout & Tasten“, nur auf Handy und Autoradio.
  EN: Give the buttons of a Bluetooth remote, handlebar controller or keyboard a job each: zoom, centre the map, report, mute, repeat the last instruction or go home. Under "Layout & buttons", on phones and head units only.
- Handy-Temperatur in Android Auto neben dem Akkustand, gelb bei Wärme und rot bei Hitze. Einschaltbar unter „Android Auto“.
  EN: The phone's temperature on Android Auto beside its battery level, amber when warm and red when hot. Switched on under "Android Auto".
- Pfeil in der Mitte in Android Auto: Er bleibt in der Bildschirmmitte, solange keine Karte ihn verdeckt. Einschaltbar unter „Android Auto“.
  EN: Arrow in the middle on Android Auto: it stays in the middle of the screen unless a card would cover it. Switched on under "Android Auto".
- Mit mehreren Autos zeigt die Routenseite, für welches geplant wird. Ein Tipp wechselt es und rechnet neu.
  EN: With several cars, the route page shows which one the route is for. A tap changes it and works the route out again.
- Drei neue Sprachen: Galicisch, Litauisch und Filipino.
  EN: Three new languages: Galician, Lithuanian and Filipino.

### Improved
- Pause am Zwischenstopp: Die Route wird blasser, und die Karte nennt die Fahrzeit bis zum nächsten Ziel.
  EN: Pause at stops: the route turns paler, and the card gives the driving time to the next place.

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
