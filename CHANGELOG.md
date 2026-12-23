## Unreleased

### New
- Ladesäulen auf der Karte: Im Elektroauto zeigt die Karte wieder Ladesäulen mit Leistung und Anzahl der Ladepunkte, auf dem Handy und in Android Auto. Weiter herausgezoomt siehst du nur die Schnelllader. Abschaltbar unter Einstellungen > Tanken und Laden > Ihr Elektroauto.
  EN: Chargers on the map: with an electric car, the map again shows chargers with their power and number of charge points, on the phone and in Android Auto. Zoomed out, only the fast ones show. It can be switched off in Settings > Fuel & charging > Your electric car.
- Live-Belegung: Wo es offene Live-Daten gibt, steht an der Ladesäule, wie viele Punkte frei sind, zum Beispiel 3/8. Grün heißt etwas frei, Rot alles belegt oder außer Betrieb, Blau unbekannt. Das geht in Baden-Württemberg und, wenn du es einschaltest, in Frankreich und den Niederlanden.
  EN: Live availability: where open live data exists, the charger shows how many points are free, such as 3/8. Green means some are free, red all in use or out of order, blue not known. This works in Baden-Württemberg and, when you switch it on, in France and the Netherlands.
- Tippst du eine Ladesäule an, zeigt die Karte des Ortes freie Punkte, Leistung und Anbieter. Mit TomTom-Schlüssel fragt die App dort auch in anderen Gegenden nach, ob etwas frei ist.
  EN: Tap a charger and its place card shows the free points, power and network. With a TomTom key, the app also asks there whether any are free in other regions.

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
