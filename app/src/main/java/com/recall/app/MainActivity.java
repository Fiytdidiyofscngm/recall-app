package com.recall.app;
import android.app.*;import android.content.*;import android.content.pm.*;import android.net.Uri;
import android.os.*;import android.provider.Settings;import android.webkit.*;import java.util.*;

public class MainActivity extends Activity {
 WebView web; boolean ready, pending; static boolean visible;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);
  web=new WebView(this);
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setDomStorageEnabled(true);
  web.getSettings().setMediaPlaybackRequiresUserGesture(false);
  web.addJavascriptInterface(this,"Android");
  web.setWebChromeClient(new WebChromeClient());
  web.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView v,String u){ready=u.startsWith("file");remind();}});
  setContentView(web);
  pending=getIntent().getBooleanExtra("app",false);
  if(!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
  if(Build.VERSION.SDK_INT>=33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
  startForegroundService(new Intent(this,Watch.class));
 }
 @Override public void onStart(){super.onStart();visible=true;web.loadUrl("file:///android_asset/index.html");}
 @Override public void onStop(){super.onStop();visible=false;ready=false;web.loadUrl("about:blank");}
 @Override public void onNewIntent(Intent i){super.onNewIntent(i);pending=i.getBooleanExtra("app",false);remind();}
 void remind(){if(ready&&pending){pending=false;web.evaluateJavascript("remind()",null);}}
 @JavascriptInterface public void sync(String json){getSharedPreferences("r",0).edit().putString("tasks",json).apply();}
 @JavascriptInterface public void pick(){runOnUiThread(this::choose);}
 boolean usageAllowed(){
  AppOpsManager a=(AppOpsManager)getSystemService(APP_OPS_SERVICE);
  return a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),getPackageName())==AppOpsManager.MODE_ALLOWED;
 }
 void choose(){
  if(!usageAllowed()){startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));return;}
  if(!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}
  PackageManager pm=getPackageManager();
  TreeMap<String,String> apps=new TreeMap<>();
  for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
   String p=r.activityInfo.packageName;
   if(!p.equals(getPackageName())) apps.put(r.loadLabel(pm)+"\n"+p,p);
  }
  String[] names=apps.keySet().stream().map(k->k.split("\n")[0]).toArray(String[]::new);
  String[] pkgs=apps.values().toArray(new String[0]);
  SharedPreferences s=getSharedPreferences("r",0);
  Set<String> chosen=new HashSet<>(s.getStringSet("apps",new HashSet<>()));
  boolean[] on=new boolean[pkgs.length];
  for(int i=0;i<pkgs.length;i++) on[i]=chosen.contains(pkgs[i]);
  new AlertDialog.Builder(this).setTitle("Remind me when I open")
   .setMultiChoiceItems(names,on,(d,i,c)->{if(c)chosen.add(pkgs[i]);else chosen.remove(pkgs[i]);})
   .setPositiveButton("Save",(d,w)->s.edit().putStringSet("apps",chosen).apply())
   .setNegativeButton("Cancel",null).show();
 }
}
