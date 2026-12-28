package world;
import main.Game;
import java.awt.image.BufferedImage;
public class LongarinaFrenteCheck {
 public static void main(String[] args){
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  Game.player=new entidades.Player(320,220,16,32,null);
  var barra=new inventario.InventoryMenu().getHotbar();
  Game.sceneManager=new SceneManager(Game.player,barra);
  for(boolean madeira:new boolean[]{true,false}){
   var cena=new CasaInterior(Game.player,barra,null);
   var l=new construcao.Longarina(40,40);
   plataformaTiles.PlataformaTiles c=madeira?new plataformaTiles.CoberturaMadeira(40,40,cena):new plataformaTiles.CoberturaMaquinas(40,40,cena);
   c.definirOrdemNaCamada(99);
   cena.adicionarLongarina(l);
   cena.adicionarPlataformaTile(c);
   var atual=new BufferedImage(640,360,2);
   var esperado=new BufferedImage(640,360,2);
   var inverso=new BufferedImage(640,360,2);
   cena.renderizarConstrucoes(atual.createGraphics());
   c.render(esperado.createGraphics()); l.render(esperado.createGraphics());
   l.render(inverso.createGraphics()); c.render(inverso.createGraphics());
   int n=0;
   for(int x=40;x<640;x++)for(int y=40;y<360;y++)
    if(esperado.getRGB(x,y)!=inverso.getRGB(x,y)){
     n++;
     if(atual.getRGB(x,y)!=esperado.getRGB(x,y)) throw new AssertionError("ordem");
    }
   System.out.println(c.getClass()+" pixels: "+n);
   if(n==0) throw new AssertionError("sem sobreposicao");
  }
 }
}
