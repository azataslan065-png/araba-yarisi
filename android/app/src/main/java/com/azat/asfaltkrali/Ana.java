package com.azat.asfaltkrali;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/* Asfalt Kralı kabuğu (test ve kök aynı kabuk): oyun APK'nın içinden, sitenin adresiyle açılır; yarış için internet gerekmez
   (çevrim içi yarış hariç). Yatay, tam ekran, ekran kararmaz, iki parmakla yakınlaştırma kapalı.
   Test APK'sı test adresini kullanır, kaydı test kaydıdır (asfaltKrali_test_v1); kök APK'sının kaydına dokunmaz. */
public class Ana extends Activity {
    private static final String EV = "azataslan065-png.github.io", YOL = BuildConfig.YOL;   // test: /araba-yarisi/test/, kök: /araba-yarisi/ (bkz. build.gradle)
    private static final String ADRES = "https://" + EV + YOL + "index.html";
    private WebView w;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) getWindow().getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        w = new WebView(this);
        w.setBackgroundColor(Color.parseColor("#0e1118"));
        setContentView(w);
        tamEkran();
        WebSettings s = w.getSettings();
        Yakinlastirma.kur(w);
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setTextZoom(100);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setUserAgentString(s.getUserAgentString() + " AsfaltKraliApp/" + BuildConfig.VERSION_CODE);
        w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        w.setVerticalScrollBarEnabled(false);
        w.setHorizontalScrollBarEnabled(false);
        if (Build.VERSION.SDK_INT >= 26) w.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
        w.setWebViewClient(new WebViewClient() {
            @Override public void onPageCommitVisible(WebView v, String u) { super.onPageCommitVisible(v, u); Yakinlastirma.engelle(v); }
            @Override public void onPageFinished(WebView v, String u) { super.onPageFinished(v, u); Yakinlastirma.engelle(v); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (!r.isForMainFrame()) return false;
                Uri u = r.getUrl(); String p = u.getPath();
                if (EV.equals(u.getHost()) && p != null && p.startsWith(YOL)) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return ver(r); }
        });
        w.loadUrl(ADRES);
        Magaza.denetle(this);
    }

    private static String tur(String ad) {
        String a = ad.toLowerCase();
        if (a.endsWith(".html")) return "text/html";
        if (a.endsWith(".js")) return "text/javascript";
        if (a.endsWith(".json")) return "application/json";
        if (a.endsWith(".png")) return "image/png";
        if (a.endsWith(".jpg") || a.endsWith(".jpeg")) return "image/jpeg";
        if (a.endsWith(".webp")) return "image/webp";
        if (a.endsWith(".glb")) return "model/gltf-binary";
        if (a.endsWith(".bin")) return "application/octet-stream";
        if (a.endsWith(".mp3")) return "audio/mpeg";
        if (a.endsWith(".wav")) return "audio/wav";
        if (a.endsWith(".ogg")) return "audio/ogg";
        return null;
    }

    private WebResourceResponse ver(WebResourceRequest r) {
        try {
            Uri u = r.getUrl();
            if (!"GET".equalsIgnoreCase(r.getMethod()) || !EV.equals(u.getHost())) return null;
            String p = u.getPath();
            if (p == null || !p.startsWith(YOL)) return null;
            String ad = Uri.decode(p.substring(YOL.length()));
            if (ad.isEmpty()) ad = "index.html";
            if (ad.contains("..") || ad.startsWith("/")) return null;
            String t = tur(ad);
            if (t == null) return null;
            InputStream in = getAssets().open(ad);
            Map<String, String> hd = new HashMap<>();
            hd.put("Cache-Control", "no-store");
            hd.put("Access-Control-Allow-Origin", "*");
            boolean metin = t.startsWith("text/") || t.equals("application/json");
            return new WebResourceResponse(t, metin ? "utf-8" : null, 200, "OK", hd, in);
        } catch (Exception e) { return null; }
    }

    @SuppressWarnings("deprecation")
    private void tamEkran() {
        w.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) tamEkran(); }

    /* Geri tuşu: yarışta duraklatır, alt ekranlarda bir geri gider; ana menüdeyken uygulamadan çıkar. */
    @Override public void onBackPressed() {
        w.evaluateJavascript("(window.akGeri&&window.akGeri())?'1':'0'", v -> { if (v == null || !v.contains("1")) finish(); });
    }

    /* Uygulama arka plana geçince yarış duraklar ve ses kesilir. */
    @Override protected void onPause() { super.onPause(); w.evaluateJavascript("window.akArka&&window.akArka(1)", null); w.onPause(); }
    @Override protected void onResume() { super.onResume(); w.onResume(); w.evaluateJavascript("window.akArka&&window.akArka(0)", null); tamEkran(); Magaza.denetle(this); }
    @Override protected void onDestroy() { if (w != null) w.destroy(); super.onDestroy(); }
}
