"""Charging prices in the Netherlands for the app: NDW's two open files (CC0, about 22 MB together) cut down to one small table.

usage: nl_prices.py locations_ocpi.json.gz tariffs_ocpi.json.gz out.tsv
Each line: latitude, longitude, kW, 1 for direct current, euros a kWh, euros for each charge, and "from:euros" for prices by the minute.
"""
import gzip
import json
import sys

FAST_KW = 40


def minutes(elements):
    """Prices by the minute, as {from minute: euros}: the dearest where several apply."""
    out = {}
    for el in elements:
        r = el.get("restrictions") or {}
        start = int((r.get("min_duration") or 0) / 60)
        for pc in el["price_components"]:
            if pc["type"] in ("TIME", "PARKING_TIME") and pc["price"]:
                out[start] = max(out.get(start, 0.0), tax(pc) / 60.0)
        end = r.get("max_duration")
        if end and any(pc["type"] in ("TIME", "PARKING_TIME") and pc["price"] for pc in el["price_components"]):
            out.setdefault(int(end / 60), 0.0)
    return out


def tax(pc):
    """The price to pay: with its VAT where the file names one (it is on top then)."""
    vat = pc.get("vat") or 0
    return pc["price"] * (1 + (vat if vat < 1 else vat / 100.0))


def price(t):
    if t.get("currency") != "EUR" or t.get("type") not in (None, "REGULAR", "AD_HOC_PAYMENT"):
        return None
    kwh = fee = 0.0
    for el in t["elements"]:
        if (el.get("restrictions") or {}).get("reservation"):
            continue
        for pc in el["price_components"]:
            if pc["type"] == "ENERGY":
                kwh = max(kwh, tax(pc))
            elif pc["type"] == "FLAT":
                fee = max(fee, tax(pc))
    if not 0.05 <= kwh <= 3.0:
        return None
    return kwh, fee if fee <= 20 else 0.0, minutes(t["elements"])


def main(locations, tariffs, out):
    with gzip.open(tariffs, "rt", encoding="utf-8") as f:
        prices = {}
        for t in json.load(f):
            p = price(t)
            if p:
                prices[t["id"]] = (t.get("type") == "AD_HOC_PAYMENT", p)
    with gzip.open(locations, "rt", encoding="utf-8") as f:
        places = json.load(f)
    lines = set()
    for place in places:
        c = place.get("coordinates") or {}
        try:
            lat, lon = float(c["latitude"]), float(c["longitude"])
        except (KeyError, TypeError, ValueError):
            continue
        for e in place.get("evses") or []:
            for k in e.get("connectors") or []:
                kw = (k.get("max_electric_power") or 0) / 1000.0
                if kw < FAST_KW:
                    continue
                found = [prices[i] for i in k.get("tariff_ids") or [] if i in prices]
                if not found:
                    continue
                # (the price without a contract where there is one, else the dearest: never cheaper than it turns out)
                kwh, fee, mins = max([p for adhoc, p in found if adhoc] or [p for _, p in found], key=lambda p: p[0])
                steps = " ".join("%d:%.3f" % (m, v) for m, v in sorted(mins.items()) if v <= 5)
                lines.add("%.5f\t%.5f\t%d\t%d\t%.3f\t%.2f\t%s" % (lat, lon, round(kw), k.get("power_type") == "DC", kwh, fee, steps))
    if len(lines) < 500:
        raise SystemExit("only %d prices: the files have changed" % len(lines))
    with open(out, "w", encoding="utf-8") as f:
        f.write("\n".join(sorted(lines)) + "\n")
    print(len(lines), "prices")


if __name__ == "__main__":
    main(*sys.argv[1:4])
