import csv
import json
from pathlib import Path

data = Path(__file__).resolve().parents[1] / "shared/datasets"
fixture = json.loads((data / "fixture.json").read_text())
assets = {asset["id"]: asset for asset in fixture["assets"]}
facilities = {facility["id"]: facility for facility in fixture["facilities"]}
with (data / "sample-activities.csv").open(newline="", encoding="utf-8") as sample:
    rows = list(csv.DictReader(sample))

for row, activity in zip(rows, fixture["activities"], strict=True):
    assert row.pop("activityId") == activity["id"]
    asset = assets[activity["assetId"]]
    facility = facilities[asset["facilityId"]]
    for prefix, entity in (("asset", asset), ("facility", facility)):
        for suffix, field in (("Id", "id"), ("Name", "name"), ("RegionCode", "regionCode")):
            assert row.pop(prefix + suffix) == entity[field]
        for suffix in ("Longitude", "Latitude"):
            assert float(row.pop(prefix + suffix)) == entity["coordinates"][suffix.lower()]
    for field in ("timestamp", "regionCode", "category", "status", "unit"):
        assert row.pop(field) == activity[field]
    for field in ("longitude", "latitude"):
        assert float(row.pop(field)) == activity["coordinates"][field]
    assert float(row.pop("value")) == activity["value"]
    assert not row

print(f"CSV round-trip matches all {len(rows)} fixture rows and their entity references.")
