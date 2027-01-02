package org.suisuinian.birthday;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import static org.suisuinian.birthday.R.drawable.*;
import android.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.util.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.Gravity.*;
import static org.suisuinian.birthday.Birthdays.*;

abstract class Ui extends Activity {
    boolean dark;
    int bg,panel,fg,sub,green,mint,line,orange,soft,onGreen;
    LinearLayout shell,body;
    ScrollView scroll;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    boolean compact(){
        Configuration c=getResources().getConfiguration();
        return c.screenWidthDp<355 || c.fontScale>1.16f;
    }
    void colors(){
        dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        bg=dark?0xff0d191b:0xfff5f8f8; panel=dark?0xff152426:Color.WHITE;
        fg=dark?0xfff2f8f7:0xff132e2c;sub=dark?0xffa9bfba:0xff556e6a;
        green=dark?0xff66ecc1:0xff00735f;mint=dark?0xff183f39:0xffdef6ef;
        line=dark?0xff273b3b:0xffe7eeec;orange=dark?0xffffbf70:0xff965112;
        soft=dark?0xff1d3133:0xffeef4f3;onGreen=dark?0xff07322a:Color.WHITE;
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);colors();
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        if(Build.VERSION.SDK_INT>=29)getWindow().setNavigationBarContrastEnforced(false);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(dark?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    LinearLayout.LayoutParams lp(int width,int height){return new LinearLayout.LayoutParams(width,height);}
    LinearLayout box(boolean horizontal){
        LinearLayout v=new LinearLayout(this);v.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);v.setGravity(CENTER_VERTICAL);return v;
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout v=box(true);parent.addView(v,lp(MATCH_PARENT,WRAP_CONTENT));return v;
    }
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void space(LinearLayout parent,int height){parent.addView(new Space(this),lp(MATCH_PARENT,dp(height)));}
    void weight(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));}
    TextView txt(String value,float size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);
        t.setGravity(CENTER_VERTICAL);t.setIncludeFontPadding(false);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    void click(View v,Runnable action){
        if(action==null)return;
        TypedValue selectable=new TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,selectable,true);
        v.setForeground(getDrawable(selectable.resourceId));v.setClickable(true);v.setFocusable(true);
        v.setOnClickListener(x->action.run());
    }
    ImageView icon(LinearLayout parent,int id,int ink,int size,int padding){
        ImageView v=new ImageView(this);v.setImageResource(id);v.setColorFilter(ink);
        pad(v,padding,padding);int side=dp(size+2*padding);
        parent.addView(v,lp(side,side));return v;
    }
    void gap(LinearLayout row,int width){row.addView(new Space(this),lp(dp(width),1));}
    GradientDrawable topRound(int color,int radius){
        GradientDrawable d=rounded(color,0);float r=dp(radius);
        d.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});return d;
    }
    void startPage(boolean home){
        shell=box(false);
        int top=home?(dark?0xff123632:0xffe3faf3):bg;
        shell.setBackgroundColor(top);
        if(Build.VERSION.SDK_INT<30){getWindow().setStatusBarColor(top);getWindow().setNavigationBarColor(panel);}
        if(Build.VERSION.SDK_INT>=30)shell.setOnApplyWindowInsetsListener((v,w)->{
            Insets ins=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(ins.left,ins.top,ins.right,ins.bottom);
            android.graphics.drawable.LayerDrawable background=new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{new ColorDrawable(top),new ColorDrawable(panel)});
            background.setLayerGravity(1,BOTTOM|FILL_HORIZONTAL);
            background.setLayerHeight(1,ins.bottom);
            v.setBackground(background);
            return WindowInsets.CONSUMED;
        });
        setContentView(shell);
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setFillViewport(true);
        body=box(false);body.setGravity(TOP);if(!home)pad(body,18,6);
        scroll.addView(body);shell.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
    }
    void bar(String title,Runnable back,Runnable press){
        LinearLayout v=box(true);pad(v,back==null?18:5,5);shell.addView(v,0,lp(MATCH_PARENT,WRAP_CONTENT));
        if(back!=null){
            ImageView a=icon(v,ic_back,fg,24,12);click(a,back);a.setContentDescription("返回");
        }else if(title.equals("岁岁念")){
            ImageView a=new ImageView(this);a.setImageResource(sui_ribbon);v.addView(a,lp(dp(30),dp(30)));gap(v,4);
        }
        TextView h=txt(title,back==null?24:20,fg,true);h.setMinHeight(dp(48));weight(v,h);
        if(Build.VERSION.SDK_INT>=28)h.setAccessibilityHeading(true);
        if(press==null)return;
        boolean add=back==null;
        LinearLayout target=box(true);target.setMinimumHeight(dp(48));v.addView(target,lp(WRAP_CONTENT,WRAP_CONTENT));
        LinearLayout action=box(true);pad(action,12,8);target.addView(action);
        if(add)action.setBackground(rounded(green,26));
        icon(action,add?ic_plus:ic_edit,add?onGreen:green,18,0);gap(action,4);
        action.addView(txt(add?"记生日":"编辑",15,add?onGreen:green,add));click(target,press);
    }
    LinearLayout card(){
        LinearLayout v=box(false);v.setBackground(rounded(panel,20));v.setClipToOutline(true);
        body.addView(v,lp(MATCH_PARENT,WRAP_CONTENT));return v;
    }
    void heading(String title){
        TextView t=txt(title,15,sub,true);t.setPadding(dp(3),dp(20),0,dp(10));
        if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        body.addView(t);
    }
    void hint(String s){TextView t=txt(s,13,sub,false);pad(t,4,10);t.setLineSpacing(dp(3),1);body.addView(t);}
    void divide(LinearLayout v,int inset){
        if(v.getChildCount()==0)return;
        View d=new View(this);d.setBackgroundColor(line);LinearLayout.LayoutParams l=lp(MATCH_PARENT,Math.max(1,dp(1)));
        l.setMargins(dp(inset),0,dp(14),0);v.addView(d,l);
    }
    void item(LinearLayout parent,int id,String name,String value,Runnable press){
        item(parent,id,name,"",value,press);
    }
    void item(LinearLayout parent,int id,String name,String desc,String value,Runnable press){
        divide(parent,14);LinearLayout r=row(parent);pad(r,14,10);r.setMinimumHeight(dp(56));
        if(id!=0){icon(r,id,green,20,8).setBackground(rounded(mint,11));gap(r,10);}
        LinearLayout stack=box(false);weight(r,stack);
        TextView n=txt(name,15,fg,false);stack.addView(n);
        if(!desc.isEmpty()){
            space(stack,4);TextView d=txt(desc,13,sub,false);d.setLineSpacing(dp(2),1);stack.addView(d);
        }
        if(!value.isEmpty()){
            TextView t=txt(value,14,sub,false);
            int width=dp(getResources().getConfiguration().screenWidthDp-(id==0?100:146));
            if(n.getPaint().measureText(name)+t.getPaint().measureText(value)>width){
                space(stack,4);stack.addView(t);
            }else{gap(r,6);r.addView(t);}
        }
        if(press!=null){chevron(r);click(r,press);}
    }
    void chevron(LinearLayout parent){gap(parent,6);icon(parent,ic_next,sub,16,0).setAlpha(.75f);}
    void segments(LinearLayout parent,String[] labels,int active,java.util.function.IntConsumer select){
        LinearLayout track=box(true);track.setBackground(rounded(soft,16));pad(track,4,4);
        parent.addView(track,lp(MATCH_PARENT,WRAP_CONTENT));
        for(int i=0;i<labels.length;i++){
            int index=i;
            TextView option=txt(labels[i],14,i==active?green:sub,i==active);
            option.setGravity(CENTER);option.setMinHeight(dp(48));pad(option,2,6);option.setSelected(i==active);
            if(i==active){option.setBackground(rounded(panel,12));option.setElevation(dp(2));}
            weight(track,option);click(option,()->select.accept(index));
        }
    }
    void button(LinearLayout parent,String label,Runnable r){
        TextView t=txt(label,17,onGreen,true);t.setGravity(CENTER);t.setBackground(rounded(green,15));
        t.setMinHeight(dp(50));pad(t,14,10);click(t,r);parent.addView(t,lp(MATCH_PARENT,WRAP_CONTENT));
    }
    void link(LinearLayout parent,String label,int id,int ink,Runnable action){
        LinearLayout r=row(parent);r.setGravity(CENTER);r.setMinimumHeight(dp(48));
        if(id!=0){icon(r,id,ink,18,0);gap(r,5);}
        r.addView(txt(label,15,ink,true));click(r,action);
    }
    class Sheet extends Dialog {
        final LinearLayout content=box(false);
        Sheet(String title){
            super(Ui.this);requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView container=new ScrollView(Ui.this);
            container.setBackground(topRound(panel,28));pad(content,20,12);container.addView(content);
            LinearLayout header=row(content);weight(header,txt(title,21,fg,true));
            ImageView close=icon(header,ic_close,fg,20,14);close.setBackground(rounded(soft,24));
            close.setContentDescription("关闭");click(close,this::dismiss);space(content,8);
            setContentView(container);setCanceledOnTouchOutside(true);
            Window w=getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));w.setGravity(BOTTOM);
            w.setLayout(MATCH_PARENT,WRAP_CONTENT);w.setWindowAnimations(android.R.style.Animation_InputMethod);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }
    void choose(String title,String[] options,java.util.function.IntConsumer onChoice){
        choose(title,options,-1,onChoice);
    }
    void choose(String title,String[] options,int selected,java.util.function.IntConsumer onChoice){
        Sheet sheet=new Sheet(title);
        for(int i=0;i<options.length;i++){
            int index=i;LinearLayout r=row(sheet.content);r.setMinimumHeight(dp(54));pad(r,6,8);
            weight(r,txt(options[i],16,i==selected?green:fg,i==selected));
            if(i==selected){icon(r,ic_check,green,20,0);r.setSelected(true);}
            click(r,()->{sheet.dismiss();onChoice.accept(index);});
        }
        sheet.show();
    }
    void avatar(LinearLayout parent,Person p,int size){
        if(!p.photo.isEmpty())try {
            byte[] data=android.util.Base64.decode(p.photo,android.util.Base64.DEFAULT);
            BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(data,0,data.length,options);
            if(options.outWidth>0&&options.outWidth<=512&&options.outHeight<=512){
                Bitmap image=BitmapFactory.decodeByteArray(data,0,data.length);
                if(image!=null){
                    ImageView iv=new ImageView(this);iv.setBackground(rounded(mint,size));iv.setClipToOutline(true);
                    iv.setImageBitmap(image);iv.setScaleType(ImageView.ScaleType.CENTER_CROP);parent.addView(iv,lp(dp(size),dp(size)));return;
                }
            }
        }catch(IllegalArgumentException ignored){}
        int idx=p.name.isEmpty()?0:Math.floorMod(p.name.hashCode()^(p.name.hashCode()>>>5),5);
        String initial=p.name.isEmpty()?"人":p.name.substring(0,p.name.offsetByCodePoints(0,1));
        int[] inks=dark?new int[]{green,0xffffbeb0,0xffdac6ff,0xffb7dafa,0xffffdda0}
                :new int[]{green,0xff9b493a,0xff654585,0xff315d81,0xff82551c};
        int[] fills=dark?new int[]{mint,0xff4a302e,0xff3b304b,0xff233c50,0xff493923}
                :new int[]{mint,0xffffddd7,0xffe8e2ff,0xffc6eafb,0xffffe8bb};
        TextView icon=txt(initial,size*.4f,inks[idx],true);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setBackground(rounded(fills[idx],size));
        icon.setSingleLine();icon.setAutoSizeTextTypeUniformWithConfiguration(10,Math.round(size*.4f),1,TypedValue.COMPLEX_UNIT_DIP);
        icon.setGravity(CENTER);parent.addView(icon,lp(dp(size),dp(size)));
    }
    void info(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("知道了",null).show();}
    void confirm(String title,String message,String action,Runnable r){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("取消",null).setPositiveButton(action,(d,i)->r.run()).show();
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    EditText input(String value,String hint,int limit){
        EditText t=new EditText(this);t.setTextSize(17);t.setTextColor(fg);t.setHintTextColor(sub);t.setHint(hint);
        t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});t.setText(value);t.setSelection(t.length());return t;
    }
    void ask(String title,String value,String help,int limit,java.util.function.Consumer<String> save){
        ask(title,value,help,limit,false,save);
    }
    void ask(String title,String value,String help,int limit,boolean numeric,java.util.function.Consumer<String> save){
        Sheet sheet=new Sheet(title);
        EditText t=input(value,title,limit);
        t.setBackground(rounded(soft,14));pad(t,14,12);t.setMinHeight(dp(52));t.setMaxLines(6);
        if(numeric){t.setInputType(InputType.TYPE_CLASS_NUMBER);t.selectAll();}
        sheet.content.addView(t);
        if(!help.isEmpty()){space(sheet.content,10);sheet.content.addView(txt(help,14,sub,false));}
        space(sheet.content,16);
        button(sheet.content,numeric?"选择时间":"确定",()->{
            try{save.accept(t.getText().toString().trim());sheet.dismiss();}
            catch(IllegalArgumentException ex){t.setError(ex.getMessage());}
        });
        sheet.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        t.requestFocus();sheet.show();
    }
}
