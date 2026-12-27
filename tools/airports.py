"""app/src/main/assets/airports.txt: where the public front of each airport's terminals is.

  terminals.json  Overpass: [out:json][timeout:90];nwr["aeroway"="terminal"];out center qt;
  airports.csv    https://davidmegginson.github.io/ourairports-data/airports.csv (public domain)

One line an airport with scheduled flights: its middle, then the front of each terminal (hundred-thousandths of a degree, the fronts as steps
from the middle). A terminal has the runway on one side and the road and car park on the other, so its front is taken 80 m from its middle,
away from the airport's own middle.
"""
import csv, json, math, re, sys
T, A, OUT = sys.argv[1:4]
SKIP = re.compile(r"cargo|fracht|freight|貨物|货运|화물|general aviation|private|privat|fbo|vip|executive|military|catering|heli|abandon|former|disused|old terminal|bus|maintenance|hangar", re.I)
ts = []
for e in json.load(open(T))["elements"]:
    c = e.get("center") or e; t = e.get("tags", {})
    if SKIP.search(" ".join(str(t.get(k, "")) for k in ("name", "name:en", "operator", "description", "terminal", "building"))) or t.get("access") in ("private", "no"): continue
    ts.append((c["lat"], c["lon"]))
grid = {}
for p in ts: grid.setdefault((math.floor(p[0] * 10), math.floor(p[1] * 10)), []).append(p)
def vec(a, b): return ((b[0] - a[0]) * 111320, (b[1] - a[1]) * 111320 * math.cos(math.radians(a[0])))
lines = []; n = 0
for r in csv.DictReader(open(A, encoding="utf-8")):
    if r["scheduled_service"] != "yes" or r["type"] not in ("large_airport", "medium_airport", "small_airport"): continue
    c = (float(r["latitude_deg"]), float(r["longitude_deg"])); far = 4500 if r["type"] == "large_airport" else 2500
    near = [p for i in (-1, 0, 1) for j in (-1, 0, 1) for p in grid.get((math.floor(c[0] * 10) + i, math.floor(c[1] * 10) + j), []) if math.hypot(*vec(c, p)) <= far]
    out = []
    for p in sorted(near, key=lambda p: math.hypot(*vec(c, p))):
        y, x = vec(c, p); d = math.hypot(y, x); s = 80 if d > 250 else 0
        q = (p[0] + (y / d * s if d else 0) / 111320, p[1] + (x / d * s if d else 0) / (111320 * math.cos(math.radians(p[0]))))
        if all(math.hypot(*vec(q, o)) > 150 for o in out): out.append(q)
    if not out: continue
    n += len(out); la, lo = round(c[0] * 1e5), round(c[1] * 1e5)
    lines.append(" ".join(map(str, [la, lo] + [v for q in out[:12] for v in (round(q[0] * 1e5) - la, round(q[1] * 1e5) - lo)])))
open(OUT, "w").write("\n".join(lines) + "\n")
print(len(ts), "terminals;", len(lines), "airports,", n, "fronts")
