package in.saathi.voice;

import android.app.AlertDialog;
import android.content.*;
import android.content.pm.*;
import android.provider.Settings;
import android.speech.RecognitionService;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import java.util.*;

/** Choose a recognizer for Saathi only. Never change the device-wide default. */
final class RecognizerChoice {
  private static final String KEY = "androidRecognizer";
  static List<ServiceInfo> installed(Context context) {
    List<ServiceInfo> result = new ArrayList<>();
    for (ResolveInfo r : context.getPackageManager().queryIntentServices(
        new Intent(RecognitionService.SERVICE_INTERFACE), 0)) {
      ServiceInfo s = r.serviceInfo;
      if (s != null && s.exported && s.enabled && s.applicationInfo.enabled) result.add(s);
    }
    return result;
  }

  private static String id(ServiceInfo s) {
    return new ComponentName(s.packageName,s.name).flattenToString();
  }

  private static String selected(Context c) {
    return Alerts.prefs(c).getString(KEY,"");
  }

  static SpeechRecognizer create(Context context) {
    String selected = selected(context);
    List<ServiceInfo> options = installed(context);
    if (selected.isEmpty()) {
      String system = Settings.Secure.getString(context.getContentResolver(),"voice_recognition_service");
      if ((system == null || system.trim().isEmpty()) && options.size() == 1)
        selected = id(options.get(0));
      else return SpeechRecognizer.createSpeechRecognizer(context);
    }
    for (ServiceInfo s : options) {
      if (id(s).equals(selected))
        return SpeechRecognizer.createSpeechRecognizer(context,new ComponentName(s.packageName,s.name));
    }
    throw new IllegalStateException("Selected recognizer unavailable");
  }

  static String label(Main m) {
    String value = selected(m);
    List<ServiceInfo> options=installed(m);
    String name=m.tr("System default","फ़ोन का डिफ़ॉल्ट");
    if (options.isEmpty()) name=m.tr("No service","सेवा नहीं मिली");
    else if (!value.isEmpty()) {
      name=m.tr("Unavailable","उपलब्ध नहीं");
      for (ServiceInfo s : options)
        if (value.equals(id(s))) name=s.applicationInfo.loadLabel(m.getPackageManager()).toString();
    }
    return m.tr("Voice input · ","वॉइस इनपुट · ")+name;
  }

  static void choose(Main m, Button button) {
    ArrayList<String> keys=new ArrayList<>(), labels=new ArrayList<>();
    keys.add("");
    labels.add(m.tr("Android system default","फ़ोन का डिफ़ॉल्ट"));
    for (ServiceInfo s : installed(m)) {
      keys.add(id(s));
      labels.add(s.applicationInfo.loadLabel(m.getPackageManager())+"\n"+s.packageName);
    }
    new AlertDialog.Builder(m)
        .setTitle(m.tr("Android voice input","Android वॉइस इनपुट"))
        .setSingleChoiceItems(labels.toArray(new String[0]),keys.indexOf(selected(m)),(dialog,index) -> {
          Alerts.prefs(m).edit().putString(KEY,keys.get(index)).putBoolean("popup",false).apply();
          button.setText(label(m));
          dialog.dismiss();
        })
        .setNeutralButton(m.tr("Voice settings","वॉइस सेटिंग"),(d,w) -> {
          try { m.startActivity(new Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)); }
          catch (RuntimeException e) { m.startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        })
        .setNegativeButton(android.R.string.cancel,null).show();
  }
}
