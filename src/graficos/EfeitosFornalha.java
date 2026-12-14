package graficos;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import items.TipoItem;

/** Efeitos visuais: os produtos continuam exclusivamente no estoque do forno. */
public final class EfeitosFornalha {
    private static final int FASES_FOGO = 12;
    private static final IdentityHashMap<BufferedImage, Chama> CHAMAS = new IdentityHashMap<>();
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, 1, -1};
    private static final Color COR_FUMACA = new Color(160, 158, 150);
    private static final Color COR_AVISO = new Color(90, 230, 110);
    private static final Font FONTE_AVISO = new Font(Font.SANS_SERIF, Font.BOLD, 7);
    private static final int MARGEM_FRAME_X = 32;
    private static final int MARGEM_FRAME_Y = 16;
    private static final int DURACAO_AVISO = 70;
    private static final int ALTURA_SUBIDA_AVISO = 32;

    private record Chama(BufferedImage[] fases, Rectangle boca, int topo) {}

    private static final class Aviso {
        final TipoItem tipo;
        final int centroX;
        final int centroY;
        int idade;
        Aviso(TipoItem tipo, Rectangle boca) {
            this.tipo = tipo;
            centroX = (int) Math.round(boca.getCenterX()) - MARGEM_FRAME_X;
            centroY = (int) Math.round(boca.getCenterY()) - MARGEM_FRAME_Y;
        }
    }

    private int tempo;
    private int fumaca;
    private final ArrayList<Aviso> avisos = new ArrayList<>();

    public static void prepararFrames(BufferedImage[] frames) {
        for (BufferedImage frame : frames) chama(frame);
    }

    public static Rectangle getAreaBoca(BufferedImage frame) {
        return new Rectangle(chama(frame).boca());
    }

    private static synchronized Chama chama(BufferedImage frame) {
        return CHAMAS.computeIfAbsent(frame, EfeitosFornalha::criarChama);
    }

    public void produzir(TipoItem tipo, BufferedImage frame) {
        Rectangle boca = getAreaBoca(frame);
        if (boca.isEmpty()) boca = new Rectangle(45, 56, 22, 9);
        avisos.add(new Aviso(tipo, boca));
    }

    public void tick(boolean acesa) {
        tempo = (tempo + 1) % 660;
        fumaca = acesa ? 45 : Math.max(0, fumaca - 1);
        avisos.removeIf(a -> ++a.idade >= DURACAO_AVISO);
    }

    public void render(Graphics2D original, int x, int y, boolean acesa, BufferedImage frame) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.translate(x, y);
            g.scale(main.Game.WORLD_SCALE, main.Game.WORLD_SCALE);
            Chama chama = frame == null ? null : chama(frame);
            if (acesa && chama != null) {
                g.drawImage(chama.fases()[(tempo / 2) % FASES_FOGO], -MARGEM_FRAME_X, -MARGEM_FRAME_Y, null);
            }
            int topo = chama == null ? 0 : chama.topo();
            for (int i = 0; i < 5 && fumaca > 0; i++) {
                double fase = ((tempo + i * 11) % 55) / 55.0;
                int tamanho = 3 + (int) (fase * 6);
                int dx = 22 + (int) (Math.sin(fase * 5 + i) * fase * 7);
                g.setComposite(AlphaComposite.SrcOver.derive(
                        (float) ((1 - fase) * 0.40 * fumaca / 45.0)));
                g.setColor(COR_FUMACA);
                g.fillRect(dx - tamanho / 2, topo - 2 - (int) (fase * 27), tamanho, tamanho);
            }
            for (Aviso aviso : avisos) {
                double entrada = Math.min(1, aviso.idade / 10.0);
                double saida = Math.min(1, (DURACAO_AVISO - aviso.idade) / 18.0);
                int tamanho = Math.max(1, (int) (18 * entrada * saida));
                int centroY = aviso.centroY - aviso.idade * ALTURA_SUBIDA_AVISO / DURACAO_AVISO;
                int textoX = aviso.centroX + tamanho / 2 + 2;
                int textoY = centroY + 2;
                g.setComposite(AlphaComposite.SrcOver.derive((float) (entrada * saida)));
                SpritePixel.desenhar(g, aviso.tipo.getSprite(), aviso.centroX - tamanho / 2,
                        centroY - tamanho / 2, tamanho, tamanho, null);
                g.setFont(FONTE_AVISO);
                g.setColor(Color.BLACK);
                g.drawString("+1", textoX + 1, textoY + 1);
                g.setColor(COR_AVISO);
                g.drawString("+1", textoX, textoY);
            }
        } finally { g.dispose(); }
    }

    private static Chama criarChama(BufferedImage frame) {
        int largura = frame.getWidth(), altura = frame.getHeight();
        boolean[] visitado = new boolean[largura * altura];
        int[] fila = new int[largura * altura];
        int[] maior = new int[0];
        int x0 = Math.min(36, largura), x1 = Math.min(77, largura);
        int y0 = Math.min(48, altura), y1 = Math.min(74, altura);
        // Descobre a boca uma única vez por imagem, sem unir áreas por pixel.
        for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) {
            int indice = y * largura + x;
            if (visitado[indice] || !escuro(frame, x, y)) continue;
            int inicio = 0, fim = 1;
            fila[0] = indice;
            visitado[indice] = true;
            while (inicio < fim) {
                int atual = fila[inicio++];
                int px = atual % largura, py = atual / largura;
                for (int d = 0; d < 4; d++) {
                    int nx = px + DX[d], ny = py + DY[d];
                    if (nx < x0 || nx >= x1 || ny < y0 || ny >= y1) continue;
                    int vizinho = ny * largura + nx;
                    if (visitado[vizinho] || !escuro(frame, nx, ny)) continue;
                    visitado[vizinho] = true;
                    fila[fim++] = vizinho;
                }
            }
            if (fim > maior.length) maior = Arrays.copyOf(fila, fim);
        }

        int minX = largura, minY = altura, maxX = -1, maxY = -1;
        for (int indice : maior) {
            int x = indice % largura, y = indice / largura;
            minX = Math.min(minX, x); maxX = Math.max(maxX, x);
            minY = Math.min(minY, y); maxY = Math.max(maxY, y);
        }
        Rectangle boca = maior.length == 0 ? new Rectangle()
                : new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);

        BufferedImage[] fases = new BufferedImage[FASES_FOGO];
        for (int fase = 0; fase < fases.length; fase++) {
            BufferedImage fogo = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
            int base = boca.y + boca.height;
            for (int indice : maior) {
                int x = indice % largura, y = indice / largura;
                int coluna = boca.x + ((x - boca.x) / 2) * 2;
                int alturaFogo = 4 + (int) (3 + 3 * Math.sin(coluna * 1.7 + fase * Math.PI * 2 / FASES_FOGO));
                if (y < base - alturaFogo) continue;
                int cor = y >= base - 2 ? 0xffffda46
                        : y >= base - alturaFogo + 3 ? 0xffff891a : 0xffe14114;
                fogo.setRGB(x, y, cor);
            }
            fases[fase] = fogo;
        }
        int topo = 0;
        if (largura > 56) {
            for (int y = 0; y < Math.min(40, altura); y++) {
                if ((frame.getRGB(56, y) >>> 24) != 0) { topo = y - 16; break; }
            }
        }
        return new Chama(fases, boca, topo);
    }

    private static boolean escuro(BufferedImage frame, int x, int y) {
        int rgb = frame.getRGB(x, y);
        return (rgb >>> 24) != 0 && ((rgb >> 16) & 255) < 30
                && ((rgb >> 8) & 255) < 30 && (rgb & 255) < 30;
    }
}
