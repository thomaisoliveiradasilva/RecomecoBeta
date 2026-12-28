package port;
import android.graphics.*;
public class RadialGradientPaint extends GradientPaint {
 public RadialGradientPaint(port.geom.Point2D p,float r,float[] stops,Color[] colors){int[] c=new int[colors.length];for(int i=0;i<c.length;i++)c[i]=colors[i].value;shader=new RadialGradient((float)p.getX(),(float)p.getY(),r,c,stops,Shader.TileMode.CLAMP);}
}