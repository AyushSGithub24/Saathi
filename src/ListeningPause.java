package in.saathi.voice;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import java.util.function.BooleanSupplier;

/** Own a pause only when music was active immediately before this voice request. */
final class ListeningPause {
  private final AudioManager audio;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private boolean owned;
  private final BooleanSupplier speaking;
  private int waits;
  private final Runnable restore = this::restoreAfterSpeech;

  ListeningPause(Context context, BooleanSupplier speaking) {
    this.speaking = speaking;
    audio = context.getSystemService(AudioManager.class);
  }

  static void media(AudioManager audio, int code) {
    audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));
    audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,code));
  }

  void begin() {
    ui.removeCallbacks(restore);
    if (audio.isMusicActive() && audio.getMode()==AudioManager.MODE_NORMAL) {
      media(audio,KeyEvent.KEYCODE_MEDIA_PAUSE);
      owned=true;
    }
  }

  void finish(String words) {
    ui.removeCallbacks(restore);
    if (!owned) return;
    Command.Action action=words == null ? Command.Action.UNKNOWN : Command.parse(words).action;
    if (!ResumeRule.restore(action,!Ring.active.isEmpty())) owned=false;
    else {
      waits = 0;
      ui.postDelayed(restore,320);
    }
  }

  void holdForReply() {
    begin();
    if (!owned) return;
    waits = 0;
    // Some engines start playback asynchronously after the reply is queued.
    ui.postDelayed(restore, 1500);
  }

  // Android may count the spoken confirmation as music. Do not mistake it
  // for an external player that already resumed.
  private void restoreAfterSpeech() {
    if (!owned) return;
    if (waits++ < 100 && speaking.getAsBoolean()) {
      ui.postDelayed(restore,200);
      return;
    }
    restoreNow();
  }

  void override(int key) {
    if (key==KeyEvent.KEYCODE_MEDIA_PLAY || key==KeyEvent.KEYCODE_MEDIA_PAUSE) {
      ui.removeCallbacks(restore);
      owned=false;
    }
  }

  void restoreNow() {
    ui.removeCallbacks(restore);
    if (!owned) return;
    owned=false;
    // Android's music-active flag can remain set by the TTS audio track.
    // PLAY is explicit, so it does not toggle an already playing session.
    if (audio.getMode()==AudioManager.MODE_NORMAL)
      media(audio,KeyEvent.KEYCODE_MEDIA_PLAY);
  }
}
