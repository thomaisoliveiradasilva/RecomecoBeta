package world;

import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;

final class NadoCosteiro {
    private static final int DURACAO_MERGULHO = 28;
    private static final int PROFUNDIDADE_MERGULHO = 30;
    private int passoMergulho;
    private int direcaoMergulho;
    private int tempoAnimacao;
    private int direcaoAnimacao;
    private boolean ativo;

    boolean ativo() { return ativo; }

    boolean mergulhando() { return passoMergulho > 0; }

    void sair() {
        passoMergulho = 0;
        tempoAnimacao = 0;
        direcaoAnimacao = 0;
        ativo = false;
    }

    void movimentar(Player jogador) {
        int direcao = (jogador.right ? 1 : 0) - (jogador.left ? 1 : 0);
        boolean pediuMergulho = jogador.consumirPedidoPulo();
        if (mergulhando()) {
            if (++passoMergulho >= DURACAO_MERGULHO) passoMergulho = 0;
        } else if (pediuMergulho) {
            passoMergulho = 1;
            direcaoMergulho = direcao != 0 ? direcao : jogador.direcaoAtual == jogador.esquerda ? -1 : 1;
        }

        int deslocamento = direcao * 2;
        if (mergulhando() && passoMergulho <= DURACAO_MERGULHO / 2)
            deslocamento = direcaoMergulho * 3;
        int sentido = Integer.signum(deslocamento);
        tempoAnimacao = ativo && sentido == direcaoAnimacao ? tempoAnimacao + 1 : 0;
        direcaoAnimacao = sentido;
        ativo = true;
        jogador.nadar(deslocamento);
    }

    void ajustarProfundidade(Player jogador, int pesNaSuperficie, int fundo) {
        Rectangle corpo = jogador.getHitbox();
        double profundidade = PROFUNDIDADE_MERGULHO * Math.sin(Math.PI * passoMergulho / DURACAO_MERGULHO);
        int offsetPes = (int) corpo.getMaxY() - jogador.getY();
        double destino = Math.min(fundo, pesNaSuperficie + profundidade) - offsetPes;
        jogador.vy = destino - jogador.getYPreciso();
        jogador.y = destino;
    }

    void render(Graphics g, Player jogador) {
        if (mergulhando()) {
            double progresso = (passoMergulho - 1.0) / (DURACAO_MERGULHO - 2);
            jogador.renderMergulho(g, progresso, direcaoMergulho);
        } else {
            jogador.renderNado(g, tempoAnimacao, direcaoAnimacao);
        }
    }
}
