package vn.bbdolphin.offline;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LessonRepository extends SQLiteOpenHelper {
    private final Context context;

    public LessonRepository(Context context) {
        super(context.getApplicationContext(), "lessons.db", null, 2);
        this.context = context.getApplicationContext();
    }
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE books(id INTEGER PRIMARY KEY, title TEXT NOT NULL, source_path TEXT, language TEXT NOT NULL DEFAULT 'en-US')");
        db.execSQL("CREATE TABLE sentences(id INTEGER PRIMARY KEY, book_id INTEGER NOT NULL REFERENCES books(id) ON DELETE CASCADE, en TEXT NOT NULL, vi TEXT NOT NULL DEFAULT '', ordinal INTEGER NOT NULL, day INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX sentence_day ON sentences(book_id,day,ordinal)");
        db.execSQL("CREATE TABLE progress(book_id INTEGER NOT NULL REFERENCES books(id) ON DELETE CASCADE, day INTEGER NOT NULL, PRIMARY KEY(book_id,day))");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Bài học và tiến độ từ phiên bản 1 giữ nguyên ID.
            db.execSQL("ALTER TABLE books ADD COLUMN language TEXT NOT NULL DEFAULT 'en-US'");
        }
    }
    public synchronized void seed() throws Exception {
        SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM books", null)) {
            if (c.moveToFirst() && c.getInt(0) > 0) return;
        }
        try (var input = context.getAssets().open("lessons.json")) {
            JSONArray books = new JSONArray(new String(LocalFiles.readAll(input), StandardCharsets.UTF_8));
            db.beginTransaction();
            try {
                for (int i = 0; i < books.length(); i++) {
                    JSONObject book = books.getJSONObject(i);
                    JSONArray sentences = book.getJSONArray("sentences");
                    List<Lesson.Entry> entries = new ArrayList<>();
                    for (int n = 0; n < sentences.length(); n++) {
                        JSONObject sentence = sentences.getJSONObject(n);
                        entries.add(new Lesson.Entry(0, sentence.getString("en"), sentence.optString("vi")));
                    }
                    insertBook(db, book.getString("title"), entries, null, StudyLanguage.EN);
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
        }
    }
    public long addBook(String title, List<Lesson.Entry> entries, String sourcePath) {
        return addBook(title, entries, sourcePath, StudyLanguage.EN);
    }
    long addBook(String title, List<Lesson.Entry> entries, String sourcePath, StudyLanguage language) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            long id = insertBook(db, title, entries, sourcePath, language);
            db.setTransactionSuccessful();
            return id;
        } finally { db.endTransaction(); }
    }
    private long insertBook(SQLiteDatabase db, String title, List<Lesson.Entry> entries, String sourcePath, StudyLanguage language) {
        ContentValues values = new ContentValues();
        values.put("title", title); values.put("source_path", sourcePath);
        values.put("language", language.tag);
        long id = db.insertOrThrow("books", null, values);
        try (SQLiteStatement statement = db.compileStatement("INSERT INTO sentences(book_id,en,vi,ordinal,day) VALUES(?,?,?,?,?)")) {
            for (int i = 0; i < entries.size(); i++) {
                Lesson.Entry entry = entries.get(i);
                statement.bindLong(1, id); statement.bindString(2, entry.english());
                statement.bindString(3, entry.vietnamese()); statement.bindLong(4, i + 1);
                statement.bindLong(5, i / 10 + 1); statement.executeInsert();
            }
        }
        return id;
    }
    public List<Lesson.Book> books() {
        List<Lesson.Book> books = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("SELECT b.id,b.title,COUNT(s.id),b.language FROM books b LEFT JOIN sentences s ON s.book_id=b.id GROUP BY b.id,b.title,b.language ORDER BY b.id DESC", null)) {
            while (c.moveToNext()) books.add(new Lesson.Book(c.getLong(0), c.getString(1), c.getInt(2), StudyLanguage.fromTag(c.getString(3))));
        }
        return books;
    }
    public List<Lesson.Entry> day(long bookId, int day) {
        return range(bookId, day, day);
    }

    public List<Lesson.Entry> range(long bookId, int first, int last) {
        List<Lesson.Entry> entries = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query("sentences", new String[]{"id","en","vi"}, "book_id=? AND day BETWEEN ? AND ?", new String[]{"" + bookId, "" + first, "" + last}, null, null, "day ASC, ordinal ASC")) {
            while (c.moveToNext()) entries.add(new Lesson.Entry(c.getLong(0), c.getString(1), c.getString(2)));
        }
        return entries;
    }
    public Set<Integer> completed(long bookId) {
        Set<Integer> result = new HashSet<>();
        try (Cursor c = getReadableDatabase().query("progress", new String[]{"day"}, "book_id=?", new String[]{"" + bookId}, null, null, null)) {
            while (c.moveToNext()) result.add(c.getInt(0));
        }
        return result;
    }
    public void complete(long bookId, int day) {
        ContentValues values = new ContentValues(); values.put("book_id", bookId); values.put("day", day);
        getWritableDatabase().insertWithOnConflict("progress", null, values, SQLiteDatabase.CONFLICT_IGNORE);
    }
}
