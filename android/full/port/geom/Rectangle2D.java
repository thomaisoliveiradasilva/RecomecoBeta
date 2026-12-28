package port.geom;
import android.graphics.Path;
public abstract class Rectangle2D implements port.Shape {
 public abstract double getX();public abstract double getY();public abstract double getWidth();public abstract double getHeight();
 public double getMinX(){return getX();}public double getMinY(){return getY();}
 public double getMaxX(){return getX()+getWidth();}public double getMaxY(){return getY()+getHeight();}
 public double getCenterX(){return getX()+getWidth()/2;}public double getCenterY(){return getY()+getHeight()/2;}
 public boolean isEmpty(){return getWidth()<=0||getHeight()<=0;}
 public Path path(){Path p=new Path();if(!isEmpty())p.addRect((float)getX(),(float)getY(),(float)getMaxX(),(float)getMaxY(),Path.Direction.CW);return p;}
 public static class Double extends Rectangle2D {
 public double x,y,width,height;public Double(double a,double b,double w,double h){x=a;y=b;width=w;height=h;}
 public double getX(){return x;}public double getY(){return y;}public double getWidth(){return width;}public double getHeight(){return height;}}
}