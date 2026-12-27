package in.saathi.voice;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;
import java.util.*;
import java.util.concurrent.*;
import java.lang.ref.WeakReference;

/** Opt-in microphone service. All state except the capture loop lives on the main thread. */
public final class WakeService extends Service {
  static final String CHANNEL = "wake";
  static WeakReference<Main> visible = new WeakReference<>(null);
  static WakeService current;
  static final String STOP = "in.saathi.voice.STOP_WAKE";
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService worker = Executors.newSingleThreadExecutor();
  private final ExecutorService web = Executors.newSingleThreadExecutor();
  private volatile boolean capture;
  private volatile boolean ended;
  private WakeModel model;
  private PowerManager.WakeLock lock;
  private ToneGenerator tone;
  private SpeechRecognizer recognizer;
  ListeningPause pause;
  private CloudVoice cloud;
  private TextToSpeech tts;
  private boolean ready, busy;
  private BackgroundCommands background;
  private int turn;
  private final Runnable timeout = () -> finishCommand(null, 6);
  private final Runnable restart = this::arm;

  public IBinder onBind(Intent intent) { return null; }
  boolean hindi() { return Alerts.prefs(this).getBoolean("hi",false); }
  String tr(String en,String hi) { return hindi() ? hi : en; }

  static void channel(Context context) {
    NotificationChannel c = new NotificationChannel(CHANNEL,"Alexa wake word",NotificationManager.IMPORTANCE_LOW);
    c.setSound(null,null);
    context.getSystemService(NotificationManager.class).createNotificationChannel(c);
  }

  private Notification notification(String text) {
    PendingIntent open = PendingIntent.getActivity(this, 0,
        new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE);
    PendingIntent stop = PendingIntent.getService(this, 0,
        new Intent(this,WakeService.class).setAction(STOP), PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.wave)
        .setContentTitle("Saathi • " + tr("Microphone active","माइक चालू"))
        .setContentText(text).setContentIntent(open).setOnlyAlertOnce(true)
        .setOngoing(true).setVisibility(Notification.VISIBILITY_PRIVATE)
        .addAction(new Notification.Action.Builder(null,tr("Stop listening","सुनना बंद करें"),stop).build())
        .build();
  }

  public int onStartCommand(Intent i,int flags,int id) {
    if (i == null || STOP.equals(i.getAction())) {
      stopSelf();
      return START_NOT_STICKY;
    }
    if (current != null) return START_NOT_STICKY;
    try {
      channel(this);
      startForeground(81, notification(tr("Starting…","शुरू हो रहा है…")));
      pause = new ListeningPause(this,this::speaking);
      current = this;
      cloud = new CloudVoice(this);
      lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Saathi:Wake");
      lock.acquire();
      try { tone = new ToneGenerator(AudioManager.STREAM_MUSIC,50); } catch (RuntimeException ignored) {}
      tts = new TextToSpeech(this, result -> ready = result == TextToSpeech.SUCCESS);
      tts.setOnUtteranceProgressListener(replyPlayback);
      background = new BackgroundCommands(this,web,ui);
      arm();
    } catch (RuntimeException e) { failed(); }
    return START_NOT_STICKY;
  }

  private void failed() {
    if (ended) return;
    String msg = tr("Wake word stopped. Check microphone and speech input.",
        "वेक वर्ड बंद हुआ। माइक और वॉइस इनपुट जाँचें।");
    Main main = visible.get();
    if (main != null) main.status.setText(msg);
    Toast.makeText(this,msg,Toast.LENGTH_LONG).show();
    stopSelf();
  }

  private void arm() {
    if (ended || busy || capture) return;
    if (speaking()) {
      ui.postDelayed(restart,500);
      return;
    }
    capture = true;
    worker.execute(this::record);
  }

  private boolean speaking() {
    Main main = visible.get();
    return cloud.speaking || replyPlayback.active() || (ready && tts.isSpeaking())
        || (main != null && (main.cloud.speaking || main.replyPlayback.active() || main.ready && main.tts.isSpeaking()));
  }

  private void record() {
    AudioRecord mic = null;
    android.media.audiofx.AcousticEchoCanceler echo = null;
    boolean match = false;
    try {
      if (model == null) model = new WakeModel(this);
      if (!capture) return;
      model.reset();
      int min = AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
      if (min < 0) throw new IllegalStateException();
      boolean cancelEcho = android.media.audiofx.AcousticEchoCanceler.isAvailable();
      mic = new AudioRecord(cancelEcho ? MediaRecorder.AudioSource.VOICE_COMMUNICATION
          : MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,AudioFormat.CHANNEL_IN_MONO,
          AudioFormat.ENCODING_PCM_16BIT,Math.max(min,10240));
      if (cancelEcho) {
        try {
          echo = android.media.audiofx.AcousticEchoCanceler.create(mic.getAudioSessionId());
          if (echo != null) echo.setEnabled(true);
        } catch (RuntimeException ignored) {}
      }
      mic.startRecording();
      if (mic.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException();
      ui.post(() -> {
        if (!ended && capture) notifyState(tr("Listening locally for Alexa","Alexa के लिए सुन रहा हूँ"));
      });
      short[] data = new short[WakeModel.BLOCK];
      int hits = 0;
      while (capture) {
        int offset = 0;
        while (offset < data.length && capture) {
          int n = mic.read(data,offset,data.length-offset);
          if (n <= 0) throw new IllegalStateException();
          offset += n;
        }
        if (!capture) break;
        float score = model.accept(data);
        hits = score >= 0.55f ? hits+1 : 0;
        if (hits >= 2 || score >= 0.92f) { match = true; break; }
      }
    } catch (Exception | LinkageError e) {
      if (capture) ui.post(this::failed);
    } finally {
      if (echo != null) echo.release();
      if (mic != null) {
        try { mic.stop(); } catch (IllegalStateException ignored) {}
        mic.release();
      }
      if (model != null) model.reset();
    }
    if (match) ui.post(() -> {
      if (capture && !ended && !speaking()) begin();
      else if (!ended && capture) { capture = false; arm(); }
    });
  }

  void tap() {
    if (busy) finishCommand(null,0);
    else begin();
  }

  private void begin() {
    if (busy || ended) return;
    busy = true;
    pause.begin();
    cloud.stop();
    capture = false;
    ui.removeCallbacks(restart);
    int token = ++turn;
    if (ready) tts.stop();
    Main main = visible.get();
    if (main != null) {
      main.cloud.stop();
      if (main.ready) main.tts.stop();
      main.generation++;
      main.music.close();
      main.speak.setText(tr("Cancel","रद्द करें"));
      main.status.setText(tr("Starting microphone…","माइक चालू हो रहा है…"));
    }
    // Queued after record() so Android's recognizer gets exclusive microphone access.
    worker.execute(() -> ui.postDelayed(() -> {
      if (ended || !busy || token != turn) return;
      try {
        recognizer = RecognizerChoice.create(this);
        recognizer.setRecognitionListener(new Listener(token));
        ui.postDelayed(timeout,18000);
        recognizer.startListening(Voice.request(hindi()));
      } catch (RuntimeException e) { finishCommand(null,5); }
    }, 320));
  }

  private final class Listener implements RecognitionListener {
    final int token;
    Listener(int n) { token = n; }
    boolean live() { return !ended && busy && turn == token; }
    public void onReadyForSpeech(Bundle b) {
      if (!live()) return;
      String msg = tr("Listening for your command…","आदेश सुन रहा हूँ…");
      notifyState(msg);
      display(msg);
      if (tone != null) tone.startTone(ToneGenerator.TONE_PROP_BEEP,100);
    }
    public void onResults(Bundle b) {
      if (!live()) return;
      ArrayList<String> text = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
      finishCommand(text == null || text.isEmpty() ? null : text.get(0),7);
    }
    public void onError(int error) { if (live()) finishCommand(null,error); }
    public void onBeginningOfSpeech() {}
    public void onEndOfSpeech() {}
    public void onRmsChanged(float value) {}
    public void onBufferReceived(byte[] data) {}
    public void onPartialResults(Bundle b) {}
    public void onEvent(int event,Bundle data) {}
  }

  private void finishCommand(String text,int error) {
    if (ended || !busy) return;
    busy = false;
    cloud.stop();
    ui.removeCallbacks(timeout);
    if (recognizer != null) { recognizer.destroy(); recognizer = null; }
    Main main = visible.get();
    if (main != null) main.speak.setText(main.tr("Tap to speak","बोलने के लिए दबाएँ"));
    pause.finish(text);
    notifyState(tr("Resuming wake word…","फिर से सुनने की तैयारी…"));
    if (text == null || text.trim().isEmpty()) {
      display(error == 0 ? tr("Cancelled","रद्द किया") :
          tr("No command. Check voice input.","आदेश नहीं मिला। वॉइस इनपुट जाँचें।") + " ("+error+")");
      if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { failed(); return; }
    } else {
      text = text.replaceFirst("(?i)^(?:alexa|अलेक्सा|एलेक्सा)[, ]+","");
      if (main != null) main.run(text);
      else background.run(Command.parse(text));
    }
    ui.postDelayed(restart,1100);
  }

  private void notifyState(String message) {
    getSystemService(NotificationManager.class).notify(81,notification(message));
  }
  void display(String message) {
    Main main = visible.get();
    if (main != null && !ended) main.status.setText(message);
  }
  void reply(String message) {
    if (ended) return;
    display(message);
    if (!Alerts.prefs(this).getBoolean("talk",true)) return;
    if (Ring.active.isEmpty()) pause.holdForReply();
    if (cloud.output()) cloud.speak(message,SpokenText.hindi(message), reason -> systemReply(message));
    else systemReply(message);
  }
  private final ReplyPlayback replyPlayback = new ReplyPlayback();
  void systemReply(String message) {
    if (ready && Alerts.prefs(this).getBoolean("talk",true) &&
        tts.setLanguage(Locale.forLanguageTag(SpokenText.hindi(message) ? "hi-IN" : "en-IN")) >= 0) {
      if (Ring.active.isEmpty()) pause.holdForReply();
      replyPlayback.speak(tts,message.split("  ·  ")[0]);
    }
  }

  public void onDestroy() {
    ended = true;
    if (pause != null) pause.restoreNow();
    if (cloud != null) cloud.close();
    capture = false;
    current = null;
    ui.removeCallbacksAndMessages(null);
    if (recognizer != null) recognizer.destroy();
    if (tone != null) tone.release();
    if (tts != null) { tts.stop(); tts.shutdown(); }
    if (background != null) background.close();
    web.shutdownNow();
    worker.execute(() -> { if (model != null) model.close(); });
    worker.shutdown();
    if (lock != null && lock.isHeld()) lock.release();
    Main main = visible.get();
    if (main != null) main.speak.setText(main.tr("Tap to speak","बोलने के लिए दबाएँ"));
    stopForeground(true);
    super.onDestroy();
  }
}
