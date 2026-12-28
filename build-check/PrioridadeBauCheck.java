package world;
import java.awt.Canvas;
import java.awt.event.KeyEvent;
import construcao.Triturador;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;

public class PrioridadeBauCheck {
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
        var triturador = new Triturador(280, piso - 64, false);
        cena.adicionarTriturador(triturador);
        var coletor = new ColetorItens();
        for (var material : Triturador.materiais(false))
            coletor.adicionar(new ItemColetavel(280, piso - 40, new ItemStack(material.tipo(), material.quantidade())));
        triturador.receberMateriais(coletor);
        for (int i = 0; i < 5; i++) triturador.receberGolpe(new ItemStack(TipoItem.MARRETA, 1));
        barra.selecionar(0);
        jogador.direcaoAtual = jogador.direita;
        int x = 250;
        for (; x <= 300; x++) {
            jogador.setX(x);
            if (cena.encontrarTrituradorAoAlcance(jogador) != null) break;
        }
        if (x > 300) throw new AssertionError("Colisão de pegada não encontrada");
        var pilha = new ItemStack(TipoItem.PEDRA, 1);
        for (int d = 0; d < 150; d++) {
            jogador.setX(280 - 32 - d);
            jogador.direcaoAtual = jogador.direita;
            boolean direita = cena.destinoItemNoTriturador(jogador, pilha) != null;
            jogador.setX(280 + triturador.getWidth() + d);
            jogador.direcaoAtual = jogador.esquerda;
            if (direita != (cena.destinoItemNoTriturador(jogador, pilha) != null)) throw new AssertionError("Alcance " + d);
        }
        jogador.setX(x);
        jogador.direcaoAtual = jogador.direita;
        var bau = construcao.Bau.criarProntoParaTeste(x, piso - 12);
        cena.adicionarBau(bau);
        if (!bau.getHitbox().intersects(jogador.getHitbox())) throw new AssertionError("Sem contato");
        var teclado = new input.Keyboard(jogador, menu);
        j(teclado);
        for (int i = 0; i < 60; i++) cena.tick();
        if (!jogador.segurando || !jogador.transportaObjeto(triturador)
                || triturador.naEntrada(triturador.getHitbox())) throw new AssertionError("Falha ao pegar ou máquina ativa nas mãos");
        jogador.setRight(true);
        for (int i = 0; i < 8; i++) {
            cena.tick();
            double folga = jogador.getHitbox().getMaxY() - triturador.getHitbox().getMaxY();
            if (folga < 6 || folga > 9) throw new AssertionError("Altura incorreta: " + folga);
        }
        jogador.setRight(false);
        if (triturador.getX() <= 280) throw new AssertionError("O triturador não acompanhou o jogador");
        j(teclado);
        for (int i = 0; i < 90; i++) cena.tick();
        if (jogador.transportaObjeto(triturador) || triturador.getHitbox().getMaxY() != piso
                || !triturador.naEntrada(triturador.getHitbox()))
            throw new AssertionError("A máquina não pousou pronta para funcionar");
        System.out.println("OK: J pega, carrega, solta e reativa o triturador após pousar.");
    }
}
