package org.suisuinian.birthday;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** The same mint wash behind the home header and the smaller summary panels. */
final class Artwork extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean dark;
    private final int radius;
    Artwork(boolean dark,int radius){this.dark=dark;this.radius=radius;}
    @Override protected void onBoundsChange(Rect b){
        if(b.isEmpty())return;
        Shader base=new LinearGradient(0,0,0,b.height(),
                dark?0xff123632:0xffe3faf3,dark?0xff114840:0xffd3f6ec,Shader.TileMode.CLAMP);
        Shader glow=new RadialGradient(b.width()*.86f,b.height()*.85f,b.width()*.48f,
                dark?0x53556039:0xeefff6de,Color.TRANSPARENT,Shader.TileMode.CLAMP);
        paint.setShader(new ComposeShader(base,glow,PorterDuff.Mode.SRC_OVER));
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();c.drawRoundRect(b.left,b.top,b.right,b.bottom,radius,radius,paint);
    }
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
