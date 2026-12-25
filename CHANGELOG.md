## Unreleased

### New
- Warnungen ohne Route: Stau, Unfälle, Sperrungen und Falschfahrer voraus auf deiner Straße. Auf deutschen Autobahnen ohne Schlüssel, sonst mit TomTom-Schlüssel (Einstellungen > Warnungen).
  EN: Warnings without a route: jams, accidents, closures and wrong-way drivers ahead on your road. On German motorways without a key, elsewhere with a TomTom key (Settings > Alerts).
- Sprachbefehle gehen jetzt auch in Android Auto, zum Beispiel „Maut vermeiden“ oder „Unfall melden“.
  EN: Voice commands now work in Android Auto too, such as "avoid tolls" or "report an accident".
- Gemini und Google Assistant können die App bedienen, soweit sie das in deiner Sprache anbieten.
  EN: Gemini and Google Assistant can control the app, as far as they offer it in your language.
- Notfallkarte im Meldemenü, auch im Auto: Straße, Richtung und Koordinaten, Notruf, Standort senden und nächstes Krankenhaus.
  EN: Emergency card in the report menu, in the car too: road, direction and coordinates, the call, sending where you are, and the nearest hospital.
- Beste Abfahrtszeit: Balken zeigen, wie lange die Fahrt in den nächsten Stunden dauert (Losfahren > Beste Zeit, mit TomTom-Schlüssel).
  EN: Best time to leave: bars show how long the trip takes over the next hours (Leave > Best time, with a TomTom key).
- Mehrere Zwischenstopps lassen sich mit einem Tipp in die kürzeste Reihenfolge bringen.
  EN: Several stops can be put in the shortest order with one tap.
- Fahrt vormerken: Android Auto zeigt sie beim nächsten Verbinden.
  EN: Keep a trip for the drive: Android Auto shows it when it's connected next.
- Neue Einstellung „Stau meiden“: Die Route mit dem wenigsten Stau kommt zuerst, auch wenn sie etwas länger dauert.
  EN: New setting "Avoid jams": the route with the least jams comes first, even when it takes a little longer.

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
