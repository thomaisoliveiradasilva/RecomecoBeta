package items;

import java.awt.RenderingHints;
import java.awt.Color;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;

// CLASSE QUE CRIA TODOS OS ITENS COLETAVEIS DO JOGO 
public enum TipoItem {

	// EDITE AQUI: NOME, DESCRIÇÃO, LIMITE POR PILHA, X E Y DO ÍCONE.
	PEDRA("PEDRA", "Material resistente para construções e fabricação de objetos.", 999, 16, 80),
	CARVAO("CARVÃO", "Combustível mineral usado para alimentar fornalhas.", 999, 0, 80),
	MADEIRA("TRONCO CORTADO", "Obtido com o serrote. Use o golpe vertical do machado para fazer madeira para fogo.", 999, 32, 80),
	BAMBU("BAMBU", "Bambu coletado para construir e fabricar objetos.", 999, 80, 80),
	MADEIRA_FINA("GRAVETOS", "Obtidos ao separar a copa de uma árvore caída ou quebrar caixas.", 999, 96, 80),
	LENHA("MADEIRA PARA FOGO", "Madeira cortada com o machado, usada como combustível.", 999, 48, 80),

	// PRODUTOS OBTIDOS NOS CORTES DA SERRA CIRCULAR.
	BARROTE_PEQUENO("BARROTE PEQUENO", "Cortado na serra circular. Use na construção do armário de livros.", 999, 112, 80, 16, 16),
	BARROTE("BARROTE", "Peça de madeira serrada.", 999, 128, 80, 16, 16),
	BARROTE_GRANDE("BARROTE GRANDE", "Cortado na serra circular. Recolha no inventário e jogue no projeto para construir blocos de madeira.", 999, 144, 72, 21, 24),
	TABUA("TÁBUA", "Tábua produzida na serra circular.", 999, 272, 91, 48, 5),
	LINHA("LINHA", "Peça de madeira produzida na serra circular.", 999, 224, 87, 48, 9),
	COLUNA("COLUNA", "Coluna de madeira produzida na serra circular.", 999, 176, 80, 48, 16),

	// MATERIAIS DE METAL
	MINERIO_FERRO("MINÉRIO DE FERRO", "Derreta na fornalha para produzir lingotes de ferro.", 999, 16, 64, 16, 16),
	MINERIO_COBRE("MINÉRIO DE COBRE", "Derreta na fornalha para produzir lingotes de cobre.", 999, 32, 64, 16, 16),
	RUBI("RUBI", "Gema encontrada no subsolo. Pode ser vendida na loja da Vovó.", 999,
			tiles.ArteEscavacao.queda(tiles.ArteEscavacao.RUBI, 0)),
	BARRA_FERRO("LINGOTE DE FERRO", "Produzido na fornalha. Pode ser usado na bigorna.", 999, 288, 284, 20, 20),
	BARRA_COBRE("LINGOTE DE COBRE", "Produzido na fornalha. Pode ser usado na bigorna.", 999, 352, 284, 20, 20),

	// FERRAMENTAS
	PICARRETA("PICARETA", "Ferramenta de mineração para trabalhar pedras e minérios.", 999, 32, 0),
	MACHADO("MACHADO", "Ferramenta de corte para trabalhar árvores e madeira.", 999, 64, 0),
	MARRETA("MARRETA", "Ferramenta pesada para golpear materiais resistentes.", 999, 48, 0),
	ENXADA("ENXADA", "Ferramenta agrícola para preparar a terra para o plantio.", 999, 80, 0),
	SERROTE("SERROTE", "Ferramenta para serrar madeira.", 999, 96, 0),
	PEDERNEIRA("PEDERNEIRA", "Produz fagulhas para acender a fornalha.", 999, 112, 0),
	TOCHA("TOCHA", "J coloca no chão. A chuva apaga a chama. Reacenda com a pederneira sob abrigo.", 999, graficos.ArteTocha.IMAGEM),
	ESCADA("ESCADA", "J coloca no cenário ou entrega a escada ao projeto de um alçapão próximo.", 999,
			construcao.Escada.getIcone()),

	LIVRO_MARCENEIRO_I(1, "I"),
	LIVRO_MARCENEIRO_II(2, "II"),
	LIVRO_MARCENEIRO_III(3, "III"),
	LIVRO_MARCENEIRO_IV(4, "IV"),
	LIVRO_MARCENEIRO_V(5, "V"),
	LIVRO_MARCENEIRO_VI(6, "VI"),
	PERGAMINHO("PERGAMINHO", "Documento que pode ser guardado no armário de livros.", 1, Imagens.pergaminho()),
	MOTOR_SERRA("MOTOR DA SERRA", "Motor padrão da serra circular, com 100% de potência.", 99, 208, 48),
	MOTOR_SERRA_REFORCADO("MOTOR REFORÇADO", "A serra circular corta a 1,5× da velocidade padrão.", 99, 240, 48),
	MOTOR_SERRA_INDUSTRIAL("MOTOR INDUSTRIAL", "A serra circular corta ao dobro da velocidade padrão.", 99, 224, 48),
	LAMPIAO("LAMPIÃO", "Resiste à chuva. Use J para pendurar na altura do rosto. Pule para colocar mais alto.", 999, 192, 48);

	public int getPrecoCompraLivro() {
		return getNivelLivroMarceneiro() == 0 ? 0 : 15 + 5 * (getNivelLivroMarceneiro() - 1);
	}

	public int getValorVenda() {
		return switch (this) {
			case PEDRA, MADEIRA_FINA, BAMBU, LENHA -> 1;
			case CARVAO, MADEIRA, BARROTE_PEQUENO -> 2;
			case BARROTE, TABUA, TOCHA, MINERIO_COBRE -> 3;
			case BARROTE_GRANDE, LINHA, MINERIO_FERRO, PERGAMINHO -> 4;
			case COLUNA, ESCADA -> 6;
			case BARRA_COBRE -> 8;
			case BARRA_FERRO -> 10;
			case MOTOR_SERRA, LAMPIAO -> 12;
			case MOTOR_SERRA_REFORCADO -> 24;
			case MOTOR_SERRA_INDUSTRIAL -> 38;
			case RUBI -> 18;
			case PICARRETA, MACHADO, MARRETA, ENXADA, SERROTE, PEDERNEIRA -> 12;
			case LIVRO_MARCENEIRO_I, LIVRO_MARCENEIRO_II, LIVRO_MARCENEIRO_III,
					LIVRO_MARCENEIRO_IV, LIVRO_MARCENEIRO_V, LIVRO_MARCENEIRO_VI -> getPrecoCompraLivro() / 2;
		};
	}

	private final String nome;
	private final String descricao;
	private final int limitePilha;
	private final BufferedImage sprite;
	private final BufferedImage spriteColetavel;
	private final int nivelLivroMarceneiro;

	TipoItem(int nivel, String romano) {
		this("LIVRO DO MARCENEIRO " + romano,
				"Volume " + romano + ". Use na mesa de estudos para aprender Marcenaria.", 1, Imagens.livro(romano), nivel);
	}

	public int getNivelLivroMarceneiro() {
		return nivelLivroMarceneiro;
	}

	// CONTRUTOR MANTÉM OS ITENS EXISTENTES COM RECORTE DE 16 X 16.
	TipoItem(String nome,String descricao,int limitePilha,BufferedImage sprite) {
		this(nome, descricao, limitePilha, sprite, 0);
	}

	private TipoItem(String nome, String descricao, int limitePilha, BufferedImage sprite, int nivelLivroMarceneiro) {
		this.nome = nome;
		this.descricao = descricao;
		this.limitePilha = limitePilha;
		this.sprite = nivelLivroMarceneiro == 0 ? sprite : Imagens.iconeLivro(sprite);
		this.spriteColetavel = sprite;
		this.nivelLivroMarceneiro = nivelLivroMarceneiro;
	}
	TipoItem(String nome, String descricao, int limitePilha, int spriteX, int spriteY) {

		this(nome, descricao, limitePilha, spriteX, spriteY, 16, 16);
	}

	TipoItem(String nome, String descricao, int limitePilha, int spriteX, int spriteY, int largura, int altura) {

		this(nome, descricao, limitePilha, Imagens.FOLHA.getSprite(spriteX, spriteY, largura, altura));
	}

	public boolean podeUsarComoCombustivel() {
		return this == LENHA || this == CARVAO;
	}

	public boolean podeProduzirCarvaoVegetal() {
		return this == LENHA;
	}

	// CARREGA A FOLHA UMA ÚNICA VEZ PARA TODOS OS TIPOS
	private static class Imagens {

		private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
		// Recorte de 32 x 32 da folha do Aseprite, em (496, 0).
		private static final BufferedImage CAPA_MARCENEIRO =
				new Spritsheet("/res/items/livro-marceneiro.png").getSprite(0, 0, 32, 32);

		private static BufferedImage livro(String romano) {
			BufferedImage volume = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
			var g = volume.createGraphics();
			// O recorte original tem três linhas transparentes sob o livro.
			int baseCapa = 3;
			g.drawImage(CAPA_MARCENEIRO, 0, baseCapa, null);

			// A marca dourada ocupa apenas a capa. Os contornos e as páginas vêm da folha.
			int largura = romano.length() * 2 - 1 + (romano.contains("V") ? 2 : 0);
			int x = 16 - largura;
			int y = baseCapa + 8;
			g.setColor(new Color(0xffe398));
			for (char letra : romano.toCharArray()) {
				if (letra == 'I') {
					g.fillRect(x, y, 2, 10);
					x += 4;
				} else {
					g.fillRect(x, y, 2, 6);
					g.fillRect(x + 4, y, 2, 6);
					g.fillRect(x + 2, y + 6, 2, 4);
					x += 8;
				}
			}
			g.dispose();
			return volume;
		}

		private static BufferedImage pergaminho() {
			BufferedImage imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			var g = imagem.createGraphics();
			try {
				g.setColor(new Color(0x62402b));
				g.fillRect(3, 2, 10, 12);
				g.fillRect(2, 2, 12, 3);
				g.fillRect(2, 12, 12, 3);
				g.setColor(new Color(0xf0d795));
				g.fillRect(4, 5, 8, 7);
				g.setColor(new Color(0xc89755));
				g.fillRect(3, 3, 10, 2);
				g.fillRect(3, 12, 10, 2);
				g.fillRect(6, 6, 4, 1);
				g.fillRect(6, 8, 4, 1);
			} finally {
				g.dispose();
			}
			return imagem;
		}

		private static BufferedImage iconeLivro(BufferedImage volume) {
			BufferedImage icone = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			var g = icone.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			g.drawImage(volume, 0, 0, 16, 16, null);
			g.dispose();
			return icone;
		}
	}

	public boolean ehMotorDaSerra() {
		return this == MOTOR_SERRA || this == MOTOR_SERRA_REFORCADO || this == MOTOR_SERRA_INDUSTRIAL;
	}

	// METODO QUE DECIDE QUE SÓ AS FERRAMENTAS OCUPARAM OS SLOTS DA LATEAL
	public boolean podeEquiparNaLateral() {
		return this == MACHADO || this == PICARRETA || this == MARRETA || this == ENXADA || this == SERROTE
				|| this == PEDERNEIRA || this == LAMPIAO;
	}

	// METODOS ACESSORES
	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public int getLimitePilha() {
		return limitePilha;
	}

	public BufferedImage getSprite() {
		return sprite;
	}

	public BufferedImage getSpriteColetavel() {
		return spriteColetavel;
	}

}
