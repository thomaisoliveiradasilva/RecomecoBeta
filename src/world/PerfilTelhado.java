package world;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import entidades.Player;
import main.Game;

/** Bordas superior e inferior do telhado, em pixels do sprite. */
public final class PerfilTelhado {
    private final int[] cima;
    private final int[] baixo;

    public PerfilTelhado(BufferedImage imagem, int primeiraLinha, int limite) {
        cima = new int[imagem.getWidth()];
        baixo = new int[imagem.getWidth()];
        Arrays.fill(cima, -1);
        Arrays.fill(baixo, -1);
        for (int x = 0; x < cima.length; x++) {
            for (int y = primeiraLinha; y < limite; y++) {
                if ((imagem.getRGB(x, y) >>> 24) == 0) continue;
                if (cima[x] < 0) cima[x] = y;
                baixo[x] = y + 1;
            }
        }
    }

    void cobrir(java.util.List<Rectangle> tetos,int x,int y){
        int inicio=0;
        while(inicio<cima.length){
            int fim=inicio+1;
            while(fim<cima.length && cima[fim]==cima[inicio])fim++;
            if(cima[inicio]>=0)tetos.add(new Rectangle(x+(int)(inicio*Game.WORLD_SCALE),
                    y+(int)(cima[inicio]*Game.WORLD_SCALE),(int)(fim*Game.WORLD_SCALE)-(int)(inicio*Game.WORLD_SCALE),1));
            inicio=fim;
        }
    }

    void colidir(Player jogador, Rectangle pesAnteriores, double yAnterior, int x, int y) {
        if (jogador.estaNaEscada()) return;
        Rectangle pes = jogador.getHitbox();
        if (jogador.getVy() < 0) {
            colidirCabeca(jogador, pes, yAnterior, x, y);
            return;
        }

        int topo = altura(cima, pes.getCenterX() - x);
        if (topo < 0) return;
        int superficie = y + topo;
        int topoAnterior = altura(cima, pesAnteriores.getCenterX() - x);
        double baseAnterior = yAnterior + pesAnteriores.getMaxY() - (int) yAnterior;
        int offsetPes = (int) (pes.getMaxY() - jogador.getY());
        double baseAtual = jogador.getYPreciso() + offsetPes;
        boolean seguindoEncosta = topoAnterior >= 0 && Math.abs(baseAnterior - y - topoAnterior) <= 1
                && Math.abs(topo - topoAnterior) <= 12;
        if (!seguindoEncosta && (baseAnterior > superficie + 1 || baseAtual < superficie)) return;

        jogador.setY(superficie - offsetPes);
        jogador.vy = 0;
        jogador.confirmarApoioPulo();
    }

    private void colidirCabeca(Player jogador, Rectangle pes, double yAnterior, int x, int y) {
        // A cabeça começa abaixo da margem transparente do sprite e é mais estreita que o corpo.
        int offset = jogador.getOffsetTopoColisaoSolida() + (int) (2 * Game.WORLD_SCALE);
        double topoAntes = yAnterior + offset;
        double topoAgora = jogador.getYPreciso() + offset;
        int metade = (int) (3 * Game.WORLD_SCALE);
        int centro = (int) Math.round(pes.getCenterX());
        int batente = Integer.MIN_VALUE;
        for (int coluna = centro - metade; coluna <= centro + metade; coluna++) {
            int fundo = altura(baixo, coluna - x);
            if (fundo < 0) continue;
            int superficie = y + fundo;
            if (topoAntes >= superficie - 1 && topoAgora < superficie) batente = Math.max(batente, superficie);
        }
        if (batente != Integer.MIN_VALUE) {
            jogador.setY(batente - offset);
            jogador.vy = 0;
        }
    }

    private int altura(int[] perfil, double x) {
        int coluna = (int) Math.floor(x / Game.WORLD_SCALE);
        if (coluna < 0 || coluna >= perfil.length || perfil[coluna] < 0) return -1;
        return (int) (perfil[coluna] * Game.WORLD_SCALE);
    }
}
