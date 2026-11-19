package vn.bbdolphin.offline;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Nhật ký cục bộ: chỉ lưu thống kê, không lưu tài liệu hay bản thu. */
final class LearningReport {
    private final SharedPreferences preferences;
    private final JSONObject data;
    private final Context context;

    LearningReport(Context context) {
        this.context = context;
        preferences = context.getSharedPreferences("learning-report", Context.MODE_PRIVATE);
        JSONObject parsed;
        try { parsed = new JSONObject(preferences.getString("data", "{}")); }
        catch (Exception error) { parsed = new JSONObject(); }
        data = parsed;
    }

    private JSONObject object(String key) {
        JSONObject value = data.optJSONObject(key);
        if (value == null) { value = new JSONObject(); put(data, key, value); }
        return value;
    }
    private static void put(JSONObject target, String key, Object value) {
        try { target.put(key, value); } catch (org.json.JSONException error) { throw new IllegalStateException(error); }
    }
    private void save() { preferences.edit().putString("data", data.toString()).apply(); }
    private JSONObject day(String date) {
        JSONObject days = object("days"), value = days.optJSONObject(date);
        if (value == null) { value = new JSONObject(); put(days, date, value); }
        return value;
    }
    void time(String path, String title, long millis) {
        if (millis <= 0) return;
        JSONObject today = day(LocalDate.now().toString());
        if (!today.has("goal")) put(today,"goal",new LearnerSettings(context).dailyMinutes());
        put(today, "time", today.optLong("time") + millis);
        historyTime(path, title, millis);
        save();
    }
    private void historyTime(String path, String title, long millis) {
        JSONObject history = object("history");
        String key = path + ":" + title;
        JSONObject session = history.optJSONObject(key);
        if (session == null) session = new JSONObject();
        put(session, "title", title); put(session, "path", path);
        put(session, "time", session.optLong("time") + millis);
        put(session, "at", System.currentTimeMillis());
        put(history, key, session);
    }
    // Nhập bộ đếm đã có bằng chênh lệch để không cộng trùng khi mở lại app.
    void listeningGoal(String date, int minutes, long elapsed) {
        JSONObject value = day(date);
        long previous = value.optLong("listening");
        put(value, "time", value.optLong("time") + Math.max(0, elapsed - previous));
        put(value, "listening", Math.max(previous, elapsed));
        put(value, "goal", minutes); save();
    }
    void listeningHistory(String title, long millis) {
        if (millis <= 0) return;
        // Thời gian nghe theo ngày do listeningGoal sở hữu; ở đây chỉ ghi lịch sử.
        historyTime("Nghe", title, millis); save();
    }
    void word(String word) { put(object("words"), word.toLowerCase(java.util.Locale.ROOT), true); save(); }
    boolean learned(String word) { return object("words").optBoolean(word.toLowerCase(java.util.Locale.ROOT)); }
    int words() { return object("words").length(); }
    void score(int score) {
        put(data, "attempts", attempts() + 1);
        put(data, "scoreTotal", data.optLong("scoreTotal") + score);
        if (score < 80) put(data, "retry", retries() + 1);
        save();
    }
    int attempts() { return data.optInt("attempts"); }
    int retries() { return data.optInt("retry"); }
    int averageScore() { return attempts() == 0 ? 0 : (int)(data.optLong("scoreTotal") / attempts()); }
    void complete(String key) { put(object("completed"), key, true); save(); }
    int completed() { return object("completed").length(); }
    long duration(LocalDate date) { return day(date.toString()).optLong("time"); }
    int goal(LocalDate date) {
        return day(date.toString()).optInt("goal",date.equals(LocalDate.now()) ? new LearnerSettings(context).dailyMinutes() : 5);
    }
    boolean achieved(LocalDate date) { return duration(date) >= goal(date) * 60_000L; }
    long total() {
        long total = 0; JSONObject days = object("days");
        for (var keys = days.keys(); keys.hasNext();) total += days.optJSONObject(keys.next()).optLong("time");
        return total;
    }
    int currentStreak() {
        LocalDate date = LocalDate.now();
        if (!achieved(date)) date = date.minusDays(1);
        int result = 0;
        while (achieved(date)) { result++; date = date.minusDays(1); }
        return result;
    }
    int longestStreak() {
        List<String> dates = new ArrayList<>();
        object("days").keys().forEachRemaining(dates::add);
        java.util.Collections.sort(dates);
        int best = 0, run = 0; LocalDate previous = null;
        for (String text : dates) {
            LocalDate date = LocalDate.parse(text);
            if (!achieved(date)) { run = 0; previous = null; continue; }
            run = previous != null && previous.plusDays(1).equals(date) ? run + 1 : 1;
            best = Math.max(best, run); previous = date;
        }
        return best;
    }
    List<JSONObject> history() {
        List<JSONObject> result = new ArrayList<>(); JSONObject history = object("history");
        history.keys().forEachRemaining(key -> result.add(history.optJSONObject(key)));
        result.sort((a,b) -> Long.compare(b.optLong("at"), a.optLong("at")));
        return result;
    }
}
