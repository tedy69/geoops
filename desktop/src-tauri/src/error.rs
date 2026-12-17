use serde::{Serialize, Serializer};
use thiserror::Error;

pub(crate) type Result<T> = std::result::Result<T, Error>;

#[derive(Debug, Error)]
pub(crate) enum Error {
    #[error("{0}")]
    Input(&'static str),
    #[error("{subject} {row}: {reason}")]
    Record {
        subject: &'static str,
        row: usize,
        reason: &'static str,
    },
    #[error("Choose a local {0} file.")]
    FileType(&'static str),
    #[error("GeoOps couldn't read the selected file. Check that it exists and is readable.")]
    ReadFile,
    #[error("GeoOps couldn't save the file. Choose a writable folder and try again.")]
    WriteFile,
    #[error("GeoOps couldn't load the bundled dataset.")]
    BundledData,
    #[error("The dataset changed. Reload dataset details and try again.")]
    StaleRevision,
    #[error("The workspace filters changed. Run the latest workspace query and try again.")]
    StaleQuery,
    #[error("The import preview expired. Choose the file again before applying it.")]
    StalePreview,
    #[error("The selected record is unavailable in this workspace.")]
    NotFound,
    #[error("GeoOps couldn't finish the request. Try again.")]
    Internal,
}

impl Error {
    pub(crate) fn record(subject: &'static str, index: usize, reason: &'static str) -> Self {
        Self::Record {
            subject,
            row: index + 1,
            reason,
        }
    }
}

impl Serialize for Error {
    fn serialize<S: Serializer>(&self, serializer: S) -> std::result::Result<S::Ok, S::Error> {
        let code = match self {
            Self::Input(_) | Self::Record { .. } => "invalid_input",
            Self::FileType(_) => "file_type",
            Self::ReadFile => "read_file",
            Self::WriteFile => "write_file",
            Self::BundledData => "bundled_data",
            Self::StaleRevision => "stale_revision",
            Self::StaleQuery => "stale_query",
            Self::StalePreview => "stale_preview",
            Self::NotFound => "not_found",
            Self::Internal => "internal",
        };
        #[derive(Serialize)]
        struct Message<'a> {
            code: &'a str,
            message: String,
        }
        Message {
            code,
            message: self.to_string(),
        }
        .serialize(serializer)
    }
}
