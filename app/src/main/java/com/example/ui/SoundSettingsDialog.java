package com.example.ui;

import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

import com.example.R;
import com.example.music.MusicPlayer;
import com.example.util.HapticUtil;

/**
 * Bottom equalizer dialog controlling MusicPlayer's Android AudioFX Equalizer bands.
 */
public final class SoundSettingsDialog {

    private SoundSettingsDialog() {}

    public static void show(Context context, MusicPlayer musicPlayer) {
        if (context == null || musicPlayer == null) return;
        Dialog dialog = new Dialog(context, R.style.GlassBottomSheetDialog);
        dialog.setContentView(R.layout.sheet_sound_settings);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setGravity(Gravity.BOTTOM);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        SeekBar seekBass = dialog.findViewById(R.id.seek_bass);
        SeekBar seekMid = dialog.findViewById(R.id.seek_mid);
        SeekBar seekTreble = dialog.findViewById(R.id.seek_treble);
        TextView tvBassVal = dialog.findViewById(R.id.tv_bass_value);
        TextView tvMidVal = dialog.findViewById(R.id.tv_mid_value);
        TextView tvTrebleVal = dialog.findViewById(R.id.tv_treble_value);
        TextView btnReset = dialog.findViewById(R.id.btn_sound_reset);
        Button btnDone = dialog.findViewById(R.id.btn_sound_done);

        int initBass = musicPlayer.getBassLevel();
        int initMid = musicPlayer.getMidLevel();
        int initTreble = musicPlayer.getTrebleLevel();

        if (seekBass != null) {
            seekBass.setProgress(initBass);
            if (tvBassVal != null) tvBassVal.setText(initBass + "%");
            seekBass.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    musicPlayer.setBassLevel(progress);
                    if (tvBassVal != null) tvBassVal.setText(progress + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        }

        if (seekMid != null) {
            seekMid.setProgress(initMid);
            if (tvMidVal != null) tvMidVal.setText(initMid + "%");
            seekMid.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    musicPlayer.setMidLevel(progress);
                    if (tvMidVal != null) tvMidVal.setText(progress + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        }

        if (seekTreble != null) {
            seekTreble.setProgress(initTreble);
            if (tvTrebleVal != null) tvTrebleVal.setText(initTreble + "%");
            seekTreble.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    musicPlayer.setTrebleLevel(progress);
                    if (tvTrebleVal != null) tvTrebleVal.setText(progress + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        }

        if (btnReset != null) {
            btnReset.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                if (seekBass != null) seekBass.setProgress(50);
                if (seekMid != null) seekMid.setProgress(50);
                if (seekTreble != null) seekTreble.setProgress(50);
            });
        }

        if (btnDone != null) {
            btnDone.setOnClickListener(v -> {
                HapticUtil.performClick(v);
                dialog.dismiss();
            });
        }

        dialog.show();
    }
}
