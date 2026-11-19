package vn.bbdolphin.offline;

import android.content.Context;
import java.util.List;
import java.util.ArrayList;
import org.json.JSONObject;

/** Chỉ dịch nhãn giao diện; không thay đổi tài liệu và nội dung câu học. */
final class DisplayText {
    private static JSONObject english;
    private static List<String> keys;
    static String translate(Context context, CharSequence source) {
        String text = source == null ? "" : source.toString();
        if (!"en".equals(context.getSharedPreferences("learner-settings", Context.MODE_PRIVATE).getString("display-language", "vi"))) return text;
        synchronized (DisplayText.class) {
            if (english == null) {
                try (var input = context.getAssets().open("interface/en.json")) {
                    english = new JSONObject(new String(LocalFiles.readAll(input), java.nio.charset.StandardCharsets.UTF_8));
                    keys = new ArrayList<>(); english.keys().forEachRemaining(keys::add);
                    keys.sort((a,b) -> Integer.compare(b.length(),a.length()));
                } catch (Exception error) { return text; }
            }
            // Nhãn động có số/ngày vẫn dùng chung bản dịch, ưu tiên cụm dài trước.
            for (String key : keys) text = text.replace(key, english.optString(key));
        }
        return text;
    }
    private DisplayText() { }
}
