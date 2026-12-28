package inventario;

import java.awt.image.BufferedImage;
import java.util.Arrays;

import construcao.CasaDeMadeiraRustica;
import construcao.Escada;
import construcao.Fornalha;
import construcao.MesaEstudos;
import construcao.MesaFerreiro;
import construcao.MesaMarceneiro;
import graficos.Spritsheet;
import items.TipoItem;

public class ConstructionGrid {

	public static final int COLUNAS = 5;
	public static final int LINHAS = 7;
	public static final int TOTAL_SLOTS = COLUNAS * LINHAS;

	private static final Spritsheet ITENS = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	static final BufferedImage CADEADO = ITENS.getSprite(176, 48, 16, 16);

	static final int SLOT_ARMARIO_LIVROS = 4;
	static final int SLOT_MOTOR_SERRA = 15;
	static final int SLOT_LAMPIAO = 17;
	static final int SLOT_MOTOR_REFORCADO = 18;
	static final int SLOT_MOTOR_INDUSTRIAL = 19;
	static final int SLOT_BALDE_MADEIRA = 21;
	static final int SLOT_BALDE_METAL = 23;
	static final int SLOT_ENGRENAGEM = 24;
	static final int SLOT_CORREIA = 26;
	static final int SLOT_FILTRO = 27;
	static final int SLOT_AMOLADOR = 28;
	static final int SLOT_JANGADA = 29;
	static final int BARROTES_POR_BALDE = 10;
	static final int FERRO_POR_BALDE = 2;

	private final BufferedImage[] icones;

	private final BufferedImage[] previas;

	private final ItemStack[][] materiais;

	private final String[] receitas;

	// O índice do slot não precisa ser igual ao ID do Construtor.
	private final int[] idsConstrutor;

	private int coluna;
	private int linha;

	public ConstructionGrid() {
		this(TOTAL_SLOTS);
	}

	ConstructionGrid(int capacidade) {
		icones = new BufferedImage[capacidade];
		previas = new BufferedImage[capacidade];
		materiais = new ItemStack[capacidade][];
		receitas = new String[capacidade];
		idsConstrutor = new int[capacidade];
		limpar();
	}

	public void carregarFerreiro() {
		limpar();

		definirFornalha(0);
	}

	public void limpar() {
		Arrays.fill(icones, null);
		Arrays.fill(previas, null);
		Arrays.fill(materiais, null);
		Arrays.fill(receitas, null);
		Arrays.fill(idsConstrutor, -1);

		coluna = 0;
		linha = 0;
	}

	public void carregarMarceneiro() {
		limpar();
		definirReceitasMarceneiro(0);
	}

	void carregarConstrucaoManual() {
		limpar();
		Spritsheet icones = new Spritsheet("/res/icones/todos os icones do menu .png");
		definir(0, -1, "Tocha artesanal", miniatura(graficos.ArteTocha.IMAGEM, 16), graficos.ArteTocha.IMAGEM,
				new ItemStack(TipoItem.CARVAO, 1), new ItemStack(TipoItem.MADEIRA, 1));
		definir(1, -1, "Escada", TipoItem.ESCADA.getSprite(), Escada.getPrevia(),
				new ItemStack(TipoItem.MADEIRA_FINA, Escada.MATERIAL_NECESSARIO));
		definirReceitasMarceneiro(2);
		definir(10, MesaEstudos.RECEITA_CONSTRUTOR, "Mesa de estudos", icones.getSprite(0, 0, 16, 16),
				MesaEstudos.getPrevia(), new ItemStack(MesaEstudos.MATERIAL, MesaEstudos.MATERIAL_NECESSARIO));
		definir(11, MesaMarceneiro.RECEITA_CONSTRUTOR, "Bancada do marceneiro", icones.getSprite(16, 0, 16, 16),
				MesaMarceneiro.getPrevia(), new ItemStack(MesaMarceneiro.MATERIAL, MesaMarceneiro.MATERIAL_NECESSARIO));
		definir(12, MesaFerreiro.RECEITA_CONSTRUTOR, "Mesa do ferreiro", icones.getSprite(32, 0, 16, 16),
				MesaFerreiro.getPrevia(), new ItemStack(MesaFerreiro.MATERIAL, MesaFerreiro.MATERIAL_NECESSARIO));
		definirFornalha(13);
		definir(14, CasaDeMadeiraRustica.RECEITA_CONSTRUTOR, "Casa de madeira rústica", icones.getSprite(96, 32, 16, 16),
				CasaDeMadeiraRustica.getImagem(),
				new ItemStack(TipoItem.MADEIRA, CasaDeMadeiraRustica.TRONCOS_NECESSARIOS),
				new ItemStack(TipoItem.MADEIRA_FINA, CasaDeMadeiraRustica.MADEIRAS_NECESSARIAS),
				new ItemStack(TipoItem.PEDRA, CasaDeMadeiraRustica.PEDRAS_NECESSARIAS));
		definir(SLOT_MOTOR_SERRA, -1, "Motor da serra", TipoItem.MOTOR_SERRA.getSprite(), TipoItem.MOTOR_SERRA.getSprite(),
				new ItemStack(TipoItem.BARRA_FERRO_REFORCADO, 1), new ItemStack(TipoItem.BARRA_COBRE, 1));
		definirMotor(SLOT_MOTOR_REFORCADO, TipoItem.MOTOR_SERRA_REFORCADO, "Motor reforçado", TipoItem.ACO, 2, 2);
		definirMotor(SLOT_MOTOR_INDUSTRIAL, TipoItem.MOTOR_SERRA_INDUSTRIAL, "Motor industrial", TipoItem.ACO_MELHORADO, 4, 3);
		BufferedImage cobertura = plataformaTiles.CoberturaMaquinas.getPrevia();
		definir(16, plataformaTiles.CoberturaMaquinas.RECEITA_CONSTRUTOR, "Cobertura para máquinas",
				ITENS.getSprite(112, 64, 16, 16), cobertura,
				new ItemStack(TipoItem.LINHA, plataformaTiles.CoberturaMaquinas.LINHAS_NECESSARIAS));
		definir(SLOT_LAMPIAO, -1, "Lampião", TipoItem.LAMPIAO.getSprite(), TipoItem.LAMPIAO.getSprite(),
				new ItemStack(TipoItem.MADEIRA_FINA, objetos.Lampiao.GRAVETOS),
				new ItemStack(TipoItem.MINERIO_COBRE, objetos.Lampiao.MINERIOS_COBRE));
		definirTrituradorPequeno(20, icones.getSprite(80, 32, 16, 16));
		BufferedImage bomba = plataformaTiles.BombaDagua.getPrevia();
		definir(22, plataformaTiles.BombaDagua.RECEITA_CONSTRUTOR, "Bomba d’água manual",
				miniatura(bomba, 16), bomba, new ItemStack(plataformaTiles.BombaDagua.MATERIAL, plataformaTiles.BombaDagua.BARRAS_NECESSARIAS));
		BufferedImage baldeMadeira = TipoItem.BALDE_MADEIRA.getSprite();
		definir(SLOT_BALDE_MADEIRA, -1, "Balde de madeira", baldeMadeira, baldeMadeira,
				new ItemStack(TipoItem.BARROTE_PEQUENO, BARROTES_POR_BALDE));
		BufferedImage baldeMetal = TipoItem.BALDE_METAL.getSprite();
		definir(SLOT_BALDE_METAL, -1, "Balde de metal", baldeMetal, baldeMetal,
				new ItemStack(TipoItem.BARRA_FERRO_REFORCADO, FERRO_POR_BALDE));
		var engrenagem = TipoItem.ENGRENAGEM_PRINCIPAL.getSprite();
		definir(SLOT_ENGRENAGEM, -1, "Engrenagem principal", engrenagem, engrenagem,
				new ItemStack(TipoItem.BARRA_FERRO_REFORCADO, 2));
		var correia = TipoItem.CORREIA_DE_COMANDO.getSprite();
		definir(SLOT_CORREIA, -1, "Correia de comando", correia, correia,
				new ItemStack(TipoItem.BAMBU, 2), new ItemStack(TipoItem.SERRAGEM, 1));
		var filtro = TipoItem.FILTRO_DE_OLEO.getSprite();
		definir(SLOT_FILTRO, -1, "Filtro de óleo", filtro, filtro,
				new ItemStack(TipoItem.BARRA_COBRE, 1), new ItemStack(TipoItem.CARVAO, 1));
		var jangada = TipoItem.JANGADA.getSprite();
		definir(SLOT_JANGADA, plataformaTiles.ProjetoJangada.RECEITA_CONSTRUTOR, "Jangada", jangada, graficos.ArteJangada.icone(),
				new ItemStack(TipoItem.TABUA, plataformaTiles.ProjetoJangada.TABUAS),
				new ItemStack(TipoItem.MADEIRA_FINA, plataformaTiles.ProjetoJangada.GRAVETOS));
		var amolador = TipoItem.AMOLADOR.getSprite();
		definir(SLOT_AMOLADOR, -1, "Amolador", amolador, amolador,
				objetos.Amolador.materiais());
		BufferedImage forja = plataformaTiles.ForjaRustica.getPrevia();
		definir(25, plataformaTiles.ForjaRustica.RECEITA_CONSTRUTOR, "Forja rústica",
				miniatura(forja, 16), forja,
				new ItemStack(TipoItem.LINHA, plataformaTiles.ForjaRustica.LINHAS),
				new ItemStack(TipoItem.PEDRA, plataformaTiles.ForjaRustica.PEDRAS),
				new ItemStack(TipoItem.CARVAO, plataformaTiles.ForjaRustica.CARVOES));
		var galpao = construcao.Galpao.getImagem();
		definir(31, construcao.Galpao.RECEITA_CONSTRUTOR, "Galpão", miniatura(galpao, 16), galpao,
				new ItemStack(TipoItem.LINHA, construcao.Galpao.LINHAS));
		definir(30, plataformaTiles.Canteiro.RECEITA_CONSTRUTOR, "Canteiro", TipoItem.TERRA.getSprite(),
				plataformaTiles.Canteiro.getPrevia(), new ItemStack(TipoItem.TERRA, plataformaTiles.Canteiro.TERRAS));
	}

	private void definirTrituradorPequeno(int slot, BufferedImage icone) {
		var arte = construcao.Triturador.getArte();
		definir(slot, construcao.Triturador.RECEITA_PEQUENO, "Triturador pequeno", icone, arte,
				construcao.Triturador.materiais(false).stream()
						.map(material -> new ItemStack(material.tipo(), material.quantidade())).toArray(ItemStack[]::new));
	}

	private void definirMotor(int slot, TipoItem tipo, String nome, TipoItem liga, int metal, int cobre) {
		definir(slot, -1, nome, tipo.getSprite(), tipo.getSprite(),
				new ItemStack(liga, metal), new ItemStack(TipoItem.BARRA_COBRE, cobre));
	}

	private void definirFornalha(int slot) {
		definir(slot, Fornalha.RECEITA_CONSTRUTOR, "Fornalha", miniatura(Fornalha.getPrevia(), 16),
				Fornalha.getPrevia(), new ItemStack(Fornalha.MATERIAL, Fornalha.MATERIAL_NECESSARIO));
	}

	private void definirReceitasMarceneiro(int inicio) {

		definir(inicio + 0, 0, "Baú", ITENS.getSprite(128, 48, 16, 16), construcao.Bau.getPrevia(),
				new ItemStack(TipoItem.MADEIRA_FINA, construcao.Bau.MATERIAL_NECESSARIO));

		definir(inicio + 1, construcao.Longarina.RECEITA_CONSTRUTOR, "Longarina", ITENS.getSprite(96, 48, 16, 16), construcao.Longarina.getPrevia(),
				new ItemStack(TipoItem.LINHA, construcao.Longarina.LINHAS_NECESSARIAS),
				new ItemStack(TipoItem.TABUA, construcao.Longarina.TABUAS_NECESSARIAS));

		definir(inicio + 2, construcao.SerraCircular.RECEITA_CONSTRUTOR, "Serra circular",
				ITENS.getSprite(112, 48, 16, 16), construcao.SerraCircular.getPrevia(),
				new ItemStack(TipoItem.MADEIRA, construcao.SerraCircular.MATERIAL_NECESSARIO),
				new ItemStack(TipoItem.MADEIRA_FINA, construcao.SerraCircular.MATERIAL_NECESSARIO));

		definir(inicio + 3, 3, "Carroça", ITENS.getSprite(144, 48, 16, 16),
				construcao.ProjetoCarroca.getPrevia(),
				new ItemStack(TipoItem.MADEIRA_FINA, construcao.ProjetoCarroca.MADEIRAS_NECESSARIAS));

		definir(inicio + SLOT_ARMARIO_LIVROS, construcao.ArmarioLivros.RECEITA_CONSTRUTOR, "Armário de livros",
				construcao.ArmarioLivros.getIcone(), construcao.ArmarioLivros.getPrevia(),
				new ItemStack(construcao.ArmarioLivros.MATERIAL, construcao.ArmarioLivros.MATERIAL_NECESSARIO));

		definir(inicio + 6, construcao.PortaInterior.RECEITA_CONSTRUTOR, "Porta / cômodo", construcao.PortaInterior.getIcone(),
				construcao.PortaInterior.getPrevia(),
				new ItemStack(TipoItem.MADEIRA, construcao.PortaInterior.MATERIAL_NECESSARIO));
		definir(inicio + 7, construcao.Alcapao.RECEITA_CONSTRUTOR, "Alçapão / mina", construcao.Alcapao.getIcone(),
				construcao.Alcapao.getPrevia(), new ItemStack(TipoItem.MADEIRA, construcao.PortaInterior.MATERIAL_NECESSARIO));
		definir(inicio + 5, plataformaTiles.BlocoMadeira.RECEITA_CONSTRUTOR, "Bloco de madeira",
				plataformaTiles.BlocoMadeira.getPrevia(), plataformaTiles.BlocoMadeira.getPrevia(),
				new ItemStack(TipoItem.BARROTE_GRANDE, plataformaTiles.BlocoMadeira.MATERIAL_NECESSARIO));
	}

	private void definir(int slot, int idConstrutor, String nome, BufferedImage icone, BufferedImage previa,
			ItemStack... custo) {

		receitas[slot] = nome;
		idsConstrutor[slot] = idConstrutor;
		icones[slot] = icone;
		previas[slot] = previa;
		materiais[slot] = custo;
	}

	// Recorta margens vazias e reduz o objeto preservando suas proporções.
	public static BufferedImage miniatura(BufferedImage original, int tamanho) {
		int x0 = original.getWidth(), y0 = original.getHeight(), x1 = -1, y1 = -1;
		for (int y = 0; y < original.getHeight(); y++) {
			for (int x = 0; x < original.getWidth(); x++) {
				if ((original.getRGB(x, y) >>> 24) == 0)
					continue;
				x0 = Math.min(x0, x);
				y0 = Math.min(y0, y);
				x1 = Math.max(x1, x);
				y1 = Math.max(y1, y);
			}
		}
		BufferedImage resultado = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
		if (x1 < x0)
			return resultado;
		double escala = Math.min(tamanho / (double) (x1 - x0 + 1), tamanho / (double) (y1 - y0 + 1));
		int largura = Math.max(1, (int) Math.round((x1 - x0 + 1) * escala));
		int altura = Math.max(1, (int) Math.round((y1 - y0 + 1) * escala));
		java.awt.Graphics2D g = resultado.createGraphics();
		try {
			g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
					java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			int x = (tamanho - largura) / 2, y = (tamanho - altura) / 2;
			g.drawImage(original, x, y, x + largura, y + altura, x0, y0, x1 + 1, y1 + 1, null);
		} finally {
			g.dispose();
		}
		return resultado;
	}

	public int getIdConstrutorSelecionado() {
		return idsConstrutor[getIndice()];
	}

	int getIdConstrutor(int indice) {
		return idsConstrutor[indice];
	}

	BufferedImage getPrevia(int indice) {
		return previas[indice];
	}

	static BufferedImage silhueta(BufferedImage sprite) {
		BufferedImage preta = new BufferedImage(sprite.getWidth(), sprite.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < sprite.getHeight(); y++)
			for (int x = 0; x < sprite.getWidth(); x++)
				preta.setRGB(x, y, sprite.getRGB(x, y) & 0xff000000);
		return preta;
	}

	public ItemStack[] getMateriais(int indice) {
		return materiais[indice];
	}

	public ItemStack[] getMateriaisSelecionados() {
		return materiais[getIndice()];
	}

	public BufferedImage getPreviaSelecionada() {
		return previas[getIndice()];
	}

	public BufferedImage getIcone(int indice) {
		return icones[indice];
	}

	public String getReceita(int indice) {
		return receitas[indice];
	}

	public String getReceitaSelecionada() {
		return receitas[getIndice()];
	}

	public int getColuna() {
		return coluna;
	}

	public int getLinha() {
		return linha;
	}

	public int getIndice() {
		return linha * COLUNAS + coluna;
	}

	public void setColuna(int coluna) {
		this.coluna = Math.max(0, Math.min(COLUNAS - 1, coluna));
	}

	public void setLinha(int linha) {
		this.linha = Math.max(0, Math.min(LINHAS - 1, linha));
	}
}
