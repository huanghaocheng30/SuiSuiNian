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
        float width=getWidth()-getPaddingLeft()-getPaddingRight();
        float height=getHeight()-getPaddingTop()-getPaddingBottom();
        float size=Math.min(width,height);
        c.translate(getPaddingLeft()+(width-size)/2,getPaddingTop()+(height-size)/2);c.scale(size/100,size/100);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);p.setStrokeWidth(7);
        switch(kind){
            case "详情":p.setStrokeWidth(10);path(c,35,16,67,50,35,84);break;
            case "清空":path(c,22,22,78,78);path(c,78,22,22,78);break;
            case "搜索":
                c.drawCircle(42,42,30,p);path(c,64,64,90,90);break;
            case "确认":
                c.drawCircle(50,50,40,p);c.drawLine(50,29,50,54,p);c.drawPoint(50,72,p);break;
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
            default: cake(c);
        }
    }
    private void cake(Canvas c){
        p.setStrokeWidth(1.8f);
        // The candle, icing and leaves share a single coordinate system.
        p.setStyle(Paint.Style.FILL);p.setColor(0x2011442e);c.drawOval(6,79,97,96,p);
        oval(c,0xffa7d6b6,4,72,96,92);
        oval(c,0xfffff9e9,4,69,96,89);
        Path base=new Path();
        base.moveTo(14,47);base.lineTo(14,75);base.cubicTo(14,90,86,90,86,75);base.lineTo(86,47);base.close();
        paintShape(c,base,0xfff5cf8a);
        c.save();c.clipPath(base);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xffdb9060);p.setStrokeWidth(3.4f);
        c.drawArc(13,54,87,76,0,180,false,p);
        p.setColor(0xfffffae5);p.setStrokeWidth(3.3f);c.drawArc(13,58,87,80,0,180,false,p);
        p.setColor(0x14095635);p.setStyle(Paint.Style.FILL);c.drawRect(73,44,88,85,p);c.restore();
        p.setStrokeWidth(1.8f);
        Path cream=new Path();
        cream.moveTo(14,47);cream.lineTo(14,57);
        cream.cubicTo(15,64,21,58,24,61);cream.cubicTo(29,70,33,56,40,62);
        cream.cubicTo(45,69,50,69,54,64);cream.cubicTo(59,57,66,68,70,62);
        cream.cubicTo(74,56,79,65,86,56);cream.lineTo(86,47);
        paintShape(c,cream,0xfffffaec);
        oval(c,0xfffffbef,14,35,86,58);
        p.setColor(0xffe4ae68);p.setStrokeWidth(1.8f);
        path(c,27,48,31,50);path(c,56,51,60,50);path(c,64,42,66,43);
        p.setColor(ink);
        Path candle=new Path();candle.addRoundRect(46,24,54,46,2,2,Path.Direction.CW);
        paintShape(c,candle,0xffb5e1c2);
        for(int y=32;y<45;y+=6)c.drawLine(46,y,54,y-5,p);
        c.drawLine(50,24,50,19,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0x33ffbd48);c.drawCircle(50,14,13,p);
        Path flame=new Path();flame.moveTo(51,4);flame.cubicTo(49,9,39,18,50,21);
        flame.cubicTo(59,21,57,12,51,4);p.setColor(0xffed883a);c.drawPath(flame,p);
        p.setColor(0xffffe278);c.drawOval(48,13,53,20,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xffeea541);
        path(c,32,12,37,16);path(c,63,16,68,12);path(c,36,25,32,26);
        leaf(c,74,83,-48);leaf(c,83,80,47);leaf(c,87,72,-26);leaf(c,93,65,30);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);
        Path stem=new Path();stem.moveTo(66,91);stem.quadTo(92,86,92,62);c.drawPath(stem,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xffdf7055);
        c.drawCircle(31,41,4,p);c.drawCircle(38,44,3,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);path(c,31,36,34,32,38,37);
        p.setColor(0xffe8aa47);path(c,9,25,9,33);path(c,5,29,13,29);
        path(c,84,17,84,27);path(c,79,22,89,22);
    }
    private void leaf(Canvas c,float x,float y,float tilt){
        c.save();c.rotate(tilt,x,y);p.setStyle(Paint.Style.FILL);p.setColor(ink);
        c.drawOval(x-3.2f,y-7,x+3.2f,y+7,p);c.restore();
    }
    private void paintShape(Canvas c,Path shape,int fill){
        p.setStyle(Paint.Style.FILL);p.setColor(fill);c.drawPath(shape,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(ink);c.drawPath(shape,p);
    }
}
