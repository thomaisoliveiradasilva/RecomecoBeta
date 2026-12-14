package inventario;

import java.util.Objects;

import items.TipoItem;

// CLASSE PILHA DE INTENS PARA SER COLOCADO NA HOTBAR
public class ItemStack {
	public static final int DURABILIDADE_MAXIMA = 100;

	// VARIAVEIS
	private final TipoItem tipo;
	private int quantidade;
	private int nivelFerramenta = 1;
	private int xpEstudo;
	private boolean estudoConcluido;
	private boolean tochaApagada;
	private int durabilidade = DURABILIDADE_MAXIMA;
	private static final int IMPACTOS_PEDRA_PARA_CEGAR = 5;
	private int impactosNaPedra;
	private boolean afiado;

	public int getImpactosNaPedra() { return impactosNaPedra; }
	public boolean estaAfiado() { return afiado; }
	public int bonusDeGume() { return afiado && !estaSemDurabilidade() ? 1 : 0; }

	public void restaurarGume(int impactos, boolean afiado) {
		if (!tipo.temDurabilidade() || impactos < 0 || impactos > IMPACTOS_PEDRA_PARA_CEGAR
				|| impactos > 0 && tipo != TipoItem.MACHADO)
			throw new IllegalArgumentException("Gume inválido");
		impactosNaPedra = impactos;
		this.afiado = afiado;
	}

	public boolean amolar() {
		if (!tipo.temDurabilidade() || afiado && durabilidade == DURABILIDADE_MAXIMA) return false;
		durabilidade = DURABILIDADE_MAXIMA;
		restaurarGume(0, true);
		return true;
	}

	public void baterMachadoNaPedra() {
		if (tipo != TipoItem.MACHADO || impactosNaPedra >= IMPACTOS_PEDRA_PARA_CEGAR) return;
		impactosNaPedra++;
		durabilidade = Math.min(durabilidade, DURABILIDADE_MAXIMA
				* (IMPACTOS_PEDRA_PARA_CEGAR - impactosNaPedra) / IMPACTOS_PEDRA_PARA_CEGAR);
		if (durabilidade == 0) afiado = false;
	}

	public int getDurabilidade() { return durabilidade; }
	public boolean estaSemDurabilidade() { return tipo.temDurabilidade() && durabilidade == 0; }

	public void restaurarDurabilidade(int valor) {
		if (!tipo.temDurabilidade() || valor < 0 || valor > DURABILIDADE_MAXIMA)
			throw new IllegalArgumentException("Durabilidade inválida");
		durabilidade = tipo == TipoItem.PICARRETA ? DURABILIDADE_MAXIMA : valor;
	}

	public void desgastar() {
		if (tipo != TipoItem.PICARRETA && tipo.temDurabilidade() && durabilidade > 0 && --durabilidade == 0) afiado = false;
	}

	public boolean mesmoEquipamento(ItemStack outro) {
		return tipo == outro.tipo && nivelFerramenta == outro.nivelFerramenta && durabilidade == outro.durabilidade
				&& impactosNaPedra == outro.impactosNaPedra && afiado == outro.afiado;
	}

	void desenharDurabilidade(java.awt.Graphics g, int x, int y, int largura) {
		g.setColor(new java.awt.Color(0x252630));
		g.fillRect(x, y, largura, 4);
		int preenchimento = (largura - 2) * durabilidade / DURABILIDADE_MAXIMA;
		g.setColor(new java.awt.Color(durabilidade > 55 ? 0x6fc594 : durabilidade > 20 ? 0xffc568 : 0xe56a62));
		g.fillRect(x + 1, y + 1, preenchimento, 2);
	}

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
	    copia.durabilidade = durabilidade;
	    copia.impactosNaPedra = impactosNaPedra;
	    copia.afiado = afiado;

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
			case 3 -> " · AÇO REFORÇADO";
			case 4 -> " · VENENITA";
			case 5 -> " · DIAMANTITA";
			case 6 -> " · CURA LENDÁRIA";
			default -> "";
		};
		return tipo.getNome() + qualidade + (afiado ? " · AFIADO" : "");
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
