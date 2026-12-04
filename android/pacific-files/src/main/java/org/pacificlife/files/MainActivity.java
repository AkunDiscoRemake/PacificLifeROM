package org.pacificlife.files;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.text.InputType;
import android.util.LruCache;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import org.pacificlife.ui.Theme;
import org.pacificlife.ui.ThemePrefs;

/**
 * Pacific Files. Browsing is limited to the internal storage tree; deleting sends to a recoverable trash; nothing is ever
 * overwritten (see {@link FileOps}). Long operations run off the UI thread with progress and a Cancel button.
 */
public class MainActivity extends Activity implements FilesScreen.Handler {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ExecutorService thumbWorker = Executors.newSingleThreadExecutor();
    private final LruCache<String, Bitmap> thumbs = new LruCache<>(160);
    private final AtomicBoolean cancel = new AtomicBoolean();
    private final FilesState s = new FilesState();
    private FrameLayout holder;
    private Theme theme;
    private File root;
    private Trash trash;
    private boolean renderQueued;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        theme = ThemePrefs.get(this);
        root = Environment.getExternalStorageDirectory();
        trash = new Trash(new File(root, ".PacificTrash"));
        holder = new FrameLayout(this);
        setContentView(holder);
        s.places.add(new FilesState.Place("Armazenamento", root, false));
        for (String n : new String[]{"Download", "Pictures", "Movies", "Music", "Oculus"}) {
            File d = new File(root, n);
            if (d.isDirectory()) s.places.add(new FilesState.Place(n, d, false));
        }
        s.places.add(new FilesState.Place("Lixeira", trash.dir(), true));
        s.thumbs = new FilesState.Thumbs() {
            @Override public Bitmap get(File f) { Bitmap bm = thumbs.get(f.getPath() + f.lastModified()); if (bm == null) loadThumb(f); return bm; }
        };
        go(root);
    }

    @Override protected void onDestroy() { super.onDestroy(); cancel.set(true); worker.shutdownNow(); thumbWorker.shutdownNow(); }

    @Override public void onBackPressed() {
        if (s.selecting) { endSelection(); render(); }
        else if (s.inTrash) go(root);
        else if (!atRoot()) go(s.dir.getParentFile());
        else super.onBackPressed();
    }

    private boolean atRoot() { return s.dir == null || s.dir.equals(root); }   // navigation never leaves the internal storage tree

    // ---------------------------------------------------------------- navigation / listing

    private void go(File dir) {
        s.inTrash = false;
        s.dir = dir;
        endSelection();
        s.note = null;
        reload();
    }

    private void reload() {
        if (s.inTrash) s.trashEntries = trash.list();
        else {
            s.entries = Sorting.list(s.dir, s.showHidden, "", s.key, s.ascending);
            if (s.dir.listFiles() == null) { s.note = "Não foi possível listar esta pasta (sem permissão de armazenamento?)."; s.noteIsError = true; }
        }
        try { StatFs sf = new StatFs(root.getPath()); s.totalBytes = sf.getTotalBytes(); s.freeBytes = sf.getAvailableBytes(); } catch (Exception e) { s.totalBytes = -1; }
        render();
    }

    private void render() {
        holder.removeAllViews();
        holder.addView(FilesScreen.build(this, theme, s, this));
    }

    private void renderSoon() {
        if (renderQueued) return;
        renderQueued = true;
        ui.postDelayed(new Runnable() { @Override public void run() { renderQueued = false; render(); } }, 250);
    }

    private void endSelection() { s.selecting = false; s.selected.clear(); }

    private void note(String msg, boolean error) { s.note = msg; s.noteIsError = error; }

    // ---------------------------------------------------------------- actions

    @Override public void act(String a, File f, Trash.Entry e) {
        switch (a) {
            case "theme": theme = theme.other(); ThemePrefs.set(this, theme); render(); break;
            case "place": go(f); break;
            case "place_trash": s.inTrash = true; endSelection(); s.note = null; reload(); break;
            case "up": if (!s.inTrash && !atRoot()) go(s.dir.getParentFile()); break;
            case "sort": cycleSort(); break;
            case "hidden": s.showHidden = !s.showHidden; reload(); break;
            case "select_mode": s.selecting = !s.selecting; if (!s.selecting) s.selected.clear(); render(); break;
            case "select_all": selectAll(); break;
            case "tap": tap(f); break;
            case "long": s.selecting = true; s.selected.add(f); render(); break;
            case "trash_tap": toggle(e.stored); break;
            case "copy": setClip(false); break;
            case "cut": setClip(true); break;
            case "clear_clip": s.clip = new ArrayList<>(); render(); break;
            case "paste": paste(); break;
            case "delete": confirmDelete(); break;
            case "rename": rename(); break;
            case "info": info(); break;
            case "mkdir": askName("Nova pasta", "", new NameCb() { @Override public void ok(String n) { mkdir(n); } }); break;
            case "restore": restore(); break;
            case "purge": confirmPurge(); break;
            case "empty_trash": confirmEmptyTrash(); break;
            case "cancel": cancel.set(true); break;
            default: break;
        }
    }

    private void cycleSort() {
        Sorting.Key[] ks = Sorting.Key.values();
        if (s.ascending) s.ascending = false;                         // Nome ▲ -> Nome ▼ -> Tamanho ▲ ...
        else { s.ascending = true; s.key = ks[(s.key.ordinal() + 1) % ks.length]; }
        reload();
    }

    private void toggle(File f) {
        if (!s.selecting) { s.selecting = true; }
        if (!s.selected.remove(f)) s.selected.add(f);
        render();
    }

    private void selectAll() {
        s.selecting = true;
        if (s.inTrash) { for (Trash.Entry t : s.trashEntries) s.selected.add(t.stored); }
        else s.selected.addAll(s.entries);
        render();
    }

    private void tap(File f) {
        if (s.selecting) { toggle(f); return; }
        if (f.isDirectory()) { go(f); return; }
        open(f);
    }

    private void open(File f) {
        try {
            if (FileKind.of(f) == FileKind.APK) {
                Intent i = new Intent().setComponent(new ComponentName("org.pacificlife.sideload", "org.pacificlife.sideload.DetailActivity")).putExtra("apk", f.getAbsolutePath());
                if (getPackageManager().resolveActivity(i, 0) != null) { startActivity(i); return; }
            }
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(f), FileKind.exactMime(f.getName())));
        } catch (Exception ex) {
            Toast.makeText(this, "Nenhum app abre este tipo de arquivo.", Toast.LENGTH_LONG).show();
        }
    }

    private boolean writable(File f) { return FileOps.isInside(root, f) && !f.equals(root); }

    // ---------------------------------------------------------------- clipboard / copy / move

    private void setClip(boolean cut) {
        List<File> l = new ArrayList<>(s.selected);
        for (File f : l) if (cut && !writable(f)) { note("Somente leitura fora do armazenamento: " + f.getName(), true); render(); return; }
        s.clip = l; s.clipCut = cut;
        endSelection();
        note(l.size() + (cut ? " item(ns) para mover. Abra a pasta de destino e toque em “Colar aqui”." : " item(ns) para copiar. Abra a pasta de destino e toque em “Colar aqui”."), false);
        render();
    }

    private void paste() {
        if (s.clip.isEmpty() || s.inTrash) return;
        final List<File> src = new ArrayList<>(s.clip);
        final File dst = s.dir;
        final boolean cut = s.clipCut;
        runOp(cut ? "Movendo" : "Copiando", new Op() {
            @Override public FileOps.Result run(FileOps.Progress p) { return cut ? FileOps.move(src, dst, p) : FileOps.copy(src, dst, p); }
        }, new Runnable() { @Override public void run() { if (cut) s.clip = new ArrayList<>(); } });
    }

    private interface Op { FileOps.Result run(FileOps.Progress p); }

    private void runOp(final String label, final Op op, final Runnable after) {
        cancel.set(false);
        s.progressLabel = label; s.progressPct = 0; render();
        worker.execute(new Runnable() { @Override public void run() {
            final FileOps.Result r = op.run(new FileOps.Progress() {
                long last;
                @Override public void onBytes(final long d, final long t) {
                    long now = System.currentTimeMillis();
                    if (now - last < 200) return;
                    last = now;
                    ui.post(new Runnable() { @Override public void run() { s.progressPct = t <= 0 ? 0 : (int) (100 * d / t); renderSoon(); } });
                }
                @Override public boolean cancelled() { return cancel.get(); }
            });
            ui.post(new Runnable() { @Override public void run() {
                s.progressLabel = null;
                if (after != null) after.run();
                note(r.ok() ? label + ": concluído (" + r.done.size() + " item(ns))." : r.cancelled ? "Cancelado." : "Falhas: " + join(r.failures), !r.ok() && !r.cancelled);
                reload();
            } });
        } });
    }

    private static String join(List<String> l) { StringBuilder b = new StringBuilder(); for (int i = 0; i < l.size() && i < 3; i++) b.append(i == 0 ? "" : "; ").append(l.get(i)); if (l.size() > 3) b.append(" …"); return b.toString(); }

    // ---------------------------------------------------------------- delete / trash

    private void confirmDelete() {
        final List<File> l = new ArrayList<>(s.selected);
        for (File f : l) if (!writable(f)) { note("Somente leitura: " + f.getName(), true); render(); return; }
        new AlertDialog.Builder(this).setTitle("Mover para a lixeira?")
                .setMessage(l.size() + " item(ns). Dá para restaurar depois em “Lixeira”.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Mover para a lixeira", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                    runOp("Excluindo", new Op() { @Override public FileOps.Result run(FileOps.Progress p) {
                        FileOps.Result r = new FileOps.Result();
                        for (File f : l) { try { trash.put(f); r.done.add(f); } catch (Exception e) { r.failures.add(f.getName() + ": " + e.getMessage()); } }
                        return r;
                    } }, new Runnable() { @Override public void run() { endSelection(); } });
                } }).show();
    }

    private void restore() {
        final List<Trash.Entry> picked = new ArrayList<>();
        for (Trash.Entry t : s.trashEntries) if (s.selected.contains(t.stored)) picked.add(t);
        runOp("Restaurando", new Op() { @Override public FileOps.Result run(FileOps.Progress p) {
            FileOps.Result r = new FileOps.Result();
            for (Trash.Entry t : picked) { try { r.done.add(trash.restore(t)); } catch (Exception e) { r.failures.add(t.stored.getName() + ": " + e.getMessage()); } }
            return r;
        } }, new Runnable() { @Override public void run() { endSelection(); } });
    }

    private void confirmPurge() {
        final List<File> l = new ArrayList<>(s.selected);
        new AlertDialog.Builder(this).setTitle("Apagar definitivamente?")
                .setMessage(l.size() + " item(ns) serão apagados para sempre. Isso não pode ser desfeito.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Apagar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                    runOp("Apagando", new Op() { @Override public FileOps.Result run(FileOps.Progress p) {
                        FileOps.Result r = new FileOps.Result();
                        for (File f : l) {
                            try { FileOps.deleteTree(f); new File(trash.dir(), f.getName() + ".info").delete(); r.done.add(f); }
                            catch (Exception e) { r.failures.add(f.getName() + ": " + e.getMessage()); }
                        }
                        return r;
                    } }, new Runnable() { @Override public void run() { endSelection(); } });
                } }).show();
    }

    private void confirmEmptyTrash() {
        new AlertDialog.Builder(this).setTitle("Esvaziar a lixeira?")
                .setMessage("Tudo na lixeira será apagado para sempre.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Esvaziar", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) {
                    runOp("Esvaziando", new Op() { @Override public FileOps.Result run(FileOps.Progress p) { return trash.empty(); } }, null);
                } }).show();
    }

    // ---------------------------------------------------------------- rename / mkdir / info

    private interface NameCb { void ok(String name); }

    private void askName(String title, String initial, final NameCb cb) {
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        et.setSingleLine(true);
        et.setText(initial);
        et.setSelection(initial.length());
        new AlertDialog.Builder(this).setTitle(title).setView(et)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface d, int w) { cb.ok(et.getText().toString()); } }).show();
    }

    private void mkdir(String name) {
        try { FileOps.mkdir(s.dir, name); note("Pasta criada.", false); } catch (Exception e) { note(e.getMessage(), true); }
        reload();
    }

    private void rename() {
        if (s.selected.size() != 1) return;
        final File f = s.selected.iterator().next();
        if (!writable(f)) { note("Somente leitura: " + f.getName(), true); render(); return; }
        askName("Renomear", f.getName(), new NameCb() { @Override public void ok(String n) {
            try { FileOps.rename(f, n); note("Renomeado.", false); endSelection(); } catch (Exception e) { note(e.getMessage(), true); }
            reload();
        } });
    }

    private void info() {
        final List<File> l = new ArrayList<>(s.selected);
        if (l.isEmpty()) return;
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle(l.size() == 1 ? l.get(0).getName() : l.size() + " itens")
                .setMessage("Calculando…").setPositiveButton("Fechar", null).show();
        worker.execute(new Runnable() { @Override public void run() {
            long size = 0; int count = 0;
            for (File f : l) { size += FileOps.sizeOf(f); count += FileOps.countOf(f); }
            final String msg = (l.size() == 1 ? "Local: " + l.get(0).getParent() + "\nTipo: " + FileKind.of(l.get(0)).label + "\nModificado: " + Format.date(l.get(0).lastModified()) + "\n" : "")
                    + "Tamanho: " + Format.size(size) + " (" + size + " bytes)\nItens: " + count;
            ui.post(new Runnable() { @Override public void run() { dlg.setMessage(msg); } });
        } });
    }

    // ---------------------------------------------------------------- thumbnails

    private final java.util.Set<String> failed = Collections.synchronizedSet(new java.util.HashSet<String>());
    private final java.util.Set<String> loading = Collections.synchronizedSet(new java.util.HashSet<String>());

    private void loadThumb(final File f) {
        final String key = f.getPath() + f.lastModified();
        if (f.length() > 12L * 1024 * 1024 || !loading.add(key)) return;
        if (failed.contains(key)) { loading.remove(key); return; }
        try {
            thumbWorker.execute(new Runnable() { @Override public void run() {
                try {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    BitmapFactory.decodeFile(f.getPath(), o);
                    if (o.outWidth <= 0) { failed.add(key); return; }
                    int sample = 1; while (o.outWidth / (sample * 2) >= 96 && o.outHeight / (sample * 2) >= 96) sample *= 2;
                    o = new BitmapFactory.Options(); o.inSampleSize = sample;
                    Bitmap bm = BitmapFactory.decodeFile(f.getPath(), o);
                    if (bm != null) { thumbs.put(key, bm); ui.post(new Runnable() { @Override public void run() { renderSoon(); } }); }
                } finally { loading.remove(key); }
            } });
        } catch (java.util.concurrent.RejectedExecutionException ignored) { }
    }
}
