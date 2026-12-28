package inventario;
import main.Game;
import items.*;
import save.DadosSave;
import objetos.arvores.ArvoreQuadrada;
public class RefinoCheck {
 public static void main(String[] args){
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var m=Game.inventoryMenuAtivo=Game.inventoryMenu=new InventoryMenu();
  var b=m.getHotbar(); p.setHotbar(b);
  var j=m.getInventory().jornada();
  assert j.atual()==Missao.LIMPEZA && !j.premioPendente();
  var d=new DadosSave();d.inteiro("lenhador.etapa",1);d.logico("lenhador.apresentado",true);
  for(int i=0;i<4;i++)d.inteiro("lenhador.entregue."+i,0);j.carregar(d);assert j.aulaDisponivel();
  j.depositouTronco();j.depositouTronco();assert !j.premioPendente();
  j.depositouTronco();assert j.premio().getTipo()==TipoItem.SERROTE;
  j.recolherPremio();assert j.atual()==Missao.FOGO && j.atual().meta==100;
  var save=new DadosSave();j.salvar(save);j.carregar(save);assert j.atual()==Missao.FOGO;
  var t=ArvoreQuadrada.criarTroncoCarregavel(150,300);
  var serrote=Missao.TRONCOS.recompensa();
  for(int i=0;i<100;i++){t.receberGolpe(serrote);t.tick();}
  assert t.getMadeirasExtraidas()==10;
  var c=new ColetorItens();
  c.adicionar(new ItemColetavel(p.getX(),p.getY(),TipoItem.MADEIRA_FINA));
  c.adicionar(new ItemColetavel(p.getX(),p.getY(),TipoItem.MADEIRA));
  for(int i=0;i<30;i++)c.tick(p,b);
  assert !c.temItemSolto(TipoItem.MADEIRA_FINA) && c.temItemSolto(TipoItem.MADEIRA);
  j.fechar();j.conversar();j.avancarFala();j.avancarFala();
  assert j.temPedido();
  j.fechar();
  b.receberPilhaColetada(new ItemStack(TipoItem.LENHA,5));
  j.conversar();j.avancarFala();j.avancarFala();
  var menu=j.menu();assert menu!=null;
  menu.tecla(74);menu.tick();assert j.entregue(0)==0;
  menu.tecla(10);menu.tick();assert j.entregue(0)==0;
  menu.tecla(74);menu.tick();assert j.entregue(0)==5;
  System.out.println("OK");System.exit(0);
 }
}
