package world;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import construcao.Triturador;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;

public class SoltarBauCheck {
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
        var bau=construcao.Bau.criarProntoParaTeste(195,piso-construcao.Bau.ALTURA);
        cena.adicionarBau(bau);
        jogador.direcaoAtual=jogador.direita;
        var teclado=new input.Keyboard(jogador,menu);
        var pedra=new objetos.Pedra(195,piso-32,objetos.Pedra.Veio.COMUM);
        cena.getObjetosConstrucao().add(pedra);
        barra.selecionar(0);
        if (!jogador.iniciarPegarObjetoSolto(pedra)) throw new AssertionError("pegar");
        for(int i=0;i<60;i++) cena.tick();
        j(teclado);
        for(int i=0;i<70;i++) cena.tick();
        if(jogador.transportaObjeto(pedra)||!pedra.getHitbox().intersects(bau.getHitbox())) throw new AssertionError("soltar");
        var img=new java.awt.image.BufferedImage(800,600,2);
        var g=img.createGraphics();
        cena.renderizarObjetos(g);
        cena.renderizarItensNoChao(g);
        var ref=new java.awt.image.BufferedImage(800,600,2);
        pedra.render(ref.createGraphics());
        int total=0;
        for(int x=195;x<241;x++) for(int y=piso-32;y<piso;y++) if((ref.getRGB(x,y)>>>24)==255){
            if(img.getRGB(x,y)!=ref.getRGB(x,y)) throw new AssertionError("pedra oculta");
            total++;
        }
        if(total==0) throw new AssertionError("vazio");
        System.out.println("OK pedra: "+total);
        cena.getObjetosConstrucao().remove(pedra);
        barra.setItem(1,new ItemStack(TipoItem.PEDRA,2));
        barra.selecionar(1);
        j(teclado);
        for(int i=0;i<60;i++) cena.tick();
        if(barra.getItem(1).getQuantidade()!=1) throw new AssertionError("descarte");
        System.out.println("OK descarte");
    }
}