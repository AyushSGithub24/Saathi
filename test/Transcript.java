package test.saathi;

import android.app.Activity;
import android.content.Intent;
import android.speech.RecognizerIntent;
import java.util.ArrayList;

public class Transcript extends Activity {
  public void onCreate(android.os.Bundle state) {
    super.onCreate(state);
    String language = getIntent().getStringExtra(RecognizerIntent.EXTRA_LANGUAGE);
    ArrayList<String> data = new ArrayList<>();
    data.add("hi-IN".equals(language) ? "पाँच मिनट का टाइमर लगाओ" : "weather in Jaipur");
    setResult(
        RESULT_OK, new Intent().putStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS, data));
    finish();
  }
}
