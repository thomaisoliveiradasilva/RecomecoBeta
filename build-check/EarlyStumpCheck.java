import main.Game;import graficos.Spritsheet;import objetos.arvores.*;import inventario.*;import items.*;
class EarlyStumpCheck {
 public static void main(String[] args){
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
  var a=new ArvoreQuadrada(80,61,160,112,null);var m=new ItemStack(TipoItem.MACHADO,1);
  for(int i=0;i<5;i++)a.receberGolpe(m);
  var toco=a.consumirTocoPendente();
  if(toco==null || a.getEstado()!=ArvoreQuadrada.Estado.CAINDO)throw new AssertionError("Toco nao liberado no inicio");
  for(int i=0;i<5;i++)if(!toco.receberGolpe(m))throw new AssertionError("Golpe recusado durante queda");
  if(!toco.estaDestruido())throw new AssertionError("Toco nao destruido");
  for(int i=0;i<110;i++)a.tick();
  if(a.consumirTocoPendente()!=null)throw new AssertionError("Toco recriado no pouso");
  if(a.getEstado()!=ArvoreQuadrada.Estado.NO_CHAO)throw new AssertionError("Queda interrompida");
  audios.Audio.fechar();System.out.println("PASS: toco aceita golpes desde o inicio da queda e nao reaparece no pouso.");
 }
}
