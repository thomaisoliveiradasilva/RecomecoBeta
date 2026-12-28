import entidades.Player;
import graficos.Spritsheet;
import main.Game;
import java.awt.image.BufferedImage;

public class NadoSubmersoDirecaoCheck {
    static BufferedImage render(Player jogador, int direcao, boolean submerso) {
        var tela = new BufferedImage(320, 320, BufferedImage.TYPE_INT_ARGB);
        var g = tela.createGraphics();
        jogador.renderNado(g, 14, direcao, true, submerso, 28);
        g.dispose();
        return tela;
    }
    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 100, 32, 64, null);
        jogador.direcaoAtual = jogador.direita;
        var parada = render(jogador, 0, true);
        var direita = render(jogador, 1, true);
        var esquerda = render(jogador, -1, true);
        var superficie = render(jogador, 1, false);
        int centro = (int) jogador.getHitbox().getCenterX();
        boolean arteDiferente = false;
        for (int x = centro - 32; x < centro + 32; x++) for (int y = 0; y < 320; y++) {
            if (parada.getRGB(x, y) != direita.getRGB(x, y)
                    || direita.getRGB(x, y) != esquerda.getRGB(2 * centro - x - 1, y))
                throw new AssertionError("A arte submersa deve ser a mesma e espelhada");
            if (direita.getRGB(x, y) != superficie.getRGB(x, y)) arteDiferente = true;
        }
        if (!arteDiferente) throw new AssertionError("O nado na superfície perdeu a arte original");
        System.out.println("OK: flutuação submersa parada e em movimento, espelhada à esquerda.");
    }
}
