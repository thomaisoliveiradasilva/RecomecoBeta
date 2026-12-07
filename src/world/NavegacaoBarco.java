package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;

public final class NavegacaoBarco extends Scene {
    private enum Etapa { SAINDO, NO_MAR, EXPLORANDO, ATRACANDO }
    private enum Rumo { DIREITA, ESQUERDA, CIMA, BAIXO }

    private static final int PIER_X_ORIGINAL = 84;
    private static final int MAR_AO_NORTE = 64;
    private static final int PIER_Y_ORIGINAL = 43;
    private static final int DISTANCIA_ATRACAR = 22;
    private static final int TICKS_MANOBRA = 132;
    private static final int TICKS_ATRACACAO_DE_RE = 174;
    private static final int CURSO_DA_MANOBRA = 800;
    private static final double VELOCIDADE = 1.1;
    private static final Spritsheet FOLHA = new Spritsheet("/res/Spritesheetudo1.0.png");
    private static final BufferedImage HORIZONTAL = FOLHA.getSprite(144, 128, 32, 16);
    private static final BufferedImage VERTICAL = FOLHA.getSprite(176, 112, 16, 32);

    private final Player jogador;
    private final BarcoInterior cabine;
    private final Pier pier;
    private final Barco barco;
    private final BufferedImage mapa;
    private final int pierX;
    private final int pierY;
    private final AtomicBoolean pedidoAtracacao = new AtomicBoolean();
    private final AtomicBoolean pedidoExplorar = new AtomicBoolean();
    private final ConvesNoMar conves;
    private volatile boolean perguntaAberta;
    private volatile boolean explorarSelecionado;
    private volatile Etapa etapa = Etapa.SAINDO;
    private int tempo;
    private double x;
    private double y;
    private Rumo rumo = Rumo.DIREITA;
    private boolean navegando;

    NavegacaoBarco(Player jogador, Hotbar hotbar, BarcoInterior cabine, Pier pier, Barco barco, WorldMap worldMap) {
        super(hotbar);
        this.jogador = jogador;
        this.cabine = cabine;
        this.pier = pier;
        this.barco = barco;
        int margem = worldMap.getMargemDaArte();
        int marExtra = Math.max(0, MAR_AO_NORTE - margem);
        this.pierX = PIER_X_ORIGINAL + margem;
        this.pierY = PIER_Y_ORIGINAL + margem + marExtra;
        this.mapa = prepararMapaMaritimo(worldMap.getArteCompleta(), margem, marExtra);
        this.conves = new ConvesNoMar(jogador, hotbar, cabine, barco);
    }

    boolean explorando() { return etapa == Etapa.EXPLORANDO; }

    void retomar() {
        etapa = Etapa.NO_MAR;
        Game.sceneManager.mostrarNavegacao(this);
    }

    boolean sairAoConves() { return conves.sairDaCabine(); }

    public boolean perguntaAberta() { return perguntaAberta; }

    public void abrirPergunta() {
        if (etapa != Etapa.NO_MAR || perguntaAberta) return;
        explorarSelecionado = true;
        perguntaAberta = true;
    }

    public void responderPergunta(int tecla, boolean novoJ) {
        switch (tecla) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_UP, KeyEvent.VK_W -> explorarSelecionado = true;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_DOWN, KeyEvent.VK_S -> explorarSelecionado = false;
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE -> perguntaAberta = false;
            case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
                if (novoJ || tecla == KeyEvent.VK_ENTER) {
                    if (explorarSelecionado) pedidoExplorar.set(true);
                    perguntaAberta = false;
                }
            }
            default -> { }
        }
    }

    private static BufferedImage prepararMapaMaritimo(BufferedImage original, int margem, int marExtra) {
        var mar = new BufferedImage(original.getWidth(), original.getHeight() + marExtra, BufferedImage.TYPE_INT_ARGB);
        Graphics desenho = mar.createGraphics();
        try {
            desenho.setColor(new Color(original.getRGB(PIER_X_ORIGINAL + margem, PIER_Y_ORIGINAL + margem), true));
            desenho.fillRect(0, 0, mar.getWidth(), marExtra);
            desenho.drawImage(original, 0, marExtra, null);
            // O barco atracado está pintado sobre o mapa terrestre, junto ao cais.
            int margemY = margem + marExtra;
            desenho.fillRect(75 + margem, margemY + 56, 23, 6);
            desenho.fillRect(69 + margem, margemY + 62, 29, 5);
            desenho.fillRect(74 + margem, margemY + 67, 24, 3);
        } finally {
            desenho.dispose();
        }
        return mar;
    }

    void partir() {
        x = pierX;
        y = pierY;
        rumo = Rumo.DIREITA;
        iniciarManobra(Etapa.SAINDO);
        Game.sceneManager.mostrarNavegacao(this);
    }

    private void iniciarManobra(Etapa novaEtapa) {
        etapa = novaEtapa;
        tempo = 0;
        navegando = false;
        pedidoAtracacao.set(false);
        CenarioDoAbrigo.posicionarNaEntrada(jogador, barco.getX() - 14, barco.getConves().y);
    }

    public boolean emManobra() { return etapa == Etapa.SAINDO || etapa == Etapa.ATRACANDO; }
    @Override public boolean ambienteFechado() { return true; }
    @Override public boolean permiteConstrucao() { return false; }

    @Override
    public boolean temPortaEmContato(Player player) {
        if (etapa != Etapa.NO_MAR) return false;
        double dx = x - pierX, dy = y - pierY;
        return dx * dx + dy * dy <= DISTANCIA_ATRACAR * DISTANCIA_ATRACAR;
    }

    @Override
    public boolean interagirPorta(Player player) {
        return temPortaEmContato(player) && pedidoAtracacao.compareAndSet(false, true);
    }

    @Override
    public void tick() {
        if (explorando()) return;
        if (emManobra()) {
            barco.atualizarFlutuacao();
            if (++tempo >= duracaoManobra()) {
                if (etapa == Etapa.SAINDO) etapa = Etapa.NO_MAR;
                else cabine.voltarDaAtracacao();
            }
            return;
        }
        if (perguntaAberta) return;
        if (pedidoExplorar.getAndSet(false)) {
            if (Game.sceneManager.irPara(cabine, cabine.getEntradaX(), cabine.getEntradaY()))
                etapa = Etapa.EXPLORANDO;
            return;
        }
        if (pedidoAtracacao.getAndSet(false)) {
            iniciarManobra(Etapa.ATRACANDO);
            return;
        }
        int dx = (jogador.right ? 1 : 0) - (jogador.left ? 1 : 0);
        int dy = (jogador.down ? 1 : 0) - (jogador.up ? 1 : 0);
        navegando = false;
        if (dx == 0 && dy == 0) return;

        double passo = dx != 0 && dy != 0 ? VELOCIDADE / Math.sqrt(2) : VELOCIDADE;
        if (dx != 0) {
            Rumo novo = dx > 0 ? Rumo.DIREITA : Rumo.ESQUERDA;
            if (podeNavegar(x + dx * passo, y, novo)) {
                x += dx * passo;
                rumo = novo;
                navegando = true;
            }
        }
        if (dy != 0) {
            Rumo novo = dx != 0 ? rumo : dy < 0 ? Rumo.CIMA : Rumo.BAIXO;
            if (podeNavegar(x, y + dy * passo, novo)) {
                y += dy * passo;
                rumo = novo;
                navegando = true;
            }
        }
    }

    private int duracaoManobra() {
        return etapa == Etapa.ATRACANDO ? TICKS_ATRACACAO_DE_RE : TICKS_MANOBRA;
    }

    int deslocamentoDaManobra() {
        double progresso = Math.min(1.0, tempo / (double) duracaoManobra());
        double suave = progresso * progresso * (3 - 2 * progresso);
        // A proa continua voltada para o mar quando o barco recua para o cais.
        return (int) Math.round(CURSO_DA_MANOBRA * (etapa == Etapa.SAINDO ? suave : 1 - suave));
    }

    private boolean podeNavegar(double centroX, double centroY, Rumo direcao) {
        BufferedImage sprite = imagemDoBarco(direcao);
        int largura = sprite.getWidth(), altura = sprite.getHeight();
        int esquerda = (int) Math.round(centroX) - largura / 2;
        int topo = (int) Math.round(centroY) - altura / 2;
        if (esquerda < 0 || topo < 0 || esquerda + largura > mapa.getWidth() || topo + altura > mapa.getHeight())
            return false;
        for (int sy = 0; sy < altura; sy++) {
            for (int sx = 0; sx < largura; sx++) {
                if (sprite.getRGB(sx, sy) >>> 24 == 0) continue;
                int px = direcao == Rumo.ESQUERDA ? largura - 1 - sx : sx;
                int py = direcao == Rumo.BAIXO ? altura - 1 - sy : sy;
                if (!WorldMap.ehAzulDaAgua(mapa.getRGB(esquerda + px, topo + py) & 0xffffff)) return false;
            }
        }
        return true;
    }

    private static BufferedImage imagemDoBarco(Rumo direcao) {
        return direcao == Rumo.CIMA || direcao == Rumo.BAIXO ? VERTICAL : HORIZONTAL;
    }


    private int cameraX() {
        return Math.clamp((int) Math.round(x) - Game.CANVASWIDTH / 2, 0, mapa.getWidth() - Game.CANVASWIDTH);
    }

    private int cameraY() {
        return Math.clamp((int) Math.round(y) - Game.CANVASHEIGHT / 2, 0, mapa.getHeight() - Game.CANVASHEIGHT);
    }

    @Override
    public Point getCentroPlayerNaTela(Player player) {
        if (emManobra()) return pier.getCentroPlayerNaTela(player);
        return new Point((int) Math.round(x) - cameraX(), (int) Math.round(y) - cameraY());
    }

    @Override
    public void render(Graphics g) {
        if (emManobra()) {
            pier.renderizarManobra(g, deslocamentoDaManobra());
            return;
        }

        SpritePixel.desenhar(g, mapa, -cameraX(), -cameraY(), null);
        Point centro = getCentroPlayerNaTela(jogador);
        BufferedImage sprite = imagemDoBarco(rumo);
        int largura = sprite.getWidth(), altura = sprite.getHeight();
        int px = centro.x - largura / 2, py = centro.y - altura / 2;
        if (navegando) {
            desenharRastro(g, centro);
        }
        boolean espelharX = rumo == Rumo.ESQUERDA;
        boolean espelharY = rumo == Rumo.BAIXO;
        SpritePixel.desenhar(g, sprite,
                espelharX ? px + largura : px, espelharY ? py + altura : py,
                espelharX ? px : px + largura, espelharY ? py : py + altura,
                0, 0, largura, altura, null);
        Game.cicloDiaNoite.renderEscuridao(g, centro);
        if (temPortaEmContato(jogador)) CenarioDoAbrigo.placa(g, "Píer", pierX - cameraX(),
                Math.max(18, pierY - cameraY() - 15));
        if (perguntaAberta) desenharPergunta(g);
    }

    private void desenharRastro(Graphics g, Point centro) {
        int x = centro.x;
        int y = centro.y;
        g.setColor(new Color(144, 207, 252));
        switch (rumo) {
            case DIREITA, ESQUERDA -> {
                int tras = rumo == Rumo.DIREITA ? -1 : 1;
                g.fillRect(x + tras * 19 - 2, y + 2, 5, 1);
                g.fillRect(x + tras * 25 - 2, y + 4, 4, 1);
            }
            case CIMA, BAIXO -> {
                int tras = rumo == Rumo.CIMA ? 1 : -1;
                g.fillRect(x - 2, y + tras * 18, 5, 1);
                g.fillRect(x - 4, y + tras * 22, 3, 1);
                g.fillRect(x + 2, y + tras * 22, 3, 1);
            }
        }
    }

    private void desenharPergunta(Graphics g) {
        Graphics painel = g.create(168, 129, 304, 103);
        try {
            painel.setColor(new Color(23, 26, 33));
            painel.fillRect(0, 0, 304, 103);
            painel.setColor(new Color(220, 187, 130));
            painel.drawRect(0, 0, 303, 102);
            painel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            painel.drawString("Você quer andar dentro do barco?", 36, 24);
            painel.translate(0, 25);
            BarcoInterior.desenharOpcao(painel, 13, "Sim", new Color(38, 120, 66), explorarSelecionado);
            BarcoInterior.desenharOpcao(painel, 156, "Não", new Color(156, 49, 53), !explorarSelecionado);
            painel.setColor(Color.WHITE);
            painel.drawString("Setas  ·  J confirmar  ·  K voltar", 46, 64);
        } finally {
            painel.dispose();
        }
    }
}
