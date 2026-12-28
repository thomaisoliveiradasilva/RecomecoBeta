package world;
import construcao.Triturador;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import save.DadosSave;
import java.util.List;

public class PosTrituradorCheck {
    public static void main(String[] args) throws Exception {
        Game.menuInicial.fechar();
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(320, 220, 16, 32, null);
        Game.player = jogador;
        var menu = new InventoryMenu();
        var barra = menu.getHotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var current = SceneManager.class.getDeclaredField("currentScene");
        current.setAccessible(true);
        var campo = Scene.class.getDeclaredField("coletorItens");
        campo.setAccessible(true);
        var atualizar = Scene.class.getDeclaredMethod("atualizarTrituradores");
        atualizar.setAccessible(true);
        var tabela = new Triturador(0, 0, false);
        var dados = new DadosSave();
        for (TipoItem tipo : TipoItem.values()) {
            var po = tabela.triturar(tipo, 2);
            if (po.getQuantidade() != 2 || tabela.triturar(po.getTipo(), 1).getTipo() != po.getTipo())
                throw new AssertionError("Rendimento ou moagem repetida incorreta: " + tipo);
            dados.item("po", po);
            if (dados.item("po").getTipo() != po.getTipo()) throw new AssertionError("Save: " + tipo);
        }
        TipoItem[][] pares = {
            {TipoItem.PEDRA, TipoItem.PO_DE_PEDRA},
            {TipoItem.MINERIO_FERRO, TipoItem.PO_DE_FERRO},
            {TipoItem.BARRA_FERRO, TipoItem.PO_DE_FERRO_PURO},
            {TipoItem.MINERIO_COBRE, TipoItem.PO_DE_COBRE},
            {TipoItem.BARRA_COBRE, TipoItem.PO_DE_COBRE_PURO},
            {TipoItem.RUBI, TipoItem.PO_DE_RUBI},
            {TipoItem.BAMBU, TipoItem.PO_DE_BAMBU},
            {TipoItem.MADEIRA, TipoItem.SERRAGEM},
            {TipoItem.ESCADA, TipoItem.PO_DE_ESCADA},
            {TipoItem.TOCHA, TipoItem.PO_DE_TOCHA},
            {TipoItem.AMOLADOR, TipoItem.PO_DE_AMOLADOR},
            {TipoItem.PICARRETA, TipoItem.PO_DE_PICARETA}
        };
        for (var par : pares) {
            var cena = new CasaInterior(jogador, barra, null);
            current.set(Game.sceneManager, cena);
            var coletor = (ColetorItens) campo.get(cena);
            int pes = (int) jogador.getHitbox().getMaxY();
            jogador.direcaoAtual = jogador.direita;
            var triturador = new Triturador(jogador.getX() + 52, pes - 64, false);
            cena.adicionarTriturador(triturador);
            for (var material : Triturador.materiais(false))
                coletor.adicionar(new ItemColetavel(triturador.getX(), pes - 30, new ItemStack(material.tipo(), material.quantidade())));
            triturador.receberMateriais(coletor);
            for (int i = 0; i < 5; i++) triturador.receberGolpe(new ItemStack(TipoItem.MARRETA, 1));
            barra.setItem(1, new ItemStack(par[0], 1));
            barra.selecionar(1);
            var teclado = new input.Keyboard(jogador, menu);
            var canvas = new java.awt.Canvas();
            int j = java.awt.event.KeyEvent.VK_J;
            teclado.keyPressed(new java.awt.event.KeyEvent(canvas, 401, 1, 0, j, 'j'));
            teclado.keyReleased(new java.awt.event.KeyEvent(canvas, 402, 2, 0, j, 'j'));
            for (int i = 0; i < 100 && !coletor.temItemSolto(par[1]); i++) {
                coletor.tick(jogador, barra, List.of(new plataformas.Plataforma(0, pes, 800, 1)), cena);
                atualizar.invoke(cena);
            }
            if (barra.getItem(1) != null || !coletor.temItemSolto(par[1]))
                throw new AssertionError("Fluxo do funil: " + par[0] + " -> " + par[1]);
        }
        System.out.println("OK: todos os tipos podem virar pó e 12 materiais passaram pelo funil com J.");
    }
}
