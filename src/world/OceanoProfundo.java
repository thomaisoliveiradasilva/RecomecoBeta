package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

final class OceanoProfundo {
    static final int INICIO_ABISSAL = 120;
    static final int INICIO_HADAL = 1420;
    static final int MAXIMO = 2320;
    private static final Color CLARA = new Color(0x236984);
    private static final Color POLAR = new Color(0x326779);
    private static final Color ABISSAL = new Color(0x111d32);

    enum Regiao {
        MAR_ABERTO(350, false), NORTE_POLAR(650, true), SUL_POLAR(650, true),
        FOSSA_PRINCIPAL(MAXIMO, false), FOSSA_SECUNDARIA(1950, false);

        final int profundidade;
        final boolean polar;

        Regiao(int profundidade, boolean polar) {
            this.profundidade = profundidade;
            this.polar = polar;
        }

        int fundoEm(int x, int largura) {
            if (this != FOSSA_PRINCIPAL && this != FOSSA_SECUNDARIA) return profundidade;
            int distanciaDaBase = Math.max(0, Math.abs(x - largura / 2) - largura / 8);
            return profundidade - distanciaDaBase * 2;
        }
    }

    static final class Mapa {
        private final int largura;
        private final int altura;
        private final Shape agua;
        private final int[][] terraAcumulada;
        private final Rectangle norte;
        private final Rectangle sul;
        private final Rectangle fossaPrincipal;
        private final Rectangle fossaSecundaria;

        Mapa(BufferedImage arte, Shape agua) {
            largura = arte.getWidth();
            altura = arte.getHeight();
            this.agua = agua;
            terraAcumulada = new int[altura + 1][largura + 1];
            for (int y = 0; y < altura; y++) {
                int terraNaLinha = 0;
                for (int x = 0; x < largura; x++) {
                    if (!WorldMap.ehAzulDaAgua(arte.getRGB(x, y) & 0xffffff)) terraNaLinha++;
                    terraAcumulada[y + 1][x + 1] = terraAcumulada[y][x + 1] + terraNaLinha;
                }
            }
            norte = new Rectangle(0, 0, largura, altura / 6);
            sul = new Rectangle(0, altura * 5 / 6, largura, altura - altura * 5 / 6);
            fossaPrincipal = procurarFossa(.77, .39);
            fossaSecundaria = procurarFossa(.29, .69);
        }

        private boolean emAgua(int x, int y, int larguraArea, int alturaArea) {
            int direita = x + larguraArea;
            int base = y + alturaArea;
            if (x < 0 || y < 0 || direita > largura || base > altura) return false;
            return terraAcumulada[base][direita] - terraAcumulada[y][direita]
                    - terraAcumulada[base][x] + terraAcumulada[y][x] == 0;
        }

        private Rectangle procurarFossa(double alvoX, double alvoY) {
            int raioX = Math.max(24, largura / 21);
            int raioY = Math.max(24, altura / 18);
            double melhorDistancia = Double.MAX_VALUE;
            Rectangle melhor = new Rectangle();
            for (int y = altura / 5 + raioY; y < altura * 4 / 5 - raioY; y += 8) {
                for (int x = raioX + 24; x < largura - raioX - 24; x += 8) {
                    double distancia = Math.hypot((double) x / largura - alvoX, (double) y / altura - alvoY);
                    if (distancia >= melhorDistancia) continue;
                    Rectangle candidata = new Rectangle(x - raioX, y - raioY, raioX * 2, raioY * 2);
                    if (!emAgua(candidata.x, candidata.y, candidata.width, candidata.height)) continue;
                    melhor = candidata;
                    melhorDistancia = distancia;
                }
            }
            return melhor;
        }

        private static Ellipse2D elipse(Rectangle r) {
            return new Ellipse2D.Double(r.x, r.y, r.width, r.height);
        }

        Regiao em(double x, double y) {
            if (norte.contains(x, y)) return Regiao.NORTE_POLAR;
            if (sul.contains(x, y)) return Regiao.SUL_POLAR;
            if (elipse(fossaPrincipal).contains(x, y)) return Regiao.FOSSA_PRINCIPAL;
            if (elipse(fossaSecundaria).contains(x, y)) return Regiao.FOSSA_SECUNDARIA;
            return Regiao.MAR_ABERTO;
        }

        void desenhar(Graphics g, int cameraX, int cameraY) {
            Graphics2D camada = (Graphics2D) g.create();
            try {
                camada.translate(-cameraX, -cameraY);
                camada.clip(agua);
                desenharPolo(camada, norte, "Calota norte");
                desenharPolo(camada, sul, "Calota sul");
                desenharFossa(camada, fossaPrincipal, "Fossa dos 10 km");
                desenharFossa(camada, fossaSecundaria, "Fossa austral");
            } finally {
                camada.dispose();
            }
        }

        private void desenharPolo(Graphics2D g, Rectangle faixa, String nome) {
            g.setColor(new Color(146, 217, 238, 104));
            g.fill(faixa);
            boolean noNorte = faixa.y == 0;
            int extremo = noNorte ? faixa.y : faixa.y + faixa.height;
            for (int x = 0; x < largura; x += 22) {
                int espessura = 13 + Math.floorMod(x * 37, 17);
                int topo = noNorte ? extremo : extremo - espessura;
                g.setColor(new Color(0xd9eff2));
                g.fillRect(x, topo, 22, espessura);
                g.setColor(new Color(0x9cc8d7));
                g.fillRect(x, noNorte ? topo + espessura - 3 : topo, 22, 3);
            }
            for (int x = 12; x < largura; x += 47) {
                int y = faixa.y + 8 + Math.floorMod(x * 73, Math.max(1, faixa.height - 20));
                gelo(g, x, y, 12 + x % 20);
            }
            int x = largura / 2;
            int y = (int) faixa.getCenterY();
            for (int distancia = 0; distancia < largura / 2; distancia += 6) {
                if (emAgua(x + distancia - 48, y - 12, 96, 16)) {
                    rotulo(g, nome, x + distancia, y);
                    return;
                }
                if (emAgua(x - distancia - 48, y - 12, 96, 16)) {
                    rotulo(g, nome, x - distancia, y);
                    return;
                }
            }
        }

        private static void desenharFossa(Graphics2D g, Rectangle area, String nome) {
            if (area.isEmpty()) return;
            g.setColor(new Color(10, 20, 45, 148));
            g.fill(elipse(area));
            g.setColor(new Color(0x627f9d));
            g.draw(elipse(area));
            rotulo(g, nome, (int) area.getCenterX(), (int) area.getCenterY() + 3);
        }

        private static void rotulo(Graphics g, String texto, int x, int y) {
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            x -= g.getFontMetrics().stringWidth(texto) / 2;
            g.setColor(new Color(0x182e42));
            g.drawString(texto, x + 1, y + 1);
            g.setColor(new Color(0xedfaff));
            g.drawString(texto, x, y);
        }
    }

    static int metros(double profundidade) {
        if (profundidade <= INICIO_ABISSAL) return (int) (200 * profundidade / INICIO_ABISSAL);
        if (profundidade <= INICIO_HADAL)
            return 200 + (int) (5800 * (profundidade - INICIO_ABISSAL) / (INICIO_HADAL - INICIO_ABISSAL));
        return 6000 + (int) (4000 * (profundidade - INICIO_HADAL) / (MAXIMO - INICIO_HADAL));
    }

    static void desenharHud(Graphics g, int atual, int alcance, int fundo) {
        int x = 8, y = 40, largura = 142;
        g.setColor(new Color(0x263b48));
        g.fillRect(x, y, largura, 34);
        g.setColor(new Color(0x8eb0bb));
        g.drawRect(x, y, largura - 1, 33);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        String zona = atual >= 6000 ? "Hadal" : atual >= 200 ? "Abissal" : "Iluminada";
        g.setColor(Color.WHITE);
        g.drawString(zona + "  ·  " + atual + " m", x + 5, y + 11);
        int barra = largura - 10;
        int iluminada = posicaoBarra(200, fundo, barra);
        int abissal = posicaoBarra(6000, fundo, barra);
        g.setColor(new Color(0x67b4c8));
        g.fillRect(x + 5, y + 15, iluminada, 5);
        g.setColor(new Color(0x40668b));
        g.fillRect(x + 5 + iluminada, y + 15, abissal - iluminada, 5);
        g.setColor(Color.BLACK);
        g.fillRect(x + 5 + abissal, y + 15, barra - abissal, 5);
        g.setColor(new Color(0xf2bc68));
        g.drawLine(x + 5 + posicaoBarra(alcance, fundo, barra - 1), y + 14,
                x + 5 + posicaoBarra(alcance, fundo, barra - 1), y + 21);
        int marcador = x + 5 + posicaoBarra(atual, fundo, barra - 1);
        g.setColor(Color.WHITE);
        g.fillRect(marcador - 1, y + 15, 3, 5);
        g.drawString("Seguro " + alcance + " m  /  " + fundo + " m", x + 5, y + 30);
    }

    private static int posicaoBarra(int metros, int fundo, int largura) {
        if (fundo <= 200) return largura * Math.min(metros, fundo) / Math.max(1, fundo);
        int primeiro = largura / 4;
        if (metros <= 200) return primeiro * metros / 200;
        if (fundo <= 6000) return primeiro + (largura - primeiro) * (Math.min(metros, fundo) - 200) / (fundo - 200);
        int segundo = largura * 2 / 3;
        if (metros <= 6000) return primeiro + (segundo - primeiro) * (metros - 200) / 5800;
        return segundo + (largura - segundo) * (Math.min(metros, fundo) - 6000) / (fundo - 6000);
    }

    static void desenharAgua(Graphics g, Regiao regiao, int largura, int superficie, int flutuacao, int tempo) {
        int abissal = flutuacao + INICIO_ABISSAL;
        int hadal = flutuacao + INICIO_HADAL;
        g.setColor(regiao.polar ? POLAR : CLARA);
        g.fillRect(0, superficie, largura, abissal - superficie);
        g.setColor(regiao.polar ? new Color(0x254c61) : new Color(0x194d69));
        g.fillRect(0, superficie + 53, largura, abissal - superficie - 53);
        g.setColor(ABISSAL);
        g.fillRect(0, abissal, largura, hadal - abissal);
        g.setColor(new Color(0x0b1527));
        g.fillRect(0, abissal + 280, largura, hadal - abissal - 280);
        if (regiao.profundidade > INICIO_HADAL) {
            g.setColor(new Color(0x101f2d));
            g.fillRect(0, hadal, largura, regiao.profundidade - INICIO_HADAL + 36);
        }
        int esquerda = largura * 3 / 8;
        int direita = largura * 5 / 8;
        int borda = flutuacao + regiao.fundoEm(0, largura);
        int base = flutuacao + regiao.profundidade;
        g.setColor(new Color(0x182435));
        g.fillPolygon(new int[]{0, esquerda, direita, largura, largura, 0},
                new int[]{borda, base, base, borda, base + 36, base + 36}, 6);
        g.setColor(new Color(0x344653));
        g.drawPolyline(new int[]{0, esquerda, direita, largura}, new int[]{borda, base, base, borda}, 4);
        for (int x = 24; x < largura; x += 39) {
            int fundo = flutuacao + regiao.fundoEm(x, largura);
            int peixeX = x + (int) (12 * Math.sin(tempo * .025 + x));
            int peixeY = abissal + 15 + Math.floorMod(x * 35, Math.max(1, Math.min(hadal, fundo) - abissal - 24));
            peixe(g, peixeX, peixeY, new Color(0x243a52), new Color(0x5b8c92));
            if (fundo > hadal + 32) {
                int altura = fundo - hadal - 24;
                for (int i = 0; i < 3; i++) {
                    int y = hadal + 12 + Math.floorMod(x * 57 + i * 143, altura);
                    peixe(g, peixeX + i * 9, y, new Color(0x355164), new Color(0x84ada9));
                }
            }
            if (regiao.polar && (x < largura / 4 || x > largura * 3 / 4)) {
                int alturaGelo = x % 18 + 6;
                g.setColor(new Color(0x427e96));
                g.fillPolygon(new int[]{x + 2, x + 26, x + 20, x + 9},
                        new int[]{superficie, superficie, superficie + alturaGelo, superficie + alturaGelo + 7}, 4);
                gelo(g, x, superficie - 5 - x % 4, 26 + x % 16);
                algas(g, x, superficie + 12, x % 11 + 13);
                peixe(g, peixeX, superficie + 32 + x % 57, new Color(0x94c1ca), new Color(0xd5edf0));
                g.setColor(new Color(0xc48590));
                for (int i = 0; i < 4; i++) g.fillRect(peixeX + i * 4, superficie + 105 + (x + i * 11) % 12, 2, 1);
            }
        }
    }

    private static void gelo(Graphics g, int x, int y, int largura) {
        g.setColor(new Color(0x6eaabb));
        g.fillPolygon(new int[]{x, x + largura, x + largura - 5, x + 7},
                new int[]{y, y, y + 7, y + 11}, 4);
        g.setColor(new Color(0xe5f5f4));
        g.fillPolygon(new int[]{x, x + 5, x + largura - 9, x + largura},
                new int[]{y, y - 5, y - 6, y}, 4);
        g.setColor(new Color(0xa7d4dd));
        g.fillRect(x + 6, y - 1, largura / 2, 2);
    }

    private static void algas(Graphics g, int x, int y, int altura) {
        g.setColor(new Color(0x407f73));
        g.fillRect(x, y, 2, altura);
        for (int i = 3; i < altura; i += 5) {
            g.fillRect(x - 3, y + i, 3, 2);
            g.fillRect(x + 2, y + i + 2, 3, 2);
        }
    }

    private static void peixe(Graphics g, int x, int y, Color corpo, Color olho) {
        g.setColor(corpo);
        g.fillRect(x, y, 8, 4);
        g.fillRect(x + 2, y - 1, 4, 6);
        g.fillRect(x - 3, y - 1, 2, 6);
        g.setColor(olho);
        g.fillRect(x + 6, y + 1, 1, 1);
    }

    private OceanoProfundo() {}
}
