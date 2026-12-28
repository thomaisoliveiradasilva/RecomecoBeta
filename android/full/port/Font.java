package port;
public class Font {
 public static final String SANS_SERIF="sans-serif",MONOSPACED="monospace",DIALOG="sans-serif",SERIF="serif";
 public static final int PLAIN=0,BOLD=1,ITALIC=2;
 String name;int style;float size;public Font(String n,int s,int z){name=n;style=s;size=z;}
 public Font deriveFont(float z){return new Font(name,style,Math.round(z));}
 public Font deriveFont(int s){return new Font(name,s,(int)size);}
 public int getSize(){return (int)size;}
 void apply(android.graphics.Paint p){p.setTextScaleX(scale);p.setTextSize(size);p.setTypeface(android.graphics.Typeface.create(name,style));}
 public static final int LAYOUT_LEFT_TO_RIGHT=0;
 float scale=1;
 public float getSize2D(){return size;}
 public Font deriveFont(int s,float z){return new Font(name,s,Math.round(z));}
 public Font deriveFont(port.geom.AffineTransform m){Font f=deriveFont(style);f.scale=(float)m.getScaleX();return f;}
}