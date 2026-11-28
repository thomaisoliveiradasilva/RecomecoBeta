package construcao;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import inventario.BauGrid;
import inventario.ItemStack;
import main.Game;
import items.TipoItem;

public final class ArmarioLivros extends Bau {

	public static final int RECEITA_CONSTRUTOR = 13;
	public static final int MATERIAL_NECESSARIO = 10;
	public static final TipoItem MATERIAL = TipoItem.BARROTE_PEQUENO;
	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	private static final BufferedImage PROJETO = FOLHA.getSprite(240, 352, 32, 48);
	private static final BufferedImage PRONTO = FOLHA.getSprite(240, 400, 32, 48);
	private static final BufferedImage ICONE =
			new Spritsheet("/res/icones/todos os icones do menu .png").getSprite(112, 16, 16, 16);
	private static final Color CAPA_MARCENEIRO = new Color(0x8e0009);
	private static final int LIVROS_POR_PRATELEIRA = 6;

	public ArmarioLivros(int x, int y) {
		super(x, y, PROJETO, PRONTO, MATERIAL, MATERIAL_NECESSARIO, new BauGrid(true));
	}

	@Override
	public void render(Graphics g) {
		super.render(g);
		if (!estaPronta()) return;

		Color corAnterior = g.getColor();
		g.setColor(CAPA_MARCENEIRO);
		int livros = 0;
		int origemX = getX() + getDeslocamentoTremor();
		for (int i = 0; i < BauGrid.TOTAL_SLOTS; i++) {
			ItemStack item = getInventarioBau().getItem(i);
			if (item == null || item.getMetaEstudo() == 0) continue;

			// Coordenadas das divisórias na arte de 32 × 48.
			int livroX = 8 + livros % LIVROS_POR_PRATELEIRA * 3;
			int livroY = 7 + livros / LIVROS_POR_PRATELEIRA * 8;
			int lado = (int) (2 * Game.WORLD_SCALE);
			g.fillRect(origemX + (int) (livroX * Game.WORLD_SCALE),
					getY() + (int) (livroY * Game.WORLD_SCALE), lado, lado);
			livros++;
		}
		g.setColor(corAnterior);
	}

	public static BufferedImage getIcone() {
		return ICONE;
	}

	public static BufferedImage getPrevia() {
		return PRONTO;
	}
}
