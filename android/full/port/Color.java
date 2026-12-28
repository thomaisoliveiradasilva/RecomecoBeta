package port;
public class Color {
 public final int value;
 public static final Color BLACK=new Color(android.graphics.Color.BLACK),CYAN=new Color(android.graphics.Color.CYAN),GREEN=new Color(android.graphics.Color.GREEN),MAGENTA=new Color(android.graphics.Color.MAGENTA),RED=new Color(android.graphics.Color.RED),WHITE=new Color(android.graphics.Color.WHITE),YELLOW=new Color(android.graphics.Color.YELLOW);
 public Color(int rgb){this(rgb,false);}
 public Color(int rgb,boolean alpha){value=alpha?rgb:rgb|0xff000000;}
 public Color(int r,int g,int b){this(r,g,b,255);}
 public Color(int r,int g,int b,int a){value=android.graphics.Color.argb(a,r,g,b);}
 public int getRGB(){return value;}
 public int getRed(){return android.graphics.Color.red(value);}
public int getGreen(){return android.graphics.Color.green(value);}
public int getBlue(){return android.graphics.Color.blue(value);}
public int getAlpha(){return android.graphics.Color.alpha(value);}
 public Color brighter(){return shade(1.43);}public Color darker(){return shade(.7);}
 private Color shade(double k){return new Color(Math.min(255,(int)(getRed()*k)),Math.min(255,(int)(getGreen()*k)),Math.min(255,(int)(getBlue()*k)),getAlpha());}
}