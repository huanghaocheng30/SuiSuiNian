package org.suisuinian.birthday;

import android.Manifest;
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
import static org.suisuinian.birthday.R.drawable.*;
import static android.view.ViewGroup.LayoutParams.*;

public class MainActivity extends Ui {
    Book book;
    int tab,category,listPosition,detailPosition,editorPosition;
    Person edit;
    String detailId,filter="";
    boolean expanded;
    LocalDate today;
    Bitmap illustration;
    EditText nameField;
    Runnable updateStatus;
    static final int EXPORT=11,IMPORT=12,PHOTO=13;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        try{book=Storage.load(this);}
        catch(Exception e){info("无法读取资料","为保护原有记录，已停止写入。请先检查设备存储空间。");return;}
        today=LocalDate.now();
        if(state!=null){
            tab=state.getInt("tab");category=state.getInt("category");expanded=state.getBoolean("expanded");
            filter=state.getString("filter","");listPosition=state.getInt("position");
            detailId=state.getString("detail");if(!book.people.containsKey(detailId))detailId=null;
            detailPosition=state.getInt("detailPosition");editorPosition=state.getInt("editorPosition");
            edit=Draft.restore(state);
        }
        render();
        if(CalendarSync.allowed(this))sync(false);
    }
    void rememberPosition(){
        if(scroll==null)return;
        if(edit!=null)editorPosition=scroll.getScrollY();
        else if(detailId!=null)detailPosition=scroll.getScrollY();
        else listPosition=scroll.getScrollY();
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);rememberPosition();
        out.putInt("tab",tab);out.putInt("category",category);out.putBoolean("expanded",expanded);
        out.putString("filter",filter);out.putInt("position",listPosition);out.putString("detail",detailId);
        out.putInt("detailPosition",detailPosition);out.putInt("editorPosition",editorPosition);
        if(edit!=null)Draft.save(out,edit);
    }
    private final Handler clock=new Handler(Looper.getMainLooper());
    private final Runnable tick=new Runnable(){
        public void run(){
            if(!LocalDate.now().equals(today)){
                today=LocalDate.now();rememberPosition();render();sync(false);
            }else refreshStatus();
            clock.postDelayed(this,60000-System.currentTimeMillis()%60000);
        }
    };
    @Override protected void onResume(){
        super.onResume();if(book==null)return;
        tick.run();
        if(tab==2&&LocalAlerts.enabled(this))sync(false);
    }
    @Override protected void onPause(){clock.removeCallbacks(tick);super.onPause();}
    @Override public void onBackPressed(){
        if(edit!=null)exitEdit();
        else if(detailId!=null){detailId=null;render();}
        else if(tab!=0)switchTab(0);
        else super.onBackPressed();
    }
    void exitEdit(){
        Person before=book.people.get(edit.id);
        Runnable leave=()->{edit=null;render();};
        if(before==null){before=new Person();before.id=edit.id;}
        try{
            if(Book.person(before).toString().equals(Book.person(edit).toString())){leave.run();return;}
        }catch(Exception ignored){}
        confirm("放弃本次编辑？","未保存的修改会丢失。","放弃",leave);
    }
    void switchTab(int index){
        tab=index;category=0;filter="";detailId=null;listPosition=0;render();
    }
    void render(){
        boolean root=edit==null&&detailId==null;
        startPage(root&&tab==0);updateStatus=null;nameField=null;
        if(edit!=null)editor();
        else if(detailId!=null)detail(book.people.get(detailId));
        else{
            if(tab==0)home();else if(tab==1)family();else settings();
            navigation();
        }
        if(!root||tab!=0)space(body,24);
        int y=edit!=null?editorPosition:detailId!=null?detailPosition:listPosition;
        ScrollView target=scroll;if(y>0)target.post(()->target.scrollTo(0,y));
        refreshStatus();
    }
    void navigation(){
        View border=new View(this);border.setBackgroundColor(line);shell.addView(border,lp(MATCH_PARENT,1));
        LinearLayout nav=row(shell);nav.setBackgroundColor(panel);pad(nav,0,6);
        String[] labels={"生日","家人","设置"};int[] icons={ic_birthday,ic_family,ic_settings};
        for(int i=0;i<3;i++){
            int index=i,ink=i==tab?green:sub;
            LinearLayout cell=box(false);cell.setGravity(Gravity.CENTER);weight(nav,cell);
            ImageView iv=icon(cell,icons[i],ink,24,2);iv.getLayoutParams().width=dp(50);
            if(i==tab)iv.setBackground(rounded(mint,16));
            cell.setSelected(i==tab);space(cell,4);
            TextView caption=txt(labels[i],13,ink,i==tab);caption.setGravity(Gravity.CENTER);
            cell.addView(caption);click(cell,()->switchTab(index));
        }
    }
    void redraw(){rememberPosition();render();}
    void open(Person p){
        rememberPosition();detailId=p.id;detailPosition=0;render();
    }
    void beginEdit(Person p){
        rememberPosition();editorPosition=0;edit=p==null?new Person():Book.copy(p);render();
    }
    String weekday(LocalDate date){
        return "周"+"一二三四五六日".charAt(date.getDayOfWeek().getValue()-1);
    }
    String dateText(LocalDate date){
        int delta=date.getYear()-today.getYear();
        return (delta==0?"":delta==1?"明年 ":date.getYear()+"年")+md(date)+" "+weekday(date);
    }
    String term(Event e){return e.kinds==SOLAR?"公历生日":e.label();}
    long days(Event e){return ChronoUnit.DAYS.between(today,e.first.date);}
    Event next(Person p){return homeBirthdays(Collections.singleton(p),today).get(0);}
    boolean failed(){return Storage.settings(this).getBoolean("syncFailed",false);}
    boolean blocked(){return LocalAlerts.enabled(this)&&!LocalAlerts.permission(this);}
    String reminderText(Event event){
        if(!CalendarSync.allowed(this))return "未授权日历，暂时无法提醒";
        if(failed())return "同步失败，查看设置";
        if(blocked())return "通知未开启，查看设置";
        return event.nextReminder(book.rules,LocalDateTime.now());
    }
    void reminderAction(Event e){
        if(!CalendarSync.allowed(this)||failed()||blocked())switchTab(2);
        else quick(e.first.person);
    }
    void refreshStatus(){if(updateStatus!=null)updateStatus.run();}
    void cake(LinearLayout r){
        if(!Storage.settings(this).getBoolean("cake",true))return;
        if(illustration==null){
            BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
            BitmapFactory.decodeResource(getResources(),birthday_cake,o);
            o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>900)o.inSampleSize*=2;
            o.inJustDecodeBounds=false;illustration=BitmapFactory.decodeResource(getResources(),birthday_cake,o);
        }
        int width=getResources().getConfiguration().screenWidthDp;
        int side=Math.min(195,Math.round(width*(compact()?.35f:.42f)));
        ImageView cake=new ImageView(this);cake.setImageBitmap(illustration);
        cake.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        r.addView(cake,lp(dp(side),dp(side+10)));
    }
    void home(){
        bar("岁岁念",null,()->beginEdit(null));
        LinearLayout hero=box(false);hero.setBackground(new Artwork(dark,0));body.addView(hero);
        hero.setPadding(dp(22),dp(8),dp(12),dp(36));
        hero.addView(txt(today.getYear()+"年"+md(today)+" "+weekday(today)+(compact()?"\n农历":"  ·  农历")+toLunar(today).show(true,false),14,sub,false));
        space(hero,23);
        List<Event> upcoming=homeBirthdays(book.people.values(),today);
        LinearLayout r=row(hero),col=box(false);weight(r,col);cake(r);
        if(upcoming.isEmpty()){
            col.addView(txt("记住家人的\n每一个生日",23,fg,true));space(col,16);
            col.addView(txt("只知道农历月日，也可以先记下来。",15,sub,false));space(hero,25);
        }else{
            Event e=upcoming.remove(0);Person p=e.first.person;long n=days(e);
            TextView title=txt(p.name+"的生日",23,fg,true);
            title.setMaxLines(2);title.setEllipsize(TextUtils.TruncateAt.END);col.addView(title);
            space(col,4);
            TextView count=txt("",18,green,false);
            String label=n==0?"就是今天":"还有 "+n+" 天";
            SpannableString styled=new SpannableString(label);
            int from=n==0?0:3,to=n==0?label.length():label.length()-2;
            styled.setSpan(new android.text.style.RelativeSizeSpan(n==0?1.9f:n>=100?2.6f:3.4f),from,to,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),from,to,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            count.setText(styled);count.setMaxLines(1);count.setMinHeight(dp(74));
            count.setAutoSizeTextTypeUniformWithConfiguration(9,19,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            col.addView(count);space(col,8);
            col.addView(txt(dateText(e.first.date),15,fg,false));space(col,2);
            col.addView(txt(term(e)+(p.overrides.containsKey(e.first.key)?" · 已调整":""),14,sub,false));
            click(r,()->open(p));space(hero,8);
            LinearLayout link=row(hero);link.setMinimumHeight(dp(48));icon(link,ic_bell,green,18,0);gap(link,7);
            TextView reminder=txt("",14,green,true);reminder.setMaxWidth(dp(getResources().getConfiguration().screenWidthDp-90));link.addView(reminder);
            gap(link,6);icon(link,ic_next,green,15,0);
            updateStatus=()->reminder.setText(reminderText(e));click(link,()->reminderAction(e));
        }
        LinearLayout paper=box(false);paper.setGravity(Gravity.TOP);paper.setBackground(topRound(panel,28));
        paper.setPadding(dp(20),dp(18),dp(20),dp(18));
        LinearLayout.LayoutParams params=lp(MATCH_PARENT,WRAP_CONTENT);params.topMargin=-dp(28);params.weight=1;
        body.addView(paper,params);
        if(book.people.isEmpty()){
            paper.addView(txt("从一位家人开始",19,fg,true));space(paper,12);
            paper.addView(txt("可以只填称呼和生日，出生年份可稍后补充。",14,sub,false));
            space(paper,20);button(paper,"添加第一位家人",()->beginEdit(null));return;
        }
        LinearLayout warning=box(false);paper.addView(warning);warning.setBackground(rounded(soft,14));
        LinearLayout.LayoutParams warningParams=lp(MATCH_PARENT,WRAP_CONTENT);
        warningParams.bottomMargin=dp(12);warning.setLayoutParams(warningParams);
        Runnable previous=updateStatus;
        updateStatus=()->{
            previous.run();
            boolean allowed=CalendarSync.allowed(this);
            warning.setVisibility(!allowed||failed()?View.VISIBLE:View.GONE);
            if(warning.getVisibility()==View.VISIBLE&&!Boolean.valueOf(allowed).equals(warning.getTag())){
                warning.removeAllViews();warning.setTag(allowed);
                item(warning,ic_info,allowed?"日历同步失败，点此重试":"日历未授权，点此开启同步","",()->sync(true));
            }
        };
        if(!upcoming.isEmpty()){
            LinearLayout part=row(paper);weight(part,txt("接下来的生日",18,fg,true));
            if(!compact())part.addView(txt("按日期排序",14,sub,false));space(paper,10);
            LinearLayout list=box(false);paper.addView(list);
            for(Event e:upcoming.subList(0,expanded?upcoming.size():Math.min(3,upcoming.size())))birthdayRow(list,e);
            if(upcoming.size()>3)link(paper,expanded?"收起":"再看 "+(upcoming.size()-3)+" 位家人",expanded?ic_up:ic_down,green,
                ()->{listPosition=expanded?0:scroll.getScrollY();expanded=!expanded;render();});
        }else paper.addView(txt("所有家人的生日都已显示。",14,sub,false));
        int count=0;for(Person p:book.people.values())if(!p.pending(today.getYear()).isEmpty())count++;
        if(count>0)item(paper,ic_info,count+" 位家人的生日待确认","",()->{
            category=1;tab=1;filter="";listPosition=0;render();
        });
    }
    void birthdayRow(LinearLayout list,Event e){
        LocalDate date=e.first.date;long n=days(e);boolean soon=n<=14;
        divide(list,56);LinearLayout r=row(list);pad(r,0,13);
        LinearLayout block=box(false);block.setGravity(Gravity.CENTER);
        block.setBackground(rounded(soon?mint:soft,14));pad(block,3,4);
        r.addView(block,lp(WRAP_CONTENT,WRAP_CONTENT));block.setMinimumWidth(dp(44));
        block.addView(txt(date.getMonthValue()+"月",12,soon?green:sub,false),lp(WRAP_CONTENT,WRAP_CONTENT));
        block.addView(txt(""+date.getDayOfMonth(),19,soon?green:fg,true),lp(WRAP_CONTENT,WRAP_CONTENT));
        LinearLayout col=personColumn(r,e.first.person);
        String subtitle=(date.getYear()==today.getYear()?"":date.getYear()+"年 ")+weekday(date)+" · "+term(e);
        col.addView(txt(subtitle+(e.remind()?"":" · 不提醒"),14,sub,false));
        r.addView(txt(n==0?"今天":n+" 天",16,soon?green:sub,true));click(r,()->open(e.first.person));
    }
    LinearLayout personColumn(LinearLayout r,Person p){
        LinearLayout col=box(false);pad(col,12,0);weight(r,col);
        TextView name=txt(p.name,17,fg,true);name.setMaxLines(2);name.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(name);space(col,5);return col;
    }
    void family(){
        bar("家人",null,()->beginEdit(null));
        LinearLayout searchBar=row(body);searchBar.setBackground(rounded(soft,15));
        searchBar.setPadding(dp(14),0,0,0);icon(searchBar,ic_search,sub,21,0);
        EditText search=input(filter,"搜索称呼或关系",60);search.setSingleLine(true);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        pad(search,10,10);search.setTextSize(15);search.setBackground(null);search.setMinHeight(dp(48));weight(searchBar,search);
        ImageView clear=icon(searchBar,ic_close,sub,20,14);clear.setContentDescription("清空搜索");
        click(clear,()->search.setText(""));
        Set<String> pending=new HashSet<>();int missing=0;
        for(Person p:book.people.values()){
            if(!p.pending(today.getYear()).isEmpty())pending.add(p.id);
            if(p.missingYear())missing++;
        }
        space(body,10);
        HorizontalScrollView filters=new HorizontalScrollView(this);filters.setHorizontalScrollBarEnabled(false);
        body.addView(filters);LinearLayout chips=box(true);filters.addView(chips);
        String[] labels={"全部 "+book.people.size(),"待确认 "+pending.size(),"可补年份 "+missing};
        for(int i=0;i<labels.length;i++){
            int index=i;boolean active=category==i;
            LinearLayout target=box(true);target.setMinimumHeight(dp(48));chips.addView(target);
            TextView chip=txt(labels[i],14,active?green:sub,active);pad(chip,12,8);
            if(active)chip.setBackground(rounded(mint,24));
            target.setSelected(active);target.addView(chip);
            click(target,()->{category=index;listPosition=0;render();});
            if(active)target.post(()->filters.scrollTo(Math.max(0,target.getRight()-filters.getWidth()),0));
        }
        space(body,6);LinearLayout list=box(false);body.addView(list);
        Runnable fill=()->{
            list.removeAllViews();clear.setVisibility(filter.isEmpty()?View.INVISIBLE:View.VISIBLE);
            String term=filter.trim().toLowerCase(Locale.ROOT);
            for(Person p:book.people.values()){
                boolean warn=pending.contains(p.id);
                if((category==1&&!warn)||(category==2&&!p.missingYear()))continue;
                if(!(p.name+p.relation).toLowerCase(Locale.ROOT).contains(term))continue;
                divide(list,56);LinearLayout r=row(list);pad(r,0,14);avatar(r,p,44);
                LinearLayout col=personColumn(r,p);
                String text=(p.solar==null?"":"公历 "+p.solar.show(false,false))+
                    (p.known()==BOTH?" · ":"")+(p.lunar==null?"":"农历 "+p.lunar.show(true,false));
                col.addView(txt(text,14,sub,false));
                if(warn)r.addView(txt("待确认",13,orange,false));
                chevron(r);click(r,()->open(p));
            }
            if(list.getChildCount()==0){
                space(list,32);
                TextView empty=txt(book.people.isEmpty()?"还没有添加家人":term.isEmpty()?"这里暂时没有记录":"没找到这位家人",16,sub,false);
                empty.setGravity(Gravity.CENTER);list.addView(empty);
                if(book.people.isEmpty())link(list,"记生日",ic_plus,green,()->beginEdit(null));
                else link(list,"查看全部",0,green,()->switchTab(1));
            }
        };
        watch(search,s->{filter=s;listPosition=0;scroll.scrollTo(0,0);fill.run();});fill.run();
    }
    void watch(EditText input,java.util.function.Consumer<String> listener){
        input.addTextChangedListener(new TextWatcher(){
            public void onTextChanged(CharSequence s,int a,int b,int c){listener.accept(s.toString());}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable e){}
        });
    }
    LinearLayout spotlight(int iconId,String title){
        LinearLayout panel=card();panel.setBackground(new Artwork(dark,dp(22)));
        panel.setPadding(dp(16),dp(16),dp(16),0);
        LinearLayout tag=row(panel);icon(tag,iconId,green,18,0);gap(tag,7);
        tag.addView(txt(title,14,green,true));space(panel,8);return panel;
    }
    void detail(Person p){
        bar("生日详情",this::onBackPressed,()->beginEdit(p));
        LinearLayout profile=row(body);pad(profile,2,10);avatar(profile,p,65);
        LinearLayout col=box(false);pad(col,14,0);weight(profile,col);
        col.addView(txt(p.name,23,fg,true));space(col,6);
        col.addView(txt((p.relation.isEmpty()?"家人":p.relation)+" · "+HABITS[p.habit],14,sub,false));
        space(body,10);
        Event e=next(p);long n=days(e);LinearLayout spot=spotlight(ic_birthday,"下一次生日");
        spot.addView(txt(dateText(e.first.date)+"　"+(n==0?"今天":n+" 天后"),21,fg,true));space(spot,12);
        spot.addView(txt(term(e)+(p.overrides.containsKey(e.first.key)?" · 已调整":""),15,fg,false));space(spot,16);
        LinearLayout footer=box(false);spot.addView(footer);
        updateStatus=()->{
            String value=reminderText(e);if(value.equals(footer.getTag()))return;
            footer.setTag(value);footer.removeAllViews();space(footer,1);
            item(footer,0,"提醒安排",value,()->reminderAction(e));
        };
        String reason=p.pending(today.getYear());
        if(!reason.isEmpty()){
            space(body,12);
            item(card(),ic_info,"待确认",reason,"",()->{
                if(p.habit==0||(p.habit&p.known())!=p.habit)beginEdit(p);
                else for(Occurrence o:occurrences(p,today.getYear()))if(!o.warning.isEmpty()){override(o);break;}
            });
        }
        space(body,16);LinearLayout dates=card();
        if(p.solar!=null)item(dates,ic_sun,"公历",p.solar.show(false,true),()->beginEdit(p));
        if(p.lunar!=null)item(dates,ic_moon,"农历",p.lunar.show(true,true),()->beginEdit(p));
        item(dates,ic_bell,"生日提醒",NOTIFY[p.mask()&p.known()],()->quick(p));
        if(p.lunar!=null&&p.lunar.y>0)hint("生肖属"+animal(p.lunar.y)+" · 按农历出生年计算");
        heading("今年和明年");LinearLayout schedule=card();
        List<Occurrence> entries=occurrences(p,today.getYear());
        for(Event event:plan(Collections.singleton(p),today.getYear())){
            LocalDate d=event.first.date;List<Occurrence> group=new ArrayList<>();
            String label=event.kinds==BOTH?"公历与农历重合":event.kinds==SOLAR?"公历":"农历";
            for(Occurrence o:entries)if(o.date.equals(d)){
                group.add(o);
                if(!o.warning.isEmpty())label+=" · "+o.warning;
                if(p.overrides.containsKey(o.key))label+=" · "+(o.kind==SOLAR?"公历":"农历")+"已确认";
            }
            String state=d.isBefore(today)?"已过":!event.remind()?"仅记录":
                !CalendarSync.allowed(this)||failed()||blocked()?"提醒未启用":"会提醒";
            item(schedule,0,d.getYear()+"年"+md(d)+" "+weekday(d),label,state,()->{
                if(group.size()==1)override(group.get(0));
                else choose("调整哪一个生日？",group.stream().map(o->o.label()+" · 原定 "+o.key.substring(2)).toArray(String[]::new),i->override(group.get(i)));
            });
        }
        hint("点日期可单独调整那一年的过法，原始出生日期不变。");
        notes(card(),p,false);
    }
    void notes(LinearLayout v,Person p,boolean editing){
        if(editing)item(v,ic_family,"关系",p.relation.isEmpty()?"选填":p.relation,()->ask("关系",p.relation,"",30,s->{p.relation=s;redraw();}));
        for(boolean gift:new boolean[]{false,true}){
            String title=gift?"礼物记录":"备注",text=gift?p.gifts:p.note;
            String preview=text.codePointCount(0,text.length())>20?text.substring(0,text.offsetByCodePoints(0,20))+"…":text;
            item(v,gift?ic_gift:ic_file,title,editing?"":preview,editing?(text.isEmpty()?"选填":"已填"):(text.isEmpty()?"添加":"查看"),()->
                ask(title,text,"",gift?3000:1000,s->{
                    Person target=editing?p:Book.copy(p);
                    if(gift)target.gifts=s;else target.note=s;
                    if(editing)redraw();else saveChange(target);
                }));
        }
    }
    void saveChange(Person p){
        Person old=book.people.put(p.id,p);
        if(!persist()){book.people.put(p.id,old);return;}
        rememberPosition();render();sync(false);
    }
    void editor(){
        Person p=edit;boolean existing=book.people.containsKey(p.id);
        bar(existing?"编辑家人":"记生日",this::exitEdit,null);
        LinearLayout face=row(body);pad(face,0,10);
        FrameLayout photo=new FrameLayout(this);face.addView(photo,lp(dp(66),dp(66)));
        LinearLayout portrait=box(true);photo.addView(portrait);avatar(portrait,p,64);
        ImageView badge=new ImageView(this);badge.setImageResource(ic_edit);badge.setColorFilter(onGreen);
        badge.setBackground(rounded(green,15));pad(badge,4,4);
        photo.addView(badge,new FrameLayout.LayoutParams(dp(22),dp(22),Gravity.BOTTOM|Gravity.END));
        photo.setContentDescription("修改头像");
        click(photo,()->choose("头像",new String[]{"从相册选择","使用称呼首字"},i->{
            if(i==0)pick(PHOTO,"image/*");else{p.photo="";redraw();}
        }));
        gap(face,14);nameField=input(p.name,"家人称呼，如妈妈",50);nameField.setSingleLine(true);
        nameField.setMinHeight(dp(50));nameField.setBackground(rounded(soft,14));pad(nameField,14,10);weight(face,nameField);
        watch(nameField,s->{
            p.name=s;if(p.photo.isEmpty()){portrait.removeAllViews();avatar(portrait,p,64);}
        });
        heading("你知道哪种生日？");
        segments(body,new String[]{"公历","农历","分别填"},p.mode-1,i->changeMode(i+1));
        space(body,10);LinearLayout v=card();
        if(p.mode!=LUNAR)dateItem(v,false);
        if(p.mode!=SOLAR)dateItem(v,true);
        if(p.mode!=BOTH&&p.known()==BOTH){
            boolean lunar=p.mode==SOLAR;
            LinearLayout converted=row(v);pad(converted,14,10);
            weight(converted,txt("自动换算为"+(lunar?"农历":"公历"),13,green,false));
            converted.addView(txt((lunar?p.lunar:p.solar).show(lunar,true),14,green,true));
        }
        hint(p.mode==BOTH?"两个日期独立保存，有一个也可以先记录。":"出生年份可以留空。填入完整日期后，自动换算另一种生日。");
        heading("平时过哪个生日？");
        segments(body,new String[]{"不确定","公历","农历","都过"},p.habit,i->{
            if(p.habit!=i){p.habit=i;p.notify=-1;redraw();}
        });
        space(body,10);
        if(p.known()!=0){
            Event e=next(p);
            LinearLayout preview=row(body);preview.setBackground(rounded(mint,15));pad(preview,14,12);
            icon(preview,ic_calendar,green,22,0);gap(preview,10);
            LinearLayout summary=box(false);weight(preview,summary);
            summary.addView(txt("下次生日　"+dateText(e.first.date),15,green,true));space(summary,3);
            summary.addView(txt(term(e),14,green,false));
            String kinds=p.known()==BOTH?"公历和农历":p.known()==SOLAR?"公历":"农历";
            String alerts=new String[]{"不提醒","提醒公历生日","提醒农历生日","两个生日都提醒"}[p.mask()&p.known()];
            hint("日历记录"+kinds+"，"+alerts+"。"+(e.first.warning.isEmpty()?"":e.first.warning+"，请向本人确认。"));
        }
        LinearLayout reminders=card();
        item(reminders,ic_bell,"生日提醒",scope(p),()->chooseScope(p,this::redraw));
        item(reminders,ic_time,"提醒时间",p.rules.isEmpty()?"跟随默认":"个人设置",()->rules(p,this::redraw));
        space(body,14);notes(card(),p,true);
        if(existing){
            space(body,16);link(body,"删除这位家人",ic_del,dark?0xffffada6:0xffae352c,()->
                confirm("删除"+book.people.get(p.id).name+"？","同时移除岁岁念为此人创建的日历事件。","删除",()->{
                    Person old=book.people.remove(p.id);if(!persist()){book.people.put(old.id,old);return;}
                    edit=null;detailId=null;render();sync(false);
                }));
        }
        LinearLayout footer=box(false);footer.setBackgroundColor(panel);pad(footer,18,10);shell.addView(footer);
        button(footer,existing?"保存修改":"保存生日",this::savePerson);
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
    void applyDateChange(Person candidate,android.app.Dialog picker){
        int lost=edit.overrides.size()-candidate.overrides.size();
        boolean replace=edit.mode!=candidate.mode&&candidate.mode!=BOTH&&edit.known()!=0
                && (!Person.sameDay(edit.solar,candidate.solar)||!Person.sameDay(edit.lunar,candidate.lunar)
                || (edit.solar!=null&&candidate.solar!=null&&edit.solar.y!=candidate.solar.y)
                || (edit.lunar!=null&&candidate.lunar!=null&&edit.lunar.y!=candidate.lunar.y));
        Runnable apply=()->{
            edit.applyDates(candidate);
            if(picker!=null)picker.dismiss();
            redraw();
        };
        if(!replace&&lost==0){apply.run();return;}
        String text=replace?"切换后会按新日期重新换算。想保留不同的日期，请选「分别填」。":"";
        if(lost>0)text+=(replace?"\n":"")+"这次修改会清除 "+lost+" 条关联的单年调整。";
        confirm("修改出生日期？",text,"继续",apply);
    }
    void dateItem(LinearLayout v,boolean lunar){
        DatePart part=lunar?edit.lunar:edit.solar;
        item(v,lunar?ic_moon:ic_sun,lunar?"农历":"公历",part==null?"选择日期":part.show(lunar,true),
            ()->datePicker(lunar,part,edit.mode));
    }
    NumberPicker wheel(LinearLayout row,int max,int initial,String[] labels){
        NumberPicker w=new NumberPicker(this);w.setMinValue(1);w.setMaxValue(max);
        if(labels!=null)w.setDisplayedValues(labels);
        w.setValue(initial);w.setWrapSelectorWheel(true);weight(row,w);return w;
    }
    void datePicker(boolean lunar,DatePart part,int mode){
        Sheet dialog=new Sheet(lunar?"农历生日":"公历生日");
        LinearLayout v=dialog.content;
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
        button(v,"确定",()->{
            month.clearFocus();date.clearFocus();
            try{
                int y=year.length()==0?0:Integer.parseInt(year.getText().toString());
                DatePart selected=new DatePart(y,month.getValue()*(leap.isChecked()?-1:1),date.getValue());
                Person candidate=edit.datesAfter(mode,lunar?edit.solar:selected,lunar?selected:edit.lunar);
                applyDateChange(candidate,dialog);
            }catch(Exception e){error.setText(e.getMessage());}
        });
        dialog.show();
    }
    void applyOverride(Occurrence o,LocalDate date){
        Person p=Book.copy(o.person);
        if(date==null)p.overrides.remove(o.key);else p.overrides.put(o.key,date);
        saveChange(p);
    }
    void override(Occurrence o){
        choose(o.date.getYear()+"年 · "+o.label(),new String[]{"确认当前日期","仅修改这一年的日期","恢复默认换算"},i->{
            if(i==1){
                LocalDate d=o.date;
                DatePickerDialog dp=new DatePickerDialog(this,(v,y,m,day)->{
                    applyOverride(o,LocalDate.of(y,m+1,day));
                },d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
                dp.getDatePicker().setMinDate(LocalDate.of(d.getYear(),1,1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                dp.getDatePicker().setMaxDate(LocalDate.of(d.getYear(),12,31).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                dp.show();return;
            }
            applyOverride(o,i==0?o.date:null);
        });
    }
    boolean persist(){
        try{Storage.save(this,book);return true;}
        catch(IOException e){info("保存失败","请检查存储空间。"+e.getMessage());return false;}
    }
    void savePerson(){
        edit.name=edit.name.trim();
        if(edit.name.isEmpty()){nameField.setError("请填写称呼");nameField.requestFocus();scroll.smoothScrollTo(0,0);return;}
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
        detailId=edit.id;detailPosition=0;edit=null;render();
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
        Context app=getApplicationContext();
        UpdateJob.queue.execute(()->{
            String msg=CalendarSync.run(app);
            runOnUiThread(()->{if(!isDestroyed()){refreshStatus();if(explicit)toast(failed()?msg:"生日已同步");}});
        });
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){
        super.onRequestPermissionsResult(code,perms,results);
        if(code==22){
            if(LocalAlerts.permission(this))setLocal(true);
            else toast("通知未开启，提醒方式未更改");
            return;
        }
        refreshStatus();
        if(CalendarSync.allowed(this))sync(true);
        else confirm("未开启日历权限","家人资料已保存在本机。可在应用权限中开启日历读写，再回来同步。","应用设置",()->
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))));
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
        Storage.settings(this).edit().putBoolean("local",local).apply();redraw();sync(true);
    }
    void settings(){
        bar("设置",null,null);
        LinearLayout spot=spotlight(ic_calendar,"系统日历");
        ImageView statusIcon=(ImageView)((LinearLayout)spot.getChildAt(0)).getChildAt(0);
        TextView title=txt("",22,fg,true);spot.addView(title);space(spot,12);
        TextView description=txt("",14,sub,false);spot.addView(description);space(spot,14);
        divide(spot,0);
        LinearLayout syncRow=row(spot);syncRow.setMinimumHeight(dp(54));
        TextView time=txt("",14,fg,false),action=txt("",15,green,true);weight(syncRow,time);
        syncRow.addView(action);chevron(syncRow);click(syncRow,()->sync(true));
        boolean local=LocalAlerts.enabled(this);
        heading("生日提醒");LinearLayout v=card();
        item(v,ic_bell,"由谁发送提醒",local?"岁岁念":"手机日历",()->choose("只由一方发送通知",
            new String[]{"手机系统日历（默认）","岁岁念，日历仅标记"},local?1:0,i->setLocal(i==1)));
        LinearLayout permissions=box(false);v.addView(permissions);
        updateStatus=()->{
            boolean allowed=CalendarSync.allowed(this);
            SharedPreferences prefs=Storage.settings(this);
            int year=today.getYear();
            boolean ok=allowed&&!failed()&&prefs.getInt("syncYear",0)==year;
            statusIcon.setImageResource(ok?ic_yes:ic_calendar);
            title.setText(!allowed?"日历未授权":failed()?"生日同步失败":ok?"生日已同步":"等待同步");
            description.setText(!allowed?"生日已保存在本机。授权后可写入今年和明年的日程。":
                failed()?"请检查系统日历与读写权限后重试":ok?year+"、"+(year+1)+" 年共 "+prefs.getInt("syncCount",0)+" 条日程":"正在检查今年和明年的生日");
            if(ok){
                LocalDateTime last=LocalDateTime.parse(prefs.getString("syncAt",""));
                String day=last.toLocalDate().equals(today)?"今天":md(last.toLocalDate());
                time.setText(day+" "+last.toLocalTime().withSecond(0).withNano(0));
            }else time.setText("系统日历");
            action.setText(!allowed?"授权同步":failed()?"重试":"立即同步");
            permissions.removeAllViews();
            if(blocked())item(permissions,ic_info,"通知未开启","检查设置",()->setLocal(true));
            if(local&&!LocalAlerts.exact(this))item(permissions,ic_info,"提醒可能延迟","允许准时提醒",()->{
                try{startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));}
                catch(ActivityNotFoundException e){toast("请在系统设置中开启闹钟和提醒权限");}
            });
        };
        item(v,ic_time,"默认提醒时间",rulesText(book.rules),book.rules.split(",").length+" 次",()->rules(null,null));
        String sample=book.template.replace("{称呼}","爸爸").replace("{年龄}","56岁").replace("{日期}","农历八月初六");
        item(v,ic_edit,"日历标题",sample,book.template.equals(TEMPLATE)?"默认":"自定义",()->
            ask("日历标题",book.template,"保留 {称呼}，可选 {年龄} 和 {日期}。清空恢复默认。",100,s->{
                Book.check(s.isEmpty()||s.contains("{称呼}"),"请保留 {称呼}");
                String old=book.template;book.template=s.isEmpty()?TEMPLATE:s;
                if(persist()){redraw();sync(false);}else book.template=old;
            }));
        hint(local?"请开启通知并允许岁岁念在后台运行。":"请在手机日历中打开通知，并显示「岁岁念 · 家人生日」。");
        heading("本地备份");v=card();
        item(v,ic_out,"导出备份",book.people.size()+" 位家人",()->pick(EXPORT,"application/json"));
        item(v,ic_inside,"恢复备份","选择文件",()->pick(IMPORT,"*/*"));
        hint("备份文件未加密，请妥善保存。恢复将覆盖现有资料。");
        heading("外观");v=card();
        item(v,ic_moon,"深色模式","跟随系统",null);
        boolean cake=Storage.settings(this).getBoolean("cake",true);
        item(v,ic_birthday,"首页插画",cake?"生日蛋糕":"纯文字",()->
            choose("首页样式",new String[]{"生日蛋糕","纯文字"},cake?0:1,i->{
                Storage.settings(this).edit().putBoolean("cake",i==0).apply();redraw();
            }));
        heading("关于");v=card();
        item(v,ic_info,"岁岁念",BuildConfig.VERSION_NAME,()->info("岁岁念","岁岁年年，不忘所念。\n\n无需联网。仅维护本应用创建的日历事件。跨年后后台任务和打开应用时会检查日期。\n\n农历换算采用 6tail lunar-java 1.8.2（MIT）。"));
        item(v,ic_file,"开源组件许可","MIT",()->{
            try(InputStream in=getAssets().open("LICENSE-lunar.txt")){info("lunar-java",readText(in));}catch(IOException ignored){}
        });
    }
    String scope(Person p){return p.notify<0?"跟随生日习惯":NOTIFY[p.notify];}
    void chooseScope(Person p,Runnable done){
        choose("提醒哪些生日？",new String[]{"跟随生日习惯","不提醒","仅公历","仅农历","两者都提醒"},
            p.notify+1,i->{p.notify=i-1;done.run();});
    }
    void quick(Person person){
        Person p=Book.copy(person);
        Sheet sheet=new Sheet("提醒安排");LinearLayout v=sheet.content;
        Event e=next(p);
        LinearLayout summary=box(false);summary.setBackground(rounded(mint,16));pad(summary,14,14);
        summary.addView(txt(p.name+" · "+dateText(e.first.date),16,fg,true));space(summary,6);
        summary.addView(txt(reminderText(e),14,sub,false));v.addView(summary);
        Runnable changed=()->{
            sheet.dismiss();saveChange(p);quick(book.people.get(p.id));
        };
        item(v,ic_bell,"提醒哪些生日",scope(p),()->chooseScope(p,changed));
        item(v,ic_time,"提醒时间",rulesText(p.rules.isEmpty()?book.rules:p.rules),p.rules.isEmpty()?"跟随默认":"个人设置",
            ()->rules(p,changed));
        TextView help=txt("更改只影响这位家人。日历仍会记录已知的公历和农历生日。",14,sub,false);
        pad(help,4,15);v.addView(help);
        button(v,"完成",sheet::dismiss);sheet.show();
    }
    String rulesText(String list){
        StringJoiner join=new StringJoiner("\n");
        for(String s:list.split(",")){
            String[] a=s.split("@");join.add((a[0].equals("0")?"当天":"提前 "+a[0]+" 天")+" "+a[1]);
        }
        return join.toString();
    }
    void rules(Person person,Runnable done){
        boolean individual=person!=null;
        String stored=individual&&!person.rules.isEmpty()?person.rules:book.rules;
        List<String> list=new ArrayList<>(Arrays.asList(stored.split(",")));
        Sheet sheet=new Sheet(individual?"提醒时间":"默认提醒时间");
        LinearLayout v=sheet.content;
        TextView help=txt("最多 5 次，按时间先后提醒。提前 0 天表示生日当天。",14,sub,false);
        pad(help,4,12);v.addView(help);LinearLayout rows=box(false);v.addView(rows);
        Runnable fill=new Runnable(){
            public void run(){
                list.sort(Comparator.comparingInt((String s)->-Integer.parseInt(s.split("@")[0])).thenComparing(s->s.split("@")[1]));
                rows.removeAllViews();
                for(String s:list){
                    String[] a=s.split("@");
                    LinearLayout r=row(rows);LinearLayout choice=box(false);weight(r,choice);
                    item(choice,ic_time,a[0].equals("0")?"生日当天":"提前 "+a[0]+" 天",a[1],()->ruleTime(list,s,this));
                    if(list.size()>1){
                        ImageView del=icon(r,ic_del,sub,18,15);del.setContentDescription("移除"+rulesText(s));
                        click(del,()->{list.remove(s);run();});
                    }
                }
                if(list.size()<5)link(rows,"增加一次提醒",ic_plus,green,()->ruleTime(list,null,this));
            }
        };
        fill.run();space(v,16);
        java.util.function.Consumer<String> save=value->{
            sheet.dismiss();
            if(individual){person.rules=value;done.run();}
            else{
                String prev=book.rules;book.rules=value;
                if(persist()){redraw();sync(false);}else book.rules=prev;
            }
        };
        button(v,"保存提醒时间",()->save.accept(String.join(",",list)));
        link(v,individual?"恢复跟随默认时间":"恢复默认时间",ic_reset,green,()->save.accept(individual?"":DEFAULT_RULES));
        sheet.show();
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
            if(code==PHOTO&&edit!=null){edit.photo=photo(uri);redraw();}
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
