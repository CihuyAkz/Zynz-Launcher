package io.github.juanluci.starling;

import android.os.Bundle;
import android.system.ErrnoException;
import android.system.Os;
import android.view.WindowManager;

import java.io.File;

/**
 * Zynz Launcher: installs the game's files (download, Java runtime, prepare) without opening the
 * game. Zynz starts it from "Create installation"; the process runs the native installer
 * (zynz_install.rs) instead of the game, writes its progress to files/starling/install-status.json
 * and ends when done. Transparent and untouchable: Zynz's own dialog shows the progress.
 *
 * Same private folder as GameActivity (getFilesDir()/getCacheDir() point at "starling"), so the
 * files it makes are the ones the game reads.
 */
public final class ZynzInstallActivity extends StarlingActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            // Read by the native side when the game's thread starts: install instead of play.
            Os.setenv("ZYNZ_INSTALL", "1", true);
        } catch (ErrnoException ignored) {
            // The game would open instead: the install is not started, Zynz times out and says so.
        }
        super.onCreate(savedInstanceState);
        // Touches go to Zynz behind it.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
    }

    @Override public File getFilesDir() { return subfolder(super.getFilesDir()); }

    @Override public File getCacheDir() { return subfolder(super.getCacheDir()); }

    private static File subfolder(File base) {
        File dir = new File(base, "starling");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return dir;
    }
}
