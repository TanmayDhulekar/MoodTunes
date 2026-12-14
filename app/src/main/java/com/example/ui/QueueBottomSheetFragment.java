package com.example.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.Song;
import com.example.music.MusicPlayer;
import com.example.util.AlbumArtCache;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

/**
 * BottomSheetDialogFragment displaying the active MusicPlayer "Up Next" queue.
 */
public class QueueBottomSheetFragment extends BottomSheetDialogFragment implements MusicPlayer.PlaybackCallback {

    private RecyclerView queueRecyclerView;
    private TextView queueEmptyMessage;
    private MusicPlayer musicPlayer;
    private QueueAdapter adapter;

    @Override
    public int getTheme() {
        return R.style.GlassBottomSheetDialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_queue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        queueRecyclerView = view.findViewById(R.id.queueRecyclerView);
        queueEmptyMessage = view.findViewById(R.id.queueEmptyMessage);
        musicPlayer = MusicPlayer.getInstance(requireContext());

        adapter = new QueueAdapter();
        queueRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        queueRecyclerView.setAdapter(adapter);

        TextView closeButton = view.findViewById(R.id.queueCloseButton);
        if (closeButton != null) {
            closeButton.setOnClickListener(v -> dismissAllowingStateLoss());
        }

        refreshQueue();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog d = getDialog();
        if (d != null && d.getWindow() != null) {
            d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
        if (musicPlayer != null) {
            musicPlayer.addCallback(this);
        }
        refreshQueue();
    }

    @Override
    public void onStop() {
        if (musicPlayer != null) {
            musicPlayer.removeCallback(this);
        }
        super.onStop();
    }

    private void refreshQueue() {
        if (musicPlayer == null || adapter == null) return;
        List<Song> queue = musicPlayer.getQueue();
        adapter.updateQueue(queue, musicPlayer.getCurrentQueueIndex());
        if (queue.isEmpty()) {
            queueRecyclerView.setVisibility(View.GONE);
            queueEmptyMessage.setVisibility(View.VISIBLE);
        } else {
            queueRecyclerView.setVisibility(View.VISIBLE);
            queueEmptyMessage.setVisibility(View.GONE);
        }
    }

    @Override
    public void onTrackChanged(Song song) {
        if (isAdded()) {
            requireActivity().runOnUiThread(this::refreshQueue);
        }
    }

    @Override
    public void onPlaybackStateChanged(boolean isPlaying) {
    }

    @Override
    public void onProgressUpdate(long currentMs, long totalMs) {
    }

    @Override
    public void onQueueChanged(List<Song> queue, int currentIndex) {
        if (isAdded()) {
            requireActivity().runOnUiThread(this::refreshQueue);
        }
    }

    private class QueueAdapter extends RecyclerView.Adapter<QueueAdapter.QueueViewHolder> {
        private final List<Song> queueSongs = new ArrayList<>();
        private int activeIndex = -1;

        void updateQueue(List<Song> songs, int activeIndex) {
            queueSongs.clear();
            if (songs != null) queueSongs.addAll(songs);
            this.activeIndex = activeIndex;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public QueueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_queue_song, parent, false);
            return new QueueViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull QueueViewHolder holder, int position) {
            Song song = queueSongs.get(position);
            holder.title.setText(song.getTitle());
            holder.artist.setText(song.getArtist() + " • " + song.getFormattedDuration());
            AlbumArtCache.loadInto(holder.itemView.getContext(), song, holder.cover);

            boolean isCurrent = position == activeIndex;
            if (isCurrent) {
                holder.position.setText("NOW PLAYING");
                holder.position.setVisibility(View.VISIBLE);
                holder.title.setTextColor(0xFF2BE3C2);
            } else {
                holder.position.setVisibility(View.GONE);
                holder.title.setTextColor(0xFFFFFFFF);
            }

            holder.itemView.setOnClickListener(v -> {
                int pos = holder.getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    musicPlayer.skipToQueueIndex(pos);
                }
                dismissAllowingStateLoss();
            });
        }

        @Override
        public int getItemCount() {
            return queueSongs.size();
        }

        class QueueViewHolder extends RecyclerView.ViewHolder {
            final ImageView cover;
            final TextView title;
            final TextView artist;
            final TextView position;

            QueueViewHolder(@NonNull View itemView) {
                super(itemView);
                cover = itemView.findViewById(R.id.queueSongCover);
                title = itemView.findViewById(R.id.queueSongTitle);
                artist = itemView.findViewById(R.id.queueSongArtist);
                position = itemView.findViewById(R.id.queuePosition);
            }
        }
    }
}
