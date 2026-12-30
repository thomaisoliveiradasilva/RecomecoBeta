package inventario;

public enum InventoryCategory {

	MOCHILA("Mochila"),
	CONTRUIR("Construção"),
	ESTUDOS("Ler e Estudar"),
	CRIAR("Itens"),
	PROFISSOES("Profissões"),
	MAPA("Mapa"),
	MISSOES("Missões"),
	OPCAO("Opções");
	
	private final String nome;
	
	InventoryCategory(String nome) {
		
		this.nome = nome;
		
	}
	
	public String getNome() {
		
		return nome;
	}
	
}
