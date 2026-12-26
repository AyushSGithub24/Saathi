package test.saathi;
import android.speech.*;
import android.os.*;
import android.content.Intent;
import java.util.ArrayList;

public class MockSpeech extends RecognitionService {
  public void onStartListening(Intent intent, Callback callback) {
    try {
      callback.readyForSpeech(new Bundle());
      if(intent.hasExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE)){
        callback.error(SpeechRecognizer.ERROR_NETWORK);
        return;
      }
      String lang=intent.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE);
      ArrayList<String> data=new ArrayList<>();
      data.add("hi-IN".equals(lang)?"पाँच मिनट का टाइमर लगाओ":"set alarm for 7 am");
      Bundle bundle=new Bundle();
      bundle.putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,data);
      callback.results(bundle);
    }catch(RemoteException ignored){}
  }
  public void onCancel(Callback callback){}
  public void onStopListening(Callback callback){}
}
