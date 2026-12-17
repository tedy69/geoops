use std::collections::{HashMap, HashSet};

use chrono::{DateTime, Datelike, NaiveDate, SecondsFormat, Utc};
use chrono_tz::Asia::Jakarta;
use serde::{Deserialize, Deserializer, Serialize};

use crate::error::{Error, Result};

#[derive(Clone, Copy, Debug, Deserialize, PartialEq, Serialize)]
#[serde(deny_unknown_fields)]
pub(crate) struct Coordinates {
    pub(crate) longitude: f64,
    pub(crate) latitude: f64,
}

#[derive(Clone, Debug, Deserialize, PartialEq, Serialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub(crate) struct Metadata {
    pub(crate) schema_version: u32,
    pub(crate) dataset_id: String,
    pub(crate) dataset_version: u32,
    pub(crate) label: String,
    pub(crate) synthetic: bool,
    pub(crate) provenance: String,
    pub(crate) time_zone: String,
}

#[derive(Clone, Debug, Deserialize, PartialEq, Serialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub(crate) struct Facility {
    pub(crate) id: String,
    pub(crate) name: String,
    pub(crate) region_code: String,
    pub(crate) coordinates: Coordinates,
}

#[derive(Clone, Debug, Deserialize, PartialEq, Serialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub(crate) struct Asset {
    pub(crate) id: String,
    pub(crate) name: String,
    pub(crate) facility_id: String,
    pub(crate) region_code: String,
    pub(crate) coordinates: Coordinates,
}

#[derive(Clone, Copy, Debug, Deserialize, Eq, Ord, PartialEq, PartialOrd, Serialize)]
#[serde(rename_all = "kebab-case")]
pub(crate) enum Status {
    Completed,
    Scheduled,
    NeedsReview,
}

#[derive(Clone, Debug, Deserialize, PartialEq, Serialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub(crate) struct Activity {
    pub(crate) id: String,
    pub(crate) asset_id: String,
    #[serde(deserialize_with = "deserialize_timestamp")]
    pub(crate) timestamp: DateTime<Utc>,
    pub(crate) region_code: String,
    pub(crate) category: String,
    pub(crate) status: Status,
    pub(crate) coordinates: Coordinates,
    pub(crate) value: f64,
    pub(crate) unit: String,
}

pub(crate) fn deserialize_timestamp<'de, D: Deserializer<'de>>(
    deserializer: D,
) -> std::result::Result<DateTime<Utc>, D::Error> {
    let raw = String::deserialize(deserializer)?;
    let parsed = DateTime::parse_from_rfc3339(&raw)
        .map_err(|_| serde::de::Error::custom("Expected a valid UTC timestamp"))?
        .to_utc();
    let precision = match raw.len() {
        20 => SecondsFormat::Secs,
        24 => SecondsFormat::Millis,
        _ => return Err(serde::de::Error::custom("Expected a UTC timestamp with Z")),
    };
    if raw != parsed.to_rfc3339_opts(precision, true)
        || parsed.timestamp_subsec_nanos() >= 1_000_000_000
    {
        return Err(serde::de::Error::custom(
            "Expected a valid UTC timestamp with Z",
        ));
    }
    Ok(parsed)
}

#[derive(Clone, Copy, Debug, Deserialize, Eq, Hash, Ord, PartialEq, PartialOrd, Serialize)]
#[serde(rename_all = "lowercase")]
pub(crate) enum EntityType {
    Asset,
    Facility,
}

#[derive(Clone, Debug, Deserialize, Eq, Hash, Ord, PartialEq, PartialOrd, Serialize)]
#[serde(deny_unknown_fields)]
pub(crate) struct Endpoint {
    #[serde(rename = "type")]
    pub(crate) kind: EntityType,
    pub(crate) id: String,
}

impl Endpoint {
    pub(crate) fn node_id(&self) -> String {
        match self.kind {
            EntityType::Asset => format!("asset:{}", self.id),
            EntityType::Facility => format!("facility:{}", self.id),
        }
    }
}

#[derive(Clone, Copy, Debug, Deserialize, Eq, PartialEq, Serialize)]
#[serde(rename_all = "kebab-case")]
pub(crate) enum RelationshipKind {
    SharedService,
    Coordination,
}

#[derive(Debug, Deserialize)]
#[serde(deny_unknown_fields)]
pub(crate) struct Relationship {
    pub(crate) id: String,
    pub(crate) source: Endpoint,
    pub(crate) target: Endpoint,
    pub(crate) kind: RelationshipKind,
    pub(crate) weight: f64,
}

#[derive(Debug, Deserialize)]
#[serde(deny_unknown_fields)]
pub(crate) struct Records {
    pub(crate) metadata: Metadata,
    pub(crate) facilities: Vec<Facility>,
    pub(crate) assets: Vec<Asset>,
    pub(crate) activities: Vec<Activity>,
    pub(crate) relationships: Vec<Relationship>,
}

#[derive(Debug)]
pub(crate) struct Regions(HashMap<String, String>);

impl Regions {
    pub(crate) fn read(bytes: &[u8]) -> Result<Self> {
        #[derive(Deserialize)]
        struct BoundaryCollection {
            features: Vec<Boundary>,
        }
        #[derive(Deserialize)]
        struct Boundary {
            properties: Province,
        }
        #[derive(Deserialize)]
        struct Province {
            code: String,
            name: String,
        }

        let source: BoundaryCollection =
            serde_json::from_slice(bytes).map_err(|_| Error::BundledData)?;
        Ok(Self(
            source
                .features
                .into_iter()
                .map(|feature| (feature.properties.code, feature.properties.name))
                .collect(),
        ))
    }

    pub(crate) fn name(&self, code: &str) -> Option<&str> {
        self.0.get(code).map(String::as_str)
    }
}

#[derive(Debug)]
pub(crate) struct Dataset {
    records: Records,
    assets: HashMap<String, usize>,
    facilities: HashMap<String, usize>,
    activities: HashMap<String, usize>,
    days: Vec<NaiveDate>,
    pub(crate) coverage: Option<(NaiveDate, NaiveDate)>,
}

impl Dataset {
    pub(crate) fn new(records: Records, regions: &Regions) -> Result<Self> {
        let metadata = &records.metadata;
        if metadata.schema_version != 1
            || metadata.dataset_version == 0
            || !valid_id(&metadata.dataset_id)
            || !valid_label(&metadata.label)
            || !valid_label(&metadata.provenance)
            || metadata.time_zone != "Asia/Jakarta"
        {
            return Err(Error::Input(
                "Dataset metadata must use schema version 1 and the Asia/Jakarta time zone.",
            ));
        }
        let mut facilities = HashMap::new();
        for (index, facility) in records.facilities.iter().enumerate() {
            validate_place(
                &facility.name,
                &facility.region_code,
                facility.coordinates,
                regions,
                "Facility",
                index,
            )?;
            insert_id(&mut facilities, &facility.id, "Facility", index)?;
        }
        let mut assets = HashMap::new();
        for (index, asset) in records.assets.iter().enumerate() {
            validate_place(
                &asset.name,
                &asset.region_code,
                asset.coordinates,
                regions,
                "Asset",
                index,
            )?;
            insert_id(&mut assets, &asset.id, "Asset", index)?;
            if !facilities.contains_key(&asset.facility_id) {
                return Err(Error::record(
                    "Asset",
                    index,
                    "Choose a facility ID defined in the file.",
                ));
            }
        }
        let mut activities = HashMap::new();
        let mut days = Vec::with_capacity(records.activities.len());
        for (index, activity) in records.activities.iter().enumerate() {
            insert_id(&mut activities, &activity.id, "Activity", index)?;
            if !assets.contains_key(&activity.asset_id) {
                return Err(Error::record(
                    "Activity",
                    index,
                    "Choose an asset ID defined in the file.",
                ));
            }
            validate_location(
                &activity.region_code,
                activity.coordinates,
                regions,
                "Activity",
                index,
            )?;
            if !valid_slug(&activity.category, 64)
                || !valid_slug(&activity.unit, 32)
                || !activity.value.is_finite()
            {
                return Err(Error::record(
                    "Activity",
                    index,
                    "Use a category and unit ID in lowercase and a finite numeric value.",
                ));
            }
            let day = activity.timestamp.with_timezone(&Jakarta).date_naive();
            if !(0..=9999).contains(&day.year()) {
                return Err(Error::record(
                    "Activity",
                    index,
                    "Use a timestamp with a four-digit local year.",
                ));
            }
            days.push(day);
        }
        let mut edges = HashMap::new();
        let mut endpoint_pairs = HashSet::new();
        for (index, edge) in records.relationships.iter().enumerate() {
            insert_id(&mut edges, &edge.id, "Relationship", index)?;
            let exists = |endpoint: &Endpoint| match endpoint.kind {
                EntityType::Asset => assets.contains_key(&endpoint.id),
                EntityType::Facility => facilities.contains_key(&endpoint.id),
            };
            if !exists(&edge.source) || !exists(&edge.target) || edge.source == edge.target {
                return Err(Error::record(
                    "Relationship",
                    index,
                    "Choose two different entities defined in the file.",
                ));
            }
            if !edge.weight.is_finite() || edge.weight <= 0.0 {
                return Err(Error::record(
                    "Relationship",
                    index,
                    "Use a positive, finite weight.",
                ));
            }
            let mut endpoints = [&edge.source, &edge.target];
            endpoints.sort_unstable();
            if !endpoint_pairs.insert(endpoints) {
                return Err(Error::record(
                    "Relationship",
                    index,
                    "Keep one undirected link per pair of entities.",
                ));
            }
        }
        let coverage = days.iter().min().copied().zip(days.iter().max().copied());
        Ok(Self {
            records,
            assets,
            facilities,
            activities,
            days,
            coverage,
        })
    }

    pub(crate) fn records(&self) -> &Records {
        &self.records
    }

    pub(crate) fn dated_activities(&self) -> impl Iterator<Item = (&Activity, NaiveDate)> {
        self.records
            .activities
            .iter()
            .zip(self.days.iter().copied())
    }

    pub(crate) fn asset(&self, id: &str) -> Option<&Asset> {
        self.assets
            .get(id)
            .map(|&index| &self.records.assets[index])
    }

    pub(crate) fn facility(&self, id: &str) -> Option<&Facility> {
        self.facilities
            .get(id)
            .map(|&index| &self.records.facilities[index])
    }

    pub(crate) fn activity(&self, id: &str) -> Option<&Activity> {
        self.activities
            .get(id)
            .map(|&index| &self.records.activities[index])
    }

    pub(crate) fn entity(&self, endpoint: &Endpoint) -> Option<(&str, usize)> {
        match endpoint.kind {
            EntityType::Asset => self
                .assets
                .get(&endpoint.id)
                .map(|&index| (self.records.assets[index].name.as_str(), index)),
            EntityType::Facility => self.facilities.get(&endpoint.id).map(|&index| {
                (
                    self.records.facilities[index].name.as_str(),
                    self.assets.len() + index,
                )
            }),
        }
    }
}

pub(crate) fn valid_id(value: &str) -> bool {
    let mut bytes = value.bytes();
    value.len() <= 64
        && bytes
            .next()
            .is_some_and(|byte| byte.is_ascii_alphanumeric())
        && bytes.all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'_' | b'-' | b'.'))
}

pub(crate) fn valid_slug(value: &str, max: usize) -> bool {
    let mut bytes = value.bytes();
    value.len() <= max
        && bytes.next().is_some_and(|byte| byte.is_ascii_lowercase())
        && bytes.all(|byte| byte.is_ascii_lowercase() || byte.is_ascii_digit() || byte == b'-')
}

fn valid_label(value: &str) -> bool {
    !value.trim().is_empty() && value.chars().count() <= 160 && !value.contains('\0')
}

fn insert_id(
    ids: &mut HashMap<String, usize>,
    id: &str,
    subject: &'static str,
    index: usize,
) -> Result<()> {
    if !valid_id(id) || ids.insert(id.to_owned(), index).is_some() {
        return Err(Error::record(
            subject,
            index,
            "Use a unique ID with up to 64 letters, digits, periods, hyphens or underscores.",
        ));
    }
    Ok(())
}

fn validate_place(
    name: &str,
    region: &str,
    coordinates: Coordinates,
    regions: &Regions,
    subject: &'static str,
    index: usize,
) -> Result<()> {
    if !valid_label(name) {
        return Err(Error::record(
            subject,
            index,
            "Enter a name with 1 to 160 characters.",
        ));
    }
    validate_location(region, coordinates, regions, subject, index)
}

fn validate_location(
    region: &str,
    coordinates: Coordinates,
    regions: &Regions,
    subject: &'static str,
    index: usize,
) -> Result<()> {
    if regions.name(region).is_none() {
        return Err(Error::record(
            subject,
            index,
            "Use a region code listed in the bundled province catalog.",
        ));
    }
    if !(-180.0..=180.0).contains(&coordinates.longitude)
        || !(-90.0..=90.0).contains(&coordinates.latitude)
    {
        return Err(Error::record(
            subject,
            index,
            "Use longitude from -180 to 180 and latitude from -90 to 90.",
        ));
    }
    Ok(())
}
