"""Official data of single countries cut down to small tables, which the app gets from the "app" release.

usage: country_data.py ch chargers_de.json ecb-daily.xml ch_chargers.tsv ch_prices.tsv
       country_data.py no tolls.json cameras.json no_tolls.tsv no_cameras.tsv

ch: Switzerland's charging stations (Swiss Federal Office of Energy, ich-tanke-strom.ch; free to use with its name, commercially only with
    its permission). ch_chargers: latitude, longitude, kW, network, number of points, (empty), station, (empty), as the app keeps its other
    countries. ch_prices: latitude, longitude, kW, 1 for direct current, euros a kWh, euros for each charge. Francs are turned into
    euros at the European Central Bank's rate of the day. Prices by the minute are left out with their charge point: the file doesn't say
    from which minute on they count.
no: Norway's toll stations and speed cameras (Statens vegvesen, NVDB, NLOD). no_tolls: latitude, longitude, name, kroner for a car and in
    the rush hour, for a lorry and in the rush hour, the rush hours ("06:30-08:59 14:30-16:29"), and the group and minutes in which only
    one passage is paid. no_cameras: latitude, longitude.
"""
import html
import json
import re
import sys


def write(path, lines, least):
    if len(lines) < least:
        sys.exit("%s: only %d lines, not written" % (path, len(lines)))
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines) + "\n")
    print(path, len(lines))


def clean(s):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]*>", "", html.unescape(s or ""))).strip()


def swiss(source, rates, chargers, prices):
    m = re.search(r"currency=['\"]CHF['\"]\s+rate=['\"]([\d.]+)", open(rates, encoding="utf-8").read())
    franc = 1.0 / float(m.group(1))
    if not 0.5 < franc < 2.0:
        sys.exit("a franc for %.2f euros?" % franc)
    sites, costs = [], set()
    for f in json.load(open(source, encoding="utf-8"))["features"]:
        g = f.get("geometry") or {}
        if g.get("type") != "Point":
            continue
        lon, lat = g["coordinates"][:2]
        if not (45.7 < lat < 47.9 and 5.8 < lon < 10.6):
            continue
        d = f["properties"]["description"]
        op = re.search(r"Betreiber</td><td>(.*?)</td>", d)
        op = clean(op.group(1)) if op else ""
        points = {}
        for table in re.findall(r'<table class="evse-overview.*?</table>', d, re.S):
            kw = 0
            for plug, power, price in re.findall(r"<td>Steckdose ([^<]*)<br/>([^<]*)kW<br/>([^<]*)</td>", table):
                v = 0.0 if "NaN" in power else float(power or 0)
                kw = max(kw, round(v))
                p = re.fullmatch(r"\s*([\d.]+) (CHF|EUR)/kWh(?: \+ ([\d.]+) (CHF|EUR)/Ladung)?\s*", price)
                if p:
                    kwh = float(p.group(1)) * (franc if p.group(2) == "CHF" else 1.0)
                    fee = float(p.group(3) or 0) * (franc if p.group(4) == "CHF" else 1.0)
                    if 0.05 <= kwh <= 3.0 and fee <= 20:
                        costs.add("%.5f\t%.5f\t%d\t%d\t%.4f\t%.2f" % (lat, lon, round(v), "CCS" in plug or "CHAdeMO" in plug, kwh, fee))
            points[kw] = points.get(kw, 0) + 1
        for kw, n in points.items():
            sites.append("\t".join(["%.5f" % lat, "%.5f" % lon, str(kw), op, str(n), "", f["properties"]["location_id"], ""]))
    write(chargers, sorted(sites), 5000)
    write(prices, sorted(costs), 1000)


def place(o):
    m = re.search(r"\(([-\d.]+) ([-\d.]+)", o["geometri"]["wkt"])
    lat, lon = float(m.group(1)), float(m.group(2))
    return (lat, lon) if 57 < lat < 72 and 4 < lon < 32 else None


def norway(tolls, cameras, out_tolls, out_cameras):
    def items(path):
        d = json.load(open(path, encoding="utf-8"))
        for o in d["objekter"]:
            if o.get("geometri"):
                p = place(o)
                if p:
                    yield p, {e["navn"]: e.get("verdi") for e in o.get("egenskaper", [])}

    lines = []
    for (lat, lon), e in items(tolls):
        car = e.get("Takst liten bil")
        if car is None:
            continue
        big = e.get("Takst stor bil") or car
        rush = ["%s-%s" % (e[a], e[b]) for a, b in (("Rushtid morgen, fra", "Rushtid morgen, til"), ("Rushtid ettermiddag, fra", "Rushtid ettermiddag, til")) if e.get(a) and e.get(b)]
        lines.append("\t".join(str(x) for x in ["%.5f" % lat, "%.5f" % lon, clean(e.get("Navn bomstasjon")), car, e.get("Rushtidstakst liten bil") or car, big,
                     e.get("Rushtidstakst stor bil") or big, " ".join(rush), e.get("Timesregel, passeringsgruppe") or "", e.get("Timesregel, varighet") or 0]))
    write(out_tolls, sorted(lines), 200)
    write(out_cameras, sorted("%.5f\t%.5f" % p for p, _ in items(cameras)), 200)


{"ch": swiss, "no": norway}[sys.argv[1]](*sys.argv[2:])
