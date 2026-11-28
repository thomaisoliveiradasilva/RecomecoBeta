import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import engine.MovimentoVisual;
import entidades.Player;
import main.Game;
import veiculos.Carroca;

public class CarrocasEngatadasSuavesCheck {
    static Field campo(Class<?> tipo, String nome) throws Exception {
        Field f = tipo.getDeclaredField(nome);
        f.setAccessible(true);
        return f;
    }

    public static void main(String[] args) throws Exception {
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(900, 200, 16, 32, null);
        Carroca[] fila = new Carroca[5];
        for (int i = 0; i < fila.length; i++) {
            fila[i] = new Carroca(740 - i * 145, 200);
            if (i > 0) {
                campo(Carroca.class, "carrocaDaFrente").set(fila[i], fila[i - 1]);
                campo(Carroca.class, "carrocaDeTras").set(fila[i - 1], fila[i]);
            }
        }
        campo(Carroca.class, "condutor").set(fila[0], jogador);
        MovimentoVisual movimento = (MovimentoVisual) campo(Game.class, "movimentoJogador").get(null);
        Field alpha = campo(Game.class, "fracaoVisual");
        Method desenho = Carroca.class.getDeclaredMethod("desenhoInterpolado", Graphics.class);
        desenho.setAccessible(true);
        BufferedImage imagem = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        int verificacoes = 0;
        for (double passo : new double[] {-3, 3}) {
            jogador.setX(900);
            movimento.registrar(null, 900, 200);
            jogador.setX(900 + (int) passo);
            movimento.registrar(null, jogador.getXPreciso(), 200);
            for (double escala : new double[] {1, 1.5, 2, 2.5, 3}) {
                for (double fracao : new double[] {0, .25, .5, .75, 1}) {
                    alpha.setDouble(null, fracao);
                    Graphics2D g = imagem.createGraphics();
                    g.scale(escala, escala);
                    g.translate(-123.125, 0);
                    Graphics2D primeiro = (Graphics2D) desenho.invoke(fila[0], g);
                    double esperado = primeiro.getTransform().getTranslateX();
                    primeiro.dispose();
                    for (Carroca carroca : fila) {
                        int xAntes = carroca.getX();
                        Graphics2D atual = (Graphics2D) desenho.invoke(carroca, g);
                        if (Math.abs(atual.getTransform().getTranslateX() - esperado) > .000001)
                            throw new AssertionError("Engate oscilou durante interpolacao");
                        if (carroca.getX() != xAntes)
                            throw new AssertionError("Desenho alterou a fisica");
                        atual.dispose();
                        verificacoes++;
                    }
                    g.dispose();
                }
            }
        }
        alpha.setDouble(null, 1);
        System.out.println("OK: " + verificacoes + " verificacoes de interpolacao da fila.");
    }
}
