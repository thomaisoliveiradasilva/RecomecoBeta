package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

import audios.Audio;
import engine.GameLoop;
import entidades.Player;
import main.Game;

final class NadoCosteiro {
    static void conterPassoNaBordaDoTablado(Player jogador, Rectangle antes, int piso, int borda, boolean marAEsquerda) {
        Rectangle corpo = jogador.getHitbox();
        if (antes.getMaxY() != piso || corpo.getMaxY() != piso || jogador.getVy() < 0
                || jogador.deveIgnorarApoio(piso)) return;
        int centroAntes = (int) antes.getCenterX();
        int centroAgora = (int) corpo.getCenterX();
        boolean atravessou = marAEsquerda ? centroAntes >= borda && centroAgora < borda
                : centroAntes <= borda && centroAgora > borda;
        if (atravessou) jogador.setX(jogador.getX() + borda - centroAgora);
    }

    private static final int FOLEGO_MAXIMO = 40 * GameLoop.FREQUENCIA;
    private static final int ALTURA_CABECA = 66;
    private static final int LARGURA_BARRA = 38;
    private static final Color FUNDO_BARRA = new Color(0x202a34);
    private static final Color BORDA_BARRA = new Color(0xdbe5ed);
    private static final Color FOLEGO_NORMAL = new Color(0x68dba8);
    private static final Color FOLEGO_BAIXO = new Color(0xffd050);
    private static final Color FOLEGO_CRITICO = new Color(0xf45c52);
    private static final double VELOCIDADE_DESCIDA = 2.2;
    private static final double VELOCIDADE_SUBIDA = 2.4;
    private static final int TICKS_POR_QUADRO_NADO = 28;
    private static final int DESNIVEL_PASSO_NO_FUNDO = 2;
    private double profundidade;
    private boolean descendo;
    private boolean aguardandoSoltarCima;
    private boolean subidaForcada;
    private boolean aguardandoSoltarBaixo;
    private boolean baixoAnterior;
    private int tempoSomMergulho;
    private int folego = FOLEGO_MAXIMO;
    private boolean submerso;
    private boolean noFundo;
    private int impulsoPulo;
    private int tempoNaAgua;
    private int tempoAnimacao;
    private int direcaoAnimacao;
    private boolean ativo;
    private double alturaSaltoNaAgua;
    private double velocidadeSaltoNaAgua;
    private static final int DURACAO_ESCALADA = 34;
    private record Subida(double x, double y, int destinoX, int destinoY) {}
    private Subida subida;
    private int tempoSubida;
    private final RespingosAgua respingos = new RespingosAgua();

    boolean ativo() { return ativo; }
    boolean submerso() { return submerso; }
    double profundidade() { return profundidade; }

    void restaurarProfundidade(double valor) {
        profundidade = Math.clamp(valor, 0, OceanoProfundo.MAXIMO);
        ativo = true;
    }

    boolean mergulhando() { return descendo || profundidade > 0; }

    boolean saltandoNaSuperficie() { return velocidadeSaltoNaAgua != 0 || alturaSaltoNaAgua > 0; }
    boolean subindoAoApoio() { return subida != null; }

    boolean podeSairDaAgua() {
        return !mergulhando() && !aguardandoSoltarCima && !saltandoNaSuperficie() && !subindoAoApoio();
    }

    boolean querSubirAoApoio(Player jogador, int pesNaSuperficie) {
        return jogador.up && !jogador.temCargaQueImpedeNado() && podeSairDaAgua()
                && jogador.getHitbox().getMaxY() <= pesNaSuperficie + 10 && CenarioDoAbrigo.podeInteragir(jogador);
    }

    void subirAoApoio(Player jogador, int x, int piso) {
        Rectangle corpo = jogador.getHitbox();
        int destinoX = jogador.getX() + x - (int) corpo.getCenterX();
        int destinoY = jogador.getY() + piso - (int) corpo.getMaxY();
        subida = new Subida(jogador.getXPreciso(), jogador.getYPreciso(), destinoX, destinoY);
        tempoSubida = 0;
        ativo = true;
        jogador.movimentacao = 0;
        Audio.atualizarSomNado(false);
    }

    private void avancarSubida(Player jogador, int superficie) {
        jogador.consumirPedidoPulo();
        double progresso = ++tempoSubida / (double) DURACAO_ESCALADA;
        double vertical = Math.min(1, progresso / .86);
        double horizontal = Math.clamp((progresso - .43) / .53, 0, 1);
        jogador.y = subida.y() + (subida.destinoY() - subida.y()) * suavizar(vertical);
        jogador.setX((int) Math.round(subida.x() + (subida.destinoX() - subida.x()) * suavizar(horizontal)));
        jogador.vy = -1;
        if (tempoSubida >= DURACAO_ESCALADA) {
            if (subida.destinoX() != (int) subida.x())
                jogador.direcaoAtual = subida.destinoX() > subida.x() ? jogador.direita : jogador.esquerda;
            jogador.confirmarApoioPulo();
            jogador.vy = 0;
            sair(jogador, superficie);
        }
    }

    private static double suavizar(double progresso) {
        return progresso * progresso * (3 - 2 * progresso);
    }

    void sair(Player jogador, int superficie) {
        if (!ativo) return;
        jogador.iniciarSaidaDaAgua(noFundo);
        if (submerso) respingos.criar(jogador.getHitbox().getCenterX(), superficie, false);
        Audio.pararSonsDeNado();
        profundidade = 0;
        subida = null;
        tempoSubida = 0;
        alturaSaltoNaAgua = velocidadeSaltoNaAgua = 0;
        descendo = false;
        aguardandoSoltarCima = false;
        aguardandoSoltarBaixo = false;
        baixoAnterior = false;
        tempoSomMergulho = 0;
        subidaForcada = false;
        submerso = false;
        noFundo = false;
        impulsoPulo = 0;
        tempoNaAgua = 0;
        folego = FOLEGO_MAXIMO;
        tempoAnimacao = 0;
        direcaoAnimacao = 0;
        ativo = false;
    }

    void iniciarDescida() {
        descendo = true;
    }

    void saltarDaEscotilha() {
        descendo = false;
        alturaSaltoNaAgua = 34;
        velocidadeSaltoNaAgua = 4.3;
    }

    void movimentar(Player jogador) {
        movimentar(jogador, true);
    }

    void movimentar(Player jogador, boolean permitePulo) {
        boolean pediuPulo = jogador.consumirPedidoPulo();
        boolean comCarga = jogador.temCargaQueImpedeNado();
        if (pediuPulo && permitePulo && !comCarga && !jogador.pegando && !jogador.colocando
                && !jogador.pegandoItem && !jogador.estaUsandoFerramenta()) {
            if (noFundo) {
                impulsoPulo = 16;
                noFundo = false;
                descendo = false;
            } else if (ativo && !mergulhando() && !jogador.down && !saltandoNaSuperficie()) {
                velocidadeSaltoNaAgua = 3.3;
            }
        }
        if (!jogador.up) aguardandoSoltarCima = false;
        if (!jogador.down && !subidaForcada) aguardandoSoltarBaixo = false;
        if (comCarga) {
            impulsoPulo = 0;
            descendo = !noFundo;
        } else if (jogador.up && mergulhando()) {
            descendo = false;
            aguardandoSoltarCima = true;
        } else if (jogador.down && !jogador.up && !subidaForcada && !aguardandoSoltarBaixo
                && impulsoPulo == 0 && !saltandoNaSuperficie()) {
            descendo = true;
        }

        boolean apoiado = noFundo && (comCarga || !jogador.up && !subidaForcada);
        double xAntes = jogador.getXPreciso();
        jogador.nadar(apoiado, ++tempoNaAgua % 2 == 0);
        int sentido = (int) Math.signum(jogador.getXPreciso() - xAntes);
        tempoAnimacao = ativo && sentido == direcaoAnimacao ? tempoAnimacao + 1 : 0;
        direcaoAnimacao = sentido;
        if (!ativo) Audio.tocarEntradaNaAgua();
        ativo = true;
    }

    void ajustarProfundidade(Player jogador, int superficie, int pesNaSuperficie, int fundo) {
        ajustarProfundidade(jogador, superficie, pesNaSuperficie, fundo, false);
    }

    void ajustarProfundidade(Player jogador, int superficie, int pesNaSuperficie, int fundo,
            boolean respiracaoProtegida) {
        if (subindoAoApoio()) {
            avancarSubida(jogador, superficie);
            return;
        }
        Rectangle corpo = jogador.getHitbox();
        int offsetPes = (int) corpo.getMaxY() - jogador.getY();
        if (fundo < pesNaSuperficie) {
            // Na margem, o próximo passo deve partir já apoiado na rampa.
            jogador.setY(fundo - offsetPes);
            jogador.vy = 0;
            jogador.confirmarApoioPulo();
            sair(jogador, superficie);
            return;
        }
        if (saltandoNaSuperficie()) {
            alturaSaltoNaAgua += velocidadeSaltoNaAgua;
            velocidadeSaltoNaAgua -= 0.27;
            if (alturaSaltoNaAgua <= 0) {
                alturaSaltoNaAgua = velocidadeSaltoNaAgua = 0;
                respingos.criar(corpo.getCenterX(), superficie, false);
            }
            double destino = pesNaSuperficie - alturaSaltoNaAgua - offsetPes;
            jogador.vy = destino - jogador.getYPreciso();
            jogador.y = destino;
            Audio.atualizarSomNado(false);
            return;
        }
        int limiteMergulho = fundo - pesNaSuperficie;
        if (descendo && jogador.down && !baixoAnterior && profundidade == 0 && limiteMergulho > 0) {
            Audio.tocarNadoBreve();
            tempoSomMergulho = GameLoop.FREQUENCIA;
        }
        baixoAnterior = jogador.down;
        if (!jogador.temCargaQueImpedeNado() && (jogador.up || subidaForcada || impulsoPulo > 0) && profundidade > 0) {
            profundidade = Math.max(0, profundidade - VELOCIDADE_SUBIDA);
            if (impulsoPulo > 0) impulsoPulo--;
        } else if (noFundo && limiteMergulho - profundidade <= DESNIVEL_PASSO_NO_FUNDO) {
            profundidade = limiteMergulho;
        } else if (descendo) {
            profundidade += VELOCIDADE_DESCIDA;
        }
        profundidade = Math.min(profundidade, limiteMergulho);
        if (profundidade >= limiteMergulho) descendo = false;
        if (profundidade == 0) {
            subidaForcada = false;
            impulsoPulo = 0;
        }
        noFundo = profundidade == limiteMergulho;
        double destino = pesNaSuperficie + profundidade - offsetPes;
        jogador.vy = destino - jogador.getYPreciso();
        jogador.y = destino;

        boolean antesSubmerso = submerso;
        submerso = pesNaSuperficie + profundidade - ALTURA_CABECA >= superficie;
        if (antesSubmerso && !submerso) {
            respingos.criar(corpo.getCenterX(), superficie, false);
            Audio.tocarNadoBreve();
            tempoSomMergulho = GameLoop.FREQUENCIA;
        }
        Audio.atualizarSomNado(profundidade == 0 && direcaoAnimacao != 0 && tempoSomMergulho == 0);
        if (tempoSomMergulho > 0) tempoSomMergulho--;
        if (!submerso || respiracaoProtegida) {
            folego = FOLEGO_MAXIMO;
        } else if (folego > 0 && --folego == 0) {
            Audio.tocarCancelar();
            descendo = false;
            subidaForcada = true;
            aguardandoSoltarBaixo = true;
        }
    }

    void voltarAProfundidadeSegura(Player jogador, int pesNaSuperficie, int destino) {
        int offsetPes = (int) jogador.getHitbox().getMaxY() - jogador.getY();
        profundidade = destino;
        descendo = false;
        noFundo = false;
        impulsoPulo = 0;
        aguardandoSoltarBaixo = true;
        jogador.setY(pesNaSuperficie + destino - offsetPes);
        jogador.vy = 0;
    }

    void render(Graphics g, Player jogador) {
        if (subindoAoApoio()) jogador.renderEscaladaDaAgua(g, tempoSubida, tempoSubida >= DURACAO_ESCALADA - 5);
        else if (noFundo || jogador.temCargaQueImpedeNado()) jogador.render(g);
        else jogador.renderNado(g, tempoAnimacao, direcaoAnimacao, mergulhando() || saltandoNaSuperficie(),
                submerso, TICKS_POR_QUADRO_NADO);
    }

    void atualizarRespingos() { respingos.tick(); }

    void registrarEntrada(Player jogador, double pesAntes, int superficie, int fundo) {
        if (fundo > superficie + 12 && pesAntes < superficie && jogador.getHitbox().getMaxY() >= superficie
                && jogador.getVy() >= 2) {
            respingos.criar(jogador.getHitbox().getCenterX(), superficie, true);
        }
    }

    void renderProfundidadeCosteira(Graphics g, int profundidadeDoFundo) {
        if (!submerso) return;
        int fundo = Math.max(1, Math.min(199, profundidadeDoFundo / 2));
        int atual = (int) (fundo * profundidade / Math.max(1, profundidadeDoFundo));
        OceanoProfundo.desenharHud(g, atual, fundo, fundo);
    }

    void renderRespingos(Graphics g) { respingos.render(g); }

    void renderFolego(Graphics g, Player jogador) {
        if (!submerso) return;
        Rectangle corpo = jogador.getHitbox();
        int x = (int) Math.round(Game.getJogadorVisualX(jogador) + corpo.getCenterX() - jogador.getX())
                - LARGURA_BARRA / 2;
        int y = (int) Math.round(Game.getJogadorVisualY(jogador) + corpo.getMaxY() - jogador.getY())
                - ALTURA_CABECA - 12;
        g.setColor(FUNDO_BARRA);
        g.fillRect(x, y, LARGURA_BARRA, 7);
        g.setColor(BORDA_BARRA);
        g.drawRect(x, y, LARGURA_BARRA - 1, 6);
        g.setColor(folego <= FOLEGO_MAXIMO / 10 ? FOLEGO_CRITICO
                : folego <= FOLEGO_MAXIMO * 6 / 10 ? FOLEGO_BAIXO : FOLEGO_NORMAL);
        int preenchimento = (int) Math.ceil((LARGURA_BARRA - 4) * (double) folego / FOLEGO_MAXIMO);
        g.fillRect(x + 2, y + 2, preenchimento, 3);
    }
}
