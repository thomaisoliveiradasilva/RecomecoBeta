import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.TipoItem;
import main.Game;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
public class ToolAttackCheck {
 public static void main(String[] args) throws Exception {
  Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
  Player p = new Player(80,80,16,32,null);
  Hotbar h = new Hotbar(); p.setHotbar(h);
  Field field = Player.class.getDeclaredField("ataqueCorpo"); field.setAccessible(true);
  BufferedImage[] frames=(BufferedImage[])field.get(p);
  for(int f=0; f<4; f++) for(int y=0;y<32;y++) for(int x=0;x<16;x++)
   if(frames[f].getRGB(x,y)!=Game.sprite.spritsheet.getRGB(464+16*f+x,y)) throw new AssertionError("Recorte incorreto");
  for(TipoItem tipo:new TipoItem[]{TipoItem.MACHADO,TipoItem.PICARRETA,TipoItem.MARRETA,TipoItem.ENXADA}) {
   h.setItem(0,new ItemStack(tipo,1));
   for(int direcao:new int[]{p.direita,p.esquerda}) {
    p.direcaoAtual=direcao; p.iniciarUsoFerramenta();
    if(!p.estaUsandoFerramenta()) throw new AssertionError("Nao iniciou: "+tipo);
    for(int i=0;i<24;i++) {
     BufferedImage img=new BufferedImage(240,240,BufferedImage.TYPE_INT_ARGB);
     var g=img.createGraphics(); p.render(g); g.dispose(); p.tick();
    }
    if(p.estaUsandoFerramenta()) throw new AssertionError("Nao terminou: "+tipo);
   }
  }
  Inventory inv=new Inventory();
  for(int i=0;i<4;i++) if(inv.getCursor().getLateral().getItem(i)==null) throw new AssertionError("Ferramenta inicial ausente");
  h.selecionar(1); p.iniciarUsoFerramenta();
  if(p.estaUsandoFerramenta()) throw new AssertionError("Ataque fora do slot zero");
  System.out.println("PASS: quatro ferramentas, duas direcoes, recortes, fim do golpe e equipamentos iniciais.");
 }
}
