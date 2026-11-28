package inventario;

// GRADE LATERAL EM L
public class LGrid {

	// VARIAVEIS
	public int coluna;
	public int linha;
	public final int TOTAL_SLOT = 10;
	private final ItemStack[] itens = new ItemStack[TOTAL_SLOT];
	
	// CONTRUTOR
	public LGrid() {
		coluna = 0;
		linha = 0;
		
		
	}
	
	
	// NAVEGAÇÃO 
	public void cima() {
		
		if(linha > 0 ) {
			linha--;
		}
	}
	
	public void baixo() {
		
		if(linha < 1) {
			linha++;
		}
	}
	
	public void esquerda() {
		
		if(linha == 1  && coluna > 0) {
			
			coluna--;
		}
	}
	
	public void direita() {
		
		if(linha == 1 && coluna < 4) {
			coluna++;
		}
	}
	
	// NULL É ÉRMITIDO PARA ESVAZIAR UM SLOT
	public boolean aceita(ItemStack item) {
		return item == null || item.getTipo().podeEquiparNaLateral();
	}
	
	
	// METODO DE ACESSO GET AND SET 
	
	public int getColuna() {
		
		return coluna;
	}
	
	public int getLinha() {
		
		return linha;
	}
	
	public int getIndice() {
		
		if(linha == 0) {
			
			return coluna;
		}
		
		return 5 + coluna;
	}
	
	public void setLinha(int linha) {
		this.linha = linha;
	}
	
	public void setColuna(int coluna) {
		this.coluna = coluna;
	}
	
	// CONSULTA O TIME DE UM SLOT
	public ItemStack getItem(int indice) {
		return itens[indice];
	}
	
	// GUARDA O ITEM SOMENTE SE ELE FOR PERMITIDO
	public void setItem(int indice, ItemStack item) {

		if(!aceita(item)) {
			throw new IllegalArgumentException( "A lateral aceita paneas armas e ferramentas");			
		}
		itens[indice] = item;
	}
	
}
