package org.pacificlife.files;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Format {
    private Format() {}

    /** 1024-based, one decimal from KB up: 0 B, 1,0 KB, 12,3 MB. Negative sizes (unknown) show an em dash. */
    public static String size(long bytes) {
        if (bytes < 0) return "—";
        if (bytes < 1024) return bytes + " B";
        String[] u = {"KB", "MB", "GB", "TB"};
        double v = bytes; int i = -1;
        do { v /= 1024.0; i++; } while (v >= 1024 && i < u.length - 1);
        return String.format(Locale.US, "%.1f %s", v, u[i]).replace('.', ',');
    }

    public static String date(long millis) {
        return millis <= 0 ? "—" : new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date(millis));
    }
}
