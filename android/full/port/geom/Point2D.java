package port.geom;
public abstract class Point2D {
 public abstract double getX();public abstract double getY();
 public static class Double extends Point2D {public double x,y;public Double(double x,double y){this.x=x;this.y=y;}public double getX(){return x;}public double getY(){return y;}}
 public static double distanceSq(double x,double y,double a,double b){return (x-a)*(x-a)+(y-b)*(y-b);}
}