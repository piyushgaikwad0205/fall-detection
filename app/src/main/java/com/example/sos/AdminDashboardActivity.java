package com.example.sos;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminDashboardActivity extends AppCompatActivity {

    private RecyclerView recyclerAdminUsers;
    private AdminUserAdapter adapter;
    private List<AdminUser> userList;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        MaterialButton btnAdminLogout = findViewById(R.id.btnAdminLogout);
        MaterialButton btnAdminIssues = findViewById(R.id.btnAdminIssues);

        btnAdminIssues.setOnClickListener(v -> {
            startActivity(new Intent(AdminDashboardActivity.this, AdminIssueActivity.class));
        });

        btnAdminLogout.setOnClickListener(v -> {
            mAuth.signOut();
            SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
            prefs.edit().putBoolean("IsAdmin", false).apply();
            Toast.makeText(this, "Admin Logged Out Successfully", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(AdminDashboardActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        userList = new ArrayList<>();
        recyclerAdminUsers = findViewById(R.id.recyclerAdminUsers);
        recyclerAdminUsers.setLayoutManager(new LinearLayoutManager(this));

        adapter = new AdminUserAdapter(this, userList, user -> {
            showUserProfessionalProfile(user);
        });
        recyclerAdminUsers.setAdapter(adapter);

        fetchUsersRealtime();
    }

    private void fetchUsersRealtime() {
        db.collection("users").addSnapshotListener((value, error) -> {
            if (error != null) {
                Log.e("AdminDashboard", "Listen failed.", error);
                Toast.makeText(this, "Failed to fetch users", Toast.LENGTH_SHORT).show();
                return;
            }

            if (value != null) {
                userList.clear();
                for (DocumentSnapshot doc : value.getDocuments()) {
                    AdminUser user = doc.toObject(AdminUser.class);
                    if (user != null) {
                        user.setId(doc.getId());
                        if (doc.getString("status") == null) {
                            user.setStatus("Active");
                        }
                        userList.add(user);
                    }
                }
                adapter.notifyDataSetChanged();
            }
        });
    }

    private void showUserProfessionalProfile(AdminUser user) {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_admin_user_profile, null);

        TextView tvName = view.findViewById(R.id.tvDialogName);
        TextView tvStatus = view.findViewById(R.id.tvDialogStatus);
        TextView tvEmail = view.findViewById(R.id.tvDialogEmail);
        TextView tvPhone = view.findViewById(R.id.tvDialogPhone);
        TextView tvAgeGender = view.findViewById(R.id.tvDialogAgeGender);

        MaterialButton btnActivity = view.findViewById(R.id.btnDialogActivity);
        MaterialButton btnLocation = view.findViewById(R.id.btnDialogLocation);
        MaterialButton btnSuspend = view.findViewById(R.id.btnDialogSuspend);
        MaterialButton btnRemove = view.findViewById(R.id.btnDialogRemove);
        MaterialButton btnClose = view.findViewById(R.id.btnDialogClose);

        tvName.setText(user.getName());
        String status = user.getStatus();
        tvStatus.setText(status);
        if ("Suspended".equalsIgnoreCase(status) || "Blocked".equalsIgnoreCase(status)) {
            tvStatus.setTextColor(Color.RED);
            btnSuspend.setText("Un-Suspend User");
        } else {
            tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
            btnSuspend.setText("Suspend User");
        }

        tvEmail.setText("Email: " + user.getEmail());
        tvPhone.setText("Phone: " + user.getPhone());
        tvAgeGender.setText("Age: " + user.getAge() + "  |  Gender: " + user.getGender());

        btnActivity.setOnClickListener(v -> {
            Toast.makeText(this, "Checking Activity for " + user.getName(), Toast.LENGTH_SHORT).show();
            // TODO: Navigate to Safety Logs
        });

        btnLocation.setOnClickListener(v -> {
            Toast.makeText(this, "Fetching Location for " + user.getName(), Toast.LENGTH_SHORT).show();
            // TODO: Fetch from Firebase realtime location
        });

        btnSuspend.setOnClickListener(v -> {
            toggleUserStatus(user, bottomSheetDialog);
        });

        btnRemove.setOnClickListener(v -> {
            confirmRemoveUser(user, bottomSheetDialog);
        });

        btnClose.setOnClickListener(v -> {
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.setContentView(view);
        bottomSheetDialog.show();
    }

    private void toggleUserStatus(AdminUser user, BottomSheetDialog dialog) {
        String newStatus = "Suspended".equalsIgnoreCase(user.getStatus()) ? "Active" : "Suspended";

        db.collection("users").document(user.getId())
                .update("status", newStatus)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "User " + user.getName() + " " + newStatus, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to update status", Toast.LENGTH_SHORT).show();
                });
    }

    private void confirmRemoveUser(AdminUser user, BottomSheetDialog parentDialog) {
        new AlertDialog.Builder(this)
                .setTitle("Remove User")
                .setMessage("Are you sure you want to permanently delete " + user.getName() + "'s account data?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("users").document(user.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "User removed from DB successfully", Toast.LENGTH_SHORT).show();
                                parentDialog.dismiss();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(this, "Failed to remove user", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
