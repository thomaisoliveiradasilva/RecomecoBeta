package port.geom;
import android.graphics.Matrix;
public class AffineTransform {
 public Matrix m=new Matrix();
 public AffineTransform(){} public AffineTransform(Matrix matrix){m.set(matrix);}
 public void translate(double x,double y){m.preTranslate((float)x,(float)y);}
 public void scale(double x,double y){m.preScale((float)x,(float)y);}
 public void rotate(double a){m.preRotate((float)Math.toDegrees(a));}
 public void rotate(double a,double x,double y){m.preRotate((float)Math.toDegrees(a),(float)x,(float)y);}
 private double v(int i){float[] a=new float[9];m.getValues(a);return a[i];}
 public double getScaleX(){return v(0);}
public double getShearX(){return v(1);}
public double getTranslateX(){return v(2);}
public double getShearY(){return v(3);}
public double getScaleY(){return v(4);}
public double getTranslateY(){return v(5);}
 public port.Shape createTransformedShape(port.Shape s){Area a=new Area(s);a.p.transform(m);return a;}
 public AffineTransform createInverse() throws NoninvertibleTransformException {AffineTransform a=new AffineTransform();if(!m.invert(a.m))throw new NoninvertibleTransformException();return a;}
 public void concatenate(AffineTransform a){m.preConcat(a.m);}
 public static AffineTransform getScaleInstance(double x,double y){AffineTransform a=new AffineTransform();a.scale(x,y);return a;}
 public static AffineTransform getTranslateInstance(double x,double y){AffineTransform a=new AffineTransform();a.translate(x,y);return a;}
 public void transform(Point2D.Double a,Point2D.Double b){float[] p={(float)a.x,(float)a.y};m.mapPoints(p);b.x=p[0];b.y=p[1];}
 public void inverseTransform(Point2D.Double a,Point2D.Double b)throws NoninvertibleTransformException{createInverse().transform(a,b);}
}