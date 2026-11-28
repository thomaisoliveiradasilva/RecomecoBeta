package inventario;

// GRADE DOS ITENS 
public class BackpackGrid {

	// VARIAVIES
	public static final int COLUNAS = 5; // QUANTIDADE DE COLUNAS 
	public static final int LINHAS = 6; // QUANTIDADE DE LINHAS
	private final ItemStack[] itens = new ItemStack[COLUNAS*LINHAS]; // GUARDA AS PILHAS DO 30 SLOTS DA MOCHILA
	
	//public static final int TOTAL_SLOTS = COLUNAS * LINHAS; // TOTAL DE SLOTS
	
	private int coluna;   
	private int linha; 
	
	
	// CONTRUTOR
	public BackpackGrid() {
		
		coluna = 0;
		linha = 0;
		
	}
	
	// NAVEGAÇÃO ENTRE AS LINHAS E COLUNAS 
	public void cima() {
		
		if (linha > 0) {
			linha--;
		}
		
	}
	
	public void baixo() {
		
		if(linha < LINHAS  -1) {
			linha++;
		}
	}
		
	public void esquerda() {
	
		if(coluna > 0) {
			coluna--;
		}
		
	}
	
	public void direita() {
		
		if(coluna < COLUNAS - 1) {
			coluna++;
		}
	}
	
	// CONSULTA A PILHA DE UM SLOT
	private int encontrarDestino(items.TipoItem tipo) {
		// COMPLETA PILHAS DO MESMO TIPO ANTES DE OCUPAR UM SLOT VAZIO.
		for (int i = 0; i < itens.length; i++) {
			ItemStack pilha = itens[i];
			if (pilha != null && pilha.getTipo() == tipo
					&& pilha.getQuantidade() < tipo.getLimitePilha()) return i;
		}
		for (int i = 0; i < itens.length; i++) {
			if (itens[i] == null) return i;
		}
		return -1;
	}

	public boolean podeAdicionar(items.TipoItem tipo) {
		return encontrarDestino(tipo) != -1;
	}

	// ADICIONA UMA UNIDADE SEM ULTRAPASSAR O LIMITE DA PILHA.
	public boolean adicionar(items.TipoItem tipo) {
		return adicionarERetornarSlot(tipo) >= 0;
	}

	int adicionarERetornarSlot(items.TipoItem tipo) {
		int destino = encontrarDestino(tipo);
		if (destino < 0) return -1;
		if (itens[destino] == null) itens[destino] = new ItemStack(tipo, 1);
		else itens[destino].setQuantidade(itens[destino].getQuantidade() + 1);
		return destino;
	}

	// CONSULTA A PILHA DE UM SLOT
	public ItemStack getItem(int indice) {
		return itens[indice];
	}
	
	// DEFINE A PILHA DO SLOT. NULL REPRESENTA UM SLOT VAZIO.
	public void setItem(int indice, ItemStack item) {
		itens[indice] = item;
	}
	
	
	// METODOS ACESSORES GET AND SET 
	public int getColuna() {
		return coluna;
	}
	
	public int getLinha() {
		return linha;
	}
	
	public int getIndice() {
		
		return linha * COLUNAS + coluna;
	}
	
	public void setLinha(int linha) {
		this.linha = linha;
	}
	
	public void setColuna(int coluna) {
		this.coluna = coluna;
	}
	
}
