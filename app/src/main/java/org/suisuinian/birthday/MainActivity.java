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
    int listPosition;
    String filter="";
    TextView status;
    LocalDate today;
    static final int EXPORT=11,IMPORT=12,PHOTO=13;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{book=Storage.load(this);}
        catch(Exception e){info("无法读取资料","为保护原有记录，已停止写入。请先检查设备存储空间。");return;}
        today=LocalDate.now();
        if(state!=null){tab=state.getInt("tab");pendingPage=state.getBoolean("pending");expanded=state.getBoolean("expanded");filter=state.getString("filter","");listPosition=state.getInt("position");edit=Draft.restore(state);}
        render();
        if(CalendarSync.allowed(this))sync(false);
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("tab",tab);out.putBoolean("pending",pendingPage);out.putBoolean("expanded",expanded);out.putString("filter",filter);
        out.putInt("position",edit==null&&scroll!=null?scroll.getScrollY():listPosition);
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
        else if(pendingPage){pendingPage=false;listPosition=0;render();}
        else if(tab!=0){tab=0;listPosition=0;filter="";render();}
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
        if(pendingPage){pending();restoreList();return;}
        if(tab==0)home();else if(tab==1)family();else settings();
        restoreList();space(body,24);
        LinearLayout nav=row(shell);nav.setBackgroundColor(panel);pad(nav,0,7);
        String[] labels={"首页","家人","设置"};
        for(int i=0;i<3;i++){
            int index=i;int ink=i==tab?green:sub;
            LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);weight(nav,cell);
            Artwork icon=new Artwork(this,labels[i],ink);pad(icon,0,3);
            if(i==tab)icon.setBackground(rounded(mint,16));
            cell.setSelected(i==tab);cell.addView(icon,lp(dp(58),dp(31)));space(cell,3);
            TextView caption=txt(labels[i],13,ink,i==tab);caption.setGravity(Gravity.CENTER);cell.addView(caption);click(cell,()->{tab=index;listPosition=0;filter="";render();});
        }
    }
    void restoreList(){
        if(listPosition>0){
            int y=listPosition;ScrollView target=scroll;
            target.post(()->target.scrollTo(0,y));
        }
    }
    void refreshEditor(){
        int y=scroll.getScrollY();render();ScrollView target=scroll;target.post(()->target.scrollTo(0,y));
    }
    void open(Person p){
        listPosition=scroll.getScrollY();
        edit=p==null?new Person():Book.copy(p);render();}
    LinearLayout contact(LinearLayout v,Person p,String subtitle,String right){
        divide(v,70);LinearLayout r=row(v);pad(r,14,13);avatar(r,p,44);
        LinearLayout col=box(false);pad(col,12,0);weight(r,col);
        TextView title=txt(p.name,17,fg,true);
        title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);col.addView(title);
        if(!subtitle.isEmpty()){space(col,4);col.addView(txt(subtitle,14,sub,false));}
        if(right.equals("›"))chevron(r);
        else r.addView(txt(right,17,green,true));
        click(r,()->open(p));return r;
    }
    String reason(Person p){
        for(Occurrence o:occurrences(p,today.getYear()))if(!o.warning.isEmpty())return o.date+" · "+o.warning;
        return p.pending();
    }
    void pending(){
        bar("待确认",()->{pendingPage=false;listPosition=0;render();},null,null);
        hint("向本人确认后，点开家人可更改过生日习惯，或只调整某一年的日期。");
        LinearLayout v=card();
        for(Person p:book.people.values())if(!reason(p).isEmpty())contact(v,p,reason(p),"›");
        if(v.getChildCount()==0)hint("没有待确认的生日");
    }
    String weekday(LocalDate date){
        return "周"+"一二三四五六日".charAt(date.getDayOfWeek().getValue()-1);
    }
    void home(){
        bar("岁岁念",null,"添加",()->open(null));
        LinearLayout dateRow=row(body);pad(dateRow,3,0);
        String stamp=today.getYear()+"年"+md(today)+"  "+weekday(today);
        String lunar="农历"+toLunar(today).show(true,false);
        if(compact()){
            dateRow.setOrientation(LinearLayout.VERTICAL);
            dateRow.addView(txt(stamp,15,sub,false));space(dateRow,4);
        }else weight(dateRow,txt(stamp,15,sub,false));
        dateRow.addView(txt(lunar,14,sub,false));space(body,16);
        List<Event> upcoming=homeBirthdays(book.people.values(),today);
        LinearLayout hero=card();hero.setBackground(rounded(mint,22));
        pad(hero,compact()?16:20,18);
        LinearLayout r=row(hero);
        LinearLayout col=box(false);weight(r,col);
        int side=compact()?82:Math.min(116,getResources().getConfiguration().screenWidthDp/4+12);
        Artwork cake=new Artwork(this,"蛋糕",dark?0xff438c68:0xff236140);
        r.addView(cake,lp(dp(side),dp(side)));
        if(upcoming.isEmpty()){
            col.addView(txt("记下家人的生日",21,fg,true));space(col,10);
            col.addView(txt("只记得农历月日也可以，年份以后再补。",15,sub,false));
            space(body,20);button("添加第一位家人",()->open(null));
        }else{
            Event e=upcoming.remove(0);Person p=e.first.person;
            TextView title=txt(p.name+"的生日",21,fg,true);
            title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);col.addView(title);
            long n=ChronoUnit.DAYS.between(today,e.first.date);
            space(col,4);
            if(n>0){
                TextView count=txt("还有 "+n+" 天",18,green,true);
                SpannableString label=new SpannableString(count.getText());
                label.setSpan(new android.text.style.RelativeSizeSpan(compact()?1.85f:2.4f),3,label.length()-2,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                count.setText(label);count.setSingleLine(true);
                count.setAutoSizeTextTypeUniformWithConfiguration(11,19,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                count.setMinHeight(dp(compact()?49:59));col.addView(count);
            }else{space(col,4);col.addView(txt("就是今天",29,green,true));}
            TextView date=txt(eventLine(e),15,dark?0xffc3e7d5:0xff315846,false);
            LinearLayout footer=compact()?hero:col;
            space(footer,6);footer.addView(date);
            if(!e.remind()){space(footer,4);footer.addView(txt("仅记录，不提醒",13,sub,false));}
            click(hero,()->open(p));
        }
        if(!upcoming.isEmpty()){
            heading("接下来的生日");LinearLayout v=card();
            int shown=0;
            for(Event e:upcoming){
                if(!expanded&&shown++>=3)break;
                long n=ChronoUnit.DAYS.between(today,e.first.date);
                contact(v,e.first.person,eventLine(e)+(e.remind()?"":"  不提醒"),n==0?"今天":n+" 天");
            }
            if(upcoming.size()>3){
                divide(v);
                TextView more=txt(expanded?"收起":"再看 "+(upcoming.size()-3)+" 位家人",15,green,true);
                more.setGravity(Gravity.CENTER);more.setMinHeight(dp(50));v.addView(more);
                click(more,()->{listPosition=expanded?0:scroll.getScrollY();expanded=!expanded;render();});
            }
        }
        int count=0;for(Person p:book.people.values())if(!reason(p).isEmpty())count++;
        if(count>0){
            space(body,16);LinearLayout check=row(card());pad(check,15,15);
            check.addView(new Artwork(this,"确认",orange),lp(dp(21),dp(21)));
            TextView prompt=txt("待确认的生日",16,fg,false);pad(prompt,10,0);
            weight(check,prompt);check.addView(txt(count+" 人",15,sub,false));chevron(check);
            click(check,()->{listPosition=0;pendingPage=true;render();});
        }
        if(!book.people.isEmpty()&&!CalendarSync.allowed(this)){
            space(body,16);item(card(),"日历未授权","开启同步",()->sync(true));}
        else if(Storage.settings(this).getString("status","").startsWith("同步失败")){
            space(body,16);item(card(),"日历同步失败","重试",()->sync(true));}
    }
    String eventLine(Event e){
        LocalDate date=e.first.date;
        int delta=date.getYear()-today.getYear();
        String text=(delta==0?"":delta==1?"明年 ":date.getYear()+"年")+md(date);
        String type=e.kinds==SOLAR?"公历生日":e.label();
        String first=text+" "+weekday(date);
        return first+(compact()||delta>0?"\n":"   ")+type;
    }
    void family(){
        bar("家人",null,"添加",()->open(null));
        LinearLayout bar=row(card());bar.setPadding(dp(15),0,dp(2),0);
        bar.addView(new Artwork(this,"搜索",sub),lp(dp(21),dp(21)));
        EditText search=input(filter,"搜索称呼或关系",60);search.setSingleLine(true);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        pad(search,10,12);search.setBackground(null);search.setMinHeight(dp(52));weight(bar,search);
        Artwork clear=new Artwork(this,"清空",sub);pad(clear,14,14);clear.setContentDescription("清空搜索");
        bar.addView(clear,lp(dp(48),dp(48)));click(clear,()->search.setText(""));
        TextView total=txt("",14,sub,false);pad(total,4,12);body.addView(total);
        LinearLayout v=card();
        Runnable fill=()->{
            v.removeAllViews();clear.setVisibility(filter.isEmpty()?View.INVISIBLE:View.VISIBLE);
            int hits=0;
            for(Person p:book.people.values()){
                if(!(p.name+p.relation).toLowerCase(Locale.ROOT).contains(filter.trim().toLowerCase(Locale.ROOT)))continue;
                hits++;
                String text=(p.solar==null?"":"公历"+p.solar.show(false,false))+
                    (p.known()==BOTH?" · ":"")+(p.lunar==null?"":"农历"+p.lunar.show(true,false));
                contact(v,p,text,"›");
            }
            total.setText(filter.isEmpty()?hits+" 位家人":"找到 "+hits+" 位家人");
            if(v.getChildCount()==0){TextView t=txt(filter.isEmpty()?"点右上角 ＋ 添加家人":"没有匹配的家人",16,sub,false);pad(t,18,20);v.addView(t);}
        };
        search.addTextChangedListener(new TextWatcher(){
            public void onTextChanged(CharSequence s,int a,int b,int c){filter=s.toString();listPosition=0;scroll.scrollTo(0,0);fill.run();}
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
    void reminderRow(LinearLayout panel,boolean individual){
        String custom=individual?edit.rules:"";
        String summary=custom.isEmpty()?book.rules:custom;
        String choice=individual?(custom.isEmpty()?"跟随默认":"单独设置"):"编辑";
        item(panel,individual?"提醒时间":"默认提醒时间",choice,()->rules(individual));
        String[] times=summary.split(",");
        LinearLayout table=box(false);
        table.setPadding(dp(16),0,dp(16),dp(10));
        panel.addView(table);
        for(String part:times){
            String[] fields=part.split("@");
            String when=fields[0].equals("0")?"生日当天":"提前 "+fields[0]+" 天";
            LinearLayout row=row(table);pad(row,0,4);
            weight(row,txt(when,14,sub,false));
            TextView time=txt(fields[1],15,fg,false);time.setFontFeatureSettings("tnum");row.addView(time);
        }
        click(table,()->rules(individual));
    }
    void editor(){
        Person p=edit;boolean existing=book.people.containsKey(p.id);
        bar(existing?"编辑家人":"添加家人",this::exitEdit,"保存",this::savePerson);
        LinearLayout v=card();LinearLayout face=row(v);pad(face,16,10);avatar(face,p,48);
        TextView name=txt(p.name.isEmpty()?"填写称呼":p.name,18,p.name.isEmpty()?sub:fg,true);
        name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);pad(name,12,0);
        weight(face,name);TextView photoAction=txt("修改头像",14,green,false);
        photoAction.setMinHeight(dp(48));face.addView(photoAction);
        click(name,()->ask("称呼",p.name,"例如爸爸、奶奶",50,s->{Book.check(!s.isEmpty(),"请填写称呼");p.name=s;refreshEditor();}));
        name.setMinHeight(dp(48));Runnable photo=()->choose("头像",new String[]{"从相册选择","使用称呼首字"},i->{
            if(i==0)pick(PHOTO,"image/*");else{p.photo="";refreshEditor();}
        });View portrait=face.getChildAt(0);portrait.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        portrait.setContentDescription("选择头像");click(portrait,photo);click(photoAction,photo);
        item(v,"关系",p.relation.isEmpty()?"选填":p.relation,()->ask("关系",p.relation,"",30,s->{p.relation=s;refreshEditor();}));
        heading("出生日期");v=card();
        segments(v,new String[]{"填公历","填农历","分别填"},p.mode-1,i->changeMode(i+1));
        if(p.mode==LUNAR){dateItem(v,true);dateItem(v,false);}
        else {dateItem(v,false);dateItem(v,true);}
        if(p.mode==BOTH)detail(v,"两个日期可以分别填写，互不换算。");
        else if(p.known()==0)detail(v,"只记得月日也能保存。填入出生年份后自动换算。");
        else if(p.known()!=BOTH)detail(v,"补上出生年份，就能换算另一种日期。");
        if(p.lunar!=null){
            for(Occurrence o:occurrences(p,today.getYear()))if(o.kind==LUNAR&&o.date.getYear()==today.getYear()){
                TextView t=txt("今年农历生日　"+md(o.date)+" "+weekday(o.date)+(o.warning.isEmpty()?"":"（待确认）"),16,green,true);t.setBackground(rounded(mint,12));pad(t,14,12);
                LinearLayout.LayoutParams m=lp(MATCH_PARENT,WRAP_CONTENT);m.setMargins(dp(10),dp(6),dp(10),dp(10));v.addView(t,m);
            }
            if(p.lunar.y!=0)hint("生肖属"+animal(p.lunar.y)+" · 按农历出生年计算");
        }
        heading("日历与提醒");v=card();
        item(v,"过生日习惯",HABITS[p.habit],()->choose("平时过哪个生日？",HABITS,i->{if(p.habit!=i){p.habit=i;p.notify=-1;refreshEditor();}}));
        item(v,"写入系统日历",p.known()==BOTH?"公历和农历":p.known()==SOLAR?"公历":p.known()==LUNAR?"农历":"等待填写",null);
        item(v,"生日提醒",p.known()==0?"等待填写":NOTIFY[p.mask()&p.known()],()->choose("提醒哪些生日？",new String[]{"跟随过生日习惯","不提醒","仅公历","仅农历","两者都提醒"},i->{p.notify=i-1;refreshEditor();}));
        reminderRow(v,true);
        if(p.known()!=0){
            heading("今年和明年");LinearLayout dates=card();
            for(Occurrence o:occurrences(p,today.getYear())){
                String label=o.kind==SOLAR?"公历":"农历";
                String flag=p.overrides.containsKey(o.key)?" · 已确认":!o.warning.isEmpty()?" · 待确认":"";
                item(dates,label+flag,o.date.getYear()+"年"+md(o.date)+" "+o.ageText(),()->override(o));
                if(!o.warning.isEmpty()){
                    TextView warn=txt(o.warning+"，请向本人确认。",14,orange,false);pad(warn,16,8);dates.addView(warn);
                }
            }
            hint("点选日期可单独调整这一年的生日。");
        }
        heading("其他记录");LinearLayout notes=card();
        item(notes,"备注",p.note.isEmpty()?"选填":p.note,()->ask("备注",p.note,"",1000,s->{p.note=s;refreshEditor();}));
        item(notes,"礼物记录",p.gifts.isEmpty()?"选填":p.gifts,()->ask("礼物记录",p.gifts,"",3000,s->{p.gifts=s;refreshEditor();}));
        space(body,18);button("保存",this::savePerson);
        if(existing){
            space(body,16);TextView remove=txt("删除家人",16,dark?0xffffada6:0xffae352c,false);
            remove.setGravity(Gravity.CENTER);remove.setMinHeight(dp(50));body.addView(remove);
            click(remove,()->confirm("删除"+p.name+"？","同时移除岁岁念为此人创建的日历事件。","删除",()->{
            Person old=book.people.remove(p.id);if(!persist()){book.people.put(old.id,old);return;}
            edit=null;render();sync(false);
        }));}
    }
    void changeMode(int mode){
        if(mode==edit.mode)return;
        if(mode!=BOTH && edit.known()!=0 && (edit.known()&mode)==0){
            // Keep the old date until its replacement is valid and confirmed.
            datePicker(mode==LUNAR,null,mode);
            return;
        }
        applyDateChange(edit.datesAfter(mode,edit.solar,edit.lunar),null);
    }
    void applyDateChange(Person candidate,AlertDialog picker){
        int lost=edit.overrides.size()-candidate.overrides.size();
        boolean replace=edit.mode!=candidate.mode&&candidate.mode!=BOTH&&edit.known()!=0
                && (!Person.sameDay(edit.solar,candidate.solar)||!Person.sameDay(edit.lunar,candidate.lunar)
                || (edit.solar!=null&&candidate.solar!=null&&edit.solar.y!=candidate.solar.y)
                || (edit.lunar!=null&&candidate.lunar!=null&&edit.lunar.y!=candidate.lunar.y));
        Runnable apply=()->{
            edit.applyDates(candidate);
            if(picker!=null)picker.dismiss();
            refreshEditor();
        };
        if(!replace&&lost==0){apply.run();return;}
        String text=replace?"切换后会按新日期重新换算。想保留不同的日期，请选「分别填」。":"";
        if(lost>0)text+=(replace?"\n":"")+"这次修改会清除 "+lost+" 条关联的单年调整。";
        confirm("修改出生日期？",text,"继续",apply);
    }
    void dateItem(LinearLayout v,boolean lunar){
        DatePart part=lunar?edit.lunar:edit.solar;
        boolean auto=edit.mode==(lunar?SOLAR:LUNAR);
        String value=part==null?(auto?"待换算":"选择日期"):part.show(lunar,true);
        String label=(lunar?"农历":"公历")+(auto&&part!=null?"（换算）":"");
        if(!auto)item(v,label,value,()->datePicker(lunar,part,edit.mode));
        else if(part!=null)item(v,label,value,null);
    }
    NumberPicker wheel(LinearLayout row,int max,int initial,String[] labels){
        NumberPicker w=new NumberPicker(this);w.setMinValue(1);w.setMaxValue(max);
        if(labels!=null)w.setDisplayedValues(labels);
        w.setValue(initial);w.setWrapSelectorWheel(true);weight(row,w);return w;
    }
    void datePicker(boolean lunar,DatePart part,int mode){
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
                Person candidate=edit.datesAfter(mode,lunar?edit.solar:selected,lunar?selected:edit.lunar);
                applyDateChange(candidate,dialog);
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
        if(edit.name.isEmpty()){ask("称呼","","例如爸爸、奶奶",50,s->{Book.check(!s.isEmpty(),"请填写称呼");edit.name=s;refreshEditor();});return;}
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
        edit=null;filter="";listPosition=0;render();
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
        status=txt("",14,sub,false);status.setPadding(dp(16),0,dp(16),dp(12));v.addView(status);updateStatus();
        item(v,"日历标题","自定义",()->ask("日历标题",book.template,"保留 {称呼}，可选 {年龄} 和 {日期}。清空恢复默认。",100,s->{
            Book.check(s.isEmpty()||s.contains("{称呼}"),"请保留 {称呼}");
            String old=book.template;book.template=s.isEmpty()?TEMPLATE:s;
            if(persist()){render();sync(false);}else book.template=old;
        }));
        detail(v,"示例  "+book.template.replace("{称呼}","爸爸").replace("{年龄}","56岁").replace("{日期}","农历八月初六"));
        heading("提醒");v=card();
        boolean local=LocalAlerts.enabled(this);
        item(v,"提醒方式",local?"岁岁念":"系统日历",()->choose("只由一方发送通知",new String[]{"手机系统日历（默认）","岁岁念，日历仅标记"},i->setLocal(i==1)));
        if(local&&!LocalAlerts.permission(this))item(v,"通知未开启","检查设置",()->setLocal(true));
        if(local&&!LocalAlerts.exact(this))item(v,"提醒可能延迟","允许准时提醒",()->{
            try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
            catch(ActivityNotFoundException e){toast("请在系统设置中开启闹钟和提醒权限");}
        });
        reminderRow(v,false);
        hint(local?"请开启通知并允许岁岁念在后台运行。":"请开启手机日历的通知，并显示「岁岁念 · 家人生日」。");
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
        ask("提前几天",parts[0],"0 表示生日当天，最多提前 365 天",3,true,s->{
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
