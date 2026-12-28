package inventario;
import main.Game;
import items.*;
import plataformaTiles.ForjaRustica;
import java.awt.event.KeyEvent;
public class ForjaDiretaCheck {
 public static void main(String[] args)throws Exception{
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=new entidades.Player(40,100,16,32,null){
   public boolean estaNoImpactoVertical(){return true;}
   public boolean cabecaFerramentaAtinge(java.awt.Rectangle alvo){return true;}
  };
  Game.player=p;
  var menu=new InventoryMenu();
  Game.sceneManager=new world.SceneManager(p,menu.getHotbar());
  var cena=new world.CasaInterior(p,menu.getHotbar(),null);
  var campo=InventoryMenu.class.getDeclaredField("menuForja");campo.setAccessible(true);
  var m=(MenuForja)campo.get(menu);
  int n=0;
  for(var liga:LigaForja.values())if(liga.nivel>0)for(var tipo:TipoItem.values())if(tipo.ehEquipamentoForjavel()){
   var f=new ForjaRustica(40,20,cena);
   var golpes=ForjaRustica.class.getDeclaredField("golpes");golpes.setAccessible(true);golpes.setInt(f,ForjaRustica.MARTELADAS);
   var mochila=menu.getInventory().getCursor().getMochila();
   for(int i=0;i<30;i++)mochila.setItem(i,null);
   for(int i=1;i<10;i++)menu.getHotbar().setItem(i,null);
   mochila.setItem(0,new ItemStack(liga.produto(),liga.custoEquipamento(tipo)));
   if(!menu.abrirForja(f))throw new AssertionError();
   m.receberTecla(KeyEvent.VK_UP);
   var categorias=java.util.List.of(TipoItem.MACHADO,TipoItem.PICARRETA,TipoItem.MACA_DE_GUERRA,TipoItem.ENXADA,TipoItem.MARRETA,TipoItem.SERROTE,TipoItem.ESPADA);
   for(int i=0;i<=categorias.indexOf(tipo);i++)m.receberTecla(KeyEvent.VK_RIGHT);
   m.receberTecla(KeyEvent.VK_DOWN);
   for(int i=1;i<liga.nivel;i++)m.receberTecla(KeyEvent.VK_RIGHT);
   if(tipo==TipoItem.MACHADO && liga.nivel==1){
    var img=new java.awt.image.BufferedImage(640,360,2);m.render(img.createGraphics());
    javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/ForjaDireta.png"));
   }
   if(n%2==0)m.receberTecla(KeyEvent.VK_J);
   else m.clicar(250+(liga.nivel-1)%3*43,85+(liga.nivel-1)/3*35);
   m.atualizarEntrega(System.nanoTime()+10000000000L);
   if(!f.lingoteNaForja()||mochila.getItem(0)!=null)throw new AssertionError(tipo+" "+liga);
   var c=new ColetorItens();
   for(int i=0;i<250;i++)f.receberMateriais(c);
   for(int i=0;i<20;i++){
    if(i==8){
     var dados=new save.DadosSave(); f.salvarEstado(dados,"f");
     dados.inteiro("f.materiaisRecebidos",ForjaRustica.LINHAS);
     dados.inteiro("f.pedras",ForjaRustica.PEDRAS);
     dados.inteiro("f.carvoes",ForjaRustica.CARVOES);
     f=new ForjaRustica(40,20,cena);
     f.carregarEstado(dados,"f",cena,null);
     if(n==0){
      dados.item("f.projetoPeca",new ItemStack(TipoItem.CABO_FORJADO,1));
      var antiga=new ForjaRustica(40,20,cena);
      antiga.carregarEstado(dados,"f",cena,null);
      var devolvidos=new ColetorItens();
      antiga.receberMateriais(devolvidos);
      if(!devolvidos.temItemSolto(liga.produto()))throw new AssertionError("devolucao");
     }
    }
    if(!f.martelarBigorna(p))throw new AssertionError("golpe "+i);
   }
   for(int i=0;i<50;i++)f.receberMateriais(c);
   var itens=ColetorItens.class.getDeclaredField("itens");itens.setAccessible(true);
   var lista=(java.util.List<?>)itens.get(c);
   var item=((ItemColetavel)lista.get(0)).getPilha();
   if(lista.size()!=1||item.getTipo()!=tipo||item.getNivelFerramenta()!=liga.nivel)throw new AssertionError(tipo);
   n++;
  }
  System.out.println("OK "+n+" equipamentos");
  var d=new save.DadosSave();
  for(var tipo:new TipoItem[]{TipoItem.PONTA_MACHADO,TipoItem.CABO_FORJADO}){
   var i=new ItemStack(tipo,1);i.setNivelFerramenta(3);d.item("teste",i);
   var novo=d.item("teste");
   if(tipo==TipoItem.CABO_FORJADO ? novo.getTipo()!=LigaForja.paraNivel(3).produto()||novo.getQuantidade()!=2 : novo.getTipo()!=TipoItem.MACHADO||novo.getNivelFerramenta()!=3)throw new AssertionError(tipo);
  }
  System.out.println("OK save antigo");
 }
}
