package vn.bbdolphin.offline;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private LessonRepository repository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private List<Lesson.Book> books;
    private Lesson.Book book;
    private StudyLanguage language = StudyLanguage.EN;
    private int day = 1, index;
    private boolean ready;
    private boolean managing;
    private boolean customPath;
    private List<Curriculum.Chapter> curriculum = java.util.Collections.emptyList();
    private int dayPage = -1;
    private TextView importStatus;
    private SharedPreferences preferences;
    private String lastImportStatus = "";
    private long handledImportBook;
    private final Runnable progressTick = new Runnable() {
        @Override public void run() { updateImport(); handler.postDelayed(this, 1500); }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        customPath = getIntent().getBooleanExtra("personal", false);
        preferences = getSharedPreferences("selection", MODE_PRIVATE);
        language = StudyLanguage.fromTag(preferences.getString("language", null));
        handledImportBook = preferences.getLong("handledImportBook", -1);
        day = preferences.getInt("day", 1); index = preferences.getInt("sentence", 0);
        repository = new LessonRepository(this);
        try {
            curriculum = Curriculum.read(this);
        } catch (Exception error) {
            android.util.Log.e("BBDolphin", "Cannot load bundled curriculum", error);
        }
        TextView loading = Ui.text(this, "🐬 BB Dolphin\nĐang chuẩn bị bài học offline…", 20, Ui.INDIGO, true);
        loading.setGravity(Gravity.CENTER); setContentView(loading);
        executor.execute(() -> {
            try {
                repository.seed();
                runOnUiThread(() -> { ready = true; refreshBooks(preferences.getLong("book", -1)); });
            } catch (Exception exception) {
                runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Chưa mở được dữ liệu")
                        .setMessage("Kiểm tra dung lượng trống và mở lại ứng dụng. Không cần kết nối máy tính.")
                        .setPositiveButton("Đóng", (d, w) -> finish()).show());
            }
        });
    }
    private void refreshBooks(long preferred) {
        books = new java.util.ArrayList<>();
        for (Lesson.Book item : repository.books()) {
            if (item.language() == language) books.add(item);
        }
        book = null;
        for (Lesson.Book item : books) if (item.id() == preferred) book = item;
        if (book == null && !books.isEmpty()) { book = books.get(0); day = 1; index = 0; }
        if (book != null) day = StudySchedule.select(StudySchedule.days(book.days()), day);
        dayPage = -1;
        render();
    }
    private void render() {
        if (isFinishing() || isDestroyed() || !ready) return;
        LinearLayout outer = Ui.column(this); outer.setBackgroundColor(Ui.BACKGROUND);
        outer.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            } else view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        outer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout page = Ui.column(this); int pad = Ui.dp(this, 14); page.setPadding(pad, pad, pad, pad); scroll.addView(page);
        importStatus = null;
        if (customPath) {
            page.addView(Ui.text(this,"Cá nhân · Nói",24,Ui.INDIGO,true));
            page.addView(Ui.text(this,"Nhập PDF, TXT, ảnh hoặc văn bản · tài liệu lưu trên thiết bị. Online chấm hiểu ý khi đã kết nối AI; mất mạng dùng so khớp offline, đạt từ 70/100 và giữ đúng số, phủ định.",14,Ui.MUTED,false));
            Ui.gap(page,12);
            LinearLayout paths = Ui.row(this);
            Ui.weighted(paths, Ui.button(this, "🎙 Luyện nói", !managing, () -> showTab(false)));
            Ui.weighted(paths, Ui.button(this, "＋ Tài liệu", managing, () -> showTab(true)));
            page.addView(paths);
            Ui.gap(page, 14);
            if (managing) addManagement(page);
            else if (book != null) {
                addDayPicker(page);
            } else {
                page.addView(Ui.text(this, "Chọn Tài liệu để thêm PDF, TXT hoặc ảnh và luyện nói offline.", 16, Ui.MUTED, true));
            }
        } else {
            CurriculumPath.render(this, page, curriculum, preferences, this::openTopic);
        }
        outer.addView(AppTabs.create(this, customPath ? AppTabs.Tab.PERSONAL : AppTabs.Tab.HOME, tab -> {
            if (tab == AppTabs.Tab.HOME || tab == AppTabs.Tab.PERSONAL) {
                customPath = tab == AppTabs.Tab.PERSONAL;
                managing = false;
                render();
            } else AppTabs.navigate(this, tab);
        }));
        setContentView(outer); outer.requestApplyInsets(); saveSelection(); updateImport();
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        customPath = intent.getBooleanExtra("personal", false);
        managing = false;
        reloadLanguage();
        render();
    }
    private void openTopic(String slug) {
        startActivity(new Intent(this, StudyGameActivity.class).putExtra("topic", slug));
    }
    private void showTab(boolean management) {
        if (managing == management) return;
        managing = management;
        render();
    }
    private void addManagement(LinearLayout page) {
        android.widget.ImageView logo = new android.widget.ImageView(this);
        logo.setImageResource(R.drawable.bb_dolphin_logo);
        logo.setContentDescription("BB Dolphin · Chạm tâm");
        logo.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams logoSize = new LinearLayout.LayoutParams(Ui.dp(this, 136), Ui.dp(this, 136));
        logoSize.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(logo, logoSize);
        TextView offline = Ui.text(this, "Cá nhân · Nói · Online / Offline", 12, Ui.MUTED, false); offline.setGravity(Gravity.CENTER); page.addView(offline); Ui.gap(page, 22);
        page.addView(Ui.button(this, language.label() + " ▾", false, this::chooseLanguage));
        Ui.gap(page, 14);
        LinearLayout importCard = Ui.card(this);
        importCard.addView(Ui.text(this, "Tài liệu của bạn", 16, Color.rgb(30,41,59), true)); Ui.gap(importCard, 12);
        importCard.addView(Ui.button(this, "＋ Thêm nguyên PDF / TXT / ảnh", true, this::chooseDocument)); Ui.gap(importCard, 10);
        importCard.addView(Ui.button(this, "Dán văn bản " + language.name.toLowerCase(java.util.Locale.ROOT), false, this::pasteLesson));
        importStatus = Ui.text(this, "", 13, Ui.MUTED, false); Ui.gap(importCard, 10); importCard.addView(importStatus); page.addView(importCard);
        if (book != null) addBookPicker(page);
        TextView privacy = Ui.text(this, "Bài học, tiến độ và giọng nói nằm trên điện thoại. Điểm so khớp dựa trên lời nhận dạng, không phải đánh giá phát âm chuyên sâu.", 12, Ui.MUTED, false);
        page.addView(privacy);
    }
    private void chooseLanguage() {
        StudyLanguage[] options = StudyLanguage.values();
        String[] labels = new String[options.length];
        for (int i = 0; i < options.length; i++) labels[i] = options[i].label();
        new AlertDialog.Builder(this).setTitle("Chọn ngôn ngữ học")
                .setSingleChoiceItems(labels, language.ordinal(), (dialog, selected) -> {
                    dialog.dismiss();
                    if (language == options[selected]) return;
                    saveSelection();
                    language = options[selected];
                    preferences.edit().putString("language", language.tag).apply();
                    day = preferences.getInt("day_" + language.tag, 1);
                    index = preferences.getInt("sentence_" + language.tag, 0);
                    refreshBooks(preferences.getLong("book_" + language.tag, -1));
                }).setNegativeButton("Đóng", null).show();
    }
    private void addBookPicker(LinearLayout page) {
        LinearLayout card = Ui.card(this);
        Spinner picker = new Spinner(this);
        ArrayAdapter<Lesson.Book> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, books);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); picker.setAdapter(adapter); picker.setSelection(books.indexOf(book));
        card.addView(picker, new LinearLayout.LayoutParams(-1, Ui.dp(this, 54)));
        picker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Lesson.Book selected = books.get(position);
                if (selected.id() != book.id()) { book = selected; day = 1; dayPage = -1; index = 0; render(); }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        page.addView(card);
    }
    private void addDayPicker(LinearLayout page) {
        LinearLayout card = Ui.card(this);
        var schedule = StudySchedule.days(book.days());
        int finalDay = schedule.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        LinearLayout heading = Ui.row(this);
        Ui.weighted(heading, Ui.text(this, book.toString(), 19, Ui.INDIGO, true));
        addPathMascot(heading);
        card.addView(heading);
        card.addView(Ui.text(this, book.count() + " mục luyện · " + finalDay + " ngày", 13, Ui.MUTED, false)); Ui.gap(card, 14);
        if (dayPage < 0) dayPage = (day - 1) / 6;
        int first = dayPage * 6 + 1, last = Math.min(first + 5, finalDay);
        Set<Integer> completed = repository.completed(book.id());
        LinearLayout row = Ui.row(this);
        for (int n = first; n <= last; n++) {
            if ((n - first) % 2 == 0) { row = Ui.row(this); card.addView(row); Ui.gap(card, 6); }
            StudySchedule.Slot slot = schedule.get(n);
            final int number = n;
            Button button = Ui.button(this, StudySchedule.label(n, slot) + (slot.mode().equals("daily") && completed.contains(slot.first()) ? " ✓" : ""), day == n, () -> { day = number; index = 0; openStudy(); });
            if (n != day && !slot.mode().equals("daily")) {
                button.setTextColor(android.graphics.Color.rgb(104, 75, 52));
                button.setBackground(Ui.background(android.graphics.Color.rgb(248, 239, 229), 14, this));
            }
            Ui.weighted(row, button);
        }
        LinearLayout pager = Ui.row(this);
        Button previous = Ui.button(this, "←", false, () -> { dayPage--; render(); });
        Button next = Ui.button(this, "→", false, () -> { dayPage++; render(); });
        previous.setEnabled(first > 1); previous.setContentDescription("Nhóm ngày trước");
        next.setEnabled(last < finalDay); next.setContentDescription("Nhóm ngày tiếp theo");
        TextView range = Ui.text(this, first + "–" + last + " / " + finalDay, 13, Ui.MUTED, true);
        range.setGravity(Gravity.CENTER);
        Ui.weighted(pager, previous); Ui.weighted(pager, range); Ui.weighted(pager, next); card.addView(pager);
        page.addView(card);
    }
    private void addPathMascot(LinearLayout heading) {
        android.widget.ImageView mascot = new android.widget.ImageView(this);
        boolean animate = Build.VERSION.SDK_INT >= 28
                && android.provider.Settings.Global.getFloat(getContentResolver(),
                        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0;
        try {
            if (animate && Build.VERSION.SDK_INT >= 28) {
                android.graphics.drawable.Drawable image = android.graphics.ImageDecoder.decodeDrawable(
                        android.graphics.ImageDecoder.createSource(getAssets(), "study/mascot/dolphin-path.gif"));
                mascot.setImageDrawable(image);
                if (image instanceof android.graphics.drawable.Animatable animated) animated.start();
            } else {
                try (var input = getAssets().open("study/mascot/dolphin-still.png")) {
                    mascot.setImageBitmap(android.graphics.BitmapFactory.decodeStream(input));
                }
            }
            heading.addView(mascot, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 60)));
        } catch (java.io.IOException ignored) { }
    }

    private void openStudy() {
        saveSelection();
        startActivityForResult(new Intent(this, StudyGameActivity.class).putExtra("book", book.id()).putExtra("day", day), 31);
    }

    private void chooseDocument() {
        if (ImportService.isRunning()) { toast("Đang đọc tài liệu trước. Hãy chờ hoàn tất."); return; }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT); intent.setType("*/*"); intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf","text/plain","image/jpeg","image/png","image/webp"});
        startActivityForResult(intent, 30);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 31 && result == RESULT_OK && data != null && book != null
                && data.getLongExtra("book", -1) == book.id()) {
            day = StudySchedule.select(StudySchedule.days(book.days()), data.getIntExtra("day", day));
            saveSelection();
            render();
            return;
        }
        if (request != 30 || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData(); String name = "Tài liệu mới";
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
        try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) { if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0); }
        String type = getContentResolver().getType(uri);
        if (type == null || type.equals("application/octet-stream")) type = name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf") ? "application/pdf" : "text/plain";
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 21);
        Intent service = new Intent(this, ImportService.class).putExtra("uri", uri.toString()).putExtra("title", name).putExtra("type", type).putExtra("language", language.tag);
        startForegroundService(service); toast("Đang đọc nguyên tài liệu trên điện thoại…");
    }
    private void pasteLesson() {
        LinearLayout form = Ui.column(this); form.setPadding(Ui.dp(this,20),0,Ui.dp(this,20),0);
        EditText title = new EditText(this); title.setHint("Tên bài học"); form.addView(title);
        EditText text = new EditText(this); text.setHint("Dán văn bản " + language.name.toLowerCase(java.util.Locale.ROOT) + "…"); text.setMinLines(4); form.addView(text);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Thêm bài học offline").setView(form).setPositiveButton("Tạo bài",null).setNegativeButton("Huỷ",null).create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            List<Lesson.Entry> values = language.parse(text.getText().toString());
            if (title.getText().toString().trim().isEmpty() || values.isEmpty()) { toast("Nhập tên và ít nhất một câu luyện."); return; }
            long id = repository.addBook(title.getText().toString().trim(), values, null, language); dialog.dismiss(); day = 1; index = 0; refreshBooks(id);
        })); dialog.show();
    }
    private void updateImport() {
        if (!ready || importStatus == null) return;
        SharedPreferences state = getSharedPreferences("import",MODE_PRIVATE);
        String status = state.getString("status", "");
        if (status.equals("processing")) {
            importStatus.setText(ImportService.isRunning() ? "Đang đọc " + state.getInt("done",0) + "/" + state.getInt("total",0) + " trang. Có thể tiếp tục học." : "Lần nhập trước bị gián đoạn. Hãy chọn lại tài liệu để đọc lại.");
        } else if (status.equals("completed")) {
            importStatus.setText("Đã thêm " + state.getInt("sentences",0) + " mục luyện từ tài liệu.");
            long importedBook = state.getLong("book", -1);
            if (importedBook != handledImportBook) {
                handledImportBook = importedBook; preferences.edit().putLong("handledImportBook", importedBook).apply();
                for (Lesson.Book imported : repository.books()) {
                    if (imported.id() == importedBook) {
                        language = imported.language();
                        break;
                    }
                }
                lastImportStatus = status; day = 1; index = 0; refreshBooks(importedBook); return;
            }
        } else if (status.equals("failed")) importStatus.setText(state.getString("message", "Chưa đọc được tài liệu."));
        else importStatus.setText("Sách dài được đọc tự động từng trang, không cần tách file.");
        lastImportStatus = status;
    }
    private void saveSelection() {
        SharedPreferences.Editor editor = preferences.edit().putString("language", language.tag);
        if (book != null) {
            editor.putLong("book", book.id()).putInt("day", day).putInt("sentence", index)
                    .putLong("book_" + language.tag, book.id()).putInt("day_" + language.tag, day)
                    .putInt("sentence_" + language.tag, index);
        }
        editor.apply();
    }
    private void toast(String text) { Toast.makeText(this,text,Toast.LENGTH_LONG).show(); }
    private void reloadLanguage() {
        StudyLanguage selected = new LearnerSettings(this).studyLanguage();
        if (language == selected || !ready) return;
        language = selected;
        day = preferences.getInt("day_" + language.tag, 1);
        index = preferences.getInt("sentence_" + language.tag, 0);
        refreshBooks(preferences.getLong("book_" + language.tag, -1));
    }
    @Override protected void onResume() {
        super.onResume();
        reloadLanguage();
        if (ready) render();
        handler.post(progressTick);
    }
    @Override protected void onPause() { handler.removeCallbacks(progressTick); saveSelection(); super.onPause(); }
    @Override protected void onDestroy() { executor.shutdown(); if (repository != null) repository.close(); super.onDestroy(); }
}
