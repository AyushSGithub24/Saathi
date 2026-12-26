package in.saathi.voice;

/** CPCB National AQI breakpoint interpolation for modelled hourly concentrations.
 * See https://cpcb.nic.in/National-Air-Quality-Index/ . CO uses tenths of mg/m³.
 */
final class IndiaAqi {
  static final String[] POLLUTANTS = {
    "pm10", "pm2_5", "nitrogen_dioxide", "sulphur_dioxide", "carbon_monoxide", "ozone"
  };
  private static final int[] INDEX = {50, 100, 200, 300, 400};
  private static final int[][] LIMIT = {
    {50, 100, 250, 350, 430},
    {30, 60, 90, 120, 250},
    {40, 80, 180, 280, 400},
    {40, 80, 380, 800, 1600},
    {10, 20, 100, 170, 340},
    {50, 100, 168, 208, 748}
  };

  static int subIndex(int pollutant, double[] samples) {
    if (samples == null) return -1;
    int hours = pollutant >= 4 ? 8 : 24;
    double sum = 0;
    int count = 0;
    for (int i = Math.max(0, samples.length - hours); i < samples.length; i++) {
      if (Double.isFinite(samples[i]) && samples[i] >= 0) {
        sum += samples[i];
        count++;
      }
    }
    if (count < (hours == 8 ? 8 : 16)) return -1;
    double mean = sum / count;
    // API reports all pollutants in µg/m³. Round CO to tenths of mg/m³.
    long value = Math.round(pollutant == 4 ? mean / 100 : mean);
    int low = 0, start = 0;
    for (int band = 0; band < INDEX.length; band++) {
      int high = LIMIT[pollutant][band];
      if (value <= high) {
        return start + (int) Math.round((value - low) * (double)(INDEX[band] - start) / (high - low));
      }
      low = high + 1;
      start = INDEX[band] + 1;
    }
    // The highest band has no finite concentration endpoint in the public table.
    return 401;
  }

  static int calculate(double[][] hourly) {
    int worst = -1, valid = 0;
    boolean particles = false;
    for (int i = 0; i < POLLUTANTS.length; i++) {
      int score = subIndex(i, hourly[i]);
      if (score < 0) continue;
      valid++;
      if (i < 2) particles = true;
      worst = Math.max(worst, score);
    }
    return particles && valid >= 3 ? worst : -1;
  }

  static String describe(int score, boolean hi) {
    if (score < 0) return hi ? "भारतीय एक्यूआई के लिए पर्याप्त डेटा नहीं है।"
        : "Insufficient data for Indian AQI.";
    int band = 0;
    while (band < INDEX.length && score > INDEX[band]) band++;
    String[] names = hi
        ? new String[]{"अच्छा", "संतोषजनक", "मध्यम", "खराब", "बहुत खराब", "गंभीर"}
        : new String[]{"Good", "Satisfactory", "Moderate", "Poor", "Very poor", "Severe"};
    String level = score > 400 ? (hi ? "400 से अधिक" : "over 400") : Integer.toString(score);
    return (hi ? "अनुमानित भारतीय एक्यूआई " : "Estimated Indian AQI ") + level + " · " + names[band];
  }
}
