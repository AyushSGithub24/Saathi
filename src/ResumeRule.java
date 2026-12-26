package in.saathi.voice;

final class ResumeRule {
  static boolean restore(Command.Action action,boolean ringing) {
    switch (action) {
      case PAUSE:
      case PLAY:
      case FIND: return false;
      case STOP: return ringing;
      default: return true;
    }
  }
}
