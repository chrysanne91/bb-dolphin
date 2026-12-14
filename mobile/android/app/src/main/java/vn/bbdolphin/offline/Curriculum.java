package vn.bbdolphin.offline;

import android.content.Context;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

final class Curriculum {
    record Topic(String slug, String title, String icon, List<Lesson.Entry> entries) {}
    record Chapter(String title, List<Topic> topics) {}

    static List<Chapter> read(Context context) throws Exception {
        try (InputStream input = context.getAssets().open("study/roadmap.json")) {
            JSONArray source = new JSONArray(new String(LocalFiles.readAll(input), StandardCharsets.UTF_8));
            List<Chapter> result = new ArrayList<>();
            for (int i = 0; i < source.length(); i++) {
                JSONObject chapter = source.getJSONObject(i);
                JSONObject topics = chapter.getJSONObject("topics");
                List<Topic> lessons = new ArrayList<>();
                for (var keys = topics.keys(); keys.hasNext();) {
                    String slug = keys.next();
                    JSONArray topic = topics.getJSONArray(slug);
                    JSONArray examples = topic.getJSONArray(2);
                    List<Lesson.Entry> entries = new ArrayList<>();
                    for (int index = 0; index < examples.length(); index++) {
                        JSONArray example = examples.getJSONArray(index);
                        entries.add(new Lesson.Entry(index + 1, example.getString(0), example.getString(1)));
                    }
                    lessons.add(new Topic(slug, topic.getString(0), topic.getString(1), entries));
                }
                result.add(new Chapter(chapter.getString("title"), lessons));
            }
            return result;
        }
    }

    static String completedKey(String slug) { return "curriculum-completed-" + slug; }

    private Curriculum() {}
}
