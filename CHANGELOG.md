## Unreleased

### New
- Falsches Tempolimit melden: Tippe auf das Tempolimit-Schild oder in Android Auto auf „Hier melden“ und wähle das richtige Limit. Je mehr Fahrer dasselbe melden, desto mehr zählt es für alle. Abschaltbar in den Einstellungen.
  EN: Report a wrong speed limit: tap the speed limit sign, or Report here in Android Auto, and pick the right one. The more drivers report the same limit, the more it counts for everyone. Can be switched off in Settings.
- Ein Tipp auf das Tempolimit-Schild zeigt auch, was die einzelnen Quellen sagen. Ein gelber Punkt am Schild bedeutet: Die Quellen sind sich nicht einig.
  EN: Tapping the speed limit sign also shows what each source says. A yellow dot on the sign means the sources don't agree.
- Suche nach „Supermarkt“, „Apotheke“, „Bäcker“ und vielen anderen Arten von Orten zeigt zuerst die nächsten in deiner Umgebung.
  EN: Searching for "supermarket", "pharmacy", "bakery" and many other kinds of place shows the nearest ones around you first.
- Die Straßennummern deiner Route (A 7, B 27) stehen jetzt als kleine Schilder auf der Karte.
  EN: The road numbers along your route (A 7, B 27) now show as small signs on the map.

### Fixed
- Auf Autobahnen stehen im Abbiegehinweis jetzt die nationalen Nummern, also „A 4“ statt „E 40“, so wie auf den Schildern.
  EN: On motorways the turn card now shows the national number, "A 4" instead of "E 40", as on the signs.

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
