package plataformaTiles;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import engine.GameLoop;
import graficos.Spritsheet;
import items.TipoItem;
import entidades.Player;
import main.Game;
import objetos.Balde;
import world.Scene;

public final class BombaDagua extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 17;
    public static final int BARRAS_NECESSARIAS = 2;
    private static final int LARGURA_FRAME = 64;
    private static final int ALTURA_FRAME = 40;
    private static final int TICKS_POR_FRAME = Math.max(1, GameLoop.FREQUENCIA / 30);
    private static final int DURACAO_ALAVANCA = 15 * TICKS_POR_FRAME;
    private static final int PRIMEIRO_QUADRO_COM_AGUA = 7;
    private static final int ULTIMO_QUADRO_COM_AGUA = 14;
    private static final int TICKS_DE_AGUA = (ULTIMO_QUADRO_COM_AGUA - PRIMEIRO_QUADRO_COM_AGUA + 1) * TICKS_POR_FRAME;
    private static final int X_SAIDA = 41;
    private static final int Y_SAIDA = 22;
    private static final int X_QUEDA = 46;
    private static final int VERMELHO_GUIA = 0xac3232;
    private static final Color AGUA_SOMBRA = new Color(32, 112, 195);
    private static final Color AGUA_CLARA = new Color(84, 190, 241);
    private static final Color REFLEXO_AGUA = new Color(179, 238, 255);
    private static final Spritsheet FOLHA = new Spritsheet("/res/bomba-dagua.png");
    private static final BufferedImage[] QUADROS = carregarQuadrosDaBomba();
    private static final BufferedImage[] JOGADOR = carregarQuadros(40);
    private static final BufferedImage[] JATO_NO_SOLO = criarQuadrosDoJato(ALTURA_FRAME - 1);
    private static final BufferedImage[] JATO_NO_BALDE = criarQuadrosDoJato(25);
    private volatile int ticksRestantes;
    private volatile boolean temBaldeSobBocal;
    private int bombeadasPendentes;

    public BombaDagua(int x, int y, Scene cena) {
        super(x, y, getPrevia(), TipoItem.BARRA_FERRO, BARRAS_NECESSARIAS, cena,
                (int) (LARGURA_FRAME * Game.WORLD_SCALE), (int) (ALTURA_FRAME * Game.WORLD_SCALE),
                (int) ((ALTURA_FRAME - 4) * Game.WORLD_SCALE), (int) (4 * Game.WORLD_SCALE));
    }

    private static BufferedImage[] carregarQuadros(int linha) {
        BufferedImage[] quadros = new BufferedImage[16];
        for (int i = 0; i < quadros.length; i++) {
            quadros[i] = FOLHA.getSprite(i * LARGURA_FRAME, linha, LARGURA_FRAME, ALTURA_FRAME);
        }
        return quadros;
    }

    private static BufferedImage[] carregarQuadrosDaBomba() {
        BufferedImage[] quadros = carregarQuadros(0);
        for (int i = 0; i < quadros.length; i++) {
            BufferedImage limpo = new BufferedImage(LARGURA_FRAME, ALTURA_FRAME, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < ALTURA_FRAME; y++) {
                for (int x = 0; x < LARGURA_FRAME; x++) {
                    // O bocal é fixo. Usa sua arte em repouso onde o jato antigo cobria o sprite.
                    int pixel = (x >= 34 ? quadros[0] : quadros[i]).getRGB(x, y);
                    if ((pixel & 0xffffff) != VERMELHO_GUIA) limpo.setRGB(x, y, pixel);
                }
            }
            quadros[i] = limpo;
        }
        return quadros;
    }

    private static BufferedImage[] criarQuadrosDoJato(int yImpacto) {
        BufferedImage[] quadros = new BufferedImage[TICKS_DE_AGUA];
        for (int i = 0; i < quadros.length; i++) {
            double fase = i / (double) quadros.length;
            BufferedImage quadro = new BufferedImage(LARGURA_FRAME, ALTURA_FRAME, BufferedImage.TYPE_INT_ARGB);
            Graphics g = quadro.createGraphics();
            try {
                int segmentos = yImpacto - Y_SAIDA + 5;
                for (int j = 0; j <= segmentos; j++) {
                    double trajeto = j / (double) segmentos;
                    if (trajeto > fase * 3.2 || trajeto < (fase - 0.46) * 2.6) continue;
                    int x = X_SAIDA + (int) Math.round((X_QUEDA - X_SAIDA) * (2 * trajeto - trajeto * trajeto));
                    int y = Y_SAIDA + (int) Math.round((yImpacto - Y_SAIDA) * trajeto * trajeto);
                    g.setColor(AGUA_SOMBRA);
                    g.fillRect(x, y, 1, 2);
                    g.setColor((j + i) % 4 == 0 ? REFLEXO_AGUA : AGUA_CLARA);
                    g.fillRect(x, y, 1, 1);
                }
                if (fase >= 0.32) {
                    double idade = (fase - 0.32) / 0.68;
                    for (int gota = 0; gota < 5; gota++) {
                        int x = X_QUEDA + (int) Math.round((gota - 2) * (1 + 1.8 * idade));
                        int y = yImpacto - (int) Math.round((2 + gota % 3) * 4 * idade * (1 - idade));
                        g.setColor(gota % 2 == 0 ? AGUA_CLARA : REFLEXO_AGUA);
                        g.fillRect(x, y, 1, 1);
                    }
                }
            } finally {
                g.dispose();
            }
            quadros[i] = quadro;
        }
        return quadros;
    }

    public static BufferedImage getPrevia() {
        return QUADROS[0];
    }

    public static int xDaCaptacao(int xDaBomba) {
        return xDaBomba + (int) (28 * Game.WORLD_SCALE);
    }

    public synchronized boolean acionar(Player jogador) {
        Rectangle alavanca = new Rectangle(getX(), getY(), (int) (26 * Game.WORLD_SCALE), getHeight());
        if (!estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
                || (!alavanca.intersects(jogador.getAreaPegar()) && !alavanca.intersects(jogador.getHitbox()))) return false;
        if (ticksRestantes > 0) {
            enfileirarBombeada();
        } else {
            ticksRestantes = DURACAO_ALAVANCA;
            sprite = QUADROS[1];
            jogador.iniciarBombeamento(this);
        }
        return true;
    }

    public synchronized void enfileirarBombeada() {
        if (ticksRestantes > 0) bombeadasPendentes++;
    }

    public synchronized void atualizarAgua(Scene cena, Player jogador) {
        if (ticksRestantes == 0) return;
        if (estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
                || cena.alturaSoloNatural(xDaCaptacao(getX())) != getY() + getHeight()) {
            ticksRestantes = 0;
            bombeadasPendentes = 0;
            sprite = QUADROS[0];
            return;
        }

        int quadro = quadroAlavanca(ticksRestantes);
        temBaldeSobBocal = false;
        if (quadro >= PRIMEIRO_QUADRO_COM_AGUA && quadro <= ULTIMO_QUADRO_COM_AGUA) {
            int bocalX = getBocalX();
            for (var objeto : cena.getObjetosConstrucao()) {
                if (objeto instanceof Balde balde && !jogador.transportaObjeto(balde)
                        && balde.estaSobBocal(bocalX, getY() + getHeight())) {
                    temBaldeSobBocal = true;
                    balde.receberAgua(bocalX, getY() + getHeight());
                    break;
                }
            }
        }

        int restantes = ticksRestantes - 1;
        if (restantes == 0 && bombeadasPendentes > 0) {
            bombeadasPendentes--;
            restantes = DURACAO_ALAVANCA;
        }
        ticksRestantes = restantes;
        sprite = QUADROS[restantes == 0 ? 0 : quadroAlavanca(restantes)];
    }

    public boolean animandoAlavanca() {
        return ticksRestantes > 0;
    }

    public int getBocalX() {
        return getX() + (int) (X_QUEDA * Game.WORLD_SCALE);
    }

    @Override public void render(Graphics g) {
        super.render(g);
        int restantes = ticksRestantes;
        if (restantes == 0 || estaDestruido() || estaQuebrando()) return;
        int fase = DURACAO_ALAVANCA - restantes - (PRIMEIRO_QUADRO_COM_AGUA - 1) * TICKS_POR_FRAME;
        if (fase < 0 || fase >= TICKS_DE_AGUA) return;
        BufferedImage jato = (temBaldeSobBocal ? JATO_NO_BALDE : JATO_NO_SOLO)[fase];
        g.drawImage(jato, getX() + getDeslocamentoTremor(), getY(), getWidth(), getHeight(), null);
    }

    public boolean desenharJogador(Graphics g) {
        int restantes = ticksRestantes;
        if (restantes == 0) return false;
        g.drawImage(JOGADOR[quadroAlavanca(restantes)], getX(), getY(), getWidth(), getHeight(), null);
        return true;
    }

    private static int quadroAlavanca(int restantes) {
        return (DURACAO_ALAVANCA - restantes) / TICKS_POR_FRAME + 1;
    }

}
