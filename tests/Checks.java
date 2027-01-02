package org.suisuinian.birthday;
import static org.suisuinian.birthday.Birthdays.*;
import java.time.*;
import java.util.*;

public class Checks {
    static int passed=0;
    static void ok(boolean b){ if(!b)throw new AssertionError("failed "+(passed+1)); passed++; }
    static Person demo(int type,int y,int m,int d){
        Person p=new Person(); p.name="爸爸";p.mode=type;
        if(type==SOLAR)p.solar=new DatePart(y,m,d);else p.lunar=new DatePart(y,m,d);
        p.convert();return p;
    }
    static Event home(Person person,String date){
        List<Event> items=homeBirthdays(Collections.singleton(person),LocalDate.parse(date));
        ok(items.size()==1);
        return items.get(0);
    }
    static void checkHome(){
        Person p=demo(SOLAR,1971,9,24);
        ok(home(p,"2027-01-01").first.date.equals(LocalDate.of(2027,9,24)));
        p.habit=BOTH;
        ok(home(p,"2027-01-01").kinds==SOLAR);
        p.habit=LUNAR;
        p.notify=SOLAR;
        Event today=home(p,"2027-09-06");
        ok(today.first.date.equals(LocalDate.of(2027,9,6))&&!today.remind());
        Event tomorrow=home(p,"2027-09-07");
        ok(tomorrow.first.date.equals(LocalDate.of(2028,9,24))&&tomorrow.kinds==BOTH);
        p.habit=SOLAR;
        ok(home(p,"2027-09-25").first.date.equals(LocalDate.of(2028,9,24)));
        ok(home(demo(LUNAR,0,1,11),"2027-01-01").first.date.equals(LocalDate.of(2027,2,16)));
        Person one=demo(SOLAR,0,2,3);
        one.habit=LUNAR;
        ok(home(one,"2027-01-01").kinds==SOLAR);
        Person two=demo(SOLAR,0,2,3);
        List<Event> entries=homeBirthdays(Arrays.asList(p,one,two),LocalDate.of(2027,1,1));
        ok(entries.size()==3&&entries.get(0).first.person==one&&entries.get(1).first.person==two&&entries.get(2).first.person==p);
        p.habit=LUNAR;
        p.overrides.put(today.first.key,LocalDate.of(2027,9,9));
        ok(home(p,"2027-09-07").first.date.equals(LocalDate.of(2027,9,9)));
        ok(plan(Collections.singleton(p),2027).size()==3);
        ok(home(demo(LUNAR,0,12,3),"2027-12-31").first.date.equals(LocalDate.of(2029,1,17)));
        ok(homeBirthdays(Collections.emptyList(),LocalDate.now()).isEmpty());
    }
    static void checkDateEdits() throws Exception {
        Person p=demo(SOLAR,1971,9,24);
        String originalId=p.id;
        p.habit=LUNAR;p.rules="1@09:45";
        p.overrides.put("1@2027-09-24",LocalDate.of(2027,9,23));
        p.overrides.put("2@2027-09-06",LocalDate.of(2027,9,5));
        p.applyDates(p.datesAfter(LUNAR,p.solar,p.lunar));
        ok(p.overrides.size()==2 && p.mode==LUNAR);
        ok(p.solar.show(false,true).equals("1971年9月24日"));
        p.applyDates(p.datesAfter(BOTH,p.solar,p.lunar));
        ok(p.overrides.size()==2 && p.mode==BOTH);
        Person changed=p.datesAfter(BOTH,new DatePart(1971,9,25),p.lunar);
        ok(p.solar.d==24 && p.overrides.size()==2);
        ok(changed.overrides.size()==1 && changed.overrides.containsKey("2@2027-09-06"));
        p.applyDates(changed);
        ok(p.id.equals(originalId) && p.habit==LUNAR && p.rules.equals("1@09:45"));
        ok(home(Book.copy(p),"2027-01-01").first.date.equals(LocalDate.of(2027,9,5)));
        Person unknown=demo(LUNAR,0,8,6);
        unknown.overrides.put("2@2027-09-06",LocalDate.of(2027,9,4));
        unknown.applyDates(unknown.datesAfter(LUNAR,null,new DatePart(1971,8,6)));
        ok(unknown.solar.d==24 && unknown.overrides.size()==1);
        try{
            unknown.datesAfter(LUNAR,null,new DatePart(1971,8,31));
            throw new AssertionError("Invalid day accepted");
        }catch(IllegalArgumentException expected){
            ok(unknown.lunar.d==6 && unknown.overrides.size()==1);
        }
    }
    static void checkOverview(){
        Person p=demo(SOLAR,0,1,4);
        ok(p.missingYear()&&!p.pending(2027).isEmpty());
        p.habit=SOLAR;
        ok(p.pending(2027).isEmpty());
        Event e=home(p,"2027-01-01");
        LocalDateTime now=LocalDateTime.of(2027,1,1,10,36);
        ok(e.nextReminder(DEFAULT_RULES,now).equals("后天 18:00 提醒"));
        ok(e.nextReminder(DEFAULT_RULES,now.plusDays(2)).equals("今天 18:00 提醒"));
        ok(e.nextReminder(DEFAULT_RULES,now.plusDays(2).withHour(18)).equals("明天 08:00 提醒"));
        ok(e.nextReminder(DEFAULT_RULES,now.plusDays(3)).equals("查看提醒安排"));
        p.rules="1@18:00,3@12:00";
        ok(e.nextReminder(DEFAULT_RULES,now).equals("今天 12:00 提醒"));
        p.notify=0;
        ok(e.nextReminder(DEFAULT_RULES,now).equals("这次不提醒"));
        Person leap=demo(SOLAR,0,2,29);
        leap.habit=SOLAR;
        ok(!leap.pending(2027).isEmpty());
        leap.overrides.put("1@2027-02-28",LocalDate.of(2027,3,1));
        ok(leap.pending(2027).isEmpty());
        ok(!demo(SOLAR,1971,9,24).missingYear());
    }
    public static void main(String[] args)throws Exception {
        checkOverview();
        checkDateEdits();
        checkHome();
        Person p=demo(SOLAR,1971,9,24);
        ok(p.lunar.m==8&&p.lunar.d==6);
        ok(demo(LUNAR,1971,8,6).solar.show(false,true).equals("1971年9月24日"));
        Book book=new Book(); book.people.put(p.id,p);
        List<Event> list=plan(book.people.values(),2027);
        for(Event e:list)System.out.println(e.first.date+" "+e.kinds); ok(list.size()==3&&list.get(2).kinds==BOTH&&list.get(0).first.date.equals(LocalDate.of(2027,9,6)));
        ok(list.get(0).title(TEMPLATE).equals("爸爸56岁生日（农历八月初六）"));
        p.habit=LUNAR;
        ok(list.get(0).alerts(DEFAULT_RULES).size()==3 && list.get(1).alerts(DEFAULT_RULES).isEmpty());
        ok(list.get(0).alerts(DEFAULT_RULES).first().equals(LocalDateTime.of(2027,8,30,9,0)));
        ok(demo(LUNAR,0,8,6).solar==null);
        ok(demo(SOLAR,0,8,6).lunar==null);
        ok(occurrences(demo(SOLAR,0,2,29),2027).get(0).date.equals(LocalDate.of(2027,2,28)));
        Person leap=demo(LUNAR,0,-6,8);
        ok(!occurrences(leap,2027).get(0).warning.isEmpty());
        Person end=demo(LUNAR,0,12,30);
        ok(occurrences(end,2027).get(0).date.equals(LocalDate.of(2027,2,5)));
        p.overrides.put(list.get(0).first.key,list.get(1).first.date);
        Book restored=Book.parse(book.encode());
        List<Event> merged=plan(restored.people.values(),2027);
        ok(merged.size()==2&&merged.get(0).kinds==3&&merged.get(0).remind());
        List<Event> next=plan(book.people.values(),2028);
        ok(next.size()==3&&next.get(0).key().equals(list.get(2).key())&&next.get(2).first.date.getYear()==2029);
        for(LocalDate d=LocalDate.of(1900,1,1);d.isBefore(LocalDate.of(2026,1,1));d=d.plusDays(17))
            ok(d.equals(toLunar(d).asSolar(true)));
        System.out.println("PASS "+passed);
    }
}
