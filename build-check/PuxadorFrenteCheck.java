import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import objetos.Objeto;
import veiculos.Carroca;

public class PuxadorFrenteCheck extends CargaOmbroCheck {
    public static void main(String[] args) throws Exception {
        main.Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png"); Carroca c=new Carroca(10,10);
        BufferedImage[] frames=(BufferedImage[])campo(Carroca.class,"framesMovimento").get(c);
        for (BufferedImage frame : frames) {
            campo(entidades.Entity.class,"sprite").set(c,frame);
            campo(Carroca.class,"condutor").set(c,jogador());
            BufferedImage fundo=new BufferedImage(200,90,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=fundo.createGraphics();c.renderizarPuxadorNaFrente(g);g.dispose();
            int pixels=0;
            for(int y=0;y<90;y++)for(int x=0;x<200;x++) {
                int cor=fundo.getRGB(x,y);
                if((cor>>>24)!=0) {
                    pixels++;
                    check(x>=142 && x<170 && y>=10 && y<62,"Puxador redesenhou corpo/carga");
                    check(cor==frame.getRGB((x-10)/2,(y-10)/2),"Puxador fora de alinhamento com frame");
                }
            }
            check(pixels>0,"Puxador desapareceu");
        }
        campo(Carroca.class,"condutor").set(c,null);
        BufferedImage imagem=new BufferedImage(200,90,BufferedImage.TYPE_INT_ARGB);
        Graphics2D g=imagem.createGraphics();c.renderizarPuxadorNaFrente(g);g.dispose();
        for(int y=0;y<90;y++)for(int x=0;x<200;x++) if(imagem.getRGB(x,y)!=0)throw new AssertionError("Puxador sobreposto sem condutor");
        System.out.println("PASS: recorte e alinhamento nos seis frames; camada desativada sem condutor.");
    }
}


