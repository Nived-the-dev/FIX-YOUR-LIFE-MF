package com.fixyourlife.blocker;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Local status dashboard for Android's own Private DNS. No screen access or device administration. */
public final class MainActivity extends Activity {
    static final String DNS = "family-filter-dns.cleanbrowsing.org";
    private PowerView power;
    private TextView status, detail;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        public void run() { update(); handler.postDelayed(this, 2000); }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(24),dp(32),dp(24),dp(32));
        layout.setBackgroundColor(Color.BLACK);
        power = new PowerView();
        power.setContentDescription("Configure family DNS");
        power.setOnClickListener(v -> configure());
        layout.addView(power, new LinearLayout.LayoutParams(dp(150),dp(150)));
        status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        status.setTextSize(14);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(24);
        layout.addView(status,p);
        detail = new TextView(this);
        detail.setGravity(Gravity.CENTER);
        detail.setTextColor(0xffaaaaaa);
        detail.setTextSize(12);
        detail.setPadding(0,dp(12),0,0);
        layout.addView(detail,new LinearLayout.LayoutParams(-1,-2));
        setContentView(layout);
    }
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(refresh);handler.post(refresh);}
    @Override protected void onPause(){handler.removeCallbacks(refresh);super.onPause();}
    @Override protected void onDestroy(){handler.removeCallbacks(refresh);super.onDestroy();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int dnsStatus(){
        try {
            ConnectivityManager cm=getSystemService(ConnectivityManager.class);
            Network network=cm.getActiveNetwork();
            if(network==null)return 0;
            LinkProperties lp=cm.getLinkProperties(network);
            if(lp==null)return 0;
            return lp.isPrivateDnsActive() && DNS.equalsIgnoreCase(lp.getPrivateDnsServerName()) ? 2 : 1;
        } catch(RuntimeException e){return 0;}
    }
    private void update(){
        int state=dnsStatus();
        power.color=state==2?0xff43dc8b:state==0?0xffffb454:Color.WHITE;
        power.invalidate();
        status.setTextColor(power.color);
        status.setText(state==2?"FAMILY DNS CONNECTED":state==0?"DNS STATUS UNVERIFIED":"FAMILY DNS NOT VERIFIED");
        detail.setText(state==2?"Android reports the family resolver is active.":"Tap power to configure family DNS.\nNo screen access or administrator permissions.");
    }
    private void configure(){
        new AlertDialog.Builder(this).setTitle("Family DNS")
          .setMessage("Use Android's own encrypted Private DNS with the family filter below. It blocks many adult domains and supports SafeSearch. The DNS provider processes DNS requests. This dashboard does not enforce changes or inspect browsing.\n\n"+DNS)
          .setPositiveButton("Copy and open settings",(d,w)->{
              ClipboardManager clipboard=getSystemService(ClipboardManager.class);
              if(clipboard!=null)clipboard.setPrimaryClip(ClipData.newPlainText("Family DNS",DNS));
              openDns();
          }).setNegativeButton("Close",null).show();
    }
    private void openDns(){
        try {startActivity(new Intent("android.settings.PRIVATE_DNS_SETTINGS"));}
        catch(RuntimeException e){
            try {startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS));}
            catch(RuntimeException ex){Toast.makeText(this,"Search Android Settings for Private DNS.",Toast.LENGTH_LONG).show();}
        }
    }
    private final class PowerView extends View {
        int color=Color.WHITE;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        PowerView(){super(MainActivity.this);setClickable(true);setFocusable(true);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float s=Math.min(getWidth(),getHeight()),x=getWidth()/2f,y=getHeight()/2f,r=s*0.24f;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(0xff303030);paint.setStrokeWidth(s*0.009f);c.drawCircle(x,y,s*0.46f,paint);
            paint.setColor(color);paint.setStrokeWidth(s*0.032f);
            c.drawArc(x-r,y-r,x+r,y+r,-50,280,false,paint);
            c.drawLine(x,y-s*0.32f,x,y-s*0.035f,paint);
        }
    }
}
