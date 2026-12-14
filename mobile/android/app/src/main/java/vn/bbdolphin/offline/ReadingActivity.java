package vn.bbdolphin.offline;

import android.app.Activity;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

public final class ReadingActivity extends Activity {
    private final List<ListeningLesson.Story> stories = new ArrayList<>();
    private ListeningLesson.Story story;
    private LinearLayout lineList;
    private ScrollView scroll;
    private MediaPlayer player;
    private int selectedLine = -1;
    private boolean playing;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            StudyLanguage language = new LearnerSettings(this).studyLanguage();
            stories.addAll(ListeningLesson.forLanguage(ListeningLesson.load(this), language));
            if (stories.isEmpty()) {
                showEmpty();
                return;
            }
            showStory(stories.get(0));
        } catch (Exception error) {
            android.util.Log.e("BBDolphin", "Cannot load reading stories", error);
            showEmpty();
        }
    }

    private void showEmpty() {
        LinearLayout outer = Ui.column(this);
        outer.setBackgroundColor(Ui.BACKGROUND);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this,20), Ui.dp(this,20), Ui.dp(this,20), Ui.dp(this,20));
        page.addView(Ui.text(this, "Đọc truyện",24,Ui.INDIGO,true));
        page.addView(Ui.text(this, "Chưa có câu chuyện phù hợp với ngôn ngữ đang học.",16,Ui.MUTED,false));
        outer.addView(page,new LinearLayout.LayoutParams(-1,0,1));
        outer.addView(AppTabs.create(this,AppTabs.Tab.READING,tab -> AppTabs.navigate(this,tab)));
        applyInsetsAndSet(outer);
    }

    private void showStory(ListeningLesson.Story selected) {
        stopPlayback();
        story = selected;
        selectedLine = -1;

        LinearLayout outer = Ui.column(this);
        outer.setBackgroundColor(Ui.BACKGROUND);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout page = Ui.column(this);
        page.setPadding(Ui.dp(this,12), Ui.dp(this,12), Ui.dp(this,12), Ui.dp(this,12));
        scroll.addView(page);
        outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout header = Ui.row(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.text(this,story.title(),20,Color.rgb(18,66,83),true);
        Ui.weighted(header,title);
        TextView back = Ui.text(this,"‹",28,Ui.INDIGO,true);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Quay lại");
        back.setFocusable(true);
        back.setOnClickListener(view -> AppTabs.navigate(this,AppTabs.Tab.PRACTICE));
        back.setMinimumWidth(Ui.dp(this,44));
        back.setMinHeight(Ui.dp(this,44));
        header.addView(back,new LinearLayout.LayoutParams(Ui.dp(this,44),Ui.dp(this,44)));
        page.addView(header);

        if (stories.size() > 1) {
            Spinner storyPicker = new Spinner(this);
            List<String> choices = new ArrayList<>();
            for (ListeningLesson.Story item : stories) choices.add(item.title());
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            storyPicker.setAdapter(adapter);
            storyPicker.setSelection(stories.indexOf(story));
            storyPicker.setContentDescription("Chọn câu chuyện");
            storyPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> parent,View view,int index,long id) {
                    if (stories.get(index) != story) showStory(stories.get(index));
                }
                @Override public void onNothingSelected(AdapterView<?> parent) {}
            });
            page.addView(storyPicker,new LinearLayout.LayoutParams(-1,Ui.dp(this,48)));
            Ui.gap(page,8);
        }

        ImageView scene = new ImageView(this);
        scene.setAdjustViewBounds(true);
        scene.setScaleType(ImageView.ScaleType.CENTER_CROP);
        scene.setClipToOutline(true);
        scene.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view,android.graphics.Outline outline) {
                outline.setRoundRect(0,0,view.getWidth(),view.getHeight(),Ui.dp(ReadingActivity.this,18));
            }
        });
        scene.setContentDescription("Minh họa câu chuyện " + story.title());
        try (var input = getAssets().open("listening/" + story.image())) {
            scene.setImageBitmap(BitmapFactory.decodeStream(input));
        } catch (Exception error) {
            scene.setImageDrawable(null);
        }
        page.addView(scene,new LinearLayout.LayoutParams(-1,Ui.dp(this,220)));
        Ui.gap(page,16);

        lineList = Ui.column(this);
        for (int index=0;index<story.lines().size();index++) {
            ListeningLesson.Line line=story.lines().get(index);
            LinearLayout row=Ui.column(this);
            row.setFocusable(true);
            row.setOnClickListener(view -> playLine(index));
            row.setPadding(Ui.dp(this,4),Ui.dp(this,8),Ui.dp(this,4),Ui.dp(this,8));
            row.setTag(index);

            TextView vietnamese=Ui.text(this,line.vietnamese(),19,Color.rgb(137,49,71),true);
            vietnamese.setTypeface(vietnamese.getTypeface(),Typeface.BOLD);
            TextView english=Ui.text(this,line.english(),19,Color.rgb(20,31,39),false);
            english.setTypeface(Typeface.SERIF,Typeface.NORMAL);
            row.addView(vietnamese);
            row.addView(english);
            lineList.addView(row);
            Ui.gap(lineList,4);
        }
        page.addView(lineList);
        Ui.gap(page,12);

        LinearLayout action=Ui.row(this);
        action.setBackgroundColor(Color.WHITE);
        action.setPadding(Ui.dp(this,12),Ui.dp(this,8),Ui.dp(this,12),Ui.dp(this,8));
        TextView listen=Ui.text(this,"Nghe câu chuyện",15,Ui.INDIGO,true);
        listen.setGravity(Gravity.CENTER);
        listen.setFocusable(true);
        listen.setOnClickListener(view -> playFromSelected());
        listen.setBackground(Ui.background(Color.rgb(229,246,239),14,this));
        listen.setPadding(Ui.dp(this,12),Ui.dp(this,12),Ui.dp(this,12),Ui.dp(this,12));
        Ui.weighted(action,listen);
        outer.addView(action,new LinearLayout.LayoutParams(-1,Ui.dp(this,60)));
        outer.addView(AppTabs.create(this,AppTabs.Tab.READING,tab -> AppTabs.navigate(this,tab)));
        applyInsetsAndSet(outer);
    }

    private void playFromSelected() {
        int start=selectedLine>=0?selectedLine:0;
        selectedLine=start;
        playLine(start);
    }

    private void playLine(int index) {
        stopPlayback();
        selectedLine=index;
        highlightLine(index);
        try {
            player=new MediaPlayer();
            var asset=getAssets().openFd("listening/"+story.id()+"-line-"+index+".mp3");
            player.setDataSource(asset.getFileDescriptor(),asset.getStartOffset(),asset.getLength());
            asset.close();
            player.setOnPreparedListener(media -> media.start());
            player.setOnCompletionListener(media -> {
                playing=false;
                int next=index+1;
                if(next<story.lines().size()) {
                    playLine(next);
                }
            });
            playing=true;
            player.prepareAsync();
        } catch (Exception error) {
            android.util.Log.w("BBDolphin","Cannot play reading line",error);
            playing=false;
        }
    }

    private void highlightLine(int index) {
        if (lineList==null) return;
        for(int row=0;row<lineList.getChildCount();row++) {
            View child=lineList.getChildAt(row);
            Object tag=child.getTag();
            if(tag instanceof Integer) {
                boolean active=((Integer)tag)==index;
                child.setBackground(active
                        ?Ui.background(Color.rgb(229,246,239),14,this)
                        :Ui.background(Color.WHITE,14,this));
            }
        }
        View selected=lineList.findViewWithTag(index);
        if(selected!=null) {
            int[] position=new int[2];
            selected.getLocationInWindow(position);
            scroll.smoothScrollTo(0,Math.max(0,position[1]-Ui.dp(this,100)));
        }
    }

    private void stopPlayback() {
        playing=false;
        if(player!=null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player=null;
        }
    }

    private void applyInsetsAndSet(LinearLayout outer) {
        outer.setOnApplyWindowInsetsListener((view,insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(outer);
        outer.requestApplyInsets();
    }

    @Override protected void onPause() {
        stopPlayback();
        super.onPause();
    }

    @Override protected void onDestroy() {
        stopPlayback();
        super.onDestroy();
    }
}
