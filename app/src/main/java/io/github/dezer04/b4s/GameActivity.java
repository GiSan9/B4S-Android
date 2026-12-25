package io.github.dezer04.b4s;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class GameActivity extends AppCompatActivity {
    private static final String TAG = "B4S-GameActivity";

    private FrameGenCore frameGenCore;
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        SharedPreferences prefs = AppFiles.prefs(this);
        boolean frameGenOn = prefs.getBoolean("framegen", false);
        int fpsCap = AppFiles.frameCap(this);

        frameGenCore = new FrameGenCore(this);
        frameGenCore.configure(frameGenOn, fpsCap);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);

        statusView = new TextView(this);
        statusView.setText(buildStatusText());
        root.addView(statusView);

        Button btnEditor = new Button(this);
        btnEditor.setText("Open Lite Editor");
        btnEditor.setOnClickListener(v -> startActivity(new Intent(this, LiteEditor.class)));
        root.addView(btnEditor);

        Button btnApplyPatch = new Button(this);
        btnApplyPatch.setText("Install Patch Layers");
        btnApplyPatch.setOnClickListener(v -> {
            AppFiles.installPatchFile(this);
            statusView.setText(buildStatusText());
        });
        root.addView(btnApplyPatch);

        Button btnClose = new Button(this);
        btnClose.setText("Back");
        btnClose.setOnClickListener(v -> finish());
        root.addView(btnClose);

        scroll.addView(root);
        setContentView(scroll);

        Log.i(TAG, "GameActivity created: " + AppFiles.presetDescription(this));
    }

    private String buildStatusText() {
        return "Preset: " + AppFiles.presetDescription(this) + "\n"
                + "FPS: " + AppFiles.frameRateDescription(this) + "\n"
                + "Driver: " + AppFiles.driverDescription(this) + "\n"
                + "FrameGenCore: " + (frameGenCore != null && frameGenCore.isEnabled() ? "ON" : "OFF")
                + " (target " + (frameGenCore != null ? frameGenCore.targetFps() : AppFiles.frameCap(this)) + " fps)";
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (frameGenCore != null) {
            SharedPreferences prefs = AppFiles.prefs(this);
            frameGenCore.configure(prefs.getBoolean("framegen", false), AppFiles.frameCap(this));
            frameGenCore.start();
        }
        if (statusView != null) {
            statusView.setText(buildStatusText());
        }
    }

    @Override
    protected void onPause() {
        if (frameGenCore != null) {
            frameGenCore.stop();
        }
        super.onPause();
    }
}
