package vn.bbdolphin.offline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

enum StudyLanguage {
    EN("en-US", "🇺🇸", "Tiếng Anh"), JA("ja-JP", "🇯🇵", "Tiếng Nhật"),
    KO("ko-KR", "🇰🇷", "Tiếng Hàn"), ZH("zh-CN", "🇨🇳", "Tiếng Trung"),
    FR("fr-FR", "🇫🇷", "Tiếng Pháp"), DE("de-DE", "🇩🇪", "Tiếng Đức"),
    ES("es-ES", "🇪🇸", "Tiếng Tây Ban Nha");

    final String tag, flag, name;
    StudyLanguage(String tag, String flag, String name) {
        this.tag = tag;
        this.flag = flag;
        this.name = name;
    }
    Locale locale() { return Locale.forLanguageTag(tag); }
    String label() { return flag + " " + name; }
    static StudyLanguage fromTag(String tag) {
        for (StudyLanguage language : values()) {
            if (language.tag.equals(tag)) return language;
        }
        return EN;
    }
    List<Lesson.Entry> parse(String text) {
        if (this == EN) return BookParser.plainEnglish(text);
        List<Lesson.Entry> entries = new ArrayList<>();
        for (String part : text.split("(?<=[.!?])\\s+|(?<=[。！？])|\\R+")) {
            String sentence = part.trim();
            if (sentence.codePoints().anyMatch(Character::isLetter)) {
                entries.add(new Lesson.Entry(0, sentence, ""));
            }
        }
        return entries;
    }
}
