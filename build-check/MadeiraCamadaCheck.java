package world;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import construcao.Triturador;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;

public class MadeiraCamadaCheck {
    static void j(input.Keyboard teclado) {
        var canvas = new Canvas();
        teclado.keyPressed(new KeyEvent(canvas, KeyEvent.KEY_PRESSED, 1, 0, KeyEvent.VK_J, 'j'));
        teclado.keyReleased(new KeyEvent(canvas, KeyEvent.KEY_RELEASED, 2, 0, KeyEvent.VK_J, 'j'));
    }
    public static void main(String[] args) throws Exception {
        Game.menuInicial.fechar();
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(180, 110, 16, 32, null);
        Game.player = jogador;
        var menu = new InventoryMenu();
        var barra = menu.getHotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var cena = new CasaInterior(jogador, barra, null);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        atual.set(Game.sceneManager, cena);
        int piso = CasaInterior.PISO_Y;
        jogador.setY(piso - (int)(jogador.getHitbox().getMaxY() - jogador.getY()));
        var madeira=new objetos.PecaMadeira(170,piso-40,TipoItem.COLUNA);
        cena.getObjetosConstrucao().add(madeira);
        cena.coletorItens.adicionar(new ItemColetavel(180,piso-32,TipoItem.MADEIRA));
        var img=new java.awt.image.BufferedImage(640,480,2);
        var g=img.createGraphics();
        cena.renderizarObjetos(g);
        var ref=new java.awt.image.BufferedImage(640,480,2);
        jogador.render(ref.createGraphics());
        int n=0;
        for(int x=180;x<212;x++)for(int y=piso-64;y<piso;y++)
            if((ref.getRGB(x,y)>>>24)==255 && img.getRGB(x,y)!=0)n++;
        if(n==0)throw new AssertionError("Sem sobreposicao");
        jogador.render(g);
        cena.renderizarItensNoChao(g);
        for(int x=180;x<212;x++)for(int y=piso-64;y<piso;y++)
            if((ref.getRGB(x,y)>>>24)==255 && img.getRGB(x,y)!=ref.getRGB(x,y))throw new AssertionError("Jogador encoberto");
        System.out.println("OK jogador na frente: "+n);
    }
}