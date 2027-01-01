package org.suisuinian.birthday;

import android.app.Activity;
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
    int bg,panel,fg,sub,green,mint,line,orange;
    LinearLayout shell,body;
    ScrollView scroll;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void colors(){
        dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        bg=dark?0xff101412:0xfff5f6f8; panel=dark?0xff1c221f:Color.WHITE;
        fg=dark?0xffeff6f1:0xff161a18;sub=dark?0xffb3c0b9:0xff626b67;
        green=dark?0xff87e1b2:0xff09623c;mint=dark?0xff183d2c:0xffddf4e5;
        line=dark?0xff303934:0xffe9edeb;orange=dark?0xffffbf70:0xffa55a08;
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
    void startPage(){
        shell=box(false);shell.setBackgroundColor(bg);
        if(Build.VERSION.SDK_INT>=30)shell.setOnApplyWindowInsetsListener((v,w)->{
            Insets ins=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(ins.left,ins.top,ins.right,ins.bottom);return WindowInsets.CONSUMED;
        });
        setContentView(shell);
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setClipToPadding(false);
        body=box(false);body.setGravity(TOP);pad(body,16,6);scroll.addView(body);
        shell.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
    }
    void bar(String title,Runnable back,String action,Runnable press){
        LinearLayout v=box(true);pad(v,10,6);shell.addView(v,0,lp(MATCH_PARENT,WRAP_CONTENT));
        if(back!=null){
            Artwork a=new Artwork(this,"返回",fg);pad(a,11,11);v.addView(a,lp(dp(48),dp(48)));click(a,back);a.setContentDescription("返回");
        }else if(title.equals("岁岁念")){
            Artwork a=new Artwork(this,"日历",green);pad(a,4,4);v.addView(a,lp(dp(46),dp(46)));
        }
        TextView h=txt(title,back==null?30:21,fg,true);h.setMinHeight(dp(48));pad(h,back==null?5:2,4);weight(v,h);
        if(action==null)return;
        if(action.equals("添加")){
            Artwork plus=new Artwork(this,action,green);pad(plus,9,9);v.addView(plus,lp(dp(48),dp(48)));click(plus,press);plus.setContentDescription("添加家人");
        }else{
            TextView t=txt(action,17,green,true);t.setMinHeight(dp(48));pad(t,12,6);v.addView(t);click(t,press);
        }
    }
    LinearLayout card(){
        LinearLayout v=box(false);v.setBackground(rounded(panel,18));v.setClipToOutline(true);
        body.addView(v,lp(MATCH_PARENT,WRAP_CONTENT));return v;
    }
    void heading(String title){
        TextView t=txt(title,16,sub,true);t.setPadding(dp(6),dp(21),0,dp(10));body.addView(t);
    }
    void hint(String s){TextView t=txt(s,14,sub,false);pad(t,6,9);t.setLineSpacing(dp(3),1);body.addView(t);}
    void divide(LinearLayout v){
        if(v.getChildCount()==0)return;
        View d=new View(this);d.setBackgroundColor(line);LinearLayout.LayoutParams l=lp(MATCH_PARENT,1);
        l.setMarginStart(dp(16));v.addView(d,l);
    }
    LinearLayout item(LinearLayout parent,String name,String value,Runnable press){
        divide(parent);LinearLayout r=row(parent);pad(r,16,13);r.setMinimumHeight(dp(55));
        TextView n=txt(name,17,fg,false);weight(r,n);
        TextView t=txt(value,16,press==null?sub:green,false);
        t.setMaxWidth(getResources().getDisplayMetrics().widthPixels*53/100);t.setGravity(END|CENTER_VERTICAL);r.addView(t);
        if(press!=null){r.addView(txt("  ›",21,sub,false));click(r,press);}
        return r;
    }
    void button(String label,Runnable r){
        TextView t=txt(label,17,Color.WHITE,true);t.setGravity(CENTER);t.setBackground(rounded(0xff126644,24));
        t.setMinHeight(dp(50));pad(t,14,10);click(t,r);body.addView(t,lp(MATCH_PARENT,WRAP_CONTENT));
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
        int idx=Math.floorMod(p.name.hashCode(),4);
        String initial=p.name.isEmpty()?"人":p.name.substring(0,p.name.offsetByCodePoints(0,1));
        TextView icon=txt(initial,19,dark?green:new int[]{green,0xff884747,0xff644882,0xff3d6078}[idx],true);
        icon.setBackground(rounded(dark?mint:new int[]{mint,0xffffe7e7,0xffeee7fd,0xffdfedf8}[idx],size));
        icon.setGravity(CENTER);parent.addView(icon,lp(dp(size),dp(size)));
    }
    void info(String title,String message){new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("知道了",null).show();}
    void confirm(String title,String message,String action,Runnable r){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("取消",null).setPositiveButton(action,(d,i)->r.run()).show();
    }
    void choose(String title,String[] options,java.util.function.IntConsumer onChoice){
        new AlertDialog.Builder(this).setTitle(title).setItems(options,(d,i)->onChoice.accept(i)).setNegativeButton("取消",null).show();
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    EditText input(String value,String hint,int limit){
        EditText t=new EditText(this);t.setTextSize(17);t.setTextColor(fg);t.setHintTextColor(sub);t.setHint(hint);
        t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});t.setText(value);t.setSelection(t.length());return t;
    }
    void ask(String title,String value,String help,int limit,java.util.function.Consumer<String> save){
        EditText t=input(value,"",limit);LinearLayout v=box(false);pad(v,22,5);v.addView(t);
        if(!help.isEmpty())v.addView(txt(help,14,sub,false));
        AlertDialog dia=new AlertDialog.Builder(this).setTitle(title).setView(v).setNegativeButton("取消",null).setPositiveButton("确定",null).show();
        dia.getButton(-1).setOnClickListener(x->{try{save.accept(t.getText().toString().trim());dia.dismiss();}catch(IllegalArgumentException ex){t.setError(ex.getMessage());}});
        t.requestFocus();dia.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
}
