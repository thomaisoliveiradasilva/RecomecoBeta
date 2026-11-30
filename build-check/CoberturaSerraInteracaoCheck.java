import java.awt.Canvas;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.List;

import construcao.Construtor;
import construcao.SerraCircular;
import entidades.Player;
import input.Keyboard;
import inventario.InventoryCategory;
import inventario.InventoryMenu;
import inventario.MenuSerraCircular;
import main.Game;
import plataformaTiles.CoberturaMaquinas;
import plataformas.Plataforma;
import world.SceneManager;
import world.SceneRecursos;

public class CoberturaSerraInteracaoCheck extends CargaOmbroCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = Game.player = jogador();
        InventoryMenu menu = Game.inventoryMenuAtivo = Game.inventoryMenu = new InventoryMenu();
        jogador.setHotbar(menu.getHotbar());
        Game.sceneManager = new SceneManager(jogador, menu.getHotbar());
        Game.construtor = new Construtor(jogador);
        Game.menuInicial.fechar();

        try {
            var cena = new SceneRecursos(jogador, menu.getHotbar()) {
                { configurarLarguraCenario(2000); }

                @Override public void render(Graphics g) {}

                @Override public List<Plataforma> getPlataformasConstrucao() {
                    return List.of(new Plataforma(0, 270, 2000, 32));
                }
            };
            campo(SceneManager.class, "currentScene").set(Game.sceneManager, cena);
            var serra = new SerraCircular(300, 220);
            campo(SerraCircular.class, "estado").set(serra, SerraCircular.Estado.PRONTA);
            cena.adicionarSerraCircular(serra);
            var teclado = new Keyboard(jogador, menu);

            menu.alternarPainelConstrucao();
            var iniciarProjeto = InventoryMenu.class.getDeclaredMethod("iniciarProjetoManual", int.class);
            iniciarProjeto.setAccessible(true);
            check((boolean) iniciarProjeto.invoke(menu, CoberturaMaquinas.RECEITA_CONSTRUTOR),
                    "O painel deve iniciar o posicionamento da cobertura");
            check(!menu.estaAberto(), "O painel deve fechar durante o posicionamento");
            Game.construtor.tick();
            check(Game.construtor.localLivre(), "A prévia precisa estar em uma posição válida");
            clicar(teclado);
            Game.construtor.tick();
            check(!Game.construtor.estaPosicionando(), "A cobertura colocada deve devolver o controle ao cenário");

            clicar(teclado);
            check(menu.estaComSerraAberta(), "O clique seguinte deve abrir o menu da serra");
            verificarMenuDesenhado(menu);
            menu.alternar();
            campo(SerraCircular.class, "motorQueimado").setBoolean(serra, true);
            var fonte = new Canvas();
            teclado.keyPressed(new KeyEvent(fonte, KeyEvent.KEY_PRESSED, 1, 0, KeyEvent.VK_J, 'j'));
            teclado.keyReleased(new KeyEvent(fonte, KeyEvent.KEY_RELEASED, 2, 0, KeyEvent.VK_J, 'j'));
            check(menu.estaComSerraAberta(), "J deve abrir a manutenção de uma serra com o motor queimado");
            verificarMenuDesenhado(menu);
            System.out.println("PASS: " + verificacoes + " verificações");
        } finally {
            audios.Audio.fechar();
        }
    }

    private static void clicar(Keyboard teclado) {
        teclado.comandoMouse(true);
        teclado.comandoMouse(false);
    }

    private static void verificarMenuDesenhado(InventoryMenu menu) throws Exception {
        check(menu.getInventory().getCategoriaAtual() == InventoryCategory.CONTRUIR,
                "A aba Construção deve continuar como a última aba usada");

        var imagem = new BufferedImage(Game.CANVASWIDTH, Game.CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);
        var esperada = new BufferedImage(Game.CANVASWIDTH, Game.CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);
        var renderConteudo = InventoryMenu.class.getDeclaredMethod("renderConteudo", Graphics.class);
        renderConteudo.setAccessible(true);
        var serra = (MenuSerraCircular) campo(InventoryMenu.class, "menuSerra").get(menu);
        var desenho = imagem.createGraphics();
        var desenhoEsperado = esperada.createGraphics();
        try {
            renderConteudo.invoke(menu, desenho);
            serra.render(desenhoEsperado);
        } finally {
            desenho.dispose();
            desenhoEsperado.dispose();
        }

        int largura = Game.CANVASWIDTH;
        check(Arrays.equals(imagem.getRGB(0, 0, largura, 40, null, 0, largura),
                esperada.getRGB(0, 0, largura, 40, null, 0, largura)),
                "A tela deve desenhar o cabeçalho da serra quando a aba Construção ficou selecionada");
    }
}
