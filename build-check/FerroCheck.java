package inventario;
import main.Game;
import items.*;
import world.*;
import veiculos.Carroca;
import java.awt.image.BufferedImage;
public class FerroCheck {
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
  pos(1566,300);vila.tick();assert vila.falarComLenhador(p);vila.tick();assert dialogo.conversaLocal();dialogo.fechar();vila.tick();m.receberTeclaLojaVovo(75);
  pos(1846,300);vila.tick();render("vila-verde",vila::render);
  assert vila.interagirPorta(p);transicao();
  var loja=sm.getCurrentScene();assert loja!=vila;
  pos(CasaInterior.LARGURA/2,384);loja.tick();render("ferro",loja::render);
  assert !sm.abrirLojaDaVovo(m);
  sm.trocarCenaAgora(SceneType.VILAREJO);
  var xp=inv.getExperiencia().getTotal();
  var menu=new MenuLojaVovo(m,true);
  menu.receberTecla(68);menu.receberTecla(74);assert !sm.temAluguel();
  menu.receberTecla(68);
  for(var tipo:JornadaLenhador.LIXO)b.receberPilhaColetada(new ItemStack(tipo,20));
  render("venda",menu::render);
  for(int i=0;i<4;i++){var r=MenuLojaVovo.slotHotbar(i+1);menu.apontar(r.x+45,r.y+17);menu.receberTecla(85);
    for(int k=1;k<=20;k++)menu.atualizarEntrega(System.nanoTime()+k*400000000L);
    menu.soltarVenda();assert inv.jornada().entregue(i)==20;}
  assert inv.getEconomia().saldo()==120;
  menu.receberTecla(9);render("aluguel",menu::render);menu.receberTecla(74);
  assert sm.temAluguel();assert inv.getEconomia().saldo()==90;
  menu.receberTecla(74);assert !sm.temAluguel();assert inv.getEconomia().saldo()==90;
  menu.receberTecla(74);assert sm.temAluguel();assert inv.getExperiencia().getTotal()==xp;
  var dados=new save.DadosSave();sm.salvarMundo(dados);sm.prepararRestauracaoMundo(dados).run();
  assert sm.temAluguel();
  sm.trocarCenaAgora(SceneType.VILAREJO);
  var c=(Carroca)vila.getObjetosConstrucao().stream().filter(o->o instanceof Carroca).findFirst().get();
  for(int i=0;i<3;i++)assert c.guardarTronco(objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(0,0));
  pos(c.getX()+135,300);c.retomarPuxadaDepoisViagem(p);
  p.left=true;
  for(int i=0;i<18;i++){c.tick();if(i%2==1)render("giro"+i,vila::render);}
  assert c.getAreaDoCabo().getCenterX()<c.getHitbox().getCenterX();assert c.getAreaDoCabo().intersects(p.getHitbox());
  p.left=false;p.right=true;for(int i=0;i<18;i++)c.tick();
  assert c.getAreaDoCabo().getCenterX()>c.getHitbox().getCenterX();
  p.right=false;
  sm.trocarCenaAgora(SceneType.WORLD_MAP);
  assert sm.getWorldMap().temCarrocasViagem();
  sm.trocarCenaAgora(SceneType.FLORESTA_DA_MONTANHA);
  assert sm.getCurrentScene().getObjetosConstrucao().contains(c);
  p.left=true;
  for(int i=0;i<400 && !sm.estaEmTransicao();i++)sm.getCurrentScene().tick();
  assert sm.estaEmTransicao();transicao();
  assert sm.getCurrentScene()==sm.getWorldMap();
  var map=sm.getWorldMap();
  var agua=WorldMap.class.getDeclaredMethod("colideComAgua");agua.setAccessible(true);
  var posicao=WorldMap.class.getDeclaredMethod("centroDosPesNaArte");posicao.setAccessible(true);
  System.out.println(posicao.invoke(map)+" agua="+agua.invoke(map));
  assert !((boolean)agua.invoke(map));
  var j=inv.jornada();var estado=new save.DadosSave();j.salvar(estado);estado.inteiro("lenhador.etapa",1);
  for(int i=0;i<4;i++) estado.inteiro("lenhador.entregue."+i,0);
  j.carregar(estado);
  render("mapa-conifera",map::render);
  var lado=WorldMap.class.getDeclaredField("passagemPeloLeste");lado.setAccessible(true);lado.set(map,true);
  var voltar=WorldMap.class.getDeclaredMethod("prepararRetornoDaFlorestaDaMontanha",boolean.class);voltar.setAccessible(true);
  voltar.invoke(map,false);map.voltarWorldMap();
  System.out.println(posicao.invoke(map)+" agua="+agua.invoke(map));
  assert !((boolean)agua.invoke(map));
  int y=p.getY();p.down=true;for(int i=0;i<12;i++)map.tick();assert p.getY()>y;p.down=false;
  sm.trocarCenaAgora(SceneType.VILAREJO);c.soltar();p.right=false;
  pos(600,300);p.celebrarPremio(TipoItem.MACHADO.getSprite(),"Machado");render("premio-novo",vila::render);
  System.out.println("OK");System.exit(0);
 }
}
