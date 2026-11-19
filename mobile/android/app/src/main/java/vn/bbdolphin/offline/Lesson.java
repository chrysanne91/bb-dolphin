package vn.bbdolphin.offline;

public final class Lesson {
    public static final class Book {
        private final long id;
        private final String title;
        private final int count;
        private final StudyLanguage language;
        public Book(long id, String title, int count) { this(id, title, count, StudyLanguage.EN); }
        public Book(long id, String title, int count, StudyLanguage language) {
            this.id = id;
            this.title = title;
            this.count = count;
            this.language = language;
        }
        StudyLanguage language() { return language; }
        public long id() { return id; }
        public String title() { return title; }
        public int count() { return count; }
        public int days() { return Math.max(1, (count + 9) / 10); }
        @Override public String toString() { return language.flag + " " + title; }
    }
    public static final class Entry {
        private final long id;
        private final String english, vietnamese;
        public Entry(long id, String english, String vietnamese) { this.id = id; this.english = english; this.vietnamese = vietnamese; }
        public long id() { return id; }
        public String english() { return english; }
        public String vietnamese() { return vietnamese; }
    }
    private Lesson() {}
}
