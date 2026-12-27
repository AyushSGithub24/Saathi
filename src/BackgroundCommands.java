package in.saathi.voice;

import static android.view.KeyEvent.*;
import android.content.SharedPreferences;
import android.os.Handler;
import java.util.*;
import java.util.concurrent.ExecutorService;

/** Hands-free actions that do not need to present an activity or permission dialog. */
final class BackgroundCommands {
  private final WakeService service;
  private final SharedPreferences prefs;
  private final ExecutorService web;
  private final Handler ui;
  private Music music;
  private int request;

  BackgroundCommands(WakeService service, ExecutorService web, Handler ui) {
    this.service = service;
    this.web = web;
    this.ui = ui;
    prefs = Alerts.prefs(service);
  }

  void close() {
    request++;
    if (music != null) music.close();
  }

  private void answer(String en,String hi) { service.reply(service.tr(en,hi)); }
  private void open() { answer("Please open Saathi for this action.","इसके लिए साथी खोलें।"); }

  void run(Command cmd) {
    close();
    boolean hi = service.hindi();
    String deviceReply = DeviceCommands.run(service,cmd,hi);
    if (deviceReply != null) { service.reply(deviceReply); return; }
    String routed = Fossify.route(service,cmd,hi);
    if (routed != null) { service.reply(routed); return; }
    music = new Music(service,hi,service::display,service::reply);
    switch (cmd.action) {
      case PLAY: music.key(KEYCODE_MEDIA_PLAY); break;
      case PAUSE: music.key(KEYCODE_MEDIA_PAUSE); break;
      case PREVIOUS: music.key(KEYCODE_MEDIA_PREVIOUS); break;
      case NEXT: music.key(KEYCODE_MEDIA_NEXT); break;
      case FIND: music.search(cmd.query); break;
      case STOP:
        if (Ring.active.isEmpty()) music.key(KEYCODE_MEDIA_PAUSE);
        else for (String type : new ArrayList<>(Ring.active)) Ring.dismiss(service,type);
        break;
      case TIMER:
      case ALARM:
        boolean timer = cmd.action == Command.Action.TIMER;
        String id = timer ? Alerts.TIMER : Alerts.id(cmd.value);
        if (prefs.contains(id)) { answer("Already set. Open Saathi to change it.","पहले से सेट है। बदलने के लिए साथी खोलें।"); break; }
        if (!Alerts.exact(service)) { open(); break; }
        try {
          Alerts.schedule(service,id,Alerts.time(cmd));
          if (timer) {
            String duration = DurationText.spoken(cmd.value,hi);
            answer("Timer set for " + duration,duration + " का टाइमर लगाया");
          } else answer(id,"अलार्म " + id.substring(6));
        } catch (RuntimeException ex) { open(); }
        break;
      case CANCEL_TIMER:
        Alerts.cancel(service, Alerts.TIMER);
        answer("Timer off","टाइमर बंद");
        break;
      case CANCEL_ALARM:
        ArrayList<String> alarms = Alerts.pending(prefs);
        String target = cmd.value >= 0 ? Alerts.id(cmd.value) : null;
        if (target == null) {
          for (String ringing : Ring.active) if (Alerts.isAlarm(ringing)) { target = ringing; break; }
          if (target == null && alarms.size() == 1) target = alarms.get(0);
        }
        if (target == null || (!alarms.contains(target) && !Ring.active.contains(target))) { open(); break; }
        Alerts.cancel(service,target);
        answer("Alarm stopped","अलार्म बंद");
        break;
      case ASK:
      case JOKE:
        int turn = request;
        web.submit(() -> {
          try {
            String answer=Gemini.respond(prefs,cmd,hi);
            ui.post(() -> { if (turn==request) service.reply(answer); });
          } catch (Exception ex) {
            ui.post(() -> { if (turn==request) answer("Check question settings or quota.","सवाल की सेटिंग जाँचें।"); });
          }
        });
        break;
      case WEATHER:
      case AQI:
        String city = cmd.query.isEmpty() ? prefs.getString("city","") : cmd.query;
        if (city.isEmpty()) { answer("Say the city, for example AQI in Noida.","शहर का नाम बोलें, जैसे नोएडा का एक्यूआई।"); break; }
        int token = request;
        web.submit(() -> {
          try {
            String result = Online.conditions(city,cmd.action == Command.Action.AQI,hi);
            ui.post(() -> { if (request == token) service.reply(result); });
          } catch (Exception e) {
            ui.post(() -> { if (request == token) answer("Check network or city.","नेटवर्क और शहर जाँचें।"); });
          }
        });
        break;
      default: open();
    }
  }
}
