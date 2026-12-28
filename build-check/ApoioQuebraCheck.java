package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.*;
import main.Game;
import objetos.Pedra;
import save.*;
import java.awt.image.BufferedImage;

public class ApoioQuebraCheck {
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
        var pedra = new Pedra(x + 1, piso - 32, Pedra.Veio.COMUM);
        mina.getObjetosConstrucao().add(pedra);
        mina.tick();
        if (pedra.getVy() != 0) throw new AssertionError("A pedra deveria estar apoiada");
        for (int i = 0; i < 8; i++)
            if (!mina.golpearBloco(coluna, linha)) throw new AssertionError("Piso não estava exposto");
        if (mina.getTipoBloco(coluna, linha) != 0) throw new AssertionError("Piso ainda sólido");
        mina.tick();
        if (pedra.getVy() <= 0 || pedra.getYPreciso() <= piso - 32)
            throw new AssertionError("Pedra não caiu no primeiro tick");
        var dados = new DadosSave();
        mina.salvarEstadoMundo(dados, "mina");
        int indice = linha * Subsolo.COLUNAS + coluna;
        if (dados.texto("mina.quebrasTerreno").charAt(indice) == 'A'
                || dados.texto("mina.terreno").charAt(indice) == '0')
            throw new AssertionError("Animação terminou antes da hora");
        mina.prepararEstadoMundo(dados, "mina", new ContextoMundo()).run();
        if (mina.getTipoBloco(coluna, linha) != 0) throw new AssertionError("Save reativou apoio durante quebra");
        for (int i = 0; i < 24; i++) mina.tick();
        mina.salvarEstadoMundo(dados, "mina");
        if (dados.texto("mina.terreno").charAt(indice) != '0')
            throw new AssertionError("Quebra não finalizada");
        System.out.println("OK: pedra cai durante animação, quebra termina e save mantém o chão aberto.");
    }
}

