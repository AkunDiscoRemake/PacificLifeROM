package org.pacificlife.files;

import java.io.File;
import java.util.Locale;

/** What a file is, from its extension only (no content sniffing, no network). Also gives the MIME type for "open with". */
public enum FileKind {
    FOLDER("pasta", null), IMAGE("imagem", "image/*"), VIDEO("vídeo", "video/*"), AUDIO("áudio", "audio/*"),
    APK("APK", "application/vnd.android.package-archive"), ARCHIVE("arquivo", "application/zip"),
    TEXT("texto", "text/plain"), DOC("documento", "application/pdf"), OTHER("arquivo", "*/*");

    public final String label; public final String mime;
    FileKind(String label, String mime) { this.label = label; this.mime = mime; }

    public static String extension(String name) {
        int i = name.lastIndexOf('.');
        return i <= 0 || i == name.length() - 1 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    public static FileKind of(File f) { return f.isDirectory() ? FOLDER : ofName(f.getName()); }

    public static FileKind ofName(String name) {
        switch (extension(name)) {
            case "jpg": case "jpeg": case "png": case "gif": case "webp": case "bmp": case "ktx": return IMAGE;
            case "mp4": case "mkv": case "webm": case "3gp": case "mov": case "avi": return VIDEO;
            case "mp3": case "ogg": case "wav": case "flac": case "m4a": case "aac": case "opus": return AUDIO;
            case "apk": return APK;
            case "zip": case "rar": case "7z": case "tar": case "gz": case "obb": return ARCHIVE;
            case "txt": case "log": case "md": case "json": case "xml": case "csv": case "ini": case "conf": case "sh": case "java": return TEXT;
            case "pdf": case "doc": case "docx": case "xls": case "xlsx": case "ppt": case "pptx": return DOC;
            default: return OTHER;
        }
    }

    /** Exact MIME for ACTION_VIEW (the generic "image/*" is no use to an app that must open one file). */
    public static String exactMime(String name) {
        switch (extension(name)) {
            case "jpg": case "jpeg": return "image/jpeg";
            case "png": return "image/png";
            case "gif": return "image/gif";
            case "webp": return "image/webp";
            case "mp4": return "video/mp4";
            case "mkv": return "video/x-matroska";
            case "webm": return "video/webm";
            case "3gp": return "video/3gpp";
            case "mp3": return "audio/mpeg";
            case "ogg": return "audio/ogg";
            case "wav": return "audio/wav";
            case "flac": return "audio/flac";
            case "pdf": return "application/pdf";
            case "txt": case "log": case "md": case "json": case "xml": case "csv": return "text/plain";
            default: return of(new File(name)).mime == null ? "*/*" : ofName(name).mime;
        }
    }
}
