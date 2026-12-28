package me.ya.app;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.view.*;
import android.widget.*;

class Login extends ScrollView {
  interface Done { void submit(String user, String pass); void telegram(); void skip(); }
  private final EditText user, pass; private TextView tg; private final TextView go, skip, note; private final ProgressBar bar;

  private static class Stars extends PasswordTransformationMethod {
    public CharSequence getTransformation(final CharSequence s, View v) {
      return new CharSequence() {
        public int length() { return s.length(); }
        public char charAt(int i) { return '*'; }
        public CharSequence subSequence(int a, int b) { return toString().substring(a, b); }
        public String toString() { return new String(new char[s.length()]).replace('\0', '*'); }
      };
    }
  }
  private GradientDrawable box(int color) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(8 * getResources().getDisplayMetrics().density);
    return g;
  }
  private TextView label(String s, float sp, Typeface f) {
    TextView t = new TextView(getContext());
    t.setText(s); t.setTextSize(sp); t.setTextColor(Color.WHITE); t.setTypeface(f); t.setGravity(Gravity.CENTER);
    return t;
  }
  private EditText field(String hint, int type, Typeface f) {
    EditText e = new EditText(getContext());
    int d = (int) (14 * getResources().getDisplayMetrics().density);
    e.setHint(hint); e.setHintTextColor(0xFF999999); e.setTextColor(Color.WHITE); e.setTextSize(17); e.setTypeface(f);
    e.setInputType(type); e.setSingleLine(); e.setBackground(box(0xFF333333)); e.setPadding(d, 0, d, 0);
    return e;
  }

  Login(Context c, final Done done) {
    super(c);
    setBackgroundColor(0xFF242424); setClickable(true); setFillViewport(true);
    Typeface f = Typeface.createFromAsset(c.getAssets(), "font.ttf");
    int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
    int u = (int) Math.min(w, h * 0.6f), bw = (int) (u * 0.76f), bh = (int) (u * 0.13f);
    FrameLayout page = new FrameLayout(c);
    addView(page, new LayoutParams(-1, h));
    user = field("Имя пользователя или почта", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, f);
    pass = field("Пароль", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, f);
    pass.setTransformationMethod(new Stars());
    pass.setTypeface(f);
    pass.setPadding(pass.getPaddingLeft(), 0, (int) (u * 0.2f), 0);
    final TextView eye = label("Показать", 13, f);
    eye.setTextColor(0xFFBBBBBB);
    eye.setOnClickListener(new OnClickListener() { public void onClick(View v) {
      boolean hidden = pass.getTransformationMethod() != null;
      pass.setTransformationMethod(hidden ? null : new Stars());
      pass.setSelection(pass.length());
      eye.setText(hidden ? "Скрыть" : "Показать");
    } });
    go = label("Войти", 18, f); go.setBackground(box(0xFF3CCE7B));
    go.setOnClickListener(new OnClickListener() { public void onClick(View v) {
      if (user.length() == 0 || pass.length() == 0) { note.setText("Введите логин и пароль"); return; }
      done.submit(user.getText().toString().trim(), pass.getText().toString());
    } });
    note = label("", 14, f); note.setTextColor(0xFFFF9090);
    skip = label("Пропустить", 18, f); skip.setBackground(box(0xFF444444));
    skip.setOnClickListener(new OnClickListener() { public void onClick(View v) { done.skip(); } });
    put(page, label("Авторизация", 30, f), h * 0.19f, bw, -2);
    put(page, user, h * 0.30f, bw, bh);
    put(page, pass, h * 0.30f + bh * 1.3f, bw, bh);
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int) (u * 0.2f), bh);
    lp.topMargin = (int) (h * 0.30f + bh * 1.3f); lp.leftMargin = (w + bw) / 2 - (int) (u * 0.2f);
    page.addView(eye, lp);
    put(page, go, h * 0.50f, bw, bh);
    bar = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
    bar.setIndeterminate(true);
    bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(0xFF3CCE7B));
    bar.setVisibility(INVISIBLE);
    put(page, bar, h * 0.50f + bh * 1.08f, bw, -2);
    put(page, note, h * 0.50f + bh * 1.45f, bw, -2);
    put(page, label("или", 16, f), h * 0.67f, bw, -2);
    put(page, skip, h * 0.72f + bh * 1.2f, bw, bh);
    tg = label("Telegram", 18, f); tg.setBackground(box(0xFF0088CC));
    tg.setOnClickListener(new OnClickListener() { public void onClick(View v) { done.telegram(); } });
    put(page, tg, h * 0.72f, bw, bh);
    new Thread() { public void run() {
      try {
        final Bitmap icon = BitmapFactory.decodeStream(new java.net.URL("https://telegram.org/favicon.ico").openStream());
        if (icon != null) post(new Runnable() { public void run() {
          int s = (int) (26 * getResources().getDisplayMetrics().density);
          android.text.SpannableString t = new android.text.SpannableString("   Telegram");
          android.graphics.drawable.Drawable d = new android.graphics.drawable.BitmapDrawable(getResources(), icon);
          d.setBounds(0, 0, s, s);
          t.setSpan(new android.text.style.ImageSpan(d) {
            // по центру строки и без увеличения её высоты
            public int getSize(Paint p, CharSequence x, int a, int b, Paint.FontMetricsInt fm) { return getDrawable().getBounds().right; }
            public void draw(Canvas c, CharSequence x, int a, int b, float left, int top, int y, int bottom, Paint p) {
              Paint.FontMetricsInt fm = p.getFontMetricsInt();
              c.save(); c.translate(left, y + (fm.ascent + fm.descent) / 2 - getDrawable().getBounds().height() / 2); getDrawable().draw(c); c.restore();
            }
          }, 0, 1, 0);
          tg.setText(t);
        } });
      } catch (Exception e) {}
    } }.start();
  }
  private void put(FrameLayout p, View v, float top, int w, int h) {
    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.CENTER_HORIZONTAL);
    lp.topMargin = (int) top;
    p.addView(v, lp);
  }
  void busy(boolean b, String s) {
    go.setEnabled(!b); tg.setEnabled(!b); tg.setAlpha(b ? 0.5f : 1); user.setEnabled(!b); pass.setEnabled(!b); skip.setEnabled(!b);
    go.setAlpha(b ? 0.5f : 1); skip.setTextColor(b ? 0xFF888888 : Color.WHITE); note.setTextColor(b ? Color.WHITE : 0xFFFF9090); note.setText(s); bar.setVisibility(b ? VISIBLE : INVISIBLE);
  }
}
