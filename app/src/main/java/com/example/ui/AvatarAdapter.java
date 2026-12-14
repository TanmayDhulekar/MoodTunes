package com.example.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;

import java.util.List;

/**
 * RecyclerView Adapter for the 6-avatar selection carousel in Stage 3 Onboarding & Profile.
 */
public class AvatarAdapter extends RecyclerView.Adapter<AvatarAdapter.AvatarViewHolder> {

    public interface OnAvatarSelectedListener {
        void onAvatarSelected(int avatarResId, int position);
    }

    private final List<Integer> avatarResIds;
    private int selectedPosition = 0;
    private final OnAvatarSelectedListener listener;

    public AvatarAdapter(List<Integer> avatarResIds, int initialSelectedResId, OnAvatarSelectedListener listener) {
        this.avatarResIds = avatarResIds;
        this.listener = listener;
        for (int i = 0; i < avatarResIds.size(); i++) {
            if (avatarResIds.get(i) == initialSelectedResId) {
                this.selectedPosition = i;
                break;
            }
        }
    }

    public int getSelectedAvatarResId() {
        if (selectedPosition >= 0 && selectedPosition < avatarResIds.size()) {
            return avatarResIds.get(selectedPosition);
        }
        return R.drawable.avatar_1;
    }

    @NonNull
    @Override
    public AvatarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_avatar_picker, parent, false);
        return new AvatarViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AvatarViewHolder holder, int position) {
        int resId = avatarResIds.get(position);
        holder.ivAvatarIcon.setImageResource(resId);

        boolean isSelected = (position == selectedPosition);
        holder.rootItem.setBackgroundResource(isSelected ? R.drawable.bg_avatar_selected : R.drawable.bg_avatar_unselected);
        holder.ivAvatarCheck.setVisibility(isSelected ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            int prevPos = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            if (selectedPosition != RecyclerView.NO_POSITION) {
                notifyItemChanged(prevPos);
                notifyItemChanged(selectedPosition);
                if (listener != null) {
                    listener.onAvatarSelected(avatarResIds.get(selectedPosition), selectedPosition);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return avatarResIds != null ? avatarResIds.size() : 0;
    }

    static class AvatarViewHolder extends RecyclerView.ViewHolder {
        final FrameLayout rootItem;
        final ImageView ivAvatarIcon;
        final ImageView ivAvatarCheck;

        AvatarViewHolder(@NonNull View itemView) {
            super(itemView);
            rootItem = itemView.findViewById(R.id.root_avatar_item);
            ivAvatarIcon = itemView.findViewById(R.id.iv_avatar_icon);
            ivAvatarCheck = itemView.findViewById(R.id.iv_avatar_check);
        }
    }
}
