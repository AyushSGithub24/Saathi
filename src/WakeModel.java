package in.saathi.voice;

import android.content.Context;
import java.io.*;
import java.nio.*;
import java.util.Arrays;
import org.tensorflow.lite.Interpreter;

/** openWakeWord streaming pipeline. One frame per 80 ms of signed mono 16 kHz PCM. */
final class WakeModel implements AutoCloseable {
  static final int BLOCK = 1280;
  private Interpreter mel, embedding, alexa;
  private final float[] audio = new float[BLOCK + 480];
  private final float[] bands = new float[76 * 32];
  private final float[] history = new float[16 * 96];
  private final ByteBuffer input = buffer(audio.length), spectrum = buffer(8 * 32);
  private final ByteBuffer features = buffer(bands.length), vector = buffer(96);
  private final ByteBuffer sequence = buffer(history.length), score = buffer(1);
  private final FloatBuffer pcm = input.asFloatBuffer(), window = features.asFloatBuffer(),
      frames = sequence.asFloatBuffer(), latest = vector.asFloatBuffer();
  private int blocks;

  private static ByteBuffer buffer(int floats) {
    return ByteBuffer.allocateDirect(floats * 4).order(ByteOrder.nativeOrder());
  }

  private static Interpreter load(Context context, String name) throws IOException {
    try (InputStream stream = context.getAssets().open(name)) {
      ByteBuffer data = ByteBuffer.allocateDirect(stream.available()).order(ByteOrder.nativeOrder());
      byte[] part = new byte[16384];
      for (int n; (n = stream.read(part)) != -1;) data.put(part, 0, n);
      data.rewind();
      return new Interpreter(data, new Interpreter.Options().setNumThreads(1));
    }
  }

  WakeModel(Context context) throws IOException {
    try {
      mel = load(context, "mel.tflite");
      mel.resizeInput(0, new int[]{1, audio.length});
      mel.allocateTensors();
      embedding = load(context, "embedding.tflite");
      alexa = load(context, "alexa_v0.1.tflite");
      reset();
    } catch (IOException | RuntimeException | LinkageError e) {
      close();
      throw e;
    }
  }

  void reset() {
    Arrays.fill(audio, 0);
    Arrays.fill(bands, 1);
    Arrays.fill(history, 0);
    blocks = 0;
  }

  float accept(short[] samples) {
    System.arraycopy(audio, BLOCK, audio, 0, 480);
    for (int i = 0; i < BLOCK; i++) audio[i + 480] = samples[i];
    pcm.rewind();
    pcm.put(audio);
    spectrum.rewind();
    mel.run(input, spectrum);
    System.arraycopy(bands, 256, bands, 0, bands.length - 256);
    for (int i = 0; i < 256; i++) bands[bands.length - 256 + i] = spectrum.getFloat(i * 4) / 10f + 2f;
    window.rewind();
    window.put(bands);
    vector.rewind();
    embedding.run(features, vector);
    System.arraycopy(history, 96, history, 0, history.length - 96);
    latest.rewind();
    latest.get(history, history.length - 96, 96);
    if (++blocks < 16) return 0;
    frames.rewind();
    frames.put(history);
    score.rewind();
    alexa.run(sequence, score);
    return score.getFloat(0);
  }

  public void close() {
    if (alexa != null) alexa.close();
    if (embedding != null) embedding.close();
    if (mel != null) mel.close();
  }
}
