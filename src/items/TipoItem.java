package items;

import java.awt.Color;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import graficos.ArteForja.Lingote;

// CLASSE QUE CRIA TODOS OS ITENS COLETAVEIS DO JOGO 
public enum TipoItem {

	// EDITE AQUI: NOME, DESCRIÇÃO, LIMITE POR PILHA, X E Y DO ÍCONE.
	TERRA("TERRA", "Solo escavado, usado para preparar canteiros.", 999, tiles.ArteEscavacao.queda(tiles.ArteEscavacao.TERRA, 0)),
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
	MINERIO_BRONZE("MINÉRIO DE BRONZE", "Derreta na fornalha para produzir bronze.", 999, graficos.ArteForja.iconeMineral("minerio-bronze")),
	PEPITA_OURO("PEPITA DE OURO", "Funda na forja para produzir um lingote de ouro.", 999, graficos.ArteForja.iconeMineral("pepita-ouro")),
	MINERIO_DIAMANTITA("MINÉRIO DE DIAMANTITA", "Funda na forja para produzir diamantita.", 999, graficos.ArteForja.iconeMineral("minerio-diamantita")),
	MINERIO_VENENITA("MINÉRIO DE VENENITA", "Funda na forja para produzir venenita.", 999, graficos.ArteForja.iconeMineral("minerio-venenita")),
	MINERIO_DRAGONICO("MINÉRIO DRAGÔNICO", "Funda na forja para produzir um lingote dragônico.", 999, graficos.ArteForja.iconeMineral("minerio-dragonico")),
	RUBI("RUBI", "Gema encontrada no subsolo. Pode ser vendida na loja da Vovó.", 999,
			tiles.ArteEscavacao.queda(tiles.ArteEscavacao.RUBI, 0)),
	BARRA_FERRO("LINGOTE DE FERRO", "Produzido na fornalha.", 999, Lingote.FERRO.sprite()),
	BARRA_FERRO_REFORCADO("LINGOTE DE FERRO REFORÇADO", "Ferro refinado na forja com pó de carvão. É a base para produzir aço.", 999, 320, 284, 20, 20),
	BARRA_COBRE("LINGOTE DE COBRE", "Produzido na fornalha. Pode ser usado na bigorna.", 999, 352, 284, 20, 20),

	// FERRAMENTAS
	PICARRETA("PICARETA", "Ferramenta de mineração para trabalhar pedras e minérios.", 999, 496, 0),
	MACHADO("MACHADO", "Ferramenta de corte para trabalhar árvores e madeira.", 999, 528, 0),
	MARRETA("MARRETA", "Ferramenta pesada para golpear materiais resistentes.", 999, 512, 0),
	ENXADA("ENXADA", "Ferramenta agrícola para preparar a terra para o plantio.", 999, 544, 0),
	SERROTE("SERROTE", "Ferramenta para serrar madeira.", 999, 560, 0),
	PEDERNEIRA("PEDERNEIRA", "Produz fagulhas para acender a fornalha.", 999, 112, 0),
	TOCHA("TOCHA", "J coloca no chão. A chuva apaga a chama. Reacenda com a pederneira sob abrigo.", 999, graficos.ArteTocha.IMAGEM),
	ESCADA("ESCADA", "J coloca no cenário ou entrega a escada ao projeto de um alçapão próximo.", 999,
			construcao.Escada.getIcone()),

	LIVRO_MARCENEIRO_I(1, "I"),
	LIVRO_MARCENEIRO_II(2, "II"),
	LIVRO_MARCENEIRO_III(3, "III"),
	LIVRO_MARCENEIRO_IV(4, "IV"),
	LIVRO_MARCENEIRO_V(5, "V"),
	LIVRO_MARCENEIRO_VI("LIVRO SECRETO DO MARCENEIRO",
			"Desbloqueado após concluir os cinco volumes. Reservado para receitas supremas.",
			1, Imagens.ICONE_LIVRO, 6),
	PERGAMINHO("PERGAMINHO", "Documento que pode ser guardado no armário de livros.", 1, Imagens.pergaminho()),
	MOTOR_BARCO("MOTOR DO BARCO", "Motor avulso que pode ser vendido na loja da Vovó.", 1, 208, 48),
	MOTOR_SERRA("MOTOR DA SERRA", "Motor padrão da serra circular, com 100% de potência.", 99, 208, 48),
	MOTOR_SERRA_REFORCADO("MOTOR REFORÇADO", "A serra circular corta a 1,5× da velocidade padrão.", 99, 240, 48),
	MOTOR_SERRA_INDUSTRIAL("MOTOR INDUSTRIAL", "A serra circular corta ao dobro da velocidade padrão.", 99, 224, 48),
	LAMPIAO("LAMPIÃO", "Resiste à chuva. Use J para pendurar na altura do rosto. Pule para colocar mais alto.", 999, 192, 48),
	PO_DE_PEDRA("PÓ DE PEDRA", "Resultado de triturar pedras.", 999, Imagens.po(0x85848d, 0xc6c4c9)),
	PO_DE_CARVAO("PÓ DE CARVÃO", "Resultado de triturar carvão.", 999, Imagens.po(0x282531, 0x696373)),
	SERRAGEM("PÓ DE MADEIRA (SERRAGEM)", "Resultado de triturar um tronco. Usado na receita do filtro de óleo.", 999,
			Imagens.po(0x9a653b, 0xeac38a)),
	RESIDUO_TRITURADO("RESÍDUO TRITURADO", "Mistura de partículas produzida pelo triturador.", 999,
			Imagens.po(0x55496e, 0xa79bb6)),
	BALDE_DAGUA("BALDE D’ÁGUA", "Água coletada na bomba manual.", 99,
			new Spritsheet("/res/balde-dagua.png").spritsheet),
	BALDE_MADEIRA("BALDE DE MADEIRA", "Selecione na hotbar e pressione J para colocá-lo no chão.", 99, objetos.Balde.getIconeMadeira()),
	BALDE_METAL("BALDE DE METAL", "Selecione na hotbar e pressione J para colocá-lo no chão.", 99, objetos.Balde.getIcone()),
	ACO("LINGOTE DE AÇO", "Fundido com ferro reforçado e pó de carvão.", 99, Lingote.ACO.sprite()),
	BRONZE("LINGOTE DE BRONZE", "Obtido na fornalha a partir de minério de bronze.", 999, Lingote.BRONZE.sprite()),
	OURO("LINGOTE DE OURO", "Obtido na forja a partir de uma pepita de ouro.", 99, Lingote.OURO.sprite()),
	ACO_MELHORADO("LINGOTE DE AÇO REFORÇADO", "Aço combinado com pó de cobre e pó de pedra.", 99, Lingote.ACO_REFORCADO.sprite()),
	ADAMANTITA("LINGOTE DE ADAMANTITA", "Aço reforçado ligado a pó de ferro puro e pó de pedra.", 99, Lingote.ADAMANTITA.sprite()),
	ACO_MAGICO("LINGOTE DE VENENITA", "Obtido na forja a partir de minério de venenita.", 99, Lingote.VENENITA.sprite()),
	ACO_MALIGNO("LINGOTE DE DIAMANTITA", "Obtido na forja a partir de minério de diamantita.", 99, Lingote.DIAMANTITA.sprite()),
	DRAGONITA("LINGOTE DRAGÔNICO", "Obtido na forja a partir de minério dragônico.", 99, Lingote.DRAGONITA.sprite()),
	ACO_LENDARIO("LINGOTE DE CURA LENDÁRIA", "Lingote dragônico combinado com pó de ferro puro e pó de rubi.", 99, Lingote.CURA_LENDARIA.sprite()),
	SUPREMO("LINGOTE SUPREMO", "Fusão dos doze lingotes de base e das ligas anteriores.", 99, Lingote.SUPREMO.sprite()),
	LENDARIO_DOS_DEUSES("LINGOTE LENDÁRIO DOS DEUSES", "Lingote supremo refinado com ouro, lingote dragônico e cura lendária.", 99, Lingote.LENDARIO_DOS_DEUSES.sprite()),
	ESPADA("ESPADA", "Arma forjada. Também corta bambu e quebra caixas.", 1, 464, 0),
	MACA_DE_GUERRA("MAÇA DE GUERRA", "Arma de impacto que também quebra pedra.", 1, 480, 0),
	PO_DE_COBRE("PÓ DE COBRE", "Minério de cobre triturado. Usado para produzir aço reforçado.", 999, Imagens.po(0xa3603b, 0xe9a471)),
	PO_DE_RUBI("PÓ DE RUBI", "Rubi triturado. Usado na produção das ligas avançadas da forja.", 999, Imagens.po(0x902649, 0xf27798)),
	ENGRENAGEM_PRINCIPAL("ENGRENAGEM PRINCIPAL", "Instale no primeiro encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.ENGRENAGEM),
	CORREIA_DE_COMANDO("CORREIA DE COMANDO", "Instale no segundo encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.CORREIA),
	FILTRO_DE_OLEO("FILTRO DE ÓLEO", "Instale no terceiro encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.FILTRO),
	AMOLADOR("AMOLADOR", "Selecione na hotbar e pressione J para colocar no chão. Interaja com J para amolar uma ferramenta.", 1, graficos.ArteForja.amolador()),
	ROUPA_MERGULHO("TRAJE ABISSAL", "Selecione na hotbar antes de entrar no mar aberto. Permite mergulhar na zona abissal.", 1, graficos.ArteMergulho.roupa()),
	SUBMARINO("MINISSUBMARINO", "Selecione na hotbar antes de entrar no mar aberto. Permite alcançar 10 km de profundidade.", 1, graficos.ArteMergulho.submarino()),
	JANGADA("JANGADA", "Selecione perto da água e pressione J para embarcar. A ou D com J rema, K desembarca.", 1, graficos.ArteJangada.icone()),

	PO_DE_TERRA("TERRA", 0x6a3a29, 0xba8260),
	PO_DE_BAMBU("BAMBU", 0x65743a, 0xc3cb76),
	PO_DE_GRAVETOS("GRAVETOS", 0x79482a, 0xc88854),
	PO_DE_LENHA("LENHA", 0x67452f, 0xb68360),
	PO_DE_BARROTE_PEQUENO("BARROTE PEQUENO", 0x8b6347, 0xd7ac77),
	PO_DE_BARROTE("BARROTE", 0x80583d, 0xd0a277),
	PO_DE_BARROTE_GRANDE("BARROTE GRANDE", 0x654430, 0xba8959),
	PO_DE_TABUA("TÁBUA", 0x93703e, 0xefd093),
	PO_DE_LINHA("LINHA DE MADEIRA", 0x9a714c, 0xe2af80),
	PO_DE_COLUNA("COLUNA DE MADEIRA", 0x6e4d39, 0xbf906e),
	PO_DE_FERRO("PÓ DE MINÉRIO DE FERRO", "Obtido ao triturar minério de ferro bruto.", 999, Imagens.po(0x596180, 0xa3afcb)),
	PO_DE_FERRO_PURO("PÓ DE FERRO PURO", "Obtido ao triturar um lingote de ferro.", 999, Imagens.po(0x828d99, 0xe2e9ee)),
	PO_DE_FERRO_REFORCADO("FERRO REFORÇADO", 0x738297, 0xf3f8ff),
	PO_DE_COBRE_PURO("PÓ DE COBRE PURO", "Obtido ao triturar um lingote de cobre.", 999, Imagens.po(0xa35436, 0xffb681)),
	PO_DE_PICARETA("PICARETA", 0x495878, 0x92b5c3),
	PO_DE_MACHADO("MACHADO", 0x788477, 0xcbb88e),
	PO_DE_MARRETA("MARRETA", 0x515866, 0xbdc9bc),
	PO_DE_ENXADA("ENXADA", 0x4d645a, 0xa3b48d),
	PO_DE_SERROTE("SERROTE", 0x7b815f, 0xcabd98),
	PO_DE_PEDERNEIRA("PEDERNEIRA", 0x55484e, 0xb7917d),
	PO_DE_TOCHA("TOCHA", 0x774330, 0xd78a50),
	PO_DE_ESCADA("ESCADA", 0x746251, 0xcda47f),
	PO_DE_PAPEL("PAPEL", 0x9b8e6d, 0xe6d6a6),
	PO_DE_MOTOR_BARCO("MOTOR DO BARCO", 0x535d65, 0x9eabb6),
	PO_DE_MOTOR_SERRA("MOTOR DA SERRA", 0x615a68, 0xb4a9bc),
	PO_DE_MOTOR_SERRA_REFORCADO("MOTOR REFORÇADO", 0x5b6d74, 0xb0c0b1),
	PO_DE_MOTOR_SERRA_INDUSTRIAL("MOTOR INDUSTRIAL", 0x475962, 0x8dbed0),
	PO_DE_LAMPIAO("LAMPIÃO", 0x80664a, 0xcfc086),
	PO_DE_BALDE_MADEIRA("BALDE DE MADEIRA", 0x764b2e, 0xbb875c),
	PO_DE_BALDE_METAL("BALDE DE METAL", 0x555d6a, 0xa8b1bc),
	PO_DE_ACO("AÇO", 0x525b72, 0xc4cede),
	PO_DE_ACO_MELHORADO("AÇO REFORÇADO", 0x485e7c, 0xb2d0e3),
	PO_DE_ACO_MAGICO("VENENITA", 0x50316e, 0xe3afff),
	PO_DE_ACO_MALIGNO("DIAMANTITA", 0x14445d, 0x90e3fc),
	PO_DE_ACO_LENDARIO("CURA LENDÁRIA", 0x27572c, 0xc1ff99),
	PO_DE_BRONZE("BRONZE", 0x923a21, 0xffaa63),
	PO_DE_OURO("OURO", 0x8e6411, 0xffea7a),
	PO_DE_ADAMANTITA("ADAMANTITA", 0x494956, 0xe7ecfd),
	PO_DE_DRAGONITA("MINÉRIO DRAGÔNICO", 0x87243a, 0xfe8d92),
	PO_DE_SUPREMO("LINGOTE SUPREMO", 0x5d416e, 0x9cf1e9),
	PO_DOS_DEUSES("LINGOTE LENDÁRIO DOS DEUSES", 0x826c36, 0xfff1a5),
	PO_DE_ESPADA("ESPADA", 0x5a7085, 0xb5cfd8),
	PO_DE_MACA_DE_GUERRA("MAÇA DE GUERRA", 0x536361, 0xa1bfb8),
	PO_DE_ENGRENAGEM_PRINCIPAL("ENGRENAGEM", 0x705b48, 0xc59974),
	PO_DE_CORREIA_DE_COMANDO("CORREIA", 0x4d403c, 0x8a7768),
	PO_DE_FILTRO_DE_OLEO("FILTRO DE ÓLEO", 0x675f48, 0xbcaf6b),
	PO_DE_AMOLADOR("AMOLADOR", 0x575f6b, 0xa6a59e),
	PO_DE_ROUPA_MERGULHO("TRAJE ABISSAL", 0x2f5e61, 0x6d9a91),
	PO_DE_SUBMARINO("MINISSUBMARINO", 0x6e6449, 0xd6b363),
	PO_DE_JANGADA("JANGADA", 0x735438, 0xd4a16e);

	public int getPrecoCompraLivro() {
		return getNivelLivroMarceneiro() == 0 ? 0 : 15 + 5 * (getNivelLivroMarceneiro() - 1);
	}

	public int getValorVenda() {
		return switch (this) {
			case ACO -> 24;
			case ACO_MELHORADO -> 34;
			case ACO_MAGICO -> 52;
			case ACO_MALIGNO -> 68;
			case ACO_LENDARIO -> 84;
			case BRONZE -> 18;
			case MINERIO_BRONZE -> 5;
			case PEPITA_OURO -> 15;
			case MINERIO_DIAMANTITA, MINERIO_VENENITA, MINERIO_DRAGONICO -> 12;
			case OURO -> 30;
			case ADAMANTITA -> 45;
			case DRAGONITA -> 76;
			case SUPREMO -> 180;
			case LENDARIO_DOS_DEUSES -> 320;
			case ESPADA, MACA_DE_GUERRA -> 22;
			case BALDE_DAGUA -> 0;
			case BALDE_MADEIRA -> 6;
			case BALDE_METAL -> 20;
			case PEDRA, TERRA, MADEIRA_FINA, BAMBU, LENHA, PO_DE_PEDRA, PO_DE_CARVAO, SERRAGEM, RESIDUO_TRITURADO -> 1;
			case CARVAO, MADEIRA, BARROTE_PEQUENO -> 2;
			case BARROTE, TABUA, TOCHA, MINERIO_COBRE -> 3;
			case BARROTE_GRANDE, LINHA, MINERIO_FERRO, PERGAMINHO -> 4;
			case COLUNA, ESCADA -> 6;
			case BARRA_COBRE -> 8;
			case BARRA_FERRO -> 10;
			case BARRA_FERRO_REFORCADO -> 12;
			case MOTOR_SERRA, LAMPIAO, ENGRENAGEM_PRINCIPAL, CORREIA_DE_COMANDO, FILTRO_DE_OLEO -> 12;
			case MOTOR_SERRA_REFORCADO, MOTOR_BARCO -> 24;
			case AMOLADOR -> 16;
			case JANGADA -> 24;
			case ROUPA_MERGULHO -> 64;
			case SUBMARINO -> 240;
			case MOTOR_SERRA_INDUSTRIAL -> 38;
			case RUBI -> 18;
			case PO_DE_COBRE -> 3;
			case PO_DE_RUBI -> 18;
			case PO_DE_TERRA, PO_DE_BAMBU, PO_DE_GRAVETOS, PO_DE_LENHA, PO_DE_BARROTE_PEQUENO,
					PO_DE_BARROTE, PO_DE_BARROTE_GRANDE, PO_DE_TABUA, PO_DE_LINHA, PO_DE_COLUNA,
					PO_DE_FERRO, PO_DE_FERRO_PURO, PO_DE_FERRO_REFORCADO, PO_DE_COBRE_PURO, PO_DE_PICARETA, PO_DE_MACHADO,
					PO_DE_MARRETA, PO_DE_ENXADA, PO_DE_SERROTE, PO_DE_PEDERNEIRA, PO_DE_TOCHA,
					PO_DE_ESCADA, PO_DE_PAPEL, PO_DE_MOTOR_BARCO, PO_DE_MOTOR_SERRA, PO_DE_MOTOR_SERRA_REFORCADO,
					PO_DE_MOTOR_SERRA_INDUSTRIAL, PO_DE_LAMPIAO, PO_DE_BALDE_MADEIRA, PO_DE_BALDE_METAL, PO_DE_ACO,
					PO_DE_ACO_MELHORADO, PO_DE_ACO_MAGICO, PO_DE_ACO_MALIGNO, PO_DE_ACO_LENDARIO,
					PO_DE_BRONZE, PO_DE_OURO, PO_DE_ADAMANTITA, PO_DE_DRAGONITA, PO_DE_SUPREMO, PO_DOS_DEUSES,
					PO_DE_ESPADA, PO_DE_MACA_DE_GUERRA,
					PO_DE_ENGRENAGEM_PRINCIPAL, PO_DE_CORREIA_DE_COMANDO, PO_DE_FILTRO_DE_OLEO, PO_DE_AMOLADOR, PO_DE_ROUPA_MERGULHO,
					PO_DE_SUBMARINO, PO_DE_JANGADA -> 1;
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

	TipoItem(String materialMoido, int corBase, int corLuz) {
		this("PÓ DE " + materialMoido, "Obtido no triturador.", 999, Imagens.po(corBase, corLuz));
	}

	TipoItem(int nivel, String romano) {
		this("LIVRO DO MARCENEIRO " + romano,
				"Volume " + romano + ". Leia na aba Livros do inventário para aprender Marcenaria.",
				1, Imagens.ICONE_LIVRO, nivel);
	}

	public int getNivelLivroMarceneiro() {
		return nivelLivroMarceneiro;
	}

	public boolean ehLivroSecretoMarceneiro() {
		return this == LIVRO_MARCENEIRO_VI;
	}

	// CONTRUTOR MANTÉM OS ITENS EXISTENTES COM RECORTE DE 16 X 16.
	TipoItem(String nome,String descricao,int limitePilha,BufferedImage sprite) {
		this(nome, descricao, limitePilha, sprite, 0);
	}

	private TipoItem(String nome, String descricao, int limitePilha, BufferedImage sprite, int nivelLivroMarceneiro) {
		this.nome = nome;
		this.descricao = descricao;
		this.limitePilha = limitePilha;
		this.sprite = sprite;
		this.spriteColetavel = nivelLivroMarceneiro == 0 ? sprite : Imagens.livroColetavel(sprite);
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
		private static final BufferedImage ICONE_LIVRO = recortarLivroDaAbaEstudar();

		private static BufferedImage po(int base, int luz) {
			var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			var g = imagem.createGraphics();
			try {
				g.setColor(new Color(base));
				g.fillPolygon(new int[] {1, 4, 7, 11, 15, 13, 3}, new int[] {12, 9, 6, 8, 12, 14, 14}, 7);
				g.setColor(new Color(luz));
				g.fillRect(6, 8, 3, 1);
				g.fillRect(10, 10, 2, 1);
				g.fillRect(4, 11, 2, 1);
				g.fillRect(2, 5, 1, 1);
				g.fillRect(12, 6, 1, 1);
			} finally {
				g.dispose();
			}
			return imagem;
		}

		private static BufferedImage recortarLivroDaAbaEstudar() {
			BufferedImage aba = new Spritsheet("/res/menus/inventario.png").getSprite(107, 3, 24, 24);
			BufferedImage icone = new BufferedImage(aba.getWidth(), aba.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < aba.getHeight(); y++) {
				for (int x = 0; x < aba.getWidth(); x++) {
					int pixel = aba.getRGB(x, y);
					// Remove o fundo turquesa e a borda clara da aba.
					if (pixel != 0xff00ecdc && pixel != 0xff79fff6) icone.setRGB(x, y, pixel);
				}
			}
			return icone;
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

		private static BufferedImage livroColetavel(BufferedImage volume) {
			// Mantém a área de colisão do livro no chão e alinha a arte à base.
			BufferedImage imagem = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
			var g = imagem.createGraphics();
			g.drawImage(volume, (imagem.getWidth() - volume.getWidth()) / 2,
					imagem.getHeight() - volume.getHeight(), null);
			g.dispose();
			return imagem;
		}
	}

	public boolean ehMotorDaSerra() {
		return this == MOTOR_SERRA || this == MOTOR_SERRA_REFORCADO || this == MOTOR_SERRA_INDUSTRIAL;
	}

	// METODO QUE DECIDE QUE SÓ AS FERRAMENTAS OCUPARAM OS SLOTS DA LATEAL
	public boolean podeEquiparNaLateral() {
		return this == MACHADO || this == PICARRETA || this == MARRETA || this == ENXADA || this == SERROTE
				|| this == PEDERNEIRA || this == ESPADA || this == MACA_DE_GUERRA;
	}

	public boolean temDurabilidade() {
		return this == MACHADO || this == PICARRETA || this == MARRETA
				|| this == ESPADA || this == MACA_DE_GUERRA;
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
