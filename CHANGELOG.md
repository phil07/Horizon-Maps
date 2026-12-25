## Unreleased

### New
- Ladestopps zeigen, was es in der Nähe gibt: WC, Essen, Einkaufen und Spielplatz. So wählst du leichter die passende Säule.
  EN: Charging stops show what is nearby: toilets, food, shops and a playground, so it's easier to pick the right charger.
- Tipp auf der Routenauswahl, wenn du mit etwas weniger Tempo einen Ladestopp sparst.
  EN: A tip on the route choice when driving a little slower saves a charging stop.
- Ladestopp an die App deines Autos senden. Viele Autos wärmen den Akku dann von selbst vor.
  EN: Send a charging stop to your car's app. Many cars then warm up the battery by themselves.
- Ladepreise jetzt auch in den Niederlanden.
  EN: Charging prices in the Netherlands too.
- Ersteinrichtung: neuer Schritt „Dein Auto“ mit Antrieb, Akku-Widget und Automodell.
  EN: First setup: a new step, "Your car", with the fuel, the battery widget and the car model.
- Akku-Widget: Es kann sich auch ohne Android Auto während einer Route aktualisieren (Einstellungen > Tanken und Laden, ab Werk aus).
  EN: Battery widget: it can refresh during a route without Android Auto too (Settings > Fuel & charging, off by default).
- Einstellungen: Die am häufigsten gesuchten stehen jetzt gleich oben auf der ersten Seite.
  EN: Settings: the ones most looked for are now at the top of the first page.

### Improved
- Akku-Widget: Kommen keine neuen Werte, fragt die App nur noch alle 5 Minuten nach. Das schont das Herstellerkonto.
  EN: Battery widget: when nothing new comes, the app only asks every 5 minutes, which is easier on the maker's account.
- Mautpreise: Vignettenpreise für 2027 ergänzt. Preise aus einem früheren Jahr sind jetzt gekennzeichnet.
  EN: Tolls: vignette prices for 2027 added. Prices from an earlier year now say so.
- Einstellungen: Vorleseprogramme sagen jetzt, welche Auswahl aktiv ist.
  EN: Settings: screen readers now say which choice is on.
- Fehlerbericht: Er enthält jetzt auch Abstürze, die nur in Android Auto passieren. Er bleibt auf deinem Gerät, bis du ihn sendest.
  EN: Problem report: it now has crashes that only happen in Android Auto too. It stays on your device until you send it.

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
