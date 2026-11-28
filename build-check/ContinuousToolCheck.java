import entidades.Player;import graficos.Spritsheet;import main.Game;import inventario.*;import items.TipoItem;
class ContinuousToolCheck {
 public static void main(String[] a){
  Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");Player p=new Player(80,80,16,32,null);Hotbar h=new Hotbar();p.setHotbar(h);
  for(TipoItem tipo:new TipoItem[]{TipoItem.MACHADO,TipoItem.PICARRETA,TipoItem.MARRETA,TipoItem.ENXADA}){
   h.setItem(0,new ItemStack(tipo,1));p.iniciarUsoFerramenta();
   for(int t=0;t<19;t++)p.tick();if(!p.estaUsandoFerramenta())throw new AssertionError("Golpe curto");
   p.tick();if(p.estaUsandoFerramenta())throw new AssertionError("Duracao errada");
   p.iniciarUsoFerramenta();p.setUsoFerramentaContinuo(true);
   for(int t=0;t<100;t++){p.tick();if(!p.estaUsandoFerramenta())throw new AssertionError("Repeticao interrompida");}
   p.setUsoFerramentaContinuo(false);for(int t=0;t<20;t++)p.tick();
   if(p.estaUsandoFerramenta())throw new AssertionError("Nao parou ao soltar");
   for(int t=0;t<40;t++)p.tick();if(p.estaUsandoFerramenta())throw new AssertionError("Reinicio indevido");
  }
  System.out.println("PASS: quatro ferramentas, golpes de 20 ticks, repeticao continua e parada ao soltar.");
 }
}
