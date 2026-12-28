import construcao.Triturador;
import entidades.Player;
import inventario.*;
import items.*;
import main.Game;
import world.*;
import java.awt.image.BufferedImage;
import java.util.List;
public class TrituradorTeclaCheck {
    public static void main(String[] args) throws Exception {
        Game.menuInicial.fechar();
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(320, 240, 32, 48, new BufferedImage(32, 48, 2));
        Game.player = jogador;
        InventoryMenu menu = new InventoryMenu(); Hotbar barra = menu.getHotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        for (boolean direita : new boolean[]{true, false}) {
            CasaInterior cena = new CasaInterior(jogador, barra, null);
            atual.set(Game.sceneManager, cena);
            jogador.direcaoAtual = direita ? jogador.direita : jogador.esquerda;
            int pes = (int) jogador.getHitbox().getMaxY();
            int largura = new ItemColetavel(0, 0, TipoItem.PEDRA).getWidth();
            int descarte = direita ? jogador.getX() + 40 : jogador.getX() - largura + 8;
            int x = direita ? descarte + largura + 8 : descarte - 64 - 8;
            var triturador = new Triturador(x, pes - 64, false);
            cena.adicionarTriturador(triturador);
            var coletor = new ColetorItens();
            for (var material : Triturador.materiais(false))
                coletor.adicionar(new ItemColetavel(x, pes - 30, new ItemStack(material.tipo(), material.quantidade())));
            triturador.receberMateriais(coletor);
            for (int i = 0; i < 5; i++) triturador.receberGolpe(new ItemStack(TipoItem.MARRETA, 1));
            if (!triturador.estaPronta()) throw new AssertionError("Triturador incompleto");
            var pedra = new objetos.Pedra(descarte, pes - 48, largura, 16, new BufferedImage(largura, 16, 2));
            jogador.objetoSegurando = pedra;
            jogador.segurando = true;
            jogador.iniciarAnimacaoColocar();
            if (!triturador.naEntrada(pedra.getHitbox()) || jogador.objetoSegurando != null)
                throw new AssertionError("Pedra carregada fora do funil");
            jogador.colocando = false;
            barra.setItem(1, new ItemStack(TipoItem.PEDRA, 2));
            barra.selecionar(1);
            var teclado = new input.Keyboard(jogador, menu);
            var canvas = new java.awt.Canvas();
            int j = java.awt.event.KeyEvent.VK_J;
            teclado.keyPressed(new java.awt.event.KeyEvent(canvas, 401, 1, 0, j, 'j'));
            teclado.keyReleased(new java.awt.event.KeyEvent(canvas, 402, 2, 0, j, 'j'));
            var campo = Scene.class.getDeclaredField("coletorItens");
            campo.setAccessible(true);
            coletor = (ColetorItens) campo.get(cena);
            var atualizar = Scene.class.getDeclaredMethod("atualizarTrituradores");
            atualizar.setAccessible(true);
            for (int i = 0; i < 150; i++) {
                coletor.tick(jogador, barra, List.of(new plataformas.Plataforma(0, pes, 800, 1)));
                atualizar.invoke(cena);
                if (coletor.temItemSolto(TipoItem.PO_DE_PEDRA)) {
                    if (coletor.temItemSolto(TipoItem.PEDRA)
                            || barra.getItem(1).getQuantidade() != 1)
                        throw new AssertionError("Produto ou quantidade incorreta");
                    break;
                }
                if (i == 149) throw new AssertionError("Pedra não triturada, direita=" + direita);
            }
        }
        System.out.println("OK: descarte da barra para o funil dos dois lados, com conversão em pó de pedra.");
    }
}




