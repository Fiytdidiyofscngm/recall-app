package com.recall.app;
import android.app.*;import android.app.usage.*;import android.content.*;import android.os.*;
import org.json.*;import java.util.*;

public class Watch extends Service {
 final Handler h=new Handler(Looper.getMainLooper());
 final Set<String> rang=new HashSet<>();
 final Map<String,Long> lastApp=new HashMap<>();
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
   if(w>0&&w<=now&&rang.add(o.optString("id")+":"+w)) open(false);
  }
  UsageEvents ev=getSystemService(UsageStatsManager.class).queryEvents(from,now);
  from=now;
  UsageEvents.Event e=new UsageEvents.Event();
  while(ev.getNextEvent(e)){
   if(e.getEventType()!=UsageEvents.Event.ACTIVITY_RESUMED) continue;
   String p=e.getPackageName();
   if(p.equals(front)) continue;
   front=p;
   if(t.length()>0&&s.getStringSet("apps",new HashSet<>()).contains(p)&&now-lastApp.getOrDefault(p,0L)>300000){lastApp.put(p,now);open(true);}
  }
 }
 void open(boolean app){
  startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("app",app));
 }
}
