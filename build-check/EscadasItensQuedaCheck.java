package world;
import construcao.Escada;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.*;
import main.Game;

public class EscadasItensQuedaCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(220, 100, 16, 32, null);
        Game.player = jogador;
        var barra = new Hotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var mina = new Subsolo(jogador, barra, null, null);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        atual.set(Game.sceneManager, mina);
        int coluna = Subsolo.INICIO_X / Subsolo.LARGURA_BLOCO + 1;
        int linha = Subsolo.INICIO_Y / Subsolo.ALTURA_BLOCO;
        while (mina.getTipoBloco(coluna, linha) == 0) linha++;
        int x = coluna * Subsolo.LARGURA_BLOCO;
        int piso = linha * Subsolo.ALTURA_BLOCO;
        var base = Escada.criarPronta(x, piso - Escada.ALTURA);
        var topo = Escada.criarPronta(x, piso - 2 * Escada.ALTURA);
        mina.adicionarEscada(topo);
        mina.adicionarEscada(base);
        var campo = Scene.class.getDeclaredField("coletorItens");
        campo.setAccessible(true);
        var coletor = (ColetorItens) campo.get(mina);
        var item = new ItemColetavel(x, 0, TipoItem.RUBI);
        item.setX(x + (Subsolo.LARGURA_BLOCO - item.getWidth()) / 2);
        item.setY(piso - item.getHeight());
        coletor.adicionar(item);
        mina.tick();
        if (base.getVy() != 0 || topo.getVy() != 0 || item.getVy() != 0)
            throw new AssertionError("Objetos devem ficar apoiados no piso intacto");
        for (int i = 0; i < 8; i++) if (!mina.golpearBloco(coluna, linha)) throw new AssertionError("Quebra falhou");
        mina.tick();
        if (base.getVy() <= 0 || topo.getVy() <= 0 || item.getVy() <= 0)
            throw new AssertionError("Escadas e item devem cair no primeiro tick");
        for (int i = 0; i < 30; i++) mina.tick();
        int fundo = piso + Subsolo.ALTURA_BLOCO;
        if (base.getHitbox().getMaxY() != fundo || topo.getHitbox().getMaxY() != base.getY()
                || item.getHitbox().getMaxY() != fundo)
            throw new AssertionError("Aterrissagem incorreta");
        var casa = new CasaInterior(jogador, barra, null);
        int pisoCasa = casa.getPlataformasConstrucao().getFirst().getY();
        var suspenso = new ItemColetavel(300, pisoCasa - 100, TipoItem.RUBI);
        var soltos = new ColetorItens();
        soltos.adicionar(suspenso);
        for (int i = 0; i < 70; i++) soltos.tick(jogador, barra, casa.getPlataformasConstrucao(), casa);
        if (suspenso.getHitbox().getMaxY() != pisoCasa || suspenso.getVy() != 0)
            throw new AssertionError("Item suspenso fora da mina não caiu no piso");
        System.out.println("OK: escadas empilhadas e itens caem, aterrissam e permanecem apoiados.");
    }
}
