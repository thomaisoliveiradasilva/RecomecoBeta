package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;

public final class Fornalha extends MoverConstrucao {

	public static final int RECEITA_CONSTRUTOR = 9;
	public static final int MATERIAL_NECESSARIO = 50;

	// Mesmo acabamento por marretadas usado na mesa.
	public static final int GOLPES_NECESSARIOS = 5;

	public static final TipoItem MATERIAL = TipoItem.PEDRA;

	private static final BufferedImage IMAGEM = new Spritsheet("/res/Maquinas/fornalhaDePedra.png")
			.getSprite(0, 9, 48, 55);
	public static final int LARGURA = (int) (IMAGEM.getWidth() * main.Game.WORLD_SCALE);
	public static final int ALTURA = (int) (IMAGEM.getHeight() * main.Game.WORLD_SCALE);
	private static final int LARGURA_FRAME = 112;
	private static final int MARGEM_FRAME_X = 32;
	private static final int MARGEM_FRAME_Y = 16;
	private static final int ALTURA_FRAME = MARGEM_FRAME_Y + IMAGEM.getHeight();
	private static final int TICKS_POR_FRAME = 8;
	private static final BufferedImage[] FRAMES = carregarAnimacao();
	static {
		graficos.EfeitosFornalha.prepararFrames(FRAMES);
	}

	private static final TipoItem[] ENTRADAS = { TipoItem.LENHA, TipoItem.CARVAO, TipoItem.MINERIO_FERRO,
			TipoItem.MINERIO_COBRE, TipoItem.MINERIO_BRONZE, TipoItem.PEPITA_OURO,
			TipoItem.MINERIO_VENENITA, TipoItem.MINERIO_DIAMANTITA, TipoItem.MINERIO_DRAGONICO };

	private static final TipoItem[] PRODUTOS = { TipoItem.BARRA_FERRO, TipoItem.BARRA_COBRE, TipoItem.BRONZE, TipoItem.OURO,
			TipoItem.VENENITA_BRUTA, TipoItem.DIAMANTITA_BRUTA, TipoItem.DRAGONITA_BRUTA };
	public static final int TOTAL_ENTRADAS = ENTRADAS.length;
	public static final int TOTAL_PRODUTOS = PRODUTOS.length;
	public static final int TOTAL_COMBUSTIVEIS = 2;
	public static final int SLOTS_COMBUSTIVEL = 3;
	public static final int SLOTS_MINERIO = 4;
	public static final int SLOTS_PRODUTO = 4;
	public static final int SLOTS_ENTRADA = SLOTS_COMBUSTIVEL + SLOTS_MINERIO;
	private final int[] ordemEntradas = new int[SLOTS_ENTRADA];
	private final int[] ordemSaidas = new int[SLOTS_PRODUTO];
	public static TipoItem tipoEntrada(int slot) { return ENTRADAS[slot]; }
	public static TipoItem tipoProduto(int slot) { return PRODUTOS[slot]; }

	private static final int CAPACIDADE = 999;
	public static final int MINERIOS_POR_LINGOTE = 3;
	public static int custoProduto(int slot) {
		return inventario.LigaForja.paraProduto(tipoProduto(slot)).custoBase();
	}

	// Aguarda três segundos acesa e executa uma única passagem para cada lingote.
	private static final int TICKS_AQUECIMENTO = 3 * engine.GameLoop.FREQUENCIA;
	private static final int TICKS_POR_PRODUCAO = TICKS_AQUECIMENTO + FRAMES.length * TICKS_POR_FRAME;

	private final int[] entradas = new int[TOTAL_ENTRADAS];
	private final int[] saidas = new int[TOTAL_PRODUTOS];
    private final boolean[] receitasDescobertas = new boolean[TOTAL_PRODUTOS];

	private int pedrasRecebidas;
	private int golpesRecebidos;

	// 0 = lenha; 1 = carvão.
	private int combustivelSelecionado;

	// -1 significa parada. Os demais valores seguem a ordem dos produtos.
	private int produtoSelecionado = -1;

	private int usosCombustivelRestantes;
	private int tempoProducao;
	private boolean acesa;
	private static final int TICKS_PARA_SECAR = 5 * engine.GameLoop.FREQUENCIA;
	private int tempoParaSecar;
    private boolean aguardandoIgnicao;
    private final graficos.EfeitosFornalha efeitos = new graficos.EfeitosFornalha();
	private int produtoEmProducao = -1;

	private static BufferedImage[] carregarAnimacao() {
		Spritsheet folha = new Spritsheet("/res/Maquinas/fornalhaDePedra-anin.png");
		BufferedImage[] frames = new BufferedImage[7];
		for (int i = 0; i < frames.length; i++) {
			frames[i] = folha.getSprite(i * LARGURA_FRAME, 0, LARGURA_FRAME, ALTURA_FRAME);
		}
		return frames;
	}

	public Fornalha(int x, int y) {
		super(x, y, LARGURA, ALTURA, IMAGEM);
		configurarHitbox(0, 0, LARGURA, ALTURA);
	}

	public static BufferedImage getPrevia() {
		return IMAGEM;
	}

	public synchronized boolean estaPronta() {
		return pedrasRecebidas == custoMaterial(MATERIAL, MATERIAL_NECESSARIO) && golpesRecebidos == GOLPES_NECESSARIOS;
	}

	@Override
	public synchronized int getQuantidadeFaltante(TipoItem tipo) {
		return tipo == MATERIAL ? custoMaterial(MATERIAL, MATERIAL_NECESSARIO) - pedrasRecebidas : -1;
	}

	public synchronized void receberMateriais(ColetorItens coletor) {
		receberMateriais(coletor, false);
	}

	public synchronized void receberMateriais(ColetorItens coletor, boolean naChuva) {
		if (estaDestruido() || estaQuebrando()) {
			return;
		}

		if (!estaPronta()) {
			int recebidos = coletor.entregarMateriais(getHitbox(), MATERIAL, custoMaterial(MATERIAL, MATERIAL_NECESSARIO) - pedrasRecebidas);

			pedrasRecebidas += recebidos;

			if (recebidos > 0) {
				Audio.tocarConfirmarMaterial();
			}

			return;
		}

		if (naChuva || molhada()) return;
		// Depois de construída, recebe combustível e minérios.
		boolean recebeuItens = false;
		for (int i = 0; i < ENTRADAS.length; i++) {
			if (!temEspacoNaEntrada(i)) continue;
			int recebidos = coletor.entregarMateriais(getHitbox(), ENTRADAS[i], CAPACIDADE - entradas[i]);

			entradas[i] += recebidos;
			recebeuItens |= recebidos > 0;
		}
		if (recebeuItens) {
			Audio.tocarConfirmarMaterial();
		}
	}

	@Override
	public synchronized boolean podeReceberGolpe(ItemStack ferramenta) {
		return !estaDestruido() && !estaQuebrando() && !estaPronta() && pedrasRecebidas == custoMaterial(MATERIAL, MATERIAL_NECESSARIO)
				&& ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
	}

	@Override
	public synchronized boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta)) {
			return false;
		}

		golpesRecebidos++;
		iniciarTremor();
		Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

		if (estaPronta()) {
			Audio.tocarConstrucaoConcluida();
		}

		return true;
	}

	public synchronized int getEntrada(int slot) {
		return entradas[slot];
	}

	private void atualizarEntradas() {
		atualizarOrdem(ordemEntradas, entradas, 0, SLOTS_COMBUSTIVEL, 0, TOTAL_COMBUSTIVEIS);
		atualizarOrdem(ordemEntradas, entradas, SLOTS_COMBUSTIVEL, SLOTS_ENTRADA, TOTAL_COMBUSTIVEIS, TOTAL_ENTRADAS);
	}

	public synchronized int entradaNoSlot(int slot) {
		atualizarEntradas();
		return ordemEntradas[slot] - 1;
	}

	// Copia os dois estoques juntos e libera a fornalha antes de desenhar o menu.
	public synchronized void copiarSlots(TipoItem[] tipos, int[] quantidades) {
		atualizarEntradas();
		atualizarOrdem(ordemSaidas, saidas, 0, SLOTS_PRODUTO, 0, TOTAL_PRODUTOS);
		for (int i = 0; i < SLOTS_ENTRADA + SLOTS_PRODUTO; i++) {
			boolean entrada = i < SLOTS_ENTRADA;
			int indice = (entrada ? ordemEntradas[i] : ordemSaidas[i - SLOTS_ENTRADA]) - 1;
			tipos[i] = indice < 0 ? null : (entrada ? ENTRADAS : PRODUTOS)[indice];
			quantidades[i] = indice < 0 ? 0 : (entrada ? entradas : saidas)[indice];
		}
	}

	public synchronized int produtoNoSlot(int slot) {
		atualizarOrdem(ordemSaidas, saidas, 0, SLOTS_PRODUTO, 0, TOTAL_PRODUTOS);
		return ordemSaidas[slot] - 1;
	}

	public synchronized int entradaParaSlot(int slot, TipoItem tipo) {
		int ocupante = entradaNoSlot(slot);
		int inicio = slot < SLOTS_COMBUSTIVEL ? 0 : TOTAL_COMBUSTIVEIS;
		int fim = slot < SLOTS_COMBUSTIVEL ? TOTAL_COMBUSTIVEIS : TOTAL_ENTRADAS;
		for (int i = inicio; i < fim; i++)
			if (ENTRADAS[i] == tipo && (ocupante < 0 || ocupante == i)) return i;
		return -1;
	}

	public synchronized void posicionarEntrada(int slot, int entrada) {
		for (int i = 0; i < ordemEntradas.length; i++)
			if (ordemEntradas[i] == entrada + 1) ordemEntradas[i] = 0;
		ordemEntradas[slot] = entrada + 1;
	}

	private static void atualizarOrdem(int[] ordem, int[] estoque, int inicioSlot, int fimSlot,
			int inicioTipo, int fimTipo) {
		for (int i = inicioSlot; i < fimSlot; i++) {
			int tipo = ordem[i] - 1;
			if (tipo < inicioTipo || tipo >= fimTipo || estoque[tipo] == 0) ordem[i] = 0;
		}
		for (int tipo = inicioTipo; tipo < fimTipo; tipo++) {
			if (estoque[tipo] == 0) continue;
			int vazio = -1;
			for (int i = inicioSlot; i < fimSlot; i++) {
				if (ordem[i] == tipo + 1) {
					vazio = -1;
					break;
				}
				if (ordem[i] == 0 && vazio == -1) vazio = i;
			}
			if (vazio >= 0) ordem[vazio] = tipo + 1;
		}
	}

	public static boolean aceitaAbastecimento(TipoItem tipo) {
		for (TipoItem entrada : ENTRADAS) if (entrada == tipo) return true;
		return false;
	}

	public synchronized int abastecerDaHotbar(int entrada, Hotbar hotbar, int origem, boolean naChuva) {
		return abastecer(entrada, naChuva, limite -> hotbar.retirarDoSlot(origem, ENTRADAS[entrada], limite));
	}

	public synchronized int abastecerDoCursor(int entrada, ItemStack pilha, boolean naChuva) {
		return abastecer(entrada, naChuva, limite -> pilha != null && pilha.getTipo() == ENTRADAS[entrada]
				? Math.min(limite, pilha.getQuantidade()) : 0);
	}

	public synchronized int abastecerDaMochila(int entrada, inventario.BackpackGrid mochila, int origem, boolean naChuva) {
		return abastecer(entrada, naChuva, limite -> {
			if (origem < 0 || origem >= inventario.BackpackGrid.COLUNAS * inventario.BackpackGrid.LINHAS) return 0;
			ItemStack pilha = mochila.getItem(origem);
			if (pilha == null || pilha.getTipo() != ENTRADAS[entrada]) return 0;
			int transferidos = Math.min(pilha.getQuantidade(), limite);
			if (transferidos == pilha.getQuantidade()) mochila.setItem(origem, null);
			else pilha.setQuantidade(pilha.getQuantidade() - transferidos);
			return transferidos;
		});
	}

	private int abastecer(int entrada, boolean naChuva, java.util.function.IntUnaryOperator retirar) {
		if (entrada < 0 || entrada >= ENTRADAS.length || naChuva || molhada() || !estaPronta()
				|| estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()) return 0;
		if (!temEspacoNaEntrada(entrada)) return 0;
		int limite = CAPACIDADE - entradas[entrada];
		if (limite == 0) return 0;
		int transferidos = retirar.applyAsInt(limite);
		entradas[entrada] += transferidos;
		return transferidos;
	}

	private boolean temEspacoNaEntrada(int entrada) {
		return entrada < TOTAL_COMBUSTIVEIS || entradas[entrada] > 0
				|| contarOcupados(entradas, TOTAL_COMBUSTIVEIS) < SLOTS_MINERIO;
	}

	private static int contarOcupados(int[] estoque, int inicio) {
		int ocupados = 0;
		for (int i = inicio; i < estoque.length; i++) if (estoque[i] > 0) ocupados++;
		return ocupados;
	}

	public synchronized int getSaida(int produto) {
		return saidas[produto];
	}

    public synchronized boolean receitaDescoberta(int produto) {
        return produto >= 0 && produto < receitasDescobertas.length && receitasDescobertas[produto];
    }
	public synchronized int getUsosCombustivelRestantes() {
		return usosCombustivelRestantes;
	}

	public synchronized int getProdutoSelecionado() {
		return produtoSelecionado;
	}

	public synchronized int getCombustivelSelecionado() {
		return combustivelSelecionado;
	}

	public synchronized void selecionarCombustivel(int slot) {
		if (slot < 0 || slot > 1) {
			throw new IllegalArgumentException("Combustível inválido.");
		}

		combustivelSelecionado = slot;
	}

	public synchronized boolean estaAcesa() {
		return acesa;
	}

	public synchronized int getFrameAnimacao() {
		if (!acesa || tempoProducao < TICKS_AQUECIMENTO) return 0;
		return Math.min(FRAMES.length - 1, (tempoProducao - TICKS_AQUECIMENTO) / TICKS_POR_FRAME);
	}

	private int encontrarCombustivel() {
		for (int i = 0; i < 2; i++) if (entradas[i] > 0) return i;
		return -1;
	}

	private boolean temEnergia() {
		return usosCombustivelRestantes > 0 || encontrarCombustivel() != -1;
	}

	private boolean produtoDisponivel(int produto) {
	    return produto >= 0 && produto < PRODUTOS.length
	            && entradas[produto + TOTAL_COMBUSTIVEIS] >= custoProduto(produto)
	            && saidas[produto] < CAPACIDADE
	            && (saidas[produto] > 0 || contarOcupados(saidas, 0) < SLOTS_PRODUTO);
	}

	private int encontrarProximoProduto() {
		int primeiro = (produtoSelecionado + 1) % PRODUTOS.length;
		for (int i = 0; i < PRODUTOS.length; i++) {
			int produto = (primeiro + i) % PRODUTOS.length;
			if (produtoDisponivel(produto)) return produto;
		}
		return -1;
	}

	public synchronized boolean aguardaIgnicao() {
		return !molhada() && !acesa && estaPronta() && temEnergia() && encontrarProximoProduto() != -1;
	}

	public synchronized boolean molhada() {
		return tempoParaSecar > 0;
	}

	public synchronized void atualizarUmidade(boolean naChuva) {
		if (naChuva) {
			tempoParaSecar = TICKS_PARA_SECAR;
			if (acesa || aguardandoIgnicao) apagar();
		} else if (tempoParaSecar > 0) {
			tempoParaSecar--;
		}
	}

	public synchronized TipoItem[] getItensNecessarios() {
		if (!estaPronta() || acesa || molhada()) return new TipoItem[0];
		if (!temEnergia()) return new TipoItem[] { TipoItem.CARVAO, TipoItem.LENHA };
		if (encontrarProximoProduto() == -1) {
			// Estoque de saída cheio: o menu permite liberar espaço.
			for (int i = 0; i < PRODUTOS.length; i++)
				if (entradas[i + TOTAL_COMBUSTIVEIS] >= custoProduto(i) && saidas[i] >= CAPACIDADE)
					return new TipoItem[0];
			return java.util.Arrays.copyOfRange(ENTRADAS, TOTAL_COMBUSTIVEIS, ENTRADAS.length);
		}
		return new TipoItem[] { TipoItem.PEDERNEIRA };
	}

    public synchronized boolean prepararIgnicao() {
        if (molhada() || !estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
                || !temEnergia() || encontrarProximoProduto() == -1) return false;
        aguardandoIgnicao = !acesa;
        return true;
    }

    public java.awt.Rectangle getAreaIgnicao() {
        double escala = main.Game.WORLD_SCALE;
        java.awt.Rectangle boca = graficos.EfeitosFornalha.getAreaBoca(FRAMES[0]);
        if (boca.isEmpty()) boca = new java.awt.Rectangle(45, 56, 22, 9);
        // Usa a boca desenhada, com pequena tolerância para o tamanho da fagulha.
        boca.grow(4, 4);
        boca = boca.intersection(new java.awt.Rectangle(MARGEM_FRAME_X, MARGEM_FRAME_Y,
                IMAGEM.getWidth(), IMAGEM.getHeight()));
        return new java.awt.Rectangle(
                getX() + (int) ((boca.x - MARGEM_FRAME_X) * escala),
                getY() + (int) ((boca.y - MARGEM_FRAME_Y) * escala),
                (int) (boca.width * escala), (int) (boca.height * escala));
    }

    public synchronized boolean acender() {
		if (molhada() || !estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()) return false;
		if (acesa) return true;
		if (!temEnergia() || encontrarProximoProduto() == -1) return false;
		produtoEmProducao = encontrarProximoProduto();
		tempoProducao = 0;
		acesa = true;
        aguardandoIgnicao = false;
		return true;
	}

	public synchronized void apagar() {
		acesa = false;
        aguardandoIgnicao = false;
		tempoProducao = 0;
		produtoEmProducao = -1;
	}

	@Override
	public synchronized String impedimentoMovimento() {
		String impedimento = super.impedimentoMovimento();
		return !impedimento.isEmpty() ? impedimento
				: acesa ? "Apague a fornalha antes de mover." : "";
	}

	@Override
	protected java.awt.Rectangle getAreaVisualDesmontagem() {
		return new java.awt.Rectangle(
				getX() - (int) (MARGEM_FRAME_X * main.Game.WORLD_SCALE),
				getY() - (int) (MARGEM_FRAME_Y * main.Game.WORLD_SCALE),
				(int) (LARGURA_FRAME * main.Game.WORLD_SCALE),
				(int) (ALTURA_FRAME * main.Game.WORLD_SCALE));
	}

	@Override
	public synchronized void tick() {
		super.tick();
        efeitos.tick(acesa);

		if (!acesa) return;
		if (!estaPronta() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()
				|| !produtoDisponivel(produtoEmProducao) || !temEnergia()) {
			apagar();
			return;
		}

		tempoProducao++;

		if (tempoProducao < TICKS_POR_PRODUCAO) {
			return;
		}

		tempoProducao = 0;

		if (usosCombustivelRestantes == 0) {
			int combustivel = encontrarCombustivel();
			entradas[combustivel]--;
			usosCombustivelRestantes = combustivel == 0 ? 1 : 5;
		}

		usosCombustivelRestantes--;

		produtoNoSlot(0);
		entradas[produtoEmProducao + TOTAL_COMBUSTIVEIS] -= custoProduto(produtoEmProducao);
		saidas[produtoEmProducao]++;
		produtoNoSlot(0);
		
        receitasDescobertas[produtoEmProducao] = true;
        efeitos.produzir(PRODUTOS[produtoEmProducao], FRAMES[0]);
		produtoSelecionado = produtoEmProducao;
		produtoEmProducao = encontrarProximoProduto();
		if (produtoEmProducao == -1 || !temEnergia()) apagar();
	}

	public synchronized int recolherProduto(int produto, Hotbar hotbar) {
		if (produto < 0 || produto >= PRODUTOS.length) throw new IllegalArgumentException("Produto inválido.");
		if (saidas[produto] == 0) return 0;
		int recebidos = hotbar.receberPilhaColetada(new ItemStack(PRODUTOS[produto], saidas[produto]));
		saidas[produto] -= recebidos;
		return recebidos;
	}

	public synchronized int recolherEntrada(int slot, Hotbar hotbar) {
		if (slot < 0 || slot >= ENTRADAS.length) throw new IllegalArgumentException("Entrada inválida.");
		if (entradas[slot] == 0) return 0;
		int recebidos = hotbar.receberPilhaColetada(new ItemStack(ENTRADAS[slot], entradas[slot]));
		entradas[slot] -= recebidos;
		if (acesa && (!temEnergia() || !produtoDisponivel(produtoEmProducao))) {
			produtoEmProducao = encontrarProximoProduto();
			if (!temEnergia() || produtoEmProducao == -1) apagar();
			else tempoProducao = 0;
		}
		return recebidos;
	}

	// Entrega ao inventário apenas o que realmente couber.
	public synchronized int recolherProdutos(Hotbar hotbar) {
		int total = 0;

		for (int i = 0; i < PRODUTOS.length; i++) {
			if (saidas[i] == 0) {
				continue;
			}

			int recebidos = hotbar.receberPilhaColetada(new ItemStack(PRODUTOS[i], saidas[i]));

			saidas[i] -= recebidos;
			total += recebidos;
		}

		return total;
	}

	public synchronized boolean temEstoque() {
		for (int quantidade : entradas) {
			if (quantidade > 0)
				return true;
		}

		for (int quantidade : saidas) {
			if (quantidade > 0)
				return true;
		}

		return false;
	}

	// Permite esvaziar a máquina sem perder materiais.
	public synchronized void recolherEntradas(Hotbar hotbar) {
		for (int i = 0; i < ENTRADAS.length; i++) {
			if (entradas[i] == 0)
				continue;

			int recebidos = hotbar.receberPilhaColetada(new ItemStack(ENTRADAS[i], entradas[i]));

			entradas[i] -= recebidos;
		}
	}

	@Override
	public synchronized void render(Graphics g) {
		Graphics2D desenho = (Graphics2D) g.create();

		try {
			if (!estaPronta()) {
				desenho.setComposite(AlphaComposite.SrcOver.derive(0.5f));
			}

			if (acesa) {
				desenho.drawImage(FRAMES[getFrameAnimacao()],
						getX() - (int) (MARGEM_FRAME_X * main.Game.WORLD_SCALE),
						getY() - (int) (MARGEM_FRAME_Y * main.Game.WORLD_SCALE),
						(int) (LARGURA_FRAME * main.Game.WORLD_SCALE),
						(int) (ALTURA_FRAME * main.Game.WORLD_SCALE), null);
			} else {
				desenho.drawImage(IMAGEM, getX() + getDeslocamentoTremor(), getY(), LARGURA, ALTURA, null);
			}
		            efeitos.render(desenho, getX(), getY(), acesa, acesa ? FRAMES[getFrameAnimacao()] : null);
		} finally {
			desenho.dispose();
		}
	}

	public synchronized void renderIndicador(Graphics g) {
		if (estaPronta()) {
			if (molhada()) {
				g.setColor(new Color(164, 214, 246));
				g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
				g.drawString("Fornalha molhada", getX() + 4, getY() - 9);
			}
			return;
		}

		boolean recebendo = pedrasRecebidas < custoMaterial(MATERIAL, MATERIAL_NECESSARIO);

		TipoItem icone = recebendo ? MATERIAL : TipoItem.MARRETA;

		String texto = recebendo ? pedrasRecebidas + "/" + custoMaterial(MATERIAL, MATERIAL_NECESSARIO)
				: golpesRecebidos + "/" + GOLPES_NECESSARIOS;

		int larguraIndicador = 72;

		int ix = getX() + (LARGURA - larguraIndicador) / 2;
		int iy = getY() - 38;

		Graphics desenho = g.create();

		try {

			desenho.drawImage(icone.getSprite(), ix + 4, iy + 5, 16, 16, null);

			desenho.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 10));

			int textoX = ix + 23 + (47 - desenho.getFontMetrics().stringWidth(texto)) / 2;

			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, textoX + 1, iy + 22);

			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, textoX, iy + 21);

		} finally {
			desenho.dispose();
		}
	}

	@Override
	public synchronized void salvarEstado(save.DadosSave dados, String chave) {

		super.salvarEstado(dados, chave);

		dados.inteiro(chave + ".pedras", pedrasRecebidas);
		dados.inteiro(chave + ".golpes", golpesRecebidos);
		dados.inteiro(chave + ".combustivel", combustivelSelecionado);
		dados.inteiro(chave + ".produto", produtoSelecionado);
		dados.inteiro(chave + ".energia", usosCombustivelRestantes);
		dados.inteiro(chave + ".tempo", tempoProducao);
		dados.logico(chave + ".acesa", acesa);
		dados.inteiro(chave + ".tempoParaSecar", tempoParaSecar);
		dados.inteiro(chave + ".produtoEmProducao", produtoEmProducao);
		dados.inteiro(chave + ".versaoAnimacao", 4);
        dados.logico(chave + ".aguardandoIgnicao", aguardandoIgnicao);

		for (int i = 0; i < entradas.length; i++) {
			dados.inteiro(chave + ".entrada." + i, entradas[i]);
		}

		for (int i = 0; i < saidas.length; i++) {
			dados.inteiro(chave + ".saida." + i, saidas[i]);
            dados.logico(chave + ".receitaDescoberta." + i, receitasDescobertas[i]);
		}
		for (int i = 0; i < ordemEntradas.length; i++)
			dados.inteiro(chave + ".posEntrada." + i, ordemEntradas[i]);
		for (int i = 0; i < ordemSaidas.length; i++)
			dados.inteiro(chave + ".posSaida." + i, ordemSaidas[i]);
	}

	@Override
	public synchronized void carregarEstado(save.DadosSave dados, String chave, world.Scene cena,
			save.ContextoMundo contexto) {

		super.carregarEstado(dados, chave, cena, contexto);
		// Conserva a base apoiada no mesmo ponto ao carregar uma fornalha da arte antiga.
		y += hitboxOffsetY + hitboxHeight - ALTURA;
		width = LARGURA;
		height = ALTURA;
		configurarHitbox(0, 0, LARGURA, ALTURA);

		pedrasRecebidas = dados.intervalo(chave + ".pedras", 0, custoMaterial(MATERIAL, MATERIAL_NECESSARIO));
		golpesRecebidos = dados.intervalo(chave + ".golpes", 0, GOLPES_NECESSARIOS);

		combustivelSelecionado = dados.intervalo(chave + ".combustivel", 0, 1);

		produtoSelecionado = dados.intervalo(chave + ".produto", -1, PRODUTOS.length - 1);

		usosCombustivelRestantes = dados.intervalo(chave + ".energia", 0, 4);

		// O novo ciclo começa no aquecimento ao carregar saves de animações antigas.
        tempoProducao = dados.contem(chave + ".versaoAnimacao")
                && dados.inteiro(chave + ".versaoAnimacao") == 4
                ? dados.intervalo(chave + ".tempo", 0, TICKS_POR_PRODUCAO - 1) : 0;
        aguardandoIgnicao = dados.contem(chave + ".aguardandoIgnicao") && dados.logico(chave + ".aguardandoIgnicao");
        acesa = dados.contem(chave + ".acesa") && dados.logico(chave + ".acesa");
		tempoParaSecar = dados.contem(chave + ".tempoParaSecar")
				? dados.intervalo(chave + ".tempoParaSecar", 0, TICKS_PARA_SECAR) : 0;
		produtoEmProducao = dados.contem(chave + ".produtoEmProducao")
				? dados.intervalo(chave + ".produtoEmProducao", -1, PRODUTOS.length - 1) : -1;

		for (int i = 0; i < entradas.length; i++) {
			String estoque = chave + ".entrada." + i;
			entradas[i] = dados.contem(estoque) ? dados.intervalo(estoque, 0, CAPACIDADE) : 0;
		}

		for (int i = 0; i < saidas.length; i++) {
			String estoque = chave + ".saida." + i;
			saidas[i] = dados.contem(estoque) ? dados.intervalo(estoque, 0, CAPACIDADE) : 0;
            receitasDescobertas[i] = dados.contem(chave + ".receitaDescoberta." + i)
                    ? dados.logico(chave + ".receitaDescoberta." + i)
                    : saidas[i] > 0 || produtoSelecionado == i;
		}

		for (int i = 0; i < ordemEntradas.length; i++) {
			String posicao = chave + ".posEntrada." + i;
			ordemEntradas[i] = dados.contem(posicao) ? dados.intervalo(posicao, 0, TOTAL_ENTRADAS) : 0;
		}
		for (int i = 0; i < ordemSaidas.length; i++) {
			String posicao = chave + ".posSaida." + i;
			ordemSaidas[i] = dados.contem(posicao) ? dados.intervalo(posicao, 0, TOTAL_PRODUTOS) : 0;
		}
		if (pedrasRecebidas < custoMaterial(MATERIAL, MATERIAL_NECESSARIO) && golpesRecebidos != 0) {
			throw new IllegalArgumentException("Progresso da fornalha inconsistente.");
		}
		if (molhada() || !acesa || !estaPronta() || estaMarcadoParaDesmontar()
				|| !produtoDisponivel(produtoEmProducao) || !temEnergia()) {
            boolean preparada = !molhada() && aguardandoIgnicao && estaPronta() && !estaMarcadoParaDesmontar()
                    && temEnergia() && encontrarProximoProduto() != -1;
            apagar();
            aguardandoIgnicao = preparada;
        }
	}
}
