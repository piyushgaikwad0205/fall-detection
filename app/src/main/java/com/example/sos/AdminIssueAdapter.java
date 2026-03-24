package com.example.sos;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.sos.SafetyIssue;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminIssueAdapter extends RecyclerView.Adapter<AdminIssueAdapter.IssueViewHolder> {
    private List<SafetyIssue> issueList;
    private Context context;
    private OnIssueActionClickListener listener;

    public interface OnIssueActionClickListener {
        void onAccept(SafetyIssue issue);

        void onDecline(SafetyIssue issue);
    }

    public AdminIssueAdapter(Context context, List<SafetyIssue> issueList, OnIssueActionClickListener listener) {
        this.context = context;
        this.issueList = issueList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IssueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_admin_issue, parent, false);
        return new IssueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IssueViewHolder holder, int position) {
        SafetyIssue issue = issueList.get(position);

        holder.tvTitle.setText(issue.getTitle());
        holder.tvDesc.setText(issue.getDescription());
        holder.tvSeverity.setText(issue.getSeverity());
        holder.tvStatus.setText(issue.getStatus().toUpperCase());

        String dateStr = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                .format(new Date(issue.getTimestamp()));
        holder.tvMeta.setText("By " + issue.getReportedBy() + " | " + dateStr);

        // Status coloring
        if ("Approved".equalsIgnoreCase(issue.getStatus())) {
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF50"));
            holder.btnAccept.setVisibility(View.GONE);
            holder.btnDecline.setVisibility(View.VISIBLE);
            holder.btnDecline.setText("Revoke");
        } else if ("Rejected".equalsIgnoreCase(issue.getStatus())) {
            holder.tvStatus.setTextColor(Color.RED);
            holder.btnAccept.setVisibility(View.VISIBLE);
            holder.btnDecline.setVisibility(View.GONE);
            holder.btnAccept.setText("Re-evaluate");
        } else {
            holder.tvStatus.setTextColor(Color.GRAY);
            holder.btnAccept.setVisibility(View.VISIBLE);
            holder.btnDecline.setVisibility(View.VISIBLE);
            holder.btnDecline.setText("Decline");
            holder.btnAccept.setText("Accept");
        }

        // Severity coloring
        if ("HIGH".equals(issue.getSeverity())) {
            holder.tvSeverity.setTextColor(Color.RED);
            holder.tvSeverity.setBackgroundColor(Color.parseColor("#FFEBEE"));
        } else {
            holder.tvSeverity.setTextColor(Color.parseColor("#E65100"));
            holder.tvSeverity.setBackgroundColor(Color.parseColor("#FFF3E0"));
        }

        holder.btnAccept.setOnClickListener(v -> listener.onAccept(issue));
        holder.btnDecline.setOnClickListener(v -> listener.onDecline(issue));

        if (issue.getCloudinaryUrl() != null && !issue.getCloudinaryUrl().isEmpty()) {
            holder.ivEvidence.setVisibility(View.VISIBLE);
            Glide.with(context)
                    .load(issue.getCloudinaryUrl())
                    .placeholder(android.R.drawable.progress_horizontal)
                    .error(android.R.drawable.stat_notify_error)
                    .into(holder.ivEvidence);
        } else {
            holder.ivEvidence.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return issueList.size();
    }

    public static class IssueViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDesc, tvSeverity, tvStatus, tvMeta;
        ShapeableImageView ivEvidence;
        MaterialButton btnAccept, btnDecline;

        public IssueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvAdminIssueTitle);
            tvDesc = itemView.findViewById(R.id.tvAdminIssueDesc);
            tvSeverity = itemView.findViewById(R.id.tvAdminIssueSeverity);
            tvStatus = itemView.findViewById(R.id.tvAdminIssueStatus);
            tvMeta = itemView.findViewById(R.id.tvAdminIssueMeta);
            ivEvidence = itemView.findViewById(R.id.ivAdminIssueEvidence);
            btnAccept = itemView.findViewById(R.id.btnAcceptIssue);
            btnDecline = itemView.findViewById(R.id.btnDeclineIssue);
        }
    }
}
