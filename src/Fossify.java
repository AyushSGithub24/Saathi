package in.saathi.voice;

import android.app.Activity;
import android.content.*;
import android.provider.AlarmClock;
import static in.saathi.voice.Command.Action.*;

final class Fossify {
  static final String KEY = "use_fossify";
  static final String PACKAGE = "org.fossify.clock";

  // A successful activity launch does not guarantee that the clock saved the alert.
  static String route(Context context, Command cmd, boolean hi) {
    SharedPreferences p = Alerts.prefs(context);
    if (!p.getBoolean(KEY,false)) return null;
    // Android blocks activity launches from a background microphone service.
    if (!(context instanceof Activity) && (cmd.action == TIMER || cmd.action == ALARM)) return null;
    // Android's clock intent does not carry a one-shot date.
    if (cmd.action == ALARM && "tomorrow".equals(cmd.query)) return null;
    Intent intent = new Intent().setPackage(PACKAGE);
    boolean stop = false;
    switch (cmd.action) {
      case TIMER:
        intent.setAction(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH,cmd.value);
        break;
      case ALARM:
        intent.setAction(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR,cmd.value / 60)
            .putExtra(AlarmClock.EXTRA_MINUTES,cmd.value % 60);
        break;
      case CANCEL_TIMER:
        if (p.contains(Alerts.TIMER) || Ring.active.contains(Alerts.TIMER)) return null;
        intent.setAction(AlarmClock.ACTION_SHOW_TIMERS);
        stop = true;
        break;
      case SHOW_ALARMS:
      case CANCEL_ALARM:
        if (!Alerts.pending(p).isEmpty()) return null;
        for (String id : Ring.active) if (Alerts.isAlarm(id)) return null;
        intent.setAction(AlarmClock.ACTION_SHOW_ALARMS);
        stop = cmd.action == CANCEL_ALARM;
        break;
      default: return null;
    }
    if (!(context instanceof Activity))
      return hi ? "इसके लिए साथी खोलकर फिर बोलें।" : "Open Saathi and repeat this command for Fossify.";
    if (cmd.action == TIMER || cmd.action == ALARM)
      intent.putExtra(AlarmClock.EXTRA_SKIP_UI,true).putExtra(AlarmClock.EXTRA_MESSAGE,"Saathi");
    try {
      context.startActivity(intent);
      if (stop) return hi ? "Fossify में बंद करें।" : "Stop it in Fossify Clock.";
      return hi ? "Fossify Clock में देखें।" : "Check Fossify Clock.";
    } catch (ActivityNotFoundException | SecurityException e) {
      return hi ? "Fossify नहीं खुला। सेटअप जाँचें।" : "Cannot open Fossify Clock. Check Setup.";
    }
  }
}
