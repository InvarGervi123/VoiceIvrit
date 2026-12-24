package com.invar.voiceivrit;

import android.content.Context;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

final class History {
    static final String PREFS = "settings";
    static boolean enabled(Context c) { return c.getSharedPreferences(PREFS,0).getBoolean("save_history",false); }
    static void enable(Context c, boolean b) { c.getSharedPreferences(PREFS,0).edit().putBoolean("save_history",b).apply(); }
    static File file(Context c) { return new File(c.getFilesDir(),"dictation-history.txt"); }
    static synchronized void append(Context c, String text) {
        if (!enabled(c) || text.trim().isEmpty()) return;
        try {
            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.ROOT).format(new Date());
            Files.write(file(c).toPath(),(now+"  "+text.trim()+"\n").getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }
    static synchronized String read(Context c) {
        try { return new String(Files.readAllBytes(file(c).toPath()),StandardCharsets.UTF_8); }
        catch(Exception ex) { return ""; }
    }
    static synchronized boolean clear(Context c) { return !file(c).exists() || file(c).delete(); }
}
