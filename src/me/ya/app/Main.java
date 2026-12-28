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
  int top;
  void edgeToEdge() {
    if (android.os.Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    else getWindow().getDecorView().setSystemUiVisibility(1280);
    root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
      public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
        int t, left = 0, right = 0, bottom;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
          android.graphics.Insets b = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
          t = b.top; left = b.left; right = b.right;
          bottom = Math.max(b.bottom, in.getInsets(WindowInsets.Type.ime()).bottom);
        } else {
          t = in.getSystemWindowInsetTop();
          bottom = in.getSystemWindowInsetBottom();
        }
        if (full != null) v.setPadding(0, 0, 0, 0); else v.setPadding(left, 0, right, bottom);
        if (t != top && full == null) { top = t; pad(web); }
        return in;
      }
    });
  }
  // в начале страницы оставляем место под часы и значки, при прокрутке контент уходит под них
  void underBar(String url) {
    FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) web.getLayoutParams();
    int t = String.valueOf(Uri.parse(url).getHost()).endsWith("yummyid.me") ? top : 0;
    if (lp.topMargin != t) { lp.topMargin = t; web.setLayoutParams(lp); }
  }
  void pad(WebView v) {
    underBar(String.valueOf(v.getUrl()));
    int n = Math.round(top / (getResources().getDisplayMetrics().density * 0.9f));
    v.evaluateJavascript("(function(n){if(location.hostname.indexOf('yummyid.me')>=0)n=0;window.__yan=n;var s=document.getElementById('yasafe');if(!s){s=document.createElement('style');s.id='yasafe';(document.head||document.documentElement).appendChild(s)}"
        + "s.textContent='body{padding-top:'+n+'px!important}';if(location.hostname!=='ru.yummyani.me'){var a=document.querySelectorAll('header,nav,[class*=eader]');for(var i=0;i<a.length;i++){var e=a[i],c=getComputedStyle(e);"
        + "if(n>0&&(c.position==='fixed'||c.position==='sticky')&&c.top==='0px'&&e.offsetHeight<200)e.style.setProperty('top',n+'px','important')}return}"
        + "if(window.__yabar)return;window.__yabar=1;var until=0,run=false,list=[];"
        + "function find(){var n=window.__yan;if(!n)return;[0.3,0.6,0.92].forEach(function(f){var e=document.elementFromPoint(innerWidth*f,Math.min(8,n-1));"
        + "while(e&&e!==document.body&&e!==document.documentElement){var p=getComputedStyle(e).position;if(p==='fixed'||p==='sticky'){"
        + "if(e.offsetHeight<220&&e.offsetWidth>innerWidth*0.8&&list.indexOf(e)<0){list.push(e);try{YaMedia.note('BAR '+e.tagName+' '+e.className+' '+p)}catch(x){}}return}e=e.parentElement}})}"
        + "function paint(e){var q=[e].concat([].slice.call(e.querySelectorAll('*:not(.yafill)'),0,12));for(var i=0;i<q.length;i++){var c=getComputedStyle(q[i]);"
        + "if(c.backgroundImage!=='none'||(c.backgroundColor!=='rgba(0, 0, 0, 0)'&&c.backgroundColor!=='transparent'))return c}return getComputedStyle(e)}"
        + "function bar(){find();var n=window.__yan;list=list.filter(function(e){return e.isConnected});list.forEach(function(e){var cs=getComputedStyle(e),p=cs.position;"
        + "if(p==='fixed')e.style.setProperty('margin-top',n+'px','important');else if(p==='sticky')e.style.setProperty('top',n+'px','important');else{e.style.marginTop='';e.style.translate='';e.__dy=0;var x=e.querySelector(':scope>.yafill');if(x)x.remove();return}"
        + "if(cs.transitionProperty==='all')e.style.transitionProperty='transform,top,opacity,visibility';"
        + "var r=e.getBoundingClientRect(),old=e.__dy||0;e.__h=Math.max(e.__h||0,e.offsetHeight);var h=e.__h||1,k=Math.max(0,Math.min(1,(r.bottom+old-n)/h));"
        + "var dy=(1-k)*n;e.__dy=dy;e.style.translate=dy?'0px '+(-dy)+'px':'';e.style.clipPath=k<=0.01?'inset(100% 0 0 0)':'';"
        + "var f=e.querySelector(':scope>.yafill');if(!f){f=document.createElement('div');f.className='yafill';e.appendChild(f)}if(cs.overflow!=='visible')e.style.overflow='visible';"
        + "var b=paint(e);f.style.cssText='position:absolute;left:0;right:0;pointer-events:none;z-index:-1;top:'+(-n)+'px;height:'+(n+e.clientHeight)+'px';"
        + "f.style.backgroundColor=b.backgroundColor==='rgba(0, 0, 0, 0)'?'#333':b.backgroundColor;f.style.backgroundImage=b.backgroundImage;f.style.backgroundSize=b.backgroundSize;f.style.backgroundRepeat=b.backgroundRepeat;f.style.backgroundPosition='0px '+n+'px'})}"
        + "function loop(){bar();if(Date.now()<until)requestAnimationFrame(loop);else run=false}"
        + "function kick(){until=Date.now()+900;if(!run){run=true;requestAnimationFrame(loop)}}addEventListener('scroll',kick,true);addEventListener('touchend',kick,true);setInterval(bar,300);kick()})(" + n + ")", null);
  }
  Login login; Auth auth2; boolean signing, forget; int fails; long failAt;
  void enterSite(Bundle b) {
    final android.content.SharedPreferences prefs = getSharedPreferences("app", 0);
    String site = prefs.getString("site", null);
    if (site != null) {
      HOME = last = site;
      if (b == null || web.restoreState(b) == null) web.loadUrl(b != null && b.getString("u") != null ? b.getString("u") : HOME);
      if (!Offline.online(this)) { web.stopLoading(); offline(); }
      return;
    }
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
    addUnderSplash(setup[0]);
  }
  void addUnderSplash(View v) {
    int i = splash == null ? -1 : root.indexOfChild(splash);
    root.addView(v, i < 0 ? root.getChildCount() : i);
    if (splash != null) splash.ready = true;
  }
  void askLogin() {
    login = new Login(this, new Login.Done() {
      public void submit(String u, String p) {
        if (!Offline.online(Main.this)) { login.busy(false, "Нет соединения с интернетом"); return; }
        ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(login.getWindowToken(), 0);
        start(u, p);
      }
      public void telegram() { if (Offline.online(Main.this)) start(null, null); else login.busy(false, "Нет соединения с интернетом"); }
      public void skip() { closeLogin(); }
    });
    addUnderSplash(login);
  }
  WebView popup;
  void start(String u, String p) {
        login.busy(true, "Входим…"); web.getSettings().setSupportMultipleWindows(true); web.getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        signing = true; Net.off = true;
        auth2 = new Auth(web, u, p, new Auth.Result() {
          public void status(String s) { login.busy(true, s); }
          public void captcha(boolean on) {
            if (on) { web.setBackgroundColor(0); web.setAlpha(1); web.setScaleX(1); web.setScaleY(1); web.setVisibility(View.VISIBLE); web.bringToFront(); }
            else { login.bringToFront(); web.setBackgroundColor(0xFF242424); }
          }
          public void settle() { closePopup(); }
          public void done(boolean ok, boolean fresh, String error) {
            signing = false; Net.off = false; endPopups(); login.bringToFront();
            if (!ok) { web.stopLoading(); cover.setVisibility(View.GONE); login.busy(false, error); return; }
            if (!fresh) toast("На новой версии нажмите «Войти» один раз");
            login.busy(true, "Успешно!");
            login.postDelayed(new Runnable() { public void run() { closeLogin(); } }, 900);
          }
        });
  }
  void endPopups() {
    closePopup();
    web.getSettings().setSupportMultipleWindows(false); web.getSettings().setJavaScriptCanOpenWindowsAutomatically(false);
  }
  void closePopup() {
    if (popup == null) return;
    root.removeView(popup); popup.destroy(); popup = null;
    if (auth2 != null) auth2.web = web;
  }
  boolean telegram(Uri u) {
    if (!"tg".equals(u.getScheme()) && !"t.me".equals(u.getHost())) return false;
    try { startActivity(new Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    catch (ActivityNotFoundException e) { toast("Приложение Telegram не найдено"); return true; }
    if (auth2 != null) auth2.openedTelegram();
    return true;
  }
  void closeLogin() {
    getSharedPreferences("app", 0).edit().putBoolean("auth", true).apply();
    web.stopLoading(); web.removeCallbacks(watchdog); cover.setVisibility(View.GONE);
    root.removeView(login);
    forget = true;
    web.setVisibility(View.INVISIBLE);
    enterSite(null);
  }
  void netFailed() {}
  String navPath = "";
  static String page(String url) { Uri u = Uri.parse(url); return u.getHost() + u.getPath(); }
  void cutout(boolean on) {
    if (android.os.Build.VERSION.SDK_INT >= 28) {
      WindowManager.LayoutParams lp = getWindow().getAttributes();
      lp.layoutInDisplayCutoutMode = !on ? 0 : android.os.Build.VERSION.SDK_INT >= 30 ? 3 : 1;
      getWindow().setAttributes(lp);
    }
    root.requestApplyInsets();
  }
  void oldButton(WebView v) {
    v.evaluateJavascript("(function(){if(location.hostname!=='ru.yummyani.me'||window.__yaold)return;window.__yaold=1;"
        + "var SVG='<svg viewBox=\"0 0 24 24\" width=\"1.2em\" height=\"1.2em\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.4\"><path d=\"M4 12a8 8 0 1 0 2.5-5.8M4 3v4h4M12 8v4l3 2\"/></svg>';"
        + "function menu(e){for(var p=e,k=0;p&&p!==document.body&&k<7;p=p.parentElement,k++){var t=p.textContent;if(t.indexOf('права защищены')>=0||t.indexOf('Информация')>=0)return false;"
        + "if(t.indexOf('Настройки')>=0&&t.indexOf('Тема')>=0)return t.length<600}return false}"
        + "function add(){if(!document.body)return;var w=document.createTreeWalker(document.body,4),x,found=[];while(x=w.nextNode())if(x.nodeValue.indexOf('Выбрать язык')>=0)found.push(x.parentElement);"
        + "found.forEach(function(l){if(!l.getClientRects().length||l.closest('.yaold,footer')||!menu(l))return;var e=l;while(e.parentElement&&e.parentElement.textContent.indexOf('Тема')<0)e=e.parentElement;"
        + "var g=e.parentElement;if(!g||g.querySelector('.yaold'))return;var r=null;[].forEach.call(g.children,function(q){if(q.textContent.indexOf('Тема')>=0)r=q});"
        + "var c=e.cloneNode(true);c.removeAttribute('id');c.classList.add('yaold');var tw=document.createTreeWalker(c,4),n;while(n=tw.nextNode())n.nodeValue=n.nodeValue.replace('Выбрать язык','Старый дизайн');"
        + "var icon=r&&r.querySelector('svg,i,img'),a=c.querySelectorAll('svg,i,img,picture');for(var k=0;k<a.length;k++){if(k===0){if(icon)a[k].replaceWith(icon.cloneNode(true));else a[k].outerHTML=SVG}else a[k].remove()}"
        + "c.removeAttribute('href');[].forEach.call(c.querySelectorAll('a'),function(q){q.removeAttribute('href')});c.style.cursor='pointer';"
        + "c.addEventListener('click',function(v){v.preventDefault();v.stopPropagation();location.href='https://old.yummyani.me/'},true);g.insertBefore(c,e.nextSibling);try{YaMedia.note('MENU ok')}catch(z){}})}"
        + "setInterval(add,300)})()", null);
  }
  void extras(WebView v) {
    v.evaluateJavascript(("(function(){if(window.__yax||location.hostname.indexOf('yummyani.me')<0)return;window.__yax=1;var NEW=location.hostname==='ru.yummyani.me';"
        + "var LINK='<svg viewBox=\"0 0 24 24\" width=\"22\" height=\"22\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\"><path d=\"M10 14a4.5 4.5 0 0 0 6.4 0l3-3a4.5 4.5 0 0 0-6.4-6.4l-1.2 1.2M14 10a4.5 4.5 0 0 0-6.4 0l-3 3A4.5 4.5 0 0 0 11 19.400l1.2-1.200\"/></svg>';"
        + "function item(){return location.pathname.indexOf('/catalog/item/')>=0}function copy(v){v.preventDefault();v.stopPropagation();try{YaMedia.copy(location.origin+location.pathname)}catch(x){}}"
        + "function fixed(e){for(;e&&e!==document.body;e=e.parentElement)if(getComputedStyle(e).position==='fixed')return true;return false}"
        + "function menu(){var w=document.createTreeWalker(document.body,4),t;while(t=w.nextNode()){if(t.nodeValue.trim()!=='Информация о сайте')continue;var e=t.parentElement;if(e.closest('footer'))continue;"
        + "while(e.parentElement&&e.parentElement.textContent.indexOf('Видеоблоги')<0)e=e.parentElement;var g=e.parentElement;if(!g||g.querySelector('.yanew')||g.textContent.length>300||!fixed(g))continue;"
        + "var c=e.cloneNode(true);c.removeAttribute('id');c.classList.add('yanew');var tw=document.createTreeWalker(c,4),n;while(n=tw.nextNode())n.nodeValue=n.nodeValue.replace('Информация о сайте','Новый дизайн');"
        + "[c].concat([].slice.call(c.querySelectorAll('a'))).forEach(function(a){a.removeAttribute('href')});c.style.cursor='pointer';"
        + "c.addEventListener('click',function(v){v.preventDefault();v.stopPropagation();location.href='https://ru.yummyani.me/'},true);g.appendChild(c)}}"
        + "function oldBtn(){if(!item()||document.querySelector('.yacopy'))return;var q=document.querySelector('[class*=qrcode],[class*=qr-code],[data-icon=qrcode],[title*=QR],[title*=qr]'),b=q&&(q.closest('a,button,[role=button]')||(q.children.length?q:q.parentElement));"
        + "if(!b){var all=document.querySelectorAll('div,ul');for(var i=0;i<all.length&&!b;i++){var k=all[i].children;if(k.length!==5)continue;var r=k[0].getBoundingClientRect(),s=k[1].getBoundingClientRect();"
        + "if(r.width>25&&r.width<70&&Math.abs(r.width-r.height)<12&&Math.abs(r.left-s.left)<3&&s.top>r.bottom-1)b=k[1]}}if(!b)return;"
        + "try{YaMedia.note('QR '+b.outerHTML.slice(0,160))}catch(x){}var c=b.cloneNode(false);[].slice.call(c.attributes).forEach(function(a){if(a.name!=='class'&&a.name!=='style')c.removeAttribute(a.name)});"
        + "c.className=String(c.className).split(' ').filter(function(n){return n.toLowerCase().indexOf('qr')<0}).join(' ')+' yacopy';c.innerHTML=LINK;c.title='Скопировать ссылку';"
        + "var bs=getComputedStyle(b);c.style.display=bs.display==='inline'?'inline-flex':bs.display;c.style.alignItems='center';c.style.justifyContent='center';c.style.width=bs.width;c.style.height=bs.height;c.style.cursor='pointer';"
        + "c.addEventListener('click',copy);b.parentNode.insertBefore(c,b);b.style.setProperty('display','none','important')}"
        + "function newBtn(){var old=document.getElementById('yashare');if(!item()){if(old)old.remove();return}if(old&&old.__p===location.pathname)return;if(old)old.remove();"
        + "var W=innerWidth,m=[].filter.call(document.images,function(i){var r=i.getBoundingClientRect();return r.width>W*0.35&&r.width<W*0.85&&r.height>r.width&&Math.abs(r.left+r.width/2-W/2)<30&&r.top+scrollY<700})[0];if(!m)return;"
        + "var p=m.parentElement;while(p.parentElement&&p.offsetWidth<W*0.95)p=p.parentElement;if(getComputedStyle(p).position==='static')p.style.position='relative';"
        + "var c=document.createElement('div');c.id='yashare';c.__p=location.pathname;c.innerHTML=LINK;c.title='Скопировать ссылку';"
        + "c.style.cssText='position:absolute;top:12px;right:12px;width:40px;height:40px;border-radius:6px;background:rgba(51,51,51,0.78);color:#fff;display:flex;align-items:center;justify-content:center;z-index:5;cursor:pointer';"
        + "c.addEventListener('click',copy);p.appendChild(c)}"
        + "function go(){location.href='https://auth.yummyid.me/account'}"
        + "function about(){var o=document.createElement('div');o.style.cssText='position:fixed;inset:0;background:rgba(0,0,0,.55);z-index:2147483646';"
        + "o.innerHTML='<div style=\"position:absolute;left:6%;right:6%;top:18%;background:#2b2b2b;color:#fff;border-radius:8px;padding:22px 16px;text-align:center;font:15px/1.35 sans-serif;transition:transform .35s;transform:translateY(-180%)\">"
        + "<div style=\"font-size:24px;margin-bottom:16px\">Приложение YummyAnime</div><p>Это неофициальное приложение от<br>фанатского проекта YummyAnime-App.</p><p style=\"margin-top:14px\">Приложение служит оболочкой для 2-х версий сайта YummyAnime и дополняет его некоторыми небольшими улучшениями. Внутри открывается сам сайт, поэтому изменения его дизайна и функций появляются и в приложении.</p>"
        + "<p style=\"margin-top:14px\">Обновления приложения не приходят по воздуху. Если выйдет новая версия приложения и вам нужно обновиться, то скачайте новый APK файл с GitHub и установите приложение поверх старой версии.</p>"
        + "<div style=\"display:flex;justify-content:center;gap:24px;margin:20px 0\"><button data-u=\"https://github.com/entaneey/YummyAnime-App\" style=\"background:#181717\"><img src=\"data:image/png;base64,GHLOGO\">Проект на GitHub</button>"
        + "<button data-u=\"https://discord.gg/dcVJzfDwBg\" style=\"background:#5865F2\"><img src=\"data:image/png;base64,DCLOGO\"><span>Discord-сервер<small style=\"font-size:9px;white-space:nowrap;display:block\">сервер поддержки</small></span></button></div><button data-x style=\"background:#ff6766\">Закрыть</button></div>';"
        + "[].forEach.call(o.querySelectorAll('button'),function(b){b.style.cssText+=';border:0;border-radius:6px;color:#fff;padding:9px 14px;font-size:14px;display:inline-flex;align-items:center;gap:7px'});"
        + "[].forEach.call(o.querySelectorAll('img'),function(i){i.style.cssText='width:20px;height:20px;object-fit:contain;background:none!important;border:0!important;border-radius:0!important;box-shadow:none!important;padding:0!important;filter:none!important'});"
        + "document.body.appendChild(o);var p=o.firstChild;setTimeout(function(){p.style.transform='translateY(0)'},30);"
        + "o.addEventListener('click',function(v){v.stopPropagation();var b=v.target.closest('button');if(b&&b.dataset.u){location.href=b.dataset.u;return}if(v.target===o||b){p.style.transform='translateY(-180%)';setTimeout(function(){o.remove()},350)}},true)}"
        + "var INFO='<circle cx=\"12\" cy=\"12\" r=\"9\"/><path d=\"M12 11v6M12 7v.5\"/>';"
        + "function icon(c,src){var a=c.querySelector('svg,i,img');if(!a)return;if(src){if(a.tagName.toLowerCase()==='svg'&&src.tagName.toLowerCase()==='svg'){a.setAttribute('viewBox',src.getAttribute('viewBox')||'0 0 24 24');a.innerHTML=src.innerHTML}else a.replaceWith(src.cloneNode(true));return}"
        + "var g='viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\"';if(a.tagName.toLowerCase()==='svg'){a.setAttribute('viewBox','0 0 24 24');a.innerHTML='<g '+g.slice(20)+'>'+INFO+'</g>'}else a.innerHTML='<svg width=\"1em\" height=\"1em\" '+g+'>'+INFO+'</svg>'}"
        + "function row(label,list){var w=document.createTreeWalker(document.body,4),t,out=null;while(t=w.nextNode()){var e=t.parentElement;if(t.nodeValue.trim()!==label||e.closest('footer,.yax')||!e.getClientRects().length)continue;"
        + "while(e.parentElement&&e.parentElement.textContent.indexOf(list)<0)e=e.parentElement;if(e.parentElement&&e.parentElement.textContent.length<400)out=e}return out}"
        + "function copyRow(src,label,fn){var c=src.cloneNode(true);c.removeAttribute('id');c.classList.add('yax');var w=document.createTreeWalker(c,4),t,first=true;while(t=w.nextNode())if(t.nodeValue.trim()){t.nodeValue=first?label:'';first=false}"
        + "[c].concat([].slice.call(c.querySelectorAll('a'))).forEach(function(q){q.removeAttribute('href')});c.style.cursor='pointer';"
        + "c.addEventListener('click',function(v){v.preventDefault();v.stopPropagation();fn()},true);return c}"
        + "function items(){if(NEW){var k=row('Управление аккаунтом','Выйти');if(k&&!k.parentElement.querySelector('.yainfo')){window.__yash=k.querySelector('svg,i,img');var x=copyRow(k,'Информация о приложении',about);icon(x,null);x.classList.add('yainfo');k.parentElement.insertBefore(x,k);k.style.setProperty('display','none','important')}}"
        + "var p=row('Профиль',NEW?'Сообщения':'Новости');if(p&&!p.parentElement.querySelector('.yaid')){var y=copyRow(p,'YummyID',go);if(NEW&&window.__yash)icon(y,window.__yash);y.classList.add('yaid');p.parentElement.insertBefore(y,p.nextSibling)}"
        + "if(!NEW)"
        + "{var s=row('Информация о сайте','Новости');if(s&&!s.parentElement.querySelector('.yainfo')){var z=copyRow(s,'Инфо о приложении',about);z.classList.add('yainfo');s.parentElement.insertBefore(z,s.nextSibling)}}}"
        + "setInterval(function(){if(!document.body)return;if(NEW)newBtn();else{menu();oldBtn()}items()},500)})()").replace("GHLOGO", asset("gh.png")).replace("DCLOGO", asset("dc.png")), null);
  }
  void tidy(WebView v) {
    v.evaluateJavascript("(function(){if(window.__yat||location.hostname.indexOf('yummyani.me')<0)return;window.__yat=1;var NEW=location.hostname==='ru.yummyani.me';"
        + "function off(e){e.style.setProperty('display','none','important')}function keep(e){return !!e.querySelector('video,textarea,input,select,iframe')||/^(VIDEO|TEXTAREA|INPUT|SELECT|IFRAME)$/.test(e.tagName)}"
        // только сам заголовок, его обёртки с тем же текстом и следующие за ним блоки без текста
        + "function faq(){var w=document.createTreeWalker(document.body,4),t;while(t=w.nextNode()){var s=t.nodeValue.trim();if(s.indexOf('FAQ по проблемам')!==0||s.length>50)continue;var e=t.parentElement;if(e.__done)continue;"
        + "while(e.parentElement&&e.parentElement!==document.body&&e.parentElement.textContent.trim()===s&&!keep(e.parentElement))e=e.parentElement;e.__done=t.parentElement.__done=1;"
        + "for(var x=e.nextElementSibling;x&&!x.textContent.trim()&&!keep(x);x=x.nextElementSibling)off(x);off(e)}}"
        + "function player(f){return /kodik|yummy|alloha|aksor|youtu|iframeCVH|sibnet|vk/i.test(f.src||'')}"
        + "function empty(e){if(e.offsetHeight<40||(e.innerText||'').trim().length>0)return false;if(e.querySelector('video,textarea,input,select,svg,canvas'))return false;"
        + "if([].some.call(e.querySelectorAll('img'),function(i){return i.offsetHeight>20&&i.offsetWidth>20}))return false;return ![].some.call(e.querySelectorAll('iframe'),player)&&!(e.tagName==='IFRAME'&&player(e))}"
        + "function tail(e){for(var c=e.lastElementChild;c;c=c.previousElementSibling){if(c.offsetHeight===0)continue;if(empty(c)){off(c);continue}tail(c);break}}"
        + "function gap(){if(location.pathname.indexOf('/catalog/item/')<0)return;var w=document.createTreeWalker(document.body,4),t,tabs=null;while(t=w.nextNode()){if(t.nodeValue.trim().toLowerCase()!=='рецензии')continue;"
        + "var e=t.parentElement;while(e&&e.textContent.toLowerCase().indexOf('комментарии')<0)e=e.parentElement;if(e&&e.offsetHeight){tabs=e;break}}if(!tabs)return;"
        + "for(var a=tabs,k=0;a&&a!==document.body&&k<6;a=a.parentElement,k++){for(var p=a.previousElementSibling;p;p=p.previousElementSibling){if(p.offsetHeight===0)continue;"
        + "if(empty(p)){try{YaMedia.note('GAP '+p.outerHTML.slice(0,160))}catch(x){}off(p);continue}p.style.minHeight='0';tail(p);return}}}"
        + "function stripe(){var a=document.body.getElementsByTagName('*');for(var i=0;i<a.length;i++){var e=a[i],h=e.offsetHeight;if(!h||h>6)continue;var p=getComputedStyle(e).position;"
        + "if((p==='fixed'||p==='sticky')&&e.getBoundingClientRect().top<3)off(e)}}"
        + "if(NEW){var st=document.createElement('style');st.textContent='.nuxt-loading-indicator{display:none!important}';(document.head||document.documentElement).appendChild(st)}"
        + "function junk(e){var t=e.textContent.trim();if(e.querySelector('textarea,input,video,select')||[].some.call(e.querySelectorAll('iframe'),player)||(e.tagName==='IFRAME'&&player(e)))return false;"
        + "return t.indexOf('FAQ по проблемам')===0&&t.length<60||!t&&(e.offsetHeight>60)}"
        + "function between(){if(location.pathname.indexOf('/catalog/item/')<0)return;var f=[].filter.call(document.querySelectorAll('iframe'),function(x){return player(x)&&x.offsetHeight>100})[0];if(!f)return;"
        + "var tabs=null,w=document.createTreeWalker(document.body,4),t;while(t=w.nextNode()){if(t.nodeValue.trim().toLowerCase()!=='рецензии')continue;var e=t.parentElement;while(e&&e.textContent.toLowerCase().indexOf('комментарии')<0)e=e.parentElement;if(e&&e.offsetHeight){tabs=e;break}}if(!tabs)return;"
        + "var L=f.parentElement;while(L&&!L.contains(tabs))L=L.parentElement;if(!L)return;"
        + "for(var a=f;a!==L;a=a.parentElement){for(var x=a.nextElementSibling;x&&!x.contains(tabs);x=x.nextElementSibling)if(junk(x))off(x);if(a!==f){a.style.minHeight='0';a.style.marginBottom='0'}}"
        + "for(var b=tabs;b!==L;b=b.parentElement){for(var y=b.previousElementSibling;y&&!y.contains(f);y=y.previousElementSibling)if(junk(y))off(y);b.style.marginTop='8px'}}"
        + "function run(){if(!document.body)return;between();if(NEW){gap();stripe()}else faq()}setInterval(run,700);run()})()", null);
  }
  String asset(String name) {
    try (java.io.InputStream in = getAssets().open(name)) {
      java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
      byte[] b = new byte[4096];
      for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
      return android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.NO_WRAP);
    } catch (java.io.IOException e) { return ""; }
  }
  void pull(WebView v) {
    v.evaluateJavascript("(function(){if(window.__yap||!/yummy(ani|id)[.]me$/.test(location.hostname))return;window.__yap=1;var y0=null,x0=0,s0=0,d=0,el=null,why='';"
        + "function note(s){try{YaMedia.note(s)}catch(x){}}function top(){return scrollY<1&&document.body.scrollTop<1}"
        // мешают только открытое поверх меню и прокручиваемый список: у слайдеров с overflow:hidden тоже бывает scrollTop
        + "function busy(e){for(;e&&e!==document.body&&e!==document.documentElement;e=e.parentElement){var s=getComputedStyle(e);if(s.position==='fixed'||(e.scrollTop>0&&/auto|scroll/.test(s.overflowY)))return e}return null}"
        + "function make(){el=document.createElement('div');el.style.cssText='position:fixed;left:50%;margin-left:-19px;top:-46px;width:38px;height:38px;border-radius:50%;background:#2b2b2b;box-shadow:0 2px 8px #0008;z-index:2147483647;display:flex;align-items:center;justify-content:center';"
        + "el.innerHTML='<div style=\"width:18px;height:18px;border-radius:50%;border:3px solid #ff6766;border-top-color:transparent\"></div>';document.body.appendChild(el)}"
        + "function cancel(){y0=null;why='';if(el)el.style.top='-46px'}"
        + "function down(x,y,t){cancel();s0=y;x0=x;d=0;if(!top())return;var b=busy(t);if(b)why=b.tagName+' '+String(b.className).slice(0,60);else y0=y}"
        + "function move(x,y){if(y0===null)return;var dy=y-y0;if(!top()||Math.abs(x-x0)>Math.abs(dy)){d=0;if(el)el.style.top='-46px';return}d=Math.max(0,dy);if(d<10)return;if(!el||!el.isConnected)make();var p=Math.min(d/2,110);el.style.transition='';el.style.top=(p-46+(window.__yan||0))+'px';el.firstChild.style.transform='rotate('+d*2+'deg)'}"
        + "function up(y){if(why&&y-s0>160)note('PULL busy '+why);why='';if(!el||y0===null){y0=null;return}y0=null;el.style.transition='top .2s';if(d<160){el.style.top='-46px';return}note('PULL reload');el.style.top=((window.__yan||0)+24)+'px';if(el.firstChild.animate)el.firstChild.animate([{transform:'rotate(0deg)'},{transform:'rotate(360deg)'}],{duration:700,iterations:Infinity});setTimeout(function(){location.reload()},150)}"
        // перехват на этапе capture: слайдеры сайта не пропускают касания дальше себя
        + "var C={capture:true,passive:true};"
        + "addEventListener('touchstart',function(e){var t=e.touches[0];if(e.touches.length===1)down(t.clientX,t.clientY,e.target);else cancel()},C);"
        + "addEventListener('touchmove',function(e){var t=e.touches[0];move(t.clientX,t.clientY)},C);"
        + "addEventListener('touchend',function(e){up(e.changedTouches[0].clientY)},C);addEventListener('touchcancel',cancel,C);"
        // слайдер на главной может быть фреймом: касания из него присылает Net.HOOK
        + "addEventListener('message',function(e){if(e.origin!=='https://static.yani.tv'||String(e.data).indexOf('yapull:')!==0)return;var a=e.data.split(':'),x=+a[2],y=+a[3];"
        + "if(a[1]==='start')down(x,y,[].filter.call(document.querySelectorAll('iframe'),function(f){return f.contentWindow===e.source})[0]);else if(a[1]==='move')move(x,y);else if(a[1]==='end')up(y);else cancel()});"
        + "if(location.hostname==='auth.yummyid.me')setInterval(function(){var w=document.createTreeWalker(document.body,4),t;while(t=w.nextNode()){var e=t.parentElement;if(t.nodeValue.trim()!=='PassKey'||e.querySelector('.yapk'))continue;var s=document.createElement('span');s.className='yapk';s.textContent='недоступно в приложении';s.style.cssText='margin-left:8px;font-size:12px;font-weight:400;opacity:.55;white-space:nowrap';e.appendChild(s)}},700)})()", null);
  }
  void tune(WebView v) {
    pull(v);
    tidy(v);
    extras(v);
    oldButton(v);
    pad(v);
    v.evaluateJavascript(Net.HOOK + "(function(){if(!document.head)return;var m=document.querySelector('meta[name=viewport]')||document.head.appendChild(document.createElement('meta'));m.name='viewport';m.content='width='+Math.round(screen.width/0.9)+', user-scalable=no'})()", null);
    v.evaluateJavascript("(function(){if(window.__yaw)return;window.__yaw=1;var sig='';"
        + "function watch(){if(document.fullscreenElement)return;var f=document.querySelectorAll('iframe'),l=[];"
        + "for(var i=0;i<f.length;i++)if(f[i].offsetWidth>200&&f[i].offsetHeight>120)l.push(f[i].src);var s=l.join('|'),q=s.toLowerCase(),nm=q.indexOf('yummyplayer')>=0?'Yummy':q.indexOf('kodik')>=0?'Kodik':q.indexOf('cvh')>=0?'CVH':q.indexOf('alloha')>=0?'Alloha':q.indexOf('aksor')>=0?'Aksor':q.indexOf('youtu')>=0?'YouTube':'';"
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
    new android.app.AlertDialog.Builder(this).setTitle("Журнал плеера · 1.0 (сборка 18)").setMessage(t.length() == 0 ? "Пока пусто: сначала запустите видео" : t)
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
      r.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_PICTURES, "YummyAnime/" + System.currentTimeMillis() + "_" + name);
      ((android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
      android.widget.Toast.makeText(this, "Скачиваю в Pictures/YummyAnime", 0).show();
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
    cover.busy(false);
    cover.setVisibility(View.VISIBLE);
    if (splash != null) splash.ready = true;
  }
  long retried;
  void retry() {
    cover.busy(true);
    probe(new Runnable() { public void run() {
      soft = true; retried = System.currentTimeMillis();
      web.removeCallbacks(watchdog);
      if (last.equals(web.getUrl())) web.reload(); else web.loadUrl(last);
      web.postDelayed(watchdog, 15000);
    } });
  }
  long probed;
  void probe(final Runnable ok) {
    final String url = HOME + "favicon.svg";
    new Thread() { public void run() {
      boolean good = false;
      // две попытки: сразу после разворачивания сеть может ещё не проснуться
      for (int i = 0; i < 2 && !good; i++) {
        try {
          if (i > 0) Thread.sleep(2000);
          java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
          c.setConnectTimeout(6000); c.setReadTimeout(6000); c.setUseCaches(false); c.setRequestMethod("HEAD");
          good = c.getResponseCode() > 0;
          c.disconnect();
        } catch (Exception e) {}
      }
      final boolean g = good;
      runOnUiThread(new Runnable() { public void run() {
        if (!g) { if (full == null && !signing) offline(); return; }
        probed = System.currentTimeMillis();
        if (ok != null) ok.run();
      } });
    } }.start();
  }
  void verify() { if (System.currentTimeMillis() - probed > 3000) probe(null); }
  void stopPlayer() {
    owner = "";
    PlayerService.frame = "";
    PlayerService.playing = false; PlayerService.pos = 0; PlayerService.dur = 0;
    if (PlayerService.me != null) stopService(new Intent(this, PlayerService.class));
  }
  public class Media {
    @JavascriptInterface public String cmd() { return pending; }
    @JavascriptInterface public void copy(final String link) {
      final Uri u = Uri.parse(link);
      if (!"https".equals(u.getScheme()) || !ours(u.getHost())) return;
      runOnUiThread(new Runnable() { public void run() {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Ссылка на аниме", link));
        toast("Ссылка скопирована");
      } });
    }
    @JavascriptInterface public boolean owns(String id) { return id.equals(owner); }
    @JavascriptInterface public void player(final String name) {
      runOnUiThread(new Runnable() { public void run() {
        if (name.equals(PlayerService.player)) return;
        PlayerService.player = name;
        if (PlayerService.me != null) PlayerService.me.show();
      } });
    }
    @JavascriptInterface public void note(String s) { Net.note(s); }
    @JavascriptInterface public void netfail() {
      runOnUiThread(new Runnable() { public void run() { netFailed(); } });
    }
    @JavascriptInterface public void switched() {
      runOnUiThread(new Runnable() { public void run() { command("ya:pause"); stopPlayer(); } });
    }
    @JavascriptInterface public void state(final String id, final boolean on, final double pos, final double dur, final double rate, final String name) {
      runOnUiThread(new Runnable() { public void run() {
        if (on) { owner = id; PlayerService.frame = name; } else if (!id.equals(owner)) return;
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

  private static final String[] OUTSIDE = {"vk.ru", "vk.com", "shikimori.io", "shikimori.one", "t.me", "telegram.me",
      "telegram.org", "discord.com", "discord.gg", "discordapp.com"};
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
    if (!"old.yummyani.me".equals(h) && !"ru.yummyani.me".equals(h) && !"yummyani.me".equals(h)) return;
    String site = "https://" + h + "/";
    android.content.SharedPreferences p = getSharedPreferences("app", 0);
    if (p.contains("site") && !site.equals(p.getString("site", null))) {
      HOME = site;
      p.edit().putString("site", site).apply();
    }
  }

  private static int design(String h) {
    if ("ru.yummyani.me".equals(h)) return 2;
    return "old.yummyani.me".equals(h) || "yummyani.me".equals(h) ? 1 : 0;
  }
  // ссылка на главную другого дизайна ведёт на ту же страницу, что открыта сейчас
  static String samePage(Uri to, String current) {
    Uri from = Uri.parse(current);
    String path = from.getEncodedPath(), target = to.getPath();
    int a = design(from.getHost()), b = design(to.getHost());
    if (a == 0 || b == 0 || a == b || target != null && target.length() > 1) return null;
    if (path == null || path.length() <= 1 || path.contains("_yummyid")) return null;
    return "https://" + (b == 2 ? "ru" : "old") + ".yummyani.me" + path
        + (from.getEncodedQuery() == null ? "" : "?" + from.getEncodedQuery());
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
    edgeToEdge();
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
        if (signing) return telegram(u);
        if (!r.isForMainFrame()) return false;
        String same = r.isRedirect() ? null : samePage(u, String.valueOf(v.getUrl()));
        if (same != null) { v.loadUrl(same); return true; }
        if (outside(u)) { browser(u); return true; }
        String h = String.valueOf(u.getHost()), p = String.valueOf(u.getPath());
        if (p.contains("_yummyid") || h.startsWith("id.") || h.startsWith("oauth.") || h.equals("accounts.google.com")
            || h.equals("passport.yandex.ru") || h.endsWith("vk.com") && p.contains("auth")) auth = true;
        if (auth || ours(h) || h.endsWith("yummyid.me")) return false;
        if (r.hasGesture()) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (ActivityNotFoundException e) {}
        }
        return true;
      }
      public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return Net.handle(r); }
      public void onPageCommitVisible(WebView v, String url) { if (!signing && full == null && url.startsWith("http")) web.setVisibility(View.VISIBLE); if (url.startsWith("http")) { web.removeCallbacks(watchdog); if (soft) cover.setVisibility(View.GONE); if (!signing && cover.getVisibility() != View.VISIBLE) remember(url); } tune(v); path = android.net.Uri.parse(url).getPath(); appear(); }
      public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
        underBar(url);
        if (!signing && outside(Uri.parse(url))) { v.stopLoading(); browser(Uri.parse(url)); return; }
        leave(); stopPlayer();
        if (!url.startsWith("http")) return;
        last = url;
        String at = page(url); boolean moved = !at.equals(navPath); navPath = at;
        web.removeCallbacks(watchdog);
        if (!Offline.online(Main.this)) { v.stopLoading(); offline(); } else { web.postDelayed(watchdog, 15000); if (!signing && moved) verify(); }
      }
      public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
        String p = android.net.Uri.parse(url).getPath();
        // новая версия меняет страницы без перезагрузки, поэтому сеть проверяем здесь
        if (!signing && url.startsWith("https://ru.yummyani.me")) {
          String at = page(url);
          if (!reload && !at.equals(navPath)) {
            navPath = at; last = url;
            if (!Offline.online(Main.this)) { offline(); return; }
            verify();
          }
        }
        if (!loading && path != null && p != null && !p.equals(path)) { path = p; appear(); }
      }
      public void onPageFinished(WebView v, String url) { if (soft && url.startsWith("http")) cover.setVisibility(View.GONE); if (forget && !signing) { forget = false; v.clearHistory(); } web.removeCallbacks(watchdog);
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
        cutout(true);
        root.addView(v);
        web.setVisibility(View.GONE);
        setRequestedOrientation(6);
        getWindow().addFlags(1024 | 128);
        getWindow().getDecorView().setSystemUiVisibility(4096 | 4 | 2);
      }
      public void onHideCustomView() { exitFull(); }
      public boolean onCreateWindow(WebView v, boolean dialog, boolean gesture, android.os.Message msg) {
        if (!signing) return false;
        closePopup();
        popup = new WebView(Main.this) {
          protected void onWindowVisibilityChanged(int w) { super.onWindowVisibilityChanged(View.VISIBLE); }
        };
        popup.getSettings().setJavaScriptEnabled(true); popup.getSettings().setDomStorageEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(popup, true);
        popup.setWebViewClient(new WebViewClient() {
          public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) { return telegram(r.getUrl()); }
        });
        popup.setWebChromeClient(new WebChromeClient() { public void onCloseWindow(WebView w) { closePopup(); } });
        root.addView(popup, root.indexOfChild(login));
        if (auth2 != null) auth2.web = popup;
        ((WebView.WebViewTransport) msg.obj).setWebView(popup);
        msg.sendToTarget();
        return true;
      }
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
    if (prefs.getBoolean("auth", false)) enterSite(b); else askLogin();
    showLog(getIntent());
  }
  void exitFull() {
    if (full == null) return;
    root.removeView(full); full = null;
    cutout(false);
    web.setVisibility(View.VISIBLE);
    setRequestedOrientation(-1);
    getWindow().clearFlags(1024 | 128);
    getWindow().getDecorView().setSystemUiVisibility(android.os.Build.VERSION.SDK_INT >= 30 ? 0 : 1280);
    done.onCustomViewHidden();
  }
  public void onBackPressed() {
    if (full != null) exitFull();
    else if (signing && auth2 != null) { auth2.stop(); signing = false; Net.off = false; endPopups(); web.stopLoading(); web.setBackgroundColor(0xFF242424); login.bringToFront(); login.busy(false, "Вход отменён"); }
    else if (cover.getVisibility() == View.VISIBLE && web.canGoBack()) { cover.setVisibility(View.GONE); web.goBack(); }
    else if (web.canGoBack()) web.goBack();
    else super.onBackPressed();
  }
  protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); if (dead) b.putString("u", last); else web.saveState(b); }
  protected void onPause() { super.onPause(); CookieManager.getInstance().flush(); }
  protected void onResume() { super.onResume(); }
}
