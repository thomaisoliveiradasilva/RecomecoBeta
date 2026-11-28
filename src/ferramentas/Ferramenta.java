package ferramentas;

public class Ferramenta {
	
	// VARIVEIS
	private String nome;
	private int forca;
	private int durabilidadeMaxima;
	private int durabilidade;
	
	public Ferramenta(String nome, int forca, int durabilidadeMaxima ) {
		if(forca <= 0 || durabilidadeMaxima <= 0) {
			throw new IllegalArgumentException( "força e durabidade devem ser mairores que zero");
		}
		
		this.nome = nome;
		this.forca = forca;
		this.durabilidadeMaxima = durabilidadeMaxima;
		this.durabilidade = durabilidadeMaxima;
		
	}
	
	// RETORNO FALSE QUANDO A FERRAMENTA ESTÁ QUEBRADA CHAME ESTE MÉTDO SOMENTE QUANDO A AÇÃO ATINGIR UM ALVO VÁLIDO.
	public boolean usar() {
		if(estaQuebrada()) {
			return false;
		}
		
		durabilidade--;
		return true;
	}
	
	// METODO SE ESTADO 
	public boolean estaQuebrada() {
		return durabilidade == 0;
	}
	
	// GETTER AND SETTER
	public String getNome() {
		return nome;
	}
	
	public int getForca() {
		return forca;
	}
	
	public int getDurabilidade() {
		return durabilidade;
	}
	
	public int getDurabilidadeMaxima() {
		return durabilidadeMaxima;
	}
	
	
	
}
