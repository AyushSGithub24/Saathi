package in.saathi.voice;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.*;
import android.widget.*;

final class SpeechSettings {
  static EditText limit(Main m, String label, String key, int fallback) {
    EditText field = m.field(label);
    field.setInputType(InputType.TYPE_CLASS_NUMBER);
    field.setText(Integer.toString(m.p.getInt(key,fallback)));
    return field;
  }

  static boolean saveLimit(EditText field, String key, SharedPreferences.Editor changes) {
    String value = field.getText().toString().trim();
    if (!value.matches("[0-9]{1,5}")) {
      field.setError("Enter 0 to 99999");
      return false;
    }
    changes.putInt(key,Integer.parseInt(value));
    return true;
  }
  static EditText password(Main m,String name, String provider) {
    EditText e=m.field(m.p.contains(provider) ? name+" • saved" : name+" API key");
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
    e.setSaveEnabled(false);
    return e;
  }

  static boolean saveKey(EditText input,String name,SharedPreferences.Editor changes) throws Exception {
    String key=input.getText().toString().trim();
    if (key.isEmpty()) return true;
    if (key.equals("-")) { changes.remove(name); return true; }
    if (!key.matches("[A-Za-z0-9_.-]{16,170}")) {
      input.setError("Check the API key"); return false;
    }
    changes.putString(name,Vault.seal(key));
    return true;
  }

  static void open(Main m) {
    LinearLayout box=m.line(false);
    box.setPadding(m.dp(14),0,m.dp(14),0);
    ScrollView scroll=new ScrollView(m);
    scroll.addView(box);
    m.add(box,m.label(m.tr("Optional • Each saved key activates that service. Use free accounts only. Leave blank to keep a key, or enter - to remove it.",
        "कुंजी सेव करते ही सेवा चालू होगी। खाली छोड़ें या हटाने के लिए - लिखें। केवल फ़्री खाते इस्तेमाल करें।"),15,Main.INK),-1,0);
    m.add(box,m.label(m.tr("1   Groq • questions only","1   Groq • सिर्फ सवाल"),17,Main.MINT),-1,0);
    m.add(box,m.label(m.tr("Only question text goes to Groq. Android handles speech without a Saathi daily limit.",
        "Groq को केवल सवाल का टेक्स्ट मिलता है। वॉइस इनपुट Android से होता है।"),14,Main.MUTED),-1,0);
    EditText groq=password(m,"Groq",SpeechApi.GROQ);
    m.add(box,groq,48,0);
    CheckBox ask = new CheckBox(m);
    ask.setText(m.tr("Ask / पूछो • send questions to Groq (30/day)",
        "पूछो / Ask • सवाल Groq को भेजें (30 प्रतिदिन)"));
    ask.setChecked(m.p.getBoolean("questions",false));
    m.add(box,ask,-1,0);
    CheckBox fallback = new CheckBox(m);
    fallback.setText(m.tr("Use Groq for questions when Gemini reaches a limit",
        "Gemini की सीमा पूरी होने पर सवाल Groq को भेजें"));
    fallback.setChecked(m.p.getBoolean(Gemini.GROQ_FALLBACK,false));
    m.add(box,fallback,-1,0);
    EditText gemini=password(m,"Gemini",Gemini.KEY);
    m.add(box,m.label(m.tr("Gemini handles Ask and jokes when a key is saved. Only text is sent. Provider quotas apply.",
        "कुंजी सेव होने पर Gemini सवाल और चुटकुले संभालता है। सिर्फ टेक्स्ट भेजा जाता है।"),14,Main.MUTED),-1,0);
    m.add(box,gemini,48,0);
    m.add(box,m.label(GeminiBudget.usage(m.p),14,Main.MUTED),-1,0);
    EditText day = limit(m,"Gemini requests per day",GeminiBudget.DAY_LIMIT,GeminiBudget.DEFAULT_DAY);
    EditText month = limit(m,"Gemini requests per month",GeminiBudget.MONTH_LIMIT,GeminiBudget.DEFAULT_MONTH);
    m.add(box,m.label(m.tr("Gemini requests per day and per month. Set either to 0 to pause Gemini.",
        "प्रतिदिन और प्रतिमाह Gemini अनुरोध। Gemini रोकने के लिए 0 लिखें।"),14,Main.MUTED),-1,0);
    m.add(box,day,48,0);
    m.add(box,month,48,0);
    m.add(box,m.label(m.tr("2   ElevenLabs • spoken replies","2   ElevenLabs • जवाब"),17,Main.MINT),-1,0);
    m.add(box,m.label(m.tr("Sends reply text. Limit 9,000 characters/month on this device. Android voice is the backup.",
        "जवाब का टेक्स्ट भेजा जाएगा। महीने में 9,000 अक्षर। बैकअप में फ़ोन की आवाज़।"),14,Main.MUTED),-1,0);
    EditText eleven=password(m,"ElevenLabs",SpeechApi.ELEVEN);
    m.add(box,eleven,48,0);
    EditText voice=m.field("Optional voice ID • default George");
    voice.setText(m.p.getString(SpeechApi.VOICE,""));
    m.add(box,voice,48,0);
    m.add(box,m.label("Voice by ElevenLabs • Flash v2.5. Provider quotas and charges depend on your account.",13,Main.MUTED),-1,0);
    AlertDialog dialog=new AlertDialog.Builder(m).setTitle(m.tr("Optional services","वैकल्पिक सेवाएँ"))
        .setView(scroll).setPositiveButton("Save",null).setNegativeButton("Cancel",null).create();
    dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    dialog.show();
    dialog.getButton(-1).setOnClickListener(v -> {
      try {
        SharedPreferences.Editor edit=m.p.edit();
        if (!saveLimit(day,GeminiBudget.DAY_LIMIT,edit) || !saveLimit(month,GeminiBudget.MONTH_LIMIT,edit)) return;
        if (!saveKey(groq,SpeechApi.GROQ,edit) || !saveKey(eleven,SpeechApi.ELEVEN,edit)) return;
        if (!saveKey(gemini,Gemini.KEY,edit)) return;
        String value=voice.getText().toString().trim();
        if (value.isEmpty()) edit.remove(SpeechApi.VOICE);
        else if (value.matches("[A-Za-z0-9_-]{10,64}")) edit.putString(SpeechApi.VOICE,value);
        else { voice.setError("Enter a voice ID or clear this field"); return; }
        edit.putBoolean("questions",ask.isChecked())
            .putBoolean(Gemini.GROQ_FALLBACK,fallback.isChecked()).apply();
        dialog.dismiss();
        Toast.makeText(m,m.tr("Speech settings saved","वॉइस सेटिंग सेव हो गई"),Toast.LENGTH_SHORT).show();
      } catch (Exception ex) {
        Toast.makeText(m,"Android Keystore unavailable. Keys were not saved.",Toast.LENGTH_LONG).show();
      }
    });
  }
}
