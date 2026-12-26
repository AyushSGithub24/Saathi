package in.saathi.voice;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

/** A single foreground request. Late callbacks from cancelled sessions are ignored. */
final class Voice implements RecognitionListener {
  private final Main app;
  private SpeechRecognizer engine;
  private final Runnable timeout = () -> onError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT);

  Voice(Main app) {
    this.app = app;
  }

  static Intent request(boolean hi) {
    return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, hi ? "hi-IN" : "en-IN")
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
  }

  void start() {
    app.speak.setText(app.tr("Cancel", "रद्द करें"));
    app.status.setText(app.tr("Starting microphone…", "माइक चालू हो रहा है…"));
    try {
      engine = RecognizerChoice.create(app);
      engine.setRecognitionListener(this);
      app.ui.postDelayed(timeout, 18000);
      engine.startListening(request(app.hi));
    } catch (SecurityException e) {
      onError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS);
    } catch (RuntimeException e) {
      onError(SpeechRecognizer.ERROR_CLIENT);
    }
  }

  void close() { close(null); }

  void close(String words) {
    if (app.session != this) return;
    app.pause.finish(words);
    app.session = null;
    app.ui.removeCallbacks(timeout);
    app.speak.setText(app.tr("Tap to speak", "बोलने के लिए दबाएँ"));
    if (engine != null) {
      engine.destroy();
      engine = null;
    }
  }

  public void onReadyForSpeech(Bundle params) {
    if (app.session == this) app.status.setText(app.tr("Listening…", "सुन रहा हूँ…"));
  }

  public void onEndOfSpeech() {
    if (app.session == this) app.status.setText(app.tr("Processing…", "समझ रहा हूँ…"));
  }

  public void onResults(Bundle results) {
    if (app.session != this) return;
    ArrayList<String> words = results == null ? null :
        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
    if (words == null || words.isEmpty() || words.get(0) == null || words.get(0).trim().isEmpty()) {
      onError(SpeechRecognizer.ERROR_NO_MATCH);
      return;
    }
    close(words.get(0));
    app.run(words.get(0));
  }

  public void onError(int code) {
    if (app.session != this) return;
    close();
    String message;
    switch (code) {
      case SpeechRecognizer.ERROR_NETWORK:
      case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
        message = app.tr("Check your internet connection.", "इंटरनेट कनेक्शन जाँचें।");
        break;
      case SpeechRecognizer.ERROR_AUDIO:
      case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
        message = app.tr("Check microphone access and Saathi’s microphone permission.",
            "माइक और साथी की माइक अनुमति जाँचें।");
        break;
      case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:
      case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:
        message = app.tr("English (India) unavailable. Check speech language settings.",
            "हिन्दी उपलब्ध नहीं है। वॉइस की भाषा जाँचें।");
        break;
      case SpeechRecognizer.ERROR_NO_MATCH:
      case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
        message = app.tr("No words detected. Tap and speak again.", "आवाज़ नहीं मिली। फिर से बोलें।");
        break;
      case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
        message = app.tr("Voice input is busy. Close other voice apps.", "दूसरे वॉइस ऐप बंद करें।");
        break;
      default:
        message = app.tr("Speech service unavailable. Check your phone’s voice input settings.",
            "वॉइस सेवा उपलब्ध नहीं है। फ़ोन की वॉइस सेटिंग जाँचें।");
    }
    app.voiceHelp(message + " (" + code + ")");
  }

  public void onBeginningOfSpeech() {}
  public void onRmsChanged(float rms) {}
  public void onBufferReceived(byte[] data) {}
  public void onPartialResults(Bundle partial) {}
  public void onEvent(int event, Bundle params) {}
}
