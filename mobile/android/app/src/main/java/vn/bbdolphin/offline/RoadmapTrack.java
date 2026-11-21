package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Nền minh họa tách khỏi điểm bài thật; đường S có tiếp tuyến mềm ở mỗi nút. */
final class RoadmapTrack extends LinearLayout {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path route=new Path();
    private final Bitmap ocean;
    private final List<FrameLayout> lessonRows=new ArrayList<>();
    private final android.view.ViewTreeObserver.OnScrollChangedListener redraw=this::invalidate;
    private boolean currentPlaced;
    RoadmapTrack(Context context) {
        super(context);setOrientation(VERTICAL);setWillNotDraw(false);
        ocean=BitmapFactory.decodeResource(getResources(),R.drawable.ocean_map);
        GradientDrawable frame=Ui.background(Color.rgb(19,169,199),20,context);
        setBackground(frame);setClipToOutline(true);
        setPadding(Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,24));
    }
    void addChrome(android.view.View view) {
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin=Ui.dp(getContext(),8);
        addView(view,params);
    }
    void addChrome(android.view.View view,LinearLayout.LayoutParams params) {
        params.bottomMargin=Ui.dp(getContext(),4);
        addView(view,params);
    }
    void clearLessons() {
        for(FrameLayout row:lessonRows)removeView(row);
        lessonRows.clear();currentPlaced=false;
    }
    void addLesson(Curriculum.Topic topic,boolean completed,int index,Consumer<String> open) {
        Context context=getContext();boolean available=!topic.entries().isEmpty();
        boolean current=available&&!completed&&!currentPlaced;if(current)currentPlaced=true;
        FrameLayout stop=new FrameLayout(context);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,Ui.dp(context,112));stop.setLayoutParams(size);
        List<android.view.View> offsetViews=new ArrayList<>();
        LessonBubble bubble=new LessonBubble(context,index,completed,available,current);
        FrameLayout.LayoutParams badge=new FrameLayout.LayoutParams(Ui.dp(context,76),Ui.dp(context,76),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        badge.topMargin=Ui.dp(context,2);stop.addView(bubble,badge);offsetViews.add(bubble);
        String state=completed?"Đã hoàn thành":available?current?"Học tiếp":"Mở bài":"Chưa có bài luyện";
        String detail=topic.title()+" · "+state;
        bubble.setContentDescription(detail);bubble.setFocusable(true);
        Runnable choose=()->{if(available)open.accept(topic.slug());else Toast.makeText(context,detail,Toast.LENGTH_SHORT).show();};
        bubble.setOnClickListener(v->choose.run());
        bubble.setOnLongClickListener(v->{Toast.makeText(context,detail,Toast.LENGTH_SHORT).show();return true;});
        if(current){
            MascotView mascot=new MascotView(context,"practice");
            FrameLayout.LayoutParams mascotSize=new FrameLayout.LayoutParams(Ui.dp(context,110),Ui.dp(context,110),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
            mascotSize.topMargin=-Ui.dp(context,14);mascot.setScaleX(1.3f);mascot.setScaleY(1.3f);
            mascot.setOnClickListener(v->choose.run());stop.addView(mascot,mascotSize);offsetViews.add(mascot);
            TextView hint=Ui.text(context,"Học tiếp nhé!",10,Color.rgb(25,80,91),true);
            hint.setPadding(Ui.dp(context,7),Ui.dp(context,4),Ui.dp(context,7),Ui.dp(context,4));
            hint.setBackground(Ui.background(Color.rgb(255,249,223),10,context));
            FrameLayout.LayoutParams tip=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
            tip.topMargin=Ui.dp(context,8);tip.leftMargin=Ui.dp(context,42);stop.addView(hint,tip);offsetViews.add(hint);
        }
        stop.setTag(bubble);
        stop.addOnLayoutChangeListener((view,left,top,right,bottom,oldLeft,oldTop,oldRight,oldBottom)->{
            float offset=index==0?0:(index%2==1?-1f:1f)*view.getWidth()*.23f;
            for(android.view.View item:offsetViews)item.setTranslationX(offset);
        });
        lessonRows.add(stop);addView(stop);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);float density=getResources().getDisplayMetrics().density;
        // Nền neo theo khung nhìn, tránh nối đáy biển với mặt nước khi cuộn chặng dài.
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setAlpha(255);
        Rect visible=new Rect();getLocalVisibleRect(visible);
        float top=visible.top,height=Math.max(512*density,visible.height());
        canvas.drawBitmap(ocean,null,new RectF(0,top,getWidth(),top+height),paint);
        route.rewind();float previousX=0,previousY=0;
        for(int i=0;i<lessonRows.size();i++) {
            FrameLayout row=lessonRows.get(i);android.view.View bubble=(android.view.View)row.getTag();
            float x=row.getX()+bubble.getX()+bubble.getWidth()/2f;
            float y=row.getY()+bubble.getY()+bubble.getHeight()/2f;
            if(i==0)route.moveTo(x,y);
            else {
                float bend=(i%2==0?-1:1)*getWidth()*.22f;
                float gap=y-previousY;
                route.cubicTo(previousX+bend,previousY+gap*.3f,x+bend,y-gap*.3f,x,y);
            }
            previousX=x;previousY=y;
        }
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(31*density);paint.setColor(Color.argb(45,67,145,163));canvas.drawPath(route,paint);
        paint.setStrokeWidth(26*density);paint.setColor(Color.argb(155,231,224,177));canvas.drawPath(route,paint);
        paint.setStrokeWidth(2*density);paint.setColor(Color.argb(65,255,250,216));
        paint.setPathEffect(new DashPathEffect(new float[]{2*density,12*density},0));canvas.drawPath(route,paint);paint.setPathEffect(null);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();getViewTreeObserver().addOnScrollChangedListener(redraw);}
    @Override protected void onDetachedFromWindow(){getViewTreeObserver().removeOnScrollChangedListener(redraw);super.onDetachedFromWindow();}
}
