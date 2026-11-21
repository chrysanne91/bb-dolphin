package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Mẫu vector do người dùng cung cấp; dấu hoàn thành lấy từ tiến độ thật. */
final class LessonBubble extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable illustration;
    private final boolean done,current;
    LessonBubble(Context context,int index,boolean done,boolean available,boolean current) {
        super(context);this.done=done;this.current=current;
        int asset=current?R.drawable.roadmap_dolphin:!available?R.drawable.roadmap_locked:
                index%2==0?R.drawable.roadmap_book:R.drawable.roadmap_play;
        illustration=context.getDrawable(asset);setLayerType(View.LAYER_TYPE_SOFTWARE,null);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);canvas.save();canvas.scale(getWidth()/80f,getHeight()/80f);
        paint.setStyle(Paint.Style.FILL);paint.setShader(null);
        if(current) {
            paint.setColor(Color.argb(90,255,231,126));canvas.drawCircle(40,41,38,paint);
            paint.setShader(new RadialGradient(30,24,48,new int[]{Color.argb(230,238,255,255),Color.argb(140,105,213,231),Color.argb(210,255,240,172)},null,Shader.TileMode.CLAMP));
            canvas.drawCircle(40,40,33,paint);paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(Color.rgb(255,248,196));canvas.drawCircle(40,40,33,paint);
            illustration.setBounds(0,-5,83,78);
        } else illustration.setBounds(0,0,80,80);
        illustration.draw(canvas);
        if(done) {
            paint.setStyle(Paint.Style.FILL);paint.setColor(Color.rgb(39,174,96));canvas.drawCircle(62,18,11,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.5f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.WHITE);canvas.drawCircle(62,18,11,paint);
            Path check=new Path();check.moveTo(57,18);check.lineTo(60.5f,21.5f);check.lineTo(67,14.5f);canvas.drawPath(check,paint);
        }
        canvas.restore();
    }
}
