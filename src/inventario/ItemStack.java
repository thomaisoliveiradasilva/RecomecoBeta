package inventario;

import java.util.Objects;

import items.TipoItem;

// CLASSE PILHA DE INTENS PARA SER COLOCADO NA HOTBAR
public class ItemStack {

	// VARIAVEIS
	private final TipoItem tipo;
	private int quantidade;
	private int nivelFerramenta = 1;
	private int xpEstudo;
	private boolean estudoConcluido;
	private boolean tochaApagada;

	public boolean tochaApagada() { return tochaApagada; }

	public void definirTochaApagada(boolean apagada) {
		if (tipo != TipoItem.TOCHA) throw new IllegalStateException("O item não é uma tocha.");
		tochaApagada = apagada;
	}

	public int getMetaEstudo() { return tipo.getNivelLivroMarceneiro() * 1000; }
	public int getXpEstudo() { return xpEstudo; }
	public boolean isEstudoConcluido() { return estudoConcluido; }
	public void restaurarEstudo(int xp, boolean concluido) {
		if (getMetaEstudo() == 0 || xp < 0 || xp > getMetaEstudo() || concluido && xp != getMetaEstudo())
			throw new IllegalArgumentException("Progresso de livro inválido");
		xpEstudo = xp;
		estudoConcluido = concluido;
	}

	
	// CONTRUTOR
	public ItemStack(TipoItem tipo , int quantidade) {
		
		this.tipo = Objects.requireNonNull(tipo);
		
		// USA A MESMA VALIDAÇÃO NA CIRAÇÃO E NAS ALTERAÇÕES.
		setQuantidade(quantidade);
		
		
	}
	
	public int getNivelFerramenta() { return nivelFerramenta; }

	public java.awt.image.BufferedImage getIcone() {
		return graficos.ArteForja.equipamento(tipo, nivelFerramenta);
	}

	public java.awt.image.BufferedImage getSpriteColetavel() {
		return nivelFerramenta > 1 ? getIcone() : tipo.getSpriteColetavel();
	}
	
	public void setNivelFerramenta(int nivel) {
		if (!tipo.podeEquiparNaLateral() || nivel < 1)
			throw new IllegalArgumentException("Nível de ferramenta inválido");
		nivelFerramenta = nivel;
	}
	public ItemStack copiar(int quantidade) {
	    ItemStack copia = new ItemStack(tipo, quantidade);
	    copia.xpEstudo = xpEstudo;
	    copia.estudoConcluido = estudoConcluido;
	    copia.tochaApagada = tochaApagada;

	    if (tipo.podeEquiparNaLateral()) {
	        copia.setNivelFerramenta(nivelFerramenta);
	    }

	    return copia;
	}
	
	// METODO ACESSORE
	
	public TipoItem getTipo() {
		return tipo;
	}
	
	public String getNome() {
		String qualidade = switch (nivelFerramenta) {
			case 2 -> " · AÇO";
			case 3 -> " · " + TipoItem.ACO_MELHORADO.getNome();
			case 4 -> " · AÇO MÁGICO";
			case 5 -> " · AÇO MALIGNO";
			default -> "";
		};
		return tipo.getNome() + qualidade;
	}
	
	public int getQuantidade() {
		return quantidade;
	}
	
	public void setQuantidade(int quantidade) {
		
		// UMA PILHA EXISTENTE PRECISA TER UMA QUANITDADE VÁLIDA.
		if(quantidade < 1 || quantidade > tipo.getLimitePilha()) {
			throw new IllegalArgumentException("Quantidade inválida para " + tipo.getNome());
			
		}
		
		this.quantidade = quantidade;
	}
	
	
}
