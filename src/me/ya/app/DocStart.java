package me.ya.app;
import android.os.Build;
import android.webkit.WebView;
import java.lang.reflect.*;
import org.chromium.support_lib_boundary.*;

// То же, что WebViewCompat.addDocumentStartJavaScript: скрипт во всех фреймах без подмены страниц
class DocStart {
  static volatile boolean active;
  private static <T> T wrap(Class<T> c, InvocationHandler h) {
    return c.cast(Proxy.newProxyInstance(DocStart.class.getClassLoader(), new Class<?>[]{c}, h));
  }
  static void add(WebView web, String js) {
    if (Build.VERSION.SDK_INT < 28) return;
    try {
      Method m = Class.forName("org.chromium.support_lib_glue.SupportLibReflectionUtil", false, WebView.getWebViewClassLoader())
          .getDeclaredMethod("createWebViewProviderFactory");
      WebViewProviderFactoryBoundaryInterface f = wrap(WebViewProviderFactoryBoundaryInterface.class, (InvocationHandler) m.invoke(null));
      wrap(WebViewProviderBoundaryInterface.class, f.createWebView(web)).addDocumentStartJavaScript(js, new String[]{"*"});
      active = true;
      Net.note("DOCSTART ok");
    } catch (Throwable e) { Net.note("DOCSTART нет: " + e.getClass().getSimpleName()); }
  }
}
