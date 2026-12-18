use std::{
    collections::BTreeSet,
    sync::{Arc, Mutex, MutexGuard},
};

use crate::{
    application::QueryFilter,
    domain::{valid_id, Dataset, Regions},
    dto::{DatasetInfo, DatasetSummary, ImportResult, Scope},
    error::{Error, Result},
};

#[derive(Clone)]
pub(crate) struct AppState {
    inner: Arc<Mutex<Store>>,
    pub(crate) regions: Arc<Regions>,
    bundled: Arc<Dataset>,
}

struct Store {
    revision: u64,
    active: Arc<Dataset>,
    query: Option<Arc<Query>>,
    preview_number: u64,
    pending: Option<(ImportTicket, Dataset)>,
}

pub(crate) struct Query {
    pub(crate) scope: Scope,
    pub(crate) dataset: Arc<Dataset>,
    pub(crate) filter: QueryFilter,
}

#[derive(Clone, Copy, Eq, PartialEq)]
pub(crate) struct ImportTicket {
    number: u64,
    base_revision: u64,
}

impl Store {
    fn check_revision(&self, expected: u64) -> Result<()> {
        if self.revision != expected {
            return Err(Error::StaleRevision);
        }
        Ok(())
    }

    fn info(&self, regions: &Regions) -> DatasetInfo {
        let mut categories = BTreeSet::new();
        let mut region_codes = BTreeSet::new();
        for activity in &self.active.records().activities {
            categories.insert(&activity.category);
            region_codes.insert(&activity.region_code);
        }
        DatasetInfo {
            dataset_revision: self.revision,
            summary: DatasetSummary::from(self.active.as_ref()),
            categories: categories.into_iter().cloned().collect(),
            region_names: region_codes
                .into_iter()
                .filter_map(|code| {
                    regions
                        .name(code)
                        .map(|name| (code.clone(), name.to_owned()))
                })
                .collect(),
        }
    }

    fn activate(&mut self, dataset: Arc<Dataset>, regions: &Regions) -> Result<DatasetInfo> {
        self.revision = self.revision.checked_add(1).ok_or(Error::Internal)?;
        self.active = dataset;
        self.pending = None;
        self.query = None;
        Ok(self.info(regions))
    }

    fn check_ticket(&self, ticket: ImportTicket) -> Result<()> {
        if self.revision != ticket.base_revision || self.preview_number != ticket.number {
            return Err(Error::StalePreview);
        }
        Ok(())
    }
}

impl AppState {
    pub(crate) fn new(regions: Regions, bundled: Dataset) -> Self {
        let bundled = Arc::new(bundled);
        let store = Store {
            active: Arc::clone(&bundled),
            revision: 1,
            query: None,
            preview_number: 0,
            pending: None,
        };
        Self {
            inner: Arc::new(Mutex::new(store)),
            regions: Arc::new(regions),
            bundled,
        }
    }

    fn lock(&self) -> Result<MutexGuard<'_, Store>> {
        self.inner.lock().map_err(|_| Error::Internal)
    }

    pub(crate) fn info(&self) -> Result<DatasetInfo> {
        Ok(self.lock()?.info(&self.regions))
    }

    pub(crate) fn reset(&self, expected_revision: u64) -> Result<DatasetInfo> {
        let mut store = self.lock()?;
        store.check_revision(expected_revision)?;
        store.activate(Arc::clone(&self.bundled), &self.regions)
    }

    pub(crate) fn begin_query(&self, scope: Scope) -> Result<Arc<Query>> {
        if !valid_id(&scope.query_id) {
            return Err(Error::Input(
                "Use a valid request ID for the workspace query.",
            ));
        }
        let filter = QueryFilter::new(&scope.filter, &self.regions)?;
        let mut store = self.lock()?;
        store.check_revision(scope.dataset_revision)?;
        let query = Arc::new(Query {
            scope,
            dataset: Arc::clone(&store.active),
            filter,
        });
        store.query = Some(Arc::clone(&query));
        Ok(query)
    }

    pub(crate) fn dataset_at(&self, expected_revision: u64) -> Result<Arc<Dataset>> {
        let store = self.lock()?;
        store.check_revision(expected_revision)?;
        Ok(Arc::clone(&store.active))
    }

    pub(crate) fn query(&self, scope: &Scope) -> Result<Arc<Query>> {
        let store = self.lock()?;
        store.check_revision(scope.dataset_revision)?;
        store
            .query
            .as_ref()
            .filter(|query| query.scope == *scope)
            .cloned()
            .ok_or(Error::StaleQuery)
    }

    pub(crate) fn ensure_current(&self, query: &Arc<Query>) -> Result<()> {
        let store = self.lock()?;
        store.check_revision(query.scope.dataset_revision)?;
        if store
            .query
            .as_ref()
            .is_some_and(|latest| Arc::ptr_eq(latest, query))
        {
            Ok(())
        } else {
            Err(Error::StaleQuery)
        }
    }

    pub(crate) fn begin_import(&self, expected_revision: u64) -> Result<ImportTicket> {
        let mut store = self.lock()?;
        store.check_revision(expected_revision)?;
        store.preview_number = store.preview_number.checked_add(1).ok_or(Error::Internal)?;
        store.pending = None;
        Ok(ImportTicket {
            number: store.preview_number,
            base_revision: store.revision,
        })
    }

    pub(crate) fn stage_import(
        &self,
        ticket: ImportTicket,
        dataset: Dataset,
    ) -> Result<ImportResult> {
        let mut store = self.lock()?;
        store.check_ticket(ticket)?;
        let result = ImportResult::Ready {
            preview_id: ticket.number,
            base_revision: ticket.base_revision,
            summary: DatasetSummary::from(&dataset),
        };
        store.pending = Some((ticket, dataset));
        Ok(result)
    }

    pub(crate) fn finish_import(
        &self,
        preview_id: u64,
        base_revision: u64,
        apply: bool,
    ) -> Result<DatasetInfo> {
        let mut store = self.lock()?;
        let ticket = ImportTicket {
            number: preview_id,
            base_revision,
        };
        store.check_ticket(ticket)?;
        let (_, dataset) = store.pending.take().ok_or(Error::StalePreview)?;
        if apply {
            store.activate(Arc::new(dataset), &self.regions)
        } else {
            Ok(store.info(&self.regions))
        }
    }
}
