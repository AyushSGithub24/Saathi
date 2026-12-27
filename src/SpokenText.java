package in.saathi.voice;

import java.util.regex.*;

final class SpokenText {
  static boolean hindi(String message) {
    for (int i = 0; i < message.length(); i++) {
      char c = message.charAt(i);
      if (c >= '\u0900' && c <= '\u097f') return true;
    }
    return false;
  }
  static String format(String message, boolean hi) {
    String text=message.split("  ·  ")[0].replace(" · ",", ").replace(", IN\n",", ")
        .replace("°C",hi ? " डिग्री सेल्सियस" : " degrees Celsius")
        .replace("AQI","A Q I");
    Matcher alarm=Pattern.compile("^(?:Alarm|अलार्म),? (\\d\\d):(\\d\\d)(?::00)?$").matcher(text);
    if (alarm.matches()) {
      int hour=Integer.parseInt(alarm.group(1));
      int minute=Integer.parseInt(alarm.group(2));
      int clock=hour%12==0 ? 12 : hour%12;
      if (hi) {
        String part=hour<4 || hour>=20 ? "रात " : hour<12 ? "सुबह " : hour<17 ? "दोपहर " : "शाम ";
        return part+clock+" बजे "+(minute==0 ? "" : minute+" मिनट ")+"का अलार्म लगाया।";
      }
      return "Alarm set for "+clock+(minute==0 ? "" : ":"+alarm.group(2))+(hour<12 ? " AM." : " PM.");
    }
    return text;
  }
}
