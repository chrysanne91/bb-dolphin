package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Icon nét đồng nhất, không phụ thuộc chiều cao/baseline của emoji hệ thống. */
final class NavigationIcon extends View {
    private final AppTabs.Tab tab;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    NavigationIcon(Context context,AppTabs.Tab tab,int color) {
        super(context);this.tab=tab;paint.setColor(color);paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.8f);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);canvas.save();canvas.scale(getWidth()/26f,getHeight()/26f);
        Path path=new Path();
        switch(tab) {
            case HOME -> {path.moveTo(3,12);path.lineTo(13,3);path.lineTo(23,12);path.moveTo(5,11);path.lineTo(5,23);path.lineTo(10,23);path.lineTo(10,16);path.lineTo(16,16);path.lineTo(16,23);path.lineTo(21,23);path.lineTo(21,11);}
            case PRACTICE -> {path.moveTo(3,5);path.lineTo(10,3);path.lineTo(17,6);path.lineTo(23,4);path.lineTo(23,21);path.lineTo(17,23);path.lineTo(10,20);path.lineTo(3,22);path.close();path.moveTo(10,3);path.lineTo(10,20);path.moveTo(17,6);path.lineTo(17,23);}
            case PERSONAL -> {canvas.drawRoundRect(9,3,17,16,4,4,paint);canvas.drawArc(5,7,21,22,0,180,false,paint);path.moveTo(13,21);path.lineTo(13,25);path.moveTo(9,25);path.lineTo(17,25);}
            case READING -> {path.moveTo(13,6);path.cubicTo(9,3,5,3,2,5);path.lineTo(2,22);path.cubicTo(6,20,9,20,13,23);path.cubicTo(17,20,20,20,24,22);path.lineTo(24,5);path.cubicTo(20,3,17,3,13,6);path.lineTo(13,23);}
            case LISTENING -> {canvas.drawArc(4,3,22,23,180,180,false,paint);canvas.drawRoundRect(3,12,8,23,2,2,paint);canvas.drawRoundRect(18,12,23,23,2,2,paint);}
            case PROGRESS -> {canvas.drawRoundRect(4,15,8,23,1,1,paint);canvas.drawRoundRect(11,10,15,23,1,1,paint);canvas.drawRoundRect(18,4,22,23,1,1,paint);}
            case PROFILE -> {canvas.drawCircle(13,8,4,paint);canvas.drawArc(5,15,21,29,180,180,false,paint);canvas.drawLine(5,22,21,22,paint);}
            default -> { }
        }
        canvas.drawPath(path,paint);canvas.restore();
    }
}
