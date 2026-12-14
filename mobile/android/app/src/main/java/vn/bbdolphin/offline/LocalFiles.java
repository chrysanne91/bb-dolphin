package vn.bbdolphin.offline;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public final class LocalFiles {
    public static byte[] readAll(InputStream input) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[16384]; int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toByteArray();
    }
    private LocalFiles() {}
}
