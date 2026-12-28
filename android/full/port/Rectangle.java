package port;
import android.graphics.Path;
public class Rectangle extends port.geom.Rectangle2D {
 public int x,y,width,height;
 public Rectangle(){}
 public Rectangle(Rectangle r){this(r.x,r.y,r.width,r.height);}
 public Rectangle(int x,int y,int w,int h){setBounds(x,y,w,h);}
 public void setBounds(int a,int b,int w,int h){x=a;y=b;width=w;height=h;}
 public void setLocation(int a,int b){x=a;y=b;}
 public void translate(int a,int b){x+=a;y+=b;}
 public void grow(int a,int b){translate(-a,-b);width+=2*a;height+=2*b;}
 public Rectangle getBounds(){return new Rectangle(this);}
 public double getX(){return x;}public double getY(){return y;}public double getWidth(){return width;}public double getHeight(){return height;}
 public boolean contains(Point p){return contains(p.x,p.y);}
 public boolean contains(double a,double b){return a>=x&&b>=y&&a<x+width&&b<y+height;}
 public boolean contains(Rectangle r){return contains(r.x,r.y)&&r.x+r.width<=x+width&&r.y+r.height<=y+height;}
 public boolean intersects(double a,double b,double w,double h){return w>0&&h>0&&width>0&&height>0&&a<x+width&&b<y+height&&x<a+w&&y<b+h;}
 public Rectangle intersection(Rectangle r){int a=Math.max(x,r.x),b=Math.max(y,r.y);return new Rectangle(a,b,Math.min(x+width,r.x+r.width)-a,Math.min(y+height,r.y+r.height)-b);}
 public Rectangle union(Rectangle r){int a=Math.min(x,r.x),b=Math.min(y,r.y);return new Rectangle(a,b,Math.max(x+width,r.x+r.width)-a,Math.max(y+height,r.y+r.height)-b);}
 public boolean equals(Object o){return o instanceof Rectangle r&&r.x==x&&r.y==y&&r.width==width&&r.height==height;}
 public int hashCode(){return 31*(31*x+y)+width*17+height;}
 public void add(Rectangle a){Rectangle r=union(a);setBounds(r.x,r.y,r.width,r.height);}
}