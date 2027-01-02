package org.suisuinian.birthday;

import com.nlf.calendar.LunarMonth;
import com.nlf.calendar.LunarYear;
import com.nlf.calendar.Solar;
import java.time.*;
import java.util.*;

final class Birthdays {
    static final int SOLAR=1, LUNAR=2, BOTH=3;
    static final String[] MONTHS={"","正","二","三","四","五","六","七","八","九","十","冬","腊"};
    static final String[] HABITS={"暂时不知道","主要过公历","主要过农历","两个都过"};
    static final String[] NOTIFY={"不提醒","仅公历","仅农历","两者都提醒"};
    static final String DEFAULT_RULES="7@09:00,1@18:00,0@08:00";
    static final String TEMPLATE="{称呼}{年龄}生日（{日期}）";
    static final Map<Integer,List<LunarMonth>> years=new HashMap<>();
    static synchronized List<LunarMonth> months(int year) {
        return years.computeIfAbsent(year,y->LunarYear.fromYear(y).getMonthsInYear());
    }
    static LocalDate firstDay(LunarMonth month) {
        Solar s=Solar.fromJulianDay(month.getFirstJulianDay());
        return LocalDate.of(s.getYear(),s.getMonth(),s.getDay());
    }
    static LunarMonth month(int year,int number) {
        for (LunarMonth m:months(year)) if(m.getMonth()==number) return m;
        return null;
    }
    static String day(int n) {
        if(n==10)return "初十";
        if(n==20)return "二十";
        if(n==30)return "三十";
        return new String[]{"初","十","廿"}[n/10]+"一二三四五六七八九".charAt(n%10-1);
    }
    static String md(LocalDate d) {return d.getMonthValue()+"月"+d.getDayOfMonth()+"日";}
    static String animal(int y) {return y==0?"":String.valueOf("鼠牛虎兔龙蛇马羊猴鸡狗猪".charAt(Math.floorMod(y-4,12)));}
    static final class DatePart {
        final int y,m,d; // zero year is unknown, negative month denotes intercalary month
        DatePart(int year,int month,int date){ y=year; m=month; d=date; }
        String show(boolean lunar,boolean withYear) {
            String prefix=withYear&&y!=0?y+"年":"";
            return prefix+(lunar?(m<0?"闰":"")+MONTHS[Math.abs(m)]+"月"+day(d):m+"月"+d+"日");
        }
        LocalDate asSolar(boolean lunar) {
            if(y!=0 && (y<1800||y>LocalDate.now().getYear()))throw new IllegalArgumentException("请检查出生年份");
            if(Math.abs(m)>12||m==0||d<1||d>(lunar?30:31))throw new IllegalArgumentException("请检查生日月日");
            LocalDate date;
            if(lunar) {
                if(y==0)return null;
                LunarMonth lm=month(y,m);
                if(lm==null)throw new IllegalArgumentException(y+"年没有这个闰月");
                if(lm.getDayCount()<d)throw new IllegalArgumentException("这个农历月只有二十九天");
                date=firstDay(lm).plusDays(d-1);
            } else {
                try {date=LocalDate.of(y==0?2000:y,m,d);}
                catch(DateTimeException e){throw new IllegalArgumentException("公历日期不存在");}
            }
            if(y==0)return null;
            if(date.isAfter(LocalDate.now()))throw new IllegalArgumentException("出生日期不能在未来");
            return date;
        }
    }
    static DatePart toLunar(LocalDate date) {
        for(int year=date.getYear();year>=date.getYear()-1;year--) {
            for(LunarMonth lm:months(year)) {
                long diff=date.toEpochDay()-firstDay(lm).toEpochDay();
                if(diff>=0&&diff<lm.getDayCount())return new DatePart(year,lm.getMonth(),(int)diff+1);
            }
        }
        throw new IllegalArgumentException("农历换算失败");
    }
    static class Person {
        String id=UUID.randomUUID().toString(), name="", relation="", note="", gifts="", photo="", rules="";
        int mode=SOLAR, habit=0, notify=-1;
        DatePart solar,lunar;
        final TreeMap<String,LocalDate> overrides=new TreeMap<>();
        int mask(){return notify>=0?notify:(habit==0?BOTH:habit);}
        int known(){return (solar==null?0:SOLAR)|(lunar==null?0:LUNAR);}
        void convert(){
            if(mode==SOLAR)lunar=null;
            if(mode==LUNAR)solar=null;
            if(known()==0)throw new IllegalArgumentException("请先填写生日");
            LocalDate s=solar==null?null:solar.asSolar(false), l=lunar==null?null:lunar.asSolar(true);
            if(mode==SOLAR&&s!=null)lunar=toLunar(s);
            if(mode==LUNAR&&l!=null)solar=new DatePart(l.getYear(),l.getMonthValue(),l.getDayOfMonth());
        }
        // Preview a date change before asking the user to discard any manual adjustments.
        Person datesAfter(int newMode,DatePart newSolar,DatePart newLunar){
            Person proposed=new Person();
            proposed.mode=newMode;
            proposed.solar=newSolar;
            proposed.lunar=newLunar;
            if(proposed.known()!=0)proposed.convert();
            proposed.overrides.putAll(overrides);
            if(!sameDay(solar,proposed.solar))proposed.overrides.keySet().removeIf(k->k.startsWith(SOLAR+"@"));
            if(!sameDay(lunar,proposed.lunar))proposed.overrides.keySet().removeIf(k->k.startsWith(LUNAR+"@"));
            return proposed;
        }
        static boolean sameDay(DatePart a,DatePart b){
            return a==b || (a!=null&&b!=null&&a.m==b.m&&a.d==b.d);
        }
        void applyDates(Person proposed){
            mode=proposed.mode;solar=proposed.solar;lunar=proposed.lunar;
            overrides.clear();overrides.putAll(proposed.overrides);
        }
        boolean missingYear(){
            return (solar==null||solar.y==0)&&(lunar==null||lunar.y==0);
        }
        String pending(int year){
            if(habit==0)return "还不知道平时过哪个生日";
            if((habit&known())!=habit)return "还缺少对应的生日日期";
            for(Occurrence o:occurrences(this,year))
                if(!o.warning.isEmpty())return o.date.getYear()+"年"+o.warning+"，请向本人确认";
            return "";
        }
    }
    static final class Occurrence {
        final Person person;
        final LocalDate date;
        final int kind, age;
        final String warning, key;
        Occurrence(Person p,LocalDate raw,int type,int years,String reason) {
            person=p; kind=type; age=years;
            key=type+"@"+raw;
            date=p.overrides.getOrDefault(key,raw);
            warning=p.overrides.containsKey(key)?"":reason;
        }
        String label(){
            return (kind==SOLAR?"公历":"农历")+(kind==SOLAR?person.solar:person.lunar).show(kind==LUNAR,false);
        }
        String ageText(){return age>0?age+"岁":"";}
    }
    static List<Occurrence> occurrences(Person p,int year){
        List<Occurrence> out=new ArrayList<>();
        DatePart s=p.solar,l=p.lunar;
        for(int y=year;y<=year+1;y++) {
            if(s==null||s.y>y)continue;
            LocalDate date=MonthDay.of(s.m,s.d).atYear(y);
            out.add(new Occurrence(p,date,SOLAR,s.y==0?-1:y-s.y,date.getDayOfMonth()!=s.d?"平年没有2月29日，暂按2月28日":""));
        }
        // A Gregorian January birthday may belong to the previous lunar year.
        for(int y=year-1;y<=year+1;y++){
            if(l==null||l.y>y)continue;
            LunarMonth lm=month(y,l.m);
            String reason="";
            if(lm==null){
                lm=month(y,-l.m);
                reason="没有对应闰月，暂按普通月";
            }
            if(l.d>lm.getDayCount())reason+=(reason.isEmpty()?"":"；")+"本月无三十，暂按廿九";
            LocalDate date=firstDay(lm).plusDays(Math.min(l.d,lm.getDayCount())-1);
            if(date.getYear()>=year&&date.getYear()<=year+1)
                out.add(new Occurrence(p,date,LUNAR,l.y==0?-1:y-l.y,reason));
        }
        out.sort(Comparator.comparing(o->o.date));
        return out;
    }
    static final class Event {
        final Occurrence first;
        int kinds;
        Event(Occurrence o){first=o;kinds=o.kind;}
        String key(){return first.person.id+"/"+first.date;}
        String label(){return kinds==BOTH?"公历农历重合":first.label();}
        boolean remind(){return (kinds&first.person.mask())!=0;}
        String nextReminder(String global,LocalDateTime now){
            if(!remind())return "这次不提醒";
            if(first.date.getYear()>now.getYear()+1)return "尚未进入日历同步范围";
            for(LocalDateTime time:alerts(global)){
                if(!time.isAfter(now))continue;
                LocalDate date=time.toLocalDate();
                long days=date.toEpochDay()-now.toLocalDate().toEpochDay();
                String when=days<3?new String[]{"今天","明天","后天"}[(int)days]:
                        (date.getYear()==now.getYear()?"":"明年 ")+md(date);
                return when+" "+time.toLocalTime()+" 提醒";
            }
            return "查看提醒安排";
        }
        String title(String template){
            return template.replace("{年龄}",first.ageText()).replace("{日期}",label())
                    .replace("{称呼}",first.person.name);
        }
        SortedSet<LocalDateTime> alerts(String global){
            SortedSet<LocalDateTime> times=new TreeSet<>();
            if(remind()){
                String list=first.person.rules.isEmpty()?global:first.person.rules;
                for(String rule:list.split(",")){
                    String[] r=rule.split("@");
                    times.add(first.date.minusDays(Integer.parseInt(r[0])).atTime(LocalTime.parse(r[1])));
                }
            }
            return times;
        }
    }
    static List<Event> plan(Collection<Person> family,int year){
        Map<String,Event> result=new LinkedHashMap<>();
        for(Person p:family)for(Occurrence o:occurrences(p,year)){
            Event e=new Event(o);
            Event prev=result.putIfAbsent(e.key(),e);
            if(prev!=null)prev.kinds|=o.kind;
        }
        List<Event> list=new ArrayList<>(result.values());
        list.sort(Comparator.comparing(e->e.first.date));
        return list;
    }

    // Home is a projection of the calendar. Never remove events from the reminder plan.
    static List<Event> homeBirthdays(Collection<Person> family,LocalDate today){
        List<Event> next=new ArrayList<>();
        for(Person p:family){
            int kind=p.solar==null || (p.habit==LUNAR && p.lunar!=null) ? LUNAR : SOLAR;
            // A late lunar birthday can skip an entire Gregorian year.
            search: for(int year=today.getYear();year<=today.getYear()+2;year+=2){
                for(Event event:plan(Collections.singleton(p),year)){
                    if((event.kinds&kind)!=0 && !event.first.date.isBefore(today)){
                        next.add(event);
                        break search;
                    }
                }
            }
        }
        next.sort(Comparator.comparing(e->e.first.date));
        return next;
    }
}
