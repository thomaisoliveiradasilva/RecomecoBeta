import javax.imageio.ImageIO;
public class ResourceStartupCheck {
    public static void main(String[] args) throws Exception {
        var imagem = ResourceStartupCheck.class.getResource("/res/Spritesheetudo1.0.png");
        System.out.println("Recurso inicial: " + imagem);
        ImageIO.read(imagem);
    }
}
