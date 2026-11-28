import input.Keyboard;
import inventario.InventoryMenu;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import javax.swing.SwingUtilities;
public class HoldPickupCheck {
 static class Menu extends InventoryMenu {
  volatile int count;
  volatile boolean open=true;
  public boolean estaAberto() { return open; }
  public void pegarUmItem() { count++; }
 }
 static void check(boolean ok) { if(!ok) throw new AssertionError(); }
 public static void main(String[] args) throws Exception {
  Menu menu=new Menu(); Keyboard keyboard=new Keyboard(null,menu); Canvas source=new Canvas();
  KeyEvent press=new KeyEvent(source,KeyEvent.KEY_PRESSED,0,0,KeyEvent.VK_I,'i');
  KeyEvent release=new KeyEvent(source,KeyEvent.KEY_RELEASED,0,0,KeyEvent.VK_I,'i');
  SwingUtilities.invokeAndWait(()->{ keyboard.keyPressed(press); check(menu.count==1); keyboard.keyPressed(press); check(menu.count==1); });
  Thread.sleep(620);
  SwingUtilities.invokeAndWait(()->keyboard.keyReleased(release));
  int held=menu.count; check(held>=4 && held<=6);
  Thread.sleep(250); check(menu.count==held);
  SwingUtilities.invokeAndWait(()->{keyboard.keyPressed(press); keyboard.keyReleased(release);});
  check(menu.count==held+1);
  Thread.sleep(300); check(menu.count==held+1);
  SwingUtilities.invokeAndWait(()->keyboard.keyPressed(press));
  menu.open=false; int closed=menu.count;
  Thread.sleep(350); check(menu.count==closed);
  SwingUtilities.invokeAndWait(()->keyboard.keyReleased(release));
  System.out.println("OK: toque imediato, repeticao ao segurar, eventos duplicados ignorados, parada ao soltar e inventario fechado.");
 }
}
