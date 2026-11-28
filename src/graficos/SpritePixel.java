package graficos;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.ImageObserver;


public final class SpritePixel {
    private SpritePixel() {}

    public static boolean desenhar(Graphics g, Image imagem,
            int x, int y, ImageObserver observador) {
        if (imagem == null) return false;
        return desenhar(g, imagem, x, y, imagem.getWidth(observador),
                imagem.getHeight(observador), observador);
    }

    public static boolean desenhar(Graphics g, Image imagem,
            int x, int y, int largura, int altura, ImageObserver observador) {
        if (imagem == null) return false;
        int origemLargura = imagem.getWidth(observador);
        int origemAltura = imagem.getHeight(observador);
        if (origemLargura <= 0 || origemAltura <= 0) return false;
        return desenhar(g, imagem, x, y, x + largura, y + altura,
                0, 0, origemLargura, origemAltura, observador);
    }

    public static boolean desenhar(Graphics g, Image imagem,
            int destinoX1, int destinoY1, int destinoX2, int destinoY2,
            int origemX1, int origemY1, int origemX2, int origemY2,
            ImageObserver observador) {
        if (imagem == null) return false;
        int esquerda = Math.min(destinoX1, destinoX2);
        int topo = Math.min(destinoY1, destinoY2);
        if (imagem instanceof java.awt.image.BufferedImage
                && !g.hitClip(esquerda - 1, topo - 1, Math.abs(destinoX2 - destinoX1) + 2,
                Math.abs(destinoY2 - destinoY1) + 2)) return true;

        Graphics2D original = (Graphics2D) g;
        AffineTransform transformacao = original.getTransform();
        double escalaX = transformacao.getScaleX();
        double escalaY = transformacao.getScaleY();
        double ajusteX = 0, ajusteY = 0;
        if (transformacao.getShearX() == 0 && transformacao.getShearY() == 0
                && escalaX != 0 && escalaY != 0) {
            double xFisico = destinoX1 * escalaX + transformacao.getTranslateX();
            double yFisico = destinoY1 * escalaY + transformacao.getTranslateY();
            ajusteX = (Math.round(xFisico) - xFisico) / escalaX;
            ajusteY = (Math.round(yFisico) - yFisico) / escalaY;
        }
        if (Math.abs(ajusteX) < 1e-9 && Math.abs(ajusteY) < 1e-9
                && original.getRenderingHint(RenderingHints.KEY_INTERPOLATION)
                        == RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR) {
            return original.drawImage(imagem, destinoX1, destinoY1, destinoX2, destinoY2,
                    origemX1, origemY1, origemX2, origemY2, observador);
        }

        Graphics2D desenho = (Graphics2D) original.create();
        try {
            desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            desenho.translate(ajusteX, ajusteY);
            return desenho.drawImage(imagem, destinoX1, destinoY1, destinoX2, destinoY2,
                    origemX1, origemY1, origemX2, origemY2, observador);
        } finally {
            desenho.dispose();
        }
    }
}
