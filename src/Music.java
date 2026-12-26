package in.saathi.voice;

import android.content.*;
import android.media.*;
import android.media.browse.MediaBrowser;
import android.media.session.MediaController;
import android.net.Uri;
import android.os.*;
import android.view.KeyEvent;
import java.util.regex.*;

final class Music {
  static final String PKG = "com.maxrave.simpmusic";
  final Context app;
  final java.util.function.Consumer<String> status, say;
  final boolean hi;
  String tr(String en, String hindi) { return hi ? hindi : en; }
  MediaBrowser browser;
  final Handler ui = new Handler(Looper.getMainLooper());

  Music(Main a) {
    this(a, a.hi, text -> a.status.setText(text), a::say);
  }

  Music(Context context, boolean hindi, java.util.function.Consumer<String> display,
      java.util.function.Consumer<String> speech) {
    app = context;
    hi = hindi;
    status = display;
    say = speech;
  }

  void key(int code) {
    AudioManager am = app.getSystemService(AudioManager.class);
    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
  }

  static String id(String input) {
    if (input.matches("[a-zA-Z0-9_-]{11}")) return input;
    Matcher m =
        Pattern.compile("(?:youtu[.]be/|[?&]v=|/shorts/)([a-zA-Z0-9_-]{11})(?:[?&#]|$)")
            .matcher(input);
    return m.find() ? m.group(1) : "";
  }

  void link(String video) {
    if (!video.matches("[a-zA-Z0-9_-]{11}")) {
      say.accept("Invalid video ID");
      return;
    }
    try {
      app.startActivity(
          new Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/watch?v=" + video))
              .setPackage(PKG));
    } catch (RuntimeException e) {
      say.accept("Check SimpMusic installation and link settings.");
    }
  }

  void close() {
    ui.removeCallbacksAndMessages(null);
    if (browser != null) {
      browser.disconnect();
      browser = null;
    }
  }

  void search(String q) {
    close();
    String stored = Alerts.prefs(app).getString("song:" + q, "");
    if (!stored.isEmpty() && app instanceof Main) {
      link(stored);
      return;
    }
    status.accept(tr("Asking SimpMusic…", "गाना खोज रहे हैं…"));
    Intent service = new Intent("android.media.browse.MediaBrowserService").setPackage(PKG);
    android.content.pm.ResolveInfo info = app.getPackageManager().resolveService(service, 0);
    if (info == null) {
      failed();
      return;
    }
    browser =
        new MediaBrowser(
            app,
            new ComponentName(PKG, info.serviceInfo.name),
            new MediaBrowser.ConnectionCallback() {
              public void onConnected() {
                if (browser == null) return;
                try {
                  MediaController c = new MediaController(app, browser.getSessionToken());
                  c.getTransportControls().playFromSearch(q, null);
                  status.accept(
                      tr("Searching SimpMusic for “" + q + "”", "खोज रहे हैं • " + q));
                  ui.removeCallbacksAndMessages(null);
                  ui.postDelayed(
                      new Runnable() {
                        int attempts;

                        public void run() {
                          android.media.session.PlaybackState state = c.getPlaybackState();
                          MediaMetadata meta = c.getMetadata();
                          if (state != null
                              && state.getState()
                                  == android.media.session.PlaybackState.STATE_PLAYING
                              && meta != null) {
                            status.accept(
                                tr("Playing • ", "चल रहा है • ")
                                    + meta.getDescription().getTitle());
                            close();
                          } else if (++attempts < 20) ui.postDelayed(this, 1000);
                          else {
                            status.accept(
                                tr("Check playback in SimpMusic.", "SimpMusic में जाँचें।"));
                            close();
                          }
                        }
                      },
                      1800);
                } catch (RuntimeException ex) {
                  failed();
                }
              }

              public void onConnectionFailed() {
                failed();
              }
            },
            null);
    try {
      browser.connect();
      ui.postDelayed(this::failed, 10000);
    } catch (RuntimeException ex) {
      failed();
    }
  }

  void failed() {
    close();
    say.accept(
        tr(
            "Open SimpMusic first or save a link in Setup.",
            "पहले SimpMusic खोलें या लिंक जोड़ें।"));
  }
}
