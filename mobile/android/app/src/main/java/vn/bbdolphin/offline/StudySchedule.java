package vn.bbdolphin.offline;

import java.util.LinkedHashMap;
import java.util.Map;

final class StudySchedule {
    record Slot(String mode, int first, int last) {}

    static int select(Map<Integer, Slot> days, int requested) {
        int selected = 1;
        for (int day : days.keySet()) {
            if (day > requested) break;
            selected = day;
        }
        return selected;
    }

    static String label(int day, Slot slot) {
        return "Ngày " + day + " · " + switch (slot.mode()) {
            case "week" -> "⭐ Ôn tập";
            case "month" -> "🏆 Test tháng";
            case "quarter" -> "🏅 Kiểm tra 3 tháng";
            default -> "Bài " + slot.first();
        };
    }

    static Map<Integer, Slot> days(int lessons) {
        Map<Integer, Slot> days = new LinkedHashMap<>();
        if (lessons <= 0) return days;
        int lesson = 0;
        for (int day = 1; ; day++) {
            int span = day % 90 == 0 ? 90 : day % 30 == 0 ? 30 : day % 7 == 0 ? 7 : 0;
            if (span == 0) {
                if (lesson < lessons) days.put(day, new Slot("daily", ++lesson, lesson));
                continue;
            }
            // Ôn lại các bài mới trong khoảng ngày của mốc này.
            int first = 0, last = 0;
            for (int previous = Math.max(1, day - span + 1); previous < day; previous++) {
                Slot slot = days.get(previous);
                if (slot == null || !slot.mode().equals("daily")) continue;
                if (first == 0) first = slot.first();
                last = slot.last();
            }
            if (first != 0) {
                String mode = span == 90 ? "quarter" : span == 30 ? "month" : "week";
                days.put(day, new Slot(mode, first, last));
            }
            if (span == 90 && lesson == lessons) return days;
        }
    }
}
