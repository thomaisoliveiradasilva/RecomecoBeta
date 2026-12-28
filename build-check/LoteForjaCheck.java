package inventario;
import main.Game;
import items.*;
import plataformaTiles.ForjaRustica;
import java.awt.event.KeyEvent;
import save.DadosSave;
public class LoteForjaCheck {
 static Object campo(Object o,String nome)throws Exception {
  var f=o.getClass().getDeclaredField(nome); f.setAccessible(true);return f.get(o);
 }
 static void exigir(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static ForjaRustica recarregar(ForjaRustica f,world.Scene cena){
  var d=new DadosSave();f.salvarEstado(d,"f");
  d.inteiro("f.materiaisRecebidos",ForjaRustica.LINHAS);
  d.inteiro("f.pedras",ForjaRustica.PEDRAS);
  d.inteiro("f.carvoes",ForjaRustica.CARVOES);
  var nova=new ForjaRustica(40,20,cena);nova.carregarEstado(d,"f",cena,null);return nova;
 }
 static void entregar(ColetorItens c,int qtd){
  var item=new ItemColetavel(90,205,new ItemStack(TipoItem.PO_DE_CARVAO,qtd));
  item.iniciarDescarte(90,205,90,205);item.vy=1;c.adicionar(item);
 }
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
  var m=(MenuForja)campo(menu,"menuForja");
  var f=new ForjaRustica(40,20,cena);
  var golpes=ForjaRustica.class.getDeclaredField("golpes");golpes.setAccessible(true);golpes.setInt(f,ForjaRustica.MARTELADAS);
  var mochila=menu.getInventory().getCursor().getMochila();
  for(int i=0;i<30;i++)mochila.setItem(i,null);
  for(int i=1;i<10;i++)menu.getHotbar().setItem(i,null);
  mochila.setItem(0,new ItemStack(TipoItem.BARRA_FERRO,6));
  menu.getHotbar().setItem(1,new ItemStack(TipoItem.BARRA_FERRO,4));
  mochila.setItem(1,new ItemStack(TipoItem.PO_DE_CARVAO,10));
  exigir(menu.abrirForja(f),"abrir");
  for(int i=0;i<11;i++)m.clicar(250,85);
  exigir((int)campo(m,"quantidadeLote")==10 && campo(m,"entrega")==null,"limite");
  m.clicar(450,265); m.clicar(500,265);
  exigir((int)campo(m,"quantidadeLote")==10&&mochila.getItem(0).getQuantidade()==6,"ajuste");
  var img=new java.awt.image.BufferedImage(640,360,2);var g=img.createGraphics();m.render(g);
  javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/LoteForja.png"));
  menu.receberTeclaOficina(KeyEvent.VK_RIGHT);
  exigir((boolean)campo(m,"focoConfirmar") && campo(m,"entrega")==null,"direcional");
  menu.receberTeclaOficina(KeyEvent.VK_LEFT);
  exigir(!(boolean)campo(m,"focoConfirmar") && (int)campo(m,"quantidadeLote")==10,"voltar");
  menu.receberTeclaOficina(KeyEvent.VK_D);
  m.render(g);
  exigir(img.getRGB(514,257)==java.awt.Color.YELLOW.getRGB(),"seletor");
  javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/ConfirmarForja.png"));
  menu.receberTeclaOficina(KeyEvent.VK_J);
  m.atualizarEntrega(System.nanoTime()+10000000000L);
  exigir(f.lingoteNaForja() && mochila.getItem(0)==null && menu.getHotbar().getItem(1)==null && mochila.getItem(1).getQuantidade()==10,"custo");
  var c=new ColetorItens();int arcos=0;
  for(int i=0;i<210;i++){
   f.receberMateriais(c);f.render(g);
   if(campo(f,"etapa").toString().equals("EM_ARCO")){arcos++;if(arcos==15)f=recarregar(f,cena);}
  }
  exigir(arcos==51,"arcos "+arcos);
  for(int i=0;i<50;i++){exigir(f.martelarBigorna(p),"golpe "+i);if(i==37)f=recarregar(f,cena);}
  exigir(!f.martelarBigorna(p),"falta grafite");
  mochila.setItem(1,null);
  entregar(c,7);f.receberMateriais(c);f=recarregar(f,cena);
  exigir((int)campo(f,"recebido")==7 && !f.martelarBigorna(p),"parcial");
  entregar(c,3);f.receberMateriais(c);
  for(int i=0;i<50;i++)exigir(f.martelarBigorna(p),"final "+i);
  for(int i=0;i<100;i++)f.receberMateriais(c);
  var lista=(java.util.List<?>)campo(c,"itens");var produto=((ItemColetavel)lista.get(0)).getPilha();
  exigir(lista.size()==1&&produto.getQuantidade()==10&&produto.getTipo()==TipoItem.BARRA_FERRO_REFORCADO&&!f.lingoteNaForja(),"produto");
  System.out.println("OK: 10 ferro, 10 grafite, 50+50 golpes, 10 prontos");
  int i=0;
  for(var mat:LigaForja.SUPREMO.materiais)mochila.setItem(i++,new ItemStack(mat.getTipo(),10));
  menu.abrirForja(f);
  for(i=0;i<9;i++)m.receberTecla(KeyEvent.VK_RIGHT);
  for(i=0;i<10;i++)m.receberTecla(KeyEvent.VK_J);
  m.render(g);
  javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/LoteSupremo.png"));
  m.clicar(540,265);m.atualizarEntrega(System.nanoTime()+10000000000L);
  exigir((int)campo(f,"lote")==10&&campo(f,"liga")==LigaForja.SUPREMO,"supremo");
 }
}
