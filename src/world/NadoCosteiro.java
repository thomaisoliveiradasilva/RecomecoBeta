package world;

import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;

final class NadoCosteiro {
    private static final int PROFUNDIDADE_MERGULHO = 44;
    private static final double VELOCIDADE_DESCIDA = 2.2;
    private static final double VELOCIDADE_SUBIDA = 2.4;
    private double profundidade;
    private double limiteMergulho;
    private boolean descendo;
    private boolean aguardandoSoltarCima;
    private int direcaoMergulho;
    private int tempoAnimacao;
    private int direcaoAnimacao;
    private boolean ativo;

    boolean ativo() { return ativo; }

    boolean mergulhando() { return descendo || profundidade > 0; }

    boolean podeSairDaAgua() { return !mergulhando() && !aguardandoSoltarCima; }

    void sair() {
        profundidade = 0;
        descendo = false;
        aguardandoSoltarCima = false;
        tempoAnimacao = 0;
        direcaoAnimacao = 0;
        ativo = false;
    }

    void movimentar(Player jogador) {
        int direcao = (jogador.right ? 1 : 0) - (jogador.left ? 1 : 0);
        boolean pediuMergulho = jogador.consumirPedidoPulo();
        if (!jogador.up) aguardandoSoltarCima = false;
        if (jogador.up && mergulhando()) {
            descendo = false;
            aguardandoSoltarCima = true;
        } else if (pediuMergulho && jogador.down && !jogador.up && !mergulhando()) {
            descendo = true;
            direcaoMergulho = direcao != 0 ? direcao : jogador.direcaoAtual == jogador.esquerda ? -1 : 1;
        }

        int deslocamento = direcao * 2;
        if (descendo && profundidade < PROFUNDIDADE_MERGULHO / 2.0)
            deslocamento = direcaoMergulho * 3;
        int sentido = Integer.signum(deslocamento);
        tempoAnimacao = ativo && sentido == direcaoAnimacao ? tempoAnimacao + 1 : 0;
        direcaoAnimacao = sentido;
        ativo = true;
        jogador.nadar(deslocamento);
    }

    void ajustarProfundidade(Player jogador, int pesNaSuperficie, int fundo) {
        Rectangle corpo = jogador.getHitbox();
        int offsetPes = (int) corpo.getMaxY() - jogador.getY();
        if (fundo < pesNaSuperficie) {
            // Na margem, o próximo passo deve partir já apoiado na rampa.
            jogador.setY(fundo - offsetPes);
            jogador.vy = 0;
            jogador.confirmarApoioPulo();
            sair();
            return;
        }
        limiteMergulho = Math.min(fundo - pesNaSuperficie, PROFUNDIDADE_MERGULHO);
        if (jogador.up && profundidade > 0) {
            profundidade = Math.max(0, profundidade - VELOCIDADE_SUBIDA);
        } else if (descendo) {
            profundidade += VELOCIDADE_DESCIDA;
        }
        profundidade = Math.min(profundidade, limiteMergulho);
        if (profundidade >= limiteMergulho) descendo = false;
        double destino = pesNaSuperficie + profundidade - offsetPes;
        jogador.vy = destino - jogador.getYPreciso();
        jogador.y = destino;
    }

    void render(Graphics g, Player jogador) {
        if (descendo) {
            double progresso = limiteMergulho > 0 ? profundidade / limiteMergulho : 0;
            jogador.renderMergulho(g, progresso, direcaoMergulho);
        } else if (mergulhando() && direcaoAnimacao == 0) {
            jogador.renderMergulho(g, 1, jogador.direcaoAtual == jogador.esquerda ? -1 : 1);
        } else {
            jogador.renderNado(g, tempoAnimacao, direcaoAnimacao);
        }
    }
}
