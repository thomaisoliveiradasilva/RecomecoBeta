package inventario;
import main.Game;
import items.*;
import world.*;
import veiculos.Carroca;
import java.awt.image.BufferedImage;
public class VendaCheck {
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
  pos(2340,300);vila.tick();
  for(int seed=0;seed<200&&!Game.cicloDiaNoite.estaChovendo();seed++)Game.cicloDiaNoite.restaurarCalendario(CicloDiaNoite.TICKS_POR_DIA/2,0,seed);
  assert Game.cicloDiaNoite.estaChovendo();
  assert !vila.estaNaChuva(p.getHitbox());
  assert vila.estaNaChuva(new java.awt.Rectangle(2160,250,10,10));
  render("barraca-chuva",g->{vila.render(g);Game.cicloDiaNoite.renderChuva(g,vila);});
  Game.cicloDiaNoite.restaurarCalendario(0,0,0);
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
  for(int i=0;i<4;i++){assert vila.falarComLenhador(p);vila.tick();if(i==0)render("fala-bento",vila::render);}
  assert dialogo.menu()!=null;dialogo.fechar();
  for(int i=0;i<10;i++){vila.tick();if(i==2)render("bento1",vila::render);}render("bento2",vila::render);
  pos(4132,140);
  var campo=vila.getClass().getDeclaredField("ferreiro");campo.setAccessible(true);var fer=campo.get(vila);
  var pulso=fer.getClass().getDeclaredField("pulso");pulso.setAccessible(true);
  for(int i=0;i<55 && pulso.getInt(fer)!=16;i++)vila.tick();
  render("oficina-alta",vila::render);
  var car=new Carroca(3252,248);vila.getObjetosConstrucao().add(car);pos(3387,300);car.retomarPuxadaDepoisViagem(p);p.right=true;
  for(int altura:new int[]{140,300}){
   for(int i=0;i<1800 && p.getX()<(altura==140?4002:5402);i++)vila.tick();
   System.out.println(p.getHitbox()+" "+car.getHitbox());
   assert Math.abs(car.getHitbox().getMaxY()-altura)<=2 && Math.abs(p.getHitbox().getMaxY()-altura)<=2;
  }
  car.soltar();vila.getObjetosConstrucao().remove(car);p.right=false;
  pos(1566,300);vila.tick();assert vila.falarComLenhador(p);vila.tick();assert dialogo.conversaLocal();
  for(int j=0;j<8 && dialogo.falando();j++){assert vila.falarComLenhador(p);vila.tick();}
  assert m.estaComLojaVovoAberta();m.receberTeclaLojaVovo(75);
  pos(1846,300);vila.tick();render("vila-verde",vila::render);
  assert vila.interagirPorta(p);transicao();
  var loja=sm.getCurrentScene();assert loja!=vila;
  pos(CasaInterior.LARGURA/2,384);loja.tick();render("ferro",loja::render);
  assert !sm.abrirLojaDaVovo(m);
  assert !m.estaComLojaVovoAberta();
  sm.trocarCenaAgora(SceneType.VILAREJO);
  pos(446,300);vila.tick();assert vila.temPortaEmContato(p);
  assert vila.interagirPorta(p);transicao();
  var casa=sm.getCurrentScene();assert casa!=loja && casa instanceof CasaInterior;
  pos(350,384);casa.tick();render("casa-oficina",casa::render);
  pos(91,384);casa.tick();assert casa.interagirPorta(p);transicao();assert sm.getCurrentScene()==vila;
  var xp=inv.getExperiencia().getTotal();

  var menu=new MenuLojaVovo(m,true);
  var mochila=inv.getCursor().getMochila();
  mochila.setItem(0,new ItemStack(TipoItem.GARRAFA_VIDRO,20));
  menu.receberTecla(65);menu.receberTecla(85);menu.soltarVenda();
  assert mochila.getItem(0).getQuantidade()==19 && inv.getEconomia().saldo()==2;
  menu.atualizarEntrega(System.nanoTime()+900000000L);
  assert mochila.getItem(0).getQuantidade()==19;
  menu.receberTecla(85);
  long t=System.nanoTime();
  menu.atualizarEntrega(t+300000000L);assert mochila.getItem(0).getQuantidade()==18;
  menu.atualizarEntrega(t+370000000L);assert mochila.getItem(0).getQuantidade()==17;
  menu.atualizarEntrega(t+670000000L);assert mochila.getItem(0).getQuantidade()==16;
  menu.soltarVenda();
  for(int i=0;i<16;i++){menu.receberTecla(85);menu.soltarVenda();}
  assert mochila.getItem(0)==null && inv.getEconomia().saldo()==40;
  menu.atualizarEntrega(System.nanoTime()+3000000000L);
  for(int i=1;i<4;i++){
   b.setItem(i,new ItemStack(JornadaLenhador.LIXO.get(i),20));
   var r=MenuLojaVovo.slotHotbar(i);menu.apontar(r.x+45,r.y+17);
   menu.receberTecla(85);
   for(int j=0;j<200;j++)menu.atualizarEntrega(System.nanoTime()+j*20000000L);
   assert b.getItem(i)==null && dialogo.entregue(i)==20;
  }
  assert inv.getEconomia().saldo()==120;
  render("loja-u",menu::render);
  menu.receberTecla(9);menu.receberTecla(74);assert sm.temAluguel() && inv.getEconomia().saldo()==90;
  Thread.sleep(650);
  mochila.setItem(0,new ItemStack(TipoItem.GARRAFA_VIDRO,1));
  menu.receberTecla(65);menu.receberTecla(85);
  Thread.sleep(193);render("moedas-u",menu::render);
  Thread.sleep(500);render("saldo-final",menu::render);
  inv.getEconomia().creditar(1000);
  var vovo=new MenuLojaVovo(m);
  vovo.receberTecla(74); assert inv.getEconomia().saldo()<1092;
  Thread.sleep(245);render("saldo-compra",vovo::render);
  assert m.abrirFerroVelho();
  var teclado=new input.Keyboard(p,m);
  mochila.setItem(0,new ItemStack(TipoItem.LATINHA,10));
  m.receberTeclaLojaVovo(65);
  teclado.comandoControle(85,true);teclado.comandoControle(85,false);
  Thread.sleep(410);m.atualizarFabricacao();
  assert mochila.getItem(0).getQuantidade()==9 : mochila.getItem(0).getQuantidade();
  teclado.comandoControle(85,true);Thread.sleep(410);m.atualizarFabricacao();
  assert mochila.getItem(0).getQuantidade()==7;
  m.receberTeclaLojaVovo(75);Thread.sleep(410);m.atualizarFabricacao();
  assert mochila.getItem(0).getQuantidade()==7;
  teclado.comandoControle(85,false);
  sm.trocarCenaAgora(SceneType.VILAREJO);
  pos(2400,300);vila.tick();
  assert sm.abrirLojaDaVovo(m);
  for(var tipo:TipoItem.FRUTAS){
    int saldo=inv.getEconomia().saldo();
    m.receberTeclaLojaVovo(74);
    assert saldo-inv.getEconomia().saldo()==tipo.cura();
    m.receberTeclaLojaVovo(83);
  }
  m.receberTeclaLojaVovo(75);
  int comidas=0;
  for(int i=1;i<10;i++){
    if(b.getItem(i)==null || b.getItem(i).getTipo().cura()==0)continue;
    comidas++;int cura=b.getItem(i).getTipo().cura();
    p.setVida(20);b.setIndice(i);teclado.comandoControle(85,true);teclado.comandoControle(85,false);assert b.getItem(i)!=null;
    p.setVida(2);b.setIndice(i);
    teclado.comandoControle(85,true);teclado.comandoControle(85,false);
    assert p.getVida()==2+cura : p.getVida();
  }
  assert comidas==4 : comidas;
  var cart=new Carroca(965,248);
  for(int j=0;j<6;j++)cart.guardarTronco(objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(0,0));
  vila.getObjetosConstrucao().add(cart);pos(1100,300);cart.retomarPuxadaDepoisViagem(p);
  p.left=true;for(int i=0;i<26;i++)vila.tick();
  render("esquerda-andando",vila::render);
  p.left=false;for(int i=0;i<10;i++)vila.tick();
  render("esquerda-parado",vila::render);
  p.right=true;for(int i=0;i<26;i++)vila.tick();
  render("direita-andando",vila::render);
  p.right=false;for(int i=0;i<10;i++)vila.tick();render("direita-parado",vila::render);
  System.out.println("OK venda");System.exit(0);
 }
}