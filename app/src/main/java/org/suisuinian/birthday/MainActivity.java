package org.suisuinian.birthday;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static org.suisuinian.birthday.Birthdays.*;
import static android.view.ViewGroup.LayoutParams.*;

public class MainActivity extends Ui {
    Book book;
    int tab;
    Person edit;
    boolean pendingPage,expanded;
    String filter="";
    TextView status;
    LocalDate today;
    static final int EXPORT=11,IMPORT=12,PHOTO=13;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{book=Storage.load(this);}
        catch(Exception e){info("无法读取资料","为保护原有记录，已停止写入。请先检查设备存储空间。");return;}
        today=LocalDate.now();
        if(state!=null){tab=state.getInt("tab");pendingPage=state.getBoolean("pending");edit=Draft.restore(state);}
        render();
        if(CalendarSync.allowed(this))sync(false);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("tab",tab);out.putBoolean("pending",pendingPage);
        if(edit!=null)Draft.save(out,edit);
    }
    @Override protected void onResume(){
        super.onResume();
        if(book==null)return;
        if(!LocalDate.now().equals(today)){
            today=LocalDate.now();render();sync(false);
        }else if(tab==2&&edit==null){render();if(LocalAlerts.enabled(this))sync(false);}
    }
    @Override public void onBackPressed(){
        if(edit!=null)exitEdit();
        else if(pendingPage){pendingPage=false;render();}
        else if(tab!=0){tab=0;render();}
        else super.onBackPressed();
    }
    void exitEdit(){
        Person before=book.people.get(edit.id);
        Runnable leave=()->{edit=null;render();};
        try{
            if(before!=null&&Book.person(before).toString().equals(Book.person(edit).toString())){leave.run();return;}
        }catch(Exception ignored){}
        confirm("放弃本次编辑？","未保存的修改会丢失。","放弃",leave);
    }
    void render(){
        startPage();status=null;
        if(edit!=null){editor();space(body,36);return;}
        if(pendingPage){pending();return;}
        if(tab==0)home();else if(tab==1)family();else settings();
        space(body,24);
        LinearLayout nav=row(shell);nav.setBackgroundColor(panel);pad(nav,0,7);
        String[] labels={"首页","家人","设置"};
        for(int i=0;i<3;i++){
            int index=i;int ink=i==tab?green:sub;
            LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);weight(nav,cell);
            cell.addView(new Artwork(this,labels[i],ink),lp(dp(26),dp(26)));space(cell,3);
            TextView caption=txt(labels[i],13,ink,i==tab);caption.setGravity(Gravity.CENTER);cell.addView(caption);click(cell,()->{tab=index;filter="";render();});
        }
    }
    void refreshEditor(){
        int y=scroll.getScrollY();render();ScrollView target=scroll;target.post(()->target.scrollTo(0,y));
    }
    void open(Person p){edit=p==null?new Person():Book.copy(p);render();}
    LinearLayout contact(LinearLayout v,Person p,String subtitle,String right){
        divide(v);LinearLayout r=row(v);pad(r,14,14);avatar(r,p,44);
        LinearLayout col=box(false);pad(col,12,0);weight(r,col);
        col.addView(txt(p.name,18,fg,true));
        if(!subtitle.isEmpty()){space(col,4);col.addView(txt(subtitle,14,sub,false));}
        r.addView(txt(right,17,green,true));click(r,()->open(p));return r;
    }
    String reason(Person p){
        for(Occurrence o:occurrences(p,today.getYear()))if(!o.warning.isEmpty())return o.date+" · "+o.warning;
        return p.pending();
    }
    void pending(){
        bar("待确认",()->{pendingPage=false;render();},null,null);
        hint("向本人确认后，点开家人可更改过生日习惯，或只调整某一年的日期。");
        LinearLayout v=card();
        for(Person p:book.people.values())if(!reason(p).isEmpty())contact(v,p,reason(p),"›");
        if(v.getChildCount()==0)hint("没有待确认的生日");
    }
    void home(){
        bar("岁岁念",null,"添加",()->open(null));
        body.addView(txt(today.getYear()+"年"+md(today),16,sub,false));space(body,16);
        List<Event> upcoming=homeBirthdays(book.people.values(),today);
        LinearLayout hero=card();hero.setBackground(rounded(mint,20));LinearLayout r=row(hero);pad(r,18,20);
        LinearLayout col=box(false);weight(r,col);r.addView(new Artwork(this,"蛋糕",dark?0xff357756:0xff296845),lp(dp(104),dp(104)));
        if(upcoming.isEmpty()){
            col.addView(txt("记下家人的生日",21,fg,true));space(col,10);
            col.addView(txt("只知道农历月日\n也可以先记下来",15,sub,false));space(body,20);
            button("＋  添加家人",()->open(null));hint("岁岁年年，不忘所念。");
        }else{
            Event e=upcoming.remove(0); Person p=e.first.person;
            col.addView(txt(p.name+"的生日",22,fg,true));space(col,5);
            long n=ChronoUnit.DAYS.between(today,e.first.date);
            LinearLayout count=row(col);
            if(n>0){
                count.addView(txt("还有 ",19,fg,false));count.addView(txt(""+n,43,green,true));count.addView(txt(" 天",19,fg,false));
            }else count.addView(txt("就是今天",29,green,true));
            space(col,6);col.addView(txt(eventLine(e),14,sub,false));
            if(!e.remind())col.addView(txt("仅记录 · 不提醒",13,sub,false));
            click(hero,()->open(p));
        }
        if(!upcoming.isEmpty()){
            heading("接下来的生日");LinearLayout v=card();
            int shown=0;
            for(Event e:upcoming){
                if(!expanded&&shown++>=3)break;
                long n=ChronoUnit.DAYS.between(today,e.first.date);
                contact(v,e.first.person,eventLine(e)+(e.remind()?"":" · 不提醒"),n==0?"今天":n+" 天");
            }
            if(upcoming.size()>3)item(v,expanded?"收起":"展开其余生日",expanded?"":"还有 "+(upcoming.size()-3)+" 人",()->{expanded=!expanded;render();});
        }
        int count=0;for(Person p:book.people.values())if(!reason(p).isEmpty())count++;
        if(count>0){space(body,16);item(card(),"待确认",count+" 人",()->{pendingPage=true;render();});}
        if(!book.people.isEmpty()&&!CalendarSync.allowed(this)){
            space(body,16);item(card(),"日历未授权","开启同步",()->sync(true));}
        else if(Storage.settings(this).getString("status","").startsWith("同步失败")){
            space(body,16);item(card(),"日历同步失败","重试",()->sync(true));}
    }
    String eventLine(Event e){
        LocalDate date=e.first.date;
        int delta=date.getYear()-today.getYear();
        String text=(delta==0?"":delta==1?"明年 ":date.getYear()+"年")+md(date);
        return text+" · "+(e.kinds==SOLAR?"公历生日":e.label());
    }
    void family(){
        bar("家人",null,"添加",()->open(null));
        EditText search=input(filter,"搜索称呼或关系",60);search.setSingleLine(true);
        pad(search,16,13);search.setBackground(rounded(panel,18));body.addView(search);space(body,16);
        LinearLayout v=card();
        Runnable fill=()->{
            v.removeAllViews();
            for(Person p:book.people.values()){
                if(!(p.name+p.relation).contains(filter))continue;
                String text=(p.solar==null?"":"公历"+p.solar.show(false,false))+
                    (p.known()==BOTH?" · ":"")+(p.lunar==null?"":"农历"+p.lunar.show(true,false));
                contact(v,p,text,"›");
            }
            if(v.getChildCount()==0){TextView t=txt(filter.isEmpty()?"点右上角 ＋ 添加家人":"没有匹配的家人",16,sub,false);pad(t,18,20);v.addView(t);}
        };
        search.addTextChangedListener(new TextWatcher(){
            public void onTextChanged(CharSequence s,int a,int b,int c){filter=s.toString();fill.run();}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable e){}
        });fill.run();
    }
    String rulesText(String list){
        StringJoiner join=new StringJoiner("、");
        for(String s:list.split(",")){
            String[] a=s.split("@");join.add((a[0].equals("0")?"当天":"提前"+a[0]+"天")+" "+a[1]);
        }
        return join.toString();
    }
    void editor(){
        Person p=edit;boolean existing=book.people.containsKey(p.id);
        bar(existing?"编辑家人":"添加家人",this::exitEdit,"保存",this::savePerson);
        LinearLayout v=card();LinearLayout face=row(v);pad(face,16,12);avatar(face,p,44);
        TextView name=txt(p.name.isEmpty()?"  填写称呼":"  "+p.name,18,p.name.isEmpty()?sub:fg,true);
        weight(face,name);face.addView(txt("修改头像",14,green,false));
        click(name,()->ask("称呼",p.name,"例如爸爸、奶奶",50,s->{Book.check(!s.isEmpty(),"请填写称呼");p.name=s;refreshEditor();}));
        name.setMinHeight(dp(48));Runnable photo=()->choose("头像",new String[]{"从相册选择","使用称呼首字"},i->{
            if(i==0)pick(PHOTO,"image/*");else{p.photo="";refreshEditor();}
        });click(face.getChildAt(0),photo);click(face.getChildAt(2),photo);
        item(v,"关系",p.relation.isEmpty()?"选填":p.relation,()->ask("关系",p.relation,"",30,s->{p.relation=s;refreshEditor();}));
        heading("出生日期");v=card();
        item(v,"录入方式",new String[]{"","公历转农历","农历转公历","分别填写"}[p.mode],()->choose("录入方式",
            new String[]{"公历转农历","农历转公历","分别填写，允许日期不一致"},i->changeMode(i+1)));
        dateItem(v,false);dateItem(v,true);
        if(p.known()==0)hint("出生年份可留空。只有月日时，先记录已知的生日。");
        if(p.lunar!=null){
            for(Occurrence o:occurrences(p,today.getYear()))if(o.kind==LUNAR&&o.date.getYear()==today.getYear()){
                TextView t=txt("今年的农历生日是 "+md(o.date),16,green,true);t.setBackground(rounded(mint,12));pad(t,14,12);
                LinearLayout.LayoutParams m=lp(MATCH_PARENT,WRAP_CONTENT);m.setMargins(dp(10),dp(6),dp(10),dp(10));v.addView(t,m);
            }
            if(p.lunar.y!=0)hint("生肖属"+animal(p.lunar.y)+" · 按农历出生年计算");
        }
        heading("日历与提醒");v=card();
        item(v,"过生日习惯",HABITS[p.habit],()->choose("平时过哪个生日？",HABITS,i->{p.habit=i;p.notify=-1;refreshEditor();}));
        item(v,"写入系统日历",p.known()==BOTH?"公历和农历":p.known()==SOLAR?"公历":p.known()==LUNAR?"农历":"等待填写",null);
        item(v,"生日提醒",p.known()==0?"等待填写":NOTIFY[p.mask()&p.known()],()->choose("提醒哪些生日？",new String[]{"跟随过生日习惯","不提醒","仅公历","仅农历","两者都提醒"},i->{p.notify=i-1;refreshEditor();}));
        item(v,"提醒时间",p.rules.isEmpty()?"跟随默认":"单独设置",()->rules(true));
        hint(rulesText(p.rules.isEmpty()?book.rules:p.rules));
        if(p.known()!=0){
            heading("今年和明年 · 点日期单独调整");LinearLayout dates=card();
            for(Occurrence o:occurrences(p,today.getYear())){
                String label=o.kind==SOLAR?"公历":"农历";
                String flag=p.overrides.containsKey(o.key)?" · 已确认":!o.warning.isEmpty()?" · 待确认":"";
                item(dates,label+flag,o.date.getYear()+"年"+md(o.date)+" "+o.ageText(),()->override(o));
                if(!o.warning.isEmpty()){
                    TextView warn=txt(o.warning+"，请向本人确认。",14,orange,false);pad(warn,16,8);dates.addView(warn);
                }
            }
        }
        heading("其他记录");LinearLayout notes=card();
        item(notes,"备注",p.note.isEmpty()?"选填":p.note,()->ask("备注",p.note,"",1000,s->{p.note=s;refreshEditor();}));
        item(notes,"礼物记录",p.gifts.isEmpty()?"选填":p.gifts,()->ask("礼物记录",p.gifts,"",3000,s->{p.gifts=s;refreshEditor();}));
        space(body,18);button("保存",this::savePerson);
        if(existing){space(body,16);item(card(),"删除家人","删除",()->confirm("删除"+p.name+"？","同时移除岁岁念为此人创建的日历事件。","删除",()->{
            Person old=book.people.remove(p.id);if(!persist()){book.people.put(old.id,old);return;}
            edit=null;render();sync(false);
        }));}
    }
    void changeMode(int mode){
        if(mode==edit.mode)return;
        Runnable change=()->{
            edit.mode=mode;
            if(mode==SOLAR)edit.lunar=null;
            if(mode==LUNAR)edit.solar=null;
            if(edit.known()!=0)edit.convert();
            edit.overrides.clear();refreshEditor();
        };
        if(mode!=BOTH&&edit.known()!=0)confirm("重新换算生日？","另一种日期将根据新的录入方式计算，单年调整也会清除。","继续",change);
        else change.run();
    }
    void dateItem(LinearLayout v,boolean lunar){
        DatePart part=lunar?edit.lunar:edit.solar;
        boolean auto=edit.mode==(lunar?SOLAR:LUNAR);
        String value=part==null?(auto?"待换算":"选择日期"):part.show(lunar,true);
        item(v,(lunar?"农历":"公历")+(auto&&part!=null?" · 自动换算":""),value,()->{
            if(auto){
                choose("此项由另一日期换算",new String[]{"改用"+(lunar?"农历":"公历")+"录入","分别填写"},i->changeMode(i==1?BOTH:lunar?LUNAR:SOLAR));
            }else datePicker(lunar,part);
        });
    }
    NumberPicker wheel(LinearLayout row,int max,int initial,String[] labels){
        NumberPicker w=new NumberPicker(this);w.setMinValue(1);w.setMaxValue(max);
        if(labels!=null)w.setDisplayedValues(labels);
        w.setValue(initial);w.setWrapSelectorWheel(true);weight(row,w);return w;
    }
    void datePicker(boolean lunar,DatePart part){
        LinearLayout v=box(false);pad(v,18,6);
        EditText year=input(part==null||part.y==0?"":""+part.y,"出生年份（不知道可留空）",4);
        year.setInputType(InputType.TYPE_CLASS_NUMBER);v.addView(year);
        LinearLayout r=row(v);
        String[] monthNames=new String[12],dayNames=new String[lunar?30:31];
        for(int i=1;i<=12;i++)monthNames[i-1]=(lunar?MONTHS[i]:""+i)+"月";
        for(int i=1;i<=dayNames.length;i++)dayNames[i-1]=lunar?day(i):i+"日";
        NumberPicker month=wheel(r,12,part==null?1:Math.abs(part.m),monthNames);
        NumberPicker date=wheel(r,dayNames.length,part==null?1:part.d,dayNames);
        CheckBox leap=new CheckBox(this);leap.setText("闰月");leap.setChecked(part!=null&&part.m<0);if(lunar)v.addView(leap);
        TextView error=txt("",14,orange,false);v.addView(error);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(lunar?"农历生日":"公历生日").setView(v).setNegativeButton("取消",null).setPositiveButton("确定",null).show();
        dialog.getButton(-1).setOnClickListener(x->{
            month.clearFocus();date.clearFocus();
            try{
                int y=year.length()==0?0:Integer.parseInt(year.getText().toString());
                DatePart selected=new DatePart(y,month.getValue()*(leap.isChecked()?-1:1),date.getValue());
                selected.asSolar(lunar);
                Runnable apply=()->{
                    if(lunar)edit.lunar=selected;else edit.solar=selected;
                    edit.convert();edit.overrides.clear();dialog.dismiss();refreshEditor();
                };
                if(edit.overrides.isEmpty())apply.run();else confirm("修改原始生日？","所有单年日期调整将清除。","继续",apply);
            }catch(Exception e){error.setText(e.getMessage());}
        });
    }
    void override(Occurrence o){
        choose(o.date.getYear()+"年 · "+o.label(),new String[]{"确认当前日期","仅修改这一年的日期","恢复默认换算"},i->{
            if(i==1){
                LocalDate d=o.date;
                DatePickerDialog dp=new DatePickerDialog(this,(v,y,m,day)->{
                    edit.overrides.put(o.key,LocalDate.of(y,m+1,day));refreshEditor();
                },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
                dp.getDatePicker().setMinDate(LocalDate.of(d.getYear(),1,1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                dp.getDatePicker().setMaxDate(LocalDate.of(d.getYear(),12,31).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                dp.show();return;
            }
            if(i==0)edit.overrides.put(o.key,o.date);else edit.overrides.remove(o.key);
            refreshEditor();
        });
    }
    boolean persist(){
        try{Storage.save(this,book);return true;}
        catch(IOException e){info("保存失败","请检查存储空间。"+e.getMessage());return false;}
    }
    void savePerson(){
        if(edit.name.isEmpty()){toast("请先填写称呼");return;}
        try{edit.convert();}catch(Exception e){toast(e.getMessage());return;}
        for(Person other:book.people.values()){
            if(!other.id.equals(edit.id)&&edit.name.equals(other.name)&&
                (same(edit.solar,other.solar)||same(edit.lunar,other.lunar))){
                confirm("已有相同称呼和生日","确定是两位不同的家人吗？","仍然保存",this::commitPerson);return;
            }
        }
        commitPerson();
    }
    boolean same(DatePart a,DatePart b){return a!=null&&b!=null&&a.m==b.m&&a.d==b.d&&(a.y==b.y||a.y==0||b.y==0);}
    void commitPerson(){
        Person old=book.people.put(edit.id,edit);
        if(!persist()){if(old==null)book.people.remove(edit.id);else book.people.put(edit.id,old);return;}
        edit=null;filter="";render();
        if(CalendarSync.allowed(this))sync(true);
        else if(!Storage.settings(this).getBoolean("asked",false)){
            confirm("已保存，写入手机日历？","授权后，岁岁念会创建本地日历，自动维护今年和明年的生日与提醒。","授权",()->sync(true));
        }else toast("已保存在本机，日历未授权");
    }
    void sync(boolean explicit){
        if(!CalendarSync.allowed(this)){
            if(explicit){
                Storage.settings(this).edit().putBoolean("asked",true).apply();
                requestPermissions(new String[]{Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR},21);
            }return;
        }
        UpdateJob.schedule(this);
        if(status!=null)status.setText("正在同步…");
        Context app=getApplicationContext();
        UpdateJob.queue.execute(()->{
            String msg=CalendarSync.run(app);
            runOnUiThread(()->{if(!isDestroyed()){updateStatus();if(explicit)toast(msg);}});
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){
        super.onRequestPermissionsResult(code,perms,results);
        if(code==22){
            if(LocalAlerts.permission(this))setLocal(true);
            else toast("通知未开启，提醒方式未更改");
            return;
        }
        if(CalendarSync.allowed(this))sync(true);
        else confirm("未开启日历权限","家人资料已保存在本机。可在应用权限中开启日历读写，再回来同步。","应用设置",()->
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
    }
    void updateStatus(){
        if(status==null)return;
        status.setText(CalendarSync.allowed(this)?Storage.settings(this).getString("status","等待同步"):"日历权限未开启，当前仅保存在本机");
    }
    void setLocal(boolean local){
        if(local&&!CalendarSync.allowed(this)){toast("请先授权同步系统日历");sync(true);return;}
        if(local&&!LocalAlerts.permission(this)){
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED&&!Storage.settings(this).getBoolean("notified",false)){
                Storage.settings(this).edit().putBoolean("notified",true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},22);
            }else confirm("需要通知权限","请开启岁岁念的生日通知，再选择由岁岁念提醒。","去设置",()->
                startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName())));
            return;
        }
        Storage.settings(this).edit().putBoolean("local",local).apply();render();sync(true);
    }
    void settings(){
        bar("设置",null,null,null);
        heading("系统日历");LinearLayout v=card();
        item(v,"家人生日",CalendarSync.allowed(this)?"立即同步":"授权同步",()->sync(true));
        status=txt("",14,sub,false);pad(status,16,12);v.addView(status);updateStatus();
        item(v,"日历标题","自定义",()->ask("日历标题",book.template,"保留 {称呼}，可选 {年龄} 和 {日期}。清空恢复默认。",100,s->{
            Book.check(s.isEmpty()||s.contains("{称呼}"),"请保留 {称呼}");
            String old=book.template;book.template=s.isEmpty()?TEMPLATE:s;
            if(persist()){render();sync(false);}else book.template=old;
        }));
        hint("示例  "+book.template.replace("{称呼}","爸爸").replace("{年龄}","56岁").replace("{日期}","农历八月初六"));
        heading("提醒");v=card();
        boolean local=LocalAlerts.enabled(this);
        item(v,"提醒方式",local?"岁岁念":"系统日历",()->choose("只由一方发送通知",new String[]{"手机系统日历（默认）","岁岁念，日历仅标记"},i->setLocal(i==1)));
        if(local&&!LocalAlerts.permission(this))item(v,"通知未开启","检查设置",()->setLocal(true));
        if(local&&!LocalAlerts.exact(this))item(v,"提醒可能延迟","允许准时提醒",()->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
            catch(ActivityNotFoundException e){toast("请在系统设置中开启闹钟和提醒权限");}
        });
        item(v,"默认提醒时间","编辑",()->rules(false));hint(rulesText(book.rules));
        hint(local?"由岁岁念提醒。请保留日历和通知权限，允许后台运行。":"通知由手机日历发送。请开启系统日历通知，并确保“岁岁念 · 家人生日”日历可见。");
        heading("本地备份");v=card();
        item(v,"导出备份",book.people.size()+" 人",()->pick(EXPORT,"application/json"));
        item(v,"恢复备份","选择文件",()->pick(IMPORT,"*/*"));
        hint("备份包括头像、备注和提醒设置，为未加密的 JSON 文件，请妥善保存。");
        heading("关于");v=card();item(v,"外观","跟随系统",null);
        item(v,"岁岁念",BuildConfig.VERSION_NAME,()->info("岁岁念","岁岁年年，不忘所念。\n\n无需联网。仅维护本应用创建的日历事件。跨年后后台任务和打开应用时会检查日期。\n\n农历换算采用 6tail lunar-java 1.8.2（MIT）。"));
        item(v,"开源组件许可","MIT",()->{
            try(InputStream in=getAssets().open("LICENSE-lunar.txt")){info("lunar-java",readText(in));}catch(IOException ignored){}
        });
    }
    void rules(boolean individual){
        String stored=individual&&!edit.rules.isEmpty()?edit.rules:book.rules;
        List<String> list=new ArrayList<>(Arrays.asList(stored.split(",")));
        LinearLayout v=box(false);pad(v,12,4);
        Runnable fill=new Runnable(){
            public void run(){
                v.removeAllViews();
                for(String s:new ArrayList<>(list)){
                    LinearLayout row=row(v);TextView label=txt(rulesText(s),16,fg,false);label.setMinHeight(dp(48));pad(label,10,6);weight(row,label);
                    click(label,()->ruleTime(list,s,this));
                    if(list.size()>1){
                        TextView del=txt("移除",15,orange,false);pad(del,10,12);row.addView(del);click(del,()->{list.remove(s);run();});
                    }
                }
                if(list.size()<5){
                    TextView add=txt("＋ 添加提醒",16,green,true);pad(add,10,15);v.addView(add);click(add,()->ruleTime(list,null,this));
                }
            }
        };
        fill.run();
        new AlertDialog.Builder(this).setTitle(individual?"个人提醒":"默认提醒").setView(v)
            .setPositiveButton("确定",(d,i)->setRules(individual,String.join(",",list))).setNegativeButton("取消",null)
            .setNeutralButton(individual?"跟随默认":"恢复默认",(d,i)->setRules(individual,individual?"":DEFAULT_RULES)).show();
    }
    void setRules(boolean individual,String value){
        if(individual){edit.rules=value;refreshEditor();}
        else{String prev=book.rules;book.rules=value;if(persist()){render();sync(false);}else book.rules=prev;}
    }
    void ruleTime(List<String> list,String old,Runnable fill){
        String[] parts=(old==null?"3@09:00":old).split("@");LocalTime t=LocalTime.parse(parts[1]);
        ask("提前几天",parts[0],"0 表示生日当天，最多提前 365 天",3,s->{
            Book.check(s.matches("[0-9]{1,3}")&&Integer.parseInt(s)<=365,"请输入 0 到 365 的数字");
            new TimePickerDialog(this,(picker,h,m)->{
                String value=Integer.parseInt(s)+"@"+LocalTime.of(h,m);
                if(list.contains(value)){toast("这个时间已设置");return;}
                if(old!=null)list.set(list.indexOf(old),value);else list.add(value);fill.run();
            },t.getHour(),t.getMinute(),true).show();
        });
    }
    void pick(int code,String type){
        Intent it=new Intent(code==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType(type).addCategory(Intent.CATEGORY_OPENABLE);
        if(code==EXPORT)it.putExtra(Intent.EXTRA_TITLE,"岁岁念-"+today+".json");
        try{startActivityForResult(it,code);}catch(ActivityNotFoundException e){toast("未找到系统文件选择器");}
    }
    static String readText(InputStream in)throws IOException{
        if(in==null)throw new IOException();
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;
        while((n=in.read(buf))!=-1){
            if(bytes.size()+n>Book.MAX_BYTES)throw new IOException("备份太大");
            bytes.write(buf,0,n);
        }
        return bytes.toString("UTF-8");
    }
    String photo(Uri uri)throws Exception{
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
        if(o.outWidth<=0||o.outHeight<=0)throw new IOException();
        o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>400)o.inSampleSize*=2;
        o.inJustDecodeBounds=false;
        Bitmap image;
        try(InputStream in=getContentResolver().openInputStream(uri)){image=BitmapFactory.decodeStream(in,null,o);}
        ByteArrayOutputStream b=new ByteArrayOutputStream();image.compress(Bitmap.CompressFormat.JPEG,80,b);
        return android.util.Base64.encodeToString(b.toByteArray(),android.util.Base64.NO_WRAP);
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            if(code==PHOTO&&edit!=null){edit.photo=photo(uri);refreshEditor();}
            if(code==EXPORT){
                try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                    Objects.requireNonNull(out).write(book.encode().getBytes(StandardCharsets.UTF_8));
                }
                toast("备份已导出");
            }
            if(code==IMPORT){
                Book restored;
                try(InputStream in=getContentResolver().openInputStream(uri)){restored=Book.parse(readText(in));}
                confirm("恢复 "+restored.people.size()+" 位家人的资料？","将替换本机 "+book.people.size()+" 位家人的资料与设置，同步后也会替换岁岁念创建的日历事件。建议先导出当前备份。","替换并恢复",()->{
                    Book old=book;book=restored;if(!persist()){book=old;return;}
                    render();sync(true);
                });
            }
        }catch(Exception ex){info("操作失败","请检查文件格式、文件大小和存储权限。原有家人记录未被替换。");}
    }
}
