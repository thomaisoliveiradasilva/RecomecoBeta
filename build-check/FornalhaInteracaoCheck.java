package inventario;
import main.Game;
import construcao.Fornalha;
import items.TipoItem;
import java.awt.image.BufferedImage;
public class FornalhaInteracaoCheck {
 public static void main(String[] args)throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  Game.player=new entidades.Player(80,120,16,32,null);
  var menu=new InventoryMenu();
  var mochila=menu.getInventory().getCursor().getMochila();
  var barra=menu.getHotbar();
  Game.sceneManager=new world.SceneManager(Game.player,barra);
  var cena=new world.CasaInterior(Game.player,barra,null);
  var atual=world.SceneManager.class.getDeclaredField("currentScene");atual.setAccessible(true);atual.set(Game.sceneManager,cena);
  var img=new BufferedImage(640,360,2);var g=img.createGraphics();
  var campo=InventoryMenu.class.getDeclaredField("menuFornalha");campo.setAccessible(true);
  var painel=(MenuFornalha)campo.get(menu);
  var f=new Fornalha(100,100);
  for(String nome:new String[]{"pedrasRecebidas","golpesRecebidos"}){
   var valor=Fornalha.class.getDeclaredField(nome); valor.setAccessible(true);valor.setInt(f,nome.startsWith("p")?50:5);
  }
  if(!menu.abrirFornalha(cena,f))throw new AssertionError();
  barra.setItem(1,new ItemStack(TipoItem.CARVAO,50));
  menu.clicarOficina(110,245);painel.soltarItem(254,180);
  if(f.getEntrada(1)!=50)throw new AssertionError("carvao");
  for(int i=0;i<7;i++){
   int custo=Fornalha.custoProduto(i);
   mochila.setItem(0,new ItemStack(Fornalha.tipoEntrada(i+2),custo));
   menu.clicarOficina(80,64);menu.render(g);
   painel.soltarItem(250,105);menu.render(g);
   if(f.getEntrada(i+2)!=custo||!f.acender())throw new AssertionError("entrada "+i);
   for(int j=0;j<400;j++){menu.atualizarFornalhaAberta();if(j%10==0)menu.render(g);}
   if(f.getSaida(i)!=1)throw new AssertionError("saida "+i);
   menu.clicarOficina(250,69);menu.alternar();
   if(!menu.abrirFornalha(cena,f))throw new AssertionError("reabrir");
  }
  System.out.println("OK 7 receitas");
  barra.setItem(1,new ItemStack(TipoItem.MINERIO_FERRO,999));
  menu.clicarOficina(110,245);painel.soltarItem(349,105);
  if(f.getEntrada(2)!=999||!f.acender())throw new AssertionError("pilha cheia");
  for(int i=0;i<30;i++){
   menu.alternar();
   audios.Audio.definirPausado(false);
   f.tick();
   if(!menu.abrirFornalha(cena,f))throw new AssertionError("reabertura");
   audios.Audio.definirPausado(true);
   menu.atualizarFornalhaAberta();menu.render(g);
  }
  if(!f.estaAcesa()||f.getEntrada(2)!=999)throw new AssertionError("estoque");
  System.out.println("OK 30 reaberturas com 999 minerios");
  var thread=new Thread(()->{while(!Thread.currentThread().isInterrupted()){painel.clicar(350,69);painel.clicar(250,105);}});
  thread.setDaemon(true);thread.start();
  for(int j=0;j<2000;j++){menu.atualizarFornalhaAberta();menu.render(g);}
  thread.interrupt();thread.join(1000);
  System.out.println("OK 2000 quadros");
  for(int i=0;i<3;i++){
   mochila.setItem(0,new ItemStack(Fornalha.tipoEntrada(i+3),999));
   painel.clicar(85,65);painel.soltarItem(265+i*33,110);
   if(f.entradaNoSlot(3+i)!=i+3)throw new AssertionError("slot "+i);
  }
  for(int i=0;i<1200;i++)menu.atualizarFornalhaAberta();
  for(int i=0;i<4;i++)if(f.produtoNoSlot(i)<0)throw new AssertionError("produto "+i);
  for(int i=0;i<30;i++)mochila.setItem(i,new ItemStack(new TipoItem[]{TipoItem.ESCADA,TipoItem.MINERIO_VENENITA,TipoItem.PO_DE_FERRO,TipoItem.BARRA_FERRO,TipoItem.CARVAO}[i%5],999));
  painel.render(g);
  javax.imageio.ImageIO.write(img,"png",new java.io.File("build-check/SlotsFornalha.png"));
 }
}
