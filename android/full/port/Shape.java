package port;
import android.graphics.*;
public interface Shape {
 Path path();
 default Rectangle getBounds(){RectF b=new RectF();path().computeBounds(b,true);Rect r=new Rect();b.roundOut(r);return new Rectangle(r.left,r.top,r.width(),r.height());}
 default boolean contains(double x,double y){Region r=new Region();r.setPath(path(),new Region(-999999,-999999,999999,999999));return r.contains((int)x,(int)y);}
 default boolean intersects(Rectangle r){return intersects(r.x,r.y,r.width,r.height);}
 default boolean intersects(double x,double y,double w,double h){Path p=new Path();p.addRect((float)x,(float)y,(float)(x+w),(float)(y+h),Path.Direction.CW);p.op(path(),Path.Op.INTERSECT);return !p.isEmpty();}
 default boolean contains(port.geom.Point2D p){return contains(p.getX(),p.getY());}
 default boolean intersects(port.geom.Rectangle2D r){return intersects(r.getX(),r.getY(),r.getWidth(),r.getHeight());}
}