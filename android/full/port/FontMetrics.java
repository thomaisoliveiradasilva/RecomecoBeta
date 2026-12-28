package port;
public class FontMetrics {
 android.graphics.Paint p=new android.graphics.Paint();
 FontMetrics(Font f){f.apply(p);}
 public int stringWidth(String s){return Math.round(p.measureText(s));}
 public int getAscent(){return (int)Math.ceil(-p.ascent());}public int getDescent(){return (int)Math.ceil(p.descent());}public int getHeight(){return getAscent()+getDescent();}
}