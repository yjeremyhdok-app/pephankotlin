package com.yjorimhdok.pephan;

import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.WebViewListener;
import java.util.Locale;

public class MainActivity extends BridgeActivity {
    private int lastSafeTop = 0;
    private int lastSafeRight = 0;
    private int lastSafeBottom = 0;
    private int lastSafeLeft = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(NativeTtsPlugin.class);
        registerPlugin(NativePrintPlugin.class);
        registerPlugin(NativeUtilsPlugin.class);
        super.onCreate(savedInstanceState);

        setupEdgeToEdge();

        if (getBridge() != null) {
            getBridge().addWebViewListener(new WebViewListener() {
                @Override
                public void onPageCommitVisible(WebView view, String url) {
                    super.onPageCommitVisible(view, url);
                    pushSafeAreaToWebView();
                }

                @Override
                public void onPageLoaded(WebView webView) {
                    super.onPageLoaded(webView);
                    pushSafeAreaToWebView();
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        applySystemBarAppearance();
        View decorView = getWindow().getDecorView();
        ViewCompat.requestApplyInsets(decorView);
    }

    @SuppressWarnings("deprecation")
    private void setupEdgeToEdge() {
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);

        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setStatusBarContrastEnforced(false);
            window.setNavigationBarContrastEnforced(false);
        }

        applySystemBarAppearance();

        View decorView = window.getDecorView();
        ViewCompat.setOnApplyWindowInsetsListener(decorView, (v, insets) -> {
            Insets sysInsets = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            boolean keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());

            // Keep WebView truly edge-to-edge on top, left, right, and bottom (behind gesture bar).
            // Only lift the bottom when the soft keyboard is actually open.
            v.setPadding(0, 0, 0, keyboardVisible ? imeInsets.bottom : 0);

            float density = getResources().getDisplayMetrics().density;
            if (density <= 0f) density = 1f;

            lastSafeTop = (int) Math.ceil(sysInsets.top / density);
            lastSafeRight = (int) Math.ceil(sysInsets.right / density);
            lastSafeBottom = keyboardVisible ? 0 : (int) Math.ceil(sysInsets.bottom / density);
            lastSafeLeft = (int) Math.ceil(sysInsets.left / density);

            pushSafeAreaToWebView();
            return insets;
        });

        ViewCompat.requestApplyInsets(decorView);
    }

    private void applySystemBarAppearance() {
        Window window = getWindow();
        View decorView = window.getDecorView();
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = nightMode == Configuration.UI_MODE_NIGHT_YES;

        decorView.setBackgroundColor(Color.parseColor(isDark ? "#0F1114" : "#ECEEF2"));

        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, decorView);
        controller.setAppearanceLightStatusBars(!isDark);
        controller.setAppearanceLightNavigationBars(!isDark);
    }

    private void pushSafeAreaToWebView() {
        if (getBridge() == null) return;
        getBridge().executeOnMainThread(() -> {
            if (getBridge() == null || getBridge().getWebView() == null) return;
            String js = String.format(
                Locale.US,
                "try{var s=document.documentElement.style;"
                    + "s.setProperty('--app-safe-top','%dpx');"
                    + "s.setProperty('--app-safe-right','%dpx');"
                    + "s.setProperty('--app-safe-bottom','%dpx');"
                    + "s.setProperty('--app-safe-left','%dpx');"
                    + "}catch(e){}",
                lastSafeTop,
                lastSafeRight,
                lastSafeBottom,
                lastSafeLeft
            );
            getBridge().getWebView().evaluateJavascript(js, null);
        });
    }
}
