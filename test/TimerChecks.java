package in.saathi.voice;

public class TimerChecks {
  public static void main(String[] args) {
    int seconds = Command.parse("set time for 5 min").value;
    if (!DurationText.spoken(seconds,false).equals("5 minutes")
        || !DurationText.spoken(seconds,true).equals("5 मिनट")
        || !DurationText.countdown(seconds*1000L).equals("05:00")
        || !DurationText.countdown(299990).equals("05:00")
        || !DurationText.countdown(299000).equals("04:59")
        || !DurationText.countdown(1).equals("00:01")
        || !DurationText.countdown(-4000).equals("00:00")
        || !DurationText.countdown(3600000).equals("1:00:00")
        || !DurationText.spoken(3661,false).equals("1 hour 1 minute 1 second"))
      throw new AssertionError();
    System.out.println("9 timer display checks passed");
  }
}
