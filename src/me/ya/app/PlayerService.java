package me.ya.app;
import android.app.*;
import android.content.*;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;

public class PlayerService extends Service {
  static PlayerService me; static boolean playing; static String player = "", frame = ""; static long pos, dur; static float rate = 1; static String title = "YummyAnime";
  private MediaSession session; private PowerManager.WakeLock lock;

  public void onCreate() {
    me = this;
    if (Build.VERSION.SDK_INT >= 26)
      getSystemService(NotificationManager.class).createNotificationChannel(
          new NotificationChannel("play", "Воспроизведение", NotificationManager.IMPORTANCE_LOW));
    session = new MediaSession(this, "ya");
    session.setCallback(new MediaSession.Callback() {
      public void onPlay() { Main.command("ya:play"); }
      public void onPause() { Main.command("ya:pause"); }
      public void onSeekTo(long ms) { Main.command("ya:seek:" + ms / 1000.0); }
    });
    session.setActive(true);
    lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ya:play");
    lock.setReferenceCounted(false);
  }

  void show() {
    session.setMetadata(new MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE, title)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, (frame + player).length() > 0 ? "YummyAnime · " + (frame.length() > 0 ? frame : player) : "YummyAnime")
        .putLong(MediaMetadata.METADATA_KEY_DURATION, dur > 0 ? dur : -1)
        .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, BitmapFactory.decodeResource(getResources(), R.drawable.logo)).build());
    session.setPlaybackState(new PlaybackState.Builder()
        .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE | PlaybackState.ACTION_SEEK_TO)
        .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
            pos, playing ? rate : 0).build());
    if (playing) lock.acquire(4 * 3600 * 1000L); else if (lock.isHeld()) lock.release();
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "play") : new Notification.Builder(this);
    PendingIntent toggle = PendingIntent.getService(this, playing ? 1 : 2,
        new Intent(this, PlayerService.class).setAction(playing ? "ya:pause" : "ya:play"), PendingIntent.FLAG_IMMUTABLE);
    Notification n = b.setSmallIcon(android.R.drawable.ic_media_play).setContentTitle(title)
        .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Main.class)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE))
        .addAction(new Notification.Action.Builder(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
            playing ? "Пауза" : "Играть", toggle).build())
        .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0))
        .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(playing).build();
    if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, 2); else startForeground(1, n);
  }

  public int onStartCommand(Intent i, int flags, int id) {
    show();
    if (i != null && i.getAction() != null) Main.command(i.getAction());
    return START_NOT_STICKY;
  }
  public void onTaskRemoved(Intent i) { stopSelf(); }
  public void onDestroy() { me = null; if (lock.isHeld()) lock.release(); session.release(); }
  public IBinder onBind(Intent i) { return null; }
}
