package com.example.sos;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class TamperAlertActivity extends AppCompatActivity {

    private Button btnCancel;
    private android.widget.TextView tvCountdown;
    private int timeLeft = 15;
    private android.os.Handler handler = new android.os.Handler();
    private Runnable countdownRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Make it full screen and priority
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                android.view.WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD |
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_tamper_alert);

        btnCancel = findViewById(R.id.btnCancelTamper);
        tvCountdown = findViewById(R.id.tvTamperCountdown);

        btnCancel.setOnClickListener(v -> authenticateToStop());

        // Start Countdown
        startCountdown();

        // Auto-show biometric prompt
        authenticateToStop();
    }

    private void startCountdown() {
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                if (timeLeft > 0) {
                    timeLeft--;
                    tvCountdown.setText(String.valueOf(timeLeft));
                    handler.postDelayed(this, 1000);
                } else {
                    // Time expired, activity should close so SOS can proceed in service
                    finish();
                }
            }
        };
        handler.postDelayed(countdownRunnable, 1000);
    }

    private void authenticateToStop() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        // Make it hard to dismiss
                        Toast.makeText(getApplicationContext(), "Authentication required to stop SOS!",
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        stopSOSAndFinish();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Toast.makeText(getApplicationContext(), "Authentication failed!", Toast.LENGTH_SHORT).show();
                    }
                });

        boolean isWarning = getIntent().getBooleanExtra("is_warning", false);
        String subtitle = isWarning ? "Verify to CANCEL SOS (15s)" : "Verify identity to stop SOS";

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Tamper Alert")
                .setSubtitle(subtitle)
                .setNegativeButtonText("Back") // Required, but we handle behavior
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void stopSOSAndFinish() {
        // Stop local countdown
        if (handler != null && countdownRunnable != null) {
            handler.removeCallbacks(countdownRunnable);
        }

        // Send Cancel Command to Service
        Intent stopIntent = new Intent(this, ServiceMine.class);
        stopIntent.setAction("CANCEL_TAMPER");
        startService(stopIntent);

        Toast.makeText(this, "SOS Deactivated by User", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && countdownRunnable != null) {
            handler.removeCallbacks(countdownRunnable);
        }
    }

    @Override
    public void onBackPressed() {
        // block back button
        Toast.makeText(this, "Authenticate to stop SOS!", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        // If user presses home button, we could technically re-launch or just wait for
        // SOS
        Toast.makeText(this, "Tamper alert cannot be dismissed!", Toast.LENGTH_SHORT).show();
    }
}
