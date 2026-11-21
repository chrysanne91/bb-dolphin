package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Nút kính trong suốt; icon nổi bên trong và trạng thái từ tiến độ thật. */
final class LessonBubble extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int icon;
    private final boolean done,current,available;
    LessonBubble(Context context,int index,boolean done,boolean available,boolean current) {
        super(context);this.done=done;this.current=current;this.available=available;icon=index%5;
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
        drawSymbol(canvas);
        if(done||!available) {
            paint.setStyle(Paint.Style.FILL);paint.setColor(done?Color.rgb(56,176,91):Color.rgb(137,157,166));canvas.drawCircle(65,15,10,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.2f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(Color.WHITE);canvas.drawCircle(65,15,10,paint);
            if(done){Path check=new Path();check.moveTo(59,15);check.lineTo(63,20);check.lineTo(71,10);canvas.drawPath(check,paint);}
            else{canvas.drawArc(60,9,66,15,180,180,false,paint);canvas.drawRoundRect(59,14,67,21,1,1,paint);}
        }
        canvas.restore();
    }
    private void fill(int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);}
    private void edge(int color){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f);paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(color);}
    private void drawSymbol(Canvas canvas) {
        int ink=available?Color.rgb(48,127,158):Color.rgb(126,158,171);
        if(icon==0) {
            fill(Color.rgb(255,169,190));Path shell=new Path();shell.moveTo(40,54);shell.cubicTo(23,53,17,43,21,35);shell.cubicTo(24,27,32,27,36,30);shell.cubicTo(39,20,49,20,53,30);shell.cubicTo(61,27,68,34,63,43);shell.cubicTo(60,50,51,54,40,54);shell.close();canvas.drawPath(shell,paint);edge(Color.rgb(190,91,111));canvas.drawPath(shell,paint);canvas.drawLine(40,30,40,54,paint);canvas.drawLine(31,33,40,54,paint);canvas.drawLine(49,33,40,54,paint);canvas.drawLine(23,38,40,54,paint);canvas.drawLine(57,38,40,54,paint);
            fill(Color.rgb(255,211,223));canvas.drawOval(27,27,39,37,paint);
        } else if(icon==1) {
            paint.setShader(new LinearGradient(23,26,57,54,Color.rgb(91,193,237),Color.rgb(36,132,205),Shader.TileMode.CLAMP));canvas.drawRoundRect(24,26,56,54,7,7,paint);paint.setShader(null);edge(ink);canvas.drawRoundRect(24,26,56,54,7,7,paint);
            Path play=new Path();play.moveTo(35,32);play.lineTo(35,48);play.lineTo(50,40);play.close();fill(Color.WHITE);canvas.drawPath(play,paint);
        } else if(icon==2) {
            fill(Color.rgb(238,246,248));canvas.drawRoundRect(25,35,55,55,4,4,paint);edge(ink);canvas.drawRoundRect(25,35,55,55,4,4,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(5);canvas.drawArc(29,23,51,43,180,180,false,paint);
            fill(Color.rgb(255,196,94));canvas.drawCircle(40,44,4,paint);canvas.drawRoundRect(38,44,42,50,1,1,paint);
        } else if(icon==3) {
            fill(Color.rgb(250,253,252));Path book=new Path();book.moveTo(40,31);book.cubicTo(34,27,27,27,22,29);book.lineTo(22,53);book.cubicTo(29,51,35,51,40,55);book.cubicTo(45,51,51,51,58,53);book.lineTo(58,29);book.cubicTo(51,27,46,27,40,31);book.close();canvas.drawPath(book,paint);edge(ink);canvas.drawPath(book,paint);canvas.drawLine(40,31,40,55,paint);
        } else {
            fill(Color.rgb(255,202,73));Path cup=new Path();cup.moveTo(27,27);cup.lineTo(53,27);cup.lineTo(50,42);cup.quadTo(40,53,30,42);cup.close();canvas.drawPath(cup,paint);edge(Color.rgb(163,117,57));canvas.drawPath(cup,paint);canvas.drawArc(20,29,34,43,70,230,false,paint);canvas.drawArc(46,29,60,43,-130,230,false,paint);canvas.drawLine(40,50,40,57,paint);canvas.drawLine(32,57,48,57,paint);
        }
    }
}
