package port;
import android.graphics.*;
public class GradientPaint {Shader shader;GradientPaint(){}
 public GradientPaint(float x,float y,Color a,float u,float v,Color b){shader=new LinearGradient(x,y,u,v,a.value,b.value,Shader.TileMode.CLAMP);}}