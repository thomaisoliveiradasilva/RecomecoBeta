import java.awt.*;
import java.awt.event.KeyEvent;
import java.lang.reflect.Method;
import entidades.Player;
import inventario.*;
import items.*;
import main.Game;
import objetos.*;
import veiculos.Carroca;
import world.*;

public class PrioridadeCarrocaCheck extends MenusPrioridadeCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Game.inventoryMenu=new InventoryMenu();Game.inventoryMenuAtivo=Game.inventoryMenu;
        Game.player=jogador();Game.sceneManager=new SceneManager(Game.player,Game.inventoryMenu.getHotbar());Game.menuInicial.fechar();
        Method pegada=SceneRecursos.class.getDeclaredMethod("verificarPegada");pegada.setAccessible(true);
        try {
            for(boolean coletavel:new boolean[]{false,true}) {
                Player p=jogador();p.setHotbar(Game.inventoryMenu.getHotbar());Game.player=p;
                Cena cena=new Cena(p,Game.inventoryMenu.getHotbar());cenaAtual(cena);
                Carroca c=new Carroca(200,200);cena.objetos.add(c);
                Rectangle cabo=c.getAreaDoCabo(), corpo=p.getHitbox();
                p.setX(p.getX()+cabo.x-corpo.x);p.setY(p.getY()+cabo.y-corpo.y);
                PecaMadeira madeira=new PecaMadeira(p.getX(),p.getY(),TipoItem.TABUA);cena.objetos.add(madeira);
                if(coletavel)cena.coletor().adicionar(new ItemColetavel(p.getX(),p.getY(),new ItemStack(TipoItem.PEDRA,1)));
                check(c.podeIniciarPuxada(p),"Jogador fora do puxador");
                check(cena.encontrarCargaOmbroAoAlcance(p)!=null,"Teste sem madeira alcançável");
                input.Keyboard teclado=new input.Keyboard(p,Game.inventoryMenu);Canvas origem=new Canvas();
                teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_J,'j'));
                check(!Game.inventoryMenu.estaAberto(),"Abriu menu antes de puxar");
                pegada.invoke(cena);
                check(p.estaPuxandoCarroca() && !p.pegando && !p.transportaObjeto(madeira),"Material ganhou prioridade sobre puxador");
                teclado.keyReleased(new KeyEvent(origem,KeyEvent.KEY_RELEASED,2,0,KeyEvent.VK_J,'j'));pegada.invoke(cena);
                teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,3,0,KeyEvent.VK_J,'j'));pegada.invoke(cena);
                check(!p.estaPuxandoCarroca() && !p.pegando,"Não soltou carroça com prioridade");
                teclado.keyReleased(new KeyEvent(origem,KeyEvent.KEY_RELEASED,4,0,KeyEvent.VK_J,'j'));pegada.invoke(cena);
                p.setX(500);madeira.setX(500);madeira.setY(p.getY());
                teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,5,0,KeyEvent.VK_J,'j'));pegada.invoke(cena);
                check(p.pegando && !p.estaPuxandoCarroca(),"Fora do puxador não pegou madeira");
                teclado.keyReleased(new KeyEvent(origem,KeyEvent.KEY_RELEASED,6,0,KeyEvent.VK_J,'j'));
            }
            System.out.println("PASS: "+verificacoes+" verificações de prioridade do puxador, soltura e materiais");
        } finally {audios.Audio.fechar();}
    }
}
