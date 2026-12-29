package inventario;
import main.Game;
import items.*;
import world.*;
import java.awt.image.BufferedImage;
public class ContratoCheck {
 static void foto(String nome,java.util.function.Consumer<java.awt.Graphics> fn)throws Exception{
  var tela=new BufferedImage(640,360,2);var g=tela.createGraphics();fn.accept(g);g.dispose();
  javax.imageio.ImageIO.write(tela,"png",new java.io.File("../build-check/"+nome+".png"));
 }
 static void avancar(JornadaLenhador j){j.avancarFala();j.avancarFala();}
 public static void main(String[] args)throws Exception{
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var m=Game.inventoryMenuAtivo=Game.inventoryMenu=new InventoryMenu();
  var b=m.getHotbar();p.setHotbar(b);var inv=m.getInventory();var j=inv.jornada();
  var sm=Game.sceneManager=new SceneManager(p,b);
  Game.menuInicial.fechar();Game.construtor=new construcao.Construtor(p);Game.editorBau=new construcao.EditorBau(p);
  sm.trocarCenaAgora(SceneType.VILAREJO);
  assert inv.comprarMachado().destino()==null;
  j.falarComNico();avancar(j);assert j.temContratoDeLimpeza();avancar(j);
  var loja=new MenuLojaVovo(m,true);
  var mochila=inv.getCursor().getMochila();
  mochila.setItem(0,new ItemStack(TipoItem.LATINHA,100));
  b.setItem(1,new ItemStack(TipoItem.LATINHA,4));
  m.alternar();inv.getCursor().selecionarSlot(InventoryArea.MOCHILA,0,0);foto("bolsa-nova",m::render);m.alternar();
  var missoes=new MenuMissoes(inv);foto("missao-nico",g->missoes.render(g,false,true));
  loja.receberTecla(9);foto("preco",loja::render);
  loja.receberTecla(85);
  for(int i=1;i<=100;i++)loja.atualizarEntrega(System.nanoTime()+i*400000000L);
  loja.soltarVenda();
  assert b.getItem(1).getQuantidade()==4 && mochila.getItem(0)==null && inv.getEconomia().saldo()==200;
  for(int k=0;k<6;k++)loja.receberTecla(83);
  loja.receberTecla(68);foto("preco-barra",loja::render);
  for(var t:JornadaLenhador.LIXO)if(t!=TipoItem.LATINHA){
    b.receberPilhaColetada(new ItemStack(t,100));System.out.println(inv.vender(t,100,true));
  }
  assert j.faltaMachado() && !j.premioPendente() && inv.getEconomia().saldo()==700;
  inv.vender(TipoItem.LATINHA,1,true);assert inv.getEconomia().saldo()==702;
  var save=new save.DadosSave();inv.salvarDados(save);inv.carregarDados(save);
  assert j.faltaMachado() && inv.getEconomia().saldo()==702;
  foto("missao-machado",g->missoes.render(g,false,true));
  j.conversar();avancar(j);assert m.estaComLojaVovoAberta();
  foto("loja-lenhador",m::render);m.receberTeclaLojaVovo(74);m.receberTeclaLojaVovo(74);
  assert inv.contarMaterial(TipoItem.MACHADO)==1 && inv.getEconomia().saldo()==652;
  m.receberTeclaLojaVovo(75);j.orientarAposPremio();avancar(j);
  j.conversar();avancar(j);j.fechar();
  for(int i=0;i<3;i++)j.depositouTronco();
  assert j.premioPendente();j.recolherPremio();j.recolherPremio();
  assert inv.getEconomia().saldo()==712;
  j.fechar();
  var vovo=new MenuLojaVovo(m);
  int saldo=inv.getEconomia().saldo();
  vovo.receberTecla(74);assert inv.getEconomia().saldo()<saldo;
  mochila.setItem(0,new ItemStack(TipoItem.PEDRA,5));
  vovo.receberTecla(68);vovo.apontar(83,70);
  foto("balao-vovo",vovo::render);
  vovo.receberTecla(85);vovo.soltarVenda();assert mochila.getItem(0).getQuantidade()==4;
  System.out.println("OK");System.exit(0);
 }
}
