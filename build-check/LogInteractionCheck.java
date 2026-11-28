import entidades.Player;import graficos.Spritsheet;import inventario.*;import objetos.*;import objetos.arvores.*;import world.*;import main.Game;
class LogInteractionCheck {
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static void j(Player p,SceneRecursos c){p.setAction(true);c.tick();p.setAction(false);for(int i=0;i<30;i++)c.tick();}
 public static void main(String[] args)throws Exception {
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  var p=new Player(200,221,16,32,null);var h=new Hotbar();p.setHotbar(h);var c=new PraiaCoqueiral(p,h);c.objetos.clear();
  for(int i=1;i<=3;i++){var a=LogStackCheck.log(0);a.setX(240);a.setY(253);c.objetos.add(a);j(p,c);check(p.getQuantidadeTroncos()==i,"J nao empilhou tronco "+i);}
  var extra=LogStackCheck.log(0);extra.setX(240);extra.setY(253);c.objetos.add(extra);j(p,c);check(p.getQuantidadeTroncos()==3&&!p.colocando,"Quarto tronco alterou pilha");c.objetos.remove(extra);
  var pedra=new Pedra(260,253,16,16,Game.sprite.getSprite(16,448,16,16));c.objetos.add(pedra);j(p,c);check(p.getQuantidadeTroncos()==3,"Soltou junto da pedra");
  p.setX(600);j(p,c);check(p.getQuantidadeTroncos()==2,"Nao soltou em local livre");
  var f=Player.class.getDeclaredField("frameAndarTronco");f.setAccessible(true);p.right=true;boolean[] vistos=new boolean[7];
  for(int i=0;i<70;i++){c.tick();int frame=f.getInt(p);check(frame>=1&&frame<=6,"Idle durante caminhada");vistos[frame]=true;}
  for(int i=1;i<=6;i++)check(vistos[i],"Frame nao usado "+i);
  p.right=false;c.tick();check(f.getInt(p)==0,"Idle nao voltou ao zero");
  audios.Audio.fechar();System.out.println("PASS: J empilha ate 3, bloqueia quarto e pedra, solta em local livre; caminhada 1..6 e idle 0.");
 }
}
