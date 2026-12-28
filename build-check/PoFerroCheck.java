import items.TipoItem;
class PoFerroCheck {
 public static void main(String[] args) {
  var folha = new graficos.Spritsheet("/res/items/todos os pos..png").getSprite(32,160,32,16);
  for (var tipo : new TipoItem[]{TipoItem.PO_DE_FERRO, TipoItem.PO_DE_FERRO_PURO})
   for(var sprite : new java.awt.image.BufferedImage[]{tipo.getSprite(),tipo.getSpriteColetavel()}) {
    if(sprite.getWidth()!=32 || sprite.getHeight()!=16) throw new AssertionError(tipo);
    for(int x=0;x<32;x++) for(int y=0;y<16;y++)
     if(sprite.getRGB(x,y)!=folha.getRGB(x,y)) throw new AssertionError(tipo);
   }
  System.out.println("OK");
 }
}
