import entidades.Player;import inventario.*;import input.Keyboard;import main.Game;import world.*;import graficos.Spritsheet;import java.awt.Canvas;import java.awt.event.*;
class AttackMovementCheck {
 static Canvas c=new Canvas();
 static void key(Keyboard k,int code,boolean release){var e=new KeyEvent(c,release?KeyEvent.KEY_RELEASED:KeyEvent.KEY_PRESSED,0,0,code,KeyEvent.CHAR_UNDEFINED);if(release)k.keyReleased(e);else k.keyPressed(e);}
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 public static void main(String[] args){
 Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");Player p=new Player(100,100,16,32,null);InventoryMenu menu=new InventoryMenu();Game.sceneManager=new SceneManager(p,menu.getHotbar());Game.sceneManager.changeScene(SceneType.FOREST_BAMBU);Keyboard k=new Keyboard(p,menu);
 for(int direction:new int[]{KeyEvent.VK_A,KeyEvent.VK_D}){
  key(k,direction,false);key(k,KeyEvent.VK_U,false);int x=p.getX();
  for(int i=0;i<45;i++)p.tick();check(p.getX()==x,"Andou durante ataque");
  key(k,KeyEvent.VK_U,true);for(int i=0;i<21;i++)p.tick();check(direction==KeyEvent.VK_A?p.getX()<x:p.getX()>x,"Nao retomou caminhada");key(k,direction,true);
 }
 key(k,KeyEvent.VK_U,false);key(k,KeyEvent.VK_D,false);key(k,KeyEvent.VK_U,true);int x=p.getX();for(int i=0;i<21;i++)p.tick();check(p.getX()>x,"Direcao durante ataque ignorada");key(k,KeyEvent.VK_D,true);
 key(k,KeyEvent.VK_A,false);key(k,KeyEvent.VK_U,false);key(k,KeyEvent.VK_A,true);key(k,KeyEvent.VK_U,true);x=p.getX();for(int i=0;i<25;i++)p.tick();check(p.getX()==x,"Andou com direcao solta");
 key(k,KeyEvent.VK_D,false);key(k,KeyEvent.VK_U,false);k.focusLost(new FocusEvent(c,FocusEvent.FOCUS_LOST));x=p.getX();for(int i=0;i<25;i++)p.tick();check(p.getX()==x&&!p.estaUsandoFerramenta(),"Foco manteve comandos");
 System.out.println("PASS: ataque prioritario, retomada A/D, direcao durante ataque, soltura e perda de foco.");
 }
}
