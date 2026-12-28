package port;
public class Polygon extends port.geom.Path2D {
 public int npoints;
 public Polygon(){} public Polygon(int[] x,int[] y,int n){for(int i=0;i<n;i++)addPoint(x[i],y[i]);}
 public void addPoint(int x,int y){if(npoints==xpoints.length){xpoints=java.util.Arrays.copyOf(xpoints,2*npoints);ypoints=java.util.Arrays.copyOf(ypoints,2*npoints);}xpoints[npoints]=x;ypoints[npoints]=y;if(npoints++==0)moveTo(x,y);else lineTo(x,y);}
 public int[] xpoints=new int[8],ypoints=new int[8];
}