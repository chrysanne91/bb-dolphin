package vn.bbdolphin.offline;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;

public final class PracticeActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout outer=Ui.column(this);outer.setBackgroundColor(Ui.BACKGROUND);
        ScrollView scroll=new ScrollView(this);LinearLayout page=Ui.column(this);
        page.setPadding(Ui.dp(this,18),Ui.dp(this,16),Ui.dp(this,18),Ui.dp(this,16));scroll.addView(page);
        outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout hero=Ui.row(this);
        LinearLayout intro=Ui.column(this);intro.addView(Ui.text(this,"Luyện tập",26,Ui.INDIGO,true));
        intro.addView(Ui.text(this,"Chọn kỹ năng bạn muốn luyện hôm nay.",14,Ui.MUTED,false));Ui.weighted(hero,intro);
        hero.addView(new MascotView(this,"practice"),new LinearLayout.LayoutParams(Ui.dp(this,90),Ui.dp(this,90)));page.addView(hero);Ui.gap(page,18);
        addPath(page,AppTabs.Tab.PERSONAL,"Cá nhân · Nói","Luyện nói từ tài liệu của bạn","Nhập PDF, TXT, ảnh hoặc văn bản; tài liệu giữ trên thiết bị.",Color.rgb(0,132,118));
        StudyLanguage language = new LearnerSettings(this).studyLanguage();
        String listeningDescription = language == StudyLanguage.EN
                ? "Phụ đề Anh–Việt, game từ vựng và luyện từng câu."
                : "Lộ trình theo giáo án " + language.name + "; bài chỉ mở khi có nội dung phù hợp.";
        addPath(page,AppTabs.Tab.LISTENING,"Nghe","Nghe, ghi nhớ và nói lại",listeningDescription,Color.rgb(35,135,181));
        addPath(page,AppTabs.Tab.READING,"Reading · Đọc","Không gian đọc truyện","Lộ trình đọc đang được chuẩn bị.",Color.rgb(119,96,162));
        outer.addView(AppTabs.create(this,AppTabs.Tab.PRACTICE,tab->AppTabs.navigate(this,tab)));
        outer.setOnApplyWindowInsetsListener((view,insets)->{view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;});
        setContentView(outer);outer.requestApplyInsets();
    }
    private void addPath(LinearLayout page,AppTabs.Tab tab,String title,String subtitle,String description,int color) {
        LinearLayout card=Ui.card(this),row=Ui.row(this);
        android.widget.FrameLayout badge=new android.widget.FrameLayout(this);badge.setBackground(Ui.background(Color.rgb(232,245,247),16,this));
        android.widget.FrameLayout.LayoutParams iconSize=new android.widget.FrameLayout.LayoutParams(Ui.dp(this,28),Ui.dp(this,28),Gravity.CENTER);
        badge.addView(new NavigationIcon(this,tab,color),iconSize);row.addView(badge,new LinearLayout.LayoutParams(Ui.dp(this,52),Ui.dp(this,52)));
        LinearLayout caption=Ui.column(this);caption.setPadding(Ui.dp(this,12),0,0,0);
        caption.addView(Ui.text(this,title,19,color,true));caption.addView(Ui.text(this,subtitle,13,Ui.MUTED,false));Ui.weighted(row,caption);card.addView(row);
        Ui.gap(card,12);card.addView(Ui.text(this,description,14,Ui.MUTED,false));Ui.gap(card,12);
        card.addView(Ui.button(this,"Mở lộ trình →",true,()->AppTabs.navigate(this,tab)));page.addView(card);
    }
}
