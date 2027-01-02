package org.suisuinian.birthday;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.*;
import android.util.Log;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import static org.suisuinian.birthday.Birthdays.*;

final class CalendarSync {
    static final String ACCOUNT="org.suisuinian.birthday.local";
    static boolean allowed(Context c){
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED
            && c.checkSelfPermission(Manifest.permission.WRITE_CALENDAR)==PackageManager.PERMISSION_GRANTED;
    }
    static long calendar(ContentResolver resolver)throws Exception {
        try(Cursor rows=resolver.query(Calendars.CONTENT_URI,new String[]{Calendars._ID},
            "account_name=? AND account_type=? AND name=?",new String[]{ACCOUNT,CalendarContract.ACCOUNT_TYPE_LOCAL,ACCOUNT},null)){
            if(rows==null)throw new IllegalStateException();
            if(rows.moveToFirst())return rows.getLong(0);
        }
        ContentValues v=new ContentValues();
        v.put(Calendars.ACCOUNT_NAME,ACCOUNT);v.put(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL);
        v.put(Calendars.NAME,ACCOUNT);v.put(Calendars.CALENDAR_DISPLAY_NAME,"岁岁念 · 家人生日");
        v.put(Calendars.CALENDAR_COLOR,0xff14744c);v.put(Calendars.OWNER_ACCOUNT,ACCOUNT);
        v.put(Calendars.CALENDAR_ACCESS_LEVEL,Calendars.CAL_ACCESS_OWNER);
        v.put(Calendars.SYNC_EVENTS,1); v.put(Calendars.VISIBLE,1); v.put(Calendars.MAX_REMINDERS,5);
        v.put(Calendars.ALLOWED_REMINDERS,"1");v.put(Calendars.CALENDAR_TIME_ZONE,ZoneId.systemDefault().getId());
        Uri uri=Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER,"true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME,ACCOUNT)
            .appendQueryParameter(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL).build();
        return ContentUris.parseId(Objects.requireNonNull(resolver.insert(uri,v)));
    }
    static String run(Context c){
        if(!allowed(c))return "日历未授权，无法同步";
        String result;
        SharedPreferences.Editor status=Storage.settings(c).edit();
        try{
            Book b=Storage.load(c);
            int year=LocalDate.now().getYear();
            List<Event> list=plan(b.people.values(),year);
            ContentResolver resolver=c.getContentResolver();
            long calendar=calendar(resolver);
            String prefix="suisuinian://birthday/";
            Map<String,Long> existing=new HashMap<>();
            List<Long> expired=new ArrayList<>();
            try(Cursor rows=resolver.query(Events.CONTENT_URI,new String[]{Events._ID,Events.CUSTOM_APP_URI},
                    "calendar_id=? AND customAppPackage=? AND deleted=0",new String[]{""+calendar,c.getPackageName()},null)){
                if(rows==null)throw new IllegalStateException();
                while(rows.moveToNext()){
                    String uri=rows.getString(1);
                    if(uri==null||!uri.startsWith(prefix))continue;
                    Long duplicate=existing.put(uri.substring(prefix.length()),rows.getLong(0));
                    if(duplicate!=null)expired.add(duplicate);
                }
            }
            for(Event event:list){
                Long id=existing.remove(event.key());
                upsert(c,resolver,calendar,event,id,b,prefix+event.key());
            }
            // Remove only events carrying both our package and our URI in our own local calendar.
            expired.addAll(existing.values());
            for(long id:expired)resolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI,id),null,null);
            LocalAlerts.schedule(c,b);
            LocalDateTime now=LocalDateTime.now();
            status.putInt("syncCount",list.size()).putInt("syncYear",year)
                .putString("syncAt",now.toString()).putBoolean("syncFailed",false);
            result=year+"、"+(year+1)+" 年已同步 "+list.size()+" 条 · "+now.format(DateTimeFormatter.ofPattern("MM-dd HH:mm"));
        }catch(Exception ex){
            status.putBoolean("syncFailed",true);
            Log.e("SuiSuiNian","Calendar update failed",ex);
            result="同步失败，请检查系统日历与读写权限后重试";
        }
        status.apply();
        return result;
    }
    static void upsert(Context c,ContentResolver resolver,long cal,Event event,Long id,Book b,String uri)throws Exception {
        LocalDate date=event.first.date;
        SortedSet<LocalDateTime> times=LocalAlerts.enabled(c)?new TreeSet<>():event.alerts(b.rules);
        // Android alarms are offsets before DTSTART. Anchor timed events at the last same-day alert.
        LocalTime anchor=!times.isEmpty()&&times.last().toLocalDate().equals(date)?times.last().toLocalTime():LocalTime.of(9,0);
        ZoneId zone=ZoneId.systemDefault();
        ZonedDateTime start=date.atTime(anchor).atZone(zone);
        long millis=start.toInstant().toEpochMilli();
        ContentValues v=new ContentValues();
        v.put(Events.CALENDAR_ID,cal);v.put(Events.CUSTOM_APP_PACKAGE,c.getPackageName());v.put(Events.CUSTOM_APP_URI,uri);
        v.put(Events.TITLE,event.title(b.template));v.put(Events.EVENT_TIMEZONE,zone.getId());
        v.put(Events.DTSTART,millis);v.put(Events.DTEND,millis+60000);v.put(Events.ALL_DAY,0);
        v.put(Events.AVAILABILITY,Events.AVAILABILITY_FREE);
        v.put(Events.EVENT_LOCATION,"");
        v.put(Events.STATUS,Events.STATUS_CONFIRMED);
        v.put(Events.HAS_ALARM,times.isEmpty()?0:1);
        String description="岁岁念 · "+md(date)+" · "+event.label();
        if(!event.first.warning.isEmpty())description+="\n"+event.first.warning+"，请和本人确认";
        v.put(Events.DESCRIPTION,description);
        Set<Integer> wanted=new TreeSet<>();
        for(LocalDateTime t:times)wanted.add((int)Duration.between(t.atZone(zone),start).toMinutes());
        ArrayList<ContentProviderOperation> batch=new ArrayList<>();
        if(id==null)batch.add(ContentProviderOperation.newInsert(Events.CONTENT_URI).withValues(v).build());
        else {
            Uri item=ContentUris.withAppendedId(Events.CONTENT_URI,id);
            if(matches(resolver,item,v,id,wanted))return;
            batch.add(ContentProviderOperation.newUpdate(item).withValues(v).withExpectedCount(1).build());
            batch.add(ContentProviderOperation.newDelete(Reminders.CONTENT_URI).withSelection("event_id=?",new String[]{""+id}).build());
        }
        for(int offset:wanted){
            ContentProviderOperation.Builder add=ContentProviderOperation.newInsert(Reminders.CONTENT_URI)
                .withValue(Reminders.MINUTES,offset).withValue(Reminders.METHOD,Reminders.METHOD_ALERT);
            if(id==null)add.withValueBackReference(Reminders.EVENT_ID,0);else add.withValue(Reminders.EVENT_ID,id);
            batch.add(add.build());
        }
        resolver.applyBatch(CalendarContract.AUTHORITY,batch);
    }
    static boolean matches(ContentResolver r,Uri item,ContentValues v,long id,Set<Integer> expected){
        String[] fields=v.keySet().toArray(new String[0]);
        try(Cursor row=r.query(item,fields,null,null,null)){
            if(row==null||!row.moveToFirst())return false;
            for(int i=0;i<fields.length;i++)if(!Objects.equals(row.getString(i),v.getAsString(fields[i])))return false;
        }
        try(Cursor rows=r.query(Reminders.CONTENT_URI,new String[]{Reminders.MINUTES,Reminders.METHOD},"event_id=?",new String[]{""+id},null)){
            if(rows==null||rows.getCount()!=expected.size())return false;
            Set<Integer> actual=new HashSet<>();
            while(rows.moveToNext()){
                if(rows.getInt(1)!=Reminders.METHOD_ALERT)return false;
                actual.add(rows.getInt(0));
            }
            return actual.equals(expected);
        }
    }
}
