package in.saathi.voice;

import android.content.SharedPreferences;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Gemini {
  static final String KEY = "gemini_question_key";
  static final String GROQ_FALLBACK = "gemini_groq_fallback";

  private static boolean canUseGroq(SharedPreferences prefs, Command cmd) {
    return cmd.action == Command.Action.ASK && prefs.getBoolean(GROQ_FALLBACK,false)
        && prefs.getBoolean("questions",false) && prefs.contains(SpeechApi.GROQ);
  }

  static String respond(SharedPreferences prefs, Command cmd, boolean hindi) throws Exception {
    boolean joke = cmd.action == Command.Action.JOKE;
    if (joke && !cmd.query.isEmpty()) hindi = "hi".equals(cmd.query);
    if (!prefs.contains(KEY)) {
      if (!joke) return SpeechApi.ask(prefs, cmd.query, hindi);
      if (hindi) return "हिंदी चुटकुले के लिए वैकल्पिक सेवाओं में Gemini कुंजी जोड़ें।";
      JSONObject item = new JSONArray(Online.read("https://official-joke-api.appspot.com/jokes/programming/random"))
          .getJSONObject(0);
      return item.getString("setup") + " " + item.getString("punchline");
    }
    String prompt = "Reply in " + (hindi ? "Hindi" : "English") + " for a voice assistant. "
        + (joke ? "Tell one short family-friendly joke." : "Answer briefly in plain text. Question: " + cmd.query);
    JSONObject body = new JSONObject().put("contents", new JSONArray().put(new JSONObject()
        .put("parts", new JSONArray().put(new JSONObject().put("text", prompt)))))
        .put("generationConfig", new JSONObject().put("maxOutputTokens", 384));
    String key = Vault.open(prefs.getString(KEY, ""));
    if (!GeminiBudget.reserve(prefs)) {
      if (canUseGroq(prefs,cmd)) return SpeechApi.ask(prefs,cmd.query,hindi);
      return hindi ? "Gemini अनुरोध की सीमा पूरी हो गई है।" : "Your Gemini request limit has been reached.";
    }
    URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent");
    HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
    connection.setInstanceFollowRedirects(false);
    connection.setConnectTimeout(7500);
    connection.setReadTimeout(12000);
    connection.setRequestMethod("POST");
    connection.setDoOutput(true);
    connection.setRequestProperty("Content-Type", "application/json");
    connection.setRequestProperty("x-goog-api-key", key);
    try {
      try (OutputStream out = connection.getOutputStream()) {
        out.write(body.toString().getBytes(StandardCharsets.UTF_8));
      }
      int status = connection.getResponseCode();
      if (status == 429) {
        if (canUseGroq(prefs,cmd)) return SpeechApi.ask(prefs,cmd.query,hindi);
        return hindi ? "Gemini की सेवा सीमा पूरी हो गई है।" : "Gemini is rate limited or out of quota.";
      }
      if (status == 401 || status == 403 || status == 400)
        return hindi ? "Gemini कुंजी और प्रोजेक्ट की सेटिंग जाँचें।" : "Gemini rejected the request. Check the API key and project.";
      if (status != 200) throw new IOException("Gemini request rejected");
      try (InputStream in = connection.getInputStream(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
        byte[] buffer = new byte[2048];
        int read;
        while ((read = in.read(buffer)) != -1) {
          if (bytes.size() + read > 65536) throw new IOException("Gemini response too large");
          bytes.write(buffer, 0, read);
        }
        JSONArray parts = new JSONObject(bytes.toString("UTF-8")).getJSONArray("candidates")
            .getJSONObject(0).getJSONObject("content").getJSONArray("parts");
        StringBuilder reply = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
          JSONObject part = parts.getJSONObject(i);
          if (!part.optBoolean("thought")) reply.append(part.optString("text", "")).append(' ');
        }
        String result = reply.toString().trim();
        if (result.isEmpty()) throw new IOException("Empty Gemini response");
        return result;
      }
    } finally {
      connection.disconnect();
    }
  }
}
