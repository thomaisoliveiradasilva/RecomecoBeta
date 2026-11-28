import entidades.Player;import graficos.Spritsheet;import inventario.*;import objetos.*;import world.*;import main.Game;
class LogPlacementCheck {
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 static void j(Player p,SceneRecursos c){p.setAction(true);c.tick();p.setAction(false);for(int t=0;t<30;t++)c.tick();}
 public static void main(String[] args){
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  for(boolean left:new boolean[]{false,true}){
   var p=new Player(400,221,16,32,null);var h=new Hotbar();p.setHotbar(h);var c=new PraiaCoqueiral(p,h);c.objetos.clear();
   var a=LogStackCheck.log(0);c.objetos.add(a);p.iniciarPegarTronco(a);for(int t=0;t<30;t++)c.tick();
   p.direcaoAtual=left?p.esquerda:p.direita;
   var pedra=new Pedra(left?398:400,253,16,16,Game.sprite.getSprite(16,448,16,16));c.objetos.add(pedra);
   check(p.getAreaInteracaoTroncos().intersects(pedra.getHitbox()),"Preparacao: objeto proximo");
   check(!p.getDestinoTronco().intersects(pedra.getHitbox()),"Preparacao: destino livre");
   j(p,c);check(p.getQuantidadeTroncos()==0&&!p.segurando,"Nao soltou perto de objeto fora do destino");
   check(a.getHitbox().getMaxY()==285,"Tronco nao pousou");
   p.iniciarPegarTronco(a);for(int t=0;t<30;t++)c.tick();pedra.setX(p.getDestinoTronco().x);
   j(p,c);check(p.getQuantidadeTroncos()==0 && !p.segurando,"Pedra bloqueou colocacao");
  }
  audios.Audio.fechar();System.out.println("PASS: J coloca tronco nos dois sentidos com objeto proximo e permite colocar mesmo perto de pedra.");
 }
}
