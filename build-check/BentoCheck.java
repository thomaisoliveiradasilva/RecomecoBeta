package inventario;
import main.Game;
import items.*;
import world.*;
import veiculos.Carroca;
import java.awt.image.BufferedImage;
public class BentoCheck {
 static void render(String nome,java.util.function.Consumer<java.awt.Graphics> render)throws Exception{
  var tela=new BufferedImage(640,360,2);
  var g=tela.createGraphics();render.accept(g);g.dispose();
  javax.imageio.ImageIO.write(tela,"png",new java.io.File("../build-check/"+nome+".png"));
 }
 static void transicao()throws Exception{
  for(int i=0;i<200 && Game.sceneManager.estaEmTransicao();i++){Thread.sleep(10);Game.sceneManager.tickTransicao();}
  assert !Game.sceneManager.estaEmTransicao();
 }
 static void pos(int x,int y){
  var p=Game.player;p.setX(x+p.getX()-(int)p.getHitbox().getCenterX());
  p.setY(y+p.getY()-(int)p.getHitbox().getMaxY());p.confirmarApoioPulo();
 }
 public static void main(String[] args)throws Exception{
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var m=Game.inventoryMenuAtivo=Game.inventoryMenu=new InventoryMenu();
  var b=m.getHotbar();p.setHotbar(b);var inv=m.getInventory();
  var sm=Game.sceneManager=new SceneManager(p,b);
  Game.menuInicial.fechar();Game.construtor=new construcao.Construtor(p);Game.editorBau=new construcao.EditorBau(p);
  sm.trocarCenaAgora(SceneType.VILAREJO);var vila=sm.getCurrentScene();
  pos(1670,300);vila.tick();render("nico-novo",vila::render);
  pos(3450,300);vila.tick();render("base-vila",vila::render);
  pos(2400,300);vila.tick();render("feirante",vila::render);
  assert sm.abrirLojaDaVovo(m);render("frutas",m::render);
  m.receberTeclaLojaVovo(75);
  pos(2000,300);vila.tick();assert !vila.interagirPorta(p);
  var dialogo=inv.jornada();
  dialogo.conversar();var fala=dialogo.resposta();assert dialogo.letrasVisiveis()==0;
  dialogo.avancarFala();assert dialogo.falando() && dialogo.resposta().equals(fala) && dialogo.letrasVisiveis()==fala.length() && dialogo.quadroBalao()==3;
  dialogo.avancarFala();assert !dialogo.falando() && !dialogo.temPedido();
  pos(3372,300);p.right=true;
  for(int i=0;i<450 && p.getX()<3822;i++)vila.tick();
  p.right=false;System.out.println(p.getHitbox());assert Math.abs(p.getHitbox().getMaxY()-140)<=2;
  pos(3616,220);vila.tick();render("subida",vila::render);
  pos(4146,140);vila.tick();render("bento",vila::render);
  assert vila.falarComLenhador(p);vila.tick();assert dialogo.conversaLocal();

  dialogo.avancarFala();render("bento-opcoes",vila::render);
  dialogo.moverOpcao(1);dialogo.avancarFala();dialogo.avancarFala();assert dialogo.opcoes().size()==4;
  dialogo.voltarPergunta();dialogo.avancarFala();dialogo.moverOpcao(2);dialogo.avancarFala();
  assert m.estaComLojaVovoAberta();
  inv.getEconomia().creditar(100);render("bento-loja",m::render);m.receberTeclaLojaVovo(74);
  assert inv.getEconomia().saldo()==82;m.receberTeclaLojaVovo(75);
  int saldo=82;
  for(var pedido:PedidosBento.LISTA){
   dialogo.conversarBento();dialogo.avancarFala();dialogo.avancarFala();dialogo.avancarFala();
   render("bento-pedido"+saldo,vila::render);
   var mochila=inv.getCursor().getMochila();
   int i=0;for(var mat:pedido.materiais())mochila.setItem(i++,new ItemStack(mat.tipo(),mat.meta()+1));
   dialogo.avancarFala();vila.tick();
   var entrega=dialogo.menu();assert entrega!=null;
   if(saldo==82){
    mochila.setItem(0,new ItemStack(TipoItem.PEDRA,3));
    entrega.tecla(74);entrega.tecla(74);vila.tick();assert dialogo.bento.entregues[0]==3;
    var dados=new save.DadosSave();dialogo.salvar(dados);dialogo.carregar(dados);
    assert dialogo.bento.entregues[0]==3 && dialogo.bento.aceito;
    var tabela=new MenuMissoes(inv);tabela.receberTecla(68);
    render("tabela-bento",g->tabela.render(g,true,true));
    mochila.setItem(0,new ItemStack(TipoItem.PEDRA,8));
    dialogo.conversarBento();for(int j=0;j<4;j++)dialogo.avancarFala();
    entrega=dialogo.menu();
   }
   Thread.sleep(150);render("bento-entrega"+saldo,entrega::render);
   for(int k=0;k<i;k++){
    entrega.tecla(74);entrega.tecla(74);vila.tick();
    assert mochila.getItem(k).getQuantidade()==1;
   }
   saldo+=pedido.pagamento();assert inv.getEconomia().saldo()==saldo;
   assert dialogo.menu()==null && dialogo.falando();dialogo.fechar();
  }
  assert dialogo.bento.atual()==null;
  audios.Audio.definirPausado(true);
  var moeda=audios.Audio.class.getDeclaredField("MOEDA");moeda.setAccessible(true);
  var efeito=moeda.get(null);var clips=efeito.getClass().getDeclaredField("canais");clips.setAccessible(true);
  var canais=(javax.sound.sampled.Clip[])clips.get(efeito);
  Thread.sleep(500);audios.Audio.tocarMoeda();Thread.sleep(100);
  for(var canal:canais)if(canal!=null)System.out.println("moeda "+canal.isRunning()+" "+canal.getFramePosition()+"/"+canal.getFrameLength());
  System.out.println("OK Bento "+saldo);System.exit(0);
 }
}