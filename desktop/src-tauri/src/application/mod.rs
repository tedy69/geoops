mod graph;

use std::{
    cmp::Ordering,
    collections::{BTreeMap, HashSet},
};

use chrono::NaiveDate;

use crate::{
    domain::{valid_slug, Activity, Dataset, Endpoint, EntityType, Regions},
    dto::{
        ActivityPage, Comparison, Filter, GroupCount, Marker, NodeDetail, RecordDetail, Selection,
        Sort, SortColumn, SortDirection, Summary, TableOptions, TrendBucket, ValueTotal,
        WorkspaceSnapshot,
    },
    error::{Error, Result},
    state::Query,
};
use graph::VisibleGraph;

const MAX_DENSE_DAYS: i64 = 3660;

pub(crate) struct QueryFilter {
    start: Option<NaiveDate>,
    end: Option<NaiveDate>,
    categories: HashSet<String>,
    regions: HashSet<String>,
}

impl QueryFilter {
    pub(crate) fn new(filter: &Filter, regions: &Regions) -> Result<Self> {
        fn date(raw: &Option<String>) -> Result<Option<NaiveDate>> {
            raw.as_deref()
                .map(|value| {
                    value
                        .parse::<NaiveDate>()
                        .ok()
                        .filter(|day| {
                            value.len() == 10 && day.format("%Y-%m-%d").to_string() == value
                        })
                        .ok_or(Error::Input("Enter dates in YYYY-MM-DD format."))
                })
                .transpose()
        }
        let start = date(&filter.start_inclusive)?;
        let end = date(&filter.end_exclusive)?;
        if start.zip(end).is_some_and(|(start, end)| start >= end) {
            return Err(Error::Input("The end date must follow the start date."));
        }

        let categories: HashSet<_> = filter.categories.iter().cloned().collect();
        let region_codes: HashSet<_> = filter.region_codes.iter().cloned().collect();
        if categories.len() != filter.categories.len()
            || categories.iter().any(|category| !valid_slug(category, 64))
        {
            return Err(Error::Input("Use unique category IDs in lowercase."));
        }
        if region_codes.len() != filter.region_codes.len()
            || region_codes.iter().any(|code| regions.name(code).is_none())
        {
            return Err(Error::Input(
                "Use unique region codes from the bundled province catalog.",
            ));
        }
        Ok(Self {
            start,
            end,
            categories,
            regions: region_codes,
        })
    }

    fn matches_facets(&self, activity: &Activity) -> bool {
        (self.categories.is_empty() || self.categories.contains(&activity.category))
            && (self.regions.is_empty() || self.regions.contains(&activity.region_code))
    }

    fn matches_day(&self, day: NaiveDate) -> bool {
        self.start.is_none_or(|start| day >= start) && self.end.is_none_or(|end| day < end)
    }

    fn matches(&self, activity: &Activity, day: NaiveDate) -> bool {
        self.matches_day(day) && self.matches_facets(activity)
    }

    fn previous_period(&self, dataset: &Dataset) -> Option<(NaiveDate, NaiveDate)> {
        let ((start, end), (first, last)) = self.start.zip(self.end).zip(dataset.coverage)?;
        let previous_start = start.checked_sub_signed(end - start)?;
        (previous_start >= first && end <= last.succ_opt()?).then_some((previous_start, start))
    }
}

pub(crate) fn workspace(query: &Query, regions: &Regions) -> WorkspaceSnapshot {
    let dataset = &query.dataset;
    let filter = &query.filter;
    let previous = filter.previous_period(dataset);
    let mut previous_count = 0;
    let mut rows = Vec::new();
    let mut buckets = BTreeMap::new();
    let mut category_counts = BTreeMap::new();
    let mut region_counts = BTreeMap::new();
    let mut unit_totals = BTreeMap::new();
    let mut markers = Vec::new();

    for (activity, day) in dataset.dated_activities() {
        if !filter.matches_facets(activity) {
            continue;
        }
        if filter.matches_day(day) {
            rows.push(activity);
            *buckets.entry(day).or_insert(0) += 1;
            *category_counts
                .entry(activity.category.as_str())
                .or_insert(0) += 1;
            *region_counts
                .entry(activity.region_code.as_str())
                .or_insert(0) += 1;
            *unit_totals.entry(activity.unit.as_str()).or_insert(0.0_f64) += activity.value;
            markers.push(Marker {
                activity_id: activity.id.clone(),
                coordinates: activity.coordinates,
            });
        } else if previous.is_some_and(|(start, end)| day >= start && day < end) {
            previous_count += 1;
        }
    }

    let graph = VisibleGraph::new(dataset, &rows).snapshot();
    let summary = Summary {
        activity_count: rows.len(),
        active_asset_count: graph
            .nodes
            .iter()
            .filter(|node| node.entity.kind == EntityType::Asset)
            .count(),
        region_count: region_counts.len(),
        relationship_count: graph.edges.len(),
        comparison: previous.map(|_| {
            let absolute_change = rows.len() as i64 - previous_count as i64;
            Comparison {
                previous_count,
                absolute_change,
                percent_change: (previous_count != 0)
                    .then(|| 100.0 * absolute_change as f64 / previous_count as f64),
            }
        }),
    };

    let first = filter.start.or(dataset.coverage.map(|(first, _)| first));
    let end = filter
        .end
        .or(dataset.coverage.and_then(|(_, last)| last.succ_opt()));
    if let Some((start, end)) = first.zip(end).filter(|(start, end)| {
        (0..=MAX_DENSE_DAYS).contains(&end.signed_duration_since(*start).num_days())
    }) {
        for date in start.iter_days().take_while(|date| *date < end) {
            buckets.entry(date).or_insert(0);
        }
    }
    let group_counts = |counts: BTreeMap<&str, usize>| {
        counts
            .into_iter()
            .map(|(key, count)| GroupCount {
                key: key.to_owned(),
                count,
            })
            .collect()
    };
    let options = TableOptions::default();
    sort_rows(&mut rows, dataset, regions, options.sort);
    WorkspaceSnapshot {
        scope: query.scope.clone(),
        summary,
        trend: buckets
            .into_iter()
            .map(|(date, count)| TrendBucket { date, count })
            .collect(),
        categories: group_counts(category_counts),
        regions: group_counts(region_counts),
        value_totals: unit_totals
            .into_iter()
            .map(|(unit, total)| ValueTotal {
                unit: unit.to_owned(),
                total: total.is_finite().then_some(total),
            })
            .collect(),
        markers,
        graph,
        activity_page: page(rows, &options, dataset),
    }
}

fn rows_for(query: &Query) -> Vec<&Activity> {
    query
        .dataset
        .dated_activities()
        .filter(|(activity, day)| query.filter.matches(activity, *day))
        .map(|(activity, _)| activity)
        .collect()
}

fn sort_rows(rows: &mut [&Activity], dataset: &Dataset, regions: &Regions, sort: Sort) {
    let asset_name = |row: &Activity| {
        dataset
            .asset(&row.asset_id)
            .expect("validated asset reference")
            .name
            .as_str()
    };
    let region_name = |row: &Activity| {
        regions
            .name(&row.region_code)
            .expect("validated region code")
    };
    rows.sort_unstable_by(|left, right| {
        let order = match sort.column {
            SortColumn::Timestamp => left.timestamp.cmp(&right.timestamp),
            SortColumn::ActivityId => left.id.cmp(&right.id),
            SortColumn::Asset => asset_name(left).cmp(asset_name(right)),
            SortColumn::Region => region_name(left).cmp(region_name(right)),
            SortColumn::Category => left.category.cmp(&right.category),
            SortColumn::Status => left.status.cmp(&right.status),
            SortColumn::Value => {
                let by_unit = left.unit.cmp(&right.unit);
                if by_unit != Ordering::Equal {
                    return by_unit;
                }
                left.value.total_cmp(&right.value)
            }
        };
        let order = match sort.direction {
            SortDirection::Asc => order,
            SortDirection::Desc => order.reverse(),
        };
        order.then_with(|| left.id.cmp(&right.id))
    });
}

pub(crate) fn select_rows<'a>(
    query: &'a Query,
    regions: &Regions,
    raw_search: &str,
    sort: Sort,
) -> Result<Vec<&'a Activity>> {
    let text = raw_search.trim();
    if text.chars().count() > 160 {
        return Err(Error::Input("Use up to 160 characters to search records."));
    }
    let mut rows = rows_for(query);
    if !text.is_empty() {
        let search = text.to_lowercase();
        rows.retain(|row| {
            let asset = query
                .dataset
                .asset(&row.asset_id)
                .expect("validated asset reference");
            let region_name = regions
                .name(&row.region_code)
                .expect("validated region code");
            [&row.id, &asset.name, &row.category, &row.region_code]
                .into_iter()
                .any(|text| text.to_lowercase().contains(&search))
                || region_name.to_lowercase().contains(&search)
                || row.category.replace('-', " ").contains(&search)
        });
    }
    sort_rows(&mut rows, &query.dataset, regions, sort);
    Ok(rows)
}

fn page(rows: Vec<&Activity>, options: &TableOptions, dataset: &Dataset) -> ActivityPage {
    let total_count = rows.len();
    let first = options.page.saturating_mul(options.page_size);
    let items: Vec<_> = rows
        .into_iter()
        .skip(first)
        .take(options.page_size)
        .cloned()
        .collect();
    let asset_names = items
        .iter()
        .filter_map(|row| {
            dataset
                .asset(&row.asset_id)
                .map(|asset| (asset.id.clone(), asset.name.clone()))
        })
        .collect();
    ActivityPage {
        page: options.page,
        page_size: options.page_size,
        total_count,
        items,
        asset_names,
    }
}

pub(crate) fn activity_page(
    query: &Query,
    regions: &Regions,
    options: &TableOptions,
) -> Result<ActivityPage> {
    if !(1..=100).contains(&options.page_size) {
        return Err(Error::Input("Page size must be between 1 and 100."));
    }
    let rows = select_rows(query, regions, &options.search, options.sort)?;
    Ok(page(rows, options, &query.dataset))
}

pub(crate) fn record_detail(query: &Query, selection: &Selection) -> Result<RecordDetail> {
    let dataset = &query.dataset;
    let facility = |id: &str| dataset.facility(id).cloned().ok_or(Error::NotFound);
    let asset = |id: &str| dataset.asset(id).cloned().ok_or(Error::NotFound);
    match selection {
        Selection::Activity { id } => {
            let activity = dataset.activity(id).cloned().ok_or(Error::NotFound)?;
            let asset = asset(&activity.asset_id)?;
            let facility = facility(&asset.facility_id)?;
            Ok(RecordDetail::Activity {
                activity,
                asset,
                facility,
            })
        }
        Selection::Asset { id } => {
            let asset = asset(id)?;
            let facility = facility(&asset.facility_id)?;
            Ok(RecordDetail::Asset { asset, facility })
        }
        Selection::Facility { id } => Ok(RecordDetail::Facility {
            facility: facility(id)?,
        }),
    }
}

pub(crate) fn node_detail(query: &Query, endpoint: &Endpoint) -> Result<NodeDetail> {
    VisibleGraph::new(&query.dataset, &rows_for(query)).detail(endpoint)
}
