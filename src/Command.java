package in.saathi.voice;

import java.util.*;
import java.util.regex.*;

final class Command {
  enum Action {
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
    FIND,
    TIMER,
    ALARM,
    CANCEL_TIMER,
    CANCEL_ALARM,
    SHOW_ALARMS,
    STOP,
    WEATHER,
    AQI,
    ASK,
    UNKNOWN
  }

  final Action action;
  final int value;
  final String query;

  Command(Action a) {
    this(a, 0, "");
  }

  Command(Action a, int v, String q) {
    action = a;
    value = v;
    query = q;
  }

  static String clean(String raw) {
    String s =
        raw.toLowerCase(Locale.ROOT).replaceAll("[,!?।]", " ").replaceAll("\\s+", " ").trim();
    for (int i = 0; i < 10; i++) s = s.replace((char) ('०' + i), (char) ('0' + i));
    return s.replaceFirst("^(please|saathi|साथी|कृपया) ", "").replaceFirst(" please$", "");
  }

  static final String[] numbers = {
    "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen"
        + " sixteen seventeen eighteen nineteen twenty",
    "शून्य एक दो तीन चार पांच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस"
        + " बीस",
    "zero ek do teen char paanch chhe saat aath nau das gyarah barah terah chaudah pandrah solah"
        + " satrah atharah unnis bees"
  };
  static final Map<String, String> words = new HashMap<>();

  static {
    for (String row : numbers) {
      int n = 0;
      for (String word : row.split(" ")) words.put(word, "" + n++);
    }
    for (String w : "thirty तीस tees".split(" ")) words.put(w, "30");
    words.put("पाँच", "5");
    words.put("छः", "6");
    words.put("पन्द्रह", "15");
    words.put("panch", "5");
  }

  static final Pattern duration =
      Pattern.compile(
          "(\\d{1,5})\\s*(hours?|hrs?|h|घंटे|घंटा|ghante|minutes?|mins?|m|मिनट|seconds?|secs?|s|सेकंड|सेकेंड)(?="
              + " |$)");

  static Command parse(String raw) {
    String s =
        clean(raw)
            .replaceFirst("[.]+$", "").trim()
            .replaceFirst("^(alexa|एलेक्सा|अलेक्सा) ", "")
            .replaceAll("a[.] ?q[.] ?i[.]?", "aqi")
            .replaceAll("([ap])[.] ?m[.]?", "$1m")
            .replaceFirst("^(can you |could you |please |ज़रा )", "")
            .replaceFirst("^the ", "")
            .replaceFirst("^(play|pause|resume|skip|stop) the ", "$1 ")
            .replaceFirst("^(next|previous) (track|song) please$", "$1");
    Command bad = new Command(Action.UNKNOWN);
    if (s.isEmpty() || s.length() > 180) return bad;
    Matcher question = Pattern.compile("^(?:ask|पूछो|पूछें|सवाल) (.+)$").matcher(s);
    if (question.matches()) return new Command(Action.ASK,0,question.group(1));
    if (s.matches("stop|dismiss|cancel|बंद करो|बन्द करो|रुको|band karo"))
      return new Command(Action.STOP);
    if (s.matches(
        "play|resume|play music|resume music|music on|गाना बजाओ|गाना चलाओ|गाने चलाओ|गाना चालू"
            + " करो|म्यूजिक चलाओ|म्यूजिक बजाओ|संगीत बजाओ|गाना शुरू करो|प्ले|प्ले करो|चलाओ|बजाओ|gana"
            + " bajao|play song"))
      return new Command(Action.PLAY);
    if (s.matches(
        "pause( music| song)?|stop music|stop song|stop playing|pause playback|stop playback|गाना बंद करो|गाना रोक दो|गाना रोको|म्यूजिक बंद करो|रोक"
            + " दो|रोको|पॉज|पॉज़|पॉज करो|pause karo"))
      return new Command(Action.PAUSE);
    if (s.matches(
        "(?:play )?(next|skip|अगला|अगली|agla|नेक्स्ट)( song| track| गाना| गाना बजाओ| गाना चलाओ|"
            + " gana)?"))
      return new Command(Action.NEXT);
    if (s.matches(
        "(?:play )?(previous|prev|back|पिछला|पिछली|pichla|प्रीवियस)( song| track| गाना| गाना बजाओ|"
            + " गाना चलाओ| gana)?"))
      return new Command(Action.PREVIOUS);
    Matcher music =
        Pattern.compile(
                "^(?:play |search (?:for )?|find |बजाओ |चलाओ )(.+)$|^(.+?) (?:बजाओ|चलाओ|बजा दो|चला"
                    + " दो|bajao|chalao)$")
            .matcher(s);
    if (music.matches())
      return new Command(Action.FIND, 0, music.group(1) != null ? music.group(1) : music.group(2));
    for (String key :
        new String[] {
          "aqi",
          "a q i",
          "air quality",
          "एक्यूआई",
          "ए क्यू आई",
          "हवा की गुणवत्ता",
          "प्रदूषण",
          "weather",
          "temperature",
          "मौसम",
          "तापमान",
          "mausam"
        }) {
      if ((" " + s + " ").contains(" " + key + " ")) {
        String city = s.replaceFirst("^.*?" + key + " (?:in|for|of) (.+)$", "$1");
        if (city.equals(s)) city = s.replaceFirst("^(.+?) (?:का|की|में|ka) " + key + ".*$", "$1");
        if (city.equals(s) || city.matches("आज|आज का|यहाँ|यहां")) city = "";
        return new Command(
            key.matches("weather|temperature|मौसम|तापमान|mausam") ? Action.WEATHER : Action.AQI,
            0,
            city);
      }
    }
    s = s.replaceFirst("[.]$", "").replaceAll("(?<=\\d)-(?=minutes?|mins?|seconds?|hours?)", " ");
    boolean alarm = s.matches(".*(alarm|अलार्म).*");
    boolean timer = s.matches(".*(timer|टाइमर).*")
        || s.matches("^(?:set|start) (?:a |the )?time (?:for )?.+")
        || s.matches(".*(?:^| )टाइम(?: |$).*");
    if (timer == alarm) return bad;
    if (s.matches("(?:show |list |show my |list my )?alarms|मेरे अलार्म|अलार्म दिखाओ"))
      return new Command(Action.SHOW_ALARMS);
    String stopWords = "cancel|stop|dismiss|delete|off|बंद|बन्द|हटाओ|band|रोक|कैंसिल";
    if (s.matches(".*(" + stopWords + ").*")) {
      if (timer) return new Command(Action.CANCEL_TIMER);
      String rest = s.replaceAll(stopWords, " ").replaceAll("\\s+"," ").trim();
      if (rest.matches(".*(?:all|सभी|सारे).*")) return new Command(Action.SHOW_ALARMS);
      if (rest.matches("(?:the |my |the current |current |the ringing |ringing |turn the |turn )?alarm|अलार्म(?: करो| कर दो)?"))
        return new Command(Action.CANCEL_ALARM, -1, "");
      Command target = parse(rest);
      return target.action == Action.ALARM ? new Command(Action.CANCEL_ALARM, target.value, "") : bad;
    }
    s =
        s.replace("a minute", "1 minute")
            .replace("an hour", "1 hour")
            .replace("a second", "1 second")
            .replace("half an hour", "30 minutes")
            .replace("half 1 hour", "30 minutes")
            .replace("आधा घंटा", "30 मिनट")
            .replace("a.m.", "am")
            .replace("p.m.", "pm")
            .replace("ए एम", "am")
            .replace("पी एम", "pm");
    StringBuilder b = new StringBuilder();
    for (String w : s.split(" ")) b.append(words.getOrDefault(w, w)).append(" ");
    s = b.toString().trim();
    if (s.matches(".*[-./]\\d.*")
        || s.contains("half")
        || s.contains("साढ़े")
        || s.contains("साढे")
        || s.contains("सवा")
        || s.contains("पौने")) return bad;
    // Explicit durations are relative, even if speech input transcribed "alarm".
    if (timer || duration.matcher(s).find()) {
      if (s.contains(":") || s.matches(".*(?:[0-9]| )(am|pm|बजे)(?: |$).*")) return bad;
      Matcher m = duration.matcher(s);
      long total = 0;
      while (m.find()) {
        String unit = m.group(2);
        total +=
            Long.parseLong(m.group(1))
                * (unit.matches("h.*|घ.*|gh.*") ? 3600 : unit.matches("m.*|मिनट") ? 60 : 1);
      }
      if (m.replaceAll("").matches(".*\\d.*") || total < 1 || total > 86400) return bad;
      return new Command(Action.TIMER, (int) total, "");
    }
    s = s.replace("a.m.", "am").replace("p.m.", "pm").replace("a m", "am").replace("p m", "pm");
    Matcher m = Pattern.compile("(?<!\\d)(\\d{1,2})(?:(?::| बजे | )(\\d{1,2}))?(?!\\d)").matcher(s);
    if (!m.find()
        || s.contains("tomorrow")
        || s.contains("daily")
        || s.contains("every")
        || s.contains("रोज")
        || s.contains("minute")
        || s.contains("मिनट")
        || s.contains("second")
        || s.contains("hour")
        || s.contains("कल")
        || s.contains("बाद")
        || (s.contains(" in ") && !s.contains("in the morning") && !s.contains("in the evening"))
        || s.contains("घंट")) return bad;
    int h = Integer.parseInt(m.group(1)),
        min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
    boolean pm = s.matches(".*(pm|शाम|रात|दोपहर|shaam|raat|evening).*"),
        am = s.matches(".*(am|सुबह|subah|morning).*");
    if (m.find()
        || (s.contains(":") && !s.matches("[^:]*[0-9]{1,2}:[0-9]{2}[^:0-9]*"))
        || min >= 60
        || h >= 24
        || am && pm
        || ((am || pm) && (h < 1 || h > 12))) return bad;
    if (pm || am) h = h % 12 + (pm ? 12 : 0);
    return new Command(Action.ALARM, h * 60 + min, "");
  }
}
