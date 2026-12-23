## Unreleased

### New
- Vignetten: Die Routenauswahl zeigt, in welchen Ländern du eine Vignette brauchst und wo Streckenmaut anfällt, zum Beispiel am Brenner. Etwa 30 km vorher sagt die App es an, einmal je Land und Fahrt.
  EN: Vignettes: the route choice shows which countries need one and where a section toll is due, such as at the Brenner. About 30 km before, the app says so, once per country and trip.
- Auf Wunsch meidet die App vignettenpflichtige Straßen in Ländern, durch die du nur durchfährst (Einstellungen > Routen und Fahrzeug). Am besten klappt das mit einem TomTom-Schlüssel.
  EN: If you like, the app avoids vignette roads in countries you only drive through (Settings > Routes & vehicle). This works best with a TomTom key.
- Freie Parkplätze: Parkhäuser zeigen ihre freien Plätze auf der Karte, bei der Parkplatzsuche, kurz vor dem Ziel und bei der Ankunft. Volle stehen in der Liste hinten. Live vor allem in Baden-Württemberg und Städten wie Dresden, Hamburg, Nürnberg, Basel und Zürich.
  EN: Free parking spaces: car parks show how many are free on the map, in the parking search, near your destination and on arrival. Full ones come last in the list. Live mostly in Baden-Württemberg and cities such as Dresden, Hamburg, Nuremberg, Basel and Zurich.
- „Ankunft teilen“ erstellt wieder einen Live-Link: Wer ihn öffnet, sieht bis zur Ankunft deine Position, Ankunftszeit und Reststrecke. Auch in Android Auto; den Link sendest du dann über eine Benachrichtigung am Handy. Abschaltbar unter Einstellungen > Orte und Fahrten.
  EN: "Share ETA" makes a live link again: whoever opens it sees your position, arrival time and distance left until you arrive. In Android Auto too, where you send the link from a notification on your phone. It can be switched off in Settings > Places & trips.

### Fixed
- Der Vignetten-Hinweis ist genauer als in der früheren Version: mit den ab 2027 geltenden Regeln für Österreich, ohne die vignettenfreien Strecken an der Grenze und nicht für Lkw.
  EN: The vignette note is more accurate than in the earlier version: with Austria's rules from 2027, without the vignette-free stretches at the border, and not for lorries.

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
