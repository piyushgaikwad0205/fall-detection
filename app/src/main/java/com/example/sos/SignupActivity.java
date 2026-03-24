package com.example.sos;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;

public class SignupActivity extends AppCompatActivity {

    EditText emailEt, passwordEt, confirmPasswordEt;
    MaterialButton btnSignup, btnGoogleSignIn;
    TextView tvSignin;
    FirebaseAuth mAuth;
    GoogleSignInClient mGoogleSignInClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set status bar and navigation bar color to white
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(ContextCompat.getColor(this, android.R.color.white));
            window.setNavigationBarColor(ContextCompat.getColor(this, android.R.color.white));

            // Set dark status bar icons (since background is white)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decorView = window.getDecorView();
                decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }

            // Set dark navigation bar icons (since background is white)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                View decorView = window.getDecorView();
                // Combine flags to keep status bar flag
                int flags = decorView.getSystemUiVisibility();
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                decorView.setSystemUiVisibility(flags);
            }
        }

        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();

        emailEt = findViewById(R.id.emailEt);
        passwordEt = findViewById(R.id.passwordEt);
        confirmPasswordEt = findViewById(R.id.confirmPasswordEt);
        btnSignup = findViewById(R.id.btnSignup);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        tvSignin = findViewById(R.id.tvSignin);

        // Configure Google Sign In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());

        btnSignup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailEt.getText().toString();
                String password = passwordEt.getText().toString();
                String confirmPassword = confirmPasswordEt.getText().toString();

                if (email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
                    Toast.makeText(SignupActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (password.length() < 6) {
                    Toast.makeText(SignupActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT)
                            .show();
                    return;
                }

                if (!password.equals(confirmPassword)) {
                    Toast.makeText(SignupActivity.this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                    return;
                }

                mAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(SignupActivity.this, "Account Created!", Toast.LENGTH_SHORT).show();
                                // Navigate to Profile Activity to create profile first
                                startActivity(new Intent(SignupActivity.this, ProfileActivity.class));
                                finishAffinity(); // Close all previous activities
                            } else {
                                Toast.makeText(SignupActivity.this,
                                        "Registration Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG)
                                        .show();
                            }
                        });
            }
        });

        tvSignin.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        googleSignInLauncher.launch(signInIntent);
    }

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Intent data = result.getData();
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    if (account != null) {
                        firebaseAuthWithGoogle(account.getIdToken());
                    }
                } catch (ApiException e) {
                    android.util.Log.e("GoogleSignIn", "Google sign in failed. Code: " + e.getStatusCode(), e);
                    Toast.makeText(this, "Google Sign In Failed. Error Code: " + e.getStatusCode(), Toast.LENGTH_LONG)
                            .show();
                }
            });

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(SignupActivity.this, "Google Login Successful", Toast.LENGTH_SHORT).show();
                        checkProfileAndNavigate();
                    } else {
                        Toast.makeText(SignupActivity.this,
                                "Authentication Failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void checkProfileAndNavigate() {
        String uid = mAuth.getCurrentUser().getUid();

        // Update Device ID for Session Management
        String deviceId = android.provider.Settings.Secure.getString(getContentResolver(),
                android.provider.Settings.Secure.ANDROID_ID);
        java.util.Map<String, Object> update = new java.util.HashMap<>();
        update.put("currentDeviceId", deviceId);
        com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid)
                .set(update, com.google.firebase.firestore.SetOptions.merge());

        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && documentSnapshot.contains("name")
                            && documentSnapshot.contains("phone") && documentSnapshot.contains("age")) {
                        // Profile exists, now check Medical Info
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                .collection("users").document(uid)
                                .collection("medical_info").document("details")
                                .get()
                                .addOnSuccessListener(medSnap -> {
                                    getSharedPreferences("AppPrefs", MODE_PRIVATE)
                                            .edit()
                                            .putBoolean("ProfileCompleted", true)
                                            .apply();
                                    startActivity(new Intent(SignupActivity.this, HomeActivity.class));
                                    finishAffinity();
                                })
                                .addOnFailureListener(e -> {
                                    startActivity(new Intent(SignupActivity.this, HomeActivity.class));
                                    finishAffinity();
                                });
                    } else {
                        // Profile incomplete
                        Intent intent = new Intent(SignupActivity.this, ProfileActivity.class);
                        intent.putExtra("ONBOARDING", true);
                        startActivity(intent);
                        finishAffinity();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(SignupActivity.this, "Error checking profile: " + e.getMessage(), Toast.LENGTH_SHORT)
                            .show();
                    startActivity(new Intent(SignupActivity.this, HomeActivity.class));
                    finishAffinity();
                });
    }
}
