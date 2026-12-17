from hashlib import sha256
from pathlib import Path
import json
import sys


def compact_coordinates(values):
    if isinstance(values[0], (int, float)):
        return [round(value, 5) for value in values]
    return [compact_coordinates(value) for value in values]


source = Path(sys.argv[1])
target = Path(__file__).resolve().parents[1] / "shared/map-styles"
manifest = json.loads((target.parent / "resources.json").read_text())["boundaries"]
for layer, output_name in (
    ("admin_0_countries", "country"),
    ("admin_1_states_provinces", "provinces"),
):
    filename = f"{layer}.geojson"
    data = (source / filename).read_bytes()
    if sha256(data).hexdigest() != manifest["sources"][filename]["sha256"]:
        raise ValueError(f"Source checksum mismatch: {filename}")
    collection = json.loads(data)
    features = []
    for feature in collection["features"]:
        properties = feature["properties"]
        if (properties.get("ADM0_A3") or properties.get("adm0_a3")) != "IDN":
            continue
        geometry = feature["geometry"]
        code = properties["iso_3166_2"] if output_name == "provinces" else "IDN"
        name = properties["name"] if output_name == "provinces" else "Indonesia"
        features.append({
            "type": "Feature",
            "id": code,
            "properties": {"code": code, "name": name},
            "geometry": {"type": geometry["type"], "coordinates": compact_coordinates(geometry["coordinates"])},
        })
    if len(features) != (33 if output_name == "provinces" else 1):
        raise ValueError(f"Unexpected feature count for {output_name}")
    output = {"type": "FeatureCollection", "features": sorted(features, key=lambda feature: feature["id"])}
    (target / f"indonesia-{output_name}.geojson").write_text(json.dumps(output, ensure_ascii=False, separators=(",", ":")) + "\n")
