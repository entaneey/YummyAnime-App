package me.ya.app;
import android.webkit.*;
import android.webkit.CookieManager;
import java.io.*;
import java.net.*;
import java.util.Map;

class Net {
  static final String HOOK = "(function(){if(window.__ya)return;window.__ya=1;var last,sent=0,fid=String(Math.random());"
    + "if(location.pathname.indexOf('iframeCVH')>=0){"
    + "var pr=function(o,d){if(!o||typeof o!=='object'||d>12)return o;for(var k in o){var v=o[k];if(k==='vast'&&v&&typeof v==='object'){"
    + "for(var c in v){var x=v[c];if(Array.isArray(x))x.length=0;else if(x&&typeof x==='object')for(var y in x)delete x[y]}}else pr(v,d+1)}return o};"
    + "var jp=JSON.parse;JSON.parse=function(){return pr(jp.apply(this,arguments),0)};"
    + "var rj=Response.prototype.json;Response.prototype.json=function(){return rj.call(this).then(function(o){return pr(o,0)})}}"
    + "function on(e){var m=e.target;if(!m||!m.play||m.loop||m.__ad||(m.currentSrc||'').indexOf('adfox')>=0||(m.muted&&!(m.duration>60)))return;"
    + "if(e.type==='timeupdate'&&Date.now()-sent<3000)return;sent=Date.now();last=m;"
    + "try{YaMedia.state(fid,!m.paused&&!m.ended,m.currentTime||0,isFinite(m.duration)?m.duration:0,m.readyState<3?0:m.playbackRate)}catch(x){}}"
    + "var roots=[document];"
    + "function loud(e){var m=e.target;if(m.tagName!=='VIDEO'||m.__vol||(location.hostname+document.referrer).indexOf('aksor')<0)return;m.__vol=1;"
    + "[0,600,2000].forEach(function(t){setTimeout(function(){m.volume=1},t)})}document.addEventListener('playing',loud,true);"
    + "function hear(d){['playing','pause','ended','seeked','durationchange','ratechange','waiting','timeupdate'].forEach(function(n){d.addEventListener(n,on,true)});['loadstart','loadedmetadata','play','playing','timeupdate'].forEach(function(n){d.addEventListener(n,function(){kill()},true)})}hear(document);"
    + "var sh=Element.prototype.attachShadow;if(sh)Element.prototype.attachShadow=function(o){var r=sh.call(this,o);roots.push(r);hear(r);return r};"
    + "function media(q){var l=[];for(var j=0;j<roots.length;j++){var v=roots[j].querySelectorAll(q);for(var k=0;k<v.length;k++)l.push(v[k])}return l}"
    + "function kill(){var vids=media('video');if(!vids.some(function(m){return m.__ad||(m.duration>0&&m.duration<=90)||(m.currentSrc||'').indexOf('adfox')>=0}))return;var ad=false,btn=null,a=media('button,a,div,span');"
    + "for(var i=0;i<a.length;i++){var s=a[i].textContent.trim().toLowerCase();if(s.length>30)continue;"
    + "if(s.indexOf('пропустить рекламу')===0||s.indexOf('skip ad')===0)a[i].click();if(s.indexOf('реклама (')===0)ad=true;if(s==='пропустить')btn=a[i]}"
    + "for(var q=0;q<vids.length;q++){var m=vids[q];if((m.currentSrc||'').indexOf('adfox')>=0||(ad&&m.duration>0&&m.duration<=90)){"
    + "if(!m.__ad){m.__ad=1;m.__mu=m.muted;m.style.opacity='0'}m.muted=true;m.playbackRate=16;if(isFinite(m.duration)&&m.duration-m.currentTime>0.15)m.currentTime=m.duration-0.05}"
    + "else if(m.__ad){m.__ad=0;m.muted=m.__mu;m.playbackRate=1;m.style.opacity=''}}if(ad&&btn)btn.click()}"
    + "setInterval(kill,100);"
    + "function run(d){var all=media('video,audio');if(last&&all.indexOf(last)<0)all.push(last);"
    + "if(d==='ya:pause'){all.forEach(function(m){if(!m.paused)m.pause()});return}var t=last||all[0];if(!t||!YaMedia.owns(fid))return;"
    + "if(d==='ya:play')t.play();else if(d.indexOf('ya:seek:')===0)t.currentTime=+d.slice(8)}"
    + "var seen=null;setInterval(function(){try{var p=String(YaMedia.cmd()),i=p.indexOf(':'),n=p.slice(0,i);"
    + "if(seen!==null&&n!==seen)run(p.slice(i+1));seen=n}catch(x){}},300);"
    + "addEventListener('message',function(e){var d=e.data;if(typeof d!=='string'||d.indexOf('ya:')!==0)return;run(d);"
    + "for(var i=0;i<frames.length;i++)frames[i].postMessage(d,'*')})})();";
  private static final String[] ADS = {"doubleclick.net","googlesyndication.com","googleadservices.com","adservice.google.com",
    "mc.yandex.ru","an.yandex.ru","yandexadexchange.net","adfox.ru","adfox.yandex.ru","adriver.ru","betweendigital.com","buzzoola.com",
    "mgid.com","marketgid.com","adsterra.com","propellerads.com","onclickads.net","popads.net","popcash.net","exoclick.com",
    "trafficstars.com","ad.mail.ru","rs.mail.ru","ads.vk.com","vidroll.ru","videoroll.net","utraff.com","moe.video","otm-r.com","digitalcaramel.com","juicyads.com","clickadu.com","hilltopads.net","luxup.ru","kadam.net","videonow.ru","vidverto.io"};

  private static final java.util.HashSet<String> list = new java.util.HashSet<String>(java.util.Arrays.asList(ADS));
  private static boolean loaded;

  static synchronized void load(android.content.Context c) {
    if (loaded) return;
    try {
      BufferedReader in = new BufferedReader(new InputStreamReader(Updater.open(c, "block.txt"), "utf-8"));
      for (String l; (l = in.readLine()) != null; ) list.add(l);
      in.close();
      loaded = true;
    } catch (IOException e) {}
  }

  static synchronized boolean ad(String h) {
    while (h != null) {
      if (list.contains(h)) return true;
      int i = h.indexOf('.');
      h = i < 0 ? null : h.substring(i + 1);
    }
    return false;
  }

  static final java.util.ArrayDeque<String> log = new java.util.ArrayDeque<String>();
  static synchronized void note(String s) {
    log.add(s);
    if (log.size() > 250) log.removeFirst();
  }
  static synchronized String dump() { return android.text.TextUtils.join("\n", log); }

  // Alloha и Aksor ломаются от подмены страницы и фильтров: не трогаем их
  private static boolean raw(String h) {
    return h != null && (h.contains("alloha") || h.startsWith("aksor.") || h.endsWith("aksor.tv"));
  }

  private static int prune(Object o) throws org.json.JSONException {
    int n = 0;
    if (o instanceof org.json.JSONArray) {
      org.json.JSONArray a = (org.json.JSONArray) o;
      for (int i = 0; i < a.length(); i++) n += prune(a.get(i));
    } else if (o instanceof org.json.JSONObject) {
      org.json.JSONObject j = (org.json.JSONObject) o;
      java.util.Iterator<String> keys = j.keys();
      while (keys.hasNext()) {
        String k = keys.next();
        Object v = j.get(k);
        if (!k.equals("vast")) { n += prune(v); continue; }
        if (v instanceof org.json.JSONObject) {
          org.json.JSONObject x = (org.json.JSONObject) v;
          java.util.Iterator<String> in = x.keys();
          while (in.hasNext()) n += empty(x.get(in.next()));
        } else if (v instanceof org.json.JSONArray) {
          org.json.JSONArray x = (org.json.JSONArray) v;
          for (int i = 0; i < x.length(); i++) n += empty(x.get(i));
        }
      }
    }
    return n;
  }
  private static int empty(Object o) {
    if (o instanceof org.json.JSONObject) {
      java.util.Iterator<String> k = ((org.json.JSONObject) o).keys();
      while (k.hasNext()) { k.next(); k.remove(); }
    } else if (o instanceof org.json.JSONArray) {
      org.json.JSONArray a = (org.json.JSONArray) o;
      while (a.length() > 0) a.remove(0);
    } else return 0;
    return 1;
  }

  private static WebResourceResponse playlist(WebResourceRequest r) {
    try {
      HttpURLConnection c = (HttpURLConnection) new URL(r.getUrl().toString()).openConnection();
      c.setConnectTimeout(8000);
      c.setReadTimeout(8000);
      for (Map.Entry<String, String> e : r.getRequestHeaders().entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
      if (c.getResponseCode() != 200) return null;
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      InputStream in = c.getInputStream();
      byte[] buf = new byte[8192];
      for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
      Object json = new org.json.JSONTokener(out.toString("utf-8")).nextValue();
      note("PRUNE vast=" + prune(json));
      String origin = r.getRequestHeaders().get("Origin");
      Map<String, String> h = new java.util.HashMap<String, String>();
      h.put("Access-Control-Allow-Origin", origin == null ? "*" : origin);
      if (origin != null) h.put("Access-Control-Allow-Credentials", "true");
      return new WebResourceResponse("application/json", "utf-8", 200, "OK", h,
          new ByteArrayInputStream(json.toString().getBytes("utf-8")));
    } catch (Exception e) { return null; }
  }

  static WebResourceResponse handle(WebResourceRequest r) {
    Map<String, String> head = r.getRequestHeaders();
    String host = r.getUrl().getHost(), ref = head.get("Referer"), path = String.valueOf(r.getUrl().getPath());
    if ("plapi.cdnvideohub.com".equals(host) && path.endsWith("/playlist") && "GET".equals(r.getMethod())) return playlist(r);
    boolean skip = raw(host) || (ref != null && raw(android.net.Uri.parse(ref).getHost()));
    boolean stop = !skip && !r.isForMainFrame()
        && (ad(host) || (!Main.ours(host) && Rules.blocked(r.getUrl())) || path.matches("(?i).*(/vast[/._-]|/vast$|vast\\.xml|vpaid).*"));
    if (!path.matches("(?i).*\\.(jpe?g|png|webp|avif|gif|svg|woff2?|css|ts|m4s)$"))
      note((stop ? "BLOCK " : "") + host + path);
    if (stop) return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
    if (skip || DocStart.active) return null;
    String accept = head.get("Accept");
    if (r.isForMainFrame() || !"GET".equals(r.getMethod()) || !"https".equals(r.getUrl().getScheme())
        || accept == null || !accept.contains("text/html")) return null;
    try {
      String url = r.getUrl().toString();
      HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
      c.setInstanceFollowRedirects(false);
      c.setConnectTimeout(8000);
      c.setReadTimeout(8000);
      for (Map.Entry<String, String> e : head.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
      if (!head.containsKey("Referer")) c.setRequestProperty("Referer", Main.HOME);
      String cookie = CookieManager.getInstance().getCookie(url);
      if (cookie != null) c.setRequestProperty("Cookie", cookie);
      String type = c.getContentType();
      if (c.getResponseCode() != 200 || type == null || !type.startsWith("text/html")) return null;
      for (Map.Entry<String, java.util.List<String>> e : c.getHeaderFields().entrySet())
        if ("Set-Cookie".equalsIgnoreCase(e.getKey()))
          for (String v : e.getValue()) CookieManager.getInstance().setCookie(url, v);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      InputStream in = c.getInputStream();
      byte[] buf = new byte[8192];
      for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
      String html = out.toString("ISO-8859-1");
      int i = html.indexOf("<head");
      if (i < 0) i = html.toLowerCase().indexOf("<!doctype");
      i = i < 0 ? -1 : html.indexOf('>', i);
      note("HOOK " + r.getUrl().getHost() + r.getUrl().getPath());
      html = html.substring(0, i + 1) + "<style>" + new String((Main.ours(r.getUrl().getHost()) ? "" : Rules.style(r.getUrl().getHost())).getBytes("UTF-8"), "ISO-8859-1") + "</style><script>" + HOOK + "</script>" + html.substring(i + 1);
      int k = type.indexOf("charset=");
      return new WebResourceResponse("text/html", k < 0 ? "utf-8" : type.substring(k + 8).trim(),
          new ByteArrayInputStream(html.getBytes("ISO-8859-1")));
    } catch (Exception e) { return null; }
  }
}
