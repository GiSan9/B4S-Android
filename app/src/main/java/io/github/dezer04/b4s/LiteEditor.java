package io.github.dezer04.b4s;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LiteEditor extends AppCompatActivity {
    private static final int[] FPS_OPTIONS = {20, 24, 30, 40, 45, 50, 60};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = AppFiles.prefs(this);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("B4S Lite Editor");
        title.setTextSize(18f);
        root.addView(title);

        TextView fpsLabel = new TextView(this);
        fpsLabel.setText("FPS Lock");
        root.addView(fpsLabel);

        String[] fpsLabels = new String[FPS_OPTIONS.length];
        int selectedFpsIdx = 2; // 30 fps default
        int currentLock = AppFiles.fpsLockSaved(this);
        for (int i = 0; i < FPS_OPTIONS.length; i++) {
            fpsLabels[i] = FPS_OPTIONS[i] + " FPS";
            if (FPS_OPTIONS[i] == currentLock) selectedFpsIdx = i;
        }
        Spinner fpsSpinner = new Spinner(this);
        fpsSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, fpsLabels));
        fpsSpinner.setSelection(selectedFpsIdx);
        root.addView(fpsSpinner);

        CheckBox cbShadows = new CheckBox(this);
        cbShadows.setText("Shadows");
        cbShadows.setChecked(AppFiles.shadowsChoice(this));
        root.addView(cbShadows);

        CheckBox cbLiteHud = new CheckBox(this);
        cbLiteHud.setText("Minimal / Lite HUD");
        cbLiteHud.setChecked(AppFiles.liteHud(this));
        root.addView(cbLiteHud);

        CheckBox cbFrameGen = new CheckBox(this);
        cbFrameGen.setText("FrameGenCore (experimental)");
        cbFrameGen.setChecked(prefs.getBoolean("framegen", false));
        root.addView(cbFrameGen);

        CheckBox cbLowLatency = new CheckBox(this);
        cbLowLatency.setText("Low Latency");
        cbLowLatency.setChecked(AppFiles.lowLatency(this));
        root.addView(cbLowLatency);

        Button btnSave = new Button(this);
        btnSave.setText("Save Settings");
        btnSave.setOnClickListener(v -> {
            int chosenFps = FPS_OPTIONS[fpsSpinner.getSelectedItemPosition()];
            AppFiles.setFpsLock(this, chosenFps);
            prefs.edit()
                    .putBoolean("shadows", cbShadows.isChecked())
                    .putBoolean(AppFiles.LITE_HUD_KEY, cbLiteHud.isChecked())
                    .putBoolean("framegen", cbFrameGen.isChecked())
                    .putBoolean("low_latency", cbLowLatency.isChecked())
                    .apply();
            Toast.makeText(this, "Saved (" + chosenFps + " FPS)", Toast.LENGTH_SHORT).show();
        });
        root.addView(btnSave);

        Button btnBack = new Button(this);
        btnBack.setText("Close");
        btnBack.setOnClickListener(v -> finish());
        root.addView(btnBack);

        scroll.addView(root);
        setContentView(scroll);
    }
}
