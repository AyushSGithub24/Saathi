package in.saathi.voice;

import android.app.Activity;
import android.os.Bundle;
import java.io.*;

public class Probe extends Activity {
  public void onCreate(Bundle b) {
    super.onCreate(b);
    new Thread(() -> {
      try (WakeModel net = new WakeModel(this);
           DataInputStream in = new DataInputStream(getAssets().open("test.pcm"))) {
        short[] frame = new short[1280];
        int n = 0;
        float peak = 0;
        while (in.available() >= 2560) {
          for (int i = 0; i < frame.length; i++) frame[i] = Short.reverseBytes(in.readShort());
          float score = net.accept(frame);
          peak = Math.max(peak,score);
          if (++n % 100 == 0) {
            android.util.Log.i("SaathiProbe","Block " + n + " peak " + peak);
            net.reset();
            peak = 0;
          }
        }
      } catch (Throwable t) {android.util.Log.e("SaathiProbe","Failure",t);}
    }).start();
  }
}
