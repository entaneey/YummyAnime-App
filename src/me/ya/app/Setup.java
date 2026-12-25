package me.ya.app;
import android.content.Context;
import android.graphics.*;
import android.view.*;

class Setup extends View {
  interface Done { void chosen(String url); }
  private static final String[] URLS = {"https://old.yummyani.me/", "https://ru.yummyani.me/"};
  private static final String[] NAMES = {"Old-версия", "Новая версия"};
  private final Done done; private int picked = -1;
  private final RectF[] buttons = {new RectF(), new RectF(), new RectF()};
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

  Setup(Context c, Done done) {
    super(c);
    this.done = done;
    p.setTypeface(Typeface.createFromAsset(c.getAssets(), "font.ttf"));
    p.setTextAlign(Paint.Align.CENTER);
    setClickable(true);
  }

  protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), u = Math.min(w, h * 0.6f);
    c.drawColor(0xFF242424);
    p.setColor(Color.WHITE);
    p.setTextSize(u * 0.085f);
    c.drawText("Выберите дизайн", w / 2, h * 0.36f, p);
    float bw = u * 0.62f, bh = u * 0.14f;
    for (int i = 0; i < 3; i++) {
      float top = i < 2 ? h * 0.43f + i * (bh + u * 0.05f) : h * 0.75f - bh / 2;
      buttons[i].set((w - bw) / 2, top, (w + bw) / 2, top + bh);
      boolean on = i < 2 ? picked == i : picked >= 0;
      p.setColor(on ? 0xFFFF6766 : 0xFF444444);
      c.drawRoundRect(buttons[i], u * 0.015f, u * 0.015f, p);
      p.setColor(i == 2 && !on ? 0xFF888888 : Color.WHITE);
      p.setTextSize(u * 0.05f);
      c.drawText(i < 2 ? NAMES[i] : "Завершить настройку", w / 2, buttons[i].centerY() - (p.ascent() + p.descent()) / 2, p);
    }
  }

  public boolean onTouchEvent(MotionEvent e) {
    if (e.getAction() != MotionEvent.ACTION_UP) return true;
    for (int i = 0; i < 3; i++) {
      if (!buttons[i].contains(e.getX(), e.getY())) continue;
      if (i < 2) { picked = i; invalidate(); }
      else if (picked >= 0) { setEnabled(false); done.chosen(URLS[picked]); }
    }
    return true;
  }
}
