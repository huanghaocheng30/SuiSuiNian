package org.suisuinian.birthday;

import android.view.View;
import android.content.Context;
import android.graphics.*;

final class Artwork extends View {
    final String kind;final int ink;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Artwork(Context ctx,String type,int color){super(ctx);kind=type;ink=color;}
    void oval(Canvas c,int color,float l,float t,float r,float b){
        p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawOval(l,t,r,b,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);c.drawOval(l,t,r,b,p);
    }
    void path(Canvas c,float... pts){
        Path line=new Path();line.moveTo(pts[0],pts[1]);
        for(int i=2;i<pts.length;i+=2)line.lineTo(pts[i],pts[i+1]);
        c.drawPath(line,p);
    }
    @Override protected void onDraw(Canvas c){
        float size=Math.min(getWidth(),getHeight());
        c.translate((getWidth()-size)/2,(getHeight()-size)/2);c.scale(size/100,size/100);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);p.setStrokeWidth(7);
        switch(kind){
            case "首页":
                path(c,10,45,50,11,90,45,83,45,83,86,60,86,60,62,40,62,40,86,17,86,17,45,10,45);break;
            case "家人":
                c.drawCircle(36,33,17,p);c.drawArc(6,57,66,106,180,180,false,p);
                c.drawArc(44,17,76,49,-72,144,false,p);c.drawArc(43,57,93,105,-74,74,false,p);break;
            case "设置":
                c.drawCircle(50,50,14,p);c.drawCircle(50,50,32,p);
                for(int i=0;i<8;i++){c.drawLine(50,9,50,17,p);c.rotate(45,50,50);}break;
            case "返回":path(c,45,18,13,50,45,82);c.drawLine(13,50,90,50,p);break;
            case "添加":c.drawLine(50,15,50,85,p);c.drawLine(15,50,85,50,p);break;
            case "日历":
                c.drawRoundRect(12,21,88,88,13,13,p);c.drawLine(12,40,88,40,p);
                c.drawLine(30,12,30,28,p);c.drawLine(70,12,70,28,p);
                Path heart=new Path();heart.moveTo(50,76);heart.cubicTo(12,53,46,43,50,57);heart.cubicTo(54,43,88,53,50,76);
                p.setStyle(Paint.Style.FILL);c.drawPath(heart,p);break;
            default:
                p.setStrokeWidth(2.1f);
                oval(c,0xffe2ecdb,5,69,88,91);
                oval(c,0xfffae3b8,12,62,81,85);
                p.setStyle(Paint.Style.FILL);p.setColor(0xfffae3b8);c.drawRect(12,46,81,74,p);
                p.setColor(0xffdca85e);c.drawArc(12,53,81,76,0,180,true,p);
                p.setColor(0xfffff9eb);c.drawRect(12,46,81,63,p);
                p.setColor(ink);p.setStyle(Paint.Style.STROKE);
                c.drawLine(12,46,12,74,p);c.drawLine(81,46,81,74,p);
                Path cream=new Path();cream.moveTo(12,60);
                for(int i=0;i<3;i++)cream.rCubicTo(9,18,14,-14,23,0);
                p.setStyle(Paint.Style.FILL);p.setColor(0xfffae3b8);c.drawPath(cream,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(ink);c.drawPath(cream,p);
                oval(c,0xfffff9eb,12,34,81,57);
                p.setStyle(Paint.Style.FILL);p.setColor(0xffe7f8eb);c.drawRect(43,23,50,45,p);
                p.setStyle(Paint.Style.STROKE);p.setColor(ink);c.drawRoundRect(43,23,50,45,2,2,p);
                for(int i=0;i<3;i++)c.drawLine(43,31+6*i,50,25+6*i,p);
                p.setColor(0xffefaa32);p.setStyle(Paint.Style.FILL);
                Path flame=new Path();flame.moveTo(47,4);flame.cubicTo(48,10,57,19,47,21);flame.cubicTo(37,19,46,10,47,4);c.drawPath(flame,p);
                c.drawLine(34,11,38,15,p);c.drawLine(56,14,60,10,p);
                p.setColor(ink);p.setStyle(Paint.Style.STROKE);
                c.drawArc(53,32,95,85,4,88,false,p);p.setStyle(Paint.Style.FILL);
                c.save();c.rotate(26,94,55);c.drawOval(91,46,97,60,p);c.restore();
                c.save();c.rotate(-20,89,65);c.drawOval(86,58,92,71,p);c.restore();
                c.save();c.rotate(53,92,73);c.drawOval(89,65,95,81,p);c.restore();
                c.save();c.rotate(-33,80,75);c.drawOval(77,68,83,82,p);c.restore();
        }
    }
}
