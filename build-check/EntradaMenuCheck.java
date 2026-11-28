import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.ImageIO;
import graficos.EntradaMenu;
import inventario.*;
import main.Game;
import world.SceneManager;

public class EntradaMenuCheck {
    static int checks;
    static void check(boolean ok,String msg){checks++;if(!ok)throw new AssertionError(msg);}
    static Field field(Class<?> c,String nome)throws Exception{Field f=c.getDeclaredField(nome);f.setAccessible(true);return f;}
    static BufferedImage render(InventoryMenu menu){
        BufferedImage b=new BufferedImage(640,360,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=b.createGraphics();menu.render(g);g.dispose();return b;
    }
    public static void main(String[] args)throws Exception {
        AtomicLong relogio=new AtomicLong();EntradaMenu entrada=new EntradaMenu(relogio::get);
        check(entrada.atualizar("inventario")==24,"Entrada nao comeca deslocada");
        int anterior=24;
        for(int ms=0;ms<=300;ms++){
            relogio.set(ms*1_000_000L);int atual=entrada.atualizar("inventario");
            check(atual>=0&&atual<=anterior,"Movimento recuou ou ultrapassou centro");anterior=atual;
        }
        check(anterior==0,"Nao centralizou");
        check(entrada.atualizar("fornalha")==24,"Troca de painel nao anima");
        entrada.reiniciar();check(entrada.atualizar("fornalha")==24,"Reabrir nao reinicia");
        BufferedImage teste=new BufferedImage(100,60,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=teste.createGraphics();var transformacao=g.getTransform();
        entrada.desenhar(g,"fornalha",d->{d.setColor(Color.RED);d.fillRect(10,10,5,5);});
        check(teste.getRGB(34,10)==Color.RED.getRGB(),"Desenho nao acompanha entrada");
        check(transformacao.equals(g.getTransform()),"Transformacao vazou para outra camada");g.dispose();

        Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Game.inventoryMenu=new InventoryMenu();Game.inventoryMenuAtivo=Game.inventoryMenu;
        Game.player=new entidades.Player(300,200,16,32,null);
        Game.sceneManager=new SceneManager(Game.player,Game.inventoryMenu.getHotbar());
        Game.menuInicial.fechar();
        try {
            InventoryMenu menu=Game.inventoryMenu;
            AtomicLong tempo=new AtomicLong();EntradaMenu efeito=new EntradaMenu(tempo::get);
            field(InventoryMenu.class,"entradaMenu").set(menu,efeito);
            menu.alternar();BufferedImage inicio=render(menu);
            check(menu.converterMouseMenu(124,50).equals(new Point(100,50)),"Clique deslocado nao corrigido");
            tempo.set(110_000_000L);BufferedImage meio=render(menu);
            check(menu.converterMouseMenu(103,50).equals(new Point(100,50)),"Clique no meio da animacao incorreto");
            tempo.set(220_000_000L);BufferedImage fim=render(menu);
            check(menu.converterMouseMenu(100,50).equals(new Point(100,50)),"Clique final nao centralizado");
            int pixels=0;
            for(int y=0;y<360;y++)for(int x=0;x<616;x++){
                check(fim.getRGB(x,y)==inicio.getRGB(x+24,y),"Entrada deformou arte ou cursor");
                if((fim.getRGB(x,y)>>>24)!=0)pixels++;
            }
            check(pixels>1000,"Menu nao desenhado");
            BufferedImage painel=new BufferedImage(1920,390,BufferedImage.TYPE_INT_RGB);
            Graphics2D p=painel.createGraphics();p.setColor(new Color(65,75,85));p.fillRect(0,0,1920,390);
            p.drawImage(inicio,0,25,null);p.drawImage(meio,640,25,null);p.drawImage(fim,1280,25,null);
            p.setColor(Color.WHITE);p.drawString("ABRINDO",20,20);p.drawString("DESACELERANDO",660,20);p.drawString("CENTRALIZADO",1300,20);p.dispose();
            ImageIO.write(painel,"png",new File("build-check/entrada-menus.png"));
            menu.alternar();render(menu);
            check(menu.converterMouseMenu(100,50).x==100,"Menu fechado alterou clique do mundo");
            menu.alternar();render(menu);check(efeito.getDeslocamentoDesenhado()==24,"Nova abertura nao animou");
            menu.alternar();
            input.Keyboard teclado=new input.Keyboard(Game.player,menu);Canvas origem=new Canvas();
            teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,0,0,KeyEvent.VK_PAUSE,KeyEvent.CHAR_UNDEFINED));
            check(menu.estaAberto(),"Pause nao abriu inventario");
            teclado.keyReleased(new KeyEvent(origem,KeyEvent.KEY_RELEASED,1,0,KeyEvent.VK_PAUSE,KeyEvent.CHAR_UNDEFINED));
            teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,2,0,KeyEvent.VK_PAUSE,KeyEvent.CHAR_UNDEFINED));
            check(!menu.estaAberto(),"Pause nao fechou inventario");
            System.out.println("PASS: entrada suave, pixels preservados, cliques alinhados, reabertura e tecla Pause ("+checks+" verificacoes).");
        } finally {audios.Audio.fechar();}
    }
}
