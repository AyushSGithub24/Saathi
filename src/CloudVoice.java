package in.saathi.voice;

import android.content.*;
import android.media.*;
import android.os.*;
import android.util.LruCache;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One optional spoken reply at a time per host. All UI callbacks run on main. */
final class CloudVoice {
  private static final LruCache<String,byte[]> replies = new LruCache<String,byte[]>(1048576) {
    protected int sizeOf(String key,byte[] value) { return value.length; }
  };
  private final SharedPreferences p;
  private final Handler ui = new Handler(Looper.getMainLooper());
  private final ExecutorService pool = Executors.newSingleThreadExecutor();
  private Future<?> pending;
  private MediaPlayer player;
  private volatile int ticket;
  boolean speaking;

  CloudVoice(Context context) { p=Alerts.prefs(context); }
  boolean output() { return p.contains(SpeechApi.ELEVEN); }

  void stop() {
    ticket++;
    if (pending != null) pending.cancel(true);
    if (player != null) player.release();
    player=null;  pending=null;
    speaking=false;
    ui.removeCallbacksAndMessages(null);
  }
  void close() { stop(); pool.shutdownNow(); }

  void speak(String message,boolean hi,Consumer<String> fallback) {
    stop();
    speaking=true;
    int id=ticket;
    String text=SpokenText.format(message,hi);
    String voice=p.getString(SpeechApi.VOICE,SpeechApi.DEFAULT_VOICE);
    String key=voice+"|"+hi+"|"+text;
    pending=pool.submit(() -> {
      try {
        byte[] bytes=replies.get(key);
        if (bytes==null) {
          bytes=SpeechApi.synthesize(p,text,hi,voice);
          if (bytes.length<32) throw new java.io.IOException();
          replies.put(key,bytes);
        }
        byte[] audio=bytes;
        ui.post(() -> { if (ticket==id) play(id,audio,fallback); });
      } catch (Exception e) {
        String reason=e instanceof SpeechApi.Failure ? e.getMessage() : "Check network";
        ui.post(() -> { if (ticket==id) { stop(); fallback.accept(reason); } });
      }
    });
  }

  private void play(int id,byte[] bytes,Consumer<String> fallback) {
    try {
      player=new MediaPlayer();
      player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
          .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
      player.setDataSource(new MediaDataSource(){
        public long getSize() { return bytes.length; }
        public int readAt(long pos,byte[] dest,int off,int len) {
          if (pos<0 || pos>=bytes.length) return -1;
          int n=Math.min(len,bytes.length-(int)pos);
          System.arraycopy(bytes,(int)pos,dest,off,n);
          return n;
        }
        public void close() {}
      });
      player.setOnPreparedListener(mp -> { if (ticket==id) mp.start(); });
      player.setOnCompletionListener(mp -> { if (ticket==id) stop(); });
      player.setOnErrorListener((mp,a,b) -> {
        if (ticket==id) { stop(); fallback.accept("Audio playback failed"); }
        return true;
      });
      player.prepareAsync();
    } catch (Exception e) { stop(); fallback.accept("Audio playback failed"); }
  }
}
