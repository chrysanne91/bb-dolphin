package vn.bbdolphin.offline;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Chọn giọng thật có trên thiết bị, không tạo nhân vật/giọng online giả. */
final class TutorPicker {
    static void show(Activity activity,StudyLanguage language,Runnable saved) {
        LearnerSettings settings = new LearnerSettings(activity);
        AudioCoach audio = new AudioCoach(activity);
        Dialog dialog = new Dialog(activity) {
            @Override public void onWindowFocusChanged(boolean focused) {
                super.onWindowFocusChanged(focused);
                if (!focused) audio.stopPlayback();
            }
        };
        dialog.setOwnerActivity(activity);
        LinearLayout page = Ui.column(activity); int pad=Ui.dp(activity,18); page.setPadding(pad,pad,pad,pad);
        page.setBackground(Ui.background(Ui.BACKGROUND,24,activity));
        page.addView(Ui.text(activity,"Chọn gia sư · Giọng đọc",23,Ui.INDIGO,true));
        page.addView(Ui.text(activity,language.label(),16,Ui.MUTED,false));
        TextView status = Ui.text(activity,"Đang tải giọng trên thiết bị…",14,Ui.MUTED,false); page.addView(status);
        ScrollView scroll = new ScrollView(activity); LinearLayout options=Ui.column(activity); scroll.addView(options);
        page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        String[] selected={settings.voice(language)};
        Runnable[] draw={null};
        draw[0]=() -> {
            if (!dialog.isShowing()) return;
            options.removeAllViews();
            java.util.List<android.speech.tts.Voice> voices=audio.voices(language);
            status.setText("Chọn giọng, nghe thử rồi bấm Tiếp tục. Giọng online chưa được kết nối.");
            LinearLayout automatic=Ui.card(activity);
            automatic.addView(Ui.text(activity,"🐬 BB Dolphin · Tự động",18,Ui.INDIGO,true));
            automatic.addView(Ui.text(activity,"Ưu tiên audio có sẵn trong bài học, hoặc giọng hệ thống phù hợp.",14,Ui.MUTED,false));
            automatic.addView(Ui.button(activity,selected[0].isEmpty()?"✓ Đang chọn":"Chọn giọng này",selected[0].isEmpty(),() -> {selected[0]="";audio.stopPlayback();draw[0].run();}));
            options.addView(automatic);
            for(var voice:voices) {
                LinearLayout card=Ui.card(activity); boolean active=voice.getName().equals(selected[0]);
                card.addView(Ui.text(activity,"🐬 " + voice.getLocale().getDisplayName() ,18,Ui.INDIGO,true));
                card.addView(Ui.text(activity,voice.getName() + " · TTS offline",13,Ui.MUTED,false));
                card.addView(Ui.button(activity,active?"✓ Đang chọn":"Chọn giọng này",active,() -> {selected[0]=voice.getName();audio.stopPlayback();draw[0].run();}));
                options.addView(card);
            }
            options.addView(Ui.button(activity,"🔊 Nghe thử giọng đang chọn",true,() -> {
                String sample = sample(activity,language);
                Runnable fail=() -> status.setText("Chưa phát được giọng. Kiểm tra hoặc cài thêm giọng TTS trong Android.");
                if(selected[0].isEmpty() && language==StudyLanguage.EN && audio.playBundledSample(sample,0.9f,() -> {})) return;
                if(!audio.speak(sample,0.9f,language,selected[0],() -> {},fail)) fail.run();
            }));
            if(voices.isEmpty()) options.addView(Ui.button(activity,"Cài thêm giọng đọc Android",false,() -> {
                try { activity.startActivity(new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); }
                catch(Exception error) {status.setText("Mở cài đặt Android để cài giọng đọc.");}
            }));
        };
        page.addView(Ui.button(activity,"Tiếp tục với giọng đã chọn",true,() -> {
            settings.voice(language,selected[0]);dialog.dismiss();saved.run();
        }));
        dialog.setContentView(page); dialog.setOnDismissListener(ignored -> audio.close());
        dialog.show();
        if(dialog.getWindow()!=null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
            dialog.getWindow().setGravity(Gravity.BOTTOM);
            dialog.getWindow().setLayout(-1,(int)(activity.getResources().getDisplayMetrics().heightPixels*0.86f));
        }
        draw[0].run();audio.onVoiceChange(draw[0]);
    }
    private static String sample(Activity activity,StudyLanguage language) {
        if(language==StudyLanguage.EN) {
            try { for(var chapter:Curriculum.read(activity)) for(var topic:chapter.topics())
                if(!topic.entries().isEmpty()) return topic.entries().get(0).english(); }
            catch(Exception ignored) { }
        }
        return switch(language) {
            case EN -> "Hello! Let's learn together.";
            case JA -> "こんにちは。一緒に勉強しましょう。";
            case KO -> "안녕하세요. 함께 공부해요.";
            case ZH -> "你好。我们一起学习吧。";
            case FR -> "Bonjour. Apprenons ensemble.";
            case DE -> "Hallo. Lernen wir zusammen.";
            case ES -> "Hola. Vamos a aprender juntos.";
        };
    }
    private TutorPicker() { }
}
