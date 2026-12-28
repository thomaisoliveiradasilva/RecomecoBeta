package port;
public class Point extends port.geom.Point2D {
 public int x,y; public Point(){} public Point(int x,int y){this.x=x;this.y=y;}
 public double getX(){return x;} public double getY(){return y;}
 public boolean equals(Object o){return o instanceof Point p && x==p.x&&y==p.y;} public int hashCode(){return x*31+y;}
 public Point(Point p){this(p.x,p.y);}public void translate(int a,int b){x+=a;y+=b;}
}