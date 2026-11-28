package construcao;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import items.ColetorItens;
import items.ItemColetavel;
import items.TipoItem;
import main.Game;

public class AnimacaoCorteSerra {

    // TEMPOS EM ATUALIZAÇÕES DO JOGO.
    private static final int TEMPO_BANCADA = 60;
    private static final int TEMPO_QUEDA = 24;

    // POSIÇÕES RELATIVAS AO SPRITE ORIGINAL DA SERRA.
    // AJUSTE ESTES VALORES PARA ALINHAR COM SUA ARTE.
    private static final int ALTURA_BANCADA = 9;
    private static final int POSICAO_LAMINA = 24;

    private final SerraCircular serra;
    private final TipoItem produto;

    // A MADEIRA VISUAL NÃO É UM ITEM COLETÁVEL.
    private final BufferedImage madeira =
            TipoItem.MADEIRA.getSprite();

    private final List<Estilhaco> estilhacos = new ArrayList<>();

    private int tempo;
    private boolean terminou;

    private int madeiraX;
    private int madeiraY;

    private final int larguraMadeira;
    private final int alturaMadeira;

    private final int inicioX;
    private final int saidaX;
    private final int bancadaY;
    private final int chaoY;

    public AnimacaoCorteSerra(
            SerraCircular serra,
            TipoItem produto,
            int larguraCenario) {

        this.serra = serra;
        this.produto = produto;

        larguraMadeira =
                (int) (madeira.getWidth() * Game.WORLD_SCALE);

        alturaMadeira =
                (int) (madeira.getHeight() * Game.WORLD_SCALE);

        // COMEÇA NA EXTREMIDADE ESQUERDA DA BANCADA.
        inicioX = serra.getX();

        // TERMINA ALÉM DA EXTREMIDADE DIREITA DA MÁQUINA.
        // CONSIDERA TAMBÉM A LARGURA DO PRODUTO FINAL.
        int larguraProduto =
                (int) (produto.getSprite().getWidth()
                        * Game.WORLD_SCALE);

        int maiorLargura = Math.max(
                larguraMadeira, larguraProduto);

        saidaX = Math.max(0, Math.min(
                serra.getX() + serra.getWidth() + 4,
                larguraCenario - maiorLargura));

        bancadaY = serra.getY()
                + (int) (ALTURA_BANCADA * Game.WORLD_SCALE);

        chaoY = serra.getY() + serra.getHeight();

        madeiraX = inicioX;
        madeiraY = bancadaY - alturaMadeira;
    }

    public boolean terminou() {
        return terminou;
    }

    public void tick(ColetorItens coletor) {
        if (terminou) {
            return;
        }

        tempo++;

        // ATUALIZA OS ESTILHAÇOS JÁ CRIADOS.
        for (Estilhaco estilhaco : estilhacos) {
            estilhaco.tick();
        }

        estilhacos.removeIf(Estilhaco::terminou);

        if (tempo <= TEMPO_BANCADA) {

            // MOVE A MADEIRA DA ESQUERDA PARA A DIREITA.
            double progresso =
                    (double) tempo / TEMPO_BANCADA;

            madeiraX = (int) Math.round(
                    inicioX + (saidaX - inicioX) * progresso);

            madeiraY = bancadaY - alturaMadeira;

            int laminaX = serra.getX()
                    + (int) (POSICAO_LAMINA * Game.WORLD_SCALE);

            // SOLTA ESTILHAÇOS SOMENTE QUANDO A MADEIRA
            // ESTÁ ATRAVESSANDO A POSIÇÃO DA LÂMINA.
            boolean passandoNaLamina =
                    madeiraX <= laminaX
                    && madeiraX + larguraMadeira >= laminaX;

            if (passandoNaLamina && tempo % 3 == 0) {
                for (int i = 0; i < 3; i++) {
                    estilhacos.add(
                            new Estilhaco(laminaX, bancadaY - 2));
                }
            }

        } else {

            double progresso = Math.min(
                    1.0,
                    (double) (tempo - TEMPO_BANCADA) / TEMPO_QUEDA);

            madeiraX = saidaX;

            double inicioY = bancadaY - alturaMadeira;
            double destinoY = chaoY - alturaMadeira;

            madeiraY = (int) Math.round(
                    inicioY + (destinoY - inicioY)
                    * progresso * progresso);

            if (tempo >= TEMPO_BANCADA + TEMPO_QUEDA) {
                ItemColetavel item =
                        new ItemColetavel(0, 0, produto);

                item.setX(saidaX);
                item.setY(Math.max(0, chaoY - item.getHeight()));

                coletor.adicionar(item);
                terminou = true;
            }
        }
    }

    public void render(Graphics g) {
        g.drawImage(
                madeira,
                madeiraX,
                madeiraY,
                larguraMadeira,
                alturaMadeira,
                null);

        for (Estilhaco estilhaco : estilhacos) {
            estilhaco.render(g);
        }
    }

    // CLASSE INTERNA: REPRESENTA UMA LASCA DE MADEIRA.
    private static class Estilhaco {

        private double x;
        private double y;
        private double vx;
        private double vy;
        private int idade;
        private final Color cor;

        Estilhaco(double x, double y) {
            this.x = x;
            this.y = y;

            ThreadLocalRandom random =
                    ThreadLocalRandom.current();

            vx = random.nextDouble(-1.8, 1.8);
            vy = random.nextDouble(-3.0, -1.0);

            cor = random.nextBoolean()
                    ? new Color(177, 122, 65)
                    : new Color(222, 177, 108);
        }

        void tick() {
            idade++;

            x += vx;
            y += vy;

            // GRAVIDADE DA LASCA.
            vy += 0.18;
        }

        boolean terminou() {
            return idade >= 24;
        }

        void render(Graphics g) {
            g.setColor(cor);

            g.fillRect(
                    (int) Math.round(x),
                    (int) Math.round(y),
                    3,
                    2);
        }
    }
}