package org.pacificlife.core.perf;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

/**
 * Reads kernel pseudo-files. SELinux or the kernel may deny any of them, and we never
 * invent a value in that case: callers get null and must show "unavailable".
 */
public final class SysfsReader {
    private SysfsReader() {}

    public static String readFirstLine(File f) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            return r.readLine();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    public static String readAll(File f) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line).append('\n');
            return sb.toString();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    public static Long readLong(File f) {
        String s = readFirstLine(f);
        if (s == null) return null;
        try { return Long.parseLong(s.trim()); } catch (NumberFormatException e) { return null; }
    }
}
