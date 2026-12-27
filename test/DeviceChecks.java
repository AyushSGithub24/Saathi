package in.saathi.voice;

public class DeviceChecks {
  public static void main(String[] args) {
    check("Alexa increase volume to 100%", Command.Action.VOLUME,100,"");
    check("decrease volume by 20 percent", Command.Action.VOLUME,-20,"step");
    check("आवाज़ ५० प्रतिशत कर दो", Command.Action.VOLUME,50,"");
    check("turn Bluetooth on", Command.Action.BLUETOOTH,1,"");
    check("ब्लूटूथ बंद कर दो", Command.Action.BLUETOOTH,0,"");
    check("set alarm for tommorow 10 am", Command.Action.ALARM,600,"tomorrow");
    check("कल सुबह दस बजे का अलार्म लगाओ", Command.Action.ALARM,600,"tomorrow");
    check("how are you", Command.Action.GREETING,0,"how");
    check("एक चुटकुला सुनाओ", Command.Action.JOKE,0,"hi");
    check("tell me a joke", Command.Action.JOKE,0,"en");
    System.out.println("10 device command checks passed");
  }

  static void check(String input, Command.Action action, int value, String query) {
    Command command = Command.parse(input);
    if (command.action != action || command.value != value || !query.equals(command.query))
      throw new AssertionError(input + " -> " + command.action + " " + command.value + " " + command.query);
  }
}
