package com.example.util;

import android.content.Context;
import android.view.View;

public final class HapticHelper {

    private HapticHelper() {}

    public static void performClick(View view) {
        HapticUtil.performClick(view);
    }

    public static void performSuccess(Context context) {
        HapticUtil.performSuccessTick(context);
    }
}
