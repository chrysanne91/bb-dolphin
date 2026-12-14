package vn.bbdolphin.offline;

import java.util.Locale;

public final class SpeechScore {
    public static String[] words(String text) {
        String clean = text.toLowerCase(Locale.US).replaceAll("[^a-z0-9' ]", " ").trim();
        return clean.isEmpty() ? new String[0] : clean.split("\\s+");
    }
    public static int compare(String expected, String actual) {
        String[] a = words(expected), b = words(actual);
        int[] previous = new int[b.length + 1];
        for (int j = 0; j <= b.length; j++) previous[j] = j;
        for (int i = 1; i <= a.length; i++) {
            int[] current = new int[b.length + 1]; current[0] = i;
            for (int j = 1; j <= b.length; j++) {
                current[j] = Math.min(Math.min(previous[j] + 1, current[j-1] + 1), previous[j-1] + (a[i-1].equals(b[j-1]) ? 0 : 1));
            }
            previous = current;
        }
        // So khớp từ và thứ tự; không coi đây là đánh giá âm vị/phát âm chuẩn.
        int length = Math.max(a.length, b.length);
        return length == 0 ? 0 : Math.max(0, Math.round(100f * (1f - (float) previous[b.length] / length)));
    }
    private SpeechScore() {}
}
