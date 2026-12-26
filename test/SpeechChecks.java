package in.saathi.voice;

import java.nio.*;
import java.util.Arrays;

public final class SpeechChecks {
  static int checks;
  static void verify(boolean b) {
    if (!b) throw new AssertionError("Check "+checks);
    checks++;
  }
  public static void main(String[] args) {
    for (String phrase : new String[]{"pause","stop music","stop","play","play white noise","गाना बंद करो","stop playing"})
      verify(!ResumeRule.restore(Command.parse(phrase).action,false));
    for (String phrase : new String[]{"next","previous","timer 5 minutes","weather","AQI", "अगला गाना","alarm 7am"})
      verify(ResumeRule.restore(Command.parse(phrase).action,false));
    verify(ResumeRule.restore(Command.Action.STOP,true));
    verify(SpokenText.format("Alarm · 07:30:00",false).equals("Alarm set for 7:30 AM."));
    verify(SpokenText.format("अलार्म · 18:00:00",true).contains("शाम 6 बजे"));
    verify(Command.parse("Alexa, pause.").action==Command.Action.PAUSE);
    verify(Command.parse("Set an alarm for 7 a.m.").value==420);
    verify(Command.parse("Ask, set an alarm for 3 AM.").action==Command.Action.ASK);
    verify(Command.parse("पूछो, बारिश कैसे होती है?").action==Command.Action.ASK);
    verify(Command.parse("A.Q.I. of Noida.").query.equals("noida"));
    System.out.println(checks+" speech checks passed");
  }
}
