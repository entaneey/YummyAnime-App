package me.ya.app;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

class Splash extends View {
  boolean ready; private long start; private boolean closing;
  private final Bitmap logo;
  private final Paint img = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
  private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
  Splash(Context c) {
    super(c);
    logo = BitmapFactory.decodeResource(getResources(), R.drawable.logo);
    text.setTypeface(Typeface.createFromAsset(c.getAssets(), "font.ttf"));
    text.setTextAlign(Paint.Align.CENTER);
    setClickable(true);
  }
  private static float clamp(float x) { return Math.max(0, Math.min(1, x)); }

  protected void onDraw(Canvas c) {
    if (start == 0) start = SystemClock.uptimeMillis();
    long t = SystemClock.uptimeMillis() - start;
    float w = getWidth(), h = getHeight(), size = Math.min(w, h) * 0.33f;
    float peak = h * 0.25f, land = h * 0.375f, y, tilt = 18, sx = 1, sy = 1;
    if (t < 600) {                       // взлёт снизу до 1/4
      float p = 1 - t / 600f;
      y = peak + (h + size - peak) * p * p;
    } else if (t < 1000) {               // падение на место и выравнивание
      float p = (t - 600) / 400f;
      y = peak + (land - peak) * p * p;
      tilt = 18 * (1 - p * p * (3 - 2 * p));
    } else {                             // мягкое приземление
      y = land; tilt = 0;
      float s = (float) Math.sin(Math.PI * clamp((t - 1000) / 250f));
      sx = 1 + 0.12f * s; sy = 1 - 0.12f * s;
    }
    c.drawColor(0xFF333333);
    c.save();
    c.translate(w / 2, y);
    c.scale(sx, sy, 0, size / 2);
    c.rotate(tilt);
    c.drawBitmap(logo, null, new RectF(-size / 2, -size / 2, size / 2, size / 2), img);
    c.restore();

    text.setTextSize(100);
    text.setTextSize(Math.min(100 * w * 0.6f / text.measureText("YummyAnime"), h * 0.06f));
    text.setColor(Color.WHITE);
    text.setAlpha((int) (255 * clamp((t - 800) / 900f)));
    c.drawText("YummyAnime", w / 2, h * 0.875f - (text.ascent() + text.descent()) / 2, text);

    if (!closing && t > 2200 && (ready || t > 7000)) {
      closing = true;
      animate().alpha(0).setDuration(300).withEndAction(new Runnable() {
        public void run() { setVisibility(GONE); }
      });
    }
    if (!closing) postInvalidateOnAnimation();
  }
}
