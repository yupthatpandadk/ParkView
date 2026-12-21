package dev.parkview.viewer;

import android.app.Activity;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.*;

public class Viewer extends Activity {
    private WebView web;
    private LinearLayout root;
    private View video;
    private WebChromeClient.CustomViewCallback callback;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private Button button(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextColor(0xff65e6ca);
        b.setBackgroundColor(Color.TRANSPARENT);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff102335);
        root.setFitsSystemWindows(true);
        root.setGravity(Gravity.CENTER);
        setContentView(root);
        TextView title = new TextView(this);
        title.setGravity(Gravity.CENTER);
        title.setTextSize(26);
        title.setTextColor(Color.WHITE);
        title.setText("ParkView");
        root.addView(title);
        TextView note = new TextView(this);
        note.setGravity(Gravity.CENTER);
        note.setText("Watch only while parked.\nThis app cannot detect vehicle motion.");
        note.setTextSize(17);
        note.setPadding(0,dp(14),0,dp(14));
        root.addView(note);
        root.addView(button("I’m parked · Open YouTube", this::open));
    }

    private void open() {
        root.removeAllViews();
        LinearLayout bar = new LinearLayout(this);
        bar.addView(button("Back", this::onBackPressed));
        bar.addView(button("Home", this::home));
        bar.addView(button("Reload", () -> web.reload()));
        bar.addView(button("Exit", this::finish));
        root.addView(bar, -1, dp(52));
        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(-1,0,1));
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                return !"https".equals(uri.getScheme()) || host == null ||
                    !(host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be"));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (video != null) { cb.onCustomViewHidden(); return; }
                video = view;
                callback = cb;
                root.setVisibility(View.GONE);
                addContentView(view, new ViewGroup.LayoutParams(-1,-1));
            }
            @Override public void onHideCustomView() { closeVideo(); }
        });
        home();
    }

    private void home() { web.loadUrl("https://m.youtube.com/"); }
    private void closeVideo() {
        if (video == null) return;
        ((ViewGroup)video.getParent()).removeView(video);
        video = null;
        root.setVisibility(View.VISIBLE);
        callback.onCustomViewHidden();
        callback = null;
    }
    @Override public void onBackPressed() {
        if (video != null) closeVideo();
        else if (web != null && web.canGoBack()) web.goBack();
        else finish();
    }
    @Override protected void onPause() {
        if (web != null) {
            web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(v=>v.pause())", null);
            web.onPause();
        }
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }
    @Override protected void onDestroy() {
        closeVideo();
        if (web != null) {
            root.removeView(web);
            web.destroy();
        }
        super.onDestroy();
    }
}
