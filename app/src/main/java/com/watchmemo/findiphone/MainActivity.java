package com.watchmemo.findiphone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "find_iphone_prefs";
    private static final String KEY_BARK_BASE = "bark_base_url";
    private static final String DEFAULT_SERVER = "https://api.day.app";

    private TextView statusText;
    private TextView ringBtn;
    private TextView modeBtn;
    private TextView tipText;

    private boolean loudMode = true; // true = Critical Alert 30s alarm, false = gentle single chime
    private boolean sending = false;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        handleConfigIntent(getIntent());
        updateModeUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleConfigIntent(intent);
        updateModeUi();
    }

    /**
     * Supports configuring Bark Key / URL via ADB without recompiling:
     *   adb shell am start -n com.watchmemo.findiphone/.MainActivity --es bark_key YOUR_KEY
     * or custom self-hosted Bark server:
     *   adb shell am start -n com.watchmemo.findiphone/.MainActivity --es bark_url https://your-server.com/YOUR_KEY
     */
    private void handleConfigIntent(Intent intent) {
        if (intent == null) return;
        String urlExtra = intent.getStringExtra("bark_url");
        String keyExtra = intent.getStringExtra("bark_key");
        String resolved = null;
        if (urlExtra != null && !urlExtra.trim().isEmpty()) {
            resolved = trimTrailingSlash(urlExtra.trim());
        } else if (keyExtra != null && !keyExtra.trim().isEmpty()) {
            resolved = DEFAULT_SERVER + "/" + trimSlashes(keyExtra.trim());
        }
        if (resolved != null) {
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_BARK_BASE, resolved)
                    .apply();
            statusText.setText("Bark Key 已保存!");
            statusText.setTextColor(Color.parseColor("#34D399"));
            tipText.setText("点击橙色按钮测试响铃");
        }
    }

    private String getBarkBaseUrl() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saved = prefs.getString(KEY_BARK_BASE, null);
        if (saved != null && !saved.isEmpty()) {
            return trimTrailingSlash(saved);
        }
        String buildTime = BuildConfigLocal.BARK_BASE_URL;
        if (buildTime != null && !buildTime.isEmpty() && !buildTime.contains("YOUR_BARK_KEY")) {
            return trimTrailingSlash(buildTime);
        }
        return null;
    }

    private static String trimTrailingSlash(String s) {
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    private static String trimSlashes(String s) {
        while (s.startsWith("/")) s = s.substring(1);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(dp(24), dp(22), dp(24), dp(20));

        statusText = new TextView(this);
        statusText.setText("点击呼叫你的 iPhone");
        statusText.setTextColor(Color.parseColor("#D1D5DB"));
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        stLp.bottomMargin = dp(10);
        root.addView(statusText, stLp);

        ringBtn = new TextView(this);
        ringBtn.setText("找 iPhone");
        ringBtn.setGravity(Gravity.CENTER);
        ringBtn.setTextColor(Color.WHITE);
        ringBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        ringBtn.setTypeface(Typeface.DEFAULT_BOLD);
        ringBtn.setOnClickListener(v -> triggerRing());
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(dp(96), dp(96));
        btnLp.bottomMargin = dp(12);
        root.addView(ringBtn, btnLp);

        modeBtn = new TextView(this);
        modeBtn.setGravity(Gravity.CENTER);
        modeBtn.setTextColor(Color.WHITE);
        modeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        modeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        modeBtn.setOnClickListener(v -> {
            loudMode = !loudMode;
            updateModeUi();
        });
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(dp(128), dp(32));
        root.addView(modeBtn, mLp);

        tipText = new TextView(this);
        tipText.setText("Wi-Fi / eSIM 均可触发");
        tipText.setTextColor(Color.parseColor("#6B7280"));
        tipText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tipText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        tLp.topMargin = dp(6);
        root.addView(tipText, tLp);

        setContentView(root);
    }

    private void updateModeUi() {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        if (sending) {
            circle.setColor(Color.parseColor("#B45309"));
            circle.setStroke(dp(3), Color.parseColor("#FCD34D"));
            ringBtn.setText("呼叫中...");
        } else if (loudMode) {
            circle.setColor(Color.parseColor("#EA580C"));
            circle.setStroke(dp(3), Color.parseColor("#FDBA74"));
            ringBtn.setText("找 iPhone");
        } else {
            circle.setColor(Color.parseColor("#2563EB"));
            circle.setStroke(dp(3), Color.parseColor("#93C5FD"));
            ringBtn.setText("响一声");
        }
        ringBtn.setBackground(circle);

        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.parseColor("#1F2937"));
        pill.setCornerRadius(dp(16));
        pill.setStroke(dp(1), Color.parseColor("#374151"));
        modeBtn.setBackground(pill);
        modeBtn.setText(loudMode ? "强响30s · 穿透静音" : "轻响一声 · 不穿透");
    }

    private void triggerRing() {
        if (sending) return;
        final String barkBase = getBarkBaseUrl();
        if (barkBase == null) {
            statusText.setText("请先配置 Bark Key");
            statusText.setTextColor(Color.parseColor("#F87171"));
            tipText.setText("请按 README 用 ADB 注入 Key");
            return;
        }

        sending = true;
        statusText.setText("正在发送响铃信号...");
        statusText.setTextColor(Color.parseColor("#FBBF24"));
        updateModeUi();

        final boolean isLoud = loudMode;
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String title = URLEncoder.encode("找 iPhone", "UTF-8").replace("+", "%20");
                String body = URLEncoder.encode("OPPO 手表正在呼叫你", "UTF-8").replace("+", "%20");
                String query = isLoud
                        ? "call=1&level=critical&volume=10&sound=alarm"
                        : "level=timeSensitive&sound=minuet";
                String fullUrl = barkBase + "/" + title + "/" + body + "?" + query;

                conn = (HttpURLConnection) new URL(fullUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                int code = conn.getResponseCode();
                InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
                String resp = "";
                if (is != null) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                        String line = br.readLine();
                        if (line != null) resp = line;
                    }
                }
                final boolean ok = (code >= 200 && code < 300);
                final String msg = ok ? "已触发 iPhone 响铃!" : ("失败 HTTP " + code);
                final String detail = ok ? (isLoud ? "手机按电源键即可停响" : "已发送轻响提示") : resp;

                mainHandler.post(() -> {
                    sending = false;
                    statusText.setText(msg);
                    statusText.setTextColor(Color.parseColor(ok ? "#34D399" : "#F87171"));
                    tipText.setText(detail);
                    updateModeUi();
                    if (ok) vibrateShort();
                });
            } catch (Exception e) {
                final String err = e.getClass().getSimpleName();
                mainHandler.post(() -> {
                    sending = false;
                    statusText.setText("发送失败，请检查手表网络");
                    statusText.setTextColor(Color.parseColor("#F87171"));
                    tipText.setText(err);
                    updateModeUi();
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void vibrateShort() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                v.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE));
            }
        } catch (Exception ignored) {
        }
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
