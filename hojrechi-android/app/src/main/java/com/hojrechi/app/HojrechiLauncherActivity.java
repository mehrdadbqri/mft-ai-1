package com.hojrechi.app;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.ImageView;

import androidx.browser.customtabs.TrustedWebUtils;
import androidx.browser.trusted.TrustedWebActivityDisplayMode;
import androidx.browser.trusted.splashscreens.SplashScreenVersion;
import com.google.androidbrowserhelper.trusted.LauncherActivity;
import com.google.androidbrowserhelper.trusted.TwaLauncher;
import com.google.androidbrowserhelper.trusted.TwaProviderPicker;

/**
 * Draw the branded bitmap on the very first Activity frame, then immediately
 * warm up Chrome. Android Browser Helper replaces this view with an identical
 * bitmap, transfers it into Chrome, and holds it until first web paint.
 *
 * Without the initial view, slow devices can show a black window for seconds
 * while Android Browser Helper is establishing its browser connection.
 * Both image views use FIT_CENTER so the hand-off never flashes cropped art.
 */
public final class HojrechiLauncherActivity extends LauncherActivity {
    private static final String TAG = "HojrechiSplash";
    private static final int BRAND_ORANGE = Color.rgb(249, 91, 0);
    private static final String CHROME_PACKAGE = "com.android.chrome";

    @Override
    protected boolean shouldLaunchImmediately() {
        // Set the matching bitmap before starting Chrome, on the SAME frame.
        // There is no timer: warm-up begins immediately after setContentView.
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // The base initializes the Chrome splash strategy but does not launch
        // until our first frame is ready.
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
        ImageView immediateSplash = new ImageView(this);
        immediateSplash.setBackgroundColor(BRAND_ORANGE);
        immediateSplash.setImageResource(R.drawable.twa_splash);
        immediateSplash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        immediateSplash.setContentDescription("حجره‌چی");
        setContentView(immediateSplash);
        Log.i(TAG, "Immediate branded splash visible");

        // Never wait 1.5 seconds here. The TWA page loads under the transferred
        // native splash; the website's companion overlay handles readiness.
        launchTwa();
        Log.i(TAG, "Chrome-managed branded splash enabled; browser warm-up started");
    }

    @Override
    @SuppressWarnings("removal")
    protected TwaLauncher createTwaLauncher() {
        // ABH normally prefers the user's default browser. Some TWA-capable
        // browsers (notably Samsung Internet) do NOT implement splash transfer.
        // They finish this native Activity before the page is painted, exposing
        // an empty browser window during a slow cold launch.
        TwaProviderPicker.Action selected =
            TwaProviderPicker.pickProvider(getPackageManager());
        boolean selectedTransfersSplash =
            selected.launchMode == TwaProviderPicker.LaunchMode.TRUSTED_WEB_ACTIVITY &&
            selected.provider != null &&
            TrustedWebUtils.areSplashScreensSupported(
                this, selected.provider, SplashScreenVersion.V1);

        if (selectedTransfersSplash) {
            Log.i(TAG, "Selected browser supports native splash transfer: " + selected.provider);
            return super.createTwaLauncher();
        }

        if (TrustedWebUtils.areSplashScreensSupported(
                this, CHROME_PACKAGE, SplashScreenVersion.V1)) {
            // Use the library's task-based session constructor so existing TWA
            // sessions keep their normal identity across launcher re-entries.
            Log.i(TAG, "Preferring Chrome with splash transfer over: " + selected.provider);
            return new TwaLauncher(this, CHROME_PACKAGE, getTaskId());
        }

        // A phone without Chrome must remain usable; ABH chooses its best
        // available browser rather than blocking all customers at startup.
        Log.w(TAG, "No available browser supports splash transfer; using default: "
            + selected.provider);
        return super.createTwaLauncher();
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
