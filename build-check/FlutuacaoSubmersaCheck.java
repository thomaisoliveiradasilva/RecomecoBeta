package world;
import entidades.Player;
import graficos.Spritsheet;
import main.Game;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

public class FlutuacaoSubmersaCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        boolean[] usaSubmerso = {false};
        Player jogador = new Player(100, 100, 32, 64, null) {
            @Override public void renderNado(Graphics g, int tempo, int direcao, boolean mergulhando, boolean submerso, int ticks) {
                usaSubmerso[0] = submerso;
            }
        };
        var campo = Player.class.getDeclaredField("flutuacaoSubmersaSprites");
        campo.setAccessible(true);
        var quadros = (BufferedImage[]) campo.get(jogador);
        if (quadros.length != 6) throw new AssertionError("Seis quadros esperados");
        for (int i = 0; i < quadros.length; i++) {
            boolean visivel = false;
            for (int y = 0; y < 48; y++) for (int x = 0; x < 32; x++) {
                int pixel = quadros[i].getRGB(x, y);
                if (pixel != Game.sprite.spritsheet.getRGB(640 + i * 32 + x, 144 + y))
                    throw new AssertionError("Recorte incorreto " + i);
                if (pixel >>> 24 != 0) {
                    visivel = true;
                    if (y < 9) throw new AssertionError("A cabeça ultrapassa a superfície");
                }
            }
            if (!visivel) throw new AssertionError("Quadro vazio " + i);
        }
        var nado = new NadoCosteiro();
        for (double profundidade : new double[]{0, 27.9, 28, 80, 27.9, 0}) {
            nado.restaurarProfundidade(profundidade);
            nado.ajustarProfundidade(jogador, 200, 238, 400);
            nado.render(null, jogador);
            if (usaSubmerso[0] != (profundidade >= 28)) throw new AssertionError("Troca incorreta a " + profundidade);
        }
        System.out.println("OK: seis quadros da faixa nova e troca ao cruzar a superfície nos dois sentidos.");
    }
}
