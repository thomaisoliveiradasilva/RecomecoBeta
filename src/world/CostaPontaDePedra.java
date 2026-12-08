package world;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.SplittableRandom;

import graficos.SpritePixel;
import graficos.Spritsheet;

final class CostaPontaDePedra {
    static final int LARGURA_TABLADO = 224;
    private static final int BASE = 576;
    private static final Color[] AGUA = {
        new Color(0x278fae), new Color(0x217e9b), new Color(0x1c6b88),
        new Color(0x195c76), new Color(0x174963), new Color(0x183f54)
    };

    private final BufferedImage areia;
    private final BufferedImage tablado;
    private final BufferedImage nuvem;
    private final BufferedImage fundoTerra;
    private final BufferedImage vegetacao;
    private final int superficie;
    private final int pierX;
    private final int pierY;
    private final int pierLargura;
    private final int margemDaAgua;
    private final int fim;
    private final Polygon terreno = new Polygon();
    private final Area agua;

    CostaPontaDePedra(Point[] perfil, int superficie, int pierX, int pierY, int pierLargura) {
        var folha = new Spritsheet("/res/Spritesheetudo1.0.png");
        areia = folha.getSprite(32, 192, 16, 32);
        tablado = folha.getSprite(256, 224, 112, 64);
        nuvem = recortarNuvem();
        this.superficie = superficie;
        this.pierX = pierX;
        this.pierY = pierY;
        this.pierLargura = pierLargura;
        fim = perfil[perfil.length - 1].x;

        int margem = pierX;
        for (int i = 0; i < perfil.length; i++) {
            Point p = perfil[i];
            terreno.addPoint(p.x, p.y - 9);
            if (i > 0 && perfil[i - 1].y < superficie + 9 && p.y >= superficie + 9) {
                Point anterior = perfil[i - 1];
                margem = anterior.x + (p.x - anterior.x) * (superficie + 9 - anterior.y) / (p.y - anterior.y);
            }
        }
        margemDaAgua = margem;
        terreno.addPoint(fim, BASE);
        terreno.addPoint(0, BASE);
        agua = new Area(new Rectangle(margemDaAgua, superficie, fim - margemDaAgua, BASE - superficie));
        agua.subtract(new Area(terreno));
        vegetacao = desenharFundoMarinho(perfil);
        fundoTerra = desenharTerreno();
    }

    private Graphics2D vistaComMarAEsquerda(Graphics g) {
        var vista = (Graphics2D) g.create();
        vista.translate(fim, 0);
        vista.scale(-1, 1);
        return vista;
    }

    void renderFundo(Graphics g, int tempo) {
        var vista = vistaComMarAEsquerda(g);
        try {
            desenharFundo(vista, tempo);
        } finally {
            vista.dispose();
        }
    }

    private void desenharFundo(Graphics g, int tempo) {
        desenharHorizonte(g, tempo);
        Graphics2D mar = (Graphics2D) g.create();
        try {
            mar.clip(agua);
            for (int i = 0; i < AGUA.length; i++) {
                mar.setColor(AGUA[i]);
                mar.fillRect(margemDaAgua, superficie + i * 42, fim - margemDaAgua, 42);
            }
            mar.setColor(new Color(0x267ecdd5, true));
            for (int x = margemDaAgua + 24; x < fim; x += 108)
                mar.fillPolygon(new int[] {x, x + 12, x + 96, x + 43},
                        new int[] {superficie, superficie, BASE, BASE}, 4);
            for (int i = 0; i < 8; i++) {
                int deslocamento = Math.floorMod(tempo / 3 + 137 * i, 2 * (fim - margemDaAgua));
                int sentido = deslocamento < fim - margemDaAgua ? 1 : -1;
                int x = margemDaAgua + Math.min(deslocamento, 2 * (fim - margemDaAgua) - deslocamento);
                desenharPeixe(mar, x, superficie + 42 + i * 17 + (int) (5 * Math.sin(tempo / 28.0 + i)), sentido);
            }
        } finally {
            mar.dispose();
        }

        g.drawImage(fundoTerra, 0, 270, null);
        g.drawImage(vegetacao, margemDaAgua, superficie, null);
        SpritePixel.desenhar(g, tablado, pierX, pierY - 32, pierLargura, 128, null);
    }

    private BufferedImage desenharTerreno() {
        var imagem = new BufferedImage(fim, BASE - 270, BufferedImage.TYPE_INT_ARGB);
        Graphics2D chao = imagem.createGraphics();
        try {
            chao.translate(0, -270);
            chao.clip(terreno);
            chao.setColor(new Color(0x70503e));
            chao.fillRect(0, 270, fim, BASE - 270);
            var estrato = areia.getSubimage(0, 16, 16, 16);
            int trecho = 0;
            for (int x = 0; x < fim; x += 32) {
                while (trecho + 1 < terreno.npoints - 3 && x >= terreno.xpoints[trecho + 1]) trecho++;
                int dx = terreno.xpoints[trecho + 1] - terreno.xpoints[trecho];
                int inclinacao = terreno.ypoints[trecho + 1] - terreno.ypoints[trecho];
                int t = Math.min(dx, x + (inclinacao < 0 ? 32 : 0) - terreno.xpoints[trecho]);
                int y = terreno.ypoints[trecho] + t * inclinacao / dx;
                for (int camada = y + 48; camada < BASE; camada += 32)
                    SpritePixel.desenhar(chao, estrato, x, camada, 32, 32, null);
                chao.setColor(new Color(0xb15c4945, true));
                chao.fillRect(x, y + 48, 32, BASE - y - 48);
                SpritePixel.desenhar(chao, areia, x, y, 32, 64, null);
            }
            chao.setPaint(new GradientPaint(margemDaAgua, 0, new Color(0x0032576b, true),
                    margemDaAgua + 92, 0, new Color(0x6332576b, true)));
            chao.fillRect(margemDaAgua, superficie, fim - margemDaAgua, BASE - superficie);
        } finally {
            chao.dispose();
        }
        return imagem;
    }

    private static BufferedImage recortarNuvem() {
        var origem = new Spritsheet("/res/backgroundPier.png").getSprite(186, 16, 105, 33);
        var resultado = new BufferedImage(origem.getWidth(), origem.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < origem.getHeight(); y++) {
            for (int x = 0; x < origem.getWidth(); x++) {
                int cor = origem.getRGB(x, y);
                if ((cor >> 16 & 255) > 170) resultado.setRGB(x, y, cor);
            }
        }
        return resultado;
    }

    private void desenharHorizonte(Graphics g, int tempo) {
        SpritePixel.desenhar(g, nuvem, pierX - 302, 148, 225, 70, null);
        SpritePixel.desenhar(g, nuvem, pierX + 52, 158, 147, 46, null);
        SpritePixel.desenhar(g, nuvem, pierX + 452, 126, 212, 66, null);
        g.setColor(new Color(0x86cecb));
        g.fillRect(0, 233, fim, superficie - 233);
        g.setColor(new Color(0x75c7c7));
        g.fillRect(0, 250, fim, superficie - 250);
        g.setColor(new Color(0x5eafbd));
        g.fillRect(0, 277, fim, superficie - 277);
        int ilha = pierX + 356;
        g.setColor(new Color(0x6eb1ae));
        g.fillPolygon(new int[] {ilha, ilha + 16, ilha + 34, ilha + 53, ilha + 81, ilha + 104, ilha + 136},
                new int[] {233, 227, 227, 216, 216, 226, 233}, 7);
        g.setColor(new Color(0xb1dfd6));
        for (int x = pierX - 280 + tempo / 18 % 72; x < fim; x += 72) {
            g.fillRect(x, 247, 20, 1);
            g.fillRect(x + 22, 265, 27, 2);
            g.fillRect(x + 11, 306, 12, 2);
        }
    }

    void renderSuperficie(Graphics g, int tempo) {
        var camada = vistaComMarAEsquerda(g);
        try {
            camada.clip(agua);
            camada.setColor(new Color(0x2934a3b9, true));
            camada.fillRect(margemDaAgua, superficie, fim - margemDaAgua, BASE - superficie);
            camada.setColor(new Color(0xb78de0df, true));
            camada.fillRect(margemDaAgua, superficie, fim - margemDaAgua, 2);
            for (int x = margemDaAgua - 60 + tempo / 5 % 60; x < fim; x += 60) {
                camada.fillRect(x, superficie + 3, 19, 2);
                camada.fillRect(x + 29, superficie + 7, 9, 2);
            }
        } finally {
            camada.dispose();
        }
    }

    void renderBolhas(Graphics g, int x, int y, int tempo) {
        g.setColor(new Color(0xaaa8e7e8, true));
        for (int i = 0; i < 3; i++) {
            int subida = Math.floorMod(tempo / 2 + i * 10, 30);
            int altura = y - subida;
            if (altura > superficie + 3) g.drawRect(x - 4 + i * 6, altura, 2, 2);
        }
    }

    private BufferedImage desenharFundoMarinho(Point[] perfil) {
        var imagem = new BufferedImage(fim - margemDaAgua, BASE - superficie, BufferedImage.TYPE_INT_ARGB);
        Graphics g = imagem.createGraphics();
        var sorteio = new SplittableRandom(24729);
        int trecho = 1;
        try {
            for (int x = margemDaAgua + 24; x < fim - 10; x += sorteio.nextInt(18, 43)) {
                while (x >= perfil[trecho + 1].x) trecho++;
                Point inicio = perfil[trecho], finalDoTrecho = perfil[trecho + 1];
                int y = inicio.y - superficie - 8
                        + (x - inicio.x) * (finalDoTrecho.y - inicio.y) / (finalDoTrecho.x - inicio.x);
                int localX = x - margemDaAgua;
                g.setColor(new Color(0x304c53));
                g.fillPolygon(new int[] {localX - 11, localX - 5, localX + 6, localX + 13},
                        new int[] {y, y - 10, y - 8, y + 2}, 4);
                g.setColor(new Color(0x53706b));
                g.fillRect(localX - 6, y - 8, 8, 2);
                if (y < 42) continue;
                g.setColor(new Color(0x285f55));
                for (int i = 0; i < 3; i++) {
                    int h = sorteio.nextInt(10, 30);
                    int hasteX = localX + i * 5;
                    g.fillRect(hasteX, y - h, 3, h);
                    g.fillRect(hasteX - 4, y - h + 5, 6, 3);
                    g.fillRect(hasteX + 2, y - h + 11, 5, 3);
                }
                if (x % 3 == 0) {
                    g.setColor(new Color(0xd4ac79));
                    g.fillRect(localX + 16, y - 1, 6, 3);
                    g.fillRect(localX + 18, y - 3, 3, 2);
                }
            }
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private static void desenharPeixe(Graphics g, int x, int y, int sentido) {
        g.setColor(new Color(0x608f9d));
        g.fillRect(x - 4, y, 9, 4);
        g.fillRect(x - 2, y - 2, 5, 2);
        g.fillRect(x - 7 * sentido - 1, y - 1, 3, 6);
        g.setColor(new Color(0xd0d5a9));
        g.fillRect(x + 2 * sentido, y, 2, 1);
    }
}
