package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import entidades.Player;
import graficos.ArteJangada;
import graficos.SpritePixel;
import inventario.Hotbar;
import items.TipoItem;
import main.Game;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;
import plataformaTiles.PlataformaTiles;
import plataformaTiles.ProjetoJangada;

final class RioLateral {
    static final int AGUA = 385;
    static final int FLUTUACAO = AGUA + 38;
    static final int FUNDO = 530;
    private static final int PISO = 300;
    private final int largura;
    private final boolean ponte;
    final PlataformaInclinada leito;
    final PlataformaAtravessavel tablado;
    private final NadoCosteiro nado = new NadoCosteiro();
    NadoCosteiro nadoParaSave() { return nado; }
    private double jangadaX;
    private ProjetoJangada jangadaConstruida;
    private double impulso;
    private int remo;
    private boolean aBordo;
    private boolean veioDoRio;

    RioLateral(int largura, boolean ponte) {
        this.largura = largura;
        this.ponte = ponte;
        leito = new PlataformaInclinada(new Point(0, PISO), new Point(122, PISO),
                new Point(292, FUNDO), new Point(largura - 292, FUNDO),
                new Point(largura - 122, PISO), new Point(largura, PISO));
        tablado = ponte ? new PlataformaAtravessavel(140, PISO, largura - 280) : null;
    }

    boolean nadando() { return nado.ativo() && !aBordo; }

    boolean cabeProjeto(Rectangle area) {
        return area.y == AGUA - 2 && area.getCenterX() >= 241 && area.getCenterX() <= largura - 241;
    }

    void salvarEmbarque(save.DadosSave dados) {
        if (aBordo && jangadaConstruida != null) dados.inteiro("jogador.jangadaX", jangadaConstruida.getX());
    }

    void restaurarEmbarque(save.DadosSave dados, Player jogador, List<PlataformaTiles> projetos) {
        entrar(jogador, false);
        if (!dados.contem("jogador.jangadaX")) return;
        int x = dados.inteiro("jogador.jangadaX");
        for (var bloco : projetos) {
            if (!(bloco instanceof ProjetoJangada jangada) || jangada.getX() != x || !jangada.estaPronta()) continue;
            jangadaConstruida = jangada;
            jangadaX = jangada.getHitbox().getCenterX();
            aBordo = true;
            CenarioDoAbrigo.posicionarNaEntrada(jogador, (int) jangadaX, AGUA + 6);
            return;
        }
    }

    private int centro(Player jogador) { return (int) jogador.getHitbox().getCenterX(); }

    void entrar(Player jogador, boolean chegandoDoRio) {
        nado.sair(jogador, AGUA);
        veioDoRio = chegandoDoRio;
        jangadaConstruida = null;
        aBordo = chegandoDoRio;
        jangadaX = chegandoDoRio ? largura / 2.0 : 0;
        impulso = 0;
        remo = 0;
        if (aBordo) CenarioDoAbrigo.posicionarNaEntrada(jogador, (int) jangadaX, AGUA + 6);
    }

    boolean mover(Player jogador) {
        nado.atualizarRespingos();
        if (aBordo) {
            if (remo > 0) remo--;
            jangadaX = Math.clamp(jangadaX + impulso, 241, largura - 241);
            if (jangadaConstruida != null) jangadaConstruida.setX((int) Math.round(jangadaX) - ProjetoJangada.LARGURA / 2);
            impulso *= .975;
            CenarioDoAbrigo.posicionarNaEntrada(jogador, (int) Math.round(jangadaX), AGUA + 6);
            return true;
        }
        if (nado.subindoAoApoio()) return true;
        int x = centro(jogador);
        if (leito.alturaEm(x) < FLUTUACAO
                || jogador.getHitbox().getMaxY() < FLUTUACAO && !nado.saltandoNaSuperficie()) {
            nado.sair(jogador, AGUA);
            return false;
        }
        nado.movimentar(jogador);
        return true;
    }

    boolean ajustar(Player jogador) {
        if (aBordo) return true;
        if (!nado.ativo()) return false;
        nado.ajustarProfundidade(jogador, AGUA, FLUTUACAO, leito.alturaEm(centro(jogador)));
        return true;
    }

    void entradaNaAgua(Player jogador, double pesAntes) {
        nado.registrarEntrada(jogador, pesAntes, AGUA, leito.alturaEm(centro(jogador)));
    }

    private boolean saidaDoRio() { return (ponte || veioDoRio) && Math.abs(jangadaX - largura / 2.0) <= 74; }

    boolean comando(Player jogador, Hotbar barra, boolean sair, List<PlataformaTiles> projetos) {
        if (sair) {
            if (!aBordo) return false;
            aBordo = false;
            CenarioDoAbrigo.posicionarNaEntrada(jogador, (int) jangadaX, FLUTUACAO);
            nado.movimentar(jogador);
            nado.saltarDaEscotilha();
            impulso = 0;
            if (jangadaConstruida != null) {
                jangadaConstruida = null;
                jangadaX = 0;
            }
            return true;
        }
        if (aBordo) {
            if (!jogador.left && !jogador.right && saidaDoRio()
                    && Game.sceneManager.getWorldMap().sairDeJangada(ponte)) return true;
            int sentido = jogador.left ? -1 : jogador.right ? 1 : jogador.direcaoAtual == jogador.esquerda ? -1 : 1;
            jogador.direcaoAtual = sentido < 0 ? jogador.esquerda : jogador.direita;
            impulso = 4.3 * sentido;
            remo = 22;
            return true;
        }
        var selecionado = barra.getItemSelecionado();
        int x = centro(jogador);
        double pes = jogador.getHitbox().getMaxY();
        boolean naMargemOuAgua = pes >= AGUA - 50 && pes <= FLUTUACAO + 15;
        if (!naMargemOuAgua || x < 180 || x > largura - 180 || jogador.temCargaQueImpedeNado()
                || !CenarioDoAbrigo.podeInteragir(jogador)) return false;
        jangadaConstruida = null;
        double distancia = 64;
        for (var bloco : projetos) {
            if (!(bloco instanceof ProjetoJangada jangada) || !jangada.estaPronta() || jangada.estaDestruido()
                    || jangada.estaQuebrando() || jangada.estaMarcadoParaDesmontar()) continue;
            double atual = Math.abs(jangada.getHitbox().getCenterX() - x);
            if (atual < distancia) {
                distancia = atual;
                jangadaConstruida = jangada;
            }
        }
        if (jangadaConstruida != null) {
            jangadaX = jangadaConstruida.getHitbox().getCenterX();
        } else if (jangadaX == 0 || Math.abs(jangadaX - x) > 63) {
            if (selecionado == null || selecionado.getTipo() != TipoItem.JANGADA) return false;
            jangadaX = Math.clamp(x, 241, largura - 241);
        }
        nado.sair(jogador, AGUA);
        aBordo = true;
        CenarioDoAbrigo.posicionarNaEntrada(jogador, (int) jangadaX, AGUA + 6);
        return true;
    }

    void desenharAgua(Graphics g) {
        g.setColor(new Color(0x347c93));
        g.fillRect(118, AGUA, largura - 236, FUNDO - AGUA);
        g.setColor(new Color(0x266075));
        g.fillRect(118, AGUA + 49, largura - 236, FUNDO - AGUA - 49);
        g.setColor(new Color(0x5e97a5));
        for (int x = 198; x < largura - 198; x += 47) {
            int y = AGUA + 18 + x % 21;
            g.fillRect(x, y, 12 + x % 7, 2);
        }
        g.setColor(new Color(0x3a737d));
        for (int x = 271; x < largura - 260; x += 51) {
            int y = AGUA + 70 + x % 36;
            g.fillRect(x, y, 3, 2);
            g.fillRect(x + 9, y + 7, 2, 2);
        }
        tiles.Mar.renderizarSuperficie(g, 118, AGUA, largura - 236, 24);
        var x = new int[]{0, 122, 292, largura - 292, largura - 122, largura, largura, 0};
        var y = new int[]{PISO, PISO, FUNDO, FUNDO, PISO, PISO, FUNDO + 54, FUNDO + 54};
        g.setColor(new Color(0x605344));
        g.fillPolygon(x, y, x.length);
        g.setColor(new Color(0x9a8759));
        g.drawPolyline(x, y, 6);
        g.setColor(new Color(0x698b58));
        g.fillRect(0, PISO - 3, 122, 5);
        g.fillRect(largura - 122, PISO - 3, 122, 5);
        for (int xMargem : new int[]{192, 205, largura - 208, largura - 195}) {
            int yMargem = Math.min(AGUA + 9, leito.alturaEm(xMargem));
            g.setColor(new Color(0x416c53));
            g.fillRect(xMargem, yMargem - 18, 2, 18);
            g.fillRect(xMargem + 4, yMargem - 12, 2, 12);
            g.setColor(new Color(0x927645));
            g.fillRect(xMargem - 1, yMargem - 20, 4, 6);
        }
        if (ponte) {
            g.setColor(new Color(0x61463b));
            for (int i = 160; i < largura - 130; i += 133) {
                g.fillRect(i, PISO - 25, 9, AGUA - PISO + 61);
            }
            g.fillRect(140, PISO - 22, largura - 280, 3);
            g.fillRect(140, PISO, largura - 280, 12);
            g.setColor(new Color(0xc38d5d));
            g.fillRect(140, PISO, largura - 280, 4);
        }
    }

    void desenharVeiculo(Graphics g, Player jogador) {
        if (jangadaX == 0) return;
        int x = (int) jangadaX;
        if (jangadaConstruida == null)
            SpritePixel.desenhar(g, ArteJangada.icone(), x - 38, AGUA - 2, 76, 26, null);
        if (!aBordo) return;
        int sentido = jogador.direcaoAtual == jogador.esquerda ? -1 : 1;
        int ponta = x + sentido * (remo > 10 ? 36 : 18);
        g.setColor(new Color(0x694a37));
        g.drawLine(x - sentido * 8, AGUA - 29, ponta, AGUA + 16);
        g.setColor(new Color(0xd7aa70));
        g.fillRect(ponta - 3, AGUA + 12, 7, 8);
        CenarioDoAbrigo.placa(g, saidaDoRio() ? "J  Entrar no rio  ·  K sair" : "A/D + J  Remar  ·  K sair", x, AGUA - 94);
    }

    void renderJogador(Graphics g, Player jogador) {
        if (nadando()) nado.render(g, jogador);
        else jogador.render(g);
        nado.renderRespingos(g);
        nado.renderFolego(g, jogador);
    }

    void renderHud(Graphics g, Player jogador) {
        if (nadando()) nado.renderProfundidadeCosteira(g, leito.alturaEm(centro(jogador)) - FLUTUACAO);
    }
}
