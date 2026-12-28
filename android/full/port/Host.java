package port;
public class Host {
 public static android.content.Context context;
 public static int mod(long a,int b){return (int)Math.floorMod(a,(long)b);}
 public static long mod(long a,long b){return Math.floorMod(a,b);}
 public static Runnable finish;
 public static void exit(){finish.run();}
 public static int clamp(int a,int b,int c){return Math.min(c,Math.max(a,b));}
public static double clamp(double a,double b,double c){return Math.min(c,Math.max(a,b));}
public static float clamp(float a,float b,float c){return Math.min(c,Math.max(a,b));}
public static long clamp(long a,long b,long c){return Math.min(c,Math.max(a,b));}
}