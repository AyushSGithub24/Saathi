package in.saathi.voice;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.AlarmClock;
public class ClockProbe extends Activity {
  int passed;
  public void startActivity(Intent i){
    if (!Fossify.PACKAGE.equals(i.getPackage()) || i.resolveActivity(getPackageManager())==null) return;
    switch(i.getAction()){
      case AlarmClock.ACTION_SET_TIMER: if(i.getIntExtra(AlarmClock.EXTRA_LENGTH,-1)==300) passed++; break;
      case AlarmClock.ACTION_SET_ALARM: if(i.getIntExtra(AlarmClock.EXTRA_HOUR,-1)==19 && i.getIntExtra(AlarmClock.EXTRA_MINUTES,-1)==30) passed++; break;
      case AlarmClock.ACTION_SHOW_ALARMS: case AlarmClock.ACTION_SHOW_TIMERS: passed++; break;
    }
  }
  public void onCreate(Bundle b){
    super.onCreate(b);
    if(getPackageName().equals("in.saathi.voice")) throw new IllegalStateException("Use isolated test APK");
    SharedPreferences p=Alerts.prefs(this);
    p.edit().clear().apply();
    if(Fossify.route(this,Command.parse("timer 5 minutes"),false)==null) passed++;
    p.edit().putBoolean(Fossify.KEY,true).apply();
    for(String s:new String[]{"set time for 5 min","पाँच मिनट का टाइमर","alarm 7:30 pm","stop timer","stop alarm","show alarms"})
      Fossify.route(this,Command.parse(s),false);
    p.edit().putLong(Alerts.TIMER,1).apply();
    if(Fossify.route(this,Command.parse("stop timer"),false)==null) passed++;
    android.util.Log.i("ClockProbe","Passed "+passed+"/8");
    finish();
  }
}
