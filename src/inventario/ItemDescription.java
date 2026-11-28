package inventario;

// CLASSE QUE MOSTRA A DESCRIÇÃO DOS ITENS 
public class ItemDescription {

	private String nome;
	private String descricao;
	
	// CONTRUTOR
	public ItemDescription() {
		
		limpar();
	}
	
	// METODO QUE LIMPA A DESCRIÇÃO QUANDO A SETA NÃO ESTA EM CIMA DO SLOT
	public void limpar() {
		
		nome = "";
		descricao =  "";
	}
	
	// METOD QUE DEFINE O ITEM QUE ESTA SELECIONADO E MOSTRA O QUE ELE É
	public void definir(String nome , String descricao) {
		
		this.nome = nome;
		this.descricao = descricao;
	}
	
	// METODO ACESSOR GET AND SET
	// RETORNA O NOME DO OBJETO 
	public String getNome() {
		return nome;
	}
	
	
	// RETORNA A ADESCRIÇÃO 
	public String getDescricao() {
		return descricao;
	}
}
