# Horizon Maps privacy policy

Last updated: 25 December 2026

Horizon Maps is a navigation app for phones, car head units and Android Auto. This policy explains what information the app uses, where it goes, and the choices you have. It also applies to Horizon Nav, the same app published on GitHub. The app is based on [Horizon Maps by benbishop028-arch](https://github.com/benbishop028-arch/Horizon-Maps); "the original project" below means that project and its developer.

## The short version

- There is no account and no sign-in.
- There are no adverts, and no advertising or tracking libraries.
- The app uses a small server and file storage run by the original project (see below), not by this app's developer. If you choose to share road reports, that server keeps those reports until they run out.
- Your saved places, recent places, trip log, GPX tracks and settings are stored only on your device.
- To show maps and work out routes, the app sends your location and searches to the map and data services listed below.

## Information stored on your device

The app stores your home, work and saved places, recent searches and destinations, your trip log, imported GPX tracks and your settings. To get your arrival time right, it also remembers where and when your last 300 trips started and ended and how long they took (Settings > Fuel & charging, Forget what it learned, clears this). It also keeps where the car last stopped and which way it faced, so the arrow points the right way when you start, and the fixed speed cameras you add yourself, with their position and direction. These stay on your device. Uninstalling the app, or clearing its storage, deletes them.

If you allow Bluetooth, the app also stores the name and Bluetooth address of your cars, to recognise which one you are in, and your last known position when a car disconnects, to remember where you parked. A parking time you start is stored with the place of your car. All of this stays on your device; your cars are part of a backup only if you make one yourself. You can switch Bluetooth off in Settings.

If you switch on "Suggest appointments as destinations", the app reads the next entries of your calendar on the device. Their titles and times never leave it. An entry's address goes to the place search (TomTom with your own key, otherwise Photon and Nominatim), and the place found and your last known position go to TomTom for the driving time. You can switch it off in Settings.

For this and for the home-screen widget, the app remembers where the device was when the app was last open. If you add the widget, that position and up to four of your saved places go to TomTom (only with your own key) for the driving times when you leave the app or tap Refresh.

The battery review keeps the destination, distance, charge level and use of an electric car's drives on the device. You can clear it in Settings.

If you tap "ABRP" on a place, that place is handed to the app or website of A Better Routeplanner. Nothing goes there otherwise.

You can export the trip log as a PDF or a table. The file goes only to the app you choose to send it with.

## Information sent to services the app uses

To work, the app sends requests to these services. A request contains only what is needed to answer it, such as a position, an area of the map, a route's start and end, or the words you searched for. Like any internet request, each service also sees your device's IP address.

- **OpenFreeMap:** map tiles, fonts and symbols. It receives the area of the map you're looking at, plus your IP address, as any website does. [OpenFreeMap](https://openfreemap.org)
- **German state surveying offices:** official aerial photos, used while Satellite is on inside Germany and no key for another source is set, or when you choose them. The office of the state shown receives the area you're looking at, plus your IP address. With "Download a route's photos ahead" on, that includes the area along your route.
- **Esri and MapTiler:** satellite photos, only with your own key. They receive the area you're looking at, your key and your IP address. [Esri](https://www.esri.com/en-us/privacy/overview) [MapTiler](https://www.maptiler.com/privacy-policy/)
- **EOX:** free satellite photos, used when no other source is available or you choose it. It receives the area of satellite photo you're looking at (and, with "Download a route's photos ahead" on, along your route), plus your IP address. [EOX](https://s2maps.eu)
- **TomTom:** routes, traffic, search and satellite photos. [TomTom privacy notice](https://www.tomtom.com/privacy/)
- **Germany's charger register (Bundesnetzagentur, on Esri's ArcGIS Online):** only for an electric car: chargers on the map (can be switched off), and for planning charging stops when the battery doesn't reach the destination. It receives the area of the map you're looking at, for the planning the line of your route, and your IP address.
- **Open Charge Map:** more chargers for the same uses, only when you have entered your own free key. It receives the area of the map, the line of your route, the key and your IP address. [Open Charge Map](https://openchargemap.org)
- **Free charge points in Germany (MobiData BW):** for an electric car, the app asks which charge points are free around the chargers on the map or in the list, and shortly before a planned charging stop. MobiData BW receives the squares of about 5 km they are in, so roughly where you are or are looking, and your IP address.
- **Free charge points abroad (only when switched on: transport.data.gouv.fr, NDW and Brussels Mobility):** public files of chargers and how many are free, downloaded for an electric car while the map shows that region. They are the same files for everyone: your position isn't sent, only your IP address is seen.
- **Charging prices (MobiData BW, Germany; can be switched off):** for an electric car, the app asks for the price at the chargers in the list and at the charging stops planned. It receives the position of those chargers, so roughly where you are or are heading, and your IP address. The prices in the Netherlands come from a table on GitHub that is the same for everyone (data: NDW, CC0): your position isn't sent.
- **Vignette and section toll prices (GitHub):** a small price list, the same file for everyone, downloaded once a day at most when a route needs one.
- **Free parking spaces (MobiData BW and ParkenDD; can be switched off, only in and around Germany):** car parks with their free spaces on the map, in the parking search and at your destination. MobiData BW receives the middle of the map, your destination or the place searched (rounded to about 100 m); ParkenDD only the name of the city. Both see your IP address.
- **Free lorry bays (MobiData BW with data from Toll Collect; off unless you switch it on):** when you look for lorry parking in Germany, MobiData BW receives a position rounded to about 1 km, which is where you are or a point of your route ahead, and your IP address.
- **Public holidays (Nager.Date; can be switched off):** when a route starts, the app asks for the public holidays of the countries on the way. Only the country and the year are sent, and your IP address is seen; not your position or route.
- **Car maker's account (BMW and Mini, Volvo, or Smartcar), only when you set it up:** the battery level, range and charging state of your electric car. You sign in on the maker's own page with your own account and developer keys; the app never sees your password. Requests go straight from your device to the maker (or to Smartcar, in the USA, which passes them on), only while the app is in use. Secrets and sign-in tokens are stored encrypted on your device; tokens and the car's number (VIN) never go into a backup. Signing out ends the access at Volvo and Smartcar and deletes it from your device; at BMW you also remove it in the My BMW portal.
- **Weather warnings (can be switched off):** in Germany the Deutscher Wetterdienst receives points along the next hour of your route, or your position (rounded to about 100 m); in Austria GeoSphere Austria receives up to six such points (rounded to about 1 km). In Switzerland, Slovenia and France the app downloads Meteoalarm's file for the country, without sending a position. Each sees your IP address.
- **Federal warning portal (warnung.bund.de, Germany; can be switched off):** disaster and flood warnings. The app downloads the lists of warnings and their areas, the same files for everyone, and compares them with your route on the device. Your IP address is seen.
- **Wikipedia:** only when you look for sights. It receives a point near you (rounded to about 10 metres), or up to four points of your route, and your IP address.
- **Pegelonline (German waterways authority; can be switched off):** when you open a place within 4 km of a river gauge in Germany, the app asks for that gauge's level. The list of gauges is kept on the device. The authority sees which gauge is asked for and your IP address.
- **Autobahn GmbH (Germany):** rest areas, roadworks, closures, warnings, wrong-way drivers and roadworks speed limits on German motorways. It receives the motorway's number (such as A3), not your position, and your IP address.
- **NDW and Rijkswaterstaat (Netherlands):** NDW's public file of live traffic incidents is the same for everyone: no position is sent. For speed limits on motorways, Rijkswaterstaat's service (PDOK) receives an area of about 300 m around you.
- **NDW, planned bridge openings (Netherlands; can be switched off):** a public file, the same for everyone, downloaded when a route goes through the Netherlands. No position is sent.
- **MobiData BW and Verkeerscentrum (Baden-Württemberg and Flanders; go with "Roadworks and incidents"):** public files of roadworks, closures and incidents, the same for everyone, downloaded while you are there. No position is sent, only your IP address is seen.
- **School holidays (OpenHolidays API):** the app asks whether it is school holidays in the country you are in. Only the country and the day are sent; the phone works out the state itself. Your IP address is seen.
- **Accident black spots (GitHub; can be switched off):** a table for Germany that is the same for everyone (data: the statistical offices' accident atlas), downloaded about once a month. No position is sent.
- **Webcams on the Brenner motorway (Open Data Hub South Tyrol, Autostrada del Brennero, Italy):** when a route goes along the A22, the app downloads the list of its cameras, and the pictures once you open them. Your IP address is seen; not your position.
- **Panoramax (panoramax.xyz and its members' servers), only when you tap "Street photo":** it receives an area of about 90 m around the place you opened, and your IP address. With your own Mapillary token, Mapillary is asked after it.
- **Transitous (transitous.org), only when you tap "Park+Ride":** it receives up to three car parks, your destination and the time, and your IP address; not your position.
- **Mangrove (Open Reviews Association; can be switched off):** reviews on a place's card. It receives an area of about 200 m around a named place you open, and your IP address.
- **OpenStreetMap notes, only when you send one:** the place and the text you write. Both become public, without your name.
- **Your own WebDAV storage (for example Nextcloud), only when you set it up:** Home, Work, your places and favourites are kept there as one file. The password is stored encrypted on the device.
- **HERE, only with your own key:** speed limits and the tolls of a route. For speed limits it receives your last few positions (up to five), for the tolls the start, the end and up to 20 points of the route you choose, and each time the key and your IP address. The tolls can be switched off in Settings.
- **Mapillary (Meta, USA), only with your own token:** speed limits from signs on street photos. It receives an area of about 2 km around you, the token and your IP address.
- **DGT (Spain):** when you are in Spain, the app downloads the DGT's public file of live traffic incidents (nap.dgt.es). It is the same file for everyone: no position or other information about you is sent.
- **Extra 3D buildings (Cloudflare R2):** to draw buildings that OpenStreetMap doesn't have, the app downloads files that each cover a square up to about 50 km across, from the same storage. Your IP address and which files are downloaded can be seen, so roughly which area the map is showing.
- **Speed limits (GitHub):** the limits of the roads around you come from the original project's offline map files on GitHub, in squares about 1.5 km across. Which squares are downloaded, and so roughly where you are, can be seen with your IP address. Limits for certain hours are asked of OpenStreetMap (Overpass) with a rounded position.
- **Low emission zones and speed cameras (Cloudflare R2):** now and then the app downloads one list of the world's zones and one of its speed cameras from the original project's storage. They are the same files for everyone.
- **Closures and roadworks in England, France, Finland, the Netherlands, Luxembourg, New Zealand and parts of Australia, Canada and the USA (Cloudflare R2):** with no TomTom key, in or near these countries the app downloads closures, roadworks and queues from the original project's storage, in squares of about 28 km near you or along the route. Your IP address and which squares are downloaded can be seen, so roughly which area you are in or driving through.
- **OpenStreetMap services (Nominatim, Photon, Overpass):** place search, addresses, speed limits and road details near you, the roundabouts and motorway exits along your route, a fuel station when the tank runs low, what there is around your charging stops, and which country you are in (asked with a rounded position).
- **OpenStreetMap walking and cycling routes (routing.openstreetmap.de):** used when there is no TomTom key, or if TomTom fails. It receives where the walk or ride starts and ends.
- **Met Office:** UK weather, only if you add your own free Met Office key. It receives your position to about 10 metres, and your key.
- **Open-Meteo and RainViewer:** the weather and rain radar for your area. With Live weather switched on, an electric car also asks Open-Meteo for the temperature where you are, and, when the Terrain Tiles below don't answer, for the heights of points spread along your route (to work out how hills and cold change the battery use). Those points are the route's shape, so Open-Meteo can see where you are heading. Nothing else about you is sent.
- **Terrain Tiles (Amazon Web Services open data):** ground heights for the hill shading (only with Hill shading switched on) and, for electric cars, for the battery estimate. It receives the area of the map you're looking at, or which squares of about 12 km your route runs through, plus your IP address. The squares for the route are kept on your device.
- **Postcodes.io:** looking up UK postcodes you search for.
- **Fuel price services** (the UK government's Fuel Finder and similar official services in other countries): fuel prices near you or along your route, only when you use fuel features.
- **GeoNames:** town names for offline use, downloaded only when you choose offline maps.
- **Lane data (Cloudflare R2):** to draw road lanes, the app downloads small pieces of road data, each covering an area about 11 km across, from the original project's storage. Your IP address and which pieces are downloaded can be seen, so roughly which area the map is showing, but not where in it you are. Nothing else about you is sent.
- **3D landmarks (Cloudflare R2):** the app downloads 3D models of well-known buildings near the part of the map you are looking at, from the original project's storage (or, if it can't be reached, from a second copy on GitHub Pages). Your IP address and which models are downloaded can be seen, so roughly which area the map is showing, but not where you are, your route or who you are. Nothing is downloaded while 3D landmarks are switched off.
- **Offline search files (Cloudflare R2):** when you download an offline area, the app also downloads that area's search files from the original project's storage, hosted on Cloudflare R2. It is the same file for everyone: only which area is downloaded and your IP address are seen. Searching these files happens on your device, so nothing you type is sent. With no TomTom key, the app also downloads small search files, where the storage has them, for the area round you and for towns you search for. Your IP address and which files are downloaded can be seen, so roughly which area you are in or searching, but not what you typed.
- **Road files (Cloudflare R2):** with no TomTom key and no downloaded area, the app downloads small road files from the same storage, where it has them, for the area round you and for the trips you plan. Your route is worked out on your device. Your IP address and which files are downloaded can be seen, so roughly which areas a trip starts in, passes through and ends in, but not the addresses or the route.
- **Live chargers (Cloudflare R2):** when you look for chargers or an electric trip is planned, the app downloads how many are free from the same storage. For Great Britain it is one file for everyone. For other countries it is squares of about 28 km, near you or along the route, so roughly which areas you are looking at can be seen, together with your IP address.
- **Offline packs (GitHub):** the offline maps you choose are downloaded from GitHub. They are the same files for everyone: nothing about you is sent. The UK packs include postcodes from Ordnance Survey's Code-Point Open (Contains Ordnance Survey data © Crown copyright and database right 2026. Contains Royal Mail data © Royal Mail copyright and database right 2026. Contains National Statistics data © Crown copyright and database right 2026), and the US packs include ZIP codes from the U.S. Census Bureau, so postcodes can be found with no signal, on the device.

## Optional features

- **Fuel level from the car:** for a petrol or diesel car, the app reads the fuel level over Android Auto when you allow it, to warn you when the range gets short. It stays on your device.
- **Battery level from a widget:** for an electric car, you can pick the home-screen widget of your car maker's app. The app reads the battery level and range from it, on your device, and sends them nowhere. With automatic refresh on, the widget asks the car maker's own server through the car maker's app. To list the widgets, the GitHub version may see which apps are installed; that list never leaves your device.
- **Electric car data:** when you pick your car's model, the app downloads an open list of electric cars. It is the same file for everyone.
- **Voice search:** when you tap the microphone, your speech is turned into text by your device's speech recognition service (usually Google's). The app receives only the text.
- **Send to car:** if you pair your phone with a head unit, places you send travel through ntfy.sh, a free message relay. They are scrambled with your pairing code, so only your paired devices can read them.
- **Now playing:** if you give the app notification access, it reads the song title and artist from your music app's notification to show them on the map. This stays on your device.
- **Sharing your ETA:** when you choose to share, the app hands a message to the app you pick. Nothing is sent unless you do this. During a route this makes a live link by default (it can be switched off in Settings > Places & trips): until you arrive or stop sharing, your position, direction, arrival time and distance left go to this app's own server (hosted on Cloudflare) every 30 seconds, with a random ID of your installation and the name you entered, if any. Your destination isn't sent. Anyone with the link can see them. Afterwards, or 30 minutes after the last update, the page no longer shows where you are, and the server deletes the trip about a day later. The page loads its map from OpenStreetMap and a script from unpkg.com, which see the IP address of whoever opens it.
- **Reports from other drivers:** if you choose to share your reports, a report you make (its type, such as police or hazard, its position, and which way you were going) is sent to the original project's report server, hosted on Cloudflare, and shown on other Horizon drivers' maps. With it goes a random ID made on your device, not linked to you or any account; Settings can make a new one at any time. No name, email, route, speed or trip is sent. To show other drivers' reports, the app asks the server for the area of the map you're looking at and the road ahead, on a coarse grid (about 10 km squares), and the answer for each square is shared with others for 90 seconds. Tapping Still there or Gone sends that answer with the same random ID. On the server, the random ID is kept only as a scrambled code that changes every day, used to stop floods of reports and duplicate votes; it can't be turned back into your ID. Reports are deleted when they run out (from under an hour to a few days, depending on the type) and votes after 15 days. You can turn showing and sharing off in Settings > Alerts > Reports from other drivers.
- **Speed limits reported by drivers:** with the speed limit source on Auto, the app asks this app's own server (hosted on Cloudflare) which limits drivers reported in the area around you, on a coarse grid (about 10 km squares), with a new random ID each time. When you report a limit yourself, its position, your direction, the limit and a random ID used only for these reports are sent; the ID makes each device count once and isn't shown to anyone. Reports count for a year. Settings > Speed & limits > Limits reported by drivers switches both off.
- **Reporting a problem:** the app can open a pre-filled GitHub issue in your browser. Nothing is sent unless you submit it yourself.

## Location

The app uses your precise location to show where you are, give directions and find places near you. While you navigate, it keeps using your location with a visible notification, so directions continue when the screen is off or another app is in front. It does not collect location when you are not using it or navigating.

## Children

The app is not directed at children under 13.

## Changes to this policy

If this policy changes, the new version will be published at this same address with a new date.

## Contact

Email the developer at the address shown on the app's Google Play page, or open an issue at [github.com/phil07/Horizon-Maps](https://github.com/phil07/Horizon-Maps/issues).
