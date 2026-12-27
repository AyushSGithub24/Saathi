package in.saathi.voice;

import android.content.SharedPreferences;
import java.io.*;
import java.net.URL;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;
import org.json.JSONArray;

/** Fixed HTTPS endpoints. No redirects, request logging, analytics or paid retries. */
final class SpeechApi {
  static final String GROQ = "groq", ELEVEN = "eleven", VOICE = "voiceId";
  static final String DEFAULT_VOICE = "JBFqnCBsd6RMkjVDRZzb";
  static final class Failure extends IOException {
    Failure(String reason) { super(reason); }
  }
  private static synchronized void reserve(SharedPreferences p, String provider, int units) throws Failure {
    boolean answer = "qa".equals(provider);
    boolean daily = !ELEVEN.equals(provider);
    String period = new java.text.SimpleDateFormat(daily ? "yyyyMMdd" : "yyyyMM",Locale.US).format(new Date());
    String name = provider + "Units";
    int used = period.equals(p.getString(provider+"Period","")) ? p.getInt(name,0) : 0;
    if (used + units > (answer ? 30 : 9000))
      throw new Failure(answer ? "Daily question limit reached" : "Monthly reply limit reached");
    if (!p.edit().putString(provider+"Period",period).putInt(name,used+units).commit())
      throw new Failure("Unable to save usage");
  }

  static String ask(SharedPreferences p,String question,boolean hi) throws Exception {
    if (!p.getBoolean("questions",false) || !p.contains(GROQ)) throw new Failure("Enable questions in Setup");
    String instructions="Answer the question for a speaker in one short sentence, under 160 characters, in "
        +(hi ? "Hindi (Devanagari)." : "English.")+" Plain speech only. No live data or tools. "
        +"Never claim to control a device, have performed an action, or know current events. Say when unsure.";
    JSONArray messages=new JSONArray()
        .put(new JSONObject().put("role","system").put("content",instructions))
        .put(new JSONObject().put("role","user").put("content",question));
    JSONObject body=new JSONObject().put("model","openai/gpt-oss-20b").put("messages",messages)
        .put("temperature",0.2).put("reasoning_effort","low").put("max_completion_tokens",384);
    byte[] result=post(p,"qa","https://api.groq.com/openai/v1/chat/completions","application/json",
        body.toString().getBytes(StandardCharsets.UTF_8),1);
    String text=new JSONObject(new String(result,StandardCharsets.UTF_8)).getJSONArray("choices")
        .getJSONObject(0).getJSONObject("message").getString("content").trim();
    if (text.isEmpty()) throw new Failure("No answer");
    return text.length()>220 ? text.substring(0,217)+"…" : text;
  }

  static byte[] synthesize(SharedPreferences p, String text, boolean hindi, String voice) throws Exception {
    if (!voice.matches("[A-Za-z0-9_-]{10,64}") || text.length()>240) throw new Failure("Check voice or reply length");
    JSONObject body = new JSONObject().put("text",text).put("model_id","eleven_flash_v2_5")
        .put("language_code", hindi ? "hi" : "en");
    return post(p,ELEVEN,"https://api.elevenlabs.io/v1/text-to-speech/"+voice+"?output_format=mp3_44100_128",
        "application/json",body.toString().getBytes(StandardCharsets.UTF_8),text.length());
  }

  static byte[] post(SharedPreferences p,String provider,String url,String type,byte[] data,int units)
      throws Exception {
    String secret;
    boolean groq = !ELEVEN.equals(provider);
    try { secret = Vault.open(p.getString(groq ? GROQ : ELEVEN,"")); }
    catch (Exception e) { throw new Failure("Re-enter API key"); }
    if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
    reserve(p,provider,units);
    HttpsURLConnection conn = (HttpsURLConnection) new URL(url).openConnection();
    conn.setInstanceFollowRedirects(false);
    conn.setConnectTimeout(5000);
    conn.setReadTimeout(10000);
    conn.setUseCaches(false);
    conn.setDoOutput(true);
    conn.setRequestMethod("POST");
    conn.setFixedLengthStreamingMode(data.length);
    conn.setRequestProperty("Content-Type",type);
    conn.setRequestProperty("Accept",groq ? "application/json" : "audio/mpeg");
    conn.setRequestProperty(groq ? "Authorization" : "xi-api-key",groq ? "Bearer "+secret : secret);
    try {
      try (OutputStream out = conn.getOutputStream()) { out.write(data); }
      int code = conn.getResponseCode();
      if (code == 401 || code == 403) throw new Failure("Check API key or quota ("+code+")");
      if (code == 429) throw new Failure("Provider limit reached");
      if (code != 200) throw new Failure("Provider error "+code);
      try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buf = new byte[8192];
        for (int n; (n = in.read(buf)) != -1;) {
          if (Thread.currentThread().isInterrupted() || out.size()+n > (groq ? 32768 : 1048576))
            throw new IOException();
          out.write(buf,0,n);
        }
        return out.toByteArray();
      }
    } finally { conn.disconnect(); }
  }
}
