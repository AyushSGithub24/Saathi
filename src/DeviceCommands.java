package in.saathi.voice;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;
import android.media.AudioManager;
import android.os.Build;

final class DeviceCommands {
  static String run(Context context, Command command, boolean hindi) {
    try {
      switch (command.action) {
        case GREETING:
          if ("how".equals(command.query))
            return hindi ? "मैं ठीक हूँ, धन्यवाद! आप कैसे हैं?" : "I'm doing well, thanks! How are you?";
          return hindi ? "नमस्ते! मैं आपकी क्या मदद करूँ?" : "Hello! What can I do for you?";
        case VOLUME:
          AudioManager audio = context.getSystemService(AudioManager.class);
          int stream = AudioManager.STREAM_MUSIC;
          int max = audio.getStreamMaxVolume(stream);
          if (max < 1 || audio.isVolumeFixed())
            return hindi ? "इस डिवाइस पर आवाज़ नहीं बदल सकती।" : "Media volume is fixed on this device.";
          int step = Math.round(command.value * max / 100f);
          if ("step".equals(command.query)) {
            if (step == 0) step = Integer.signum(command.value);
            step += audio.getStreamVolume(stream);
          }
          audio.setStreamVolume(stream, Math.max(0, Math.min(max, step)), 0);
          int actual = Math.round(audio.getStreamVolume(stream) * 100f / max);
          return hindi ? "मीडिया की आवाज़ " + actual + " प्रतिशत।" : "Media volume is " + actual + " percent.";
        case BLUETOOTH:
          if (Build.VERSION.SDK_INT >= 31)
            return hindi ? "Android की Bluetooth सेटिंग में इसे बदलें।" : "Change Bluetooth in Android settings on this version.";
          BluetoothAdapter bluetooth = BluetoothAdapter.getDefaultAdapter();
          if (bluetooth == null) return hindi ? "Bluetooth उपलब्ध नहीं है।" : "Bluetooth is unavailable.";
          boolean on = command.value == 1;
          if (bluetooth.isEnabled() == on)
            return on ? (hindi ? "Bluetooth पहले से चालू है।" : "Bluetooth is already on.")
                : (hindi ? "Bluetooth पहले से बंद है।" : "Bluetooth is already off.");
          if (!(on ? bluetooth.enable() : bluetooth.disable()))
            return hindi ? "Bluetooth नहीं बदल पाया।" : "Android could not change Bluetooth.";
          return on ? (hindi ? "Bluetooth चालू हो रहा है।" : "Turning Bluetooth on.")
              : (hindi ? "Bluetooth बंद हो रहा है।" : "Turning Bluetooth off.");
        default: return null;
      }
    } catch (RuntimeException error) {
      return hindi ? "यह सेटिंग नहीं बदल पाई।" : "Android could not change that setting.";
    }
  }
}
