package me.ya.app;
import android.content.Context;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.regex.Pattern;

class Rules {
  private static final Map<String, List<String>> block = new HashMap<>(), allow = new HashMap<>(), css = new HashMap<>();
  private static final Map<String, Pattern> cache = new HashMap<>();
  private static boolean loaded;

  private static void add(Map<String, List<String>> m, String k, String v) {
    List<String> l = m.get(k);
    if (l == null) m.put(k, l = new ArrayList<>());
    l.add(v);
  }
  private static BufferedReader open(Context c, String n) throws IOException {
    return new BufferedReader(new InputStreamReader(Updater.open(c, n), "utf-8"));
  }
  static synchronized void load(Context c) {
    if (loaded) return;
    try (BufferedReader u = open(c, "url.txt"); BufferedReader s = open(c, "css.txt")) {
      for (String l; (l = u.readLine()) != null; ) {
        String[] p = l.split("\t");
        add(p[0].equals("a") ? allow : block, p[1], p[2]);
      }
      for (String l; (l = s.readLine()) != null; ) {
        String[] p = l.split("\t", 2);
        add(css, p[0], p[1]);
      }
      loaded = true;
    } catch (IOException e) {}
  }
  private static boolean match(Map<String, List<String>> m, String h, String path) {
    for (; h != null; h = parent(h)) {
      List<String> l = m.get(h);
      if (l == null) continue;
      for (String r : l) {
        Pattern p = cache.get(r);
        if (p == null) {
          String x = Pattern.quote(r).replace("*", "\\E.*\\Q").replace("^", "\\E(?:[^a-zA-Z0-9_.%-]|$)\\Q");
          cache.put(r, p = Pattern.compile(x));
        }
        if (p.matcher(path).lookingAt()) return true;
      }
    }
    return false;
  }
  private static String parent(String h) {
    int i = h.indexOf('.');
    return i < 0 ? null : h.substring(i + 1);
  }
  static synchronized boolean blocked(Uri u) {
    String h = u.getHost();
    if (h == null || u.getEncodedPath() == null) return false;
    String path = u.getEncodedPath() + (u.getEncodedQuery() == null ? "" : "?" + u.getEncodedQuery());
    // у Kodik два домена, правила для них общие
    String twin = h.endsWith("kodik.info") ? "kodikplayer.com" : h.endsWith("kodikplayer.com") ? "kodik.info" : null;
    return (match(block, h, path) || twin != null && match(block, twin, path))
        && !(match(allow, h, path) || twin != null && match(allow, twin, path));
  }
  static synchronized String style(String h) {
    StringBuilder b = new StringBuilder();
    List<String> all = css.get("*");
    if (all != null) for (String s : all) b.append(s).append("{display:none!important}");
    for (; h != null; h = parent(h)) {
      List<String> l = css.get(h);
      if (l != null) for (String s : l) b.append(s).append("{display:none!important}");
    }
    return b.toString();
  }
}
