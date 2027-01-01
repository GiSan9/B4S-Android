package io.github.dezer04.b4s;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;

public class GamePage extends AppCompatActivity {

    private volatile boolean running = false;
    private Thread framePacerThread;
    private long lastFrameNs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppFiles.applyLiteDefaults(this, false);
        ensureShaderCacheFolder();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ensureShaderCacheFolder();
        startFramePacer();
    }

    @Override
    protected void onPause() {
        stopFramePacer();
        super.onPause();
    }

    private void ensureShaderCacheFolder() {
        File cacheDir = new File(AppFiles.getShaderCacheDir(this));
        if (!cacheDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            cacheDir.mkdirs();
        }
    }

    private void startFramePacer() {
        if (running) return;
        running = true;
        lastFrameNs = System.nanoTime();
        final int fpsCap = Math.max(20, Math.min(30, AppFiles.getFpsLimit(this)));
        final long targetFrameNs = 1_000_000_000L / fpsCap;

        framePacerThread = new Thread(() -> {
            while (running && !Thread.currentThread().isInterrupted()) {
                long now = System.nanoTime();
                long elapsed = now - lastFrameNs;
                long remaining = targetFrameNs - elapsed;
                if (remaining > 0L) {
                    long sleepMs = remaining / 1_000_000L;
                    int sleepNs = (int) (remaining % 1_000_000L);
                    try {
                        Thread.sleep(sleepMs, sleepNs);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                lastFrameNs = System.nanoTime();
            }
        }, "B4S-Lite-FramePacer");
        framePacerThread.setDaemon(true);
        framePacerThread.start();
    }

    private void stopFramePacer() {
        running = false;
        if (framePacerThread != null) {
            framePacerThread.interrupt();
            framePacerThread = null;
        }
    }
}
