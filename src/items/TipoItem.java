package items;

import java.awt.Color;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import graficos.ArteForja.Lingote;

// CLASSE QUE CRIA TODOS OS ITENS COLETAVEIS DO JOGO 
public enum TipoItem {

	// EDITE AQUI: NOME, DESCRIÇÃO, LIMITE POR PILHA, X E Y DO ÍCONE.
	TERRA("TERRA", "Escave o solo para obter terra. Use-a na construção de canteiros.", 999, tiles.ArteEscavacao.queda(tiles.ArteEscavacao.TERRA, 0)),
	PEDRA("PEDRA", "Quebre rochas com a marreta ou a picareta. Use as pedras na fornalha, na forja ou no triturador.", 999, 16, 80),
	CARVAO("CARVÃO", "Quebre rochas com veios de carvão na mina. Use-o como combustível ou triture para obter grafite.", 999, 0, 80),
	MADEIRA("TRONCO CORTADO", "Serre um tronco grande caído. Use a madeira na serra circular ou corte com o machado para obter lenha.", 999, 32, 80),
	BAMBU("BAMBU", "Corte bambus no bambuzal. Combine dois bambus com serragem para fabricar a correia do motor.", 999, 80, 80),
	MADEIRA_FINA("GRAVETOS", "Derrube uma árvore ou quebre caixas. Use os gravetos para construir baús e escadas.", 999, 96, 80),
	LENHA("MADEIRA PARA FOGO", "Corte troncos serrados com o machado. A lenha alimenta a fornalha.", 999, 48, 80),

	// PRODUTOS OBTIDOS NOS CORTES DA SERRA CIRCULAR.
	BARROTE_PEQUENO("BARROTE PEQUENO", "Cortado na serra circular. Use na construção do armário de livros.", 999, 112, 80, 16, 16),
	BARROTE("BARROTE", "Corte madeira na serra circular. Passe o barrote no triturador para obter serragem.", 999, 128, 80, 16, 16),
	BARROTE_GRANDE("BARROTE GRANDE", "Cortado na serra circular. Recolha no inventário e jogue no projeto para construir blocos de madeira.", 999, 144, 72, 21, 24),
	TABUA("TÁBUA", "Corte troncos na serra circular. Use as tábuas para montar uma longarina ou jangada.", 999, 272, 91, 48, 5),
	LINHA("LINHA", "Produza na serra circular. Serve de estrutura para a longarina, a coberta e o galpão.", 999, 224, 87, 48, 9),
	COLUNA("COLUNA", "Produza na serra circular. Transporte a peça no ombro ou triture para obter serragem.", 999, 176, 80, 48, 16),

	// MATERIAIS DE METAL
	MINERIO_FERRO("MINÉRIO DE FERRO", "Extraia de rochas na mina. Derreta na fornalha para produzir lingotes de ferro.", 999, 16, 64, 16, 16),
	MINERIO_COBRE("MINÉRIO DE COBRE", "Extraia de rochas na mina. Derreta na fornalha para produzir lingotes de cobre.", 999, 32, 64, 16, 16),
	MINERIO_BRONZE("MINÉRIO DE BRONZE", "Extraia de rochas na mina. Derreta na fornalha para produzir bronze.", 999, graficos.ArteForja.iconeMineral("minerio-bronze")),
	PEPITA_OURO("PEPITA DE OURO", "Extraia de rochas na mina. Funda a pepita na fornalha para produzir ouro.", 999, graficos.ArteForja.iconeMineral("pepita-ouro")),
	MINERIO_DIAMANTITA("MINÉRIO DE DIAMANTITA", "Extraia de rochas na mina. Derreta na fornalha para obter diamantita bruta.", 999, graficos.ArteForja.iconeMineral("minerio-diamantita")),
	MINERIO_VENENITA("MINÉRIO DE VENENITA", "Extraia de rochas na mina. Derreta na fornalha para obter venenita bruta.", 999, graficos.ArteForja.iconeMineral("minerio-venenita")),
	MINERIO_DRAGONICO("MINÉRIO DRAGÔNICO", "Extraia de rochas na mina. Derreta na fornalha para obter um lingote dragônico bruto.", 999, graficos.ArteForja.iconeMineral("minerio-dragonico")),
	RUBI("RUBI", "Gema encontrada no subsolo. Pode ser vendida na loja da Vovó.", 999,
			tiles.ArteEscavacao.queda(tiles.ArteEscavacao.RUBI, 0)),
	BARRA_FERRO("LINGOTE DE FERRO", "Funda minério de ferro na fornalha. Refine o lingote com grafite na forja rústica.", 999, Lingote.FERRO.sprite()),
	BARRA_FERRO_REFORCADO("LINGOTE DE FERRO REFORÇADO", "Ferro refinado na forja com pó de carvão. É a base para produzir aço.", 999, Lingote.FERRO_REFORCADO.sprite()),
	BARRA_COBRE("LINGOTE DE COBRE", "Funda cobre na fornalha. Use o lingote para fabricar um filtro de óleo ou um motor de serra.", 999, Lingote.COBRE.sprite()),

	// FERRAMENTAS
	PICARRETA("PICARETA", "Recompensa do lenhador. Quebre rochas na mina para extrair minérios.", 999, 496, 0),
	MACHADO("MACHADO", "Compre no lenhador após a limpeza de Nico. Use o machado para derrubar árvores e cortar lenha.", 999, 528, 0),
	MARRETA("MARRETA", "Recompensa do lenhador. Finalize construções ou quebre pedras com cinco golpes.", 999, 512, 0),
	ENXADA("ENXADA", "Recompensa do lenhador. Prepare a terra dos canteiros para plantar.", 999, 544, 0),
	SERROTE("SERROTE", "Recompensa do lenhador. Serre o toco ou o tronco caído para obter troncos cortados.", 999, 560, 0),
	PEDERNEIRA("PEDERNEIRA", "Recompensa do lenhador. Acende lareiras, fornalhas e tochas.", 999, 112, 0),
	TOCHA("TOCHA", "Fabrique na aba Construir. Ilumina o caminho. Se a chuva apagar a chama, use a pederneira.", 999, graficos.ArteTocha.IMAGEM),
	ESCADA("ESCADA", "Monte com gravetos na aba Construir. Use para subir entre pisos ou completar um alçapão.", 999,
			construcao.Escada.getIcone()),

	LIVRO_MARCENEIRO_I(1, "I"), LIVRO_MARCENEIRO_II(2, "II"),
	LIVRO_MARCENEIRO_III(3, "III"),
	LIVRO_MARCENEIRO_IV(4, "IV"),
	LIVRO_MARCENEIRO_V(5, "V"),
	LIVRO_MARCENEIRO_VI("LIVRO SECRETO DO MARCENEIRO",
			"Desbloqueado após concluir os cinco volumes. Reservado para receitas supremas.",
			1, Imagens.ICONE_LIVRO, 6),
	PERGAMINHO("PERGAMINHO", "Documento que pode ser guardado no armário de livros.", 1, Imagens.pergaminho()),
	MOTOR_BARCO("MOTOR DO BARCO", "Motor avulso que pode ser vendido na loja da Vovó.", 1, 208, 48),
	MOTOR_SERRA("MOTOR DA SERRA", "Combine ferro reforçado e cobre na aba Construir. Instale na serra circular para cortar troncos.", 99, 208, 48),
	MOTOR_SERRA_REFORCADO("MOTOR REFORÇADO", "Fabrique com aço na aba Construir. Aumenta a velocidade da serra circular em 50%.", 99, 240, 48),
	MOTOR_SERRA_INDUSTRIAL("MOTOR INDUSTRIAL", "Fabrique com aço reforçado na aba Construir. Dobra a velocidade da serra circular.", 99, 224, 48),
	LAMPIAO("LAMPIÃO", "Faça com gravetos e minério de cobre. Pendure para iluminar o cenário mesmo na chuva.", 999, 192, 48),
	PO_DE_PEDRA("PÓ DE PEDRA", "Triture pedras. Use o pó na forja rústica para produzir aço reforçado e adamantita.", 999, Imagens.poDaFolha(64, 48)),
	PO_DE_CARVAO("GRAFITE", "Triture carvão para obter grafite. Use na forja para refinar ferro e produzir aço.", 999, Imagens.poDaFolha(32, 0)),
	SERRAGEM("SERRAGEM", "Triture madeira ou bambu. Combine a serragem com dois bambus para criar a correia de comando.", 999,
			Imagens.poDaFolha(96, 16)),
	MOCHILA("MOCHILA", "Libera um espaço na barra.", 1, Imagens.mochila()),
    BALDE_DAGUA("BALDE D’ÁGUA", "Água coletada na bomba manual.", 99,
			new Spritsheet("/res/balde-dagua.png").spritsheet),
	BALDE_MADEIRA("BALDE DE MADEIRA", "Fabrique com barrotes pequenos. Coloque sob a bomba manual para coletar água.", 99, objetos.Balde.getIconeMadeira()),
	BALDE_METAL("BALDE DE METAL", "Fabrique com ferro reforçado ou compre da Vovó. Use na bomba manual para coletar água.", 99, objetos.Balde.getIcone()),
	ACO("LINGOTE DE AÇO", "Fundido com ferro reforçado e pó de carvão.", 999, Lingote.ACO.sprite()),
	BRONZE("LINGOTE DE BRONZE", "Obtido na fornalha a partir de minério de bronze.", 999, Lingote.BRONZE.sprite()),
	OURO("LINGOTE DE OURO", "Obtido na fornalha a partir de uma pepita de ouro.", 999, Lingote.OURO.sprite()),
	ACO_MELHORADO("LINGOTE DE AÇO REFORÇADO", "Aço combinado com pó de cobre e pó de pedra.", 999, Lingote.ACO_REFORCADO.sprite()),
	ADAMANTITA("LINGOTE DE ADAMANTITA", "Aço reforçado ligado a pó de ferro e pó de pedra.", 999, Lingote.ADAMANTITA.sprite()),
	ACO_MAGICO("LINGOTE DE VENENITA", "Venenita bruta aprimorada com pó de ferro.", 999, Lingote.VENENITA.sprite()),
	ACO_MALIGNO("LINGOTE DE DIAMANTITA", "Diamantita bruta aprimorada com pó de aço reforçado e pó de pedra.", 999, Lingote.DIAMANTITA.sprite()),
	DRAGONITA("LINGOTE DRAGÔNICO", "Lingote dragônico bruto aprimorado na bigorna da forja rústica.", 999, Lingote.DRAGONITA.sprite()),
	VENENITA_BRUTA("LINGOTE DE VENENITA BRUTA", "Aprimore na forja rústica com pó de ferro.", 999, graficos.ArteForja.lingoteBruto(Lingote.VENENITA)),
	DIAMANTITA_BRUTA("LINGOTE DE DIAMANTITA BRUTA", "Aprimore na forja rústica com pó de aço reforçado e pó de pedra.", 999, graficos.ArteForja.lingoteBruto(Lingote.DIAMANTITA)),
	DRAGONITA_BRUTA("LINGOTE DRAGÔNICO BRUTO", "Aqueça na forja rústica e martele na bigorna para aprimorar.", 999, graficos.ArteForja.lingoteBruto(Lingote.DRAGONITA)),
	ACO_LENDARIO("LINGOTE DE CURA LENDÁRIA", "Lingote dragônico combinado com pó de ferro e pó de rubi.", 999, Lingote.CURA_LENDARIA.sprite()),
	SUPREMO("LINGOTE SUPREMO", "Fusão dos doze lingotes de base e das ligas anteriores.", 999, Lingote.SUPREMO.sprite()),
	LENDARIO_DOS_DEUSES("LINGOTE LENDÁRIO DOS DEUSES", "Lingote supremo refinado com ouro, lingote dragônico e cura lendária.", 999, Lingote.LENDARIO_DOS_DEUSES.sprite()),
	ESPADA("ESPADA", "Arma forjada. Também corta bambu e quebra caixas.", 1, 464, 0),
	MACA_DE_GUERRA("MAÇA DE GUERRA", "Arma de impacto que também quebra pedra.", 1, 480, 0),
	PO_DE_COBRE("PÓ DE MINÉRIO DE COBRE", "Minério de cobre triturado. Usado para produzir aço reforçado.", 999, Imagens.poDaFolha(16, 96)),
	PO_DE_RUBI("PÓ DE RUBI", "Rubi triturado. Usado na produção das ligas avançadas da forja.", 999, Imagens.po(0x902649, 0xf27798)),
	ENGRENAGEM_PRINCIPAL("ENGRENAGEM PRINCIPAL", "Use dois lingotes de ferro reforçado. Instale no primeiro encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.ENGRENAGEM),
	CORREIA_DE_COMANDO("CORREIA DE COMANDO", "Combine dois bambus com serragem. Instale no segundo encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.CORREIA),
	FILTRO_DE_OLEO("FILTRO DE ÓLEO", "Combine um lingote de cobre com carvão. Instale no terceiro encaixe do motor do barco.", 99, graficos.ArteInteriorBarco.FILTRO),
	AMOLADOR("AMOLADOR", "Fabrique na aba Construir. Coloque no chão e use para afiar ferramentas.", 1, graficos.ArteForja.amolador()),
	ROUPA_MERGULHO("TRAJE ABISSAL", "Compre da Vovó. Selecione na hotbar para mergulhar na zona abissal.", 1, graficos.ArteMergulho.roupa()),
	SUBMARINO("MINISSUBMARINO", "Compre da Vovó. Selecione na hotbar antes de entrar no mar aberto para descer até 10 km.", 1, graficos.ArteMergulho.submarino()),
	JANGADA("JANGADA", "Monte com tábuas e gravetos. Embarque perto da água e reme para atravessar o rio.", 1, graficos.ArteJangada.iconeMenu()),

	PO_DE_TERRA("TERRA", 0x6a3a29, 0xba8260),
	PO_DE_FERRO("PÓ DE MINÉRIO DE FERRO", "Obtido ao triturar minério de ferro bruto.", 999, Imagens.PO_FERRO),
	PO_DE_FERRO_PURO("PÓ DE FERRO", "Triture um lingote de ferro. Use o pó para produzir adamantita e venenita na forja.", 999, Imagens.PO_FERRO),
	PO_DE_FERRO_REFORCADO("PÓ DE FERRO REFORÇADO", Imagens.poDaFolha(32, 288)),
	PO_DE_COBRE_PURO("PÓ DE COBRE", "Obtido ao triturar um lingote de cobre.", 999, Imagens.poDaFolha(32, 224)),
	PO_DE_ACO("PÓ DE AÇO", Imagens.poDaFolha(32, 192)),
	PO_DE_ACO_MELHORADO("PÓ DE AÇO REFORÇADO", Imagens.poDaFolha(32, 288)),
	PO_DE_ACO_MAGICO("PÓ DE VENENITA", Imagens.poDaFolha(32, 352)),
	PO_DE_ACO_MALIGNO("PÓ DE DIAMANTITA", Imagens.poDaFolha(32, 384)),
	PO_DE_ACO_LENDARIO("PÓ DE CURA LENDÁRIA", Imagens.poDaFolha(32, 448)),
	PO_DE_BRONZE("PÓ DE BRONZE", Imagens.poDaFolha(32, 224)),
	PO_DE_OURO("PÓ DE OURO", Imagens.poDaFolha(32, 256)),
	PO_DE_ADAMANTITA("PÓ DE ADAMANTITA", Imagens.poDaFolha(32, 320)),
	PO_DE_DRAGONITA("PÓ DRAGÔNICO", Imagens.poDaFolha(32, 416)),
	PO_DE_SUPREMO("PÓ SUPREMO", Imagens.poDaFolha(96, 448)),
	PO_DOS_DEUSES("PÓ LENDÁRIO DOS DEUSES", 0x826c36, 0xfff1a5),
	SAL_GEMA("SAL-GEMA", "Encontrado em pedras no fundo do mar. Triture para obter sal.", 999, Imagens.FOLHA_POS.getSprite(0, 48, 16, 16)),
	SAL("SAL", "Obtido ao triturar sal-gema.", 999, Imagens.poDaFolha(16, 48)),
	PO_DE_MINERIO_BRONZE("PÓ DE MINÉRIO DE BRONZE", Imagens.poDaFolha(16, 112)),
	PO_DE_MINERIO_OURO("PÓ DE MINÉRIO DE OURO", Imagens.poDaFolha(16, 64)),
	PO_DE_MINERIO_VENENITA("PÓ DE MINÉRIO DE VENENITA", Imagens.poMinerioVenenita()),
	PO_DE_MINERIO_DIAMANTITA("PÓ DE MINÉRIO DE DIAMANTITA", Imagens.poDaFolha(16, 128)),
	PO_DE_MINERIO_DRAGONICO("PÓ DE MINÉRIO DRAGÔNICO", Imagens.poDaFolha(16, 80)),
	PONTA_MACHADO("CABEÇA DE MACHADO"),
	PONTA_PICARRETA("CABEÇA DE PICARETA"),
	PONTA_MARRETA("CABEÇA DE MARRETA"),
	PONTA_ENXADA("LÂMINA DE ENXADA"),
	PONTA_SERROTE("LÂMINA DE SERROTE"),
	PONTA_ESPADA("LÂMINA DE ESPADA"),
	PONTA_MACA_DE_GUERRA("CABEÇA DE MAÇA"),
	CABO_FORJADO("CABO FORJADO"),

	GARRAFA_VIDRO("GARRAFA DE VIDRO", "Recolha na areia ou no mar. Venda ao Nico no ferro-velho para a missão Maré limpa.", 999, 128, 168, 16, 24),
	LATINHA("LATINHA", "Recolha na areia ou no mar. Venda ao Nico no ferro-velho para a missão Maré limpa.", 999, 80, 160),
	GARRAFA_PLASTICA("GARRAFA DE PLÁSTICO", "Recolha na areia ou no mar. Venda ao Nico no ferro-velho para a missão Maré limpa.", 999, 144, 176),
	CAIXA_PAPELAO("CAIXA DE PAPELÃO", "Recolha na areia ou no mar. Venda ao Nico no ferro-velho para a missão Maré limpa.", 999, 96, 144, 32, 16),
    PROJETO_LENHADOR("PROJETO DO LENHADOR", "Recompensa dos pedidos do lenhador. Leia na aba Ler para desbloquear receitas de construção.", 1, Imagens.ICONE_LIVRO, 0),
    BANANA("BANANA",2,new java.awt.Color(0xffd333)),
    LARANJA("LARANJA",4,new java.awt.Color(0xff8626)),
    MACA("MAÇÃ",6,new java.awt.Color(0xea3142)),
    UVA("UVA",8,new java.awt.Color(0xb34fd2));

    public static final java.util.List<TipoItem> FRUTAS=java.util.List.of(BANANA,LARANJA,MACA,UVA);
    private int cura;
    public int cura(){return cura;}

    TipoItem(String nome,int vida,java.awt.Color cor){
        this(nome,"Use U na hotbar para recuperar "+vida+" de vida.",99,iconeFruta(vida,cor.getRGB()));
        cura=vida;
    }

    private static BufferedImage iconeFruta(int vida,int cor){
        var img=new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB);
        var g=img.createGraphics();
        try{
            var borda=new java.awt.Color(0x341828);
            g.setColor(borda);
            g.fillRect(7,1,2,5);
            g.fillRect(9,0,5,4);
            g.setColor(new java.awt.Color(0x76b727));
            g.fillRect(9,1,4,2);
            if(vida==2){
                g.setComposite(java.awt.AlphaComposite.Clear);
                g.fillRect(0,0,16,16);
                g.setComposite(java.awt.AlphaComposite.SrcOver);
                g.setColor(borda);
                g.fillRect(12,3,3,6);
                g.fillArc(0,0,16,15,172,184);
                g.setColor(new java.awt.Color(cor));
                g.fillArc(1,0,14,13,175,180);
                g.fillRect(12,6,2,4);
                g.setComposite(java.awt.AlphaComposite.Clear);
                g.fillOval(0,-2,12,12);
            }else if(vida==8){
                for(int i=0;i<3;i++)for(int j=0;j<3-i;j++){
                    int x=2*i+4*j+1,y=4+3*i;
                    g.setColor(borda);g.fillOval(x,y,6,6);
                    g.setColor(new java.awt.Color(cor));g.fillOval(x+1,y+1,4,4);
                    g.setColor(java.awt.Color.PINK);g.fillRect(x+2,y+2,1,1);
                }
            }else{
                g.setColor(borda);g.fillRoundRect(1,4,14,12,9,9);
                g.setColor(new java.awt.Color(cor));g.fillRoundRect(2,5,12,10,8,8);
                g.setColor(new java.awt.Color(0xffdf98));g.fillRect(4,7,2,3);
            }
        }finally{g.dispose();}
        return img;
    }

	TipoItem(String nomePeca) {
		this(nomePeca, "Peça de uma versão anterior da forja.", 1, Lingote.FERRO.sprite());
	}

	public TipoItem ferramentaDaPonta() {
		return name().startsWith("PONTA_") ? valueOf(name().substring("PONTA_".length())) : null;
	}

	public boolean ehPecaForjada() {
		return this == CABO_FORJADO || name().startsWith("PONTA_");
	}

	public int getPrecoCompraLivro() {
		return getNivelLivroMarceneiro() == 0 ? 0 : 15 + 5 * (getNivelLivroMarceneiro() - 1);
	}

	public int getValorVenda() {
		return switch (this) {
			case PONTA_MACHADO, PONTA_PICARRETA, PONTA_MARRETA, PONTA_ENXADA, PONTA_SERROTE,
					PONTA_ESPADA, PONTA_MACA_DE_GUERRA, CABO_FORJADO -> 0;
			case ACO -> 24;
			case ACO_MELHORADO -> 34;
			case ACO_MAGICO -> 52;
			case ACO_MALIGNO -> 68;
			case ACO_LENDARIO -> 84;
			case BRONZE -> 18;
			case MINERIO_BRONZE -> 5;
			case PEPITA_OURO -> 15;
			case MINERIO_DIAMANTITA, MINERIO_VENENITA, MINERIO_DRAGONICO -> 12;
			case VENENITA_BRUTA, DIAMANTITA_BRUTA, DRAGONITA_BRUTA -> 18;
			case OURO -> 30;
			case ADAMANTITA -> 45;
			case DRAGONITA -> 76;
			case SUPREMO -> 180;
			case LENDARIO_DOS_DEUSES -> 320;
			case ESPADA, MACA_DE_GUERRA -> 22;
			case MOCHILA, BALDE_DAGUA, GARRAFA_VIDRO, LATINHA, GARRAFA_PLASTICA, CAIXA_PAPELAO, PROJETO_LENHADOR, BANANA, LARANJA, MACA, UVA -> 0;
			case BALDE_MADEIRA -> 6;
			case BALDE_METAL -> 20;
			case PEDRA, TERRA, MADEIRA_FINA, BAMBU, LENHA, PO_DE_PEDRA, PO_DE_CARVAO, SERRAGEM -> 1;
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
			case PO_DE_TERRA,
					PO_DE_FERRO, PO_DE_FERRO_PURO, PO_DE_FERRO_REFORCADO, PO_DE_COBRE_PURO,
					PO_DE_ACO,
					PO_DE_ACO_MELHORADO, PO_DE_ACO_MAGICO, PO_DE_ACO_MALIGNO, PO_DE_ACO_LENDARIO,
					PO_DE_BRONZE, PO_DE_OURO, PO_DE_ADAMANTITA, PO_DE_DRAGONITA, PO_DE_SUPREMO, PO_DOS_DEUSES,
					SAL_GEMA, SAL, PO_DE_MINERIO_BRONZE, PO_DE_MINERIO_OURO,
					PO_DE_MINERIO_VENENITA, PO_DE_MINERIO_DIAMANTITA, PO_DE_MINERIO_DRAGONICO -> 1;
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

	TipoItem(String materialMoido, BufferedImage sprite) {
		this("PÓ DE " + materialMoido, "Obtido no triturador.", 999, sprite);
	}

	TipoItem(int nivel, String romano) {
		this("LIVRO DO MARCENEIRO " + romano,
				"Volume " + romano + ". Compre da Vovó e leia na aba Ler para aprender marcenaria.",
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
		this(nome, descricao, limitePilha, sprite,
				nivelLivroMarceneiro == 0 ? sprite : Imagens.livroColetavel(sprite), nivelLivroMarceneiro);
	}

	private record SpritesPo(BufferedImage icone, BufferedImage coletavel) {}

	TipoItem(String nome, String descricao, int limitePilha, SpritesPo sprites) {
		this(nome, descricao, limitePilha, sprites.icone(), sprites.coletavel(), 0);
	}

	private TipoItem(String nome, String descricao, int limitePilha, BufferedImage sprite,
			BufferedImage spriteColetavel, int nivelLivroMarceneiro) {
		this.nome = nome;
		this.descricao = descricao;
		this.limitePilha = limitePilha;
		this.sprite = sprite;
		this.spriteColetavel = spriteColetavel;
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

		private static final Spritsheet FOLHA_POS = new Spritsheet("/res/items/todos os pos..png");
		private static final BufferedImage PO_FERRO = poDaFolha(32, 160);
		private static final BufferedImage MODELO_PO = poDaFolha(32, 0);
		private static final BufferedImage MODELO_PO_COLETAVEL = spritePo(32, 0);

		private static BufferedImage poDaFolha(int x, int y) { return FOLHA_POS.getSprite(x, y, 32, 16); }

		private static BufferedImage spritePo(int x, int y) {
			var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			var desenho = imagem.createGraphics();
			try {
				graficos.SpritePixel.desenhar(desenho, FOLHA_POS.getSprite(x, y, 32, 16), 0, 8, 16, 8, null);
			} finally {
				desenho.dispose();
			}
			return imagem;
		}

		private static SpritesPo po(int base, int luz) {
			return new SpritesPo(colorirPo(MODELO_PO, base, luz), colorirPo(MODELO_PO_COLETAVEL, base, luz));
		}

		private static BufferedImage poMinerioVenenita() {
			return colorirPo(MODELO_PO, 0x50316e, 0xe3afff);
		}

		private static BufferedImage colorirPo(BufferedImage fonte, int base, int luz) {
			var imagem = new BufferedImage(fonte.getWidth(), fonte.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < fonte.getHeight(); y++) {
				for (int x = 0; x < fonte.getWidth(); x++) {
					int original = fonte.getRGB(x, y);
					if (original >>> 24 == 0) continue;
					int cinza = ((original >> 16 & 255) + (original >> 8 & 255) + (original & 255)) / 3;
					double intensidade = Math.clamp((cinza - 8) / 90.0, 0, 1);
					int r = canalPo(base >> 16 & 255, luz >> 16 & 255, intensidade);
					int g = canalPo(base >> 8 & 255, luz >> 8 & 255, intensidade);
					int b = canalPo(base & 255, luz & 255, intensidade);
					imagem.setRGB(x, y, (original & 0xff000000) | (r << 16) | (g << 8) | b);
				}
			}
			return imagem;
		}

		private static int canalPo(int base, int luz, double intensidade) {
			return (int) Math.round(base * .35 + (luz - base * .35) * intensidade);
		}

		private static BufferedImage recortarLivroDaAbaEstudar() {
			BufferedImage aba = new Spritsheet("/res/menus/inventario.png").getSprite(92, 9, 24, 24);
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

		private static BufferedImage mochila() {
            BufferedImage aba = new Spritsheet("/res/menus/inventario.png").getSprite(31,9,24,23);
            BufferedImage icone = new BufferedImage(24,23,BufferedImage.TYPE_INT_ARGB);
            for(int y=0;y<23;y++) for(int x=0;x<24;x++){
                int cor=aba.getRGB(x,y);
                if(cor!=aba.getRGB(0,0) && cor!=aba.getRGB(0,22))icone.setRGB(x,y,cor);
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

	public boolean ehEquipamentoForjavel() {
		return podeEquiparNaLateral() && this != PEDERNEIRA;
	}

	// METODOS ACESSORES
	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		if(world.Rota.ativa()){
            if(this==MACHADO)return "Machado de Nico. Equipe na lateral para derrubar árvores. Bento faz reparos.";
            if(this==PICARRETA)return "Picareta de Bento. Reforce a ponta para extrair minério.";
            if(this==LATINHA || this==GARRAFA_VIDRO)return "Recolha à mão e venda ao Nico no ferro-velho com U.";
        }
        return descricao;
	}

	public int getLimitePilha() {
		return limitePilha;
	}

	public BufferedImage getSprite() {
		if (this == CABO_FORJADO) return graficos.ArteForja.caboForjado(1);
		if (ehPecaForjada()) return graficos.ArteForja.pontaForjada(ferramentaDaPonta(), 1);
		return sprite;
	}

	public BufferedImage getSpriteColetavel() {
		BufferedImage lingote = graficos.ArteForja.iconeLingoteInventario(this);
		return lingote != null ? lingote : spriteColetavel;
	}

}
