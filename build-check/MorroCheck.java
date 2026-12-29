package inventario;
import main.Game;
import items.*;
import world.*;
import veiculos.Carroca;
import java.awt.image.BufferedImage;
public class MorroCheck {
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

  for(String nome:new String[]{"CasaInterior","CasaLenhador","CasaFarol","GalpaoInterior"}){
   var tipo=Class.forName("world."+nome);
   var ctor=tipo.getDeclaredConstructor(entidades.Player.class,Hotbar.class,nome.equals("CasaFarol")?Pier.class:Scene.class);
   ctor.setAccessible(true);
   var sala=(Scene)ctor.newInstance(p,b,nome.equals("CasaFarol")?new Pier(p,b):vila);
   if(sala instanceof CasaInterior){
    var camera=CasaInterior.class.getDeclaredField("cameraVertical");camera.setAccessible(true);camera.set(sala,58);
   }
   pos(nome.equals("CasaFarol")?470:350,nome.equals("CasaFarol")?322:384);sala.tick();render(nome,sala::render);
   p.right=true;for(int i=0;i<25;i++)sala.tick();p.right=false;
   assert p.getX()>350 && p.getHitbox().getMaxY()==(nome.equals("CasaFarol")?322:384);
   p.setPuloPressionado(true);for(int i=0;i<8;i++)sala.tick();
   assert p.getHitbox().getMaxY()<(nome.equals("CasaFarol")?322:384);
   p.setPuloPressionado(false);for(int i=0;i<55;i++)sala.tick();
   assert p.getHitbox().getMaxY()==(nome.equals("CasaFarol")?322:384);
  }
  pos(872,300);vila.tick();render("trilha",vila::render);p.setPuloPressionado(true);
  for(int i=0;i<55;i++)vila.tick();
  p.setPuloPressionado(false);System.out.println(p.getHitbox());p.right=true;
  for(int x:new int[]{1080,1280,1500,2020,2670,2900,3150,3340}){
   for(int i=0;i<900 && p.getX()<x;i++)vila.tick();
   System.out.println(p.getHitbox());render("morro"+x,vila::render);
   if(x==1280 || x==2900)assert p.getHitbox().getMaxY()==110;
   if(x==2020)assert p.getHitbox().getMaxY()==-64;
  }
  p.right=false;p.left=true;
  for(int i=0;i<1800 && p.getX()>2040;i++)vila.tick();
  System.out.println(p.getHitbox());assert p.getHitbox().getMaxY()==-64;
  p.left=false;pos(2476,300);vila.tick();render("barraca-livre",vila::render);
  pos(1120,300);vila.tick();render("terra",vila::render);
  System.exit(0);
 }
}