package port;
import java.io.*;
import port.image.BufferedImage;
public class ImageIO {
 private static final java.util.Map<String,BufferedImage> cache=new java.util.HashMap<>();
 public static BufferedImage read(String name)throws IOException{
  if(cache.containsKey(name))return cache.get(name);
  try(InputStream in=Host.context.getAssets().open(name.substring(1).replace('/','_').toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\x00-\\x7F]","_"))){
   BufferedImage i=new BufferedImage(android.graphics.BitmapFactory.decodeStream(in));cache.put(name,i);return i;
  }
 }
}