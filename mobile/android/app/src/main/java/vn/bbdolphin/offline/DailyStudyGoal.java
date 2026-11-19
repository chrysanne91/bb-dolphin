package vn.bbdolphin.offline;

final class DailyStudyGoal {
    static final int[] OPTIONS = {5, 10, 15, 30};
    private String day;
    private int minutes;
    private long elapsed;

    DailyStudyGoal(String day, int minutes, long elapsed) {
        this.day = day;
        select(minutes);
        this.elapsed = Math.max(0, elapsed);
    }

    void add(String today, long duration) {
        if (!today.equals(day)) {
            day = today;
            elapsed = 0;
            minutes = 5;
        }
        elapsed += Math.max(0, duration);
    }

    void select(int value) {
        minutes = 5;
        for (int option : OPTIONS) if (option == value) minutes = value;
    }

    boolean complete() { return elapsed >= minutes * 60000L; }
    long remaining() { return Math.max(0, minutes * 60000L - elapsed); }
    String day() { return day; }
    int minutes() { return minutes; }
    long elapsed() { return elapsed; }
}
