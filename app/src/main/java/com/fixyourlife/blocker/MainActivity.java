package com.fixyourlife.blocker;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.net.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.widget.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import android.util.Base64;

public class MainActivity extends Activity {
    static final String DNS = "family-filter-dns.cleanbrowsing.org";
    static final String PREF = "protection";
    private TextView status;
    private TextView help;
    private PowerView power;
    private ManagedDns managed;
    private UninstallProtection uninstallProtection;
    private boolean busy;
    private android.content.SharedPreferences prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        public void run() { update(); handler.postDelayed(this, 2000); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(PREF, MODE_PRIVATE);
        managed = new ManagedDns(this);
        uninstallProtection = new UninstallProtection(this);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(24),dp(32),dp(24),dp(32));
        layout.setBackgroundColor(Color.BLACK);
        power = new PowerView();
        power.setContentDescription("Configure or recover protection");
        power.setOnClickListener(v -> { if(busy)return; if (prefs.getBoolean("armed",false)) recover(); else setup(); });
        layout.addView(power,new LinearLayout.LayoutParams(dp(150),dp(150)));
        status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setTextSize(14);
        status.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=dp(24);
        layout.addView(status,sp);
        help = new TextView(this);
        help.setGravity(Gravity.CENTER);
        help.setTextSize(12);
        help.setTextColor(0xff999999);
        help.setPadding(dp(8),dp(12),dp(8),dp(16));
        layout.addView(help,new LinearLayout.LayoutParams(-1,-2));
        help.setOnClickListener(v -> { if(!busy) setup(); });
        setContentView(layout);
    }
    @Override protected void onResume(){ super.onResume(); handler.removeCallbacks(refresh); handler.post(refresh); }
    @Override protected void onPause(){ handler.removeCallbacks(refresh); super.onPause(); }
    private int dp(int n){ return Math.round(n*getResources().getDisplayMetrics().density); }
    private boolean dnsActive(){
        try {
            ConnectivityManager cm=getSystemService(ConnectivityManager.class);
            LinkProperties lp=cm.getLinkProperties(cm.getActiveNetwork());
            return lp!=null && lp.isPrivateDnsActive() && DNS.equalsIgnoreCase(lp.getPrivateDnsServerName());
        } catch(Exception e){ return false; }
    }
    private boolean serviceActive(){
        AccessibilityManager am=getSystemService(AccessibilityManager.class);
        for(AccessibilityServiceInfo i:am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)){
            if(i.getResolveInfo()!=null && getPackageName().equals(i.getResolveInfo().serviceInfo.packageName)
                    && ShortVideoService.class.getName().equals(i.getResolveInfo().serviceInfo.name)) return true;
        }
        return false;
    }
    private void update(){
        boolean armed=prefs.getBoolean("armed",false), dns=dnsActive(), svc=serviceActive();
        boolean requested=prefs.getBoolean("managed_requested",false);
        boolean managedOk=managed.configured();
        boolean adminActive=uninstallProtection.isActive();
        boolean adminRequested=prefs.getBoolean("admin_requested",false);
        boolean active=armed && dns && svc && (!requested || managedOk) && (!adminRequested || adminActive);
        power.color=active?0xff43dc8b:armed?0xffffb454:Color.WHITE;
        power.invalidate();
        status.setTextColor(power.color);
        status.setText(busy?"CHECKING POLICY":active?(managedOk?"MANAGED FILTERS CONNECTED":"FILTERS CONNECTED"):armed?"PROTECTION INCOMPLETE":"PROTECTION INACTIVE");
        help.setText(armed?("Family DNS: "+(dns?"connected":"not verified")+"   |   Short-video service: "+(svc?"enabled":"off")+"\nTap here for setup or repair"):"Tap power to configure");
        if(armed) {
            help.append("\n"+(managedOk?"Managed DNS policy verified":requested?"Managed policy not verified":"Personal mode — system controls available"));
            help.append("\n"+(adminActive?(uninstallProtection.isManaged()?"Managed administrator active":"Uninstall protection: administrator active"):"Uninstall protection: not active"));
        }
    }
    private void setup(){
        String[] choices={"1. Configure family DNS","2. Enable short-video filter","3. Activate / set trusted-adult PIN","4. Enable uninstall protection"};
        new AlertDialog.Builder(this).setTitle("Protection setup")
          .setMessage("Family DNS filters adult sites and enforces supported safe search. The short-video service reads interface structure only in selected apps and returns Back on recognized screens. Nothing is saved or uploaded by this app. Android settings and emergency functions remain accessible. Blocking is not guaranteed.")
          .setPositiveButton("Continue",(d,w)->new AlertDialog.Builder(this).setTitle("Setup steps")
              .setItems(choices,(x,i)->{ if(i==0) dnsSetup(); else if(i==1) accessibilitySetup(); else if(i==2) activate(); else offerUninstallProtection(); }).setNegativeButton("Close",null).show())
          .setNegativeButton("Cancel",null).show();
    }
    private void dnsSetup(){
        new AlertDialog.Builder(this).setTitle("Encrypted family DNS")
          .setMessage("In Android Network settings, select Private DNS provider hostname and enter:\n\n"+DNS+"\n\nAndroid strict Private DNS may interrupt connectivity when the provider is unavailable. You can recover from Android settings.")
          .setNeutralButton("Copy hostname",(d,w)->{ getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Family DNS",DNS)); openDns(); })
          .setPositiveButton("Open settings",(d,w)->openDns()).setNegativeButton("Cancel",null).show();
    }
    private void openDns(){ try{ startActivity(new Intent("android.settings.PRIVATE_DNS_SETTINGS")); } catch(Exception e){ startActivity(new Intent(Settings.ACTION_WIRELESS_SETTINGS)); } }
    private void accessibilitySetup(){
        new AlertDialog.Builder(this).setTitle("Short-video permission")
          .setMessage("Allow FIX YOUR LIFE MF to examine the visible interface of the listed social apps and perform Back when a short-video viewer is recognized. It does not capture screenshots, read other apps, collect messages, prevent uninstall, or block Settings. You may revoke this permission at any time.")
          .setPositiveButton("I agree",(d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))).setNegativeButton("Cancel",null).show();
    }
    private void activate(){
        if(prefs.getBoolean("armed",false)){ update(); return; }
        if((!dnsActive()&&!managed.available())||!serviceActive()){ new AlertDialog.Builder(this).setMessage("Complete and verify both Android setup steps first.").setPositiveButton("OK",null).show();return; }
        final EditText pin=pinField();
        new AlertDialog.Builder(this).setTitle("Trusted adult: choose recovery PIN")
          .setMessage("Use 6–12 digits. On personal phones this PIN controls only this app. On an already guardian-managed device you may separately authorize managed DNS.")
          .setView(pin).setPositiveButton("Activate",(d,w)->{
              String p=pin.getText().toString();
              if(!p.matches("[0-9]{6,12}")){ Toast.makeText(this,"Use 6–12 digits.",Toast.LENGTH_LONG).show();return; }
              try { byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
                if(!prefs.edit().putString("salt",Base64.encodeToString(salt,Base64.NO_WRAP)).putString("hash",Base64.encodeToString(derive(p,salt),Base64.NO_WRAP)).putBoolean("armed",true).commit()) throw new IllegalStateException("Unable to save recovery settings"); update();
                if(managed.available()) offerManaged(); else offerUninstallProtection();
              }catch(Exception e){Toast.makeText(this,"Activation failed.",Toast.LENGTH_LONG).show();}
          }).setNegativeButton("Cancel",null).show();
    }
    private void offerUninstallProtection(){
        if(!prefs.getBoolean("armed",false)){
            new AlertDialog.Builder(this).setMessage("Activate protection and save the trusted-adult PIN first.").setPositiveButton("OK",null).show(); return;
        }
        if(uninstallProtection.isActive()){
            new AlertDialog.Builder(this).setMessage("Android administrator permission is already active. The device's normal recovery controls remain available.").setPositiveButton("OK",null).show();return;
        }
        new AlertDialog.Builder(this).setTitle("Uninstall protection")
            .setMessage("Android can require an additional administrator-deactivation step before uninstalling. This is not an irreversible lock. Android Settings remains available; the trusted adult can also use the recovery PIN in this app.")
            .setPositiveButton("Request permission",(d,w)->{
                if(!prefs.edit().putBoolean("admin_requested",true).commit()) return;
                try{startActivity(uninstallProtection.activationIntent());}
                catch(Exception e){Toast.makeText(this,"Administrator setup is unavailable on this device.",Toast.LENGTH_LONG).show();}
            }).setNegativeButton("Not now",null).show();
    }
    private void offerManaged(){
        new AlertDialog.Builder(this).setTitle("Guardian-managed DNS")
          .setMessage("This phone is already formally managed by this app. A trusted adult must authorize this policy. Android will enforce the family resolver and restrict DNS changes. Recovery uses the adult PIN; device management itself remains under the administrator's control. DNS outages may interrupt internet service. No calling or emergency restrictions are applied.")
          .setPositiveButton("Guardian authorizes",(d,w)->{
              if(!prefs.edit().putBoolean("managed_requested",true).commit()) return;
              policyWork(false);
          }).setNegativeButton("Personal filtering only",null).show();
    }
    private void policyWork(boolean release){
        if(busy)return;
        busy=true;update();
        new Thread(()->{
            String error=null;
            try{
                if(release){managed.release();if(!prefs.edit().clear().commit())throw new IllegalStateException("Recovery state could not be saved");}
                else managed.enforce();
            }catch(Exception e){error=e.getMessage()==null?"Android policy operation failed":e.getMessage();}
            final String result=error;
            runOnUiThread(()->{busy=false;update();if(result!=null&&!isFinishing())
                new AlertDialog.Builder(this).setTitle("Policy not confirmed").setMessage(result+". Contact the trusted administrator if needed.").setPositiveButton("OK",null).show();});
        },"managed-dns-policy").start();
    }
    private EditText pinField(){ EditText e=new EditText(this);e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);e.setHint("PIN");return e; }
    private byte[] derive(String pin,byte[] salt)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(pin.toCharArray(),salt,210000,256);
        try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}finally{spec.clearPassword();}
    }
    private void recover(){
        EditText pin=pinField();
        new AlertDialog.Builder(this).setTitle("Trusted-adult recovery").setView(pin)
          .setMessage("Enter the trusted-adult PIN to stop filtering and release personal administrator permission or this app’s managed DNS restriction. Formal device management is administered separately.")
          .setPositiveButton("Deactivate",(d,w)->{
            try{ byte[] salt=Base64.decode(prefs.getString("salt",""),Base64.NO_WRAP);
                 byte[] hash=Base64.decode(prefs.getString("hash",""),Base64.NO_WRAP);
                 if(MessageDigest.isEqual(hash,derive(pin.getText().toString(),salt))){
                   if(prefs.getBoolean("managed_requested",false)){policyWork(true);}else{uninstallProtection.releasePersonal();prefs.edit().clear().apply();update();}
                 }else Toast.makeText(this,"Incorrect PIN.",Toast.LENGTH_SHORT).show();
            }catch(Exception e){Toast.makeText(this,"Recovery failed. Android settings remain available.",Toast.LENGTH_LONG).show();}
          }).setNegativeButton("Cancel",null).show();
    }
    class PowerView extends View{
        int color=Color.WHITE; final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        PowerView(){ super(MainActivity.this);setClickable(true);setFocusable(true); }
        @Override protected void onDraw(Canvas c){ super.onDraw(c);float s=Math.min(getWidth(),getHeight());float x=getWidth()/2f,y=getHeight()/2f;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setColor(0xff303030);paint.setStrokeWidth(s*0.009f);c.drawCircle(x,y,s*0.46f,paint);
            paint.setColor(color);paint.setStrokeWidth(s*0.032f);float r=s*0.24f;
            c.drawArc(x-r,y-r,x+r,y+r,-50,280,false,paint);c.drawLine(x,y-s*0.32f,x,y-s*0.035f,paint);
        }
    }
}
