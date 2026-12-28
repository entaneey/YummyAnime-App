package me.ya.app;
import android.net.Uri;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import org.json.JSONObject;

// 1) вход формой сайта через старую версию; 2) на новой те же два нажатия, что делает человек. Пароль не сохраняется.
class Auth implements Runnable {
  interface Result { void status(String s); void captcha(boolean on); void settle(); void done(boolean old, boolean fresh, String error); }
  static final String FILL = "(function(u,p,send){var pw=document.querySelector('input[type=password]');if(!pw||!pw.getClientRects().length)return '';if(!send)return 'p';"
    + "var a=[].slice.call(document.querySelectorAll('input')),n=null;for(var k=a.indexOf(pw)-1;k>=0;k--){var t=a[k].type;if((t==='text'||t==='email')&&a[k].getClientRects().length){n=a[k];break}}if(!n)return 'p';"
    + "var set=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set;[[n,u],[pw,p]].forEach(function(x){set.call(x[0],x[1]);"
    + "x[0].dispatchEvent(new Event('input',{bubbles:true}));x[0].dispatchEvent(new Event('change',{bubbles:true}))});"
    + "var b=[].slice.call(document.querySelectorAll('button,input[type=submit]')).filter(function(e){var s=(e.textContent||e.value||'').trim().toLowerCase();return s==='войти'||s==='войти в аккаунт'})[0];"
    + "setTimeout(function(){if(b)b.click();else if(pw.form)pw.form.requestSubmit()},250);return 'f'})";
  // ответ: in - вошли, pw - открылась форма, c - нажали сами, "x,y" - куда коснуться
  static final String NEW_SITE = "(function(act,click){if(document.readyState!=='complete')return '';var W=innerWidth,H=innerHeight;"
    + "function seen(e){var r=e.getBoundingClientRect();if(!r.width||!r.height)return false;var h=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2);return !!h&&(h===e||e.contains(h))}"
    + "function log(s){try{YaMedia.note('LOGIN '+s)}catch(x){}}"
    + "function go(e,x,y){if(click&&e){e.click();return 'c'}return x+','+y}"
    + "var br=document.elementFromPoint(W*0.9,H-28),tab=br&&(br.closest('a,li,button,[role=button]')||br.parentElement);"
    // вошли: вместо значка человека в правом нижнем углу аватар
    + "if(tab&&!br.closest('a[href$=\"#login\"]')){var m=br.tagName==='IMG'?br:tab.querySelector('img');if(m&&m.src&&m.src.indexOf('.svg')<0)return 'in'}"
    + "var w=document.createTreeWalker(document.body,4),n,enter=null;while(n=w.nextNode()){var s=n.nodeValue.trim();if(s!=='Войти'&&s!=='Выйти')continue;var e=n.parentElement;if(!seen(e))continue;if(s==='Выйти')return 'in';enter=e}"
    + "var pw=document.querySelector('input[type=password]');if(pw&&pw.getClientRects().length)return 'pw';if(!act)return '';"
    + "if(enter){var r=enter.getBoundingClientRect();log('menu '+enter.tagName);return go(enter,r.left+r.width/2,r.top+r.height/2)}"
    + "log('tab '+(br?br.tagName+' '+((tab&&tab.getAttribute('href'))||''):'none'));return go(tab,W*0.9,H-28)})";
  static final String ID = "(function(u,p,send,tg,act){var st=document.getElementById('yacap'),r=document.querySelector('[name=h-captcha-response]');"
    + "var cap=[].some.call(document.querySelectorAll('iframe[src*=hcaptcha]'),function(i){var b=i.getBoundingClientRect();return b.width>200&&b.height>60&&getComputedStyle(i).visibility!=='hidden'});"
    + "if(cap&&!(r&&r.value)){if(!st){st=document.createElement('style');st.id='yacap';st.textContent='html,body{background:transparent!important}body *{visibility:hidden!important}iframe[src*=hcaptcha]{visibility:visible!important}body:before{content:\"\";position:fixed;inset:0;background:rgba(255,255,255,.55)}';document.head.appendChild(st)}return 'cap'}"
    + "if(st)st.remove();var all=[].slice.call(document.querySelectorAll('button,a,[role=button]'));"
    + "if(cap&&r&&r.value&&!window.__yac){window.__yac=1;var go=all.filter(function(e){return e.textContent.trim().toLowerCase()==='войти'})[0];if(go){go.click();return 'solved'}}"
    + "var T=document.body.textContent;if(location.hostname==='auth.yummyid.me'&&(T.indexOf('Завершить все сессии')>=0||T.indexOf('Авторизованные аккаунты')>=0))return 'ok';"
    + "if(location.hostname==='oauth.telegram.org'){var o=all.filter(function(e){var t=e.textContent.toLowerCase();return (e.getAttribute('href')||'').indexOf('tg:')===0||t.indexOf('продолжить с telegram')>=0||t.indexOf('continue with telegram')>=0||t.indexOf('открыть telegram')>=0||t.indexOf('open telegram')>=0})[0];if(!o||!act)return '';var z=o.getBoundingClientRect();return (z.left+z.width/2)+','+(z.top+z.height/2)}"
    + "if(!tg)return " + FILL + "(u,p,send);"
    + "var b=all.filter(function(e){return e.outerHTML.toLowerCase().indexOf('telegram')>=0&&e.getBoundingClientRect().width<120||getComputedStyle(e).backgroundColor==='rgb(0, 136, 204)'})[0];"
    + "if(!b||!act)return '';b.scrollIntoView({block:'center'});var q=b.getBoundingClientRect();return (q.left+q.width/2)+','+(q.top+q.height/2)})";
  private static final String ACCOUNT = "https://auth.yummyid.me/account", TG_FAIL = "Не удалось войти через Telegram: попробуйте вход по логину и паролю";
  private boolean tg, viaId, capt, shown, opened; private int good;
  private static final String OLD = "https://old.yummyani.me/_yummyid/login?return=%2F&lang=ru", NEW = "https://ru.yummyani.me/";
  WebView web; private final String user, pass; private final Result result;
  private int stage, quiet, gen, taps; private long start, sent, tapped, asked, formSince; private boolean stopped, form, filled;

  Auth(WebView w, String u, String p, Result r) { web = w; user = u; pass = p; result = r; tg = u == null; stage = -1; open(ACCOUNT); }
  private void open(String url) {
    gen++; start = SystemClock.uptimeMillis(); tapped = asked = formSince = 0; quiet = 0;
    if (!viaId) result.status(url.equals(ACCOUNT) ? (tg ? "Переходим в telegram…" : "Входим в YummyID…") : "Входим на " + Uri.parse(url).getHost() + "…");
    web.removeCallbacks(this);
    web.loadUrl(url);
    web.postDelayed(this, 300);
  }
  void stop() { stopped = true; web.removeCallbacks(this); }
  private void finish(boolean ok, boolean confirmed, String error) {
    stop();
    captcha(false);
    android.webkit.CookieManager.getInstance().flush();
    result.done(ok, confirmed, error);
  }

  public void run() {
    if (stopped) return;
    web.postDelayed(this, 300);
    final long now = SystemClock.uptimeMillis(); long t = now - start;
    String url = String.valueOf(web.getUrl()), h = String.valueOf(Uri.parse(url).getHost());
    if (stage == -1) { id(now, t, h); return; }
    if (stage == 0) {
      if (h.equals("old.yummyani.me") && !url.contains("_yummyid") && (sent > 0 || t > 3000)) { stage = 1; open(NEW); return; }
      if (sent > 0 && form && now - sent > 12000) { finish(false, false, "Не удалось войти: повторите попытку или проверьте логин и пароль"); return; }
      if (t > 35000) { finish(false, false, "Сайт не ответил. Повторите или нажмите «Пропустить»"); return; }
    } else if (t > 30000) { finish(true, false, null); return; }
    boolean trusted = url.startsWith("https://") && (h.equals("auth.yummyid.me") || h.equals("old.yummyani.me") || h.equals("ru.yummyani.me"));
    if (!trusted || now - asked < 2000) return;
    asked = now;
    final int my = gen;
    String js;
    // на новой версии форму заполняем только если она сама не закрылась за 5 секунд
    boolean useForm = stage == 0 || (!filled && formSince > 0 && now - formSince > 5000);
    if (useForm) {
      boolean send = stage == 0 ? sent == 0 : true;
      js = (h.equals("auth.yummyid.me") ? ID : FILL) + "(" + JSONObject.quote(send && user != null ? user : "") + "," + JSONObject.quote(send && pass != null ? pass : "") + "," + (send && user != null) + (h.equals("auth.yummyid.me") ? ",false,false)" : ")");
    } else js = NEW_SITE + "(" + (now - tapped > 2500 && t > 1500) + "," + (taps % 3 == 2) + ")";
    web.evaluateJavascript(js, new ValueCallback<String>() {
      public void onReceiveValue(String v) { if (!stopped && my == gen) answer(String.valueOf(v).replace("\"", "")); }
    });
  }
  void openedTelegram() { if (tg && !opened) { opened = true; result.status("Ждём подтверждение…"); } }
  private void planB() {
    if (tg) { finish(false, false, TG_FAIL); return; }
    captcha(false); gen++; stage = 0; sent = 0; web.removeCallbacks(this);
    result.status("Не получается… План Б!");
    web.postDelayed(new Runnable() { public void run() { if (!stopped) open(OLD); } }, 1200);
  }
  private void captcha(boolean on) { if (capt != on) { capt = on; result.captcha(on); } }
  private void id(long now, long t, String h) {
    if (sent > 0 && form && !capt && now - sent > 12000) { finish(false, false, "Не удалось войти: повторите попытку или проверьте логин и пароль"); return; }
    if (tg) {
      if (t > 150000) { finish(false, false, TG_FAIL); return; }
      if (!opened && t > 40000) { finish(false, false, TG_FAIL); return; }
    } else if (!capt && ((sent == 0 && t > 14000) || t > 40000)) { planB(); return; }
    if (!(h.endsWith("yummyid.me") || h.endsWith("telegram.org")) || now - asked < 1500) return;
    asked = now;
    final boolean send = sent == 0 && !tg;
    final int my = gen;
    web.evaluateJavascript(ID + "(" + JSONObject.quote(send ? user : "") + "," + JSONObject.quote(send ? pass : "") + "," + send + "," + tg + "," + (!opened && now - tapped > 4000 && t > 2000) + ")", new ValueCallback<String>() {
      public void onReceiveValue(String v) { if (!stopped && my == gen) answer(String.valueOf(v).replace("\"", "")); }
    });
  }
  private void answer(String v) {
    asked = 0;
    final long now = SystemClock.uptimeMillis();
    if (v.equals("cap")) { captcha(true); start = now; if (sent > 0) sent = now; return; }
    if (capt) captcha(false);
    if (v.equals("solved")) { sent = now; return; }
    
    good = v.equals("ok") ? good + 1 : 0;
    if (stage == -1 && good >= 2) { viaId = true; stage = 0; sent = 0; form = false; result.settle(); open(OLD); return; }
    if (v.equals("f")) { sent = now; if (stage == 1) { filled = true; formSince = 0; } }
    form = v.equals("f") || v.equals("p");
    if (v.equals("pw")) { if (formSince == 0) formSince = now; } else if (stage == 1) formSince = 0;
    quiet = v.equals("in") ? quiet + 1 : 0;
    if (stage == 1 && quiet >= 4) { finish(true, true, null); return; }
    if (v.equals("c")) { tapped = now; taps++; return; }
    int c = v.indexOf(',');
    if (c > 0) {
      tapped = now; taps++;
      float k = web.getScale();
      final float x = Float.parseFloat(v.substring(0, c)) * k, y = Float.parseFloat(v.substring(c + 1)) * k;
      touch(now, MotionEvent.ACTION_DOWN, x, y);
      web.postDelayed(new Runnable() { public void run() { touch(now, MotionEvent.ACTION_UP, x, y); } }, 80);
    }
  }
  private void touch(long down, int action, float x, float y) {
    MotionEvent e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
    e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
    web.dispatchTouchEvent(e);
    e.recycle();
  }
}
