package in.saathi.voice;

import android.net.Uri;
import java.io.*;
import java.net.*;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Online {
  static JSONObject get(String url) throws Exception {
    return new JSONObject(read(url));
  }

  static String read(String url) throws Exception {
    HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
    c.setConnectTimeout(7500);
    c.setReadTimeout(8500);
    c.setInstanceFollowRedirects(false);

    try {
      if (c.getResponseCode() != 200) throw new IOException();
      try (InputStream in = c.getInputStream();
          ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1) {
          if (bytes.size() + n > 131072) throw new IOException();
          bytes.write(buf, 0, n);
        }
        return bytes.toString("UTF-8");
      }
    } finally {
      c.disconnect();
    }
  }

  static String conditions(String city, boolean air, boolean hi) throws Exception {
    JSONArray cities =
        get("https://geocoding-api.open-meteo.com/v1/search?count=1&language="
                + (hi ? "hi" : "en")
                + "&name="
                + Uri.encode(city))
            .optJSONArray("results");
    if (cities == null || cities.length() == 0)
      return hi ? "शहर नहीं मिला" : "City not found. Try a nearby town.";
    JSONObject place = cities.getJSONObject(0);
    String label = place.getString("name") + ", " + place.optString("country_code") + "\n";
    if (air && "IN".equalsIgnoreCase(place.optString("country_code"))) {
      JSONObject hours = get("https://air-quality-api.open-meteo.com/v1/air-quality?hourly="
          + String.join(",", IndiaAqi.POLLUTANTS)
          + "&timezone=Asia%2FKolkata&past_hours=24&forecast_hours=1&latitude="
          + place.getDouble("latitude") + "&longitude=" + place.getDouble("longitude"))
          .getJSONObject("hourly");
      JSONArray times = hours.getJSONArray("time");
      int n = times.length();
      if (n < 1 || n > 25) return label + IndiaAqi.describe(-1, hi);
      double[][] samples = new double[IndiaAqi.POLLUTANTS.length][n];
      for (int k = 0; k < samples.length; k++) {
        JSONArray values = hours.optJSONArray(IndiaAqi.POLLUTANTS[k]);
        for (int j = 0; j < n; j++) {
          samples[k][j] = values == null ? Double.NaN : values.optDouble(j, Double.NaN);
        }
      }
      return label + IndiaAqi.describe(IndiaAqi.calculate(samples), hi)
          + "  ·  " + times.getString(n - 1).replace("T", " ") + " IST";
    }
    String api =
        air
            ? "air-quality-api.open-meteo.com/v1/air-quality?current=us_aqi"
            : "api.open-meteo.com/v1/forecast?current=temperature_2m,relative_humidity_2m,weather_code";
    JSONObject data =
        get("https://"
                + api
                + "&timezone=auto&latitude="
                + place.getDouble("latitude")
                + "&longitude="
                + place.getDouble("longitude"))
            .getJSONObject("current");
    String stamp = "  ·  " + data.getString("time").replace("T", " ");
    if (air) {
      int a = data.getInt("us_aqi");
      int i = a <= 50 ? 0 : a <= 100 ? 1 : a <= 150 ? 2 : a <= 200 ? 3 : a <= 300 ? 4 : 5;
      String[] grades =
          (hi
                  ? "अच्छा|मध्यम|संवेदनशील लोगों के लिए खराब|खराब|बहुत खराब|खतरनाक"
                  : "Good|Moderate|Unhealthy for sensitive groups|Unhealthy|Very"
                        + " unhealthy|Hazardous")
              .split("\\|");
      return label + (hi ? "अमेरिकी एक्यूआई " : "US AQI ") + a + " · " + grades[i] + stamp;
    }
    int code = data.getInt("weather_code");
    String sky =
        code == 0
            ? (hi ? "साफ़" : "Clear")
            : code <= 3
                ? (hi ? "बादल" : "Cloudy")
                : code <= 48
                    ? (hi ? "कोहरा" : "Fog")
                    : code >= 95
                        ? (hi ? "तूफ़ान" : "Thunderstorm")
                        : code >= 71 && code <= 77 || code >= 85
                            ? (hi ? "बर्फ" : "Snow")
                            : (hi ? "बारिश" : "Rain");
    return label
        + String.format(
            Locale.US,
            "%.1f °C · %s · %d%% ",
            data.getDouble("temperature_2m"),
            sky,
            data.getInt("relative_humidity_2m"))
        + (hi ? "नमी" : "humidity")
        + stamp;
  }
}
