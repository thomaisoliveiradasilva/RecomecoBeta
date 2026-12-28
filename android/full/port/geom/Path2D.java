package port.geom;
public class Path2D extends Area {
 public static class Double extends Path2D {}
 public void append(port.Shape s,boolean connect){p.addPath(s.path());}
 public void moveTo(double x,double y){p.moveTo((float)x,(float)y);}
 public void lineTo(double x,double y){p.lineTo((float)x,(float)y);}
 public void closePath(){p.close();}
}