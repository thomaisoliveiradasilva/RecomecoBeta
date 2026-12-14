package tiles;

import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import items.TipoItem;

public final class ArteEscavacao {
	public static final int RUBI = 0;
	public static final int CARVAO = 1;
	public static final int FERRO = 2;
	public static final int PEDRA = 3;
	public static final int COBRE = 4;
	public static final int TERRA = 5;
	public static final int QUADROS_QUEDA = 4;

	private static final int TAMANHO = 16;
	private static final Spritsheet FOLHA = new Spritsheet("/res/tiles/tile terra com minerio rubi.png");
	private static final BufferedImage[][] TILES = carregar(0, 7);
	private static final BufferedImage[][] QUEDAS = carregar(8, QUADROS_QUEDA);
	private static final BufferedImage INDESTRUTIVEL = FOLHA.getSprite(0, 80, TAMANHO, TAMANHO);
	private static final int[][] MARGENS_INFERIORES = carregarMargensInferiores();

	private ArteEscavacao() {}

	private static BufferedImage[][] carregar(int primeiraColuna, int quadros) {
		BufferedImage[][] imagens = new BufferedImage[TERRA + 1][quadros];
		for (int linha = 0; linha < imagens.length; linha++) {
			for (int quadro = 0; quadro < quadros; quadro++) {
				imagens[linha][quadro] = FOLHA.getSprite(
						(primeiraColuna + quadro) * TAMANHO, linha * TAMANHO, TAMANHO, TAMANHO);
			}
		}
		return imagens;
	}

	public static BufferedImage tile(int linha, int quadro) {
		// A primeira coluna da faixa da terra pertence ao bloco indestrutível.
		int coluna = linha == TERRA && quadro < 3 ? Math.min(quadro + 1, 2) : quadro;
		return TILES[linha][coluna];
	}

	public static BufferedImage indestrutivel() {
		return INDESTRUTIVEL;
	}

	public static BufferedImage queda(int linha, int quadro) {
		return QUEDAS[linha][quadro];
	}

	private static int[][] carregarMargensInferiores() {
		int[][] margens = new int[QUEDAS.length][QUADROS_QUEDA];
		for (int linha = 0; linha < QUEDAS.length; linha++) {
			for (int quadro = 0; quadro < QUADROS_QUEDA; quadro++) {
				var imagem = queda(linha, quadro);
				busca: for (int y = imagem.getHeight() - 1; y >= 0; y--) {
					for (int x = 0; x < imagem.getWidth(); x++) {
						if (imagem.getRGB(x, y) >>> 24 != 0) {
							margens[linha][quadro] = imagem.getHeight() - 1 - y;
							break busca;
						}
					}
				}
			}
		}
		return margens;
	}

	public static int margemInferiorQueda(int linha, int quadro) {
		return MARGENS_INFERIORES[linha][quadro];
	}

	public static int linhaDoMinerio(TipoItem tipo) {
		return switch (tipo) {
			case PEDRA -> PEDRA;
			case TERRA -> TERRA;
			case CARVAO -> CARVAO;
			case MINERIO_FERRO -> FERRO;
			case MINERIO_COBRE -> COBRE;
			case RUBI -> RUBI;
			default -> -1;
		};
	}
}
