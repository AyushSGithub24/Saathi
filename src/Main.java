package in.saathi.voice;

import static android.view.KeyEvent.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

public final class Main extends Activity {
  SharedPreferences p;
  boolean hi, ready;
  TextView status, alerts;
  EditText input;
  Button speak;
  Voice session;
  ListeningPause pause;
  CloudVoice cloud;
  TextToSpeech tts;
  Music music;
  final ExecutorService pool = Executors.newSingleThreadExecutor();
  Future<?> job;
  int generation;
  final Handler ui = new Handler(Looper.getMainLooper());
  static final int BG = 0xff0b1823,
      PANEL = 0xff193140,
      INK = 0xffeff9fb,
      MINT = 0xff79e9cc,
      MUTED = 0xffa9c3d1;

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  String tr(String en, String hindi) {
    return hi ? hindi : en;
  }

  LinearLayout line(boolean row) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(row ? 0 : 1);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  void add(LinearLayout parent, View v, int height, float weight) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(
            parent.getOrientation() == 0 ? 0 : -1, height < 0 ? -2 : dp(height), weight);
    lp.setMargins(dp(3), dp(3), dp(3), dp(3));
    parent.addView(v, lp);
  }

  TextView label(String s, int size, int color) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextColor(color);
    v.setTextSize(size);
    v.setGravity(Gravity.CENTER_VERTICAL);
    return v;
  }

  GradientDrawable bg(int color) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(16));
    return d;
  }

  Button btn(String title, int color, Runnable click) {
    Button b = new Button(this);
    b.setAllCaps(false);
    b.setText(title);
    b.setTextSize(15);
    b.setTypeface(Typeface.DEFAULT_BOLD);
    b.setTextColor(color == MINT ? BG : INK);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setPadding(dp(3), 0, dp(3), 0);
    b.setBackground(
        new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x448899aa), bg(color), null));
    b.setOnClickListener(v -> click.run());
    return b;
  }

  EditText field(String hint) {
    EditText v = new EditText(this);
    v.setSingleLine();
    v.setHint(hint);
    v.setHintTextColor(MUTED);
    v.setTextColor(INK);
    v.setTextSize(16);
    v.setPadding(dp(10), 0, dp(6), 0);
    v.setBackground(bg(PANEL));
    v.setFilters(new InputFilter[] {new InputFilter.LengthFilter(180)});
    return v;
  }

  protected void onCreate(Bundle state) {
    super.onCreate(state);
    p = Alerts.prefs(this);
    cloud = new CloudVoice(this);
    pause = new ListeningPause(this, () -> cloud.speaking || replyPlayback.active() || ready && tts.isSpeaking());
    hi = p.getBoolean("hi", false);
    music = new Music(this);
    Ring.channel(this);
    tts = new TextToSpeech(this, result -> ready = result == TextToSpeech.SUCCESS);
    tts.setOnUtteranceProgressListener(replyPlayback);
    boolean wide =
        getResources().getConfiguration().screenWidthDp >= 520
            && getResources().getConfiguration().orientation == 2;
    ScrollView scroll = new ScrollView(this);
    scroll.setBackgroundColor(BG);
    scroll.setFillViewport(true);
    LinearLayout root = line(wide), left = line(false), right = line(false);
    root.setPadding(dp(10), dp(6), dp(10), dp(6));
    scroll.addView(root);
    add(root, left, -1, wide ? 1 : 0);
    add(root, right, -1, wide ? 1 : 0);
    LinearLayout top = line(true);
    add(left, top, -1, 0);
    TextView name = label("Saathi", 25, MINT);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    add(top, name, 48, 1.6f);
    add(
        top,
        btn(
            hi ? "हिन्दी" : "EN",
            PANEL,
            () -> {
              p.edit().putBoolean("hi", !hi).apply();
              recreate();
            }),
        48,
        1);
    add(top, btn("Setup", PANEL, this::setup), 48, 1.2f);
    status = label(tr("What can I do for you?", "मैं क्या करूँ?"), 19, INK);
    status.setMinHeight(dp(56));
    status.setMaxLines(4);
    status.setMovementMethod(android.text.method.ScrollingMovementMethod.getInstance());
    add(left, status, -1, 0);
    speak = btn(tr("Tap to speak", "बोलने के लिए दबाएँ"), MINT, this::listen);
    speak.setTextSize(20);
    add(left, speak, 62, 0);
    LinearLayout entry = line(true);
    add(left, entry, -1, 0);
    input = field(tr("Type a command", "कमांड लिखें"));
    input.setImeOptions(EditorInfo.IME_ACTION_GO);
    input.setOnEditorActionListener(
        (v, id, e) -> {
          if (id == EditorInfo.IME_ACTION_GO || e != null && e.getAction() == 0) {
            submit();
            return true;
          }
          return false;
        });
    add(entry, input, 48, 3.4f);
    add(entry, btn(tr("Go", "भेजें"), PANEL, this::submit), 48, 1);
    LinearLayout bar = line(true);
    add(right, bar, -1, 0);
    add(bar, label(tr("  MUSIC", "  संगीत"), 13, MUTED), 48, 1);
    add(
        bar,
        btn(
            "Open SimpMusic",
            PANEL,
            () -> {
              Intent launch = getPackageManager().getLaunchIntentForPackage(Music.PKG);
              if (launch != null) startActivity(launch);
              else say("Install SimpMusic first.");
            }),
        48,
        1.8f);
    LinearLayout keys = line(true);
    add(right, keys, -1, 0);
    String[] names =
        hi
            ? new String[] {"पिछला", "चलाओ", "रोको", "अगला"}
            : new String[] {"Prev", "Play", "Pause", "Next"};
    for (String key : names) add(keys, btn(key, PANEL, () -> run(key)), 48, 1);
    LinearLayout data = line(true);
    add(right, data, -1, 0);
    add(data, btn(tr("Weather", "मौसम"), PANEL, () -> run("weather")), 48, 1);
    add(data, btn(tr("AQI", "एक्यूआई"), PANEL, () -> run("aqi")), 48, 1);
    alerts = label("", 15, MUTED);
    alerts.setMinHeight(dp(30));
    add(right, alerts, -1, 0);
    LinearLayout stops = line(true);
    add(right, stops, -1, 0);
    add(stops, btn(tr("Stop timer", "टाइमर बंद"), 0xff55303b, () -> run("stop timer")), 48, 1);
    alarmButton = btn(tr("Alarms", "अलार्म"), PANEL, () -> {
      if (hasRingingAlarm()) run("stop alarm");
      else run("show alarms");
    });
    add(stops, alarmButton, 48, 1);
    if (Build.VERSION.SDK_INT >= 35)
      scroll.setOnApplyWindowInsetsListener(
          (v, i) -> {
            Insets x =
                i.getInsets(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout()
                        | WindowInsets.Type.ime());
            v.setPadding(x.left, x.top, x.right, x.bottom);
            return i;
          });
    setContentView(scroll);
  }

  void submit() {
    String s = input.getText().toString();
    input.setText("");
    getSystemService(InputMethodManager.class).hideSoftInputFromWindow(input.getWindowToken(), 0);
    run(s);
  }

  void say(String message) {
    status.setText(message);
    status.scrollTo(0, 0);
    if (!p.getBoolean("talk",true)) return;
    if (Ring.active.isEmpty()) pause.holdForReply();
    if (cloud.output()) {
      cloud.speak(message,SpokenText.hindi(message), reason -> {
        status.setText(message+"\nElevenLabs · "+reason);
        systemVoice(message);
      });
    } else systemVoice(message);
  }

  final ReplyPlayback replyPlayback = new ReplyPlayback();

  void systemVoice(String message) {
    if (ready
        && p.getBoolean("talk", true)
        && tts.setLanguage(Locale.forLanguageTag(SpokenText.hindi(message) ? "hi-IN" : "en-IN")) >= 0) {
      if (Ring.active.isEmpty()) pause.holdForReply();
      replyPlayback.speak(tts,message.split("  ·  ")[0]);
    }
  }

  void listen() {
    cloud.stop();
    if (WakeService.current != null) {
      WakeService.current.tap();
      return;
    }
    if (session != null) {
      session.close();
      status.setText(tr("Cancelled", "रद्द किया"));
      return;
    }
    generation++;
    music.close();
    if (ready) tts.stop();
    if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
      popup();
    } else if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0) {
      requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 7);
    } else {
      startVoice();
    }
  }

  public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
    super.onRequestPermissionsResult(request, permissions, results);
    if (request == 9 && !isFinishing() && !isDestroyed()) {
      for (int result : results) if (result != 0) {
        status.setText(tr("Wake word needs microphone and notifications.",
            "वेक वर्ड के लिए माइक और नोटिफ़िकेशन की अनुमति दें।"));
        return;
      }
      if (results.length > 0) startWake();
      return;
    }
    if (request != 7 || isFinishing() || isDestroyed()) return;
    if (results.length > 0 && results[0] == 0) startVoice();
    else voiceHelp(tr("Microphone permission denied.", "माइक्रोफ़ोन की अनुमति नहीं मिली।"));
  }

  void startVoice() {
    if (session != null) session.close();
    session = new Voice(this);
    pause.begin();
    Voice active = session;
    ui.postDelayed(() -> { if (session == active) active.start(); }, 300);
  }

  void voiceHelp(String error) {
    status.setText(error);
    if (isFinishing() || isDestroyed()) return;
    new AlertDialog.Builder(this)
        .setTitle(tr("Voice input", "वॉइस इनपुट"))
        .setMessage(error + "\n\n" + tr("Try Android’s voice window or use the microphone on your keyboard.",
            "फ़ोन की वॉइस विंडो या कीबोर्ड का माइक आज़माएँ।"))
        .setPositiveButton(tr("Voice window", "वॉइस विंडो"), (d,w) -> popup())
        .setNegativeButton(tr("Keyboard", "कीबोर्ड"), (d,w) -> keyboard())
        .setNeutralButton(android.R.string.cancel, null).show();
  }

  void keyboard() {
    input.requestFocus();
    input.postDelayed(() -> getSystemService(InputMethodManager.class)
        .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT), 200);
  }

  void popup() {
    pause.begin();
    try {
      startActivityForResult(Voice.request(hi), 3);
    } catch (RuntimeException ex) {
      pause.finish(null);
      status.setText(
          tr(
              "Install a speech recognizer or type below.",
              "वॉइस इनपुट इंस्टॉल करें या नीचे लिखें।"));
      keyboard();
    }
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == 3 && result == RESULT_OK && data != null) {
      ArrayList<String> words = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      if (words != null && !words.isEmpty() && words.get(0) != null) {
        pause.finish(words.get(0));
        run(words.get(0));
        return;
      }
    }
    if (request == 3) pause.finish(null);
    if (request == 3) status.setText(tr("No speech result. Try your keyboard mic.",
        "आवाज़ नहीं मिली। कीबोर्ड का माइक आज़माएँ।"));
  }

  void run(String raw) {
    cloud.stop();
    if (session != null) session.close();
    generation++;
    if (job != null) job.cancel(true);
    music.close();
    if (ready) tts.stop();
    Command cmd = Command.parse(raw);
    String deviceReply = DeviceCommands.run(this,cmd,hi);
    if (deviceReply != null) { say(deviceReply); return; }
    String routed = Fossify.route(this,cmd,hi);
    if (routed != null) { say(routed); return; }
    switch (cmd.action) {
      case PLAY:
        media(KEYCODE_MEDIA_PLAY, tr("Play", "चलाओ"));
        break;
      case PAUSE:
        media(KEYCODE_MEDIA_PAUSE, tr("Pause", "रोको"));
        break;
      case NEXT:
        media(KEYCODE_MEDIA_NEXT, tr("Next", "अगला"));
        break;
      case PREVIOUS:
        media(KEYCODE_MEDIA_PREVIOUS, tr("Previous", "पिछला"));
        break;
      case FIND:
        music.search(cmd.query);
        break;
      case TIMER:
      case ALARM:
        setAlert(cmd);
        break;
      case CANCEL_TIMER:
        stopAlert(Alerts.TIMER);
        break;
      case CANCEL_ALARM:
        cancelAlarm(cmd.value);
        break;
      case SHOW_ALARMS:
        showAlarms();
        break;
      case STOP:
        if (Ring.active.isEmpty()) media(KEYCODE_MEDIA_PAUSE, tr("Pause", "रोको"));
        else {
          for (String t : new ArrayList<>(Ring.active)) Ring.dismiss(this, t);
          say(tr("Dismissed", "बंद किया"));
        }
        break;
      case ASK:
      case JOKE:
        if (cmd.action == Command.Action.ASK && !p.contains(Gemini.KEY)
            && (!p.getBoolean("questions",false) || !p.contains(SpeechApi.GROQ))) {
          say(tr("Add a question provider in Setup.", "सेटअप में सवाल की सेवा जोड़ें।"));
          break;
        }
        fetch(() -> {
          try { return Gemini.respond(p,cmd,hi); }
          catch (Exception e) { return e instanceof SpeechApi.Failure ? e.getMessage() :
              tr("Question service unavailable.","सवाल सेवा उपलब्ध नहीं है।"); }
        });
        break;
      case WEATHER:
      case AQI:
        String city = cmd.query.isEmpty() ? p.getString("city", "") : cmd.query;
        if (city.isEmpty()) {
          setup();
          return;
        }
        fetch(() -> Online.conditions(city, cmd.action == Command.Action.AQI, hi));
        break;
      default:
        say(
            tr(
                "Try “timer 5 minutes” or “alarm 7 am”.",
                "कहें पाँच मिनट का टाइमर या सुबह सात बजे अलार्म।"));
        status.setText(tr("Heard “","सुना “") + raw + "”\n" +
            tr("Try “timer 5 minutes”.","कहें पाँच मिनट का टाइमर।"));
    }
    refresh();
  }

  void media(int code, String text) {
    pause.override(code);
    if (WakeService.current != null) WakeService.current.pause.override(code);
    music.key(code);
    status.setText(text + "  ·  " + tr("Key sent", "भेजा गया"));
  }

  String clock(long t) {
    return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(t));
  }

  void setAlert(Command cmd) {
    String routed = Fossify.route(this,cmd,hi);
    if (routed != null) { say(routed); return; }
    if (Build.VERSION.SDK_INT >= 33
        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
      requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 4);
      status.setText(tr("Allow notifications, then repeat.", "अनुमति दें और फिर बोलें।"));
      return;
    }
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (!nm.areNotificationsEnabled()
        || nm.getNotificationChannel(Ring.CHANNEL).getImportance() == 0) {
      status.setText("Enable Saathi alarm notifications in Settings.");
      return;
    }
    if (!Alerts.exact(this)) {
      status.setText(tr("Allow exact alarms, then repeat.", "अलार्म की अनुमति दें और फिर बोलें।"));
      try {
        startActivity(
            new Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + getPackageName())));
      } catch (RuntimeException ignored) {
      }
      return;
    }
    String type = cmd.action == Command.Action.TIMER ? Alerts.TIMER : Alerts.id(cmd.value);
    if (Alerts.isAlarm(type) && findAlarm(cmd.value) != null) {
      say(tr("Already set for ", "पहले से सेट है ") + type.substring(6));
      return;
    }
    Runnable save =
        () -> {
          long when = Alerts.time(cmd);
          try {
            Alerts.schedule(this, type, when);
            refresh();
            if (type.equals(Alerts.TIMER)) {
              String length = DurationText.spoken(cmd.value, hi);
              say(tr("Timer set for " + length, length + " का टाइमर लगाया"));
            } else say(tr("Alarm · ", "अलार्म · ") + clock(when));
          } catch (SecurityException ex) {
            say("Check exact alarm permission.");
          } catch (IllegalStateException ex) {
            say(tr("Alarm limit reached", "अलार्म सीमा पूरी हुई"));
          }
        };
    if (p.contains(type))
      new AlertDialog.Builder(this)
          .setMessage(tr("Replace existing ", "बदलें? ") + type + "?")
          .setPositiveButton(android.R.string.ok, (d, w) -> save.run())
          .setNegativeButton(android.R.string.cancel, null)
          .show();
    else save.run();
  }

  void stopAlert(String type) {
    boolean exists = p.contains(type) || Ring.active.contains(type);
    Alerts.cancel(this, type);
    say(
        (hi ? (type.equals(Alerts.TIMER) ? "टाइमर" : "अलार्म") : type)
            + (exists ? tr(" stopped", " बंद किया") : tr(" inactive", " चालू नहीं है")));
  }

  Button alarmButton;

  boolean hasRingingAlarm() {
    for (String id : Ring.active) if (Alerts.isAlarm(id)) return true;
    return false;
  }

  String findAlarm(int minute) {
    String key = Alerts.id(minute);
    if (p.contains(key)) return key;
    // Version 1.1 stored a single alarm under the bare key.
    if (p.contains(Alerts.ALARM)
        && clock(p.getLong(Alerts.ALARM, 0)).startsWith(key.substring(6))) return Alerts.ALARM;
    return null;
  }

  void cancelAlarm(int minute) {
    String match = null;
    for (String id : Ring.active) {
      if (Alerts.isAlarm(id) && (minute < 0 || id.equals(Alerts.id(minute)))) {
        Ring.dismiss(this, id);
        say(tr("Alarm dismissed", "अलार्म बंद किया"));
        return;
      }
    }
    if (minute >= 0) match = findAlarm(minute);
    else {
      ArrayList<String> alarms = Alerts.pending(p);
      if (alarms.size() > 1) {
        say(tr("Which alarm?", "कौन सा अलार्म?"));
        showAlarms();
        return;
      }
      if (!alarms.isEmpty()) match = alarms.get(0);
    }
    if (match == null) say(tr("No matching alarm", "ऐसा कोई अलार्म नहीं है"));
    else removeAlarm(match);
  }

  void removeAlarm(String id) {
    String time = p.contains(id) ? clock(p.getLong(id,0)).substring(0,5) : id.replace("Alarm ", "");
    Alerts.cancel(this, id);
    refresh();
    say(tr("Alarm stopped · ", "अलार्म बंद किया · ") + time);
  }

  void showAlarms() {
    ArrayList<String> ids = Alerts.pending(p);
    for (String id : Ring.active) if (Alerts.isAlarm(id)) ids.add(0,id);
    String[] labels = new String[ids.size()];
    SimpleDateFormat format = new SimpleDateFormat("EEE, d MMM · HH:mm",
        Locale.forLanguageTag(hi ? "hi-IN" : "en-IN"));
    for (int index = 0; index < ids.size(); index++) {
      String key = ids.get(index);
      labels[index] = Ring.active.contains(key)
          ? tr("Ringing · ", "बज रहा है · ") + key.replace("Alarm ", "")
          : format.format(new Date(p.getLong(key,0)));
    }
    AlertDialog.Builder builder = new AlertDialog.Builder(this)
        .setTitle(tr("Alarms", "अलार्म"))
        .setNegativeButton(android.R.string.cancel,null)
        .setPositiveButton(tr("+ Add alarm", "+ अलार्म जोड़ें"), (d,w) -> {
          Calendar now = Calendar.getInstance();
          new TimePickerDialog(this, (picker,h,m) -> {
            setAlert(new Command(Command.Action.ALARM,h*60+m,""));
          }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
        });
    if (ids.isEmpty()) builder.setMessage(tr("No alarms scheduled", "कोई अलार्म नहीं है"));
    else builder.setItems(labels,(dialog,index) -> {
      String id = ids.get(index);
      if (Ring.active.contains(id)) {
        removeAlarm(id);
        return;
      }
      new AlertDialog.Builder(this).setTitle(labels[index])
          .setPositiveButton(tr("Cancel alarm","अलार्म हटाएँ"),(d,w) -> removeAlarm(id))
          .setNegativeButton(tr("Keep","रखें"),null).show();
    });
    builder.show();
  }

  void refresh() {
    if (session == null && !"Cancel".contentEquals(speak.getText())
        && !"रद्द करें".contentEquals(speak.getText())) {
      String caption = WakeService.current == null ? tr("Tap to speak","बोलने के लिए दबाएँ")
          : tr("Alexa on · Tap to speak","Alexa चालू · बोलें");
      if (!caption.contentEquals(speak.getText())) speak.setText(caption);
    }
    StringBuilder s = new StringBuilder();
    if (Ring.active.contains(Alerts.TIMER)) s.append(tr("Timer ringing  ", "टाइमर बज रहा है  "));
    else if (p.contains(Alerts.TIMER)) {
      s.append(DurationText.countdown(Alerts.remaining(p))).append(tr(" left  ", " बाकी  "));
    }
    ArrayList<String> alarms = Alerts.pending(p);
    boolean ringing = hasRingingAlarm();
    if (ringing) s.append(tr("Alarm ringing", "अलार्म बज रहा है"));
    else if (!alarms.isEmpty()) {
      s.append(tr("Alarm ", "अलार्म ")).append(clock(p.getLong(alarms.get(0),0)).substring(0,5));
      if (alarms.size() > 1) s.append(" +").append(alarms.size()-1);
    }
    String button = ringing ? tr("Stop alarm","अलार्म बंद") : tr("Alarms","अलार्म")
        + (alarms.isEmpty() ? "" : " (" + alarms.size() + ")");
    if (!button.contentEquals(alarmButton.getText())) alarmButton.setText(button);
    String value =
        s.length() == 0 ? tr("  Try “timer 5 minutes”", "  कहें पाँच मिनट का टाइमर") : s.toString();
    if (!value.contentEquals(alerts.getText())) alerts.setText(value);
  }

  final Runnable tick =
      new Runnable() {
        public void run() {
          refresh();
          ui.postDelayed(this, 1000);
        }
      };

  protected void onResume() {
    super.onResume();
    WakeService.visible = new java.lang.ref.WeakReference<>(this);
    tick.run();
  }

  protected void onPause() {
    if (WakeService.visible.get() == this) WakeService.visible.clear();
    if (session != null) {
      session.close();
      status.setText(tr("Listening stopped", "सुनना बंद किया"));
    }
    ui.removeCallbacks(tick);
    super.onPause();
  }

  void fetch(Callable<String> task) {
    int n = generation;
    status.setText(tr("Checking…", "खोज रहे हैं…"));
    job =
        pool.submit(
            () -> {
              try {
                String result = task.call();
                ui.post(
                    () -> {
                      if (n == generation) {
                        say(result);
                      }
                    });
              } catch (Exception ex) {
                ui.post(
                    () -> {
                      if (n == generation)
                        say(tr("Check network or city.", "नेटवर्क और शहर जाँचें।"));
                    });
              }
            });
  }

  void startWake() {
    if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
      status.setText(tr("Enable an Android speech recognition service for hands-free commands.",
          "वॉइस कमांड के लिए फ़ोन की स्पीच सेवा चालू करें।"));
      return;
    }
    ArrayList<String> missing = new ArrayList<>();
    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0)
      missing.add(android.Manifest.permission.RECORD_AUDIO);
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0)
      missing.add("android.permission.POST_NOTIFICATIONS");
    if (!missing.isEmpty()) {
      requestPermissions(missing.toArray(new String[0]),9);
      return;
    }
    WakeService.channel(this);
    NotificationManager nm = getSystemService(NotificationManager.class);
    if (!nm.areNotificationsEnabled() || nm.getNotificationChannel(WakeService.CHANNEL).getImportance() == 0) {
      status.setText(tr("Enable Saathi wake notifications in Settings.","वेक नोटिफ़िकेशन चालू करें।"));
      return;
    }
    try {
      startForegroundService(new Intent(this,WakeService.class));
      status.setText(tr("Say Alexa, wait for the beep, then speak.",
          "Alexa बोलें, बीप के बाद आदेश दें।"));
    } catch (RuntimeException e) { status.setText(tr("Could not start wake word.","वेक वर्ड चालू नहीं हुआ।")); }
  }

  void setup() {
    cloud.stop();
    if (session != null) session.close();
    ScrollView sc = new ScrollView(this);
    LinearLayout box = line(false);
    box.setPadding(dp(16), 0, dp(16), 0);
    sc.addView(box);
    EditText city = field(tr("City for weather and AQI", "शहर"));
    city.setText(p.getString("city", ""));
    Button provider = btn(RecognizerChoice.label(this),MINT,() -> {});
    provider.setOnClickListener(v -> RecognizerChoice.choose(this,provider));
    add(box,provider,48,0);
    CheckBox clockChoice = new CheckBox(this);
    clockChoice.setText(tr("Use Fossify Clock","Fossify Clock इस्तेमाल करें"));
    clockChoice.setChecked(p.getBoolean(Fossify.KEY,false));
    add(box,clockChoice,48,0);
    add(box,label(tr("Keep Saathi open to send new alerts. Stop them in Fossify. Existing Saathi alerts stay here.",
        "नए अलर्ट के लिए साथी खुला रखें। उन्हें Fossify में बंद करें। पुराने अलर्ट यहीं रहेंगे।"),14,MUTED),-2,0);
    add(box, btn(tr("Optional · Ask + ElevenLabs","वैकल्पिक · पूछो + ElevenLabs"),
        PANEL, () -> SpeechSettings.open(this)), 48, 0);
    add(box, city, 48, 0);
    CheckBox wake = new CheckBox(this);
    wake.setText(tr("Wake word • Alexa","वेक वर्ड • Alexa"));
    wake.setChecked(WakeService.current != null);
    add(box,wake,48,0);
    add(box,label(tr("Keeps the mic on in the background. Wake detection stays on this device. "
        + "After activation, your voice provider may receive audio. Uses extra battery. Stop in notification.",
        "माइक बैकग्राउंड में चालू रहेगा। Alexa फ़ोन पर पहचाना जाता है। बीप के बाद वॉइस ऑनलाइन जा सकती है। नोटिफ़िकेशन से बंद करें।"),
        14,MUTED),-1,0);
    CheckBox talk = new CheckBox(this);
    talk.setText(tr("Speak replies", "जवाब बोलें"));
    talk.setChecked(p.getBoolean("talk", true));
    add(box, talk, 48, 0);
    add(
        box,
        label(
            "Try “play sunrise”, “alarm 7:30 am”, “weather in Jaipur” or “पाँच मिनट का टाइमर”.\n\n"
                + "Save a favorite • optional",
            15,
            INK),
        -1,
        0);
    EditText alias = field("Name, e.g. sunrise"), url = field("YouTube link or video ID");
    add(box, alias, 48, 0);
    add(box, url, 48, 0);
    add(
        box,
        label(
            "Enter just a saved name to remove it. Other searches use SimpMusic directly.",
            14,
            MUTED),
        -1,
        0);
    add(
        box,
        label(
            "City → Open-Meteo / CAMS (estimated Indian AQI for India, US AQI elsewhere). Song requests → SimpMusic. Your recognizer"
                + " may use the internet.",
            13,
            MUTED),
        -1,
        0);
    AlertDialog d =
        new AlertDialog.Builder(this)
            .setTitle("Saathi  /  Setup")
            .setView(sc)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .show();

    d.getButton(-1)
        .setOnClickListener(
            v -> {
              SharedPreferences.Editor e =
                  p.edit()
                      .putString("city", city.getText().toString().trim())
                      .putBoolean(Fossify.KEY,clockChoice.isChecked())
                      .putBoolean("talk", talk.isChecked());
              String name = Command.clean(alias.getText().toString()),
                  link = url.getText().toString().trim();
              if (!link.isEmpty() && (Music.id(link).isEmpty() || name.isEmpty())) {
                url.setError("Enter a name and valid link");
                return;
              }
              if (!name.isEmpty()) {
                if (link.isEmpty()) e.remove("song:" + name);
                else e.putString("song:" + name, Music.id(link));
              }
              e.apply();
              d.dismiss();
              status.setText(tr("Saved", "सेव हो गया"));
              if (wake.isChecked() && WakeService.current == null) startWake();
              if (!wake.isChecked() && WakeService.current != null)
                stopService(new Intent(this,WakeService.class));
            });
  }

  protected void onDestroy() {
    pause.restoreNow();
    cloud.close();
    if (session != null) session.close();
    generation++;
    music.close();
    pool.shutdownNow();
    ui.removeCallbacksAndMessages(null);
    if (tts != null) {
      tts.stop();
      tts.shutdown();
    }
    super.onDestroy();
  }
}
