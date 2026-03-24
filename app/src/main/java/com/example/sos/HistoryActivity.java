package com.example.sos;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;

public class HistoryActivity extends AppCompatActivity {

    RecyclerView recyclerHistory;
    HistoryAdapter adapter;
    DatabaseHelper db;
    LinearLayout emptyState;
    ImageView btnBack, btnClear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Set light theme
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().setStatusBarColor(android.graphics.Color.parseColor("#FF3333"));

        }

        btnBack = findViewById(R.id.btnBack);
        btnClear = findViewById(R.id.btnClear);
        recyclerHistory = findViewById(R.id.recyclerHistory);
        emptyState = findViewById(R.id.emptyState);

        btnBack.setOnClickListener(v -> onBackPressed());

        btnClear.setOnClickListener(v -> {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Clear History")
                    .setMessage("Are you sure you want to delete all SOS history?")
                    .setPositiveButton("Yes", (dialog, which) -> {
                        db.clearHistory();
                        loadHistory();
                        android.widget.Toast.makeText(this, "History Cleared", android.widget.Toast.LENGTH_SHORT)
                                .show();
                    })
                    .setNegativeButton("No", null)
                    .show();
        });

        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));

        db = new DatabaseHelper(this);
        loadHistory();
    }

    private void loadHistory() {
        ArrayList<HashMap<String, String>> list = db.fetchHistory();
        if (list.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            recyclerHistory.setVisibility(View.GONE);
            btnClear.setVisibility(View.GONE); // Hide clear button if empty
        } else {
            emptyState.setVisibility(View.GONE);
            recyclerHistory.setVisibility(View.VISIBLE);
            btnClear.setVisibility(View.VISIBLE); // Show clear button
            adapter = new HistoryAdapter(this, list);
            recyclerHistory.setAdapter(adapter);
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }
}
