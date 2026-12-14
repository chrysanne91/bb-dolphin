package vn.bbdolphin.offline;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;

final class SemanticGradingClient {
    private final SharedPreferences preferences;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private volatile HttpsURLConnection connection;
    private Future<?> work;
    private volatile long sequence;

    SemanticGradingClient(Activity activity) {
        preferences = activity.getSharedPreferences("speech_ai", Activity.MODE_PRIVATE);
    }

    boolean configured() {
        return !preferences.getString("endpoint", "").isEmpty() && !preferences.getString("token", "").isEmpty();
    }

    void configure(Activity activity, Runnable onSaved) {
        LinearLayout form = Ui.column(activity);
        int padding = Ui.dp(activity, 20);
        form.setPadding(padding, padding, padding, padding);
        EditText endpoint = new EditText(activity);
        endpoint.setHint("https://ten-mien/api/speech-grade");
        endpoint.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        endpoint.setSingleLine(true);
        endpoint.setText(preferences.getString("endpoint", ""));
        EditText token = new EditText(activity);
        token.setHint("Mã kết nối do quản trị viên cấp");
        token.setSingleLine(true);
        token.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        token.setText(preferences.getString("token", ""));
        form.addView(endpoint);
        form.addView(token);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Kết nối AI hiểu ý")
                .setMessage("Văn bản nhận giọng nói sẽ được gửi tới máy chủ này và OpenAI để chấm.")
                .setView(form).setPositiveButton("Lưu", null).setNegativeButton("Hủy", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String address = endpoint.getText().toString().trim();
            String access = token.getText().toString().trim();
            try { validate(address); }
            catch (Exception error) { endpoint.setError("Nhập địa chỉ HTTPS đầy đủ, kết thúc bằng /api/speech-grade"); return; }
            if (access.length() < 16 || access.length() > 256) { token.setError("Mã kết nối cần từ 16 đến 256 ký tự."); return; }
            cancel();
            preferences.edit().putString("endpoint", address).putString("token", access).apply();
            dialog.dismiss();
            onSaved.run();
        }));
        dialog.show();
    }

    private URL validate(String address) throws Exception {
        URL url = new URL(address);
        if (!url.getProtocol().equals("https") || url.getHost().isEmpty() || address.length() > 2048
                || url.getUserInfo() != null || url.getQuery() != null || url.getRef() != null
                || !url.getPath().endsWith("/api/speech-grade")) throw new IllegalArgumentException("endpoint");
        return url;
    }

    synchronized void grade(String payload, Consumer<JSONObject> callback) {
        cancel();
        long ticket = sequence;
        work = worker.submit(() -> {
            HttpsURLConnection http = null;
            JSONObject result;
            try {
                if (!configured() || payload.length() > 20000) throw new IllegalArgumentException("configuration");
                http = (HttpsURLConnection) validate(preferences.getString("endpoint", "")).openConnection();
                connection = http;
                // Giữ xác minh TLS mặc định và không chuyển tiếp mã kết nối sang URL khác.
                http.setInstanceFollowRedirects(false);
                http.setConnectTimeout(8000);
                http.setReadTimeout(35000);
                http.setRequestMethod("POST");
                http.setRequestProperty("Content-Type", "application/json");
                http.setRequestProperty("Accept", "application/json");
                http.setRequestProperty("Authorization", "Bearer " + preferences.getString("token", ""));
                http.setDoOutput(true);
                try (java.io.OutputStream output = http.getOutputStream()) { output.write(payload.getBytes(StandardCharsets.UTF_8)); }
                int status = http.getResponseCode();
                if (status >= 200 && status < 300) {
                    try (InputStream input = http.getInputStream()) { result = new JSONObject(read(input)); }
                } else {
                    String message = status == 401 ? "Mã kết nối AI chưa đúng. Mở Kết nối AI để kiểm tra."
                            : status == 429 ? "AI đang giới hạn lượt chấm. Hãy thử lại sau."
                            : "Máy chủ AI chưa sẵn sàng. Hãy kiểm tra cấu hình máy chủ.";
                    result = new JSONObject().put("error", message);
                }
            } catch (Exception error) {
                result = error("Chưa kết nối được AI. Kiểm tra mạng và địa chỉ máy chủ.");
            } finally {
                if (http != null) http.disconnect();
                if (connection == http) connection = null;
            }
            if (!Thread.currentThread().isInterrupted() && ticket == sequence) callback.accept(result);
        });
    }

    private String read(InputStream input) throws Exception {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int length;
        while ((length = input.read(buffer)) != -1) {
            if (data.size() + length > 65536) throw new IllegalArgumentException("response size");
            data.write(buffer, 0, length);
        }
        return data.toString(StandardCharsets.UTF_8.name());
    }

    private JSONObject error(String message) {
        JSONObject result = new JSONObject();
        try { result.put("error", message); } catch (Exception ignored) {}
        return result;
    }

    synchronized void cancel() {
        sequence++;
        if (work != null) work.cancel(true);
        HttpsURLConnection active = connection;
        if (active != null) active.disconnect();
    }

    void close() { cancel(); worker.shutdownNow(); }
}
