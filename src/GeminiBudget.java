package in.saathi.voice;

import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;

final class GeminiBudget {
  static final String DAY_LIMIT = "gemini_daily_limit";
  static final String MONTH_LIMIT = "gemini_monthly_limit";
  static final int DEFAULT_DAY = 20;
  static final int DEFAULT_MONTH = 300;

  static synchronized boolean reserve(SharedPreferences p) {
    LocalDate date = LocalDate.now(ZoneOffset.UTC);
    String day = date.toString();
    String month = YearMonth.from(date).toString();
    int daily = used(p, "day", day);
    int monthly = used(p, "month", month);
    if (daily >= p.getInt(DAY_LIMIT, DEFAULT_DAY) || monthly >= p.getInt(MONTH_LIMIT, DEFAULT_MONTH))
      return false;
    return p.edit().putString("gemini_day_period", day).putInt("gemini_day_used", daily + 1)
        .putString("gemini_month_period", month).putInt("gemini_month_used", monthly + 1).commit();
  }

  static int used(SharedPreferences p, String period, String stamp) {
    return stamp.equals(p.getString("gemini_" + period + "_period", ""))
        ? p.getInt("gemini_" + period + "_used", 0) : 0;
  }

  static String usage(SharedPreferences p) {
    LocalDate date = LocalDate.now(ZoneOffset.UTC);
    return used(p,"day",date.toString()) + "/" + p.getInt(DAY_LIMIT,DEFAULT_DAY) + " today · "
        + used(p,"month",YearMonth.from(date).toString()) + "/"
        + p.getInt(MONTH_LIMIT,DEFAULT_MONTH) + " this month (UTC)";
  }
}
