package port;
import android.graphics.PorterDuff.Mode;
public class AlphaComposite {
 public static final AlphaComposite Clear=new AlphaComposite(Mode.CLEAR,1),SrcOver=new AlphaComposite(Mode.SRC_OVER,1),Src=new AlphaComposite(Mode.SRC,1);
 public static final int SRC_OVER=3,DST_OUT=8;
 Mode mode;float opacity;
 AlphaComposite(Mode m,float a){mode=m;opacity=a;}
 public AlphaComposite derive(float a){return new AlphaComposite(mode,a);}
 public static AlphaComposite getInstance(int m,float a){return new AlphaComposite(m==DST_OUT?Mode.DST_OUT:Mode.SRC_OVER,a);}
 public static final AlphaComposite DstOut=new AlphaComposite(Mode.DST_OUT,1);
}