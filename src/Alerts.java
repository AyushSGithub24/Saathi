package in.saathi.voice;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.os.SystemClock;
import java.util.Calendar;
import java.util.ArrayList;
import java.util.Locale;

public final class Alerts extends BroadcastReceiver {
  static final String TIMER = "Timer", ALARM = "Alarm";
  private static final String DEADLINE = "timerElapsed";

  static boolean isAlarm(String id) {
    return ALARM.equals(id) || id.startsWith(ALARM + " ");
  }

  static String id(int minute) {
    return String.format(Locale.US, "Alarm %02d:%02d", minute / 60, minute % 60);
  }

  static ArrayList<String> pending(SharedPreferences p) {
    ArrayList<String> result = new ArrayList<>();
    for (String key : p.getAll().keySet()) if (isAlarm(key)) result.add(key);
    result.sort((a,b) -> Long.compare(p.getLong(a,0),p.getLong(b,0)));
    return result;
  }

  static long remaining(SharedPreferences prefs) {
    if (prefs.contains(DEADLINE)) return prefs.getLong(DEADLINE, 0) - SystemClock.elapsedRealtime();
    return prefs.getLong(TIMER, 0) - System.currentTimeMillis();
  }

  static SharedPreferences prefs(Context c) {
    return c.getSharedPreferences("saathi", 0);
  }

  static AlarmManager manager(Context c) {
    return c.getSystemService(AlarmManager.class);
  }

  static boolean exact(Context c) {
    return Build.VERSION.SDK_INT < 31 || manager(c).canScheduleExactAlarms();
  }

  static PendingIntent signal(Context c, String type, long when) {
    Intent i = new Intent(c, Alerts.class).setAction(type).putExtra("when", when);
    return PendingIntent.getBroadcast(
        c, 0, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
  }

  static long time(Command cmd) {
    if (cmd.action == Command.Action.TIMER) return System.currentTimeMillis() + cmd.value * 1000L;
    Calendar t = Calendar.getInstance();
    t.set(Calendar.HOUR_OF_DAY, cmd.value / 60);
    t.set(Calendar.MINUTE, cmd.value % 60);
    t.set(Calendar.SECOND, 0);
    t.set(Calendar.MILLISECOND, 0);
    if ("tomorrow".equals(cmd.query) || t.getTimeInMillis() <= System.currentTimeMillis())
      t.add(Calendar.DATE, 1);
    return t.getTimeInMillis();
  }

  static void schedule(Context c, String type, long when) {
    if (isAlarm(type)) {
      PendingIntent show =
          PendingIntent.getActivity(c, 0, new Intent(c, Main.class), PendingIntent.FLAG_IMMUTABLE);
      manager(c).setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), signal(c, type, when));
      prefs(c).edit().putLong(type, when).apply();
    } else {
      long due = SystemClock.elapsedRealtime() + Math.max(0, when - System.currentTimeMillis());
      manager(c).setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, due, signal(c, type, when));
      prefs(c).edit().putLong(type, when).putLong(DEADLINE, due).apply();
    }
  }

  static void clear(Context c, String type) {
    SharedPreferences.Editor edit = prefs(c).edit().remove(type);
    if (TIMER.equals(type)) edit.remove(DEADLINE);
    edit.apply();
  }

  static void cancel(Context c, String type) {
    manager(c).cancel(signal(c, type, 0));
    clear(c, type);
    Ring.dismiss(c, type);
  }

  public void onReceive(Context c, Intent i) {
    String a = i.getAction();
    ArrayList<String> types = pending(prefs(c));
    types.add(TIMER);
    for (String active : new ArrayList<>(Ring.active)) {
      if (("stop" + active).equals(a)) {
        Ring.dismiss(c, active);
        return;
      }
    }
    for (String type : types) {
      long t = prefs(c).getLong(type, 0);
      if (t == 0) continue;
      if (type.equals(a)) {
        if (t != i.getLongExtra("when", -1)) return;
        clear(c, type);
        c.startForegroundService(new Intent(c, Ring.class).setAction(type));
      } else if (Intent.ACTION_BOOT_COMPLETED.equals(a)
          || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)
          || AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(a)) {
        if (TIMER.equals(type) && !Intent.ACTION_BOOT_COMPLETED.equals(a)) {
          t = System.currentTimeMillis() + remaining(prefs(c));
        }
        if (t <= System.currentTimeMillis()) clear(c, type);
        else if (exact(c)) schedule(c, type, t);
      }
    }
  }
}
