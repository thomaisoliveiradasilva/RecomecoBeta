package port;
public abstract class Image {public android.graphics.Bitmap bitmap;
 public int getWidth(){return bitmap.getWidth();}public int getHeight(){return bitmap.getHeight();}
 public int getWidth(Object o){return getWidth();}public int getHeight(Object o){return getHeight();}}