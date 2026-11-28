package items;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.List;

import graficos.Spritsheet;
import inventario.ItemStack;
import main.Game;

public class LenhaAnimada extends ItemColetavel {

    private static final int TOTAL_FRAMES = 10;
    private static final int TICKS_POR_FRAME = 4;
    private static final int DURACAO_SALTO = TOTAL_FRAMES * TICKS_POR_FRAME;
    private static final int INICIO_SALTO = 4 * TICKS_POR_FRAME;
    private static final double ALTURA_SALTO = 18 * Game.WORLD_SCALE;
    private static final int AFASTAMENTO_METADES = (int) (6 * Game.WORLD_SCALE);

    private static final BufferedImage[] FRAMES = carregarFrames();

    private int tempo;

    public LenhaAnimada(int x, int y) {
        // O corte representa duas unidades, ainda indisponíveis para coleta.
        super(x, y, new ItemStack(TipoItem.LENHA, 2));
    }

    private static BufferedImage[] carregarFrames() {
        Spritsheet folha = new Spritsheet(
                "/res/animação de objeots/tronco pequeno anin.png");

        BufferedImage[] frames = new BufferedImage[TOTAL_FRAMES];

        for (int i = 0; i < TOTAL_FRAMES; i++) {
            frames[i] = folha.getSprite(i * 48, 0, 48, 32);
        }

        return frames;
    }

    @Override
    public void tick() {
        tempo++;
    }

    public boolean terminouCorte() {
        return tempo >= TOTAL_FRAMES * TICKS_POR_FRAME;
    }

    @Override
    public boolean estaEmLancamento() {
        // A animação nunca pode ser coletada.
        // Ao terminar, será substituída pelas duas peças.
        return true;
    }

    @Override
    public boolean permiteEntregaAutomatica() {
        return false;
    }

    private int origemAnimacaoX() {
        int largura = (int) (48 * Game.WORLD_SCALE);
        return getX() + getWidth() / 2 - largura / 2;
    }

    private int origemAnimacaoY() {
        int altura = (int) (32 * Game.WORLD_SCALE);
        return getY() + getHeight() - altura;
    }

    public List<ItemColetavel> criarMetades() {
        int origemX = origemAnimacaoX();
        int origemY = origemAnimacaoY();

        ItemColetavel esquerda = new ItemColetavel(
                origemX + (int) (5 * Game.WORLD_SCALE) - AFASTAMENTO_METADES,
                origemY + (int) (16 * Game.WORLD_SCALE),
                TipoItem.LENHA);

        esquerda.definirVarianteLenha(1);

        ItemColetavel direita = new ItemColetavel(
                origemX + (int) (31 * Game.WORLD_SCALE) + AFASTAMENTO_METADES,
                origemY + (int) (16 * Game.WORLD_SCALE),
                TipoItem.LENHA);

        direita.definirVarianteLenha(2);

        return List.of(esquerda, direita);
    }

    @Override
    public void render(Graphics g) {
        int frame = Math.min(
                TOTAL_FRAMES - 1,
                tempo / TICKS_POR_FRAME);

        // Os primeiros frames mantêm o tronco no chão. Só as metades separadas saltam.
        double progresso = Math.max(0.0, Math.min(1.0,
                (tempo - INICIO_SALTO) / (double) (DURACAO_SALTO - INICIO_SALTO)));
        int deslocamentoY = (int) Math.round(-4 * ALTURA_SALTO * progresso * (1 - progresso));

        int x = origemAnimacaoX();
        int y = origemAnimacaoY() + deslocamentoY;
        int largura = (int) (48 * Game.WORLD_SCALE);
        int altura = (int) (32 * Game.WORLD_SCALE);
        if (tempo < INICIO_SALTO) {
            g.drawImage(FRAMES[frame], x, y, largura, altura, null);
            return;
        }

        // Cada metade se afasta suavemente durante o mesmo salto.
        int afastamento = (int) Math.round(AFASTAMENTO_METADES * progresso);
        int meio = (int) (24 * Game.WORLD_SCALE);
        g.drawImage(FRAMES[frame],
                x - afastamento, y, x + meio - afastamento, y + altura,
                0, 0, 24, 32, null);
        g.drawImage(FRAMES[frame],
                x + meio + afastamento, y, x + largura + afastamento, y + altura,
                24, 0, 48, 32, null);
    }
}