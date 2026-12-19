use std::{fs, sync::Arc};

use serde_json::{json, Value};

use crate::{
    application,
    domain::{Endpoint, EntityType, Regions},
    dto::{Filter, ImportResult, Scope, Selection, Sort, SortColumn, SortDirection, TableOptions},
    error::Error,
    infrastructure::{self, ImportFormat},
    state::AppState,
};

const PROVINCES: &[u8] = include_bytes!("../../../shared/map-styles/indonesia-provinces.geojson");
const FIXTURE: &[u8] = include_bytes!("../../../shared/datasets/fixture.json");
const DEMO: &[u8] = include_bytes!("../../../shared/datasets/demo.json");
const BENCHMARK: &[u8] = include_bytes!("../../../shared/datasets/benchmark.json");
const CSV: &[u8] = include_bytes!("../../../shared/datasets/sample-activities.csv");
const GEOJSON: &[u8] = include_bytes!("../../../shared/datasets/sample-activities.geojson");

fn state(bytes: &[u8]) -> AppState {
    let regions = Regions::read(PROVINCES).unwrap();
    let dataset = infrastructure::read_bundled(bytes, &regions).unwrap();
    AppState::new(regions, dataset)
}

fn scope(id: &str, filter: Filter) -> Scope {
    Scope {
        dataset_revision: 1,
        query_id: id.to_owned(),
        filter,
    }
}

fn window(start: &str, end: &str) -> Filter {
    Filter {
        start_inclusive: Some(start.to_owned()),
        end_exclusive: Some(end.to_owned()),
        ..Default::default()
    }
}

fn endpoint(id: &str) -> Endpoint {
    Endpoint {
        kind: EntityType::Asset,
        id: id.to_owned(),
    }
}

fn parse_geo(state: &AppState, value: &Value) -> crate::error::Result<crate::domain::Dataset> {
    infrastructure::parse_import(
        ImportFormat::GeoJson,
        &serde_json::to_vec(value).unwrap(),
        &state.regions,
    )
}

#[test]
fn jakarta_fixture_keeps_every_panel_on_the_same_activity_set() {
    let state = state(FIXTURE);
    let query = state
        .begin_query(scope("june", window("2025-06-01", "2025-07-01")))
        .unwrap();
    let snapshot = application::workspace(&query, &state.regions);
    let summary = &snapshot.summary;
    assert_eq!(
        (
            summary.activity_count,
            summary.active_asset_count,
            summary.region_count,
            summary.relationship_count
        ),
        (3, 2, 2, 3)
    );
    assert_eq!(snapshot.trend.len(), 30);
    assert_eq!(
        snapshot
            .trend
            .iter()
            .map(|bucket| bucket.count)
            .sum::<usize>(),
        3
    );
    assert_eq!(
        snapshot.trend.first().unwrap().date.to_string(),
        "2025-06-01"
    );
    assert_eq!(
        snapshot.trend.last().unwrap().date.to_string(),
        "2025-06-30"
    );
    assert_eq!(
        snapshot
            .categories
            .iter()
            .map(|item| (&*item.key, item.count))
            .collect::<Vec<_>>(),
        [("inspection", 2), ("inventory-check", 1)]
    );
    assert_eq!(
        snapshot
            .regions
            .iter()
            .map(|item| (&*item.key, item.count))
            .collect::<Vec<_>>(),
        [("ID-JB", 1), ("ID-JK", 2)]
    );
    assert_eq!(
        snapshot
            .value_totals
            .iter()
            .map(|item| (&*item.unit, item.total))
            .collect::<Vec<_>>(),
        [("items", Some(6.0)), ("minutes", Some(60.0))]
    );
    assert_eq!(
        snapshot
            .markers
            .iter()
            .map(|marker| marker.activity_id.as_str())
            .collect::<Vec<_>>(),
        ["EV-2", "EV-3", "EV-4"]
    );
    assert_eq!(
        snapshot
            .activity_page
            .items
            .iter()
            .map(|row| row.id.as_str())
            .collect::<Vec<_>>(),
        ["EV-4", "EV-3", "EV-2"]
    );
    assert_eq!(
        (snapshot.graph.nodes.len(), snapshot.graph.edges.len()),
        (4, 3)
    );
    let detail = application::node_detail(&query, &endpoint("A-1")).unwrap();
    assert_eq!(detail.node.degree, 2);
    assert!((detail.node.degree_centrality - 2.0 / 3.0).abs() < 1e-10);
    assert_eq!(detail.component_size, 4);
    assert_eq!(
        detail
            .neighbors
            .iter()
            .map(|node| node.id.as_str())
            .collect::<Vec<_>>(),
        ["asset:A-2", "facility:F-1"]
    );

    let mut filter = window("2025-06-01", "2025-07-01");
    filter.categories = vec!["inventory-check".to_owned(), "incident-response".to_owned()];
    filter.region_codes = vec!["ID-JK".to_owned(), "ID-YO".to_owned()];
    let query = state.begin_query(scope("narrow-june", filter)).unwrap();
    let narrow = application::workspace(&query, &state.regions);
    assert_eq!(narrow.summary.activity_count, 1);
    assert_eq!(narrow.markers[0].activity_id, "EV-3");
    assert_eq!(
        narrow.graph.nodes[0].position.x,
        snapshot.graph.nodes[0].position.x
    );
    assert!(application::node_detail(&query, &endpoint("A-2")).is_err());
}

#[test]
fn comparison_handles_zero_baseline_and_dates_outside_coverage() {
    let state = state(FIXTURE);
    let mut filter = window("2025-06-10", "2025-06-11");
    filter.categories = vec!["inventory-check".to_owned()];
    let query = state.begin_query(scope("zero", filter)).unwrap();
    let comparison = application::workspace(&query, &state.regions)
        .summary
        .comparison
        .unwrap();
    assert_eq!(
        (
            comparison.previous_count,
            comparison.absolute_change,
            comparison.percent_change
        ),
        (0, 1, None)
    );

    let query = state
        .begin_query(scope("overlap", window("2025-06-02", "2025-06-03")))
        .unwrap();
    let comparison = application::workspace(&query, &state.regions)
        .summary
        .comparison
        .unwrap();
    assert_eq!(
        (
            comparison.previous_count,
            comparison.absolute_change,
            comparison.percent_change
        ),
        (1, -1, Some(-100.0))
    );

    let query = state
        .begin_query(scope("uncovered", window("2025-06-01", "2025-07-01")))
        .unwrap();
    assert!(application::workspace(&query, &state.regions)
        .summary
        .comparison
        .is_none());
    assert!(state
        .begin_query(scope("invalid", window("2025-02-30", "2025-03-02")))
        .is_err());
    assert!(state
        .begin_query(scope("inverted", window("2025-07-01", "2025-06-01")))
        .is_err());
}

#[test]
fn empty_and_long_windows_have_bounded_trends() {
    let mut data: Value = serde_json::from_slice(FIXTURE).unwrap();
    data["activities"] = json!([]);
    let empty = state(&serde_json::to_vec(&data).unwrap());
    let query = empty
        .begin_query(scope("empty", Filter::default()))
        .unwrap();
    let snapshot = application::workspace(&query, &empty.regions);
    assert_eq!(snapshot.summary.activity_count, 0);
    assert!(
        snapshot.markers.is_empty() && snapshot.trend.is_empty() && snapshot.graph.nodes.is_empty()
    );
    assert_eq!(snapshot.activity_page.total_count, 0);

    let normal = state(FIXTURE);
    let query = normal
        .begin_query(scope("long", window("1900-01-01", "2100-01-01")))
        .unwrap();
    let long = application::workspace(&query, &normal.regions);
    assert_eq!(long.summary.activity_count, 36);
    assert!(long.trend.len() <= 36 && long.trend.iter().all(|bucket| bucket.count > 0));
}

#[test]
fn paging_and_search_are_table_local_with_stable_ties() {
    let mut data: Value = serde_json::from_slice(FIXTURE).unwrap();
    for row in data["activities"].as_array_mut().unwrap() {
        row["timestamp"] = json!("2025-06-10T00:00:00Z");
    }
    let state = state(&serde_json::to_vec(&data).unwrap());
    let query = state
        .begin_query(scope("paging", Filter::default()))
        .unwrap();
    let options = TableOptions {
        page: 1,
        page_size: 2,
        ..Default::default()
    };
    let page = application::activity_page(&query, &state.regions, &options).unwrap();
    assert_eq!(
        page.items
            .iter()
            .map(|row| row.id.as_str())
            .collect::<Vec<_>>(),
        ["EV-11", "EV-12"]
    );
    assert_eq!(page.total_count, 36);
    let query_page = application::activity_page(
        &query,
        &state.regions,
        &TableOptions {
            search: " JAKARTA ".to_owned(),
            sort: Sort {
                column: SortColumn::ActivityId,
                direction: SortDirection::Asc,
            },
            ..options.clone()
        },
    )
    .unwrap();
    assert!(query_page.total_count < 36 && query_page.total_count > 2);
    assert!(query_page
        .items
        .iter()
        .all(|row| row.region_code == "ID-JK"));
    assert_eq!(
        application::workspace(&query, &state.regions)
            .summary
            .activity_count,
        36
    );
    assert!(application::activity_page(
        &query,
        &state.regions,
        &TableOptions {
            page: usize::MAX,
            ..options.clone()
        }
    )
    .unwrap()
    .items
    .is_empty());
    assert!(application::activity_page(
        &query,
        &state.regions,
        &TableOptions {
            page_size: 101,
            ..options
        }
    )
    .is_err());
}

#[test]
fn details_return_validated_record_and_entity_references() {
    let state = state(FIXTURE);
    let query = state
        .begin_query(scope("details", Filter::default()))
        .unwrap();
    let detail = application::record_detail(
        &query,
        &Selection::Activity {
            id: "EV-3".to_owned(),
        },
    )
    .unwrap();
    let data = serde_json::to_value(detail).unwrap();
    assert_eq!(data["activity"]["assetId"], data["asset"]["id"]);
    assert_eq!(data["asset"]["facilityId"], data["facility"]["id"]);
    assert_eq!(data["activity"]["unit"], "items");
    assert!(matches!(
        application::record_detail(
            &query,
            &Selection::Activity {
                id: "missing".to_owned()
            }
        ),
        Err(Error::NotFound)
    ));
    let detail = application::node_detail(&query, &endpoint("A-12")).unwrap();
    assert_eq!(
        (
            detail.node.degree,
            detail.node.degree_centrality,
            detail.component_size
        ),
        (0, 0.0, 1)
    );
    assert!(detail.neighbors.is_empty());
}

#[test]
fn csv_and_geojson_share_the_fixture_activities() {
    let state = state(FIXTURE);
    let csv = infrastructure::parse_import(ImportFormat::Csv, CSV, &state.regions).unwrap();
    let geo = infrastructure::parse_import(ImportFormat::GeoJson, GEOJSON, &state.regions).unwrap();
    assert_eq!(csv.records().activities, geo.records().activities);
    assert_eq!(
        (
            geo.records().assets.len(),
            geo.records().facilities.len(),
            geo.records().relationships.len()
        ),
        (12, 6, 21)
    );
    assert_eq!(geo.records().relationships[0].source.id, "A-1");
    assert!(geo.records().metadata.synthetic);
    assert!(csv.records().relationships.is_empty());

    let ticket = state.begin_import(1).unwrap();
    let result = state.stage_import(ticket, csv).unwrap();
    let ImportResult::Ready { preview_id, .. } = result else {
        panic!("expected preview");
    };
    state.finish_import(preview_id, 1, true).unwrap();
    let query = state
        .begin_query(Scope {
            dataset_revision: 2,
            ..scope("csv", Filter::default())
        })
        .unwrap();
    let snapshot = application::workspace(&query, &state.regions);
    assert_eq!(
        (snapshot.graph.nodes.len(), snapshot.graph.edges.len()),
        (18, 0)
    );
}

#[test]
fn malformed_csv_and_inconsistent_repeated_entities_are_rejected() {
    let state = state(FIXTURE);
    let csv = std::str::from_utf8(CSV).unwrap().replace("\r\n", "\n");
    let mut lines: Vec<_> = csv.lines().map(str::to_owned).collect();
    lines[2] = lines[2].replace("Jakarta service hub 1", "Different name");
    for invalid in [
        csv.replacen("unit\n", "extra\n", 1),
        csv.replacen("2025-05-31T16:59:59Z", "2025-02-30T16:59:59Z", 1),
        csv.replacen(",minutes\n", ",\"minutes\n", 1),
        lines.join("\n"),
    ] {
        assert!(
            infrastructure::parse_import(ImportFormat::Csv, invalid.as_bytes(), &state.regions)
                .is_err(),
            "{:.120}",
            invalid
        );
    }
}

#[test]
fn geojson_rejects_wrong_geometry_references_and_duplicate_undirected_links() {
    let state = state(FIXTURE);
    let original: Value = serde_json::from_slice(GEOJSON).unwrap();
    let mut invalid = original.clone();
    invalid["features"][0]["geometry"] = json!({"type":"Point", "coordinates":[106.8,-6.2,1]});
    assert!(parse_geo(&state, &invalid).is_err());
    invalid["features"][0]["geometry"] =
        json!({"type":"LineString", "coordinates":[[106.8,-6.2], [106.9,-6.3]]});
    assert!(parse_geo(&state, &invalid).is_err());
    invalid = original.clone();
    invalid["features"][0]["geometry"]["coordinates"] = json!([-6.2, 106.8]);
    assert!(parse_geo(&state, &invalid).is_err());
    invalid = original.clone();
    invalid["features"][0]["properties"]["assetId"] = json!("not-in-file");
    assert!(parse_geo(&state, &invalid).is_err());
    invalid = original.clone();
    invalid["relationships"][0]["weight"] = json!(0);
    assert!(parse_geo(&state, &invalid).is_err());
    invalid = original.clone();
    let existing = &original["relationships"][0];
    invalid["relationships"]
        .as_array_mut()
        .unwrap()
        .push(json!({
            "id": "reversed", "source": existing["target"], "target": existing["source"],
            "kind": "coordination", "weight": 2
        }));
    assert!(parse_geo(&state, &invalid).is_err());
    invalid = original;
    invalid.as_object_mut().unwrap().remove("relationships");
    assert!(parse_geo(&state, &invalid)
        .unwrap()
        .records()
        .relationships
        .is_empty());
}

#[test]
fn import_is_transactional_and_invalidates_old_revisions() {
    let state = state(DEMO);
    let active = state
        .begin_query(scope("active", Filter::default()))
        .unwrap();
    let obsolete = state.begin_import(1).unwrap();
    assert!(infrastructure::parse_import(ImportFormat::GeoJson, b"{", &state.regions).is_err());
    assert_eq!(state.info().unwrap().summary.activity_count, 2_000);
    assert!(Arc::ptr_eq(&active, &state.query(&active.scope).unwrap()));

    let candidate = state.begin_import(1).unwrap();
    let load =
        || infrastructure::parse_import(ImportFormat::GeoJson, GEOJSON, &state.regions).unwrap();
    assert!(matches!(
        state.stage_import(obsolete, load()),
        Err(Error::StalePreview)
    ));
    let ImportResult::Ready {
        preview_id,
        base_revision,
        summary,
    } = state.stage_import(candidate, load()).unwrap()
    else {
        panic!("expected preview");
    };
    assert_eq!(summary.activity_count, 36);
    assert_eq!(state.info().unwrap().dataset_revision, 1);
    assert_eq!(
        state
            .finish_import(preview_id, base_revision, false)
            .unwrap()
            .summary
            .activity_count,
        2_000
    );
    assert!(matches!(
        state.finish_import(preview_id, base_revision, true),
        Err(Error::StalePreview)
    ));

    let candidate = state.begin_import(1).unwrap();
    let ImportResult::Ready {
        preview_id,
        base_revision,
        ..
    } = state.stage_import(candidate, load()).unwrap()
    else {
        panic!("expected preview");
    };
    let info = state
        .finish_import(preview_id, base_revision, true)
        .unwrap();
    assert_eq!(
        (info.dataset_revision, info.summary.activity_count),
        (2, 36)
    );
    assert_eq!(active.dataset.records().activities.len(), 2_000);
    assert!(matches!(
        state.ensure_current(&active),
        Err(Error::StaleRevision)
    ));
    assert!(matches!(state.reset(1), Err(Error::StaleRevision)));
    let restored = state.reset(2).unwrap();
    assert_eq!(
        (restored.dataset_revision, restored.summary.activity_count),
        (3, 2_000)
    );
}

#[test]
fn a_late_worker_and_mismatched_page_cannot_claim_the_latest_query() {
    let state = state(FIXTURE);
    let old = state.begin_query(scope("old", Filter::default())).unwrap();
    let gate = Arc::new(std::sync::Barrier::new(2));
    let worker = std::thread::spawn({
        let state = state.clone();
        let gate = Arc::clone(&gate);
        move || {
            gate.wait();
            state.ensure_current(&old)
        }
    });
    let newest = state
        .begin_query(scope("new", window("2025-06-01", "2025-07-01")))
        .unwrap();
    gate.wait();
    assert!(matches!(worker.join().unwrap(), Err(Error::StaleQuery)));
    assert!(matches!(
        state.query(&scope("new", Filter::default())),
        Err(Error::StaleQuery)
    ));
    assert!(state.ensure_current(&newest).is_ok());
}

#[test]
fn file_io_checks_size_type_atomic_replacement_and_spreadsheet_safety() {
    let state = state(FIXTURE);
    let dir = tempfile::tempdir().unwrap();
    let oversized = dir.path().join("oversized.csv");
    fs::File::create(&oversized)
        .unwrap()
        .set_len(32 * 1024 * 1024 + 1)
        .unwrap();
    assert!(matches!(
        infrastructure::read_import(&oversized, &state.regions),
        Err(Error::Input(_))
    ));
    let wrong = dir.path().join("dataset.txt");
    fs::write(&wrong, CSV).unwrap();
    assert!(matches!(
        infrastructure::read_import(&wrong, &state.regions),
        Err(Error::FileType(_))
    ));
    let selected = dir.path().join("Dataset.CSV");
    fs::write(&selected, CSV).unwrap();
    assert_eq!(
        infrastructure::read_import(&selected, &state.regions)
            .unwrap()
            .records()
            .activities
            .len(),
        36
    );

    let mut input: Value = serde_json::from_slice(GEOJSON).unwrap();
    input["assets"][0]["name"] = json!("  =SUM(1,2)");
    input["facilities"][0]["name"] = json!("@SUM(3,4) \"North\"");
    let unsafe_text = parse_geo(&state, &input).unwrap();
    let rows = [&unsafe_text.records().activities[0]];
    let destination = dir.path().join("export.csv");
    fs::write(&destination, "previous contents").unwrap();
    let failure =
        infrastructure::save_csv(&destination, &unsafe_text, &rows, || Err(Error::StaleQuery));
    assert!(matches!(failure, Err(Error::StaleQuery)));
    assert_eq!(
        fs::read_to_string(&destination).unwrap(),
        "previous contents"
    );
    infrastructure::save_csv(&destination, &unsafe_text, &rows, || Ok(())).unwrap();
    let exported = infrastructure::read_import(&destination, &state.regions).unwrap();
    assert_eq!(exported.records().assets[0].name, "'  =SUM(1,2)");
    assert_eq!(
        exported.records().facilities[0].name,
        "'@SUM(3,4) \"North\""
    );
    assert_eq!(
        exported.records().activities[0].coordinates,
        rows[0].coordinates
    );
    assert!(matches!(
        infrastructure::save_csv(&wrong, &unsafe_text, &rows, || Ok(())),
        Err(Error::FileType(_))
    ));

    #[cfg(unix)]
    {
        let link = dir.path().join("link.csv");
        std::os::unix::fs::symlink(&selected, &link).unwrap();
        assert!(matches!(
            infrastructure::read_import(&link, &state.regions),
            Err(Error::FileType(_))
        ));
        assert!(matches!(
            infrastructure::save_csv(&link, &unsafe_text, &rows, || Ok(())),
            Err(Error::FileType(_))
        ));
    }
}

#[test]
fn export_uses_all_filtered_rows_without_applying_pagination() {
    let state = state(DEMO);
    let query = state
        .begin_query(scope("export", Filter::default()))
        .unwrap();
    assert_eq!(
        application::workspace(&query, &state.regions)
            .activity_page
            .items
            .len(),
        25
    );
    let rows = application::select_rows(&query, &state.regions, "", Sort::default()).unwrap();
    let mut bytes = Vec::new();
    infrastructure::write_csv(&mut bytes, &query.dataset, &rows).unwrap();
    let exported = infrastructure::parse_import(ImportFormat::Csv, &bytes, &state.regions).unwrap();
    assert_eq!(exported.records().activities.len(), 2_000);
    assert!(
        application::select_rows(&query, &state.regions, "Jakarta", Sort::default())
            .unwrap()
            .len()
            < 2_000
    );
}

#[test]
fn benchmark_fixture_produces_a_deterministic_bounded_snapshot() {
    let state = state(BENCHMARK);
    let query = state
        .begin_query(scope("benchmark", Filter::default()))
        .unwrap();
    let result = application::workspace(&query, &state.regions);
    assert_eq!(result.markers.len(), 12_000);
    assert_eq!(result.graph.nodes.len(), 1_284);
    assert_eq!(result.graph.edges.len(), 2_399);
    assert_eq!(result.activity_page.items.len(), 25);
    let repeated = application::workspace(&query, &state.regions);
    assert_eq!(
        serde_json::to_vec(&result).unwrap(),
        serde_json::to_vec(&repeated).unwrap()
    );
}

#[test]
#[ignore = "run explicitly in release mode for timing samples"]
fn benchmark_workspace_and_serialization() {
    let seed_start = std::time::Instant::now();
    let state = state(BENCHMARK);
    println!("Seed time: {:?}", seed_start.elapsed());
    let mut narrowed = window("2025-07-01", "2025-09-01");
    narrowed.categories = vec!["inspection".to_owned()];
    narrowed.region_codes = vec!["ID-JK".to_owned()];
    for attempt in 0..=15 {
        for (label, filter) in [("full", Filter::default()), ("scoped", narrowed.clone())] {
            let started = std::time::Instant::now();
            let query = state
                .begin_query(scope(&format!("{label}-{attempt}"), filter))
                .unwrap();
            let snapshot = application::workspace(&query, &state.regions);
            let workspace = started.elapsed();
            let serialize_started = std::time::Instant::now();
            let bytes = serde_json::to_vec(&snapshot).unwrap();
            let serialization = serialize_started.elapsed();
            println!(
                "{attempt} {label} {workspace:?} + {serialization:?}, {} bytes; {}/{}/{}",
                bytes.len(),
                snapshot.markers.len(),
                snapshot.graph.nodes.len(),
                snapshot.graph.edges.len()
            );
        }
    }
    let query = state
        .begin_query(scope("table-benchmark", Filter::default()))
        .unwrap();
    let table_options = [
        ("default", TableOptions::default()),
        (
            "search",
            TableOptions {
                search: "backup unit".to_owned(),
                ..Default::default()
            },
        ),
        (
            "sort-asset",
            TableOptions {
                sort: Sort {
                    column: SortColumn::Asset,
                    direction: SortDirection::Asc,
                },
                ..Default::default()
            },
        ),
        (
            "page-10",
            TableOptions {
                page: 10,
                ..Default::default()
            },
        ),
    ];
    for attempt in 0..=15 {
        let mut timings = Vec::new();
        for (label, options) in &table_options {
            let started = std::time::Instant::now();
            let page = application::activity_page(&query, &state.regions, options).unwrap();
            let elapsed = started.elapsed();
            if *label == "search" {
                assert!(page.total_count > 0 && page.total_count < 12_000);
            } else {
                assert_eq!(page.total_count, 12_000);
            }
            assert_eq!(page.items.len(), 25);
            timings.push(format!("{label}={}us", elapsed.as_micros()));
        }
        let node_started = std::time::Instant::now();
        let detail = application::node_detail(&query, &endpoint("A-1")).unwrap();
        let node_elapsed = node_started.elapsed();
        assert_eq!(detail.component_size, 1_284);
        println!(
            "{attempt} table {} node={}us",
            timings.join(" "),
            node_elapsed.as_micros()
        );
        let window_start = 1 + (attempt % 20);
        let window_end = window_start + 7;
        let window_filter = Filter {
            start_inclusive: Some(format!("2025-08-{window_start:02}")),
            end_exclusive: Some(format!("2025-08-{window_end:02}")),
            ..Default::default()
        };
        let window_started = std::time::Instant::now();
        let window_query = state
            .begin_query(scope(&format!("timeline-{attempt}"), window_filter))
            .unwrap();
        let window_snapshot = application::workspace(&window_query, &state.regions);
        assert!(window_snapshot.summary.activity_count <= 12_000);
        let window_elapsed = window_started.elapsed();

        let mut first = window("2025-07-01", "2025-09-01");
        first.categories = vec!["inspection".to_owned()];
        first.region_codes = vec!["ID-JK".to_owned()];
        let mut second = window("2025-09-01", "2025-10-01");
        second.categories = vec!["inspection".to_owned()];
        second.region_codes = vec!["ID-JK".to_owned()];
        let comparison_started = std::time::Instant::now();
        let primary_query = state
            .begin_query(scope(&format!("compare-a-{attempt}"), first))
            .unwrap();
        let primary_snapshot = application::workspace(&primary_query, &state.regions);
        let secondary_query = state
            .begin_query(scope(&format!("compare-b-{attempt}"), second))
            .unwrap();
        let secondary_snapshot = application::workspace(&secondary_query, &state.regions);
        assert!(primary_snapshot.summary.activity_count > 0);
        assert!(secondary_snapshot.summary.activity_count > 0);
        let comparison_elapsed = comparison_started.elapsed();
        println!(
            "{attempt} timeline={}us comparison={}us",
            window_elapsed.as_micros(),
            comparison_elapsed.as_micros()
        );
    }
}

#[test]
fn chart_png_validation_and_publication_preserve_existing_output_on_failure() {
    let mut bytes = Vec::new();
    {
        let mut encoder = png::Encoder::new(&mut bytes, 2, 1);
        encoder.set_color(png::ColorType::Grayscale);
        let mut writer = encoder.write_header().unwrap();
        writer.write_image_data(&[0, 255]).unwrap();
        writer.finish().unwrap();
    }
    infrastructure::validate_png(&bytes).unwrap();
    assert!(infrastructure::validate_png(b"not an image").is_err());
    assert!(infrastructure::validate_png(&bytes[..27]).is_err());
    let folder = tempfile::tempdir().unwrap();
    let destination = folder.path().join("trend.png");
    fs::write(&destination, b"existing file").unwrap();
    assert!(matches!(
        infrastructure::save_png(&destination, &bytes, || Err(Error::StaleQuery)),
        Err(Error::StaleQuery)
    ));
    assert_eq!(fs::read(&destination).unwrap(), b"existing file");
    infrastructure::save_png(&destination, &bytes, || Ok(())).unwrap();
    assert_eq!(fs::read(&destination).unwrap(), bytes);
    assert!(matches!(
        infrastructure::save_png(&folder.path().join("wrong.csv"), &bytes, || Ok(())),
        Err(Error::FileType(_))
    ));
}

#[test]
fn tauri_ipc_serializes_registered_workspace_and_detail_handlers() {
    let app = crate::register_commands(tauri::test::mock_builder())
        .manage(state(FIXTURE))
        .build(tauri::test::mock_context(tauri::test::noop_assets()))
        .unwrap();
    let webview = tauri::WebviewWindowBuilder::new(&app, "main", Default::default())
        .build()
        .unwrap();
    let invoke = |cmd: &str, payload: Value| {
        let url = if cfg!(target_os = "windows") {
            "http://tauri.localhost"
        } else {
            "tauri://localhost"
        };
        tauri::test::get_ipc_response(
            &webview,
            tauri::webview::InvokeRequest {
                cmd: cmd.to_owned(),
                callback: tauri::ipc::CallbackFn(0),
                error: tauri::ipc::CallbackFn(1),
                url: url.parse().unwrap(),
                body: tauri::ipc::InvokeBody::Json(payload),
                headers: Default::default(),
                invoke_key: tauri::test::INVOKE_KEY.to_owned(),
            },
        )
        .map(|body| body.deserialize::<Value>().unwrap())
    };
    let scope = json!({"datasetRevision":1,"queryId":"ipc-test","filter":{
        "startInclusive":"2025-06-01","endExclusive":"2025-07-01","categories":[],"regionCodes":[]
    }});
    assert_eq!(
        invoke("dataset_info", json!({})).unwrap()["summary"]["activityCount"],
        36
    );
    let response = invoke("query_workspace", json!({"scope":scope})).unwrap();
    assert_eq!(response["summary"]["activityCount"], 3);
    assert_eq!(response["queryId"], "ipc-test");
    assert_eq!(
        invoke(
            "query_activity_page",
            json!({"scope":scope,"options":{"page":1,"pageSize":1}})
        )
        .unwrap()["result"]["items"][0]["id"],
        "EV-3"
    );
    assert_eq!(
        invoke(
            "get_record_detail",
            json!({"scope":scope,"selection":{"type":"activity","id":"EV-3"}})
        )
        .unwrap()["result"]["asset"]["id"],
        "A-1"
    );
    assert_eq!(
        invoke(
            "get_node_detail",
            json!({"scope":scope,"node":{"type":"asset","id":"A-1"}})
        )
        .unwrap()["result"]["componentSize"],
        4
    );
    let comparison = invoke(
        "compare_workspaces",
        json!({
            "datasetRevision": 1,
            "requestId": "compare-ipc",
            "primary": {"startInclusive": "2025-06-01", "endExclusive": "2025-07-01", "categories": [], "regionCodes": []},
            "secondary": {"startInclusive": "2025-05-31", "endExclusive": "2025-06-01", "categories": [], "regionCodes": []}
        }),
    )
    .unwrap();
    assert_eq!(comparison["datasetRevision"], 1);
    assert_eq!(comparison["requestId"], "compare-ipc");
    assert_eq!(comparison["primary"]["summary"]["activityCount"], 3);
    assert_eq!(comparison["secondary"]["summary"]["activityCount"], 1);
    // Comparison queries must not replace the active workspace query used by table/detail commands.
    assert_eq!(
        invoke(
            "query_activity_page",
            json!({"scope":scope,"options":{"page":1,"pageSize":1}})
        )
        .unwrap()["result"]["items"][0]["id"],
        "EV-3"
    );
    assert_eq!(
        invoke("load_default_dataset", json!({"expectedRevision":1})).unwrap()["datasetRevision"],
        2
    );
    let error = invoke("query_activity_page", json!({"scope":scope,"options":{}})).unwrap_err();
    assert_eq!(error["code"], "stale_revision");
}
