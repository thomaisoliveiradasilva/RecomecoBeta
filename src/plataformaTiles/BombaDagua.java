package plataformaTiles;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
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
    public static final TipoItem MATERIAL = TipoItem.BARRA_FERRO_REFORCADO;
    private static final int LARGURA_FRAME = 64;
    private static final int ALTURA_FRAME = 40;
    private static final int TICKS_POR_FRAME = Math.max(1, GameLoop.FREQUENCIA / 30);
    private static final int DURACAO_ALAVANCA = 15 * TICKS_POR_FRAME;
    private static final int PRIMEIRO_QUADRO_COM_AGUA = 7;
    private static final int DURACAO_REDUCAO = 2 * GameLoop.FREQUENCIA;
    private static final int VAZAO_MAXIMA = 120;
    private static final int X_SAIDA = 41;
    private static final int Y_SAIDA = 22;
    private static final int X_QUEDA = 46;
    private static final int X_CORPO = 23;
    private static final int Y_CORPO = 11;
    private static final int LARGURA_CORPO = 13;
    private static final int VERMELHO_GUIA = 0xac3232;
    private static final Color AGUA_SOMBRA = new Color(32, 112, 195);
    private static final Color AGUA_CLARA = new Color(84, 190, 241);
    private static final Color REFLEXO_AGUA = new Color(179, 238, 255);
    private static final Spritsheet FOLHA = new Spritsheet("/res/bomba-dagua.png");
    private static final BufferedImage[] QUADROS = carregarQuadrosDaBomba();
    private static final BufferedImage[] JOGADOR = carregarQuadros(40);
    private volatile int ticksRestantes;
    private volatile boolean temBaldeSobBocal;
    private volatile int vazao;
    private volatile int faseDoJato;
    private boolean bombeamentoContinuo;
    private boolean bombeadaPendente;
    private int bombeadas;
    private int ticksDeReducao;
    private Balde baldeEmEnchimento;
    private int fracaoDeAgua;
    private int ferroComumInvestido;

    public BombaDagua(int x, int y, Scene cena) {
        super(x, y, getPrevia(), MATERIAL, BARRAS_NECESSARIAS, cena,
                (int) (LARGURA_FRAME * Game.WORLD_SCALE), (int) (ALTURA_FRAME * Game.WORLD_SCALE),
                (int) (X_CORPO * Game.WORLD_SCALE), (int) (Y_CORPO * Game.WORLD_SCALE),
                (int) (LARGURA_CORPO * Game.WORLD_SCALE), (int) ((ALTURA_FRAME - Y_CORPO) * Game.WORLD_SCALE));
    }

    public int getFerroComumInvestido() { return ferroComumInvestido; }

    @Override public void salvarEstado(save.DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".ferroComumInvestido", ferroComumInvestido);
    }

    @Override public void carregarEstado(save.DadosSave dados, String chave, Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        ferroComumInvestido = dados.contem(chave + ".ferroComumInvestido")
                ? dados.intervalo(chave + ".ferroComumInvestido", 0, getMateriaisInvestidos())
                : TipoItem.BARRA_FERRO.name().equals(dados.texto(chave + ".materialConstrucao")) ? getMateriaisInvestidos() : 0;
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

    public static BufferedImage getPrevia() {
        return QUADROS[0];
    }

    public static int xDaCaptacao(int xDaBomba) {
        return xDaBomba + (int) (28 * Game.WORLD_SCALE);
    }

    public Rectangle areaDoCorpo(int x, int y) {
        var colisao = getColisao();
        return new Rectangle(x + colisao.getX() - getX(), y + colisao.getY() - getY(),
                colisao.getWidth(), colisao.getHeight());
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
        if (ticksRestantes > 0) bombeadaPendente = true;
    }

    public synchronized void definirBombeamentoContinuo(boolean ativo) {
        bombeamentoContinuo = ativo;
    }

    public synchronized void atualizarAgua(Scene cena, Player jogador) {
        if (ticksRestantes == 0 && ticksDeReducao == 0) return;
        if (estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
                || cena.alturaSoloNatural(xDaCaptacao(getX())) != getY() + getHeight()) {
            ticksRestantes = 0;
            ticksDeReducao = 0;
            vazao = bombeadas = fracaoDeAgua = 0;
            bombeamentoContinuo = bombeadaPendente = temBaldeSobBocal = false;
            baldeEmEnchimento = null;
            sprite = QUADROS[0];
            return;
        }

        if (ticksRestantes > 0) {
            int ticksAteAgua = (PRIMEIRO_QUADRO_COM_AGUA - 1) * TICKS_POR_FRAME;
            if (DURACAO_ALAVANCA - ticksRestantes == ticksAteAgua) {
                bombeadas = Math.min(3, bombeadas + 1);
                ticksDeReducao = DURACAO_REDUCAO;
            }
            if (--ticksRestantes == 0 && (bombeamentoContinuo || bombeadaPendente)) {
                bombeadaPendente = false;
                ticksRestantes = DURACAO_ALAVANCA;
            }
            sprite = QUADROS[ticksRestantes == 0 ? 0 : quadroAlavanca(ticksRestantes)];
        } else if (--ticksDeReducao == 0) {
            bombeadas = 0;
        }

        int vazaoBase = bombeadas == 3 ? VAZAO_MAXIMA : bombeadas * (VAZAO_MAXIMA / 4);
        vazao = (vazaoBase * ticksDeReducao + DURACAO_REDUCAO - 1) / DURACAO_REDUCAO;
        faseDoJato++;

        Balde baldeSobBocal = null;
        if (vazao > 0) {
            int bocalX = getBocalX();
            for (var objeto : cena.getObjetosConstrucao()) {
                if (objeto instanceof Balde balde && !jogador.transportaObjeto(balde)
                        && balde.estaSobBocal(bocalX, getY() + getHeight())) {
                    baldeSobBocal = balde;
                    break;
                }
            }
        }
        if (baldeEmEnchimento != baldeSobBocal) {
            baldeEmEnchimento = baldeSobBocal;
            fracaoDeAgua = 0;
        }
        temBaldeSobBocal = baldeSobBocal != null;
        if (baldeSobBocal != null) {
            fracaoDeAgua += vazao;
            if (fracaoDeAgua >= VAZAO_MAXIMA) {
                fracaoDeAgua -= VAZAO_MAXIMA;
                baldeSobBocal.receberAgua(getBocalX(), getY() + getHeight());
            }
        }
    }

    public boolean animandoAlavanca() {
        return ticksRestantes > 0;
    }

    public int getBocalX() {
        return getX() + (int) (X_QUEDA * Game.WORLD_SCALE);
    }

    @Override public void render(Graphics g) {
        super.render(g);
        int fluxo = vazao;
        if (fluxo == 0 || estaDestruido() || estaQuebrando()) return;

        Graphics2D agua = (Graphics2D) g.create();
        try {
            agua.translate(getX() + getDeslocamentoTremor(), getY());
            agua.scale(Game.WORLD_SCALE, Game.WORLD_SCALE);
            int yImpacto = temBaldeSobBocal ? 25 : ALTURA_FRAME - 1;
            int segmentos = yImpacto - Y_SAIDA + 5;
            int fase = faseDoJato;
            for (int j = 0; j <= segmentos; j++) {
                // No fluxo baixo, as gotas percorrem a curva em grupos separados.
                if (Math.floorMod(j * 5 - fase * 3, VAZAO_MAXIMA) >= fluxo) continue;
                double trajeto = j / (double) segmentos;
                int x = X_SAIDA + (int) Math.round((X_QUEDA - X_SAIDA) * trajeto * (2 - trajeto));
                int y = Y_SAIDA + (int) Math.round((yImpacto - Y_SAIDA) * trajeto * trajeto);
                agua.setColor(AGUA_SOMBRA);
                agua.fillRect(x, y, 1, 2);
                agua.setColor(Math.floorMod(j - fase, 4) == 0 ? REFLEXO_AGUA : AGUA_CLARA);
                agua.fillRect(x, y, 1, 1);
            }
        } finally {
            agua.dispose();
        }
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
