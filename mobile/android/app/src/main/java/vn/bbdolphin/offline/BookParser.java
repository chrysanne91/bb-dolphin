package vn.bbdolphin.offline;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class BookParser {
    private static final Pattern VIETNAMESE = Pattern.compile("[ăâđêôơưàáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩịòóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵ]", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern ENGLISH = Pattern.compile("\\b(I|you|he|she|it|we|they|a|an|the|is|are|was|were|have|has|how|what|why|when|where|who|do|does|did|will|would|can|could|to|my|your|this|that|there|please|yes|no|not|for|of|and|in|on)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("^\\d+\\s*[.\\-–—)~]\\s*[\\-–—~]?\\s*");

    public static List<Lesson.Entry> parsePages(List<String> pages) {
        List<Lesson.Entry> result = new ArrayList<>();
        for (String page : pages) {
            if (page.matches("(?is).*(biên soạn|Loi mo đầu|Lời mở đầu).*") ) continue;
            if (!VIETNAMESE.matcher(page).find()) {
                String clean = page.replaceAll("(?im)^.*(?:downloaded|\\S+\\.pdf\\s+at|127\\.0\\.0\\.1).*$", "");
                clean = clean.replaceAll("(?m)^\\s*\\d+\\s*$", "");
                result.addAll(plainEnglish(clean));
                continue;
            }
            StringBuilder english = new StringBuilder(), vietnamese = new StringBuilder();
            boolean notes = false;
            for (String raw : page.split("\\R")) {
                String line = raw.trim();
                if (line.isEmpty() || line.matches("(?i).*downloaded.*") || line.matches("\\d+") || line.contains("127.0.0.1")) continue;
                if (line.matches("(?iu)^(notes?\\s*:|ghi chú|chú ý).*")) {
                    flush(result, english, vietnamese); notes = true; continue;
                }
                if (NUMBER.matcher(line).find()) {
                    flush(result, english, vietnamese); notes = false;
                    line = NUMBER.matcher(line).replaceFirst("");
                }
                if (notes) continue;
                if (VIETNAMESE.matcher(line).find()) {
                    if (english.length() > 0) flush(result, english, vietnamese);
                    append(vietnamese, line);
                } else if (ENGLISH.matcher(line).find() || english.length() > 0) {
                    append(english, line);
                }
            }
            flush(result, english, vietnamese);
        }
        return result;
    }
    public static List<Lesson.Entry> plainEnglish(String text) {
        List<Lesson.Entry> result = new ArrayList<>();
        for (String sentence : text.trim().split("(?<=[.!?])\\s+|\\R+")) {
            if (sentence.matches("(?s).*[a-zA-Z]{2,}.*")) result.add(new Lesson.Entry(0, sentence.trim(), ""));
        }
        return result;
    }
    private static void append(StringBuilder target, String line) {
        if (target.length() > 0) target.append(' ');
        target.append(line);
    }
    private static void flush(List<Lesson.Entry> result, StringBuilder en, StringBuilder vi) {
        if (en.toString().matches("(?s).*[a-zA-Z]{2,}.*")) result.add(new Lesson.Entry(0, en.toString().trim(), vi.toString().trim()));
        en.setLength(0); vi.setLength(0);
    }
    private BookParser() {}
}
