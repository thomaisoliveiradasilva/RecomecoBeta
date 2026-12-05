package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

import entidades.Player;
import plataformas.PlataformaAndar;

final class PassagemSecreta {
    private static final int ALTURA_ABERTURA = 34;
    private static final int TOPO_PAREDE = -512;
    private final int piso;
    private final Rectangle sala;
    private final Rectangle entrada;
    private final PlataformaAndar teto;

    PassagemSecreta(Scene cena, int xSala, int larguraSala, int xEntrada, int larguraEntrada, int piso) {
        this.piso = piso;
        this.sala = new Rectangle(xSala, piso - 148, larguraSala, 148);
        this.entrada = new Rectangle(xEntrada, piso - ALTURA_ABERTURA, larguraEntrada, ALTURA_ABERTURA);
        this.teto = new PlataformaAndar(entrada.x, TOPO_PAREDE, entrada.width, entrada.y - TOPO_PAREDE, cena);
    }

    PlataformaAndar getTeto() { return teto; }

    void desenhar(Graphics g, Player jogador) {
        desenhar(g, jogador, null);
    }

    void desenhar(Graphics g, Player jogador, Color rocha) {
        boolean dentro = sala.contains(jogador.getHitbox().getCenterX(), jogador.getHitbox().getCenterY());
        g.setColor(rocha == null ? (dentro ? new Color(66, 65, 78) : Color.BLACK)
                : (dentro ? rocha.brighter() : rocha));
        g.fillRect(sala.x, sala.y, sala.width, sala.height);
        g.setColor(rocha == null ? new Color(26, 25, 35) : rocha);
        g.fillRect(entrada.x, sala.y, entrada.width, entrada.y - sala.y);
        g.setColor(rocha == null ? (dentro ? new Color(71, 74, 89) : Color.BLACK) : rocha.darker());
        g.fillRect(entrada.x, entrada.y, entrada.width, entrada.height);
        g.setColor(new Color(86, 88, 101));
        g.fillRect(entrada.x, entrada.y - 4, entrada.width, 4);
        g.fillRect(entrada.x, piso - 2, entrada.width, 2);

        if (dentro) {
            g.setColor(new Color(112, 112, 124));
            g.fillRect(sala.x + 2, sala.y, sala.width - 4, 5);
            g.fillRect(sala.x + 2, piso - 4, sala.width - 4, 4);
            for (int x = sala.x + 19; x < sala.getMaxX() - 12; x += 34)
                g.fillRect(x, sala.y + 14, 2, 104);
            g.setColor(new Color(255, 223, 143));
            g.fillRect((int) sala.getCenterX() - 5, sala.y + 19, 10, 14);
        }
    }
}
