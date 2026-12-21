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

public class Viewer extends Activity implements android.location.LocationListener {
    private final Motion motion = new Motion();
    private android.location.LocationManager gps;
    private Runnable disconnect;
    private java.util.concurrent.Callable<Boolean> passengerCheck;
    private boolean passenger, watching, active;
    private Button start;
    private TextView note, title;
    private View gate, bar, audioControl;
    private AlertDialog searchDialog;

    // Keep optional car classes out of the phone's class loader.
    private static class Automotive {
        static void connect(Viewer v) {
            android.car.Car car = android.car.Car.createCar(v);
            if (car == null) return;
            v.disconnect = car::disconnect;
            android.car.CarOccupantZoneManager zones = (android.car.CarOccupantZoneManager)
                car.getCarManager(android.car.Car.CAR_OCCUPANT_ZONE_SERVICE);
            android.car.drivingstate.CarUxRestrictionsManager ux =
                (android.car.drivingstate.CarUxRestrictionsManager)
                car.getCarManager(android.car.Car.CAR_UX_RESTRICTION_SERVICE);
            v.passengerCheck = () -> {
                Display screen = v.getDisplay();
                if (screen == null || screen.getDisplayId() == Display.DEFAULT_DISPLAY ||
                    ux.getCurrentCarUxRestrictions().isRequiresDistractionOptimization()) return false;
                boolean match = false;
                for (android.car.CarOccupantZoneManager.OccupantZoneInfo z : zones.getAllOccupantZones()) {
                    Display main = zones.getDisplayForOccupant(z, android.car.CarOccupantZoneManager.DISPLAY_TYPE_MAIN);
                    if (main == null || main.getDisplayId() != screen.getDisplayId()) continue;
                    if (z.occupantType != android.car.CarOccupantZoneManager.OCCUPANT_TYPE_FRONT_PASSENGER &&
                        z.occupantType != android.car.CarOccupantZoneManager.OCCUPANT_TYPE_REAR_PASSENGER) return false;
                    match = true;
                }
                return match;
            };
        }
    }

    private boolean verifiedPassenger() {
        try { return passengerCheck != null && passengerCheck.call(); }
        catch (Exception | LinkageError unavailable) { return false; }
    }

    private boolean precise() {
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == 0;
    }

    private void monitor() {
        if (!active || gps == null || !precise() || passenger) return;
        try { gps.requestLocationUpdates("gps", 1000, 0, this); }
        catch (RuntimeException unavailable) { motion.reset(); }
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code,names,results);
        monitor();
        refresh();
    }
    @Override public void onLocationChanged(android.location.Location fix) {
        motion.sample(fix.getElapsedRealtimeNanos()/1000000,
            fix.hasSpeed() && !fix.isFromMockProvider() ? fix.getSpeed() : -1, fix.getAccuracy());
        refresh();
    }
    @Override public void onProviderDisabled(String provider) { motion.reset(); refresh(); }
    @Override public void onProviderEnabled(String provider) {}
    @Override public void onStatusChanged(String provider,int status,Bundle extras) {}

    private final Runnable tick = new Runnable() {
        public void run() {
            if (!active) return;
            refresh();
            root.postDelayed(this, 500);
        }
    };

    private boolean parked() {
        return active && precise() && motion.stationary(android.os.SystemClock.elapsedRealtime());
    }

    private void refresh() {
        boolean next = active && verifiedPassenger();
        if (next != passenger) {
            passenger = next;
            motion.reset();
            if (passenger && gps != null) gps.removeUpdates(this);
            else monitor();
            lock();
        }
        if (!passenger && !parked()) lock();
        if (watching) return;
        boolean ask = !passenger && !precise();
        title.setText(web == null ? "ParkView" : "Audio only");
        note.setText(passenger ? "Dedicated passenger display detected" :
            ask ? "Allow precise location while using ParkView.\nGPS speed is checked on this device." :
            parked() ? "Stationary · Confirm you’re safely parked" :
            "Video locked · Park and wait for GPS.\nKeep precise location enabled.");
        start.setText(passenger ? "▶   Passenger video" : ask ? "Enable precise GPS" :
            parked() ? "▶   I’m parked · Show video" : "Waiting for stationary GPS");
        start.setEnabled(passenger || ask || parked());
        start.setAlpha(start.isEnabled() ? 1f : .55f);
    }

    private void lock() {
        if (!watching) return;
        watching = false;
        if (searchDialog != null) searchDialog.dismiss();
        closeVideo();
        web.setVisibility(View.GONE);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        bar.setVisibility(View.GONE);
        gate.setVisibility(View.VISIBLE);
    }

    private void enter() {
        refresh();
        if (!active) return;
        if (!passenger && !precise()) {
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }
        if (!passenger && !parked()) return;
        watching = true;
        gate.setVisibility(View.GONE);
        if (web == null) open();
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        web.setVisibility(View.VISIBLE);
        bar.setVisibility(View.VISIBLE);
    }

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
        gate = scroll;
        root.addView(scroll,-1,-2);
        gps = getSystemService(android.location.LocationManager.class);
        if (android.os.Build.VERSION.SDK_INT >= 33 && getPackageManager().hasSystemFeature("android.hardware.type.automotive")) {
            try { Automotive.connect(this); } catch (RuntimeException | LinkageError unavailable) {}
        }
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        panel.addView(logo,dp(76),dp(76));
        title = new TextView(this);
        title.setTextSize(32);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setText("ParkView");
        panel.addView(title);
        note = new TextView(this);
        note.setGravity(Gravity.CENTER);

        note.setTextColor(0xffc7c9d2);
        note.setTextSize(16);
        note.setPadding(0,dp(10),0,dp(22));
        panel.addView(note);
        start = button("Checking display", this::enter);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xffc52037);
        pill.setCornerRadius(dp(28));
        start.setBackground(pill);
        panel.addView(start,dp(272),dp(56));
        LinearLayout actions = new LinearLayout(this);
        actions.addView(button("Play / Pause", () -> { if (web != null) togglePlayback(); }),dp(132),dp(52));
        actions.addView(button("Exit", this::finish),dp(96),dp(52));
        panel.addView(actions);
        actions.getChildAt(0).setVisibility(View.GONE);
        audioControl = actions.getChildAt(0);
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
        searchDialog = dialog;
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
        audioControl.setVisibility(View.VISIBLE);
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
        this.bar = bar;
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
                if (!watching || video != null) { cb.onCustomViewHidden(); return; }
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
        else if (watching && web != null && web.canGoBack()) web.goBack();
        else finish();
    }
    @Override protected void onPause() {
        active = false;
        root.removeCallbacks(tick);
        if (gps != null) gps.removeUpdates(this);
        motion.reset();
        lock();
        refresh();
        if (web != null) {
            web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(v=>v.pause())", null);
            web.onPause();
        }
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        active = true;
        tick.run();
        monitor();
        if (web != null) web.onResume();
    }
    @Override protected void onDestroy() {
        closeVideo();
        if (web != null) {
            root.removeView(web);
            web.destroy();
        }
        if (disconnect != null) disconnect.run();
        super.onDestroy();
    }
}
