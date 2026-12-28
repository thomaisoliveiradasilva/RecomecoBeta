package world;
import main.Game;
import plataformaTiles.CoberturaMaquinas;
public class SaltoCobertaCheck {
 public static void main(String[] args) throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=new entidades.Player(100,420,16,32,null);
  Game.player=p;
  var barra=new inventario.InventoryMenu().getHotbar();
  Game.sceneManager=new SceneManager(p,barra);
  var cena=new CasaInterior(p,barra,null);
  var c=new CoberturaMaquinas(40,140,cena);
  var golpes=CoberturaMaquinas.class.getDeclaredField("golpesRecebidos");
  golpes.setAccessible(true);
  golpes.setInt(c,CoberturaMaquinas.GOLPES_NECESSARIOS);
  cena.adicionarPlataformaTile(c);
  p.setX(40+c.getWidth()/2-8);
  p.vy=-4;
  for(int y=420;y>40;y-=4){
   var antes=p.getHitbox();
   p.setY(y-4);
   cena.colidirJogadorComTelhados(p,antes,y);
   if(p.getVy()!=-4 || p.getY()!=y-4) throw new AssertionError("Subida bloqueada");
  }
  p.vy=4;
  for(int y=40;y<420;y+=4){
   var antes=p.getHitbox();
   p.setY(y+4);
   cena.colidirJogadorComTelhados(p,antes,y);
   if(p.getVy()==0){System.out.println("OK subiu e pousou em "+p.getHitbox().getMaxY());return;}
  }
  throw new AssertionError("Nao pousou");
 }
}
