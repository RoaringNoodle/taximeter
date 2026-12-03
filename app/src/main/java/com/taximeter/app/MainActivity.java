package com.taximeter.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.List;

/** The meter itself is a web page (assets/meter.html); this hosts it and gives it GPS that works in the background. */
public class MainActivity extends Activity {
    private static final int REQ_LOCATION = 1;
    private WebView web;
    private SharedPreferences prefs;
    private volatile boolean denied;
    private int insetTop, insetBottom;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("meter", MODE_PRIVATE);
        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0B0C);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; } // stay on the meter
            @Override public void onPageFinished(WebView v, String url) { sendInsets(); }
        });
        web.setOnApplyWindowInsetsListener((v, in) -> {
            insetTop = in.getSystemWindowInsetTop();
            insetBottom = in.getSystemWindowInsetBottom();
            sendInsets();
            return in;
        });
        setContentView(web);
        web.loadUrl("file:///android_asset/meter.html");
    }

    private void sendInsets() {
        float d = getResources().getDisplayMetrics().density;
        web.evaluateJavascript("window.setInsets && setInsets(" + Math.round(insetTop / d) + "," + Math.round(insetBottom / d) + ")", null);
    }

    @Override public void onBackPressed() {
        web.evaluateJavascript("window.onBack && window.onBack()", v -> { if (!"true".equals(v)) finish(); });
    }

    @Override protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    private boolean hasLocation() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void startTracking() {
        if (hasLocation()) {
            denied = false;
            startForegroundService(new Intent(this, TrackService.class));
            return;
        }
        List<String> ask = new ArrayList<>();
        ask.add(Manifest.permission.ACCESS_FINE_LOCATION);
        ask.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if (Build.VERSION.SDK_INT >= 33) ask.add(Manifest.permission.POST_NOTIFICATIONS);
        requestPermissions(ask.toArray(new String[0]), REQ_LOCATION);
    }

    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code != REQ_LOCATION) return;
        if (hasLocation()) startTracking();
        else denied = true;
    }

    /** What the meter page can call. These run on a background thread, so UI work is posted to the main one. */
    final class Bridge {
        @JavascriptInterface public void addEvent(String json) { TripLog.get(MainActivity.this).add(json); }
        @JavascriptInterface public String events(int from) { return TripLog.get(MainActivity.this).since(from); }
        @JavascriptInterface public void clearEvents() { TripLog.get(MainActivity.this).clear(); }

        @JavascriptInterface public void tracking(boolean on) {
            runOnUiThread(() -> {
                if (on) startTracking();
                else stopService(new Intent(MainActivity.this, TrackService.class));
            });
        }

        @JavascriptInterface public String gpsStatus() {
            if (denied || !hasLocation()) return TrackService.running || denied ? "denied" : "off";
            if (!TrackService.running) return "off";
            if (TrackService.providerOff) return "bad";
            return System.currentTimeMillis() - TrackService.lastFix < 6000 ? "ok" : "search";
        }

        @JavascriptInterface public String getConfig() { return prefs.getString("cfg", "{}"); }
        @JavascriptInterface public void setConfig(String json) { prefs.edit().putString("cfg", json).apply(); }

        @JavascriptInterface public void keepScreenOn(boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
    }
}
