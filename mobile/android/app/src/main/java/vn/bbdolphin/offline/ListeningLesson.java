package vn.bbdolphin.offline;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class ListeningLesson {
    record Line(String english, String vietnamese) {}
    record Word(String english, String meaning) {}
    record Question(String english, String vietnamese, List<String> answers) {}
    record Story(String id, String title, String level, String language, String image, List<Line> lines,
                 List<Word> words, List<Question> questions) {}

    static List<Story> load(Context context) throws Exception {
        JSONArray data;
        try (var input = context.getAssets().open("listening/library.json")) {
            data = new JSONArray(new String(LocalFiles.readAll(input), StandardCharsets.UTF_8));
        }
        List<Story> stories = new ArrayList<>();
        for (int index = 0; index < data.length(); index++) {
            JSONObject item = data.getJSONObject(index);
            List<Line> lines = new ArrayList<>();
            JSONArray source = item.getJSONArray("lines");
            for (int row = 0; row < source.length(); row++) {
                JSONArray line = source.getJSONArray(row);
                lines.add(new Line(line.getString(0), line.getString(1)));
            }
            List<Word> words = new ArrayList<>();
            source = item.getJSONArray("vocabulary");
            for (int row = 0; row < source.length(); row++) {
                JSONArray word = source.getJSONArray(row);
                words.add(new Word(word.getString(0), word.getString(1)));
            }
            List<Question> questions = new ArrayList<>();
            source = item.getJSONArray("questions");
            for (int row = 0; row < source.length(); row++) {
                JSONArray question = source.getJSONArray(row);
                JSONArray choices = question.getJSONArray(2);
                List<String> answers = new ArrayList<>();
                for (int answer = 0; answer < choices.length(); answer++) answers.add(choices.getString(answer));
                questions.add(new Question(question.getString(0), question.getString(1), answers));
            }
            stories.add(new Story(item.getString("id"), item.getString("title"), item.getString("level"),
                    item.optString("language", "en-US"), item.getString("image"), lines, words, questions));
        }
        return stories;
    }

    static List<Story> forLanguage(List<Story> stories, StudyLanguage language) {
        List<Story> available = new ArrayList<>();
        for (Story story : stories) {
            if (language.tag.equals(story.language())) available.add(story);
        }
        return available;
    }

    private ListeningLesson() {}
}
