package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Nút kính trong suốt; icon nổi bên trong và trạng thái từ tiến độ thật. */
final class LessonBubble extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable symbol;
    private final boolean done,current,available;
    LessonBubble(Context context,int index,boolean done,boolean available,boolean current) {
        super(context);this.done=done;this.current=current;this.available=available;
        int icon = !available ? R.drawable.roadmap_step_lock
                : switch (index % 7) {
            case 0 -> R.drawable.roadmap_chest;
            case 1 -> R.drawable.roadmap_trophy;
            case 2 -> R.drawable.roadmap_pearl;
            case 3 -> R.drawable.roadmap_checklist;
            case 4 -> R.drawable.roadmap_open_book;
            case 5 -> R.drawable.roadmap_gift;
            default -> R.drawable.roadmap_step_play;
        };
        symbol=context.getDrawable(icon);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);canvas.save();canvas.scale(getWidth()/80f,getHeight()/80f);
        paint.setStyle(Paint.Style.FILL);paint.setShader(null);
        if(current){
            paint.setColor(Color.argb(90,255,247,193));paint.setShadowLayer(8,0,0,Color.rgb(255,225,133));canvas.drawCircle(40,40,34,paint);paint.clearShadowLayer();
        }
        paint.setShadowLayer(4,0,3,Color.argb(55,0,58,82));
        paint.setShader(new RadialGradient(27,17,58,new int[]{
                available?Color.rgb(248,255,255):Color.rgb(239,244,246),
                available?Color.rgb(205,244,246):Color.rgb(207,218,222),
                available?Color.rgb(214,238,232):Color.rgb(189,203,208)},null,Shader.TileMode.CLAMP));
        canvas.drawCircle(40,40,31,paint);paint.setShader(null);paint.clearShadowLayer();
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(4);paint.setColor(available?Color.rgb(255,255,255):Color.rgb(224,232,234));canvas.drawCircle(40,40,31,paint);
        paint.setStrokeWidth(2);paint.setColor(available?Color.rgb(177,130,91):Color.rgb(169,184,189));canvas.drawCircle(40,40,29,paint);
        paint.setStrokeWidth(3);paint.setColor(Color.argb(190,255,255,255));canvas.drawArc(16,15,64,64,205,58,false,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.argb(190,255,255,255));canvas.drawOval(20,17,29,23,paint);
        symbol.setBounds(25,25,55,55);symbol.draw(canvas);
        if(done) {
            paint.setStyle(Paint.Style.FILL);paint.setColor(done?Color.rgb(56,176,91):Color.rgb(137,157,166));canvas.drawCircle(65,15,10,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(Color.WHITE);canvas.drawCircle(65,15,10,paint);
            Path check=new Path();check.moveTo(59,15);check.lineTo(63,20);check.lineTo(71,10);canvas.drawPath(check,paint);
        } else if(!available) {
            paint.setStyle(Paint.Style.FILL);paint.setColor(Color.rgb(137,157,166));canvas.drawCircle(65,15,10,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(Color.WHITE);canvas.drawCircle(65,15,10,paint);
            canvas.drawArc(61,10,69,18,180,180,false,paint);canvas.drawRoundRect(60,15,70,21,2,2,paint);
        }
        canvas.restore();
    }

}
