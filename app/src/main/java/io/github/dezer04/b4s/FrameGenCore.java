package io.github.dezer04.b4s;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Choreographer;

final class FrameGenCore implements Choreographer.FrameCallback {
    private static final String TAG = "B4S-FrameGen";

    private final Context context;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean running = false;
    private boolean enabled = false;
    private int targetFps = 30;
    private long lastFrameNanos = 0L;
    private long frameCount = 0L;

    FrameGenCore(Context context) {
        this.context = context.getApplicationContext();
    }

    synchronized void configure(boolean enabled, int targetFps) {
        this.enabled = enabled;
        this.targetFps = FpsLock.clamp(targetFps);
        Log.d(TAG, "configure enabled=" + this.enabled + " targetFps=" + this.targetFps);
    }

    synchronized void start() {
        if (running) return;
        running = true;
        lastFrameNanos = 0L;
        mainHandler.post(() -> {
            if (running) {
                Choreographer.getInstance().postFrameCallback(this);
            }
        });
    }

    synchronized void stop() {
        running = false;
        mainHandler.removeCallbacksAndMessages(null);
        try {
            Choreographer.getInstance().removeFrameCallback(this);
        } catch (RuntimeException ignored) {
        }
    }

    long frameCount() {
        return frameCount;
    }

    boolean isEnabled() {
        return enabled;
    }

    int targetFps() {
        return targetFps;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!running) return;
        if (lastFrameNanos != 0L) {
            long deltaNanos = frameTimeNanos - lastFrameNanos;
            long minIntervalNanos = 1_000_000_000L / Math.max(1, targetFps);
            if (enabled && deltaNanos > minIntervalNanos * 2L) {
                // Pace/gate hook placeholder for frame-time smoothing
                frameCount++;
            }
        }
        lastFrameNanos = frameTimeNanos;
        Choreographer.getInstance().postFrameCallback(this);
    }
}
