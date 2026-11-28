package graficos;
import java.awt.image.BufferedImage;

/** Ícone do inventário e animação da tocha colocada no cenário. */
public final class ArteTocha {
    public static final BufferedImage IMAGEM = new Spritsheet("/res/icones/todos os icones do menu .png")
            .getSprite(96,64,16,16);
    public static final int TOTAL_FRAMES = 10;
    private static final BufferedImage[] FRAMES = carregarFrames();
    public static final BufferedImage SEM_CHAMA = desenharSemChama();
    public static final BufferedImage ICONE_APAGADO = reduzirSemChama();
    private static BufferedImage[] carregarFrames() {
        var folha=new Spritsheet("/res/objetos/tocha-Sheet.png");
        var frames=new BufferedImage[TOTAL_FRAMES];
        for(int i=0;i<frames.length;i++)frames[i]=folha.getSprite(i*16,0,16,32);
        return frames;
    }
    public static BufferedImage getFrame(int indice) { return FRAMES[Math.floorMod(indice,TOTAL_FRAMES)]; }

    private static BufferedImage desenharSemChama() {
        BufferedImage imagem = new BufferedImage(16, 32, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        g.drawImage(FRAMES[0].getSubimage(0, 10, 16, 22), 0, 10, null);
        g.dispose();
        return imagem;
    }

    private static BufferedImage reduzirSemChama() {
        BufferedImage imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        g.drawImage(SEM_CHAMA, 0, 0, 16, 16, null);
        g.dispose();
        return imagem;
    }

    private ArteTocha() {}
}
