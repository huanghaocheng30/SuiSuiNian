package org.suisuinian.birthday;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.util.Log;
import java.time.*;
import java.util.*;
import static org.suisuinian.birthday.Birthdays.*;

public final class LocalAlerts extends BroadcastReceiver {
    static final String CHANNEL="birthdays";
    static final String ACTION="org.suisuinian.birthday.ALERT";
    static boolean enabled(Context c){return Storage.settings(c).getBoolean("local",false);}
    static boolean exact(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static boolean permission(Context c){
        NotificationManager n=c.getSystemService(NotificationManager.class);
        NotificationChannel channel=n.getNotificationChannel(CHANNEL);
        return n.areNotificationsEnabled()&&(channel==null||channel.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    static void notify(Context c,Event e){
        NotificationManager n=c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel(CHANNEL,"家人生日",NotificationManager.IMPORTANCE_HIGH));
        Intent open=new Intent(c,MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent tap=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String when=e.first.date.isEqual(LocalDate.now())?"今天":md(e.first.date);
        String title=when+"是"+e.first.person.name+"的生日";
        Notification note=new Notification.Builder(c,CHANNEL).setSmallIcon(org.suisuinian.birthday.R.drawable.notice)
            .setContentTitle(title).setContentText(e.label()+" · 记得送上祝福").setAutoCancel(true)
            .setContentIntent(tap).setVisibility(Notification.VISIBILITY_PRIVATE).build();
        n.notify(e.key(),1,note);
    }
    // One pending alarm for the next distinct minute, even when several relatives share it.
    static void schedule(Context c,Book book){
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent callback=PendingIntent.getBroadcast(c,0,new Intent(c,LocalAlerts.class).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        SharedPreferences sp=Storage.settings(c);
        long previous=sp.getLong("next",0);
        long now=System.currentTimeMillis(), next=Long.MAX_VALUE;
        if(enabled(c)&&permission(c)){
            ZoneId zone=ZoneId.systemDefault();
            for(Event event:plan(book.people.values(),LocalDate.now().getYear())){
                boolean due=false;
                for(LocalDateTime time:event.alerts(book.rules)){
                    long at=time.atZone(zone).toInstant().toEpochMilli();
                    if(at>now)next=Math.min(next,at);
                    else if(previous>0&&previous<=at&&now-at<6*3600000L)due=true;
                }
                if(due)notify(c,event);
            }
        }
        if(next==Long.MAX_VALUE){manager.cancel(callback);sp.edit().remove("next").apply();return;}
        sp.edit().putLong("next",next).apply();
        try{
            if(exact(c)){manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,callback);return;}
        }catch(SecurityException denied){Log.w("SuiSuiNian","Exact alarm permission changed");}
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,callback);
    }
    @Override public void onReceive(Context context,Intent intent){
        PendingResult result=goAsync();
        Context app=context.getApplicationContext();
        UpdateJob.queue.execute(()->{
            try{
                if(ACTION.equals(intent.getAction()))schedule(app,Storage.load(app));
                else CalendarSync.run(app);
            }catch(Exception ex){Log.e("SuiSuiNian","Reschedule failed",ex);}
            finally{result.finish();}
        });
    }
}
