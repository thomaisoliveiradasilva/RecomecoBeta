package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;
import inventario.Hotbar;
import main.Game;
import plataformas.Plataforma;

abstract class CenarioDoAbrigo extends SceneRecursos {
    protected final int pisoY;

    CenarioDoAbrigo(Player jogador, Hotbar hotbar, int largura, int pisoY) {
        this(jogador, hotbar, largura, new Plataforma(0, pisoY, largura, 16));
    }

    CenarioDoAbrigo(Player jogador, Hotbar hotbar, int largura, Plataforma piso) {
        super(jogador, hotbar);
        this.pisoY = piso.getY();
        configurarLarguraCenario(largura);
        plataformas.add(piso);
    }

    @Override
    protected boolean permiteSaidaPelasBordas() {
        return false;
    }

    @Override
    protected boolean centralizarCenarioEstreito() {
        return true;
    }

    @Override protected boolean temLimitesLateraisParaWallJump() {
        return ambienteFechado();
    }

    @Override
    public void tick() {
        super.tick();
        Rectangle corpo = player.getCorpoParaParede();
        int x = limitarXConstrucao(corpo.x, corpo.width);
        if (x != corpo.x) player.setX(player.getX() + x - corpo.x);
    }

    static boolean perto(Player jogador, int x, int pisoY, int alcance) {
        Rectangle corpo = jogador.getHitbox();
        return Math.abs(corpo.getCenterX() - x) <= alcance && Math.abs(corpo.getMaxY() - pisoY) <= 3;
    }

    static boolean podeInteragir(Player jogador) {
        return !jogador.estaUsandoFerramenta() && !jogador.pegando && !jogador.colocando
                && !jogador.pegandoItem && !jogador.estaPuxandoCarroca();
    }

    static boolean viajar(Player jogador, Scene destino, int centroX, int pisoY, boolean porta) {
        Rectangle corpo = jogador.getHitbox();
        int x = jogador.getX() + centroX - (int) corpo.getCenterX();
        int y = jogador.getY() + pisoY - (int) corpo.getMaxY();
        return porta ? Game.sceneManager.atravessarPorta(destino, x, y) : Game.sceneManager.irPara(destino, x, y);
    }

    static void posicionarNaEntrada(Player jogador, int centroX, int pisoY) {
        Rectangle corpo = jogador.getHitbox();
        jogador.setX(jogador.getX() + centroX - (int) corpo.getCenterX());
        jogador.setY(jogador.getY() + pisoY - (int) corpo.getMaxY());
        jogador.vy = 0;
    }

    static void placa(Graphics g, String texto, int x, int y) {
        if(input.Dicas.xbox() && texto.startsWith("J "))texto="X"+texto.substring(1);
        texto=input.Dicas.texto(texto);
        Graphics desenho = g.create();
        try {
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
            int largura = desenho.getFontMetrics().stringWidth(texto);
            desenho.setColor(new Color(35, 24, 18));
            desenho.fillRect(x - largura / 2 - 5, y - 13, largura + 10, 18);
            desenho.setColor(new Color(255, 239, 193));
            desenho.drawString(texto, x - largura / 2, y);
        } finally {
            desenho.dispose();
        }
    }

    protected abstract void renderizarCenario(Graphics g);

    @Override
    public void render(Graphics g) {
        iniciarCamera2D(g, player);
        desenharCamadaDoCenario(g);
        renderizarInterface(g);
    }

    protected void desenharJogadorNoCenario(Graphics g) { player.render(g); }

    protected void desenharCamadaDoCenario(Graphics g) {
        renderizarCenario(g);
        renderizarConstrucoes(g);
        renderizarObjetos(g);
        renderizarCarrocasAtras(g);
        player.renderTroncos(g);
        desenharJogadorNoCenario(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);
        renderizarItensNoChao(g);
        player.renderObjetoNasMaos(g);
        for (var efeito : efeitosImpacto) efeito.render(g);
    }
}
