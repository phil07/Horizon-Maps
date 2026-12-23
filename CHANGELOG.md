## Unreleased

### New
- Grenzinfo: Etwa 20 km vor der Grenze nennt die App das nächste Land mit den üblichen Tempolimits und dem Notruf und zeigt Währung und Sprachen. Einmal je Land und Fahrt, abschaltbar unter Einstellungen > Routen und Fahrzeug.
  EN: Border info: about 20 km before the border the app names the next country with its usual speed limits and emergency number, and shows its currency and languages. Once per country and trip; it can be switched off in Settings > Routes & vehicle.
- Die Routenauswahl zeigt bei Fahrten ins Ausland die Länder auf dem Weg, zum Beispiel „Deutschland → Österreich → Italien“, auch in Android Auto.
  EN: For trips abroad, the route choice shows the countries on the way, such as "Germany → Austria → Italy", in Android Auto too.
- Feiertage: Beim Start einer Route zeigt ein kurzer Hinweis, ob in einem Land auf dem Weg heute oder morgen Feiertag ist. Regionale Feiertage sind als solche gekennzeichnet. Abschaltbar.
  EN: Public holidays: when a route starts, a short note shows whether today or tomorrow is a public holiday in a country on the way. Regional holidays are marked as such. It can be switched off.
- Schlüssel sichern: Deine API-Schlüssel lassen sich in einer eigenen Datei mit Passwort sichern und wiederherstellen (Einstellungen > Sicherung). Dateien aus der früheren Version funktionieren auch.
  EN: Back up your keys: your API keys can be saved to a file of their own with a password, and restored (Settings > Backup). Files from the earlier version work too.

### Fixed
- Der Hinweis nach dem Grenzübertritt ist jetzt auf Deutsch und kommt nicht mehr, wenn das Land schon vor der Grenze angesagt wurde.
  EN: The notification after crossing a border is now in German when the app is, and no longer appears when the country was already announced before the border.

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
