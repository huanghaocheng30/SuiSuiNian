package org.suisuinian.birthday;

import static org.suisuinian.birthday.Birthdays.*;
import java.util.*;
import java.time.*;
import org.json.*;

final class Book {
    static final int MAX_BYTES=16*1024*1024;
    String rules=DEFAULT_RULES, template=TEMPLATE;
    final Map<String,Person> people=new LinkedHashMap<>();

    static void check(boolean valid,String msg) {
        if(!valid)throw new IllegalArgumentException(msg);
    }
    static void checkRules(String list) {
        String[] items=list.split(",",-1);
        check(items.length<=5 && new HashSet<>(Arrays.asList(items)).size()==items.length,"每组最多 5 次提醒，不能重复");
        for(String s:items) {
            check(s.matches("[0-9]{1,3}@[0-2][0-9]:[0-5][0-9]"),"提醒时间无效");
            check(Integer.parseInt(s.split("@")[0])<=365,"提前天数最多 365 天");
            LocalTime.parse(s.split("@")[1]);
        }
    }
    static JSONObject person(Person p)throws JSONException {
        JSONObject o=new JSONObject().put("id",p.id).put("name",p.name).put("mode",p.mode).put("habit",p.habit)
            .put("notify",p.notify).put("relation",p.relation).put("note",p.note).put("gifts",p.gifts)
            .put("photo",p.photo).put("rules",p.rules);
        if(p.mode!=LUNAR&&p.solar!=null)o.put("solar",pack(p.solar));
        if(p.mode!=SOLAR&&p.lunar!=null)o.put("lunar",pack(p.lunar));
        JSONObject changes=new JSONObject();
        for(Map.Entry<String,LocalDate> e:p.overrides.entrySet())changes.put(e.getKey(),e.getValue().toString());
        return o.put("changes",changes);
    }
    static JSONArray pack(DatePart d){return new JSONArray().put(d.y).put(d.m).put(d.d);}
    static DatePart unpack(JSONArray a)throws JSONException {
        return a==null?null:new DatePart(a.getInt(0),a.getInt(1),a.getInt(2));
    }
    static Person read(JSONObject o)throws JSONException {return read(o,false);}
    static Person read(JSONObject o,boolean draft)throws JSONException {
        Person p=new Person();
        p.id=UUID.fromString(o.getString("id")).toString();
        p.name=o.getString("name").trim(); p.mode=o.getInt("mode"); p.habit=o.getInt("habit"); p.notify=o.getInt("notify");
        p.relation=o.optString("relation"); p.note=o.optString("note"); p.gifts=o.optString("gifts");
        p.photo=o.optString("photo"); p.rules=o.optString("rules");
        if(!p.rules.isEmpty())checkRules(p.rules);
        check(p.photo.length()<250000 && (draft||!p.name.isEmpty())&&p.name.length()<=50&&p.mode>0&&p.mode<=3
            &&p.habit>=0&&p.habit<=3&&p.notify>=-1&&p.notify<=3,"家人资料不完整");
        p.solar=unpack(o.optJSONArray("solar")); p.lunar=unpack(o.optJSONArray("lunar")); if(!draft||p.known()!=0)p.convert();
        JSONObject changes=o.getJSONObject("changes");
        for(Iterator<String> it=changes.keys();it.hasNext();){
            String key=it.next(); LocalDate d=LocalDate.parse(changes.getString(key));
            check(key.matches("[12]@.*")&&LocalDate.parse(key.substring(2)).getYear()==d.getYear(),"调整日期超出当年");
            p.overrides.put(key,d);
        }
        return p;
    }
    static Person copy(Person p){
        try{return read(person(p));}catch(JSONException ex){throw new IllegalStateException(ex);}
    }
    String encode(){
        try {
            JSONArray a=new JSONArray();
            for(Person p:people.values())a.put(person(p));
            return new JSONObject().put("suisuinian",1).put("people",a).put("rules",rules).put("template",template).toString();
        } catch(JSONException ex){throw new IllegalStateException(ex);}
    }
    static Book parse(String json)throws JSONException {
        JSONObject o=new JSONObject(json);
        check(o.getInt("suisuinian")==1,"不支持的备份版本");
        Book b=new Book();
        b.rules=o.getString("rules"); checkRules(b.rules);
        b.template=o.getString("template");
        check(b.template.contains("{称呼}")&&b.template.length()<=100,"标题请保留 {称呼}");
        JSONArray a=o.getJSONArray("people");
        for(int i=0;i<a.length();i++){
            Person p=read(a.getJSONObject(i));
            check(b.people.put(p.id,p)==null,"备份中存在重复编号");
        }
        return b;
    }
}
