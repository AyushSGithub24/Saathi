package in.saathi.voice;

import java.util.Arrays;

public class AqiChecks {
  static int checks;
  static void check(boolean ok) {
    if (!ok) throw new AssertionError("AQI test " + (checks+1));
    checks++;
  }
  static double[] series(double value) {
    double[] a = new double[24];
    Arrays.fill(a, value);
    return a;
  }
  public static void main(String[] args) {
    int[] pm = {0,30,31,45,60,61,90,91,120,121,250,251};
    int[] expected = {0,50,51,75,100,101,200,201,300,301,400,401};
    for (int i=0; i<pm.length; i++) check(IndiaAqi.subIndex(1,series(pm[i])) == expected[i]);
    double[] co = series(25000);
    Arrays.fill(co,16,24,1000);
    check(IndiaAqi.subIndex(4,co)==50);
    check(IndiaAqi.subIndex(5,series(168))==200);
    double[][] values = {series(100),series(90),series(40),null,null,null};
    check(IndiaAqi.calculate(values)==200);
    Arrays.fill(values[0],0,8,Double.NaN);
    check(IndiaAqi.calculate(values)==200);
    values[0][8]=Double.NaN;
    check(IndiaAqi.calculate(values)==-1);
    check(IndiaAqi.calculate(new double[][]{null,null,series(50),series(80),co,series(90)})==-1);
    check(IndiaAqi.describe(190,false).contains("Moderate"));
    check(IndiaAqi.describe(301,true).contains("बहुत खराब"));
    check(IndiaAqi.describe(401,false).contains("over 400"));
    check(Command.parse("AQI of Noida").query.equals("noida"));
    check(Command.parse("नोएडा का एक्यूआई बताओ").query.equals("नोएडा"));
    System.out.println(checks + " AQI checks passed");
  }
}
