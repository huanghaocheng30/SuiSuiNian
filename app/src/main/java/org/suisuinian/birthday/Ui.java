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
    boolean compact(){
        Configuration c=getResources().getConfiguration();
        return c.screenWidthDp<355 || c.fontScale>1.16f;
    }
    void colors(){
        dark=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        bg=dark?0xff101513:0xfff4f7f5; panel=dark?0xff1b2320:Color.WHITE;
        fg=dark?0xffeff6f1:0xff172922;sub=dark?0xffb4c2bb:0xff596c63;
        green=dark?0xff89e0b7:0xff096444;mint=dark?0xff193e31:0xffdaf2e5;
        line=dark?0xff36423b:0xffe5ede8;orange=dark?0xffffbf70:0xff965112;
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
        LinearLayout v=box(true);pad(v,back==null?14:5,6);shell.addView(v,0,lp(MATCH_PARENT,WRAP_CONTENT));
        if(back!=null){
            Artwork a=new Artwork(this,"返回",fg);pad(a,11,11);v.addView(a,lp(dp(48),dp(48)));click(a,back);a.setContentDescription("返回");
        }else if(title.equals("岁岁念")){
            ImageView a=new ImageView(this);
            a.setBackgroundResource(R.drawable.brand);
            a.setImageResource(R.drawable.sui_ribbon);
            pad(a,2,2);
            v.addView(a,lp(dp(36),dp(36)));
        }
        TextView h=txt(title,back==null?27:21,fg,true);h.setMinHeight(dp(48));pad(h,back==null?7:2,4);weight(v,h);
        if(action==null)return;
        if(action.equals("添加")){
            LinearLayout add=box(true);pad(add,4,4);
            Artwork plus=new Artwork(this,action,dark?bg:Color.WHITE);pad(plus,7,7);
            plus.setBackground(rounded(green,20));add.addView(plus,lp(dp(40),dp(40)));
            v.addView(add,lp(dp(48),dp(48)));click(add,press);add.setContentDescription("添加家人");
        }else{
            TextView t=txt(action,17,green,true);t.setMinHeight(dp(48));pad(t,12,6);v.addView(t);click(t,press);
        }
    }
    LinearLayout card(){
        LinearLayout v=box(false);v.setBackground(rounded(panel,18));v.setClipToOutline(true);
        body.addView(v,lp(MATCH_PARENT,WRAP_CONTENT));return v;
    }
    void heading(String title){
        TextView t=txt(title,16,fg,true);t.setPadding(dp(3),dp(20),0,dp(10));
        if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        body.addView(t);
    }
    void hint(String s){TextView t=txt(s,14,sub,false);pad(t,6,9);t.setLineSpacing(dp(3),1);body.addView(t);}
    void divide(LinearLayout v){
        divide(v,16);
    }
    void divide(LinearLayout v,int inset){
        if(v.getChildCount()==0)return;
        View d=new View(this);d.setBackgroundColor(line);LinearLayout.LayoutParams l=lp(MATCH_PARENT,1);
        l.setMargins(dp(inset),0,dp(16),0);v.addView(d,l);
    }
    LinearLayout item(LinearLayout parent,String name,String value,Runnable press){
        divide(parent);LinearLayout r=row(parent);pad(r,16,12);r.setMinimumHeight(dp(54));
        TextView n=txt(name,16,fg,false);
        TextView t=txt(value,15,press==null?sub:green,false);
        t.setMaxLines(2);t.setEllipsize(TextUtils.TruncateAt.END);
        float width=dp(getResources().getConfiguration().screenWidthDp-88);
        if(!value.isEmpty() && n.getPaint().measureText(name)+t.getPaint().measureText(value)>width){
            LinearLayout stack=box(false);weight(r,stack);
            stack.addView(n);space(stack,4);stack.addView(t);
        }else{
            weight(r,n);r.addView(t);
        }
        if(press!=null){chevron(r);click(r,press);}
        return r;
    }
    void chevron(LinearLayout parent){
        Artwork arrow=new Artwork(this,"详情",sub);
        arrow.setPadding(dp(6),0,0,0);parent.addView(arrow,lp(dp(21),dp(18)));
    }
    void detail(LinearLayout parent,String text){
        TextView t=txt(text,14,sub,false);t.setLineSpacing(dp(4),1);
        t.setPadding(dp(16),0,dp(16),dp(14));parent.addView(t);
    }
    void segments(LinearLayout parent,String[] labels,int active,java.util.function.IntConsumer select){
        LinearLayout track=box(true);track.setBackground(rounded(bg,13));pad(track,3,3);
        LinearLayout.LayoutParams margin=lp(MATCH_PARENT,WRAP_CONTENT);
        margin.setMargins(dp(12),dp(12),dp(12),dp(6));parent.addView(track,margin);
        for(int i=0;i<labels.length;i++){
            int index=i;
            TextView option=txt(labels[i],14,i==active?(dark?bg:Color.WHITE):sub,i==active);
            option.setGravity(CENTER);option.setMinHeight(dp(48));pad(option,2,6);
            option.setSelected(i==active);
            if(i==active)option.setBackground(rounded(green,10));
            weight(track,option);click(option,()->select.accept(index));
        }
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
        int idx=p.name.isEmpty()?0:Math.floorMod(p.name.codePointAt(0),5);
        String initial=p.name.isEmpty()?"人":p.name.substring(0,p.name.offsetByCodePoints(0,1));
        int[] inks=dark?new int[]{green,0xffffbeb0,0xffdac6ff,0xffb7dafa,0xffffdda0}
                :new int[]{green,0xff9b493a,0xff654585,0xff315d81,0xff82551c};
        int[] fills=dark?new int[]{mint,0xff4a302e,0xff3b304b,0xff233c50,0xff493923}
                :new int[]{mint,0xffffe6dc,0xffeee7ff,0xffe0effc,0xffffefcd};
        TextView icon=txt(initial,18,inks[idx],true);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setBackground(rounded(fills[idx],size));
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
        ask(title,value,help,limit,false,save);
    }
    void ask(String title,String value,String help,int limit,boolean numeric,java.util.function.Consumer<String> save){
        EditText t=input(value,"",limit);LinearLayout v=box(false);pad(v,22,5);v.addView(t);
        if(numeric){t.setInputType(InputType.TYPE_CLASS_NUMBER);t.selectAll();}
        if(!help.isEmpty())v.addView(txt(help,14,sub,false));
        AlertDialog dia=new AlertDialog.Builder(this).setTitle(title).setView(v).setNegativeButton("取消",null).setPositiveButton("确定",null).show();
        dia.getButton(-1).setOnClickListener(x->{try{save.accept(t.getText().toString().trim());dia.dismiss();}catch(IllegalArgumentException ex){t.setError(ex.getMessage());}});
        t.requestFocus();dia.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
    }
}
