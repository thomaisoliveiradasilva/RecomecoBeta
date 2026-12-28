package port.geom;
import android.graphics.Path;
public class Area implements port.Shape {
 protected Path p=new Path();
 public Area(){}public Area(port.Shape s){p.set(s.path());}
 public Path path(){return p;}
 public void add(Area a){p.op(a.p,Path.Op.UNION);}
 public void subtract(Area a){p.op(a.p,Path.Op.DIFFERENCE);}
 public void intersect(Area a){p.op(a.p,Path.Op.INTERSECT);}
 public boolean isEmpty(){return p.isEmpty();}
}