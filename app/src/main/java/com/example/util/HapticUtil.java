package com.example.util;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.view.HapticFeedbackConstants;
import android.view.View;

import com.example.data.MoodRepository;

public final class HapticUtil {

    private HapticUtil() {}

    public static void performClick(View view) {
        if (view == null) return;
        try {
            if (!MoodRepository.getInstance(view.getContext()).getUserProfile().isHapticFeedbackEnabled()) {
                return;
            }
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        } catch (Exception ignored) {
        }
    }

    public static void performSuccessTick(View view) {
        if (view != null) {
            performSuccessTick(view.getContext());
        }
    }

    public static void performSuccessTick(Context context) {
        if (context == null) return;
        try {
            if (!MoodRepository.getInstance(context).getUserProfile().isHapticFeedbackEnabled()) {
                return;
            }
            Vibrator vibrator = getVibrator(context);
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK));
                } else {
                    vibrator.vibrate(20);
                }
            }
        } catch (Exception ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private static Vibrator getVibrator(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager vm = (VibratorManager) context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm != null ? vm.getDefaultVibrator() : null;
        }
        return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }
}
