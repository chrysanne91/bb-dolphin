package vn.bbdolphin.offline;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;

/** Một nguồn cài đặt dùng chung giữa Hồ sơ, Nghe và Tiến trình. */
final class LearnerSettings {
    private static final java.util.regex.Pattern LEARNER_NAME =
            java.util.regex.Pattern.compile("[\\p{L}\\p{M}][\\p{L}\\p{M} '-]{0,29}");
    private final Context context;
    private final SharedPreferences preferences;
    LearnerSettings(Context context) {
        this.context = context;
        preferences = context.getSharedPreferences("learner-settings", Context.MODE_PRIVATE);
    }
    String displayLanguage() { return preferences.getString("display-language", "vi"); }
    String learnerName() { return preferences.getString("learner-name", ""); }
    void learnerName(String name) {
        String value = name == null ? "" : name.trim();
        if (!validLearnerName(value)) throw new IllegalArgumentException("Invalid learner name");
        preferences.edit().putString("learner-name", value).apply();
    }
    static boolean validLearnerName(String name) {
        return name != null && (name.isEmpty() || LEARNER_NAME.matcher(name).matches());
    }
    String voice(StudyLanguage language) { return preferences.getString("voice-" + language.tag, ""); }
    void voice(StudyLanguage language, String name) { preferences.edit().putString("voice-" + language.tag,name).apply(); }
    void displayLanguage(String language) {
        preferences.edit().putString("display-language", "en".equals(language) ? "en" : "vi").apply();
    }
    StudyLanguage studyLanguage() {
        return StudyLanguage.fromTag(context.getSharedPreferences("selection", Context.MODE_PRIVATE).getString("language", null));
    }
    void studyLanguage(StudyLanguage language) {
        context.getSharedPreferences("selection", Context.MODE_PRIVATE).edit().putString("language", language.tag).apply();
    }
    int dailyMinutes() {
        if (!preferences.contains("daily-minutes")) {
            // Giữ lựa chọn hiện có khi nâng cấp, mặc định 5 phút cho người mới.
            int previous = context.getSharedPreferences("listening", Context.MODE_PRIVATE).getInt("goal-minutes", 5);
            preferences.edit().putInt("daily-minutes", validMinutes(previous)).apply();
        }
        return validMinutes(preferences.getInt("daily-minutes", 5));
    }
    void dailyMinutes(int minutes) {
        minutes = validMinutes(minutes);
        preferences.edit().putInt("daily-minutes", minutes).apply();
        SharedPreferences listening = context.getSharedPreferences("listening", Context.MODE_PRIVATE);
        String today = LocalDate.now().toString();
        String oldDay = listening.getString("goal-day", today);
        long elapsed = listening.getLong("goal-elapsed", 0);
        LearningReport report = new LearningReport(context);
        if (!today.equals(oldDay)) {
            report.listeningGoal(oldDay, listening.getInt("goal-minutes", 5), elapsed);
            elapsed = 0;
        }
        listening.edit().putString("goal-day", today).putInt("goal-minutes", minutes).putLong("goal-elapsed", elapsed).apply();
        report.listeningGoal(today, minutes, elapsed);
    }
    private static int validMinutes(int value) {
        for (int option : DailyStudyGoal.OPTIONS) if (option == value) return value;
        return 5;
    }
}
