package vn.bbdolphin.offline;

import android.content.Context;
import org.json.JSONObject;

/** Dựng trang nội bộ dùng chung, giới hạn script bằng nonce và escape payload JSON. */
final class LessonPage {
    static String read(Context context,String file) throws Exception {
        try(var input=context.getAssets().open("study/"+file)) {
            return new String(LocalFiles.readAll(input),java.nio.charset.StandardCharsets.UTF_8);
        }
    }
    static String render(Context context,JSONObject data,String scripts,String styles,String controls) throws Exception {
        String nonce=java.util.UUID.randomUUID().toString();
        String script=(read(context,"study-model.mjs")+"\n"+read(context,"study-audio.js")+"\n"+scripts)
                .replaceAll("(?m)^import [^\\r\\n]+;\\r?\\n", "").replaceAll("(?m)^export ", "");
        String policy="default-src 'none'; img-src 'self'; script-src 'nonce-"+nonce+"'; style-src 'nonce-"+nonce+"'";
        return "<!doctype html><html lang=\"vi\"><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                +"<meta http-equiv=\"Content-Security-Policy\" content=\""+policy+"\"><style nonce=\""+nonce+"\">"
                +read(context,"study-game.css")+styles+"</style><body class=\"study-app\">"+read(context,controls)
                +"<script type=\"application/json\" id=\"study-data\">"+data.toString().replace("<","\\u003c")+"</script>"
                +"<script nonce=\""+nonce+"\">(async () => {\n"+script+"\n})();</script></body></html>";
    }
    private LessonPage() { }
}
