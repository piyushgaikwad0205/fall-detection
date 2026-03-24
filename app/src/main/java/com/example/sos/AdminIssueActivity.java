package com.example.sos;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class AdminIssueActivity extends AppCompatActivity implements AdminIssueAdapter.OnIssueActionClickListener {
    private RecyclerView recyclerIssues;
    private AdminIssueAdapter adapter;
    private List<SafetyIssue> issueList = new ArrayList<>();
    private FirebaseFirestore db;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_issue);

        db = FirebaseFirestore.getInstance();
        recyclerIssues = findViewById(R.id.recyclerAdminIssues);
        progress = findViewById(R.id.progressIssues);

        recyclerIssues.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminIssueAdapter(this, issueList, this);
        recyclerIssues.setAdapter(adapter);

        fetchReportedIssues();
    }

    private void fetchReportedIssues() {
        progress.setVisibility(View.VISIBLE);
        db.collection("reported_issues")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    progress.setVisibility(View.GONE);
                    if (error != null) {
                        Toast.makeText(this, "Error fetching issues: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (value != null) {
                        issueList.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            SafetyIssue issue = doc.toObject(SafetyIssue.class);
                            if (issue != null) {
                                issue.setId(doc.getId());
                                issueList.add(issue);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }

    @Override
    public void onAccept(SafetyIssue issue) {
        updateStatus(issue, "Approved");
    }

    @Override
    public void onDecline(SafetyIssue issue) {
        updateStatus(issue, "Rejected");
    }

    private void updateStatus(SafetyIssue issue, String status) {
        db.collection("reported_issues").document(issue.getId())
                .update("status", status)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Issue " + status, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
