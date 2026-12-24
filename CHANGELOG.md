## Unreleased

### New
- Rundtour: Wähle Dauer oder Strecke und eine Richtung, die App schlägt bis zu drei Touren vor, die wieder am Start enden (Kartenoptionen > In der Nähe suchen).
  EN: Round trip: pick a time or a distance and a direction, and the app offers up to three drives that end where they start (Map options > Find nearby).
- Motorrad als Fahrzeugtyp: auf Wunsch mit kurvigen Strecken statt der schnellsten Route. Regen und Unwetter meldet die App früher (Einstellungen > Routen und Fahrzeug).
  EN: Motorcycle as a vehicle: with winding routes instead of the quickest way if you like. Rain and severe weather are announced earlier (Settings > Routes & vehicle).
- Termine als Ziel: Der nächste Kalendereintrag mit Adresse steht auf der Karte, und ein Hinweis sagt dir, wann du losfahren solltest. Einschalten unter Einstellungen > Orte und Fahrten.
  EN: Appointments as destinations: the next calendar entry with an address is on the map, and a notification says when to leave. Switch it on in Settings > Places & trips.
- Widget für den Startbildschirm: Zuhause, Arbeit und deine Orte mit Fahrzeit, ein Tipp startet die Route.
  EN: Home-screen widget: Home, Work and your places with the driving time, one tap starts the route.
- Schnellstart: Halte das App-Symbol gedrückt und fahre direkt nach Hause, zur Arbeit oder zu einem deiner Orte.
  EN: Quick start: press and hold the app's icon to drive straight to Home, Work or one of your places.
- Akku-Rückblick: Was wurde für die Fahrt berechnet und was war wirklich übrig? Dazu dein Verbrauch pro Woche (Einstellungen > Tanken und Laden).
  EN: Battery review: what was forecast for a drive and what was really left, with your use per week (Settings > Fuel & charging).
- Erinnerung ans Vorwärmen: etwa 30 Minuten vor einem geplanten Schnelllader. Zeit einstellbar oder aus.
  EN: Reminder to warm the battery: about 30 minutes before a planned fast charger. The time can be changed or switched off.
- Umweltzonen: Die Routenauswahl zeigt, wenn die Strecke durch eine deutsche Umweltzone führt. Mit „Habe ich“ gibst du an, dass du die grüne Plakette hast.
  EN: Umweltzonen: the route choice shows when the way goes through a German Umweltzone. With "I have it" you say that you have the green sticker.
- ABRP: Elektroauto-Fahrer geben einen Ort mit einem Tipp an A Better Routeplanner weiter.
  EN: ABRP: with an electric car, hand a place to A Better Routeplanner with one tap.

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
