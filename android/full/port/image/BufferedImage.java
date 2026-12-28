package port.image;
import android.graphics.Bitmap;
public class BufferedImage extends port.Image {
 public static final int TYPE_INT_ARGB=2,TYPE_INT_RGB=1;
 public BufferedImage(int w,int h,int type){this(Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888));}
 public BufferedImage(Bitmap b){bitmap=b;bitmap.setDensity(Bitmap.DENSITY_NONE);}
 public BufferedImage getSubimage(int x,int y,int w,int h){return new BufferedImage(Bitmap.createBitmap(bitmap,x,y,w,h));}
 public port.Graphics2D createGraphics(){if(!bitmap.isMutable())bitmap=bitmap.copy(Bitmap.Config.ARGB_8888,true);return new port.Graphics2D(new android.graphics.Canvas(bitmap));}
 public port.Graphics getGraphics(){return createGraphics();}
 public int getRGB(int x,int y){return bitmap.getPixel(x,y);}
 public void setRGB(int x,int y,int c){if(!bitmap.isMutable())bitmap=bitmap.copy(Bitmap.Config.ARGB_8888,true);bitmap.setPixel(x,y,c);}
 public static final int TYPE_INT_ARGB_PRE=3;
}