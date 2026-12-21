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
    private Switch passengerMode;
    private AlertDialog confirmation;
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
        if (automotive || !active || gps == null || !precise() || passenger) return;
        try { gps.requestLocationUpdates("gps", 1000, 0, this); }
        catch (RuntimeException unavailable) { motion.reset(); }
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code,names,results);
        denied = !precise();
        monitor();
        refresh();
    }
    @Override public void onLocationChanged(android.location.Location fix) {
        if (!active || automotive) return;
        long time = fix.getElapsedRealtimeNanos()/1000000;
        long age = android.os.SystemClock.elapsedRealtime()-time;
        if (age < 0 || age > 2000 || (fix.hasSpeedAccuracy() && !(fix.getSpeedAccuracyMetersPerSecond() <= 1))) {
            motion.reset();
            refresh();
            return;
        }
        motion.sample(time,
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
        return !automotive && active && precise() && motion.stationary(android.os.SystemClock.elapsedRealtime());
    }

    private void refresh() {
        boolean next = active && verifiedPassenger();
        if (next != passenger) {
            if (confirmation != null) confirmation.dismiss();
            passengerMode.setVisibility(next ? View.VISIBLE : View.GONE);
            passenger = next;
            motion.reset();
            if (passenger && gps != null) gps.removeUpdates(this);
            else monitor();
            lock();
        }
        if (!passenger && !parked()) lock();
        if (watching) { consumeRequest(); return; }
        boolean ask = !automotive && !precise();
        boolean ready = passenger && passengerMode.isChecked() || parked();
        long now = android.os.SystemClock.elapsedRealtime();
        status.setText(passenger && !ready ? "PASSENGER WATCH OFF" : ready ? (passenger ? "PASSENGER DISPLAY" : "GPS  •  STATIONARY") :
            automotive ? "DISPLAY RESTRICTED" : ask ? "LOCATION REQUIRED" :
            motion.moving(now) ? "DRIVING LOCK  •  MOTION" : motion.checking(now) ? "CHECKING SPEED" : "GPS UNAVAILABLE");
        status.setTextColor(ready ? 0xff70ead0 : 0xffffce82);
        title.setText(web == null ? "ParkView" : pauseOnLock() ? "Video hidden" : "Audio only");
        note.setText(passenger ? "Verified passenger screen · Keep outside the driver’s view" :
            automotive ? "A verified passenger screen is required.":
            ask ? "Allow precise location while using ParkView.\nGPS speed is checked on this device." :
            parked() ? "Stationary · Confirm you’re safely parked" :
            motion.moving(now) ? "Motion detected. Video stays hidden until parked." :
            motion.checking(now) ? "Checking for five seconds of stationary GPS readings." :
            "Video locked · Park and wait for GPS.\nKeep precise location enabled.");
        start.setText(passenger ? "▶   Passenger Watch" : automotive ? "Video unavailable" : ask ? (denied ? "Location settings" : "Enable precise GPS") :
            parked() ? "▶   I’m parked · Show video" : "Waiting for stationary GPS");
        start.setEnabled(ready || ask);
        start.setAlpha(start.isEnabled() ? 1f : .55f);
    }

    private boolean pauseOnLock() {
        return getSharedPreferences("Viewer",0).getInt("lockAction",0)==1;
    }

    private void lock() {
        if (!watching) return;
        watching = false;
        immersive(false);
        closeSettings();
        if (searchDialog != null) searchDialog.dismiss();
        closeVideo();
        player.setVisibility(View.GONE);
        web.setVisibility(View.GONE);
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        bar.setVisibility(View.GONE);
        gate.setVisibility(View.VISIBLE);
        if (active && pauseOnLock())
            web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(v=>v.pause())", null);
    }

    private void enter() {
        refresh();
        if (!active) return;
        if (automotive) {
            if (!passenger || !passengerMode.isChecked()) return;
            confirmation = new AlertDialog.Builder(this).setTitle("Passenger Watch")
                .setMessage("Confirm you are a passenger and the driver cannot see this screen. Video will hide if the vehicle restricts this display.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("I’m a passenger",(d,w)->{
                    refresh();
                    if(active && passenger && passengerMode.isChecked() && verifiedPassenger()) showPlayer();
                }).show();
            return;
        }
        if (!passenger && !precise()) {
            if (denied) {
                startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:"+getPackageName())));
                return;
            }
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }
        if (!passenger && !parked()) return;
        showPlayer();
    }

    private void showPlayer() {
        watching = true;
        gate.setVisibility(View.GONE);
        if (web == null) open();
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        player.setVisibility(View.VISIBLE);
        web.setVisibility(View.VISIBLE);
        bar.setVisibility(View.VISIBLE);
        consumeRequest();
        if(getSharedPreferences("Viewer",0).getBoolean("full",false)) immersive(true);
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
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x44ffffff),surface(0xff242b3a,14),null));
        b.setFilterTouchesWhenObscured(true);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        saved.restore(getSharedPreferences("Viewer",0).getString("saved",""));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff21283b,0xff0c1019,0xff100e15}));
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
        automotive = getPackageManager().hasSystemFeature("android.hardware.type.automotive");
        if (android.os.Build.VERSION.SDK_INT >= 33 && automotive) {
            try { Automotive.connect(this); } catch (RuntimeException | LinkageError unavailable) {}
        }
        ImageView logo = new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        LinearLayout brand = row();
        brand.addView(logo,dp(48),dp(48));
        title = new TextView(this);
        title.setTextSize(32);
        title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setText("ParkView");
        title.setPadding(dp(10),0,0,0);
        brand.addView(title);
        panel.addView(brand);
        status = new TextView(this);
        status.setLetterSpacing(.12f);
        status.setTextSize(12);
        status.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        status.setGravity(Gravity.CENTER);
        status.setBackground(surface(0xff242b3a,18));
        status.setPadding(dp(16),dp(8),dp(16),dp(8));
        LinearLayout.LayoutParams badge = new LinearLayout.LayoutParams(-2,-2);
        badge.setMargins(0,dp(16),0,dp(6));
        panel.addView(status,badge);
        note = new TextView(this);
        note.setGravity(Gravity.CENTER);

        note.setTextColor(0xffc7c9d2);
        note.setTextSize(16);
        note.setPadding(0,dp(10),0,dp(22));
        panel.addView(note);
        passengerMode = new Switch(this);
        passengerMode.setText("Passenger Watch");
        passengerMode.setTextColor(Color.WHITE);
        passengerMode.setChecked(getSharedPreferences("Viewer",0).getBoolean("passengerMode",false));
        passengerMode.setVisibility(View.GONE);
        passengerMode.setOnCheckedChangeListener((v,on)->{
            getSharedPreferences("Viewer",0).edit().putBoolean("passengerMode",on).apply();
            if (!on) lock();
            refresh();
        });
        panel.addView(passengerMode,dp(272),dp(56));
        start = button("Checking display", this::enter);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0xff126f67);
        pill.setCornerRadius(dp(28));
        start.setBackground(pill);
        panel.addView(start,dp(272),dp(56));
        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(0,dp(12),0,0);
        actions.addView(button("Play / Pause", () -> { if (web != null) togglePlayback(); }),dp(132),dp(52));
        actions.addView(button("Exit", this::finish),dp(96),dp(52));
        panel.addView(actions);
        actions.getChildAt(0).setVisibility(View.GONE);
        audioControl = actions.getChildAt(0);
    }

    private final Library saved = new Library(), queue = new Library();
    private TextView status;
    private boolean automotive, denied;

    private void toast(String message) {
        Toast.makeText(this,message,Toast.LENGTH_SHORT).show();
    }

    private void store() {
        getSharedPreferences("Viewer",0).edit().putString("saved",saved.encode()).apply();
    }

    private void addCurrent(Library list) {
        String address = web.getUrl();
        if (address == null) return;
        Uri uri = Uri.parse(address);
        String id = null;
        if (uri.isHierarchical() && "/watch".equals(uri.getPath())) id = uri.getQueryParameter("v");
        else if (uri.getPathSegments().size() == 2 && "shorts".equals(uri.getPathSegments().get(0)))
            id = uri.getLastPathSegment();
        if (!Library.valid(id)) { toast("Open a YouTube video first"); return; }
        list.add(id,web.getTitle());
        if (list == saved) store();
        toast(list == saved ? "Saved on this device" : "Added to queue");
    }

    private void showMenu(String heading, String[] choices, java.util.function.IntConsumer action) {
        if (!watching) return;
        searchDialog = new AlertDialog.Builder(this).setTitle(heading)
            .setItems(choices,(d,i)-> { refresh(); if (watching) action.accept(i); })
            .setNegativeButton("Close",null).show();
    }

    private void library(Library list) {
        String[] ids = list.items.keySet().toArray(new String[0]);
        if (ids.length == 0) { toast(list==saved ? "No saved videos" : "Your queue is empty"); return; }
        showMenu(list == saved ? "Saved videos" : "Up next",
            list.items.values().toArray(new String[0]), i -> {
                String id = ids[i];
                showMenu(list.items.get(id),new String[]{"Play now","Remove"},choice -> {
                    if (choice == 0) web.loadUrl("https://m.youtube.com/watch?v="+id);
                    if (choice == 1 || list == queue) list.items.remove(id);
                    if (list == saved) store();
                });
            });
    }

    private void control(String code) {
        if (!watching) return;
        web.evaluateJavascript("(()=>{const v=document.querySelector('video');if(!v)return false;try{"+
            code+";return true}catch(e){return false}})()",r->{
                if (!"true".equals(r)) toast("Control unavailable for this video");
            });
    }

    private LinearLayout settingsPage;

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(dp(8),dp(16),dp(8),dp(8));
        return view;
    }

    private void options(LinearLayout body, String heading, String key, int fallback,
                         int[] values, String suffix) {
        body.addView(label(heading,17,Color.WHITE));
        LinearLayout group = row();
        int current = getSharedPreferences("Viewer",0).getInt(key,fallback);
        for (int value : values) {
            Button choice = button(value+suffix,()->{
                getSharedPreferences("Viewer",0).edit().putInt(key,value).apply();
                for (int i=0;i<group.getChildCount();i++)
                    highlight(group.getChildAt(i),values[i]==value);
                if (key.equals("zoom")) web.getSettings().setTextZoom(value);
            });
            highlight(choice,value==current);
            cell(group,choice);
        }
        body.addView(group,-1,-2);
    }

    private void highlight(View item, boolean selected) {
        item.setSelected(selected);
        item.setBackground(surface(selected ? 0xff126f67 : 0xff242b3a,14));
    }

    private void settings() {
        if (!watching || settingsPage != null) return;
        player.setVisibility(View.GONE);
        web.setVisibility(View.GONE);
        bar.setVisibility(View.GONE);
        settingsPage = new LinearLayout(this);
        settingsPage.setOrientation(LinearLayout.VERTICAL);
        LinearLayout header = row();
        header.addView(label("Settings",24,Color.WHITE),new LinearLayout.LayoutParams(0,-2,1));
        header.addView(button("Done",this::closeSettings),dp(90),dp(48));
        settingsPage.addView(header,-1,-2);
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = new LinearLayout(this);
        body.setPadding(dp(12),0,dp(12),dp(24));
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        settingsPage.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(settingsPage,-1,-1);
        body.addView(label("PLAYER  /  Saved automatically",13,0xff85dfd1));
        options(body,"Skip forward and back","skip",10,new int[]{5,10,15,30}," s");
        options(body,"Website text size","zoom",100,new int[]{90,100,115,130},"%");
        Switch large = new Switch(this);
        large.setText("Larger player controls");
        large.setTextSize(17);
        large.setPadding(dp(8),dp(8),dp(8),dp(8));
        large.setChecked(getSharedPreferences("Viewer",0).getBoolean("large",false));
        large.setOnCheckedChangeListener((v,on)->getSharedPreferences("Viewer",0).edit().putBoolean("large",on).apply());
        body.addView(large,-1,dp(64));
        body.addView(label("SAFETY  /  Always on",13,0xff85dfd1));
        body.addView(label(passenger ? "Verified passenger display. Video locks if access changes." :
            "Stationary GPS confirmed. Video locks on motion or signal loss. Stay parked.",16,Color.WHITE));
        body.addView(label("PRIVACY",13,0xff85dfd1));
        body.addView(label("Saved titles and IDs stay on this device. Clearing them also empties the queue. Website data is separate.",15,0xffc7c9d2));
        body.addView(button("Clear saved videos and queue",this::clearLibrary),-1,dp(56));
        body.addView(label("ParkView  ·  0.8",13,0xffc7c9d2));
    }

    private void clearLibrary() {
        showMenu("Remove all saved videos and queued items?",new String[]{"Remove all"},k->{
            saved.items.clear(); queue.items.clear(); store(); toast("Library cleared");
        });
    }

    private void closeSettings() {
        if (settingsPage == null) return;
        root.removeView(settingsPage);
        settingsPage = null;
        if (!watching) return;
        refresh();
        if (!watching) return;
        player.removeView(bar);
        dock();
        player.setVisibility(View.VISIBLE);
        web.setVisibility(View.VISIBLE);
    }

    private void tools() {
        showMenu("Player tools",new String[]{"Save video","Saved videos  ·  "+saved.items.size(),
            "Add to queue","Up next  ·  "+queue.items.size(),"Playback speed","Reload page",
            "Hide video","Settings","Exit ParkView"},i->{
            switch(i) {
                case 0: addCurrent(saved); break;
                case 1: library(saved); break;
                case 2: addCurrent(queue); break;
                case 3: library(queue); break;
                case 4:
                    String[] rates={"0.5","0.75","1","1.25","1.5","1.75","2"};
                    showMenu("Playback speed",rates,k->control("v.playbackRate="+rates[k]));
                    break;
                case 5: web.reload(); break;
                case 6: lock(); refresh(); break;
                case 7: settings(); break;
                case 8: finish(); break;
            }
        });
    }

    private GradientDrawable surface(int color,int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(6),dp(3),dp(6),dp(3));
        return row;
    }

    private void cell(LinearLayout row,Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,dp(48),1);
        lp.setMargins(dp(2),0,dp(2),0);
        row.addView(b,lp);
    }

    private LinearLayout player;
    private void immersive(boolean enabled) {
        getWindow().getDecorView().setSystemUiVisibility(enabled ?
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY : View.SYSTEM_UI_FLAG_VISIBLE);
    }
    private void consumeRequest() {
        String target=getSharedPreferences("Viewer",0).getString("pending",null);
        if (!watching || target==null || settingsPage!=null || video!=null) return;
        getSharedPreferences("Viewer",0).edit().remove("pending").apply();
        web.loadUrl(target);
    }

    private void dock() {
        int skip = getSharedPreferences("Viewer",0).getInt("skip",10);
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.VERTICAL);
        dock.setBackgroundColor(0xff11151e);
        LinearLayout nav = row();
        cell(nav,button("Back",this::onBackPressed));
        cell(nav,button("Home",this::home));
        cell(nav,button("Search",this::search));
        cell(nav,button("Tools",this::tools));
        LinearLayout transport = getResources().getConfiguration().screenWidthDp>=600 ? nav : row();
        cell(transport,button("−"+skip+" s",()->control("v.currentTime=Math.max(0,v.currentTime-"+skip+")")));
        Button play = button("▶  Ⅱ",this::togglePlayback);
        play.setContentDescription("Play or pause");
        play.setBackground(surface(0xff126f67,24));
        cell(transport,play);
        cell(transport,button("+"+skip+" s",()->control("v.currentTime+="+skip)));
        cell(transport,button("Hide",()->{ lock(); refresh(); }));
        if (getSharedPreferences("Viewer",0).getBoolean("large",false)) {
            for (LinearLayout strip : new LinearLayout[]{nav,transport}) {
                for (int i=0;i<strip.getChildCount();i++) {
                    Button item = (Button)strip.getChildAt(i);
                    item.setTextSize(18);
                    item.getLayoutParams().height=dp(64);
                }
            }
        }
        boolean wide = getResources().getConfiguration().orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        player.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        web.setLayoutParams(new LinearLayout.LayoutParams(wide?0:-1,wide?-1:0,1));
        if(wide) {
            ScrollView rail=new ScrollView(this);
            rail.setBackgroundColor(0xff11151e);
            rail.addView(dock);
            for(LinearLayout strip:new LinearLayout[]{nav,transport}) {
                while(strip.getChildCount()>0) {
                    View child=strip.getChildAt(0);
                    strip.removeViewAt(0);
                    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,child.getLayoutParams().height);
                    lp.setMargins(dp(4),dp(3),dp(4),dp(3));
                    dock.addView(child,lp);
                }
            }
            bar=rail;
            player.addView(rail,getSharedPreferences("Viewer",0).getInt("side",0)==0?0:1,
                new LinearLayout.LayoutParams(dp(getSharedPreferences("Viewer",0).getBoolean("large",false)?100:84),-1));
            return;
        }
        dock.addView(nav,-1,-2);
        if (transport!=nav) dock.addView(transport,-1,-2);
        bar = dock;
        player.addView(dock,-1,-2);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration config) {
        super.onConfigurationChanged(config);
        if (bar != null) {
            player.removeView(bar);
            dock();
            if (!watching || settingsPage != null) bar.setVisibility(View.GONE);
        }
        refresh();
    }

    private void search() {
        EditText query = new EditText(this);
        query.setHint("Search YouTube");
        query.setSingleLine();
        AlertDialog dialog = new AlertDialog.Builder(this).setView(query)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Search", (d, which) -> {
                String term = query.getText().toString().trim();
                if (watching && !term.isEmpty()) web.loadUrl("https://m.youtube.com/results?search_query=" + Uri.encode(term));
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
        player=new LinearLayout(this);
        root.addView(player,new LinearLayout.LayoutParams(-1,0,1));
        player.addView(web);
        dock();
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        WebSettings settings = web.getSettings();
        settings.setTextZoom(getSharedPreferences("Viewer",0).getInt("zoom",100));
        settings.setSafeBrowsingEnabled(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setGeolocationEnabled(false);
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                return !"https".equals(uri.getScheme()) || host == null || uri.getUserInfo()!=null ||
                    (uri.getPort()!=-1 && uri.getPort()!=443) ||
                    !(host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be"));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onShowCustomView(View view, CustomViewCallback cb) {
                if (!watching || settingsPage != null || video != null) { cb.onCustomViewHidden(); return; }
                video = view;
                callback = cb;
                root.setVisibility(View.GONE);
                addContentView(view, new ViewGroup.LayoutParams(-1,-1));
            }
            @Override public void onHideCustomView() { closeVideo(); }
        });
        if (!getSharedPreferences("Viewer",0).contains("pending")) home();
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
        if (settingsPage != null) { closeSettings(); return; }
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
            player.removeView(web);
            web.destroy();
        }
        if (disconnect != null) disconnect.run();
        super.onDestroy();
    }
}
