package vn.bbdolphin.offline;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.view.View;
import java.util.function.IntConsumer;

public final class ProfileActivity extends Activity {
    private LearnerSettings settings;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        settings = new LearnerSettings(this);
        render();
    }
    private String text(String value) { return DisplayText.translate(this, value); }
    private void render() {
        LinearLayout outer = Ui.column(this); outer.setBackgroundColor(Ui.BACKGROUND);
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout page = Ui.column(this); int pad = Ui.dp(this, 16); page.setPadding(pad,pad,pad,pad);
        scroll.addView(page); outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout header = Ui.card(this);
        header.addView(Ui.text(this,"🐬 BB Dolphin",26,Ui.INDIGO,true));
        header.addView(Ui.text(this,"Hồ sơ học tập",18,Ui.MUTED,false)); page.addView(header);
        LinearLayout card = Ui.card(this);
        choice(card,"Ngôn ngữ hiển thị",new String[]{"Tiếng Việt","English"}, settings.displayLanguage().equals("en") ? 1 : 0,
                index -> { settings.displayLanguage(index == 1 ? "en" : "vi"); render(); });
        StudyLanguage[] languages = StudyLanguage.values();
        String[] labels = java.util.Arrays.stream(languages).map(language -> text(language.label())).toArray(String[]::new);
        choice(card,"Ngôn ngữ tài liệu Cá nhân · Nói",labels,settings.studyLanguage().ordinal(),index -> settings.studyLanguage(languages[index]));
        card.addView(Ui.text(this,"Mục này dùng cho tài liệu Cá nhân · Nói. Lộ trình Hán ngữ sẽ theo giáo trình bạn gửi; Cambridge và Nghe hiện dùng tiếng Anh.",13,Ui.MUTED,false));
        Ui.gap(card,18);
        String[] durations = java.util.Arrays.stream(DailyStudyGoal.OPTIONS).mapToObj(minutes -> text(minutes + " phút/ngày")).toArray(String[]::new);
        int selected = 0;
        for(int i=0;i<DailyStudyGoal.OPTIONS.length;i++) if(DailyStudyGoal.OPTIONS[i] == settings.dailyMinutes()) selected=i;
        choice(card,"Mục tiêu mỗi ngày",durations,selected,index -> settings.dailyMinutes(DailyStudyGoal.OPTIONS[index]));
        card.addView(Ui.text(this,"Mặc định 5 phút. Lựa chọn được giữ cho các ngày sau; đủ mục tiêu mới hoàn thành ngày, có thể học thêm.",13,Ui.MUTED,false));
        page.addView(card);
        page.addView(Ui.button(this,"👥 Chọn gia sư · Giọng đọc",false,() -> TutorPicker.show(this,settings.studyLanguage(),() -> {})));
        page.addView(Ui.text(this,"Cài đặt được lưu trên thiết bị này.",13,Ui.MUTED,false));
        outer.addView(AppTabs.create(this,AppTabs.Tab.PROFILE,tab -> AppTabs.navigate(this,tab)));
        outer.setOnApplyWindowInsetsListener((view,insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(outer); outer.requestApplyInsets();
    }
    private void choice(LinearLayout card,String title,String[] options,int selected,IntConsumer change) {
        card.addView(Ui.text(this,title,17,Ui.INDIGO,true));
        Spinner spinner = new Spinner(this); spinner.setContentDescription(text(title));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spinner.setAdapter(adapter); spinner.setSelection(selected);
        card.addView(spinner,new LinearLayout.LayoutParams(-1,Ui.dp(this,52))); Ui.gap(card,12);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private int current = selected;
            @Override public void onItemSelected(AdapterView<?> parent,View view,int index,long id) {
                if(current == index) return; current=index; change.accept(index);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }
}
