import main.Game;import graficos.Spritsheet;import entidades.Player;import inventario.*;import items.TipoItem;import objetos.*;import world.*;import java.awt.image.*;import javax.imageio.ImageIO;import java.io.File;
class ToolDestructionCheck {
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);}
 static Objeto target(boolean caixa){return caixa?new Caixa(132,263,16,16,Game.sprite.getSprite(16,416,16,16)):new Pedra(132,263,16,16,Game.sprite.getSprite(16,448,16,16));}
 public static void main(String[] args)throws Exception{
 Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
 for(TipoItem tipo:new TipoItem[]{TipoItem.MACHADO,TipoItem.PICARRETA,TipoItem.MARRETA}){
  boolean caixa=tipo==TipoItem.MACHADO;int golpes=tipo==TipoItem.MARRETA?3:5;
  Player p=new Player(100,231,16,32,null);Hotbar h=new Hotbar();p.setHotbar(h);h.setItem(0,new ItemStack(tipo,1));ForestBambu cena=new ForestBambu(p,h);cena.objetos.clear();Objeto alvo=target(caixa);cena.objetos.add(alvo);
  for(int golpe=1;golpe<=golpes;golpe++){
   p.iniciarUsoFerramenta();for(int i=0;i<20;i++)cena.tick();
   check(alvo.estaQuebrando()==(golpe==golpes),"Contagem incorreta: "+tipo+" "+golpe);
   check(alvo.getResistencia()==Math.max(0,15-golpe*(tipo==TipoItem.MARRETA?5:3)),"Dano repetido por frame");
  }
  for(int i=0;i<30;i++)cena.tick();check(cena.objetos.isEmpty(),"Objeto nao removido");
 }
 Objeto pedra=target(false);check(!pedra.receberGolpe(new ItemStack(TipoItem.MACHADO,1)),"Machado quebrou pedra");
 Objeto caixa=target(true);check(!caixa.receberGolpe(new ItemStack(TipoItem.PICARRETA,1)),"Picareta quebrou caixa");
 pedra.configurarDestruicao(Objeto.Material.MINERIO_DURO,15,2,64,432);
 var marreta=new ItemStack(TipoItem.MARRETA,1);check(!pedra.receberGolpe(marreta),"Nivel minimo ignorado");marreta.setNivelFerramenta(2);check(pedra.receberGolpe(marreta)&&pedra.getResistencia()==5,"Nivel sem efeito");
 Player atacante=new Player(100,231,16,32,null);Hotbar barra=new Hotbar();atacante.setHotbar(barra);barra.setItem(0,new ItemStack(TipoItem.PICARRETA,1));ForestBambu teste=new ForestBambu(atacante,barra);teste.objetos.clear();
 Objeto atras=target(false);atras.setX(50);Objeto longe=target(false);longe.setX(400);teste.objetos.add(atras);teste.objetos.add(longe);
 atacante.iniciarUsoFerramenta();for(int i=0;i<20;i++)teste.tick();check(atras.getResistencia()==15&&longe.getResistencia()==15,"Acertou fora do alcance ou atras");
 atras.setX(60);atacante.direcaoAtual=atacante.esquerda;atacante.iniciarUsoFerramenta();for(int i=0;i<20;i++)teste.tick();check(atras.getResistencia()==12,"Golpe para esquerda falhou");
 atacante.objetoSegurando=atras;atacante.segurando=true;atacante.iniciarUsoFerramenta();check(!atacante.estaUsandoFerramenta(),"Atacou carregando objeto");
 var out=new BufferedImage(576,160,BufferedImage.TYPE_INT_RGB);var g=out.createGraphics();g.setColor(new java.awt.Color(70,80,65));g.fillRect(0,0,576,160);
 for(int row=0;row<2;row++){
  Objeto obj=target(row==0);var item=new ItemStack(row==0?TipoItem.MACHADO:TipoItem.PICARRETA,1);for(int i=0;i<5;i++)obj.receberGolpe(item);
  for(int f=0;f<6;f++){var cell=g.create();cell.translate(f*96-99,row*80-231);obj.render(cell);cell.dispose();for(int t=0;t<5;t++)obj.tick();}
  check(obj.estaDestruido(),"Animacao nao termina");
 }
 g.dispose();ImageIO.write(out,"png",new File("build-check/destruction-preview.png"));
 System.out.println("PASS: 5 golpes machado/caixa e picareta/pedra, 3 marreta/pedra, dano unico, nivel minimo, ferramenta correta e remocao apos animacao.");
 }
}

