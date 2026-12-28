package inventario;
public class MochilaCheck {
 public static void main(String[] args) {
  main.Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var menu=new InventoryMenu();
  var inv=menu.getInventory();
  var cursor=inv.getCursor();
  for(var aba: InventoryCategory.values()) {
   menu.alternarMochila();
   cursor.voltarParaCategorias(aba);
   inv.confirmarCategoria();
   menu.alternar();
   menu.alternarMochila();
   assert menu.estaAberto() && inv.getCategoriaAtual()==InventoryCategory.MOCHILA : aba;
   assert cursor.getArea()==InventoryArea.MOCHILA && cursor.getMochila().getIndice()==0;
   menu.alternarMochila();
  }
  System.out.println("OK mochila");
 }
}
