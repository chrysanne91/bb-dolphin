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
        if(current){paint.setColor(Color.argb(100,255,229,139));paint.setShadowLayer(7,0,0,Color.rgb(255,225,133));canvas.drawCircle(40,40,33,paint);paint.clearShadowLayer();}
        paint.setShadowLayer(3,0,2,Color.argb(45,0,73,102));
        paint.setShader(new RadialGradient(29,19,61,new int[]{Color.argb(155,245,255,255),Color.argb(38,145,225,232),Color.argb(160,214,255,250)},null,Shader.TileMode.CLAMP));
        canvas.drawCircle(40,40,30,paint);paint.setShader(null);paint.clearShadowLayer();
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f);paint.setColor(Color.argb(205,237,255,255));canvas.drawCircle(40,40,30,paint);
        paint.setStrokeWidth(3);paint.setColor(Color.argb(160,255,255,255));canvas.drawArc(15,15,65,65,205,58,false,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.argb(190,255,255,255));canvas.drawOval(19,17,26,22,paint);
        if(!current)drawSymbol(canvas);
        if(done||!available) {
            paint.setStyle(Paint.Style.FILL);paint.setColor(done?Color.rgb(51,176,130):Color.rgb(139,161,178));canvas.drawCircle(64,16,9,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.8f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(Color.WHITE);canvas.drawCircle(64,16,9,paint);
            if(done){Path check=new Path();check.moveTo(59,16);check.lineTo(63,20);check.lineTo(69,12);canvas.drawPath(check,paint);}
            else{canvas.drawArc(61,10,67,17,180,180,false,paint);canvas.drawRoundRect(60,15,68,22,1,1,paint);}
        }
        canvas.restore();
    }
    private void fill(int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);}
    private void edge(int color){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f);paint.setStrokeJoin(Paint.Join.ROUND);paint.setColor(color);}
    private void drawSymbol(Canvas canvas) {
        int ink=available?Color.rgb(66,126,153):Color.rgb(126,158,171);
        if(icon==0) {
            Path book=new Path();book.moveTo(40,29);book.cubicTo(35,25,28,25,24,27);book.lineTo(24,51);book.cubicTo(31,49,35,50,40,54);book.cubicTo(45,50,50,49,56,51);book.lineTo(56,27);book.cubicTo(50,25,45,25,40,29);book.close();
            fill(Color.rgb(243,251,249));canvas.drawPath(book,paint);edge(ink);canvas.drawPath(book,paint);canvas.drawLine(40,29,40,54,paint);
        } else if(icon==1) {
            paint.setShader(new LinearGradient(0,27,0,52,Color.rgb(129,208,243),Color.rgb(54,151,211),Shader.TileMode.CLAMP));paint.setStyle(Paint.Style.FILL);canvas.drawRoundRect(24,27,56,52,5,5,paint);paint.setShader(null);edge(ink);canvas.drawRoundRect(24,27,56,52,5,5,paint);
            Path play=new Path();play.moveTo(36,33);play.lineTo(36,46);play.lineTo(47,39.5f);play.close();fill(Color.WHITE);canvas.drawPath(play,paint);
        } else if(icon==2) {
            fill(Color.rgb(242,249,244));canvas.drawRoundRect(26,23,52,55,3,3,paint);edge(ink);canvas.drawRoundRect(26,23,52,55,3,3,paint);
            for(int y=32;y<=48;y+=8){Path check=new Path();check.moveTo(30,y);check.lineTo(32,y+2);check.lineTo(35,y-2);canvas.drawPath(check,paint);canvas.drawLine(39,y,47,y,paint);}
            canvas.save();canvas.rotate(35,50,47);fill(Color.rgb(233,190,113));canvas.drawRoundRect(48,35,52,57,1,1,paint);edge(Color.rgb(159,130,91));canvas.drawRoundRect(48,35,52,57,1,1,paint);canvas.restore();
        } else if(icon==3) {
            fill(Color.rgb(225,190,107));Path cup=new Path();cup.moveTo(29,26);cup.lineTo(51,26);cup.lineTo(49,42);cup.quadTo(40,54,31,42);cup.close();canvas.drawPath(cup,paint);edge(Color.rgb(162,139,89));canvas.drawPath(cup,paint);canvas.drawArc(22,28,34,43,70,240,false,paint);canvas.drawArc(46,28,58,43,-130,240,false,paint);canvas.drawLine(40,46,40,55,paint);canvas.drawLine(33,55,47,55,paint);
        } else {
            fill(Color.rgb(177,136,87));canvas.drawRoundRect(25,33,55,54,3,3,paint);fill(Color.rgb(227,193,112));canvas.drawRoundRect(24,26,56,41,5,5,paint);edge(Color.rgb(141,123,83));canvas.drawRoundRect(24,26,56,41,5,5,paint);canvas.drawRoundRect(25,33,55,54,3,3,paint);fill(Color.rgb(246,219,146));canvas.drawRoundRect(36,36,44,46,2,2,paint);
        }
    }
}
