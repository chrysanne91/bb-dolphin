package vn.bbdolphin.offline;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class DeviceSpeech {
    interface Result {
        void finish(List<String> candidates, String message);
    }

    private SpeechRecognizer recognizer;

    void start(Context context, StudyLanguage language, Result result) {
        cancel();
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            result.finish(Collections.emptyList(),
                    "Máy cần Android 12 trở lên và bộ nhận dạng offline cho ngôn ngữ này.");
            return;
        }
        try {
            SpeechRecognizer active = SpeechRecognizer.createOnDeviceSpeechRecognizer(context);
            recognizer = active;
            active.setRecognitionListener(new RecognitionListener() {
                private void complete(List<String> candidates, String message) {
                    if (recognizer != active) return;
                    recognizer = null;
                    active.destroy();
                    result.finish(candidates, message);
                }

                @Override public void onResults(Bundle results) {
                    ArrayList<String> candidates = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    complete(candidates == null ? Collections.emptyList() : candidates, "");
                }
                @Override public void onError(int error) {
                    String message;
                    if (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED
                            || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE) {
                        message = "Hãy cài bộ nhận dạng offline cho " + language.name + " trong cài đặt Android.";
                    } else if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        message = "Chưa nhận được lời nói rõ. Bạn thử lại nhé.";
                    } else {
                        message = "Nhận dạng trên thiết bị bị gián đoạn. Kiểm tra micro rồi thử lại.";
                    }
                    complete(Collections.emptyList(), message);
                }
                @Override public void onReadyForSpeech(Bundle params) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onPartialResults(Bundle partialResults) {}
                @Override public void onEvent(int eventType, Bundle params) {}
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.tag)
                    .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true);
            active.startListening(intent);
        } catch (RuntimeException exception) {
            cancel();
            result.finish(Collections.emptyList(), "Chưa mở được bộ nhận dạng offline.");
        }
    }

    void stop() {
        if (recognizer != null) recognizer.stopListening();
    }

    void cancel() {
        if (recognizer == null) return;
        SpeechRecognizer previous = recognizer;
        recognizer = null;
        previous.cancel();
        previous.destroy();
    }
}
