package com.hojrechi.app;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.browser.trusted.TrustedWebActivityDisplayMode;
import com.google.androidbrowserhelper.trusted.LauncherActivity;

/**
 * Android Browser Helper owns the sole native splash. It shows the branded
 * bitmap in this Activity, transfers it to Chrome, and keeps it over the TWA
 * while the page begins rendering. Chrome warm-up must start immediately.
 * The matching website overlay holds the brand until page-load readiness.
 */
public final class HojrechiLauncherActivity extends LauncherActivity {
    private static final String TAG = "HojrechiSplash";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // super.onCreate starts browser warm-up at once; no artificial delay.
        super.onCreate(savedInstanceState);
        if (isFinishing()) return;

        WindowManager.LayoutParams attributes = getWindow().getAttributes();
        if (Build.VERSION.SDK_INT >= 30) {
            attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= 28) {
            attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        getWindow().setAttributes(attributes);

        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN |
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
        Log.i(TAG, "Chrome-managed branded splash enabled; browser warm-up started");
    }

    @Override
    protected ImageView.ScaleType getSplashImageScaleType() {
        // The old CENTER mode cropped the 1080x2400 drawable on some phones.
        return ImageView.ScaleType.FIT_CENTER;
    }

    @Override
    protected TrustedWebActivityDisplayMode getDisplayMode() {
        int cutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
        if (Build.VERSION.SDK_INT >= 30) {
            cutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= 28) {
            cutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        return new TrustedWebActivityDisplayMode.ImmersiveMode(true, cutoutMode);
    }
}
