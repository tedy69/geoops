use tauri::{Runtime, State, WebviewWindow};
use tauri_plugin_dialog::DialogExt;

use crate::{
    application,
    domain::Endpoint,
    dto::{
        ActivityPage, ChartExportResult, ChartKind, DatasetInfo, ExportOptions, ExportResult,
        ImportResult, NodeDetail, RecordDetail, Scope, Scoped, Selection, TableOptions,
        WorkspaceSnapshot,
    },
    error::{Error, Result},
    infrastructure,
    state::AppState,
};

async fn work<T: Send + 'static>(
    operation: impl FnOnce() -> Result<T> + Send + 'static,
) -> Result<T> {
    tauri::async_runtime::spawn_blocking(operation)
        .await
        .map_err(|_| Error::Internal)?
}

#[tauri::command]
pub(crate) async fn save_chart_png<R: Runtime>(
    scope: Scope,
    chart: ChartKind,
    bytes: Vec<u8>,
    window: WebviewWindow<R>,
    state: State<'_, AppState>,
) -> Result<ChartExportResult> {
    let state = state.inner().clone();
    let query = state.query(&scope)?;
    let name = match chart {
        ChartKind::Trend => "geoops-activity-trend.png",
        ChartKind::Categories => "geoops-activity-by-category.png",
    };
    let dialog = window
        .dialog()
        .file()
        .set_title("Save chart as PNG")
        .set_file_name(name)
        .add_filter("PNG image", &["png"])
        .set_parent(&window);
    work(move || {
        infrastructure::validate_png(&bytes)?;
        state.ensure_current(&query)?;
        let Some(path) = dialog.blocking_save_file() else {
            return Ok(ChartExportResult::Cancelled);
        };
        let path = path.into_path().map_err(|_| Error::FileType("PNG"))?;
        infrastructure::save_png(&path, &bytes, || state.ensure_current(&query))?;
        Ok(ChartExportResult::Saved)
    })
    .await
}

#[tauri::command]
pub(crate) fn dataset_info(state: State<'_, AppState>) -> Result<DatasetInfo> {
    state.info()
}

#[tauri::command]
pub(crate) async fn load_default_dataset(
    expected_revision: u64,
    state: State<'_, AppState>,
) -> Result<DatasetInfo> {
    let state = state.inner().clone();
    work(move || state.reset(expected_revision)).await
}

#[tauri::command]
pub(crate) async fn query_workspace(
    scope: Scope,
    state: State<'_, AppState>,
) -> Result<WorkspaceSnapshot> {
    let state = state.inner().clone();
    let query = state.begin_query(scope)?;
    work(move || {
        let snapshot = application::workspace(&query, &state.regions);
        state.ensure_current(&query)?;
        Ok(snapshot)
    })
    .await
}

#[tauri::command]
pub(crate) async fn query_activity_page(
    scope: Scope,
    options: TableOptions,
    state: State<'_, AppState>,
) -> Result<Scoped<ActivityPage>> {
    let state = state.inner().clone();
    let query = state.query(&scope)?;
    work(move || {
        let result = application::activity_page(&query, &state.regions, &options)?;
        state.ensure_current(&query)?;
        Ok(Scoped { scope, result })
    })
    .await
}

#[tauri::command]
pub(crate) fn get_record_detail(
    scope: Scope,
    selection: Selection,
    state: State<'_, AppState>,
) -> Result<Scoped<RecordDetail>> {
    let query = state.query(&scope)?;
    let result = application::record_detail(&query, &selection)?;
    state.ensure_current(&query)?;
    Ok(Scoped { scope, result })
}

#[tauri::command]
pub(crate) async fn get_node_detail(
    scope: Scope,
    node: Endpoint,
    state: State<'_, AppState>,
) -> Result<Scoped<NodeDetail>> {
    let state = state.inner().clone();
    let query = state.query(&scope)?;
    work(move || {
        let result = application::node_detail(&query, &node)?;
        state.ensure_current(&query)?;
        Ok(Scoped { scope, result })
    })
    .await
}

#[tauri::command]
pub(crate) async fn preview_import<R: Runtime>(
    expected_revision: u64,
    window: WebviewWindow<R>,
    state: State<'_, AppState>,
) -> Result<ImportResult> {
    let state = state.inner().clone();
    if state.info()?.dataset_revision != expected_revision {
        return Err(Error::StaleRevision);
    }
    let dialog = window
        .dialog()
        .file()
        .set_title("Choose an activity dataset")
        .add_filter("GeoOps activity files", &["csv", "geojson"])
        .set_parent(&window);
    work(move || {
        let Some(path) = dialog.blocking_pick_file() else {
            return Ok(ImportResult::Cancelled);
        };
        let path = path
            .into_path()
            .map_err(|_| Error::FileType("CSV or GeoJSON"))?;
        let ticket = state.begin_import(expected_revision)?;
        let dataset = infrastructure::read_import(&path, &state.regions)?;
        state.stage_import(ticket, dataset)
    })
    .await
}

#[tauri::command]
pub(crate) async fn commit_import(
    preview_id: u64,
    base_revision: u64,
    state: State<'_, AppState>,
) -> Result<DatasetInfo> {
    let state = state.inner().clone();
    work(move || state.finish_import(preview_id, base_revision, true)).await
}

#[tauri::command]
pub(crate) async fn discard_import(
    preview_id: u64,
    base_revision: u64,
    state: State<'_, AppState>,
) -> Result<DatasetInfo> {
    let state = state.inner().clone();
    work(move || state.finish_import(preview_id, base_revision, false)).await
}

#[tauri::command]
pub(crate) async fn export_csv<R: Runtime>(
    scope: Scope,
    options: ExportOptions,
    window: WebviewWindow<R>,
    state: State<'_, AppState>,
) -> Result<ExportResult> {
    let state = state.inner().clone();
    let query = state.query(&scope)?;
    let dialog = window
        .dialog()
        .file()
        .set_title("Save filtered activities")
        .set_file_name("geoops-activities.csv")
        .add_filter("CSV", &["csv"])
        .set_parent(&window);
    work(move || {
        let rows = application::select_rows(&query, &state.regions, &options.search, options.sort)?;
        state.ensure_current(&query)?;
        let Some(path) = dialog.blocking_save_file() else {
            return Ok(ExportResult::Cancelled);
        };
        let path = path.into_path().map_err(|_| Error::FileType("CSV"))?;
        state.ensure_current(&query)?;
        infrastructure::save_csv(&path, &query.dataset, &rows, || {
            state.ensure_current(&query)
        })?;
        Ok(ExportResult::Saved {
            row_count: rows.len(),
            scope,
        })
    })
    .await
}
