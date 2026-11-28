import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import world.*;

/** Captura os cenários sem abrir janela, usando a escala real do jogo. */
public class WorldEngineCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player = new Player(40, 100, 16, 32, Game.sprite.getSprite(112,64,16,32));
        Hotbar hotbar = new Hotbar();
        Game.sceneManager = new SceneManager(Game.player, hotbar);
        File output = new File(args[0]);
        output.mkdirs();
        for (String name : new String[]{"praiaPequena", "praiaCoqueiral", "pontaDePedra", "forestBambu", "pier"}) {
            Field field = SceneManager.class.getDeclaredField(name);
            field.setAccessible(true);
            Scene scene = (Scene) field.get(Game.sceneManager);
            BufferedImage image = new BufferedImage(1500,850,BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            graphics.scale(2.5,2.5);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            scene.render(graphics);
            graphics.dispose();
            ImageIO.write(image,"png",new File(output,name+".png"));
        }
        audios.Audio.fechar();
        System.out.println("OK: cinco cenários renderizados sem janela.");
    }
}
