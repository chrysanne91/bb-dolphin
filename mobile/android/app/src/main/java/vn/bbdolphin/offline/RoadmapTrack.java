package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import java.util.function.Consumer;

/** Nền minh họa tách khỏi điểm bài thật; đường S có tiếp tuyến mềm ở mỗi nút. */
final class RoadmapTrack extends LinearLayout {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path route=new Path();
    private final Bitmap ocean;
    private final android.graphics.drawable.Drawable pearl;
    private final android.view.ViewTreeObserver.OnScrollChangedListener redraw=this::invalidate;
    private boolean currentPlaced;
    RoadmapTrack(Context context) {
        super(context);setOrientation(VERTICAL);setWillNotDraw(false);
        ocean=BitmapFactory.decodeResource(getResources(),R.drawable.ocean_map);
        pearl=context.getDrawable(R.drawable.roadmap_pearl);
        GradientDrawable frame=Ui.background(Color.rgb(19,169,199),20,context);
        setBackground(frame);setClipToOutline(true);setPadding(0,Ui.dp(context,24),0,Ui.dp(context,24));
    }
    void addLesson(Curriculum.Topic topic,boolean completed,int index,Consumer<String> open) {
        Context context=getContext();boolean available=!topic.entries().isEmpty();
        boolean current=available&&!completed&&!currentPlaced;if(current)currentPlaced=true;
        FrameLayout stop=new FrameLayout(context);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,Ui.dp(context,128));stop.setLayoutParams(size);
        LessonBubble bubble=new LessonBubble(context,index,completed,available,current);
        FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(Ui.dp(context,76),Ui.dp(context,76),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        badge.topMargin=Ui.dp(context,2);stop.addView(bubble,badge);
        String state=completed?"Đã hoàn thành":available?current?"Học tiếp":"Mở bài":"Chưa có bài luyện";
        bubble.setContentDescription(topic.title()+", "+state);bubble.setEnabled(available);bubble.setFocusable(available);
        if(available)bubble.setOnClickListener(v->open.accept(topic.slug()));
        TextView label=Ui.text(context,(index+1)+" · "+topic.title(),12,Color.rgb(18,66,83),true);
        label.setGravity(Gravity.CENTER);label.setMaxLines(2);label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(Ui.dp(context,9),Ui.dp(context,4),Ui.dp(context,9),Ui.dp(context,4));
        label.setBackground(Ui.background(Color.argb(238,255,255,255),12,context));label.setElevation(Ui.dp(context,2));
        FrameLayout.LayoutParams title=new FrameLayout.LayoutParams(Ui.dp(context,164),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        title.topMargin=Ui.dp(context,80);stop.addView(label,title);
        if(available){label.setOnClickListener(v->open.accept(topic.slug()));label.setContentDescription(topic.title()+", "+state);label.setFocusable(true);}
        else {label.setText((index+1)+" · Chưa có bài luyện\n"+topic.title());label.setTextColor(Ui.MUTED);}
        if(current){
            TextView hint=Ui.text(context,"Học tiếp nhé!",10,Color.rgb(25,80,91),true);
            hint.setPadding(Ui.dp(context,7),Ui.dp(context,4),Ui.dp(context,7),Ui.dp(context,4));
            hint.setBackground(Ui.background(Color.rgb(255,249,223),10,context));
            FrameLayout.LayoutParams tip=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.RIGHT);
            tip.topMargin=Ui.dp(context,8);tip.rightMargin=Ui.dp(context,8);stop.addView(hint,tip);
        }
        stop.setTag(bubble);addView(stop);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);float density=getResources().getDisplayMetrics().density;
        // Nền neo theo khung nhìn, tránh nối đáy biển với mặt nước khi cuộn chặng dài.
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        Rect visible=new Rect();getLocalVisibleRect(visible);
        float top=visible.top,height=Math.max(512*density,visible.height());
        canvas.drawBitmap(ocean,null,new RectF(0,top,getWidth(),top+height),paint);
        for(int i=1;i<getChildCount();i+=4) {
            float y=getChildAt(i).getY()+12*density;
            int x=(int)(getWidth()-60*density);
            pearl.setBounds(x,(int)y,x+(int)(42*density),(int)(y+42*density));pearl.draw(canvas);
        }
        route.rewind();float center=getWidth()/2f,previousY=0;
        for(int i=0;i<getChildCount();i++) {
            FrameLayout row=(FrameLayout)getChildAt(i);android.view.View bubble=(android.view.View)row.getTag();
            float y=row.getY()+bubble.getY()+bubble.getHeight()/2f;
            if(i==0)route.moveTo(center,y);
            else {
                float bend=(i%2==0?1:-1)*getWidth()*.48f;
                float gap=y-previousY;
                route.cubicTo(center+bend,previousY+gap*.28f,center+bend,y-gap*.28f,center,y);
            }
            previousY=y;
        }
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(29*density);paint.setColor(Color.argb(95,50,147,157));canvas.drawPath(route,paint);
        paint.setStrokeWidth(24*density);paint.setColor(Color.argb(175,243,224,167));canvas.drawPath(route,paint);
        paint.setStrokeWidth(2*density);paint.setColor(Color.argb(150,255,250,216));
        paint.setPathEffect(new DashPathEffect(new float[]{2*density,12*density},0));canvas.drawPath(route,paint);paint.setPathEffect(null);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();getViewTreeObserver().addOnScrollChangedListener(redraw);}
    @Override protected void onDetachedFromWindow(){getViewTreeObserver().removeOnScrollChangedListener(redraw);super.onDetachedFromWindow();}
}
