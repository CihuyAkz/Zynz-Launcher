//! Zynz Launcher: the game's files installed without the game, for Zynz's "Create installation".
//!
//! Zynz starts `ZynzInstallActivity` (a transparent activity of the game's process) with
//! `ZYNZ_INSTALL` set. `android::main` then calls [`run`] instead of opening a window: it fetches
//! the official files (accounts::download_files) and prepares them (preparer::start), the same two
//! steps the game's first-run setup runs, and reports each step to Zynz in `install-status.json`
//! in the app's private files (`SUNRISE_PRIVATE`). Zynz shows that as its own progress dialog and
//! asks to stop through the file `install-cancel` next to it.
//!
//! Nothing here asks for a sign-in: the offline build (starling_account::OFFLINE, the one Zynz
//! builds) downloads for anyone, and the online build refuses with a message.
use crate::accounts::{self, Files};
use crate::preparer::{self, Stage};
use std::path::{Path, PathBuf};
use std::time::{Duration, SystemTime, UNIX_EPOCH};

/// Zynz reads it; written whole through a rename, so a read never sees half of it.
pub const STATUS: &str = "install-status.json";
/// Zynz creates it to ask for the install to stop.
pub const CANCEL: &str = "install-cancel";

const TICK: Duration = Duration::from_millis(500);

/// Whether this process was started to install (the environment `ZynzInstallActivity` sets).
pub fn requested() -> bool {
    std::env::var_os("ZYNZ_INSTALL").is_some_and(|v| !v.is_empty())
}

/// Whether the prepared resources the game reads are all there.
pub fn prepared(resources: &Path) -> bool {
    resources.join("sunrise-resources.json").is_file()
        && resources.join("assets/minecraft/sounds.json").is_file()
}

fn status(private: &Path, phase: &str, done: u64, total: u64, message: &str) {
    let now = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map_or(0, |d| d.as_millis() as u64);
    let json = serde_json::json!({
        "phase": phase,
        "done": done,
        "total": total,
        "message": message,
        "updated": now,
    });
    let temp = private.join(format!("{STATUS}.tmp"));
    if std::fs::write(&temp, json.to_string()).is_ok() {
        let _ = std::fs::rename(&temp, private.join(STATUS));
    }
}

fn cancelled(private: &Path) -> bool {
    private.join(CANCEL).exists()
}

/// The install, to its end: `install-status.json` says how it went (`done`, `failed` or
/// `cancelled`). The caller ends the process afterwards.
pub fn run(private: &Path) {
    let _ = std::fs::remove_file(private.join(CANCEL));
    let resources: PathBuf = private.join("resources");
    status(private, "check", 0, 0, "");
    // Resources an older preparer made go aside, to be prepared again.
    preparer::set_aside_stale(&resources);
    if prepared(&resources) {
        log::info!("Zynz install: the game files are prepared already");
        status(private, "done", 0, 0, "");
        return;
    }
    match install(private, &resources) {
        Ok(()) => {
            log::info!("Zynz install: done");
            status(private, "done", 0, 0, "");
        }
        Err(e) if e == CANCELLED => {
            log::info!("Zynz install: stopped");
            status(private, "cancelled", 0, 0, "");
        }
        Err(e) => {
            log::warn!("Zynz install: failed: {e}");
            status(private, "failed", 0, 0, &e);
        }
    }
    let _ = std::fs::remove_file(private.join(CANCEL));
}

const CANCELLED: &str = "cancelled";

fn install(private: &Path, resources: &Path) -> Result<(), String> {
    // 1. The official files (server jar, libraries, assets) from Mojang, each checked by its hash.
    if accounts::files() != Files::Ready {
        accounts::download_files();
        loop {
            std::thread::sleep(TICK);
            if cancelled(private) {
                accounts::cancel_download();
                return Err(CANCELLED.into());
            }
            match accounts::files() {
                Files::Ready => break,
                Files::Failed(e) => return Err(e),
                Files::Checking => status(private, "check", 0, 0, ""),
                Files::Downloading(p) => status(private, "download", p.bytes, p.bytes_total, ""),
                // Set at once by download_files; seen only when it refused (the online build
                // without a signed-in account).
                Files::Missing => {
                    return Err("The game files cannot be downloaded in this build.".into());
                }
            }
        }
    }
    // 2. The Java runtime, then sunrise-prepare over the files: the game's resources.
    preparer::start(resources.to_path_buf());
    loop {
        std::thread::sleep(TICK);
        if cancelled(private) {
            // The preparing has no way to stop; the process ends and the next install starts it again.
            return Err(CANCELLED.into());
        }
        match preparer::stage() {
            Stage::Done => break,
            Stage::Failed(e) => return Err(e),
            Stage::Java(done, total, _) => status(private, "java", done, total, ""),
            Stage::Unpacking => status(private, "unpack", 0, 0, ""),
            Stage::Preparing(line) => status(private, "prepare", 0, 0, &line),
            Stage::Idle => {}
        }
    }
    preparer::clear();
    if !prepared(resources) {
        return Err("The prepared game files are incomplete: install again.".into());
    }
    // 3. What the game reads is in the resources: the official files only took the space twice.
    status(private, "cleanup", 0, 0, "");
    accounts::drop_files();
    Ok(())
}
