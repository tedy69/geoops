use std::{
    collections::{BTreeMap, HashSet},
    fs::{self, File},
    io::{self, Read},
    path::Path,
};

use chrono::{DateTime, Utc};
use geojson::{Geometry, GeometryValue};
use serde::{Deserialize, Serialize};
use tempfile::NamedTempFile;

use crate::{
    domain::{
        deserialize_timestamp, Activity, Asset, Coordinates, Dataset, Facility, Metadata, Records,
        Regions, Relationship, Status,
    },
    error::{Error, Result},
};

const MAX_IMPORT_BYTES: u64 = 32 * 1024 * 1024;
const CSV_FIELDS: [&str; 19] = [
    "activityId",
    "assetId",
    "assetName",
    "assetRegionCode",
    "assetLongitude",
    "assetLatitude",
    "facilityId",
    "facilityName",
    "facilityRegionCode",
    "facilityLongitude",
    "facilityLatitude",
    "timestamp",
    "regionCode",
    "category",
    "status",
    "longitude",
    "latitude",
    "value",
    "unit",
];

#[derive(Clone, Copy, Debug, PartialEq)]
pub(crate) enum ImportFormat {
    Csv,
    GeoJson,
}

fn file_extension(path: &Path) -> Option<String> {
    if !path.is_absolute() {
        return None;
    }
    path.extension()?.to_str().map(str::to_ascii_lowercase)
}

pub(crate) fn read_import(path: &Path, regions: &Regions) -> Result<Dataset> {
    let format = match file_extension(path).as_deref() {
        Some("csv") => ImportFormat::Csv,
        Some("geojson") => ImportFormat::GeoJson,
        _ => return Err(Error::FileType("CSV or GeoJSON")),
    };
    if !fs::symlink_metadata(path)
        .map_err(|_| Error::ReadFile)?
        .is_file()
    {
        return Err(Error::FileType("CSV or GeoJSON"));
    }
    let file = File::open(path).map_err(|_| Error::ReadFile)?;
    let metadata = file.metadata().map_err(|_| Error::ReadFile)?;
    if !metadata.is_file() {
        return Err(Error::FileType("CSV or GeoJSON"));
    }
    if metadata.len() > MAX_IMPORT_BYTES {
        return Err(Error::Input("Choose an import file of 32 MiB or less."));
    }
    let mut bytes = Vec::new();
    file.take(MAX_IMPORT_BYTES + 1)
        .read_to_end(&mut bytes)
        .map_err(|_| Error::ReadFile)?;
    parse_import(format, &bytes, regions)
}

pub(crate) fn parse_import(
    format: ImportFormat,
    bytes: &[u8],
    regions: &Regions,
) -> Result<Dataset> {
    if bytes.len() as u64 > MAX_IMPORT_BYTES {
        return Err(Error::Input("Choose an import file of 32 MiB or less."));
    }
    let bytes = bytes.strip_prefix(b"\xEF\xBB\xBF").unwrap_or(bytes);
    let records = match format {
        ImportFormat::Csv => parse_csv(bytes)?,
        ImportFormat::GeoJson => parse_geojson(bytes)?,
    };
    Dataset::new(records, regions)
}

pub(crate) fn read_bundled(bytes: &[u8], regions: &Regions) -> Result<Dataset> {
    let records = serde_json::from_slice(bytes).map_err(|_| Error::BundledData)?;
    Dataset::new(records, regions).map_err(|_| Error::BundledData)
}

fn fallback_metadata(format: ImportFormat) -> Metadata {
    let (id, label) = match format {
        ImportFormat::Csv => ("local-csv", "Imported CSV activities"),
        ImportFormat::GeoJson => ("local-geojson", "Imported GeoJSON activities"),
    };
    Metadata {
        schema_version: 1,
        dataset_id: id.to_owned(),
        dataset_version: 1,
        label: label.to_owned(),
        synthetic: false,
        provenance: "Local file selected for import. The file did not declare a source.".to_owned(),
        time_zone: "Asia/Jakarta".to_owned(),
    }
}

#[derive(Deserialize, Serialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct CsvRow {
    activity_id: String,
    asset_id: String,
    asset_name: String,
    asset_region_code: String,
    asset_longitude: f64,
    asset_latitude: f64,
    facility_id: String,
    facility_name: String,
    facility_region_code: String,
    facility_longitude: f64,
    facility_latitude: f64,
    #[serde(deserialize_with = "deserialize_timestamp")]
    timestamp: DateTime<Utc>,
    region_code: String,
    category: String,
    status: Status,
    longitude: f64,
    latitude: f64,
    value: f64,
    unit: String,
}

fn parse_csv(bytes: &[u8]) -> Result<Records> {
    validate_csv_quotes(bytes)?;
    let mut reader = csv::Reader::from_reader(bytes);
    let headers = reader
        .headers()
        .map_err(|_| Error::Input("Use the UTF-8 CSV header from the GeoOps sample."))?;
    let actual: HashSet<_> = headers.iter().collect();
    if headers.len() != CSV_FIELDS.len() || actual != HashSet::from(CSV_FIELDS) {
        return Err(Error::Input(
            "Use all 19 CSV columns from the GeoOps sample, each exactly once.",
        ));
    }
    let mut facilities = BTreeMap::new();
    let mut assets = BTreeMap::new();
    let mut activities = Vec::new();
    for (index, row) in reader.deserialize::<CsvRow>().enumerate() {
        let row = row.map_err(|_| {
            Error::record(
                "CSV record",
                index,
                "Check the column count, timestamp, status and numeric fields.",
            )
        })?;
        let facility = Facility {
            id: row.facility_id,
            name: row.facility_name,
            region_code: row.facility_region_code,
            coordinates: Coordinates {
                longitude: row.facility_longitude,
                latitude: row.facility_latitude,
            },
        };
        let asset = Asset {
            id: row.asset_id,
            name: row.asset_name,
            facility_id: facility.id.clone(),
            region_code: row.asset_region_code,
            coordinates: Coordinates {
                longitude: row.asset_longitude,
                latitude: row.asset_latitude,
            },
        };
        let activity = Activity {
            id: row.activity_id,
            asset_id: asset.id.clone(),
            timestamp: row.timestamp,
            region_code: row.region_code,
            category: row.category,
            status: row.status,
            coordinates: Coordinates {
                longitude: row.longitude,
                latitude: row.latitude,
            },
            value: row.value,
            unit: row.unit,
        };
        let prior_facility = facilities
            .entry(facility.id.clone())
            .or_insert_with(|| facility.clone());
        let prior_asset = assets
            .entry(asset.id.clone())
            .or_insert_with(|| asset.clone());
        if *prior_facility != facility || *prior_asset != asset {
            return Err(Error::record(
                "CSV record",
                index,
                "Keep facility and asset details consistent when an ID repeats.",
            ));
        }
        activities.push(activity);
    }
    Ok(Records {
        metadata: fallback_metadata(ImportFormat::Csv),
        facilities: facilities.into_values().collect(),
        assets: assets.into_values().collect(),
        activities,
        relationships: Vec::new(),
    })
}

fn validate_csv_quotes(bytes: &[u8]) -> Result<()> {
    enum Field {
        Start,
        Bare,
        Quoted,
        AfterQuote,
    }
    let mut field = Field::Start;
    let error = || {
        Error::Input(
            "Check the CSV quotes. Wrap quoted fields and escape embedded quotes by doubling them.",
        )
    };
    // The CSV reader accepts some malformed quoting, so check quote boundaries before deserializing rows.
    for byte in bytes {
        field = match (field, byte) {
            (Field::Start | Field::AfterQuote, b'"') => Field::Quoted,
            (Field::Quoted, b'"') => Field::AfterQuote,
            (Field::Quoted, _) => Field::Quoted,
            (Field::AfterQuote | Field::Start | Field::Bare, b',' | b'\r' | b'\n') => Field::Start,
            (Field::Bare, b'"') | (Field::AfterQuote, _) => return Err(error()),
            (Field::Start | Field::Bare, _) => Field::Bare,
        };
    }
    if matches!(field, Field::Quoted) {
        return Err(error());
    }
    Ok(())
}

#[derive(Deserialize)]
enum CollectionType {
    FeatureCollection,
}

#[derive(Deserialize)]
enum FeatureType {
    Feature,
}

#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
struct ImportCollection {
    #[serde(rename = "type")]
    _kind: CollectionType,
    metadata: Option<Metadata>,
    facilities: Vec<Facility>,
    assets: Vec<Asset>,
    #[serde(default)]
    relationships: Vec<Relationship>,
    features: Vec<ImportFeature>,
}

#[derive(Deserialize)]
#[serde(deny_unknown_fields)]
struct ImportFeature {
    #[serde(rename = "type")]
    _kind: FeatureType,
    id: String,
    geometry: Geometry,
    properties: ActivityProperties,
}

#[derive(Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct ActivityProperties {
    asset_id: String,
    #[serde(deserialize_with = "deserialize_timestamp")]
    timestamp: DateTime<Utc>,
    region_code: String,
    category: String,
    status: Status,
    value: f64,
    unit: String,
}

fn parse_geojson(bytes: &[u8]) -> Result<Records> {
    let collection: ImportCollection = serde_json::from_slice(bytes).map_err(|error| {
        if error.line() > 0 {
            Error::record("GeoJSON line", error.line() - 1, "Check the FeatureCollection, required fields and activity properties against the GeoOps sample.")
        } else {
            Error::Input("Use a GeoJSON FeatureCollection in the GeoOps sample format.")
        }
    })?;
    let activities = collection
        .features
        .into_iter()
        .enumerate()
        .map(|(index, item)| {
            let position_error = || {
                Error::record(
                    "GeoJSON feature",
                    index,
                    "Use a Point with exactly two coordinates in longitude, latitude order.",
                )
            };
            let GeometryValue::Point {
                coordinates: position,
            } = item.geometry.value
            else {
                return Err(position_error());
            };
            let [longitude, latitude] = position.as_slice() else {
                return Err(position_error());
            };
            let properties = item.properties;
            Ok(Activity {
                id: item.id,
                asset_id: properties.asset_id,
                timestamp: properties.timestamp,
                region_code: properties.region_code,
                category: properties.category,
                status: properties.status,
                coordinates: Coordinates {
                    longitude: *longitude,
                    latitude: *latitude,
                },
                value: properties.value,
                unit: properties.unit,
            })
        })
        .collect::<Result<Vec<_>>>()?;
    Ok(Records {
        metadata: collection
            .metadata
            .unwrap_or_else(|| fallback_metadata(ImportFormat::GeoJson)),
        facilities: collection.facilities,
        assets: collection.assets,
        relationships: collection.relationships,
        activities,
    })
}

fn spreadsheet_text(text: &str) -> String {
    let first = text
        .trim_start_matches(|character: char| character.is_whitespace() || character.is_control())
        .chars()
        .next();
    if text.starts_with(['\t', '\r', '\n'])
        || matches!(
            first,
            Some('=' | '+' | '-' | '@' | '＝' | '＋' | '－' | '＠')
        )
    {
        format!("'{text}")
    } else {
        text.to_owned()
    }
}

pub(crate) fn write_csv(
    output: impl io::Write,
    dataset: &Dataset,
    activities: &[&Activity],
) -> Result<()> {
    let mut writer = csv::WriterBuilder::new()
        .has_headers(false)
        .from_writer(output);
    writer
        .write_record(CSV_FIELDS)
        .map_err(|_| Error::WriteFile)?;
    for activity in activities {
        let asset = dataset
            .asset(&activity.asset_id)
            .expect("validated asset reference");
        let facility = dataset
            .facility(&asset.facility_id)
            .expect("validated facility reference");
        writer
            .serialize(CsvRow {
                activity_id: activity.id.clone(),
                asset_id: asset.id.clone(),
                asset_name: spreadsheet_text(&asset.name),
                asset_region_code: asset.region_code.clone(),
                asset_longitude: asset.coordinates.longitude,
                asset_latitude: asset.coordinates.latitude,
                facility_id: facility.id.clone(),
                facility_name: spreadsheet_text(&facility.name),
                facility_region_code: facility.region_code.clone(),
                facility_longitude: facility.coordinates.longitude,
                facility_latitude: facility.coordinates.latitude,
                timestamp: activity.timestamp,
                region_code: activity.region_code.clone(),
                category: activity.category.clone(),
                status: activity.status,
                longitude: activity.coordinates.longitude,
                latitude: activity.coordinates.latitude,
                value: activity.value,
                unit: activity.unit.clone(),
            })
            .map_err(|_| Error::WriteFile)?;
    }
    writer.flush().map_err(|_| Error::WriteFile)
}

pub(crate) fn save_csv(
    path: &Path,
    dataset: &Dataset,
    activities: &[&Activity],
    before_publish: impl FnOnce() -> Result<()>,
) -> Result<()> {
    publish_file(
        path,
        "CSV",
        |file| write_csv(file, dataset, activities),
        before_publish,
    )
}

pub(crate) fn validate_png(bytes: &[u8]) -> Result<()> {
    use std::io::Cursor;

    let invalid =
        || Error::Input("The chart image is incomplete. Render the chart again before saving.");
    if bytes.len() > 8 * 1024 * 1024 {
        return Err(Error::Input(
            "The chart image is larger than 8 MiB. Reduce the chart size and try again.",
        ));
    }
    let decoder = png::Decoder::new(Cursor::new(bytes));
    let mut reader = decoder.read_info().map_err(|_| invalid())?;
    let info = reader.info();
    if info.width > 4096 || info.height > 4096 || info.animation_control.is_some() {
        return Err(Error::Input(
            "Save a chart image up to 4096 pixels on each side.",
        ));
    }
    let size = reader
        .output_buffer_size()
        .filter(|size| *size <= 64 * 1024 * 1024)
        .ok_or_else(invalid)?;
    reader
        .next_frame(&mut vec![0; size])
        .map_err(|_| invalid())?;
    reader.finish().map_err(|_| invalid())?;
    Ok(())
}

pub(crate) fn save_png(
    path: &Path,
    bytes: &[u8],
    before_publish: impl FnOnce() -> Result<()>,
) -> Result<()> {
    use std::io::Write;

    publish_file(
        path,
        "PNG",
        |file| file.write_all(bytes).map_err(|_| Error::WriteFile),
        before_publish,
    )
}

fn publish_file(
    path: &Path,
    format: &'static str,
    write: impl FnOnce(&mut File) -> Result<()>,
    before_publish: impl FnOnce() -> Result<()>,
) -> Result<()> {
    if !file_extension(path).is_some_and(|extension| extension.eq_ignore_ascii_case(format)) {
        return Err(Error::FileType(format));
    }
    match fs::symlink_metadata(path) {
        Ok(metadata) if !metadata.is_file() => return Err(Error::FileType(format)),
        Ok(_) => {}
        Err(error) if error.kind() == io::ErrorKind::NotFound => {}
        Err(_) => return Err(Error::WriteFile),
    }
    let parent = path.parent().ok_or(Error::WriteFile)?;
    let mut temp = NamedTempFile::new_in(parent).map_err(|_| Error::WriteFile)?;
    write(temp.as_file_mut())?;
    before_publish()?;
    temp.persist(path).map_err(|_| Error::WriteFile)?;
    Ok(())
}
