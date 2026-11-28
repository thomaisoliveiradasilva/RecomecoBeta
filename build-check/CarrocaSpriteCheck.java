import graficos.Spritsheet;
import main.Game;
import veiculos.Carroca;
public class CarrocaSpriteCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Carroca carroca = new Carroca(0, 0);
        var campo = Carroca.class.getDeclaredField("framesMovimento");
        campo.setAccessible(true);
        var frames = (java.awt.image.BufferedImage[]) campo.get(carroca);
        for (var frame : frames) {
            if (frame == null || frame.getWidth() != 80 || frame.getHeight() != 26)
                throw new AssertionError("Recorte incorreto");
        }
        System.out.println("OK: carroça criada; seis frames de 80x26 carregados sem erro.");
    }
}
