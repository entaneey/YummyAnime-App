package me.ya.app;
import android.content.Context;
import android.graphics.*;
import android.net.*;
import android.view.*;
import java.io.InputStream;

class Offline extends View {
  private final Runnable retry; private Bitmap pic; private final RectF button = new RectF();
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

  Offline(Context c, Runnable retry) {
    super(c);
    this.retry = retry;
    try (InputStream in = c.getAssets().open("offline.webp")) { pic = BitmapFactory.decodeStream(in); } catch (Exception e) {}
    p.setTypeface(Typeface.createFromAsset(c.getAssets(), "font.ttf"));
    p.setTextAlign(Paint.Align.CENTER);
    setClickable(true);
    setVisibility(GONE);
  }

  private boolean busy;
  void busy(boolean b) { busy = b; invalidate(); }
  static boolean online(Context c) {
    ConnectivityManager m = c.getSystemService(ConnectivityManager.class);
    NetworkCapabilities n = m.getNetworkCapabilities(m.getActiveNetwork());
    return n != null && n.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
  }

  protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), u = Math.min(w, h);
    c.drawColor(0xFF242424);
    p.setColor(Color.WHITE);
    p.setTextSize(u * 0.09f);
    float name = h * 0.5f - u * 0.04f, line = name - u * 0.12f;
    c.drawText("YummyAnime", w / 2, name, p);
    p.setTextSize(u * 0.055f);
    c.drawText("Нет соединения с", w / 2, line, p);
    if (pic != null) {
      float bottom = line - u * 0.13f;
      float pw = Math.min(w * 0.75f, (bottom - h * 0.03f) * pic.getWidth() / pic.getHeight());
      c.drawBitmap(pic, null, new RectF((w - pw) / 2, bottom - pw * pic.getHeight() / pic.getWidth(), (w + pw) / 2, bottom), p);
    }
    float bw = u * 0.62f, top = h * 0.5f + u * 0.08f;
    button.set((w - bw) / 2, top, (w + bw) / 2, top + u * 0.14f);
    p.setColor(busy ? 0xFF444444 : 0xFFFF6766);
    c.drawRoundRect(button, u * 0.015f, u * 0.015f, p);
    p.setColor(Color.WHITE);
    p.setTextSize(u * 0.05f);
    c.drawText(busy ? "Подключение…" : "Повторить", w / 2, button.centerY() - (p.ascent() + p.descent()) / 2, p);
  }

  public boolean onTouchEvent(MotionEvent e) {
    if (e.getAction() == MotionEvent.ACTION_UP && !busy && button.contains(e.getX(), e.getY())) retry.run();
    return true;
  }
}
