package inventario;

import java.util.Objects;

import items.TipoItem;

// CLASSE PILHA DE INTENS PARA SER COLOCADO NA HOTBAR
public class ItemStack {
    private Missao projeto;
    Missao projeto() { return projeto; }
    public String idProjeto() { return projeto == null ? "" : projeto.name(); }
    public void definirProjeto(String id) {
        var livro = Missao.valueOf(id);
        if (tipo != TipoItem.PROJETO_LENHADOR || livro.ferramenta != null) throw new IllegalArgumentException(id);
        projeto = livro;
    }
    boolean livroDeLeitura() { return projeto != null || getMetaEstudo() > 0; }
    private boolean ferramentaNova;
    public boolean ferramentaNova() { return ferramentaNova; }
    public void definirFerramentaNova(boolean nova) { ferramentaNova = nova && getTipo().podeEquiparNaLateral(); }

	// VARIAVEIS
	private final TipoItem tipo;
	private int quantidade;
	private int nivelFerramenta = 1;
	private int xpEstudo;
	private boolean estudoConcluido;
	private boolean tochaApagada;
	private static final int IMPACTOS_PEDRA_PARA_CEGAR = 5;
	private int impactosNaPedra;
	private boolean afiado;

	public int getImpactosNaPedra() { return impactosNaPedra; }
	public boolean estaAfiado() { return afiado; }
	public int bonusDeGume() { return afiado ? 1 : 0; }

	public void restaurarGume(int impactos, boolean afiado) {
		if (!tipo.ehEquipamentoForjavel() || impactos < 0 || impactos > IMPACTOS_PEDRA_PARA_CEGAR
				|| impactos > 0 && tipo != TipoItem.MACHADO)
			throw new IllegalArgumentException("Gume inválido");
		impactosNaPedra = impactos;
		this.afiado = afiado;
	}

	public boolean amolar() {
		if (!tipo.ehEquipamentoForjavel() || afiado) return false;
		restaurarGume(0, true);
		return true;
	}

	public void baterMachadoNaPedra() {
		if (tipo != TipoItem.MACHADO || impactosNaPedra >= IMPACTOS_PEDRA_PARA_CEGAR) return;
		impactosNaPedra++;
		if (impactosNaPedra == IMPACTOS_PEDRA_PARA_CEGAR) afiado = false;
	}

	public boolean mesmoEquipamento(ItemStack outro) {
		return tipo == outro.tipo && nivelFerramenta == outro.nivelFerramenta
				&& impactosNaPedra == outro.impactosNaPedra && afiado == outro.afiado;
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
		if (tipo == TipoItem.CABO_FORJADO) return graficos.ArteForja.caboForjado(nivelFerramenta);
		if (tipo.ehPecaForjada()) return graficos.ArteForja.pontaForjada(tipo.ferramentaDaPonta(), nivelFerramenta);
		var material = graficos.ArteForja.iconeMaterialInventario(tipo);
		return material != null ? material : graficos.ArteForja.equipamento(tipo, nivelFerramenta);
	}

	public java.awt.image.BufferedImage getSpriteColetavel() {
		return tipo.podeEquiparNaLateral() || tipo.ehPecaForjada() ? getIcone() : tipo.getSpriteColetavel();
	}
	
	public void setNivelFerramenta(int nivel) {
		if ((!tipo.podeEquiparNaLateral() && !tipo.ehPecaForjada()) || nivel < 1
				|| tipo.ehPecaForjada() && LigaForja.paraNivel(nivel) == null)
			throw new IllegalArgumentException("Nível de ferramenta inválido");
		nivelFerramenta = nivel;
	}
	public ItemStack copiar(int quantidade) {
	    ItemStack copia = new ItemStack(tipo, quantidade);
	    copia.projeto = projeto;
        copia.xpEstudo = xpEstudo;
	    copia.estudoConcluido = estudoConcluido;
	    copia.tochaApagada = tochaApagada;
	    copia.impactosNaPedra = impactosNaPedra;
	    copia.afiado = afiado;
        copia.ferramentaNova = ferramentaNova;

	    if (tipo.podeEquiparNaLateral() || tipo.ehPecaForjada()) {
	        copia.setNivelFerramenta(nivelFerramenta);
	    }

	    return copia;
	}
	
	// METODO ACESSORE
	
	public TipoItem getTipo() {
		return tipo;
	}
	
	public String getNome() {
        if((tipo==TipoItem.MACHADO || tipo==TipoItem.PICARRETA) && world.Rota.ativa())return tipo.getNome()+" · "+main.Game.inventoryMenuAtivo.getInventory().capitulo.estado(tipo);
        if (projeto!=null) return projeto.premio;
		if (tipo.ehPecaForjada()) {
			String metal = LigaForja.paraNivel(nivelFerramenta).produto().getNome().replaceFirst("^LINGOTE (DE )?", "");
			return tipo.getNome() + " · " + metal;
		}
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
