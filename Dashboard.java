package dev.parkview.viewer;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import android.os.Bundle;

public class Dashboard extends Activity {
    static final String AA="com.google.android.projection.gearhead";
    private SharedPreferences prefs;
    private LinearLayout stack;
    private EditText input;
    private TextView connection, pending, update;
    private Button check;
    private boolean installed;
    private final java.util.ArrayDeque<String> events=new java.util.ArrayDeque<>();
    private void event(String name){
        if(events.size()==12)events.removeFirst();
        events.addLast(name);
    }
    private final int white=0xfff3f6f7, grey=0xffbec6cb, teal=0xff126f67;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color); bg.setCornerRadius(dp(radius)); return bg;
    }
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private TextView text(LinearLayout box,String value,int size,int color){
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0,dp(4),0,dp(5)); t.setLineSpacing(dp(2),1);
        if(size>=20)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        box.addView(t,-1,-2); return t;
    }
    private LinearLayout card(String heading){
        LinearLayout box=column(); box.setBackground(shape(0xff1d2025,22));
        box.setPadding(dp(18),dp(13),dp(18),dp(18));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(16); stack.addView(box,lp); text(box,heading,21,white); return box;
    }
    private Button button(LinearLayout box,String name,boolean primary,Runnable action){
        Button b=new Button(this); b.setText(name); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(white); b.setMinHeight(dp(54)); b.setMinimumWidth(0); b.setMinWidth(0);
        b.setPadding(dp(6),dp(8),dp(6),dp(8));
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x44ffffff),
            shape(primary?teal:0xff2c3036,15),null));
        b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(9); box.addView(b,lp); return b;
    }
    private TextView detail(LinearLayout box,String title,String subtitle){
        LinearLayout row=new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
        TextView dot=new TextView(this); dot.setText(title.equals("Android Auto")?"•":"✓"); dot.setTextColor(white);
        dot.setGravity(Gravity.CENTER); dot.setBackground(shape(teal,16)); row.addView(dot,dp(30),dp(30));
        LinearLayout words=column(); words.setPadding(dp(12),0,0,0);
        text(words,title,16,white); TextView sub=text(words,subtitle,14,grey);
        row.addView(words,-1,-2); box.addView(row,-1,-2); return sub;
    }
    private void choice(LinearLayout box,String title,String key,int fallback,String[] names,int[] values){
        text(box,title,16,white);
        LinearLayout row=new LinearLayout(this); box.addView(row,-1,-2);
        for(int i=0;i<values.length;i++){
            int n=values[i];
            Button b=button(row,names[i],false,()->{
                prefs.edit().putInt(key,n).apply();
                for(int j=0;j<values.length;j++) select(row.getChildAt(j),values[j]==n);
            });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1); lp.setMargins(dp(2),0,dp(2),dp(10));
            b.setLayoutParams(lp); select(b,n==prefs.getInt(key,fallback));
        }
    }
    private void select(View b,boolean on){b.setSelected(on);b.setBackground(shape(on?teal:0xff2c3036,14));}
    private Switch toggle(LinearLayout box,String title,String key){
        Switch sw=new Switch(this); sw.setText(title); sw.setTextColor(white); sw.setTextSize(16);
        sw.setChecked(prefs.getBoolean(key,false)); sw.setMinHeight(dp(56));
        sw.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean(key,on).apply());
        box.addView(sw,-1,-2);return sw;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(getPackageManager().hasSystemFeature("android.hardware.type.automotive") ||
            getWindowManager().getDefaultDisplay().getDisplayId()!=Display.DEFAULT_DISPLAY){
            startActivity(new Intent(this,Viewer.class)); finish(); return;
        }
        prefs=getSharedPreferences("Viewer",0);
        event("Dashboard started");
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll=new ScrollView(this); scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(0xff101216); scroll.setFillViewport(true);
        stack=column(); stack.setPadding(dp(16),dp(24),dp(16),dp(30)); stack.setFocusableInTouchMode(true);
        scroll.addView(stack); setContentView(scroll);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this); icon.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        header.addView(icon,dp(66),dp(66)); LinearLayout brand=column();
        brand.setPadding(dp(10),0,0,dp(16)); text(brand,"ParkView",30,white);
        text(brand,"Prepare your next video while parked.",15,grey);
        header.addView(brand,-1,-2);stack.addView(header);
        LinearLayout setup=card("Your setup");
        connection=detail(setup,"Android Auto","Checking connection…");
        detail(setup,"Driving lock","Always on · Video hides on motion or GPS loss");
        update=detail(setup,"App version","0.8 · Installed");
        button(setup,"Android Auto settings",true,this::autoSettings);
        LinearLayout send=card("Send to the car");
        input=new EditText(this);input.setHint("YouTube link or search");input.setSingleLine();
        input.setTextSize(16);input.setBackground(shape(0xff121519,12));input.setPadding(dp(12),0,dp(10),0);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2048)});
        send.addView(input,-1,dp(54));
        button(send,"Send to car",true,this::stage);
        button(send,"Pick a video on YouTube",false,()->external("https://www.youtube.com/"));
        pending=text(send,"",14,0xff75e1ce);
        text(send,"Use Share → ParkView in YouTube, then tap Send to car. Open the player on this device and confirm parking. Android Auto may hide video apps.",14,grey);
        button(send,"Clear pending request",false,()->{prefs.edit().remove("pending").apply();input.setText("");pending();});
        LinearLayout passenger=card("Passenger Watch");
        text(passenger,"Passenger phone or tablet",17,white);
        text(passenger,"Paste a YouTube video above. Share the link while parked, then let your passenger open it on their own device outside the driver’s view.",14,grey);
        button(passenger,"Share video with passenger",true,this::sharePassenger);
        text(passenger,"Built-in passenger screen",17,white);
        text(passenger,"Open ParkView directly on the passenger display. The vehicle must identify it as a passenger screen and allow video. The shared dashboard stays locked while moving.",14,grey);
        button(passenger,"How to set up a passenger screen",false,()->new AlertDialog.Builder(this)
            .setTitle("Passenger screen setup")
            .setMessage("1. Install ParkView on a compatible Android Automotive OS 13+ system.\n\n2. Open it from the dedicated passenger screen. Enable Passenger Watch there and confirm the screen is outside the driver’s view.\n\n3. Choose a video on that screen. Android Auto projection cannot turn a shared display into a passenger screen.")
            .setPositiveButton("Done",null).show());
        LinearLayout car=card("Car screen");
        detail(car,"Driving lock  ·  Always on","Hide video when the car moves");
        text(car,"Motion or unreliable GPS hides video. After five seconds of stationary readings, confirm you’re parked to show video again.",15,grey);
        choice(car,"When video locks","lockAction",0,new String[]{"Audio only","Pause"},new int[]{0,1});
        text(car,"Audio only lets playback continue if YouTube allows it. Pause requests that playback stop when video hides.",14,grey);
        text(car,"GPS cannot tell a traffic stop from parking. Never watch in traffic.",14,0xffffce82);
        toggle(car,"Start in full screen","full");
        choice(car,"Landscape control bar","side",0,new String[]{"Left","Right"},new int[]{0,1});
        choice(car,"Page text size","zoom",100,new String[]{"Small","Normal","Large","XL"},new int[]{90,100,115,130});
        choice(car,"Skip interval","skip",10,new String[]{"5 s","10 s","15 s","30 s"},new int[]{5,10,15,30});
        toggle(car,"Larger player controls","large");
        LinearLayout apps=card("Apps on this phone");
        text(apps,"These shortcuts open external apps or your browser. ParkView’s video lock only covers its own player.",14,grey);
        button(apps,"YouTube",false,()->external("https://www.youtube.com/"));
        button(apps,"Prime Video",false,()->external("https://www.primevideo.com/"));
        button(apps,"YouTube sign-in",false,()->external("https://www.youtube.com/signin"));
        Switch browserToggle=toggle(apps,"Show web browser shortcut","browser");
        Button browser=button(apps,"Open browser",false,()->external("https://www.google.com/"));
        browser.setVisibility(prefs.getBoolean("browser",false)?View.VISIBLE:View.GONE);
        browserToggle.setOnCheckedChangeListener((v,on)->{
            prefs.edit().putBoolean("browser",on).apply();browser.setVisibility(on?View.VISIBLE:View.GONE);
        });
        LinearLayout help=card("Help");
        text(help,"The preview uses the same parking checks as the player. A supported display is required for car playback.",14,grey);
        button(help,"Try the player on this phone",true,()->startActivity(new Intent(this,Viewer.class)));
        button(help,"Android Auto settings",false,this::autoSettings);
        button(help,"Share diagnostic summary",false,this::diagnostics);
        check=button(help,"Check for updates",false,this::checkVersion);
        button(help,"View project on GitHub",false,()->external("https://github.com/yupthatpandadk/ParkView"));
        receive(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);receive(i);}
    private void receive(Intent i){
        if(!Intent.ACTION_SEND.equals(i.getAction()) || input==null)return;
        String value=i.getStringExtra(Intent.EXTRA_TEXT);
        if(value!=null){event("Received shared text");input.setText(value);input.requestFocus();}
    }
    private void sharePassenger(){
        String link=Request.passengerVideo(input.getText().toString());
        if(link==null){
            input.setError("Paste a YouTube video link to share with a passenger");
            input.requestFocus();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Share this video?")
            .setMessage(link+"\n\nChoose the passenger’s device or messaging app on the next screen. This leaves your own player and queue unchanged.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Choose recipient",(d,w)->{
                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,link);
                if(!launch(Intent.createChooser(send,"Share with passenger")))message("No sharing app available");
            }).show();
    }

    private void stage(){
        String target=Request.target(input.getText().toString());
        if(target==null){input.setError("Enter a YouTube video link or a search");return;}
        event("Player request staged");prefs.edit().putString("pending",target).apply();pending();
    }
    private void pending(){
        pending.setText(prefs.contains("pending")?"Waiting for player · Replaces any earlier request":"No pending request");
    }
    private boolean launch(Intent i){
        try{startActivity(i);return true;}catch(ActivityNotFoundException|SecurityException e){return false;}
    }
    private void external(String url){if(!launch(new Intent(Intent.ACTION_VIEW,Uri.parse(url))))message("No compatible app found");}
    private void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void autoSettings(){
        if(!installed){external("https://play.google.com/store/apps/details?id="+AA);return;}
        if(!launch(new Intent("com.google.android.projection.gearhead.START_SETTINGS").setPackage(AA)) &&
            !launch(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+AA))))
            message("Search Android settings for Android Auto");
    }
    @Override protected void onResume(){
        super.onResume(); if(prefs==null)return;pending();
        try{getPackageManager().getApplicationInfo(AA,0);installed=true;}
        catch(android.content.pm.PackageManager.NameNotFoundException e){installed=false;}

        connection.setText(installed?"Installed · Connection unknown":"Not installed or unavailable");
        event(installed?"Auto package available":"Auto package unavailable");
        if(installed)new Thread(()->{
            String key="CarConnectionState";
            try(android.database.Cursor c=getContentResolver().query(Uri.parse("content://com.google.android.gms.car.api"),
                new String[]{key},null,null,null)){
                if(c!=null && c.moveToFirst()){
                    int type=c.getInt(c.getColumnIndexOrThrow(key));
                    runOnUiThread(()->connection.setText(type==2?"Connected · Projection":type==0?"Disconnected":"Connection unknown"));
                }
            }catch(RuntimeException unavailable){runOnUiThread(()->event("Connection query unavailable"));}
        }).start();
    }
    private void diagnostics(){
        String report="ParkView 0.8\nAndroid API "+android.os.Build.VERSION.SDK_INT+"\nAndroid Auto: "+connection.getText()+
            "\nPrecise location granted: "+(checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==0)+"\n\nSession log\n"+String.join("\n",events);
        new AlertDialog.Builder(this).setTitle("Review diagnostics").setMessage(report)
            .setNegativeButton("Cancel",null).setPositiveButton("Share",(d,w)->launch(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,report),"Share diagnostics"))).show();
    }
    private void checkVersion(){
        check.setEnabled(false);check.setText("Checking…");
        new Thread(()->{
            int remote=-1;
            try{
                java.net.URLConnection conn=new java.net.URL("https://raw.githubusercontent.com/yupthatpandadk/ParkView/main/version.txt").openConnection();
                conn.setConnectTimeout(6000);conn.setReadTimeout(6000);conn.setUseCaches(false);
                try(java.io.InputStream in=conn.getInputStream()){
                    byte[] data=new byte[16];int n=0,v;
                    while(n<data.length && (v=in.read())!=-1)data[n++]=(byte)v;
                    remote=Integer.parseInt(new String(data,0,n,"UTF-8").trim());
                }
            }catch(Exception unavailable){}
            final int latest=remote;
            runOnUiThread(()->{
                if(isDestroyed())return;
                check.setEnabled(true);check.setText("Check for updates");
                String result=latest<=0?"Couldn’t check GitHub":latest>8?"Update available on GitHub":"Up to date";
                event(result);update.setText("0.8 · "+result);message(result);
                if(latest>8)external("https://github.com/yupthatpandadk/ParkView");
            });
        }).start();
    }
}
