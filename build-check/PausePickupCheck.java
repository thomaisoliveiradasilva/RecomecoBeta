import entidades.Player;import objetos.Caixa;import main.Game;import graficos.Spritsheet;import inventario.*;import input.Keyboard;import java.awt.Canvas;import java.awt.event.KeyEvent;
class PausePickupCheck {
 static KeyEvent key(Canvas c,int k,boolean up){return new KeyEvent(c,up?KeyEvent.KEY_RELEASED:KeyEvent.KEY_PRESSED,0,0,k,KeyEvent.CHAR_UNDEFINED);}
 public static void main(String[] a)throws Exception{
 try{
 Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
 Player p=new Player(100,100,16,32,null);InventoryMenu menu=new InventoryMenu();p.setHotbar(menu.getHotbar());
 Caixa caixa=new Caixa(130,130,32,32,null);p.objetoSegurando=caixa;p.pegando=true;p.iniciarAnimacaoPegar();
 if(p.objetoPegarX!=130||p.objetoPegarY!=130)throw new AssertionError("Origem nao salva");
 for(int i=0;i<24;i++)p.tick();
 if(!p.segurando||p.pegando)throw new AssertionError("Nao pegou objeto");
 p.iniciarAnimacaoColocar();for(int i=0;i<24;i++)p.tick();
 if(p.segurando||p.colocando||p.objetoSegurando!=null)throw new AssertionError("Nao colocou objeto");
 Keyboard kb=new Keyboard(p,menu);Canvas c=new Canvas();
 kb.keyPressed(key(c,KeyEvent.VK_BACK_SPACE,false));kb.keyPressed(key(c,KeyEvent.VK_BACK_SPACE,false));
 if(!menu.estaAberto())throw new AssertionError("Repeticao fechou pausa");
 kb.keyReleased(key(c,KeyEvent.VK_BACK_SPACE,true));kb.keyPressed(key(c,KeyEvent.VK_BACK_SPACE,false));
 if(menu.estaAberto())throw new AssertionError("Nao fechou inventario");
 kb.keyPressed(key(c,KeyEvent.VK_P,false));kb.keyPressed(key(c,KeyEvent.VK_P,false));
 if(!menu.getHotbar().seletorEquipamentosAberto())throw new AssertionError("Nao abriu P");
 kb.keyReleased(key(c,KeyEvent.VK_P,true));
 if(menu.getHotbar().seletorEquipamentosAberto())throw new AssertionError("Nao fechou P");
 System.out.println("PASS: pegar e colocar objeto, pausa Backspace sem repeticao e pausa P.");
 }finally{audios.Audio.fechar();}
 }
}
