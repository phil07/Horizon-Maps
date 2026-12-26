## Unreleased

### New
- Spritpreise in der Suche: Tippst du „Tankstelle“ ein, steht bei jeder Tankstelle der Preis für deinen Kraftstoff, die günstigste ist grün. „Günstigste zuerst“ zeigt alle nach Preis sortiert. Auch in Android Auto, überall wo es Preise gibt.
  EN: Fuel prices in the search: type "petrol station" and each one shows the price of your fuel, the cheapest in green. "Cheapest first" lists them all by price. In Android Auto too, wherever there are prices.
- Die Suche versteht Tankstellen, Ladesäulen, Parkplätze und Toiletten jetzt in der Sprache der App, zum Beispiel „gasolinera“ oder „station-service“.
  EN: The search now understands petrol stations, chargers, car parks and toilets in the app's own language, such as "gasolinera" or "station-service".

### Fixed
- Unter den Spritpreisen steht jetzt der richtige Preisdienst deines Landes. Bisher stand dort überall der britische.
  EN: The right price service for your country is now named under the fuel prices. It used to say the British one everywhere.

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
