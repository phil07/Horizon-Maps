## Unreleased

### New
- Routen ohne Schlüssel: Ein neues Ziel bietet bis zu zwei weitere Wege an (nicht bei Zwischenstopps oder sehr langen Strecken).
  EN: Routes without a key: a new destination offers up to two other ways to go (not with stops or on very long trips).

### Improved
- Ladesäulen: „Frei“ oder „belegt“ gibt es jetzt in ganz Deutschland an viel mehr Säulen, auch ohne TomTom-Schlüssel.
  EN: Chargers: many more in all of Germany now say how many are free, without a TomTom key too.
- Ladekosten: Minutenpreise und Blockiergebühren werden angezeigt und mitgerechnet.
  EN: Charging costs: prices by the minute and blocking fees are shown and counted.
- Andere Routen sind im hellen Design besser zu sehen: dunkelgrau mit weißem Rand.
  EN: Other routes are easier to see in light mode: dark grey with a white edge.

### Fixed
- Akkustand: Ein alter Wert aus dem Widget gilt beim Fahren nicht mehr als neu, und er ersetzt keinen neueren Wert vom Auto.
  EN: Battery level: an old figure from the widget no longer counts as new while driving, and doesn't replace a newer one from the car.
- Akku-Widget: Die App tippt keine Knöpfe mehr an, die erkennbar etwas anderes tun als aktualisieren, zum Beispiel Entriegeln oder Klima.
  EN: Battery widget: the app no longer taps buttons that clearly do something other than refresh, such as unlock or climate.
- Akku-Widget: Das Ladeziel wird nicht mehr mit dem Akkustand verwechselt.
  EN: Battery widget: the charging target is no longer taken for the battery level.
- Android Auto: Kurze Meldungen wie „Route fehlgeschlagen“ oder „Kein Signal“ erscheinen jetzt auch im Auto.
  EN: Android Auto: short messages such as "Route failed" or "No signal" now show in the car too.
- Parkplätze: Reine Lkw-Stellplätze an Autobahnen erscheinen nicht mehr als Pkw-Parkplätze.
  EN: Parking: lorry bays at motorway rest areas no longer show as car parks.
- Die Benachrichtigung während der Fahrt ist jetzt in deiner Sprache.
  EN: The notification while driving is now in your language.
- Möglicher Absturz behoben, wenn die Navigation direkt nach dem Start wieder endete.
  EN: Fixed a possible crash when navigation ended right after it started.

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
