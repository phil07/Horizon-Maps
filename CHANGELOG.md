## Unreleased

### New
- Aussehen „Neon“ ist zurück: dunkle Stadt mit leuchtenden Straßen, roten Gebäuden, gelber Route, eckigen Karten und eigener Schrift, in Gelb, Cyan oder Magenta. Zu finden unter Einstellungen › „Bildschirm und Design“, auch für Android Auto.
  EN: The Neon look is back: a dark city with glowing roads, red buildings, a yellow route, cut corners and its own typeface, in yellow, cyan or magenta. Under Settings › Screen & theme, for Android Auto too.
- Satellitenbilder ohne Schlüssel sind in Deutschland jetzt scharf: Die Karte zeigt die amtlichen Luftbilder der Landesämter.
  EN: Satellite photos without a key are now sharp in Germany: the map shows the state surveying offices' official aerial photos.
- Die Quelle der Satellitenbilder lässt sich auswählen: Landesämter, TomTom, Esri, MapTiler oder EOX. Lehnt eine Quelle deinen Schlüssel ab, nimmt die Automatik die nächste.
  EN: You can choose where satellite photos come from: state surveys, TomTom, Esri, MapTiler or EOX. If a source refuses your key, the next one is used.
- Mit eingeschaltetem Satellit lädt die App die Luftbilder deiner Route im WLAN vorab, für Funklöcher unterwegs. Abschaltbar in den Einstellungen.
  EN: With Satellite on, the app downloads your route's aerial photos ahead on Wi-Fi, for dead spots on the way. Can be switched off in Settings.
- Wie kräftig Straßen und Namen über dem Satellitenbild erscheinen, ist einstellbar.
  EN: You can set how strongly roads and names stand out over the satellite photos.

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
