## Unreleased

### New
- Ladestopps planen: Reicht der Akku nicht bis zum Ziel, plant die App wieder alle nötigen Ladestopps, bis zu sechs pro Strecke. Du siehst für jede Route Anzahl und Ladezeit, für die gewählte auch jede Ladesäule mit Ankunft in Prozent, Ladeziel und Minuten. Beim Start kommen die Stopps von selbst auf die Route.
  EN: Charging stops: when the battery won't reach the destination, the app again plans every charging stop you need, up to six per trip. Each route shows how many and how long, and the chosen one lists every charger with the charge on arrival, the charge to leave with and the minutes. The stops go onto the route by themselves when you start.
- Bevorzugte Ladeanbieter: Unter Einstellungen > Tanken und Laden > Ihr Elektroauto wählst du deine Anbieter und wie viel länger die Fahrt für sie dauern darf. Dort stellst du auch die Reserve am Ziel und am Ladestopp ein. Deine bisherigen Werte gelten weiter.
  EN: Preferred charging networks: in Settings > Fuel & charging > Your electric car, choose your networks and how much longer the trip may take for them. The range to keep at the destination and at each charger is set there too. Your earlier values still apply.
- Mehr Ladesäulen mit Leistung und Anbieter: aus dem Ladesäulenregister der Bundesnetzagentur und, mit eigenem kostenlosem Schlüssel, von Open Charge Map.
  EN: More chargers with their power and network: from Germany's official charger register and, with your own free key, from Open Charge Map.

### Improved
- Ankunftszeit und Akku am Ziel rechnen die geplanten Ladestopps mit ein.
  EN: The arrival time and the battery on arrival count the planned charging stops.
- Unterwegs prüft die App die Ladestopps neu, wenn der Akkustand abweicht oder du eine andere Strecke fährst, und ändert sie nur, wenn es nötig ist. Handy und Android Auto bleiben dabei auf demselben Stand.
  EN: On the way, the charging stops are checked again when the battery level turns out different or you take another road, and only changed when needed. The phone and Android Auto stay in step.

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
