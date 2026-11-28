package inventario;


// GRADE DE EQUIPAMENTOS 
public class EquipmentGrid {

	// VARIVEIS
	public static final int COLUNAS = 2;
	public static final int LINHAS = 3;
	private int coluna;
	private int linha;
	
	// CONTRUTOR
	public EquipmentGrid() { 
		
		coluna = 0;
		linha = 0;
		
	}
	
	// NAVEGAÇÃO
	public void cima() {
		
		if (linha > 0 ) {
			linha--;
		}
	}
	
	public void baixo() {
		
		if(linha < LINHAS - 1) {
			linha ++;
		}
	}
	
	public void esquerda() {
		
		if(coluna > 0 ) {
			coluna--;
		}
	}
	
	public void direita() {
		
		if(coluna < COLUNAS - 1) {
			coluna++;	
		}
	}
	
	
	// METODO DE ACESSO GET AND SET
	public int getColuna() {
		return coluna;
	}
	
	public int getLinhas() {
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
