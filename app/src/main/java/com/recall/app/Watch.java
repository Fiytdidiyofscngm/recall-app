package com.recall.app;
import android.app.*;import android.app.usage.*;import android.content.*;import android.os.*;import android.provider.Settings;import android.view.*;import android.webkit.*;import android.graphics.PixelFormat;
import org.json.*;import java.util.*;

public class Watch extends Service {
 final Handler h=new Handler(Looper.getMainLooper());
 final Set<String> rang=new HashSet<>();
 final Map<String,Long> lastApp=new HashMap<>();
 WebView over;
 long from=System.currentTimeMillis(); String front=""; boolean running;
 @Override public IBinder onBind(Intent i){return null;}
 @Override public int onStartCommand(Intent i,int f,int id){
  NotificationManager n=getSystemService(NotificationManager.class);
  n.createNotificationChannel(new NotificationChannel("w","Reminder watcher",NotificationManager.IMPORTANCE_LOW));
  startForeground(1,new Notification.Builder(this,"w").setSmallIcon(android.R.drawable.ic_popup_reminder)
   .setContentTitle("Recall is watching for reminders")
   .setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE)).build());
  if(!running){running=true;h.post(loop);}
  return START_STICKY;
 }
 final Runnable loop=new Runnable(){public void run(){try{check();}catch(Exception e){}h.postDelayed(this,1000);}};
 void check() throws JSONException{
  long now=System.currentTimeMillis();
  SharedPreferences s=getSharedPreferences("r",0);
  JSONArray t=new JSONArray(s.getString("tasks","[]"));
  for(int i=0;i<t.length();i++){
   JSONObject o=t.getJSONObject(i);
   long w=o.optLong("snooze",o.optLong("at",0));
   if(w>0&&w<=now&&!rang.contains(o.optString("id")+":"+w)&&open(false)) rang.add(o.optString("id")+":"+w);
  }
  UsageEvents ev=getSystemService(UsageStatsManager.class).queryEvents(from,now);
  from=now;
  UsageEvents.Event e=new UsageEvents.Event();
  while(ev.getNextEvent(e)){
   if(e.getEventType()!=UsageEvents.Event.ACTIVITY_RESUMED) continue;
   String p=e.getPackageName();
   if(p.equals(front)) continue;
   front=p;
   if(t.length()>0&&s.getStringSet("apps",new HashSet<>()).contains(p)&&now-lastApp.getOrDefault(p,0L)>300000){if(open(true))lastApp.put(p,now);}
  }
 }
 boolean open(boolean app){
  if(MainActivity.visible) return !app;
  if(!Settings.canDrawOverlays(this)) return false;
  if(over!=null) return true;
  WebView v=new WebView(this);
  v.getSettings().setJavaScriptEnabled(true);
  v.getSettings().setDomStorageEnabled(true);
  v.getSettings().setMediaPlaybackRequiresUserGesture(false);
  v.addJavascriptInterface(this,"Android");
  v.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView w,String u){
   w.evaluateJavascript((app?"remind();":"")+"!!current",r->{if(!"true".equals(r))close();});
  }});
  v.loadUrl("file:///android_asset/index.html#overlay");
  getSystemService(WindowManager.class).addView(v,new WindowManager.LayoutParams(-1,-1,
   WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,0,PixelFormat.OPAQUE));
  over=v;
  return true;
 }
 @JavascriptInterface public void sync(String json){getSharedPreferences("r",0).edit().putString("tasks",json).apply();}
 @JavascriptInterface public void close(){h.post(()->{
  if(over==null)return;
  getSystemService(WindowManager.class).removeView(over);over.destroy();over=null;
 });}
}
