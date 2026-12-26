package in.saathi.voice;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import java.util.LinkedHashSet;

public final class Ring extends Service {
  static final String CHANNEL = "alerts";
  static final LinkedHashSet<String> active = new LinkedHashSet<>();
  private static Ring running;
  private MediaPlayer player;
  private final Handler handler = new Handler(Looper.getMainLooper());

  static void channel(Context c) {
    NotificationChannel ch =
        new NotificationChannel(CHANNEL, "Timers and alarms", NotificationManager.IMPORTANCE_HIGH);
    ch.setSound(null, null);
    c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
  }

  static void dismiss(Context c, String type) {
    if (!active.remove(type)) return;
    if (active.isEmpty()) c.stopService(new Intent(c, Ring.class));
    else if (running != null) running.show();
  }

  private void show() {
    Notification.Builder n =
        new Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.wave)
            .setContentTitle(String.join(" + ", active))
            .setContentText("Tap to open Saathi")
            .setOngoing(true)
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, new Intent(this, Main.class), PendingIntent.FLAG_IMMUTABLE));
    for (String type : active)
      n.addAction(
          new Notification.Action.Builder(
                  null,
                  "Stop " + type,
                  PendingIntent.getBroadcast(
                      this,
                      0,
                      new Intent(this, Alerts.class).setAction("stop" + type),
                      PendingIntent.FLAG_IMMUTABLE))
              .build());
    startForeground(42, n.build());
  }

  public int onStartCommand(Intent i, int flags, int id) {
    running = this;
    active.add(i.getAction());
    channel(this);
    show();
    handler.removeCallbacksAndMessages(null);
    handler.postDelayed(this::stopSelf, 300000);
    if (player == null) {
      try {
        player = new MediaPlayer();
        player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
        player.setAudioAttributes(
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        android.net.Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        player.setDataSource(this, uri);
        player.setLooping(true);
        player.setOnPreparedListener(MediaPlayer::start);
        player.prepareAsync();
      } catch (Exception e) {
        getSystemService(NotificationManager.class)
            .notify(
                43,
                new Notification.Builder(this, CHANNEL)
                    .setSmallIcon(R.drawable.wave)
                    .setContentTitle("Check your system alarm sound")
                    .build());
      }
    }
    return START_NOT_STICKY;
  }

  public IBinder onBind(Intent i) {
    return null;
  }

  public void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    if (player != null) player.release();
    active.clear();
    running = null;
    stopForeground(true);
    super.onDestroy();
  }
}
