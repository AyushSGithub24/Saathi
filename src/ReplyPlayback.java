package in.saathi.voice;

import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

/** Track queued speech as well as audio that is already playing. */
final class ReplyPlayback extends UtteranceProgressListener {
  private final Handler ui = new Handler(Looper.getMainLooper());
  private int sequence;
  private String pending;
  private final Runnable expire = () -> pending = null;

  boolean active() { return pending != null; }

  void speak(TextToSpeech tts, String message) {
    String id = "saathi-reply-" + ++sequence;
    pending = id;
    ui.removeCallbacks(expire);
    ui.postDelayed(expire, 30000);
    if (tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) clear();
  }

  void clear() {
    pending = null;
    ui.removeCallbacks(expire);
  }

  private void finish(String id) {
    ui.post(() -> { if (id.equals(pending)) clear(); });
  }

  @Override public void onStart(String id) {}
  @Override public void onDone(String id) { finish(id); }
  @Override public void onError(String id) { finish(id); }
  @Override public void onStop(String id, boolean interrupted) { finish(id); }
}
