"""The outlines of Europe's and Japan's weather warning areas for the app: MeteoAlarm's own list (EMMA_ID), with fewer points.

usage: warn_areas.py MeteoAlarm_Geocodes_<date>.json MeteoAlarm_Geocodes-Aliases_<date>.csv app/src/main/assets/warnareas.txt class10s.json
(the first two from gitlab.com/meteoalarm-pm-group/documents). Made by hand when MeteoAlarm brings out a new list, about twice a year;
Japan's from www.jma.go.jp/bosai/common/const/geojson/class10s.json, with the regions' names in English and Japanese as their "codes").
Each line: code, the codes some countries use instead, and the rings: points in 1/100 degree, latitude and longitude, each as the
difference to the point before. Countries with a source of their own, or that send outlines with their warnings, are left out.
"""
import csv
import json
import sys

LEAVE = {"DE", "AT", "CH", "SI", "IS", "LV"}
KINDS = {"NUTS2", "NUTS3"}
TOLERANCE = 0.01


def fewer(pts, tol):
    """Douglas-Peucker, without recursion."""
    keep = {0, len(pts) - 1}
    todo = [(0, len(pts) - 1)]
    while todo:
        a, b = todo.pop()
        (ax, ay), (bx, by) = pts[a], pts[b]
        dx, dy = bx - ax, by - ay
        n = dx * dx + dy * dy
        far, at = tol * tol, None
        for i in range(a + 1, b):
            x, y = pts[i]
            t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / n)) if n else 0.0
            d = (ax + t * dx - x) ** 2 + (ay + t * dy - y) ** 2
            if d > far:
                far, at = d, i
        if at is not None:
            keep.add(at)
            todo += [(a, at), (at, b)]
    return [pts[i] for i in sorted(keep)]


def ring(coords):
    pts = [(c[0], c[1]) for c in coords]
    half = len(pts) // 2
    pts = fewer(pts[:half + 1], TOLERANCE)[:-1] + fewer(pts[half:], TOLERANCE) if half > 1 else pts
    out = []
    for x, y in pts:
        p = (round(y * 100), round(x * 100))
        if not out or p != out[-1]:
            out.append(p)
    if len(out) > 1 and out[0] == out[-1]:
        out.pop()
    if len(out) < 3:
        return None
    la = lo = 0
    s = []
    for y, x in out:
        s.append("%d %d" % (y - la, x - lo))
        la, lo = y, x
    return " ".join(s)


def japan(path):
    lines = []
    parts = {}
    for f in json.load(open(path, encoding="utf-8"))["features"]:
        p, g = f["properties"], f["geometry"]
        # (small islands are in there a second time, drawn thicker and without an English name)
        if "enName" not in p or not g:
            continue
        polys = [g["coordinates"]] if g["type"] == "Polygon" else g["coordinates"]
        parts.setdefault((p["code"], p["enName"], p["name"]), []).extend(r for r in (ring(q[0]) for q in polys) if r)
    for (code, en, ja), rings in parts.items():
        if rings:
            lines.append("|".join(["JP" + code, en.replace(",", " ") + "," + ja, ";".join(rings)]))
    if len(lines) < 120:
        sys.exit("only %d regions of Japan: not written" % len(lines))
    return lines


def main(geo, aliases, out, jma):
    other = {}
    with open(aliases, encoding="utf-8") as f:
        for r in csv.DictReader(f):
            if r["ALIAS_TYPE"] in KINDS:
                other.setdefault(r["CODE"], []).append(r["ALIAS_CODE"])
    lines = []
    for f in json.load(open(geo, encoding="utf-8"))["features"]:
        p, g = f["properties"], f["geometry"]
        if p["country"] in LEAVE or not g:
            continue
        polys = [g["coordinates"]] if g["type"] == "Polygon" else g["coordinates"]
        rings = [r for r in (ring(q[0]) for q in polys) if r]
        if rings:
            lines.append("|".join([p["code"], ",".join(other.get(p["code"], [])), ";".join(rings)]))
    if len(lines) < 1000:
        sys.exit("only %d areas: not written" % len(lines))
    lines += japan(jma)
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(sorted(lines)) + "\n")
    print(len(lines), "areas")


if __name__ == "__main__":
    main(*sys.argv[1:])
