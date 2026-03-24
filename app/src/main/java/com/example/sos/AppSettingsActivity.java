package com.example.sos;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.android.material.card.MaterialCardView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

public class AppSettingsActivity extends AppCompatActivity {

    MaterialSwitch switchVoiceParams, switchDarkMode, switchShakeDetection, switchAlwaysOn;

    // MaterialToolbar topAppBar;

    SharedPreferences sharedPreferences;
    SharedPreferences.Editor editor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_settings);

        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        editor = sharedPreferences.edit();

        // topAppBar = findViewById(R.id.topAppBar);
        // topAppBar.setNavigationOnClickListener(v -> onBackPressed());

        switchVoiceParams = findViewById(R.id.switchVoiceParams);
        switchShakeDetection = findViewById(R.id.switchShakeDetection);
        switchDarkMode = findViewById(R.id.switchDarkMode);
        switchAlwaysOn = findViewById(R.id.switchAlwaysOn);

        MaterialButton btnSaveSettings = findViewById(R.id.btnSaveSettings);

        // Load saved state
        boolean isVoiceEnabled = sharedPreferences.getBoolean("voice_detection", true);
        boolean isShakeEnabled = sharedPreferences.getBoolean("shake_detection", true);
        boolean isDarkMode = sharedPreferences.getBoolean("dark_mode", false);
        boolean isAlwaysOn = sharedPreferences.getBoolean("always_on", true);

        switchVoiceParams.setChecked(isVoiceEnabled);
        if (switchShakeDetection != null) {
            switchShakeDetection.setChecked(isShakeEnabled);
        }
        switchDarkMode.setChecked(isDarkMode);
        if (switchAlwaysOn != null) {
            switchAlwaysOn.setChecked(isAlwaysOn);
        }

        // Remove auto-save listeners, only update UI or preview
        // Dark Mode Preview
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        // Manual Save Button Logic
        btnSaveSettings.setOnClickListener(v -> {
            boolean voice = switchVoiceParams.isChecked();
            boolean shake = (switchShakeDetection != null) && switchShakeDetection.isChecked();
            boolean dark = switchDarkMode.isChecked();
            boolean alwaysOn = (switchAlwaysOn != null) && switchAlwaysOn.isChecked();

            editor.putBoolean("voice_detection", voice);
            editor.putBoolean("shake_detection", shake);
            editor.putBoolean("dark_mode", dark);
            editor.putBoolean("always_on", alwaysOn);
            // Optional: You can keep saving defaults if needed, or remove them
            editor.putInt("shake_sensitivity", 90);
            editor.putInt("voice_sensitivity", 70);
            editor.apply();

            syncSettingsToFirestore();

            Toast.makeText(AppSettingsActivity.this, "Settings Saved Successfully", Toast.LENGTH_SHORT).show();

            // Refresh Service if needed
            Intent serviceIntent = new Intent(this, ServiceMine.class);
            serviceIntent.setAction("REFRESH_SETTINGS");
            startService(serviceIntent);
        });
    }

    private void syncSettingsToFirestore() {
        com.google.firebase.auth.FirebaseUser user = com.google.firebase.auth.FirebaseAuth.getInstance()
                .getCurrentUser();
        if (user != null) {
            java.util.Map<String, Object> settings = new java.util.HashMap<>();
            settings.put("voice_detection", sharedPreferences.getBoolean("voice_detection", true));
            settings.put("shake_detection", sharedPreferences.getBoolean("shake_detection", true));
            settings.put("dark_mode", sharedPreferences.getBoolean("dark_mode", false));
            settings.put("always_on", sharedPreferences.getBoolean("always_on", true));
            settings.put("shake_sensitivity", 90); // Defaulting to industry-standard
            settings.put("voice_sensitivity", 70); // Defaulting to industry-standard

            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users").document(user.getUid())
                    .collection("settings").document("app_config")
                    .set(settings, com.google.firebase.firestore.SetOptions.merge());
        }
    }
}
