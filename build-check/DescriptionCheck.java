import inventario.*;import items.TipoItem;import java.lang.reflect.*;import java.awt.image.*;import javax.imageio.ImageIO;import java.io.File;
class DescriptionCheck {
 public static void main(String[] args)throws Exception{
  InventoryMenu menu=new InventoryMenu();Field f=InventoryMenu.class.getDeclaredField("inventory");f.setAccessible(true);Inventory inv=(Inventory)f.get(menu);
  menu.alternar();inv.getCursor().direita();
  for(TipoItem tipo:TipoItem.values()){
   inv.getCursor().getMochila().setItem(0,new ItemStack(tipo,1));
   var img=new BufferedImage(600,340,BufferedImage.TYPE_INT_ARGB);var g=img.createGraphics();menu.render(g);g.dispose();
   if(!inv.getDescricao().getDescricao().equals(tipo.getDescricao())||tipo.getDescricao().isBlank())throw new AssertionError(tipo);
   if(tipo==TipoItem.MACHADO)ImageIO.write(img,"png",new File("build-check/item-description-preview.png"));
  }
  inv.getCursor().getMochila().setItem(0,null);var img=new BufferedImage(600,340,2);var g=img.createGraphics();menu.render(g);g.dispose();
  if(!inv.getDescricao().getDescricao().isEmpty())throw new AssertionError("Slot vazio manteve descricao");
  System.out.println("PASS: descricoes dos sete itens e limpeza em slot vazio.");
 }
}
