package port;
import android.graphics.*;
import port.geom.AffineTransform;
public class Graphics {
 private Canvas c;
 private Paint p=new Paint(0),image=new Paint(0);
 private Color color=Color.WHITE;
 private Font font=new Font(Font.SANS_SERIF,0,12);
 private AlphaComposite composite=AlphaComposite.SrcOver;
 private int save;
 Graphics(Canvas canvas){c=canvas;save=c.save();font.apply(p);setColor(color);}
 Graphics(Graphics g){c=g.c;save=c.save();p.set(g.p);image.set(g.image);color=g.color;font=g.font;composite=g.composite;}
 public Graphics create(){return new Graphics2D(this);}
 public void dispose(){if(save>0)c.restoreToCount(save);save=0;}
 public void setRenderingHint(Object k,Object v){if(k.equals(RenderingHints.KEY_INTERPOLATION))image.setFilterBitmap(!v.equals(RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR));}
 public int getRenderingHint(Object k){return RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR;}
 public void setColor(Color a){color=a;p.setShader(null);p.setColor(a.value);p.setAlpha(Math.round(a.getAlpha()*composite.opacity));}
 public Color getColor(){return color;}
 public void setFont(Font f){font=f;f.apply(p);}
 public Font getFont(){return font;}
 public FontMetrics getFontMetrics(){return new FontMetrics(font);}
 public FontMetrics getFontMetrics(Font f){return new FontMetrics(f);}
 public void setStroke(BasicStroke s){p.setStrokeWidth(s.width);}
 public void setPaint(GradientPaint a){p.setShader(a.shader);p.setAlpha(image.getAlpha());}
 public void setComposite(AlphaComposite a){composite=a;PorterDuffXfermode mode=a.mode==PorterDuff.Mode.SRC_OVER?null:new PorterDuffXfermode(a.mode);image.setXfermode(mode);p.setXfermode(mode);image.setAlpha(Math.round(255*a.opacity));p.setAlpha(Math.round(color.getAlpha()*a.opacity));}
 public AlphaComposite getComposite(){return composite;}
 public void translate(double x,double y){c.translate((float)x,(float)y);}
 public void rotate(double a){c.rotate((float)Math.toDegrees(a));}
 public void rotate(double a,double x,double y){c.rotate((float)Math.toDegrees(a),(float)x,(float)y);}
 public void scale(double x,double y){c.scale((float)x,(float)y);}
 public void transform(AffineTransform a){c.concat(a.m);}
 public void setTransform(AffineTransform a){c.setMatrix(a.m);}
 public AffineTransform getTransform(){return new AffineTransform(c.getMatrix());}
 public boolean hitClip(int x,int y,int w,int h){return !c.quickReject(x,y,x+w,y+h,Canvas.EdgeType.BW);}
 public void clipRect(int x,int y,int w,int h){c.clipRect(x,y,x+w,y+h);}
 public void clip(Shape s){c.clipPath(s.path());}
 public Rectangle getClipBounds(){Rect r=c.getClipBounds();return new Rectangle(r.left,r.top,r.width(),r.height());}
 public Shape getClip(){return getClipBounds();}
 public void setClip(Shape s){Matrix m=c.getMatrix();c.restoreToCount(save);save=c.save();c.setMatrix(m);if(s!=null)clip(s);}
 public void setClip(int x,int y,int w,int h){setClip(new Rectangle(x,y,w,h));}
 private Paint stroke(){p.setStyle(Paint.Style.STROKE);return p;}
 private Paint fill(){p.setStyle(Paint.Style.FILL);return p;}
 public void fill(Shape s){c.drawPath(s.path(),fill());}
 public void draw(Shape s){c.drawPath(s.path(),stroke());}
 public void drawString(String s,float x,float y){p.setAntiAlias(true);c.drawText(s,x,y,fill());p.setAntiAlias(false);}
 public void fillRect(int x,int y,int w,int h){if(w>0&&h>0)c.drawRect(x,y,x+w,y+h,fill());}
 public void drawRect(int x,int y,int w,int h){c.drawRect(x+.5f,y+.5f,x+w+.5f,y+h+.5f,stroke());}
 public void drawLine(int x,int y,int a,int b){c.drawLine(x+.5f,y+.5f,a+.5f,b+.5f,stroke());c.drawPoint(a+.5f,b+.5f,p);}
 public void fillOval(int x,int y,int w,int h){c.drawOval(x,y,x+w,y+h,fill());}
 public void drawOval(int x,int y,int w,int h){c.drawOval(x,y,x+w,y+h,stroke());}
 public void fillRoundRect(int x,int y,int w,int h,int a,int b){c.drawRoundRect(x,y,x+w,y+h,a/2f,b/2f,fill());}
 public void drawRoundRect(int x,int y,int w,int h,int a,int b){c.drawRoundRect(x,y,x+w,y+h,a/2f,b/2f,stroke());}
 public void fillPolygon(int[] x,int[] y,int n){fill(new Polygon(x,y,n));}
 public void drawPolygon(int[] x,int[] y,int n){Polygon a=new Polygon(x,y,n);a.closePath();draw(a);}
 public boolean drawImage(Image i,int x,int y,Object o){if(i==null)return false;c.drawBitmap(i.bitmap,x,y,image);return true;}
 public boolean drawImage(Image i,int x,int y,int w,int h,Object o){return i!=null&&drawImage(i,x,y,x+w,y+h,0,0,i.getWidth(),i.getHeight(),o);}
 public boolean drawImage(Image i,int x,int y,int a,int b,int u,int v,int r,int s,Object o){
  if(i==null)return false;
  boolean flip=(x>a)!=(u>r),up=(y>b)!=(v>s);
  if(flip||up){c.save();c.scale(flip?-1:1,up?-1:1,(x+a)*.5f,(y+b)*.5f);}
  c.drawBitmap(i.bitmap,new Rect(Math.min(u,r),Math.min(v,s),Math.max(u,r),Math.max(v,s)),new Rect(Math.min(x,a),Math.min(y,b),Math.max(x,a),Math.max(y,b)),image);
  if(flip||up)c.restore();return true;
 }
 public Graphics create(int x,int y,int w,int h){Graphics g=create();g.translate(x,y);g.clipRect(0,0,w,h);return g;}
 public void drawPolyline(int[] x,int[] y,int n){draw(new Polygon(x,y,n));}
 public boolean drawImage(Image i,AffineTransform m,Object o){c.drawBitmap(i.bitmap,m.m,image);return true;}
}