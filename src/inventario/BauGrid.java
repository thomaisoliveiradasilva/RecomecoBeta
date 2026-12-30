package inventario;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;

import items.TipoItem;

public class BauGrid {

	public static final int COLUNAS = 5;
	public static final int LINHAS = 6;
	public static final int TOTAL_SLOTS = COLUNAS * LINHAS;

	private ItemStack[] itens = new ItemStack[TOTAL_SLOTS];
	private final boolean somenteLeitura;

	public BauGrid() {
		this(false);
	}

	public BauGrid(boolean somenteLeitura) {
		this.somenteLeitura = somenteLeitura;
	}

	private boolean aceita(TipoItem tipo) {
		return !somenteLeitura || tipo.getNivelLivroMarceneiro() > 0 || tipo == TipoItem.PERGAMINHO;
	}

	public int capacidade() {
		return itens.length;
	}

	public ItemStack getItem(int indice) {
		return itens[indice];
	}

	private boolean mesmaPilha(ItemStack a, ItemStack b) {
		return a.mesmoEquipamento(b);
	}

	private ItemStack copiar(ItemStack origem, int quantidade) {
		return origem.copiar(quantidade);
	}

	// DEVOLVE A QUANTIDADE QUE REALMENTE COUBE NO DESTINO.
	private int inserir(ItemStack[] destino, ItemStack origem, int quantidade) {

		int restante = quantidade;

		// COMPLETA PRIMEIRO AS PILHAS EXISTENTES.
		for (ItemStack pilha : destino) {
			if (restante == 0) {
				break;
			}

			if (pilha == null || !mesmaPilha(pilha, origem)) {
				continue;
			}

			int espaco = pilha.getTipo().getLimitePilha() - pilha.getQuantidade();

			int colocar = Math.min(espaco, restante);

			if (colocar > 0) {
				pilha.setQuantidade(pilha.getQuantidade() + colocar);
				restante -= colocar;
			}
		}

		// DEPOIS USA OS SLOTS VAZIOS.
		for (int i = 0; i < destino.length && restante > 0; i++) {
			if (destino[i] != null) {
				continue;
			}

			int colocar = Math.min(restante, origem.getTipo().getLimitePilha());

			destino[i] = copiar(origem, colocar);
			restante -= colocar;
		}

		return quantidade - restante;
	}

	private int transferir(ItemStack[] origem, int indice, ItemStack[] destino, int quantidade) {

		ItemStack pilha = origem[indice];

		if (pilha == null || quantidade <= 0 || destino == itens && !aceita(pilha.getTipo())) {
			return 0;
		}

		int enviados = inserir(destino, pilha, Math.min(quantidade, pilha.getQuantidade()));

		if (enviados > 0) {
			int restante = pilha.getQuantidade() - enviados;

			if (restante == 0) {
				origem[indice] = null;
			} else {
				pilha.setQuantidade(restante);
			}
		}

		return enviados;
	}

	public void salvarDados(save.DadosSave dados, String chave) {
		// REGISTRA A CAPACIDADE PARA IDENTIFICAR O FORMATO DA GRADE.
		dados.inteiro(chave + ".slots", itens.length);

		for (int i = 0; i < itens.length; i++) {
			dados.item(chave + ".slot." + i, itens[i]);
		}
	}

	public void carregarDados(save.DadosSave dados, String chave) {
		// OS SAVES ANTERIORES NÃO REGISTRAVAM A CAPACIDADE.
		int totalSalvo = dados.contem(chave + ".slots") ? dados.inteiro(chave + ".slots") : 36;

		boolean expandido = !somenteLeitura && (totalSalvo == 60 || totalSalvo == 90);
		if (totalSalvo != TOTAL_SLOTS && totalSalvo != 36 && !expandido) {
			throw new IllegalArgumentException("Capacidade de baú inválida: " + totalSalvo);
		}

		ItemStack[] carregados = new ItemStack[expandido ? totalSalvo : TOTAL_SLOTS];

		// PRESERVA A POSIÇÃO DE CADA ITEM NAS PÁGINAS SALVAS.
		for (int i = 0; i < carregados.length; i++) {
			carregados[i] = dados.item(chave + ".slot." + i);
			validarItemSalvo(carregados[i]);
		}

		// REACOMODA OS ITENS DOS SEIS SLOTS ANTIGOS.
		// ALTERA SOMENTE A CÓPIA TEMPORÁRIA DURANTE A VALIDAÇÃO.
		for (int i = carregados.length; i < totalSalvo; i++) {
			ItemStack excedente = dados.item(chave + ".slot." + i);

			if (excedente == null) {
				continue;
			}

			validarItemSalvo(excedente);
			int quantidade = excedente.getQuantidade();
			int inseridos = inserir(carregados, excedente, quantidade);

			if (inseridos != quantidade) {
				throw new IllegalArgumentException(
						"O baú antigo não cabe em 30 slots. " + "Libere espaço usando a versão anterior.");
			}
		}

		// APLICA SOMENTE SE TODOS OS ITENS COUBEREM.
		itens = carregados;
	}

	private void validarItemSalvo(ItemStack item) {
		if (item != null && !aceita(item.getTipo()))
			throw new IllegalArgumentException("Item inválido no armário de livros.");
	}

	private ItemStack[] lerMochila(BackpackGrid mochila) {
		int total = BackpackGrid.COLUNAS * BackpackGrid.LINHAS;
		ItemStack[] resultado = new ItemStack[total];

		for (int i = 0; i < total; i++) {
			resultado[i] = mochila.getItem(i);
		}

		return resultado;
	}

	private void escreverMochila(BackpackGrid mochila, ItemStack[] conteudo) {

		for (int i = 0; i < conteudo.length; i++) {
			mochila.setItem(i, conteudo[i]);
		}
	}

	public java.util.List<ItemStack> copiarConteudo() {
		java.util.List<ItemStack> copia = new java.util.ArrayList<>();

		for (ItemStack pilha : itens) {
			if (pilha != null) {
				copia.add(pilha.copiar(pilha.getQuantidade()));
			}
		}

		return copia;
	}

	public void limparConteudo() {
		java.util.Arrays.fill(itens, null);
	}

	public boolean guardarPilha(BackpackGrid mochila, int indice) {
		ItemStack[] origem = lerMochila(mochila);
		ItemStack pilha = origem[indice];

		if (pilha == null) {
			return false;
		}

		int enviados = transferir(origem, indice, itens, pilha.getQuantidade());

		escreverMochila(mochila, origem);
		return enviados > 0;
	}

	public boolean retirarPilha(BackpackGrid mochila, int indice) {
		ItemStack pilha = itens[indice];

		if (pilha == null) {
			return false;
		}

		ItemStack[] destino = lerMochila(mochila);

		int enviados = transferir(itens, indice, destino, pilha.getQuantidade());

		escreverMochila(mochila, destino);
		return enviados > 0;
	}

	// ATALHO 0: GUARDA OS TIPOS JÁ PRESENTES NO BAÚ.
	public boolean guardarTiposExistentes(BackpackGrid mochila) {
		EnumSet<TipoItem> tipos = EnumSet.noneOf(TipoItem.class);

		for (ItemStack pilha : itens) {
			if (pilha != null) {
				tipos.add(pilha.getTipo());
			}
		}

		ItemStack[] origem = lerMochila(mochila);
		int enviados = 0;

		for (int i = 0; i < origem.length; i++) {
			ItemStack pilha = origem[i];

			if (pilha != null && tipos.contains(pilha.getTipo())) {
				enviados += transferir(origem, i, itens, pilha.getQuantidade());
			}
		}

		escreverMochila(mochila, origem);
		return enviados > 0;
	}

	// ATALHO 1: AGRUPA POR TIPO, EM ORDEM ALFABÉTICA.
	public void organizar() {
		Arrays.sort(itens, Comparator.nullsLast(Comparator.comparing((ItemStack p) -> p.getTipo().getNome())
				.thenComparingInt(ItemStack::getNivelFerramenta)));
	}

	// ATALHO 2 = METADE; ATALHO 3 = TUDO.
	public boolean retirarConteudo(BackpackGrid mochila, boolean metade) {

		ItemStack[] destino = lerMochila(mochila);
		int enviados = 0;

		for (int i = 0; i < itens.length; i++) {
			ItemStack pilha = itens[i];

			if (pilha == null) {
				continue;
			}

			int quantidade = metade ? pilha.getQuantidade() / 2 : pilha.getQuantidade();

			enviados += transferir(itens, i, destino, quantidade);
		}

		escreverMochila(mochila, destino);
		return enviados > 0;
	}

	// LÊ SOMENTE OS SLOTS DE ITENS.
	// O SLOT 0 CONTINUA RESERVADO AO EQUIPAMENTO.
	private ItemStack[] lerHotbar(Hotbar hotbar) {
		ItemStack[] conteudo = new ItemStack[hotbar.capacidade() - 1];

		for (int i = 0; i < conteudo.length; i++) {
			conteudo[i] = hotbar.getItem(i + 1);
		}

		return conteudo;
	}

	private void escreverHotbar(Hotbar hotbar, ItemStack[] conteudo) {
		for (int i = 0; i < conteudo.length; i++) {
			hotbar.setItem(i + 1, conteudo[i]);
		}
	}

	public boolean guardarPilhaHotbar(Hotbar hotbar, int indice) {
		if (indice <= 0 || indice >= hotbar.capacidade()) {
			return false;
		}

		ItemStack[] origem = lerHotbar(hotbar);
		int posicao = indice - 1;
		ItemStack pilha = origem[posicao];

		if (pilha == null) {
			return false;
		}

		int enviados = transferir(origem, posicao, itens, pilha.getQuantidade());

		escreverHotbar(hotbar, origem);
		return enviados > 0;
	}

	public boolean retirarPilhaHotbar(Hotbar hotbar, int indiceBau) {
		ItemStack pilha = itens[indiceBau];

		if (pilha == null) {
			return false;
		}

		ItemStack[] destino = lerHotbar(hotbar);

		int enviados = transferir(itens, indiceBau, destino, pilha.getQuantidade());

		escreverHotbar(hotbar, destino);
		return enviados > 0;
	}

}
