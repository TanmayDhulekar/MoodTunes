package com.example.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.MoodCategory;
import com.example.model.Song;
import com.example.util.AlbumArtCache;

import java.util.ArrayList;
import java.util.List;

/**
 * Glassmorphic RecyclerView adapter for local Room Song rows.
 */
public class SongAdapter extends RecyclerView.Adapter<SongAdapter.SongViewHolder> {

    public interface SongInteractionListener {
        void onSongClicked(Song song, int position, List<Song> currentList);
        void onFavoriteClicked(Song song, int position);
        void onOptionsClicked(Song song, View anchorView, int position);
    }

    private final List<Song> songs = new ArrayList<>();
    private final SongInteractionListener listener;
    @Nullable
    private String activeSongUri;
    private boolean isPlaying;

    public SongAdapter(SongInteractionListener listener) {
        this.listener = listener;
    }

    public void setSongs(List<Song> newSongs) {
        songs.clear();
        if (newSongs != null) {
            songs.addAll(newSongs);
        }
        notifyDataSetChanged();
    }

    public List<Song> getSongs() {
        return new ArrayList<>(songs);
    }

    public void setPlaybackState(@Nullable String activeSongUri, boolean isPlaying) {
        this.activeSongUri = activeSongUri;
        this.isPlaying = isPlaying;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SongViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_song, parent, false);
        return new SongViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SongViewHolder holder, int position) {
        Song song = songs.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(song.getTitle());
        holder.tvArtist.setText(song.getArtist() + " • " + song.getFormattedDuration());
        holder.tvMoodBadge.setText(MoodCategory.getLabelForMood(song.getMood()));

        AlbumArtCache.loadInto(context, song, holder.imgCover);

        boolean isCurrent = activeSongUri != null && activeSongUri.equals(song.getContentUri());
        holder.tvTitle.setTextColor(isCurrent ? 0xFF2BE3C2 : 0xFFFFFFFF);
        holder.btnPlayIndicator.setImageResource(isCurrent && isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        holder.btnFavorite.setImageResource(song.isFavorite() ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSongClicked(song, holder.getAdapterPosition(), getSongs());
            }
        });
        holder.btnPlayIndicator.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSongClicked(song, holder.getAdapterPosition(), getSongs());
            }
        });
        holder.btnFavorite.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFavoriteClicked(song, holder.getAdapterPosition());
            }
        });
        holder.btnMore.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOptionsClicked(song, v, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return songs.size();
    }

    static class SongViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgCover;
        final TextView tvTitle;
        final TextView tvArtist;
        final TextView tvMoodBadge;
        final ImageView btnFavorite;
        final ImageView btnPlayIndicator;
        final ImageView btnMore;

        SongViewHolder(@NonNull View itemView) {
            super(itemView);
            imgCover = itemView.findViewById(R.id.img_song_cover);
            tvTitle = itemView.findViewById(R.id.tv_song_title);
            tvArtist = itemView.findViewById(R.id.tv_song_artist);
            tvMoodBadge = itemView.findViewById(R.id.tv_song_mood_badge);
            btnFavorite = itemView.findViewById(R.id.btn_song_favorite);
            btnPlayIndicator = itemView.findViewById(R.id.btn_song_play);
            btnMore = itemView.findViewById(R.id.btn_song_more);
        }
    }
}
