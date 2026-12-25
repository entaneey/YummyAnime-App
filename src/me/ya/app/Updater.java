package me.ya.app;
import android.content.Context;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.regex.*;

class Updater {
  private static final String B = "https://raw.githubusercontent.com/AdguardTeam/";
  private static final String[] SRC = {B + "HostlistsRegistry/main/assets/filter_1.txt",
    B + "FiltersRegistry/master/filters/filter_2_Base/filter.txt", B + "FiltersRegistry/master/filters/filter_1_Russian/filter.txt"};
  private static final Pattern HOST = Pattern.compile("^(@@)?\\|\\|([a-z0-9.-]+\\.[a-z0-9-]+)\\^(\\$(?:third-party|popup|important)(?:,(?:third-party|popup|important))*)?$");
  private static final Pattern URLR = Pattern.compile("^(@@)?\\|\\|([a-z0-9.-]+\\.[a-z]+)(/[^$\\s]+)(?:\\$([a-z,-]+))?$");
  private static final Pattern CSS = Pattern.compile("^([a-z0-9.,-]*)##([^+^].*)$");
  private static final Pattern BAD = Pattern.compile(":(has-text|contains|matches-|xpath|upward|remove|style)|\\[-ext-|[{}<\\t]");
  private static final List<String> OK = Arrays.asList("third-party,xmlhttprequest,script,subdocument,popup,media,important,image,other".split(","));

  static InputStream open(Context c, String n) throws IOException {
    File f = new File(c.getFilesDir(), n);
    return f.exists() ? new FileInputStream(f) : c.getAssets().open(n);
  }

  static boolean run(Context c) {
    File mark = new File(c.getFilesDir(), "css.txt");
    if (mark.exists() && System.currentTimeMillis() - mark.lastModified() < 86400000L) return false;
    Set<String> block = new HashSet<>(), allow = new HashSet<>(), url = new HashSet<>(), css = new HashSet<>();
    try {
      for (int f = 0; f < SRC.length; f++) {
        HttpURLConnection h = (HttpURLConnection) new URL(SRC[f]).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        if (h.getResponseCode() != 200) return false;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(h.getInputStream(), "utf-8"))) {
          for (String l; (l = in.readLine()) != null; ) {
            if (l.startsWith("!")) continue;
            Matcher m = HOST.matcher(l);
            if (f != 1 && m.matches()) { (m.group(1) != null ? allow : block).add(m.group(2)); continue; }
            if (f == 0) continue;
            m = URLR.matcher(l);
            if (m.matches()) {
              if (m.group(3).length() > 2 && (m.group(4) == null || OK.containsAll(Arrays.asList(m.group(4).split(",")))))
                url.add((m.group(1) != null ? "a" : "b") + "\t" + m.group(2) + "\t" + m.group(3));
              continue;
            }
            m = CSS.matcher(l);
            if (!m.matches() || BAD.matcher(m.group(2)).find()) continue;
            if (m.group(1).length() > 0) {
              for (String d : m.group(1).split(",")) if (d.length() > 0) css.add(d + "\t" + m.group(2));
            } else if (f == 2) css.add("*\t" + m.group(2));
          }
        }
      }
      block.removeAll(allow);
      for (Iterator<String> i = block.iterator(); i.hasNext(); ) {
        String d = i.next();
        if (Main.ours(d) || d.endsWith("yani.tv")) i.remove();
      }
      if (block.size() < 1000 || url.size() < 1000 || css.size() < 1000) return false;
      save(c, "block.txt", block);
      save(c, "url.txt", url);
      save(c, "css.txt", css);
      return true;
    } catch (Throwable e) { return false; }
  }

  private static void save(Context c, String n, Set<String> s) throws IOException {
    File tmp = new File(c.getFilesDir(), n + ".tmp");
    try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), "utf-8")) {
      for (String l : s) w.append(l).append('\n');
    }
    if (!tmp.renameTo(new File(c.getFilesDir(), n))) throw new IOException();
  }
}
