#!/usr/bin/env python3
"""Where the Danish petrol stations of Circle K, INGO, Q8 and F24 are: app/src/main/assets/dkfuel.txt.

Danish fuel companies must publish the price at each station (BEK 1351/2025, section 16 a). These four give an address but no position, so the
position comes from OpenStreetMap here (the address, then the station of that name beside it), once, instead of the app looking up hundreds of addresses. Run it again when stations have opened.
One line each: the company's feed (c: Circle K and INGO, q: Q8 and F24) and station id, latitude, longitude.
"""
import json, math, os, re, subprocess, sys, time, urllib.parse

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "dkfuel.txt")
BRANDS = {"circle k": "circle", "ingo": "ingo", "q8": "q8", "f24": "f24"}

def get(url, *more):
    for n in range(3):
        try: return json.loads(subprocess.run(["curl", "-sSL", "--compressed", "-m", "90", "-A", "HorizonNav", *more, url], capture_output=True, check=True).stdout)
        except Exception as e: last = e; time.sleep(4)
    raise last

def stations():
    for s in get("https://api.circlek.com/eu/prices/v1/fuel/countries/DK", "-H", "X-App-Name: PRICES")["sites"]:
        a = s["address"]; yield "c" + s["id"], "ingo" if s["name"].upper().startswith("INGO") else "circle", a["street"], a["postalCode"], a["city"]
    for s in get("https://beta.q8.dk/Station/GetStationPrices?page=1&pageSize=2000")["data"]["stationsPrices"]:
        m = re.match(r"^(.*?)\s+(\d{4})\s+Danmark$", s["address"].strip())
        yield "q" + s["stationId"], s["stationName"].lower(), m[1] if m else s["address"], m[2] if m else "", ""

def osm():
    q = '[out:json][timeout:60];area["ISO3166-1"="DK"][admin_level=2]->.a;nwr["amenity"="fuel"](area.a);out center tags;'
    for host in ("overpass.kumi.systems", "overpass-api.de", "maps.mail.ru/osm/tools/overpass", "overpass.kumi.systems"):
        try: els = get(f"https://{host}/api/interpreter", "--data-urlencode", "data=" + q)["elements"]
        except Exception as e: print(host, e, file=sys.stderr); continue
        out = []
        for e in els:
            t = e.get("tags", {}); c = e.get("center", e)
            name = " ".join(t.get(k, "") for k in ("brand", "name", "operator")).lower()
            out.append((next((v for k, v in BRANDS.items() if k in name), ""), c["lat"], c["lon"]))
        return out
    raise SystemExit("OpenStreetMap didn't answer")

def metres(a, b):
    return math.hypot((a[0] - b[0]) * 111195, (a[1] - b[1]) * 111195 * math.cos(math.radians(a[0])))

def address(street, post, city):
    """Where the address is, or None. At most one a second, as OpenStreetMap's search asks."""
    m = re.match(r"^(.*?)[ ,]+(\d+)", street)
    for q in dict.fromkeys(([f"{m[1]} {m[2]}, {post}"] if m else []) + [f"{street}, {post} {city}"]):
        time.sleep(1.1)
        try: found = get("https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&countrycodes=dk&limit=1&q=" + urllib.parse.quote(q))
        except Exception as e: print(q, e, file=sys.stderr); continue
        if found and (not post or found[0]["address"].get("postcode", post) == post): return float(found[0]["lat"]), float(found[0]["lon"]), found[0]["addresstype"] in ("place", "building", "amenity", "shop")
    return None

def main():
    marks = osm(); lines = []; left = []
    for id_, brand, street, post, city in stations():
        at = address(street, post, city)
        if not at: left.append(f"{id_} {brand} {street}, {post} {city}: address not found"); continue
        near = min((m for m in marks if m[0] == brand), key=lambda m: metres(at, m[1:]), default=None)
        # (a street without the house number is only good enough with the station of that name on it)
        if near and metres(at, near[1:]) < (400 if at[2] else 1500): lines.append(f"{id_}\t{near[1]:.5f}\t{near[2]:.5f}")
        elif at[2]: lines.append(f"{id_}\t{at[0]:.5f}\t{at[1]:.5f}")
        else: left.append(f"{id_} {brand} {street}, {post} {city}: only the street found")
    print(len(lines), "stations,", len(left), "left out"); print("\n".join(left))
    if len(lines) < 350: raise SystemExit("Too few: file not written")
    with open(OUT, "w") as f: f.write("\n".join(sorted(lines)) + "\n")

if __name__ == "__main__": main()
