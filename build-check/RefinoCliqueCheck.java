package inventario;
import items.*;
import main.Game;
import plataformaTiles.ForjaRustica;
import construcao.Triturador;
public class RefinoCliqueCheck {
 static Object campo(Object o,String nome)throws Exception{
  var f=o.getClass().getDeclaredField(nome);f.setAccessible(true);return f.get(o);
 }
 public static void main(String[] args)throws Exception{
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  Game.player=new entidades.Player(40,100,16,32,null);
  var t=new Triturador(0,0,false);
  for(var tipo:TipoItem.values()) if(tipo.name().startsWith("PO_") || tipo==TipoItem.SAL || tipo==TipoItem.SERRAGEM)
   if(Triturador.aceitaItem(tipo)||t.triturar(tipo,1)!=null) throw new AssertionError(tipo);
  var menu=new InventoryMenu();
  for(int teste=0;teste<4;teste++){
   Game.sceneManager=new world.SceneManager(Game.player,menu.getHotbar());
   var cena=new world.CasaInterior(Game.player,menu.getHotbar(),null);
   var f=new ForjaRustica(100,100,cena);
   var golpes=ForjaRustica.class.getDeclaredField("golpes");golpes.setAccessible(true);golpes.setInt(f,ForjaRustica.MARTELADAS);
   var m=(MenuForja)campo(menu,"menuForja");
   var mochila=menu.getInventory().getCursor().getMochila();
   mochila.setItem(0,new ItemStack(TipoItem.BARRA_FERRO,2));
   mochila.setItem(1,null);
   if(!menu.abrirForja(f))throw new AssertionError();
   menu.clicarOficina(250,85);
   if(campo(m,"entrega")!=null)throw new AssertionError("sem aditivos");
   mochila.setItem(1,new ItemStack(TipoItem.PO_DE_CARVAO,1));
   menu.alternar();
   menu.abrirForja(f);
   if(teste==0){
    var img=new java.awt.image.BufferedImage(640,360,2);
    m.render(img.createGraphics());
    javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/refinoClique.png"));
    menu.clicarOficina(250,85);
   }else if(teste==1)menu.clicarOficina(82,65);
   else if(teste==2)menu.clicarOficina(509,45);
   else m.receberTecla(java.awt.event.KeyEvent.VK_J);
   m.receberTecla(java.awt.event.KeyEvent.VK_ENTER);
   m.atualizarEntrega(System.nanoTime()+10000000000L);
   if(!campo(f,"etapa").toString().equals("AQUECENDO")||mochila.getItem(0).getQuantidade()!=1||mochila.getItem(1)==null||menu.estaAberto())throw new AssertionError("inicio "+teste);
   var c=new ColetorItens(); boolean arco=false;
   for(int i=0;i<300;i++){f.receberMateriais(c);arco|=campo(f,"etapa").toString().equals("EM_ARCO");}
   if(!arco||!campo(f,"etapa").toString().equals("PRIMEIROS_GOLPES"))throw new AssertionError("bigorna");
   if(f.iniciarRefino(LigaForja.FERRO_REFORCADO,menu.getInventory()))throw new AssertionError("ocupada");
   System.out.println("OK "+teste);
  }
 }
}
