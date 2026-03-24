package com.example.sos;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class RespondersAdapter extends RecyclerView.Adapter<RespondersAdapter.ViewHolder> {

    private List<ResponderModel> respondersList;
    private OnChatClickListener chatClickListener;

    public interface OnChatClickListener {
        void onChatClick(ResponderModel responder);
    }

    public RespondersAdapter(List<ResponderModel> respondersList, OnChatClickListener listener) {
        this.respondersList = respondersList;
        this.chatClickListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_responder, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ResponderModel responder = respondersList.get(position);

        // Set name
        String name = responder.getUserName() != null ? responder.getUserName()
                : "User " + (responder.getUserId() != null && responder.getUserId().length() > 6
                        ? responder.getUserId().substring(0, 6)
                        : "Unknown");
        holder.tvName.setText(name);

        // Set info (Ip/Status/Distance)
        String info = "Status: " + (responder.getStatus() != null ? responder.getStatus() : "Active");
        if (responder.getDistance() > 0) {
            info += " • " + String.format("%.0fm", responder.getDistance());
        }
        holder.tvIp.setText(info);

        // Profile icon tint based on status
        if ("coming".equals(responder.getStatus())) {
            holder.ivProfile.setColorFilter(holder.itemView.getContext().getColor(R.color.colorWarning));
        } else if ("arrived".equals(responder.getStatus())) {
            holder.ivProfile.setColorFilter(holder.itemView.getContext().getColor(R.color.colorSuccess));
        }
    }

    @Override
    public int getItemCount() {
        return respondersList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName;
        TextView tvIp;
        android.widget.ImageView ivProfile;

        ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvIp = itemView.findViewById(R.id.tvIp);
            ivProfile = itemView.findViewById(R.id.ivProfile);
        }
    }
}
