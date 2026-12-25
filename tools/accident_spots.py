"""Accident black spots in Germany for the app: the statistical offices' accident atlas (Unfallatlas, dl-de/by-2-0) of the last three years on file,
cut down to the places where serious accidents keep happening.

usage: accident_spots.py out.tsv file.zip [file.zip ...]     (one zip with a CSV a year)
Each line: latitude, longitude, serious accidents (someone killed or badly hurt), all accidents with injuries, serious ones with a motorcycle.
A place is a circle of 75 m with at least three serious accidents with a motor vehicle.
"""
import collections
import csv
import io
import math
import sys
import zipfile

RADIUS_M = 75.0
SERIOUS = 3
CELL = 0.001


def rows(path):
    with zipfile.ZipFile(path) as z:
        name = max((n for n in z.namelist() if n.lower().endswith((".csv", ".txt"))), key=lambda n: z.getinfo(n).file_size)
        with z.open(name) as f:
            for r in csv.DictReader(io.TextIOWrapper(f, encoding="utf-8-sig", errors="replace"), delimiter=";"):
                yield {k.strip().upper(): (v or "").strip() for k, v in r.items() if k}


def read(paths):
    out = []
    for p in paths:
        n = 0
        for r in rows(p):
            try:
                lat, lon = float(r["YGCSWGS84"].replace(",", ".")), float(r["XGCSWGS84"].replace(",", "."))
                severity = int(r["UKATEGORIE"])
            except (KeyError, ValueError):
                continue
            bike = r.get("ISTKRAD") == "1"
            motor = bike or r.get("ISTPKW") == "1" or r.get("ISTGKFZ") == "1" or r.get("ISTLKW") == "1" or r.get("ISTSONSTIGE") == "1" or r.get("ISTSONSTIG") == "1"
            if not motor or not (47 < lat < 55.2 and 5.5 < lon < 15.3):
                continue
            out.append((lat, lon, severity <= 2, bike))
            n += 1
        print(p, n, "accidents with a motor vehicle")
        if n < 50000:
            raise SystemExit("too few accidents in %s: the file has changed" % p)
    return out


def metres(a, b):
    return math.hypot((a[0] - b[0]) * 110540.0, (a[1] - b[1]) * 111320.0 * math.cos(math.radians(a[0])))


def spots(acc):
    grid = collections.defaultdict(list)
    for i, a in enumerate(acc):
        grid[(int(a[0] / CELL), int(a[1] / CELL))].append(i)

    def near(a):
        x, y = int(a[0] / CELL), int(a[1] / CELL)
        return [j for dx in (-1, 0, 1) for dy in (-2, -1, 0, 1, 2) for j in grid.get((x + dx, y + dy), ()) if metres(a, acc[j]) <= RADIUS_M]

    found = []
    for i, a in enumerate(acc):
        if a[2]:
            js = near(a)
            serious = sum(acc[j][2] for j in js)
            if serious >= SERIOUS:
                found.append((serious, len(js), i, js))
    # (the worst first; an accident counts for one place only)
    found.sort(key=lambda s: (-s[0], -s[1], s[2]))
    used, out = set(), []
    for _, _, i, js in found:
        js = [j for j in js if j not in used]
        bad = [j for j in js if acc[j][2]]
        if len(bad) < SERIOUS:
            continue
        used.update(js)
        out.append((sum(acc[j][0] for j in bad) / len(bad), sum(acc[j][1] for j in bad) / len(bad), len(bad), len(js), sum(acc[j][3] for j in bad)))
    return out


def main(out, *paths):
    found = spots(read(paths))
    print(len(found), "places;", collections.Counter(min(s[2], 8) for s in found), "with motorcycles:", sum(s[4] >= 2 for s in found))
    if not 300 <= len(found) <= 60000:
        raise SystemExit("not a likely number of places")
    with open(out, "w", encoding="utf-8") as f:
        for s in sorted(found):
            f.write("%.5f\t%.5f\t%d\t%d\t%d\n" % s)


if __name__ == "__main__":
    main(*sys.argv[1:])
