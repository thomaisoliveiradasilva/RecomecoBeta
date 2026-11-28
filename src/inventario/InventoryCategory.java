package inventario;

public enum InventoryCategory {

	MOCHILA("MOCHILA"),
	CONTRUIR("CONSTRUÇÃO"),
	ESTUDOS("LIVROS"),
	CRIAR("TODOS OS ITENS"),
	MELHORAR("ITENS ESTUDADOS"),
	MISSOES("MISSÕES"),
	OPCAO("SAVE");
	
	private final String nome;
	
	InventoryCategory(String nome) {
		
		this.nome = nome;
		
	}
	
	public String getNome() {
		
		return nome;
	}
	
}
