import world.*;import main.Game;import entidades.Player;import inventario.Hotbar;import graficos.Spritsheet;import java.awt.image.BufferedImage;
class Camera2DCheck {
 public static void main(String[] args){
 Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");Player p=new Player(10,225,16,32,null);Hotbar h=new Hotbar();
 Scene[] cenas={new Pier(p,h),new PraiaPequena(p,h),new PraiaCoqueiral(p,h),new PontaDePedra(p,h),new ForestBambu(p,h)};
 for(Scene cena:cenas){
  for(int x:new int[]{10,650,cena.getLarguraCenario()-32}){
   p.setX(x);var img=new BufferedImage(600,340,BufferedImage.TYPE_INT_ARGB);var g=img.createGraphics();var antes=g.getTransform();cena.render(g);
   int esperado=Math.max(0,Math.min(x+16-300,cena.getLarguraCenario()-600));
   if(cena.getCameraX()!=esperado)throw new AssertionError("Camera "+cena.getClass());
   if(!antes.equals(g.getTransform()))throw new AssertionError("Interface deslocada");
   if(cena.getCentroPlayerNaTela(p).x!=x+16-esperado)throw new AssertionError("Seletor deslocado");
   g.dispose();
  }
  System.out.println(cena.getClass().getSimpleName()+": limite="+cena.getLarguraCenario()+" OK");
 }
 }
}
