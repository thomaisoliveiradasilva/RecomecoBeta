package plataformas;

import entidades.Player;
import java.awt.Rectangle;
import world.Scene;

/** Piso sólido usado pelos blocos construídos, sem aberturas automáticas. */
public final class PlataformaAndar extends Plataforma {
    private final boolean noSubsolo;

    public PlataformaAndar(int x, int y, int largura, int altura, Scene cena) {
        super(x, y, largura, altura);
        noSubsolo = cena instanceof world.Subsolo;
    }

    public boolean estaNoSubsolo() { return noSubsolo; }

    public void atualizarPosicao(int novoX, int novoY) {
        x = novoX;
        y = novoY;
    }

    public boolean permitePassagem(Player jogador) { return false; }
    public boolean permitePassagem(Rectangle corpo) { return false; }
    public java.util.List<Rectangle> getAberturas() { return java.util.List.of(); }
}
