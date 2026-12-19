package io.github.juanluci.starling;

import java.io.File;

/**
 * Native game component; StarlingActivity keeps the existing Java/JNI bridge API.
 *
 * Zynz Launcher: getFilesDir() and getCacheDir() point at a "starling" subfolder, so the engine's
 * private data (accounts, logs, native mods) stays apart from the launcher's own files. NativeActivity
 * reads both when it is created and the game then uses them as its home.
 */
public final class GameActivity extends StarlingActivity {
    private ZynzGameOverlay zynzOverlay;

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        try {
            if (zynzOverlay == null) {
                zynzOverlay = new ZynzGameOverlay(this);
            }
            if (hasFocus) {
                // After the window is up; if the overlay cannot be made, the game still runs.
                getWindow().getDecorView().post(new Runnable() {
                    @Override public void run() {
                        try { zynzOverlay.show(); } catch (RuntimeException ignored) { }
                    }
                });
            } else {
                zynzOverlay.hide();
            }
        } catch (RuntimeException ignored) {
        }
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
