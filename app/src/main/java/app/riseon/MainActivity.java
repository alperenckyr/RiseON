package app.riseon;

import android.Manifest;
import android.app.Activity;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.WindowManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView wv;
    private Billing billing;
    private android.media.MediaPlayer prev;
    private SharedPreferences sp;

    public class Bridge {
        @JavascriptInterface public String alarmInfo() {
            try {
                android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
                android.app.AlarmManager.AlarmClockInfo ci = am.getNextAlarmClock();
                JSONObject o = new JSONObject();
                o.put("next", ci == null ? 0 : ci.getTriggerTime());
                o.put("last", sp.getString("lastring", ""));
                o.put("notif", Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
                return o.toString();
            } catch (Exception e) { return "{}"; }
        }
        @JavascriptInterface public void openFsiSettings() {
            try {
                Intent i = Build.VERSION.SDK_INT >= 34
                        ? new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName()))
                        : new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
            }
        }
        @JavascriptInterface public void requestBattery() {
            try {
                Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                openBatterySettings();
            }
        }
        @JavascriptInterface public void openBatterySettings() {
            try {
                Intent i = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
            }
        }
        @JavascriptInterface public void setSound(int i) { sp.edit().putInt("asound", Math.max(0, Math.min(4, i))).apply(); }
        @JavascriptInterface public void previewSound(final int i) {
            runOnUiThread(new Runnable() { public void run() {
                try {
                    if (prev != null) { prev.stop(); prev.release(); prev = null; }
                    int rid = getResources().getIdentifier("alarm" + (i + 1), "raw", getPackageName());
                    if (rid == 0) return;
                    prev = new android.media.MediaPlayer();
                    prev.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
                    android.content.res.AssetFileDescriptor fd = getResources().openRawResourceFd(rid);
                    prev.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
                    fd.close();
                    prev.prepare();
                    prev.start();
                    final android.media.MediaPlayer pp = prev;
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { public void run() {
                        try { if (prev == pp) { prev.stop(); prev.release(); prev = null; } } catch (Exception e) {}
                    } }, 3500);
                } catch (Exception e) {
                }
            } });
        }
        @JavascriptInterface public void stopRing() { RingService.stop(MainActivity.this); }
        @JavascriptInterface public boolean isRinging() { return RingService.ringing; }
        @JavascriptInterface public void buy(String plan) { if (billing != null) billing.buy(plan); }
        @JavascriptInterface public void prices() { if (billing != null) billing.prices(); }
        @JavascriptInterface public void restore() { if (billing != null) billing.restore(); }
        @JavascriptInterface public void ack(String t) { if (billing != null) billing.ack(t); }
        @JavascriptInterface
        public void configure(String json) {
            try {
                sp.edit().putString("cfg", json).apply();
                JSONObject o = new JSONObject(json);
                JSONObject soc = o.optJSONObject("soc");
                JSONObject water = o.optJSONObject("water");
                boolean on = (soc != null && soc.optBoolean("on", false)) || (water != null && water.optBoolean("on", false));
                Intent svc = new Intent(MainActivity.this, GuardService.class);
                if (on) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        startForegroundService(svc);
                    } else {
                        startService(svc);
                    }
                } else {
                    stopService(svc);
                }
            } catch (Exception e) {
                // ignore
            }
        }

        @JavascriptInterface
        public String status() {
            boolean usage = false;
            try {
                AppOpsManager aom = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
                int m = aom.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), getPackageName());
                usage = (m == AppOpsManager.MODE_ALLOWED);
            } catch (Exception e) {
                usage = false;
            }
            boolean overlay = true;
            if (Build.VERSION.SDK_INT >= 23) {
                overlay = Settings.canDrawOverlays(MainActivity.this);
            }
            boolean batt = true, fsi = true, notif = true;
            try {
                batt = ((android.os.PowerManager) getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
                if (Build.VERSION.SDK_INT >= 34) fsi = ((android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).canUseFullScreenIntent();
                if (Build.VERSION.SDK_INT >= 33) notif = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            } catch (Exception e) {
            }
            return "{\"native\":true,\"usage\":" + usage + ",\"overlay\":" + overlay + ",\"batt\":" + batt + ",\"fsi\":" + fsi + ",\"notif\":" + notif + ",\"locked\":" + sp.getBoolean("locked", false) + "}";
        }

        @JavascriptInterface
        public boolean isLocked() {
            return sp.getBoolean("locked", false);
        }

        @JavascriptInterface
        public void unlockSocial() {
            sp.edit().putBoolean("locked", false).putLong("used", 0).apply();
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    moveTaskToBack(true);
                }
            });
        }

        @JavascriptInterface
        public void openUsageSettings() {
            Intent i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }

        @JavascriptInterface
        public void openOverlaySettings() {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }

        @JavascriptInterface
        public void scheduleAlarm(String json) {
            sp.edit().putString("alarmcfg", json).apply();
            Alarms.reschedule(MainActivity.this);
        }

        @JavascriptInterface
        public void openBrowser(String url) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
            }
        }

        @JavascriptInterface
        public void requestNotif() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (Build.VERSION.SDK_INT >= 33) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
                    }
                }
            });
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("rise", Context.MODE_PRIVATE);
        getWindow().setStatusBarColor(Color.parseColor("#0B0C10"));
        getWindow().setNavigationBarColor(Color.parseColor("#0B0C10"));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.parseColor("#0B0C10")));
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION}, 1);
        }
        wv = new WebView(this);
        wv.setBackgroundColor(Color.parseColor("#0B0C10"));
        final android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0B0C10"));
        root.addView(wv, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        root.setOnApplyWindowInsetsListener(new android.view.View.OnApplyWindowInsetsListener() {
            @Override
            public android.view.WindowInsets onApplyWindowInsets(android.view.View v, android.view.WindowInsets in) {
                int l = in.getSystemWindowInsetLeft(), t = in.getSystemWindowInsetTop(), r = in.getSystemWindowInsetRight(), bt = in.getSystemWindowInsetBottom();
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets i2 = in.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                    l = i2.left; t = i2.top; r = i2.right; bt = i2.bottom;
                }
                v.setPadding(0, t, 0, bt);
                return in;
            }
        });
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        billing = new Billing(this, wv);
        wv.addJavascriptInterface(new Bridge(), "RiseonNative");
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (!r.isForMainFrame()) return false;
                if ("appassets.androidplatform.net".equals(u.getHost())) return false;
                String sc = u.getScheme();
                if ("https".equals(sc) || "mailto".equals(sc)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                checkLock();
                pageReady = true;
                runPending();
            }
        });
        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest req) {
                if (!"appassets.androidplatform.net".equals(req.getOrigin().getHost())) { req.deny(); return; }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        req.grant(req.getResources());
                    }
                });
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
                cb.invoke(origin, origin != null && origin.contains("appassets.androidplatform.net"), false);
            }
        });
        handleIntent(getIntent());
        wv.loadUrl("https://appassets.androidplatform.net/assets/index.html");
        Alarms.reschedule(this);
    }

    private boolean pageReady = false;
    private boolean pendingRing = false;
    private String pendingHash = null;

    private void handleIntent(Intent it) {
        if (it == null) return;
        if (it.getBooleanExtra("alarm", false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
            it.removeExtra("alarm");
            pendingRing = true;
        }
        Uri d = it.getData();
        if (d != null && "riseon".equals(d.getScheme()) && d.getFragment() != null) {
            pendingHash = d.getFragment();
            it.setData(null);
        }
        runPending();
    }

    private void runPending() {
        if (!pageReady || wv == null) return;
        if (pendingRing) {
            pendingRing = false;
            wv.evaluateJavascript("window.__alarmRing&&window.__alarmRing()", null);
        }
        if (pendingHash != null) {
            String h = pendingHash.replaceAll("[^A-Za-z0-9=&._~%+\\-]", "");
            pendingHash = null;
            wv.evaluateJavascript("window.__sbHash&&window.__sbHash('" + h + "')", null);
        }
    }

    private void checkLock() {
        if (wv != null) {
            wv.evaluateJavascript("window.__lockCheck&&window.__lockCheck()", null);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        checkLock();
        handleIntent(intent);
    }

    private void hideNav() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    c.hide(android.view.WindowInsets.Type.navigationBars());
                    c.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            }
        } catch (Throwable ignore) { }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideNav();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (wv != null) wv.evaluateJavascript("try{lmStop(1)}catch(e){}", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkLock();
    }

    @Override
    public void onBackPressed() {
        if (sp.getBoolean("locked", false)) {
            return;
        }
        if (wv != null && wv.canGoBack()) {
            wv.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
