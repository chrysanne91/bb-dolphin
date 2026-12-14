package vn.bbdolphin.offline;

import android.content.Context;
import org.vosk.Model;
import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public final class OfflineSpeechModel {
    public static synchronized Model open(Context context) throws Exception {
        File root = new File(context.getFilesDir(), "speech-model");
        File directory = new File(root, "vosk-model-small-en-us-0.15");
        File marker = new File(root, "ready");
        if (!marker.exists()) {
            if (!root.exists() && !root.mkdirs()) throw new IllegalStateException("Storage unavailable");
            try (ZipInputStream zip = new ZipInputStream(context.getAssets().open("english-model.zip"))) {
                ZipEntry entry; byte[] buffer = new byte[32768];
                while ((entry = zip.getNextEntry()) != null) {
                    File destination = new File(root, entry.getName());
                    if (!destination.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator)) throw new IllegalStateException("Invalid model path");
                    if (entry.isDirectory()) { destination.mkdirs(); continue; }
                    File parent = destination.getParentFile(); if (parent != null) parent.mkdirs();
                    try (FileOutputStream output = new FileOutputStream(destination)) {
                        int count; while ((count = zip.read(buffer)) != -1) output.write(buffer, 0, count);
                    }
                }
            }
            if (!marker.createNewFile()) throw new IllegalStateException("Cannot save model state");
        }
        return new Model(directory.getAbsolutePath());
    }
    private OfflineSpeechModel() {}
}
