package in.saathi.voice;

import java.util.Locale;

final class DurationText {
  static String countdown(long millis) {
    long total = (Math.max(0, millis) + 999) / 1000;
    String mmss = String.format(Locale.US, "%02d:%02d", total / 60 % 60, total % 60);
    return total >= 3600 ? total / 3600 + ":" + mmss : mmss;
  }

  static String spoken(int seconds, boolean hi) {
    int[] parts = {seconds / 3600, seconds / 60 % 60, seconds % 60};
    String[] units = hi ? new String[]{parts[0] == 1 ? "घंटा" : "घंटे", "मिनट", "सेकंड"}
                        : new String[]{"hour", "minute", "second"};
    StringBuilder result = new StringBuilder();
    for (int i = 0; i < parts.length; i++) {
      if (parts[i] == 0) continue;
      if (result.length() > 0) result.append(" ");
      result.append(parts[i]).append(" ").append(units[i]);
      if (!hi && parts[i] != 1) result.append("s");
    }
    return result.toString();
  }
}
