package dev.parkview.viewer;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.app.AlertDialog;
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
        b.setTextColor(Color.WHITE);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(4),0,dp(4),0);
        b.setTextSize(15);
        b.setBackgroundResource(android.R.drawable.list_selector_background);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff101115);
        if (android.os.Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets edges = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(edges.left,edges.top,edges.right,edges.bottom);
                return insets;
            });
        }
        root.setFitsSystemWindows(true);
        root.setGravity(Gravity.CENTER);
        setContentView(root);
        ScrollView scroll = new ScrollView(this);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(16),dp(16),dp(16),dp(16));
        scroll.addView(panel);
        root.addView(scroll,-1,-2);
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        panel.addView(logo,dp(76),dp(76));
        TextView title = new TextView(this);
        title.setTextSize(32);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setText("ParkView");
        panel.addView(title);
        TextView note = new TextView(this);
        note.setGravity(Gravity.CENTER);
        note.setText("Watch only while parked.\nParkView can’t detect vehicle motion.");
        note.setTextColor(0xffc7c9d2);
        note.setTextSize(16);
        note.setPadding(0,dp(10),0,dp(22));
        panel.addView(note);
        Button start = button("▶   I’m parked · Open YouTube", this::open);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xffc52037);
        pill.setCornerRadius(dp(28));
        start.setBackground(pill);
        panel.addView(start,dp(272),dp(56));
    }

    private void search() {
        EditText query = new EditText(this);
        query.setHint("Search YouTube");
        query.setSingleLine();
        AlertDialog dialog = new AlertDialog.Builder(this).setView(query)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Search", (d, which) -> {
                String term = query.getText().toString().trim();
                if (!term.isEmpty()) web.loadUrl("https://m.youtube.com/results?search_query=" + Uri.encode(term));
            }).create();
        query.setOnEditorActionListener((v, action, event) -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
        dialog.show();
        query.requestFocus();
    }

    private void togglePlayback() {
        web.evaluateJavascript("(function(){let v=document.querySelector('video');" +
            "if(!v)return false;if(v.paused)v.play();else v.pause();return true;})()",
            result -> {
                if (!"true".equals(result)) Toast.makeText(this,"Open a video first",Toast.LENGTH_SHORT).show();
            });
    }

    private void open() {
        root.removeAllViews();
        web = new WebView(this);
        web.setBackgroundColor(0xff101115);
        root.addView(web, new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(0xff191a20);
        Button play = button("▶ Ⅱ", this::togglePlayback);
        play.setContentDescription("Play or pause");
        play.setTextSize(19);
        play.setTextColor(0xffff6474);
        for (Button item : new Button[]{button("Back", this::onBackPressed),
                button("Home", this::home), play, button("Search", this::search),
                button("Exit", this::finish)}) {
            bar.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
        root.addView(bar,-1,dp(60));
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
