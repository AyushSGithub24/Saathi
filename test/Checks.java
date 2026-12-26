package in.saathi.voice;

import static in.saathi.voice.Command.Action.*;

public final class Checks {
  static int count;

  static void check(Command.Action expected, String... phrases) {
    for (String phrase : phrases) {
      String[] parts = phrase.split("=");
      Command c = Command.parse(parts[0]);
      if (c.action != expected
          || parts.length == 2 && !parts[1].equals(c.query.isEmpty() ? "" + c.value : c.query))
        throw new AssertionError(phrase + " => " + c.action + " " + c.query + " " + c.value);
      count++;
    }
  }

  public static void main(String[] args) {
    check(PLAY, "resume", "play", "play music", "गाना बजाओ", "चलाओ", "गाना चलाओ");
    check(PAUSE, "pause", "pause the music", "गाना रोक दो", "रोको", "गाना बंद करो");
    check(NEXT, "next", "next song", "play next song", "अगला गाना बजाओ", "अगला");
    check(PREVIOUS, "previous song", "play previous track", "पिछला गाना", "prev", "पिछला");
    check(
        FIND,
        "play White Noise=white noise",
        "बारिश की आवाज़ बजाओ=बारिश की आवाज़",
        "search for thunder=thunder",
        "play alarm clock=alarm clock");
    check(
        TIMER,
        "एक मिनट का टाइमर=60",
        "पाँच मिनट का टाइमर लगाओ=300",
        "१० सेकंड का टाइमर=10",
        "timer 1 hour 5 minutes 10 seconds=3910",
        "set a timer for 5 mins=300",
        "set time for 5 min=300",
        "set time for five minutes=300",
        "set a 5-minute timer=300",
        "timer for 5min=300",
        "alarm in 5 minutes=300",
        "alarm for 5 min=300",
        "पाँच मिनट का टाइम लगाओ=300",
        "५ मिनट का टाइमर लगाओ=300",
        "timer half an hour=1800",
        "timer a minute=60",
        "timer 24 hours=86400");
    check(
        ALARM,
        "alarm 7 pm=1140",
        "alarm 07:30=450",
        "सुबह सात बजे अलार्म लगाओ=420",
        "शाम ६:३० बजे अलार्म=1110",
        "set an alarm for 12 am=0",
        "alarm 12 pm=720",
        "alarm 23:59=1439");
    check(CANCEL_TIMER, "stop timer", "cancel the timer", "टाइमर बंद करो");
    check(CANCEL_ALARM, "dismiss alarm=-1", "अलार्म बंद करो=-1",
        "cancel alarm 7 am=420", "cancel my 7:30 pm alarm=1170", "cancel alarm at 12 am=0",
        "सुबह सात बजे का अलार्म बंद करो=420", "शाम ६ बजे का अलार्म हटाओ=1080");
    check(SHOW_ALARMS, "show alarms", "list my alarms", "अलार्म दिखाओ", "cancel all alarms");
    check(UNKNOWN, "cancel alarm at 26:00", "cancel alarm at 7:80");
    check(STOP, "stop", "बंद करो");
    check(WEATHER, "weather", "weather in Jaipur=jaipur", "दिल्ली का मौसम बताओ=दिल्ली", "मौसम");
    check(AQI, "aqi", "air quality in Delhi=delhi", "हवा की गुणवत्ता", "एक्यूआई");
    check(
        UNKNOWN,
        "",
        "hello",
        "timer 0 minutes",
        "alarm 27",
        "alarm 13pm",
        "alarm 8:66",
        "alarm 1:2",
        "alarm tomorrow 4pm",
        "set time for 5",
        "set time for 5 pm",
        "alarm 7:30 in 5 minutes",
        "timer -2 minutes",
        "timer 1.5 hours",
        "timer 25 hours",
        "timer",
        "set alarm",
        "timer and alarm",
        "timer 9",
        "alarm 9 or 10",
        "alarm 7:000",
        "timer 100001 seconds");
    System.out.println(count + " checks passed");
  }
}
