package port;
import android.graphics.*;
public class TexturePaint extends GradientPaint {
 public TexturePaint(Image image,Rectangle r){shader=new BitmapShader(image.bitmap,Shader.TileMode.REPEAT,Shader.TileMode.REPEAT);Matrix m=new Matrix();m.setScale((float)r.width/image.getWidth(),(float)r.height/image.getHeight());m.postTranslate(r.x,r.y);shader.setLocalMatrix(m);}
}