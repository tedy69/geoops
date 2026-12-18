#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

mod application;
mod commands;
mod domain;
mod dto;
mod error;
mod infrastructure;
mod state;

#[cfg(test)]
mod tests;

use tauri::{path::BaseDirectory, Manager, Runtime};

fn register_commands<R: Runtime>(builder: tauri::Builder<R>) -> tauri::Builder<R> {
    builder.invoke_handler(tauri::generate_handler![
        commands::dataset_info,
        commands::load_default_dataset,
        commands::query_workspace,
        commands::compare_workspaces,
        commands::query_activity_page,
        commands::get_record_detail,
        commands::get_node_detail,
        commands::preview_import,
        commands::commit_import,
        commands::discard_import,
        commands::export_csv,
        commands::save_chart_png,
    ])
}

fn main() {
    register_commands(tauri::Builder::default())
        .plugin(tauri_plugin_dialog::init())
        .setup(|app| {
            let resource = |path| -> error::Result<Vec<u8>> {
                let file = app
                    .path()
                    .resolve(path, BaseDirectory::Resource)
                    .map_err(|_| error::Error::BundledData)?;
                std::fs::read(file).map_err(|_| error::Error::BundledData)
            };
            let regions =
                domain::Regions::read(&resource("data/map-styles/indonesia-provinces.geojson")?)?;
            let dataset =
                infrastructure::read_bundled(&resource("data/datasets/demo.json")?, &regions)?;
            app.manage(state::AppState::new(regions, dataset));
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("failed to launch GeoOps");
}
