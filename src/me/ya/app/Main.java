package me.ya.app;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;

public class Main extends Activity {
  static String HOME = "https://old.yummyani.me/";
  WebView web; FrameLayout root; View full; Splash splash; boolean auth; ValueCallback<Uri[]> files; WebChromeClient.CustomViewCallback done;

  static Main self;
  static volatile String pending = "0:"; static int seq;
  static void command(String c) {
    pending = (++seq) + ":" + c;
    if (self != null) self.web.evaluateJavascript("postMessage('" + c + "','*')", null);
  }
  void tune(WebView v) {
    v.evaluateJavascript(Net.HOOK + "(function(){if(!document.head)return;var m=document.querySelector('meta[name=viewport]')||document.head.appendChild(document.createElement('meta'));m.name='viewport';m.content='width='+Math.round(screen.width/0.9)+', user-scalable=no'})()", null);
    v.evaluateJavascript("(function(){if(window.__yaw)return;window.__yaw=1;var sig='';"
        + "function watch(){if(document.fullscreenElement)return;var f=document.querySelectorAll('iframe'),l=[];"
        + "for(var i=0;i<f.length;i++)if(f[i].offsetWidth>200&&f[i].offsetHeight>120)l.push(f[i].src);var s=l.join('|'),q=s.toLowerCase(),nm=q.indexOf('kodik')>=0?'Kodik':q.indexOf('cvh')>=0?'CVH':q.indexOf('alloha')>=0?'Alloha':q.indexOf('aksor')>=0?'Aksor':'';"
        + "try{if(s)YaMedia.player(nm)}catch(x){}"
        + "if(s&&sig&&s!==sig){try{YaMedia.switched()}catch(x){}}if(s)sig=s}"
        + "setInterval(watch,400);watch()})()", null);
  }
  protected void onActivityResult(int req, int res, Intent data) {
    if (req == 2 && files != null) { files.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data)); files = null; }
  }
  String path; boolean loading;
  final Runnable restore = new Runnable() { public void run() { enter(); } };
  void leave() {
    loading = true;
    web.animate().alpha(0.35f).scaleX(0.98f).scaleY(0.98f).setDuration(160).start();
    web.removeCallbacks(restore);
    web.postDelayed(restore, 4000);
  }
  void enter() {
    loading = false;
    web.removeCallbacks(restore);
    web.animate().alpha(1).scaleX(1).scaleY(1).setDuration(320)
        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
  }
  void appear() {
    web.animate().cancel();
    web.setAlpha(0); web.setScaleX(0.95f); web.setScaleY(0.95f);
    enter();
  }
  protected void onNewIntent(Intent i) { super.onNewIntent(i); showLog(i); }
  void showLog(Intent i) {
    if (!"me.ya.app.LOG".equals(i.getAction())) return;
    final String t = Net.dump();
    new android.app.AlertDialog.Builder(this).setTitle("Журнал плеера").setMessage(t.length() == 0 ? "Пока пусто: сначала запустите видео" : t)
        .setPositiveButton("Копировать", new DialogInterface.OnClickListener() {
          public void onClick(DialogInterface d, int w) {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("log", t));
          }
        }).setNegativeButton("Закрыть", null).show();
  }
  float tx, ty;
  void imageMenu(final String url) {
    if (url == null || !url.startsWith("http")) return;
    new android.app.AlertDialog.Builder(this).setItems(new String[]{"Скачать картинку", "Копировать ссылку"}, new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int n) {
        if (n == 0) save(url);
        else ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("url", url));
      }
    }).show();
  }
  void save(String url) {
    if (android.os.Build.VERSION.SDK_INT < 29 && checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") != 0) {
      requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE"}, 3);
      return;
    }
    try {
      String name = URLUtil.guessFileName(url, null, null);
      if (name.endsWith(".bin")) name = name.replace(".bin", ".jpg");
      android.app.DownloadManager.Request r = new android.app.DownloadManager.Request(Uri.parse(url));
      r.addRequestHeader("User-Agent", web.getSettings().getUserAgentString());
      r.addRequestHeader("Referer", HOME);
      r.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
      r.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_PICTURES, "YammyAnime/" + System.currentTimeMillis() + "_" + name);
      ((android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
      android.widget.Toast.makeText(this, "Скачиваю в Pictures/YammyAnime", 0).show();
    } catch (RuntimeException e) {
      android.widget.Toast.makeText(this, "Не удалось скачать", 0).show();
    }
  }
  boolean longPress() {
    WebView.HitTestResult h = web.getHitTestResult();
    if (h.getType() == WebView.HitTestResult.IMAGE_TYPE) { imageMenu(h.getExtra()); return true; }
    // картинка под затемнением или фоном: ищем её в точке нажатия
    String js = "(function(x,y){var k=innerWidth/" + web.getWidth() + ",a=document.elementsFromPoint(x*k,y*k);"
        + "for(var i=0;i<a.length;i++)if(a[i].tagName==='IMG')return a[i].currentSrc||a[i].src;"
        + "var m=a[0]&&getComputedStyle(a[0]).backgroundImage.match(/url\\(\"(http[^\"]+)/);return m?m[1]:''})(" + tx + "," + ty + ")";
    web.evaluateJavascript(js, new ValueCallback<String>() {
      public void onReceiveValue(String v) {
        try { imageMenu((String) new org.json.JSONTokener(v).nextValue()); } catch (Exception e) {}
      }
    });
    return false;
  }
  void toast(String s) { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); }
  Offline cover; String last = HOME, owner = ""; boolean soft, dead;
  final Runnable watchdog = new Runnable() { public void run() { offline(); soft = true; } };
  void offline() {
    web.removeCallbacks(watchdog);
    soft = false;
    cover.setVisibility(View.VISIBLE);
    if (splash != null) splash.ready = true;
  }
  void retry() {
    if (!Offline.online(this)) { cover.animate().alpha(0.4f).setDuration(120).withEndAction(new Runnable() {
      public void run() { cover.animate().alpha(1).setDuration(200); } }); return; }
    soft = true;
    web.loadUrl(last);
    web.postDelayed(watchdog, 15000);
  }
  void stopPlayer() {
    owner = "";
    PlayerService.playing = false; PlayerService.pos = 0; PlayerService.dur = 0;
    if (PlayerService.me != null) stopService(new Intent(this, PlayerService.class));
  }
  public class Media {
    @JavascriptInterface public String cmd() { return pending; }
    @JavascriptInterface public boolean owns(String id) { return id.equals(owner); }
    @JavascriptInterface public void player(final String name) {
      runOnUiThread(new Runnable() { public void run() {
        if (name.equals(PlayerService.player)) return;
        PlayerService.player = name;
        if (PlayerService.me != null) PlayerService.me.show();
      } });
    }
    @JavascriptInterface public void note(String s) { Net.note(s); }
    @JavascriptInterface public void switched() {
      runOnUiThread(new Runnable() { public void run() { command("ya:pause"); stopPlayer(); } });
    }
    @JavascriptInterface public void state(final String id, final boolean on, final double pos, final double dur, final double rate) {
      runOnUiThread(new Runnable() { public void run() {
        if (on) owner = id; else if (!id.equals(owner)) return;
        PlayerService.playing = on;
        PlayerService.pos = (long) (pos * 1000);
        PlayerService.dur = (long) (dur * 1000);
        PlayerService.rate = (float) rate;
        if (web.getTitle() != null) PlayerService.title = web.getTitle().split(" [|—] ")[0];
        try {
          if (PlayerService.me != null) PlayerService.me.show();
          else if (on) {
            if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            Intent i = new Intent(Main.this, PlayerService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
          }
        } catch (RuntimeException e) {}
      }});
    }
  }
  public void onConfigurationChanged(android.content.res.Configuration c) {
    super.onConfigurationChanged(c);
    web.postDelayed(new Runnable() { public void run() { tune(web); } }, 300);
  }
  protected void onDestroy() {
    stopService(new Intent(this, PlayerService.class));
    if (self == this) self = null; if (!dead) web.destroy(); super.onDestroy();
  }

  private static final String[] OUTSIDE = {"vk.ru", "vk.com", "shikimori.io", "shikimori.one", "t.me", "telegram.me"};
  static boolean outside(Uri u) {
    String h = u.getHost();
    if (h != null) for (String d : OUTSIDE) if (h.equals(d) || h.endsWith("." + d)) return true;
    return false;
  }
  long opened;
  void browser(Uri u) {
    if (System.currentTimeMillis() - opened < 1500) return;
    opened = System.currentTimeMillis();
    try { startActivity(new Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    catch (ActivityNotFoundException e) { toast("Не найден браузер"); }
  }
  // запоминаем версию сайта, на которую пользователь перешёл
  void remember(String url) {
    String h = Uri.parse(url).getHost();
    if (!"old.yummyani.me".equals(h) && !"ru.yummyani.me".equals(h)) return;
    String site = "https://" + h + "/";
    android.content.SharedPreferences p = getSharedPreferences("app", 0);
    if (p.contains("site") && !site.equals(p.getString("site", null))) {
      HOME = site;
      p.edit().putString("site", site).apply();
    }
  }

  static boolean ours(String h) { return h != null && (h.equals("yummyani.me") || h.endsWith(".yummyani.me")); }

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    root = new FrameLayout(this);
    root.setBackgroundColor(0xFF333333);
    self = this;
    new Thread() { public void run() { Net.load(getApplicationContext()); Rules.load(getApplicationContext());
      if (Updater.run(getApplicationContext())) runOnUiThread(new Runnable() { public void run() { toast("Фильтры рекламы обновлены"); } }); } }.start();
    web = new WebView(this) {
      protected void onWindowVisibilityChanged(int v) { super.onWindowVisibilityChanged(View.VISIBLE); }
    };
    root.addView(web);
    setContentView(root);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setUseWideViewPort(true);
    s.setLoadWithOverviewMode(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    web.addJavascriptInterface(new Media(), "YaMedia");
    DocStart.add(web, Net.HOOK);
    CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
    web.setOnTouchListener(new View.OnTouchListener() {
      public boolean onTouch(View v, MotionEvent e) { tx = e.getX(); ty = e.getY(); return false; }
    });
    web.setOnLongClickListener(new View.OnLongClickListener() {
      public boolean onLongClick(View v) { return longPress(); }
    });
    web.setWebViewClient(new WebViewClient() {
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (Net.ad(u.getHost())) return true;
        if (!r.isForMainFrame()) return false;
        if (outside(u)) { browser(u); return true; }
        String h = String.valueOf(u.getHost()), p = String.valueOf(u.getPath());
        if (p.contains("_yummyid") || h.startsWith("id.") || h.startsWith("oauth.") || h.equals("accounts.google.com")
            || h.equals("passport.yandex.ru") || h.endsWith("vk.com") && p.contains("auth")
            || h.equals("discord.com") && p.contains("oauth")) auth = true;
        if (auth || ours(h)) return false;
        if (r.hasGesture()) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) {}
        }
        return true;
      }
      public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return Net.handle(r); }
      public void onPageCommitVisible(WebView v, String url) { if (url.startsWith("http")) { web.removeCallbacks(watchdog); if (soft) cover.setVisibility(View.GONE); if (cover.getVisibility() != View.VISIBLE) remember(url); } tune(v); path = android.net.Uri.parse(url).getPath(); appear(); }
      public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
        if (outside(Uri.parse(url))) { v.stopLoading(); browser(Uri.parse(url)); return; }
        leave(); stopPlayer();
        if (!url.startsWith("http")) return;
        last = url;
        web.removeCallbacks(watchdog);
        if (!Offline.online(Main.this)) { v.stopLoading(); offline(); } else web.postDelayed(watchdog, 15000);
      }
      public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
        String p = android.net.Uri.parse(url).getPath();
        if (!loading && path != null && p != null && !p.equals(path)) { path = p; appear(); }
      }
      public void onPageFinished(WebView v, String url) { web.removeCallbacks(watchdog);
        Uri at = Uri.parse(url);
        if (ours(at.getHost()) && !String.valueOf(at.getPath()).contains("_yummyid")) auth = false; tune(v); if (loading) enter(); if (splash != null) splash.ready = true; }
      public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
        dead = true; stopPlayer(); root.removeView(v); v.destroy(); recreate();
        return true;
      }
      public void onReceivedError(WebView v, int code, String desc, String url) {
        if (url.startsWith("http")) last = url;
        offline();
      }
      public void onReceivedHttpError(final WebView v, final WebResourceRequest r, WebResourceResponse res) {
        int c = res.getStatusCode();
        if (r.isForMainFrame() && c >= 500 && !res.getResponseHeaders().containsKey("cf-mitigated"))
          { last = r.getUrl().toString(); offline(); }
      }
    });
    web.setBackgroundColor(0xFF242424);
    cover = new Offline(this, new Runnable() { public void run() { retry(); } });
    root.addView(cover);
    if (b == null) { splash = new Splash(this); root.addView(splash); }
    web.setWebChromeClient(new WebChromeClient() {
      public void onShowCustomView(View v, CustomViewCallback c) {
        if (full != null) { c.onCustomViewHidden(); return; }
        full = v; done = c;
        root.addView(v);
        web.setVisibility(View.GONE);
        setRequestedOrientation(6);
        getWindow().addFlags(1024 | 128);
        getWindow().getDecorView().setSystemUiVisibility(4096 | 4 | 2);
      }
      public void onHideCustomView() { exitFull(); }
      public android.graphics.Bitmap getDefaultVideoPoster() {
        return android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888);
      }
      public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams fp) {
        if (files != null) files.onReceiveValue(null);
        files = cb;
        try { startActivityForResult(fp.createIntent(), 2); }
        catch (ActivityNotFoundException e) { files = null; return false; }
        return true;
      }
    });
    final android.content.SharedPreferences prefs = getSharedPreferences("app", 0);
    String site = prefs.getString("site", null);
    if (site != null) {
      HOME = last = site;
      if (b == null || web.restoreState(b) == null) web.loadUrl(b != null && b.getString("u") != null ? b.getString("u") : HOME);
      if (!Offline.online(this)) { web.stopLoading(); offline(); }
    } else {
      // первый запуск: выбор дизайна под заставкой, сайт пока не грузим
      final Setup[] setup = new Setup[1];
      setup[0] = new Setup(this, new Setup.Done() {
        public void chosen(String url) {
          HOME = last = url;
          prefs.edit().putString("site", url).apply();
          web.loadUrl(url);
          setup[0].animate().alpha(0).setDuration(350).withEndAction(new Runnable() {
            public void run() { root.removeView(setup[0]); }
          });
        }
      });
      root.addView(setup[0], splash == null ? root.getChildCount() : root.indexOfChild(splash));
      if (splash != null) splash.ready = true;
    }
    showLog(getIntent());
  }
  void exitFull() {
    if (full == null) return;
    root.removeView(full); full = null;
    web.setVisibility(View.VISIBLE);
    setRequestedOrientation(-1);
    getWindow().clearFlags(1024 | 128);
    getWindow().getDecorView().setSystemUiVisibility(0);
    done.onCustomViewHidden();
  }
  public void onBackPressed() {
    if (full != null) exitFull();
    else if (cover.getVisibility() == View.VISIBLE && web.canGoBack()) { cover.setVisibility(View.GONE); web.goBack(); }
    else if (web.canGoBack()) web.goBack();
    else super.onBackPressed();
  }
  protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); if (dead) b.putString("u", last); else web.saveState(b); }
  protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }
  protected void onResume() { super.onResume(); }
}
