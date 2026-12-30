package inventario;

import items.TipoItem;
import objetos.Barco;

// O INVENTARIO DO JOGO
public class Inventory {

	private static final String CHAVE_LIVRO_ESTUDO = "inventario.livroEstudo";
	private static final String CHAVE_LAMPIOES_PENDENTES = "inventario.lampioesPendentes";
	private static final String CHAVE_PECAS_MOTOR_PENDENTES = "inventario.pecasMotorPendentes";
	private static final int KIT_MOTOR_COMPLETO = (1 << Barco.PECAS_MOTOR.size()) - 1;
	private int lampioesPendentes;
	private int pecasMotorPendentes;
	private ItemStack livroEstudo;
	private ItemStack livroEstudoPortatil;

	// VARIAVEIS
	private boolean aberto;
	private final Experiencia experiencia = new Experiencia();
	private InventoryCategory categoriaAtual; 
	private BackpackGrid mochila;
    ItemStack pilhaEntrega(int slot) {
        return slot < 30 ? mochila.getItem(slot) : hotbar.getItem(slot-30);
    }
    void retirarEntrega(int slot, int n) {
        var p=pilhaEntrega(slot);
        if (n < p.getQuantidade()) p.setQuantidade(p.getQuantidade()-n);
        else if(slot<30) mochila.setItem(slot,null);
        else hotbar.setItem(slot-30,null);
    }
	boolean arquivarProjeto(Missao livro) {
        if (!jornada.terminarLeitura(livro)) return false;
        guardarLivroLido(livro);
        return true;
    }

    private void guardarLivroLido(Missao livro) {
        experiencia.registrarProjetoLido();
        for (int slot=0;slot<30+hotbar.capacidade();slot++) {
            ItemStack item=pilhaEntrega(slot);
            if (item!=null && item.projeto()==livro) {
                retirarEntrega(slot,1);
                break;
            }
        }
    }

    private EquipmentGrid equipamentos;
	private LGrid lateral;
	private Hotbar hotbar;
	private ItemDescription descricao;
	private InventoryCursor cursor;
	private Economia economia = new Economia();

	public static final int PRECO_TERRENO_FLORESTA = 40;

	Economia getEconomia() { return economia; }

	public boolean possuiTerrenoFloresta() { return economia.possuiTerrenoFloresta(); }

	public boolean comprarTerrenoFloresta() { return economia.comprarTerrenoFloresta(PRECO_TERRENO_FLORESTA); }

	public final Capitulo capitulo=new Capitulo(this);
    synchronized boolean cortarMadeira(){
        if(!hotbar.podeReceberColeta(TipoItem.TABUA) || !hotbar.podeReceberColeta(TipoItem.LENHA))return false;
        int livres=0;
        for(int i=0;i<30+hotbar.capacidade();i++)if(i!=30 && pilhaEntrega(i)==null)livres++;
        if(livres<2 || !consumirMateriais(new ItemStack[]{new ItemStack(TipoItem.MADEIRA,1)}))return false;
        guardarProduto(TipoItem.TABUA);guardarProduto(TipoItem.LENHA);return true;
    }
    boolean entregarPeca(){return guardarProduto(TipoItem.ENGRENAGEM_PRINCIPAL)!=null;}
    boolean ferramentaProtegida(TipoItem t){return capitulo.ativo() && (t==TipoItem.MACHADO || t==TipoItem.PICARRETA);}
    public boolean recuperar(TipoItem t){
        if(t==TipoItem.MACHADO && capitulo.tem(Capitulo.Marco.CABO_PARTIDO) && capitulo.etapa()<7)return false;
        if(temExemplar(t))return false;
        capitulo.avisar(hotbar.receberPremio(new ItemStack(t,1))?"Ferramenta recuperada.":"Abra espaço para recuperar a ferramenta.");
        return true;
    }
    int reciclagem(TipoItem t){
        if(capitulo.ativo() && t==TipoItem.LATINHA)return 3;

        return valorReciclagem(t);
    }
    private final JornadaLenhador jornada = new JornadaLenhador(this);
	public JornadaLenhador jornada() { return jornada; }

	
	
	// CONTRUTOR
	public Inventory() {
		
		aberto = false;
		categoriaAtual = InventoryCategory.MOCHILA;
		mochila = new BackpackGrid();
		lateral = new LGrid();
		equipamentos = new EquipmentGrid();
		hotbar = new Hotbar(lateral, mochila);
		descricao = new ItemDescription();
		cursor = new InventoryCursor(mochila, equipamentos, lateral, hotbar);
		
	}
	
	// SOMA TODAS AS PILHAS DO MATERIAL NA MOCHILA E NA HOTBAR.
	public int contarMaterial(TipoItem tipo) {
	    int total = 0;

	    for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
	        ItemStack pilha = mochila.getItem(i);

	        if (pilha != null && pilha.getTipo() == tipo) {
	            total += pilha.getQuantidade();
	        }
	    }

	    // SLOT 0 É DE EQUIPAMENTOS, NÃO DE MATERIAIS.
	    for (int i = 1; i < hotbar.capacidade(); i++) {
	        ItemStack pilha = hotbar.getItem(i);

	        if (pilha != null && pilha.getTipo() == tipo) {
	            total += pilha.getQuantidade();
	        }
	    }

	    return total;
	}

	synchronized int contarItensParaVenda(TipoItem tipo) {
		int quantidade = contarMaterial(tipo);
		for (int i = 0; i < lateral.TOTAL_SLOT; i++) {
			ItemStack item = lateral.getItem(i);
			if (item != null && item.getTipo() == tipo) quantidade += item.getQuantidade();
		}
		return quantidade;
	}

	synchronized boolean temExemplar(TipoItem tipo) {
		return contarItensParaVenda(tipo) > 0
				|| livroEstudo != null && livroEstudo.getTipo() == tipo
				|| livroEstudoPortatil != null && livroEstudoPortatil.getTipo() == tipo
				|| main.Game.sceneManager != null && main.Game.sceneManager.temItemGuardadoOuSolto(tipo);
	}

	static int precoDeCompraNaLoja(TipoItem tipo) {
		if (tipo.getNivelLivroMarceneiro() > 0) return tipo.getPrecoCompraLivro();
		return switch (tipo) {
			case BARRA_COBRE -> 14;
			case BARRA_FERRO -> 18;
			case BALDE_METAL -> 32;
			case ENGRENAGEM_PRINCIPAL -> 48;
			case CORREIA_DE_COMANDO -> 20;
			case FILTRO_DE_OLEO -> 26;
			case ROUPA_MERGULHO -> 120;
			case SUBMARINO -> 480;
			default -> 0;
		};
	}

	record Compra(String aviso, DestinoFabricacao destino) {
		Compra(String aviso) { this(aviso, null); }
	}

	static final int PRECO_MACHADO=50;

    synchronized Compra comprarMachado(){
        if(!jornada.faltaMachado())return new Compra("Machado indisponível.");
        if(economia.saldo()<PRECO_MACHADO)return new Compra("Moedas insuficientes.");
        var machado=new ItemStack(TipoItem.MACHADO,1);
        if(!hotbar.receberPremio(machado))return new Compra("Abra espaço na mochila.");
        economia.debitar(PRECO_MACHADO);
        jornada.comprouMachado();
        for(int i=0;i<30;i++)if(mochila.getItem(i)==machado)
            return new Compra("Machado adquirido! Fale com o lenhador.",new DestinoFabricacao(InventoryArea.MOCHILA,i));
        throw new IllegalStateException("Machado sem destino");
    }

    static final int PRECO_MOCHILA = 10;

    synchronized Compra comprarNaLoja(TipoItem tipo) {
        if(tipo==TipoItem.MOCHILA){
            if(hotbar.capacidade()+contarMaterial(tipo)>=Hotbar.TOTAL_SLOTS)return new Compra("Limite de mochilas atingido.");
            if(economia.saldo()<PRECO_MOCHILA)return new Compra("Moedas insuficientes.");
            int slot=mochila.adicionarERetornarSlot(tipo);
            if(slot<0)return new Compra("Abra espaço na mochila.");
            economia.debitar(PRECO_MOCHILA);
            return new Compra("Selecione a mochila no inventário e pressione U.",new DestinoFabricacao(InventoryArea.MOCHILA,slot));
        }
		if(capitulo.oferta(tipo)){
            int preco=tipo==TipoItem.MACHADO?24:22;
            if(economia.saldo()<preco)return new Compra("Moedas insuficientes.");
            ItemStack ferramenta=new ItemStack(tipo,1);
            if(!hotbar.receberPremio(ferramenta))return new Compra("Abra espaço na mochila.");
            int slot=0;
            while(mochila.getItem(slot)!=ferramenta)slot++;
            var destino=new DestinoFabricacao(InventoryArea.MOCHILA,slot);
            economia.debitar(preco);
            capitulo.comprou(tipo);
            return new Compra(capitulo.fala,destino);
        }
        boolean livro = tipo.getNivelLivroMarceneiro() > 0;
		int preco = tipo.cura()>0 ? tipo.cura() : precoDeCompraNaLoja(tipo);
		if (preco <= 0 || livro && !experiencia.podeLerLivro(tipo)) return new Compra("Produto indisponível.");
		if (livro && temExemplar(tipo)) return new Compra("Você já tem um exemplar deste volume.");
		if (economia.saldo() < preco) return new Compra("Moedas insuficientes.");
		DestinoFabricacao destino = guardarProduto(tipo);
		if (destino == null) return new Compra("Inventário cheio.");
		economia.debitar(preco);
		if (livro) {
			ItemStack exemplar = destino.area() == InventoryArea.HOTBAR
					? hotbar.getItem(destino.indice()) : mochila.getItem(destino.indice());
			if (experiencia.itemEstudado(tipo)) exemplar.restaurarEstudo(exemplar.getMetaEstudo(), true);
		}
		return new Compra("Compra concluída.", destino);
	}

	static int valorReciclagem(TipoItem tipo) {
        return switch(tipo) {
            case LATINHA, GARRAFA_VIDRO -> 2;
            case GARRAFA_PLASTICA, CAIXA_PAPELAO -> 1;
            default -> 0;
        };
    }

    synchronized String vender(TipoItem tipo, int quantidade) { return vender(tipo,quantidade,false); }

    synchronized String venderSlot(int slot,int n,boolean reciclar){
        if(slot<0 || slot>=40 || slot==30)return "Escolha um material.";
        var pilha=pilhaEntrega(slot);
        if(pilha==null || n<1 || n>pilha.getQuantidade())return "Quantidade indisponível.";
        var tipo=pilha.getTipo();
        if(ferramentaProtegida(tipo))return "Ferramenta de trabalho.";
        int valor=reciclar?reciclagem(tipo):tipo.getValorVenda();
        if(valor<=0)return "Este item não é comprado aqui.";
        if((long)economia.saldo()+(long)n*valor>Integer.MAX_VALUE)return "Limite de moedas atingido.";
        retirarEntrega(slot,n);
        return pagarVenda(tipo,n,reciclar,n*valor);
    }

    synchronized String vender(TipoItem tipo, int quantidade, boolean reciclar) {
        if(ferramentaProtegida(tipo))return "Ferramenta de trabalho.";
        int preco = reciclar ? reciclagem(tipo) : tipo.getValorVenda();
        if(preco<=0) return "Item sem valor nesta loja.";
		if (quantidade < 1 || contarItensParaVenda(tipo) < quantidade) return "Quantidade indisponível.";
		int valor = preco * quantidade;
		if ((long) economia.saldo() + valor > Integer.MAX_VALUE) return "Limite de moedas atingido.";
		int materiais = Math.min(quantidade, contarMaterial(tipo));
		if (materiais > 0) {
			// A venda pode ultrapassar o limite de uma pilha, por isso consome em lotes.
			for (int resto = materiais; resto > 0;) {
				int lote = Math.min(resto, tipo.getLimitePilha());
				consumirMateriais(new ItemStack[] {new ItemStack(tipo, lote)});
				resto -= lote;
			}
		}
		int restante = quantidade - materiais;
		for (int i = 0; i < lateral.TOTAL_SLOT && restante > 0; i++) {
			ItemStack item = lateral.getItem(i);
			if (item == null || item.getTipo() != tipo) continue;
			int retirar = Math.min(restante, item.getQuantidade());
			if (retirar == item.getQuantidade()) lateral.setItem(i, null);
			else item.setQuantidade(item.getQuantidade() - retirar);
			restante -= retirar;
		}
		return pagarVenda(tipo,quantidade,reciclar,valor);
    }

    private String pagarVenda(TipoItem tipo,int quantidade,boolean reciclar,int valor){
        economia.creditar(valor);
        if(reciclar && capitulo.ativo()){
            int anterior=capitulo.etapa();
            capitulo.venda(tipo,quantidade);
            if(anterior==1 && capitulo.etapa()==2)return "Pedido concluído! +10 moedas de bônus.";
        }
        else if(reciclar && jornada().reciclar(tipo,quantidade))return "Maré limpa! +100 moedas. Compre o machado do lenhador.";
		return "Venda concluída. +" + Economia.formatarMoedas(valor) + ".";
	}

	// AGRUPA OS CUSTOS CASO UMA RECEITA REPITA O MESMO MATERIAL.
	private java.util.Map<TipoItem, Integer> agruparCusto(ItemStack[] custo) {
	    java.util.Map<TipoItem, Integer> totais =
	            new java.util.EnumMap<>(TipoItem.class);

	    for (ItemStack material : custo) {
	        totais.merge(
	                material.getTipo(),
	                material.getQuantidade(),
	                Integer::sum
	        );
	    }

	    return totais;
	}

	public boolean temMateriais(ItemStack[] custo) {
	    if (custo == null || custo.length == 0) {
	        return false;
	    }

	    for (var entrada : agruparCusto(custo).entrySet()) {
	        if (contarMaterial(entrada.getKey()) < entrada.getValue()) {
	            return false;
	        }
	    }

	    return true;
	}

	record DestinoFabricacao(InventoryArea area, int indice) {}

	synchronized DestinoFabricacao fabricar(TipoItem produto, ItemStack[] custo) {
		if (!jornada.liberou(produto)) return null;
		if (!temMateriais(custo)) return null;
		if (!hotbar.podeAdicionar(produto) && !mochila.podeAdicionar(produto)) {
			var restante = agruparCusto(custo);
			if (!consumoAbreEspaco(produto, restante, mochila::getItem, 0, BackpackGrid.COLUNAS * BackpackGrid.LINHAS)
					&& !consumoAbreEspaco(produto, restante, hotbar::getItem, 1, hotbar.capacidade())) return null;
		}
		if (!consumirMateriais(custo)) return null;
		DestinoFabricacao destino = guardarProduto(produto);
        if(destino!=null)experiencia.acumular(capitulo.profissoes.bonus(produto));
		
		return destino;
	}

	private DestinoFabricacao guardarProduto(TipoItem produto) {
		int slot = hotbar.adicionarERetornarSlot(produto);
		if (slot >= 0) return new DestinoFabricacao(InventoryArea.HOTBAR, slot);
		slot = mochila.adicionarERetornarSlot(produto);
		return slot >= 0 ? new DestinoFabricacao(InventoryArea.MOCHILA, slot) : null;
	}

	private boolean consumoAbreEspaco(TipoItem produto, java.util.Map<TipoItem, Integer> restante,
			java.util.function.IntFunction<ItemStack> lerSlot, int inicio, int fim) {
		for (int i = inicio; i < fim; i++) {
			ItemStack pilha = lerSlot.apply(i);
			if (pilha == null) return true;
			int retirar = Math.min(restante.getOrDefault(pilha.getTipo(), 0), pilha.getQuantidade());
			if (retirar == pilha.getQuantidade() || retirar > 0 && pilha.getTipo() == produto) return true;
			if (retirar > 0) restante.computeIfPresent(pilha.getTipo(), (tipo, custo) -> custo - retirar);
		}
		return false;
	}

	// CHAMAR SOMENTE AO CONFIRMAR UMA CONSTRUÇÃO VÁLIDA.
	public boolean consumirMateriais(ItemStack[] custo) {
	    // VERIFICA TUDO ANTES DE RETIRAR QUALQUER ITEM.
	    if (!temMateriais(custo)) {
	        return false;
	    }

	    for (var entrada : agruparCusto(custo).entrySet()) {
	        TipoItem tipo = entrada.getKey();
	        int restante = entrada.getValue();

	        // PRIMEIRO USA A MOCHILA.
	        for (int i = 0;
	                i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS
	                && restante > 0; i++) {

	            ItemStack pilha = mochila.getItem(i);

	            if (pilha == null || pilha.getTipo() != tipo) {
	                continue;
	            }

	            int retirar = Math.min(restante, pilha.getQuantidade());
	            int quantidadeNova = pilha.getQuantidade() - retirar;

	            if (quantidadeNova == 0) {
	                mochila.setItem(i, null);
	            } else {
	                pilha.setQuantidade(quantidadeNova);
	            }

	            restante -= retirar;
	        }

	        // COMPLETA COM OS MATERIAIS DA HOTBAR.
	        for (int i = 1; i < hotbar.capacidade() && restante > 0; i++) {
	            ItemStack pilha = hotbar.getItem(i);

	            if (pilha == null || pilha.getTipo() != tipo) {
	                continue;
	            }

	            int retirar = Math.min(restante, pilha.getQuantidade());
	            int quantidadeNova = pilha.getQuantidade() - retirar;

	            if (quantidadeNova == 0) {
	                hotbar.setItem(i, null);
	            } else {
	                pilha.setQuantidade(quantidadeNova);
	            }

	            restante -= retirar;
	        }
	    }

	    return true;
	}
	
	// METODO QUE ALTERNA O INVENTARIO ENTRE ABERTO E FECHADO 
	public void alternar() {
		
		aberto = !aberto;
	}


	synchronized ItemStack getLivroEstudo() {
		return livroEstudoPortatil != null ? livroEstudoPortatil : livroEstudo;
	}

	synchronized ItemStack getLivroEstudoPortatil() {
		return livroEstudoPortatil;
	}

	synchronized void definirLivroEstudoPortatil(ItemStack livro) {
		livroEstudoPortatil = livro;
	}

	synchronized boolean trocarLivroEstudo(int slot) {
		if (slot <= 0 || slot >= hotbar.capacidade()) return false;
		ItemStack item = hotbar.getItem(slot);
		if (item == null ? livroEstudo == null : item.getTipo().getNivelLivroMarceneiro() == 0)
			return false;
		hotbar.setItem(slot, livroEstudo);
		livroEstudo = item;
		return true;
	}

	synchronized boolean guardarLivroEstudo(int slotPreferido) {
		if (livroEstudo == null) return false;
		if (slotPreferido > 0 && slotPreferido < hotbar.capacidade() && hotbar.getItem(slotPreferido) == null)
			return trocarLivroEstudo(slotPreferido);
		for (int slot = 1; slot < hotbar.capacidade(); slot++) {
			if (hotbar.getItem(slot) == null) return trocarLivroEstudo(slot);
		}
		for (int slot = 0; slot < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; slot++) {
			if (mochila.getItem(slot) == null) {
				mochila.setItem(slot, livroEstudo);
				livroEstudo = null;
				return true;
			}
		}
		return false;
	}
	
	// METODO QUE VERIFICA SE  O INVENTARIO ESTÁ ABERTO
	public boolean estaAberto() {
		
		return aberto;
	}
	
	// METODO QUE CONFIRMA A CATEGORIA 
	public void confirmarCategoria() {
		
		InventoryCategory[] categorias = InventoryCategory.values();
		categoriaAtual = categorias[cursor.getCategoria()];
		cursor.setModoCriar(false);
	}
	
	// METODO DE ACESSO GET AND SET
	// METODO QUE RETORNA A CATEGORIA ATUAL DO ITEM    
	public InventoryCategory getCategoriaAtual() {
		
		return categoriaAtual;
	}
	
	// CURSOR
	public InventoryCursor getCursor() {
		
		return cursor;
	}
	
	
	// RETORNA A DESCRIÇÃO DO ITEM 
	public ItemDescription getDescricao() {
		
		return descricao;
		
	}
	
	public Hotbar getHotbar() {
		
		return hotbar; 
	}
	
	Experiencia getExperiencia() {
		return experiencia;
	}

	public synchronized void salvarDados(save.DadosSave dados) {
		dados.inteiro("inventario.slotsAtivos",hotbar.capacidade());
        experiencia.salvar(dados);
		economia.salvar(dados);
		dados.logico("inventario.progressoPorLivro", true);
		dados.item(CHAVE_LIVRO_ESTUDO, livroEstudo);
		if (lampioesPendentes > 0) dados.inteiro(CHAVE_LAMPIOES_PENDENTES, lampioesPendentes);
		dados.inteiro(CHAVE_PECAS_MOTOR_PENDENTES, pecasMotorPendentes);
        capitulo.salvar(dados);
        jornada.salvar(dados);
        // O slot portátil deixa de existir ao carregar a partida.
        dados.item("inventario.projetoEmLeitura", livroEstudoPortatil != null
                && livroEstudoPortatil.projeto()!=null ? livroEstudoPortatil : null);
	    int totalMochila = BackpackGrid.COLUNAS * BackpackGrid.LINHAS;

	    for (int i = 0; i < totalMochila; i++) {
	        dados.item("inventario.mochila." + i, mochila.getItem(i));
	    }

	    for (int i = 0; i < lateral.TOTAL_SLOT; i++) {
	        dados.item("inventario.lateral." + i, lateral.getItem(i));
	    }

	    // O SLOT ZERO É UMA REFERÊNCIA À FERRAMENTA DA LATERAL.
	    // SALVÁ-LO NOVAMENTE DUPLICARIA ESSA INFORMAÇÃO.
	    for (int i = 1; i < Hotbar.TOTAL_SLOTS; i++) {
	        dados.item("inventario.hotbar." + i, hotbar.getItem(i));
	    }

	    dados.inteiro(
	            "inventario.slotSelecionado",
	            hotbar.getIndice());

	    dados.inteiro(
	            "inventario.equipamentoSelecionado",
	            hotbar.getEquipamentoSelecionado());
	}

	public synchronized void carregarDados(save.DadosSave dados) {
	    Economia economiaSalva = Economia.carregar(dados);
        // Na primeira carga da campanha, mantém o mundo e a economia, mas reinicia a mochila e os estudos.
        if (!dados.contem(JornadaLenhador.CHAVE)) {
            dados = new save.DadosSave();
            new Inventory().salvarDados(dados);
        }
        capitulo.carregar(dados);
        jornada.carregar(dados);
	    int totalMochila = BackpackGrid.COLUNAS * BackpackGrid.LINHAS;

	    ItemStack[] mochilaSalva = new ItemStack[totalMochila];
	    ItemStack[] lateralSalva = new ItemStack[lateral.TOTAL_SLOT];
	    int lampioesDoSave = dados.contem(CHAVE_LAMPIOES_PENDENTES)
	            ? dados.intervalo(CHAVE_LAMPIOES_PENDENTES, 0, lateral.TOTAL_SLOT * TipoItem.LAMPIAO.getLimitePilha())
	            : 0;
	    int pecasPendentesDoSave = dados.contem(CHAVE_PECAS_MOTOR_PENDENTES)
	            ? dados.intervalo(CHAVE_PECAS_MOTOR_PENDENTES, 0, KIT_MOTOR_COMPLETO) : KIT_MOTOR_COMPLETO;
	    int equipamentoAntigo = dados.inteiro("inventario.equipamentoSelecionado");
	    boolean selecionavaLampiao = false;
	    ItemStack[] hotbarSalva = new ItemStack[Hotbar.TOTAL_SLOTS];
	    ItemStack livroSalvo = dados.contem(CHAVE_LIVRO_ESTUDO + ".tipo") ? dados.item(CHAVE_LIVRO_ESTUDO) : null;
	    if (livroSalvo != null && livroSalvo.getTipo().getNivelLivroMarceneiro() == 0)
	        throw new IllegalArgumentException("Item inválido no slot de estudo.");

	    // PRIMEIRO LÊ E VALIDA TUDO, SEM ALTERAR O INVENTÁRIO.
	    for (int i = 0; i < mochilaSalva.length; i++) {
	        mochilaSalva[i] = dados.item("inventario.mochila." + i);
	    }

	    for (int i = 0; i < lateralSalva.length; i++) {
	        ItemStack item = dados.item("inventario.lateral." + i);
	        if (item != null && item.getTipo() == TipoItem.LAMPIAO) {
	            lampioesDoSave += item.getQuantidade();
	            selecionavaLampiao |= i == equipamentoAntigo;
	            continue;
	        }
	        lateralSalva[i] = item;

	        if (!lateral.aceita(lateralSalva[i])) {
	            throw new IllegalArgumentException(
	                    "Item inválido na lateral: " + i);
	        }
	    }

	    int capacidadeSalva=dados.contem("inventario.slotsAtivos")
                ? dados.intervalo("inventario.slotsAtivos",1,Hotbar.TOTAL_SLOTS) : Hotbar.TOTAL_SLOTS;
        for (int i = 1; i < hotbarSalva.length; i++) {
	        hotbarSalva[i] = dados.item("inventario.hotbar." + i);

	        if (i>=capacidadeSalva && hotbarSalva[i]!=null) {
	            throw new IllegalArgumentException(
	                    "Item inválido na hotbar: " + i);
	        }
	    }

	    int slot = dados.inteiro("inventario.slotSelecionado");
	    int equipamento = equipamentoAntigo;

	    if (slot < 0 || slot >= Hotbar.TOTAL_SLOTS
	            || equipamento < 0 || equipamento >= lateral.TOTAL_SLOT) {
	        throw new IllegalArgumentException(
	                "Seleção inválida no inventário salvo.");
	    }

	    // Nos saves anteriores, mova as pilhas para espaços livres sem descartar excedentes.
        if (capitulo.ativo() && !dados.contem("inventario.slotsAtivos")) {
            capacidadeSalva=1;
            int destino=0;
            for(int i=1;i<hotbarSalva.length;i++){
                if(hotbarSalva[i]==null)continue;
                while(destino<mochilaSalva.length && mochilaSalva[destino]!=null)destino++;
                if(destino==mochilaSalva.length){
                    capacidadeSalva=i+1;
                }else{
                    mochilaSalva[destino++]=hotbarSalva[i];
                    hotbarSalva[i]=null;
                }
            }
        }

        // APLICA SOMENTE DEPOIS DA VALIDAÇÃO.
	    experiencia.carregar(dados);

	    economia = economiaSalva;
        capitulo.concluirReciclagem();
        jornada.pagarLimpeza();
	    for (int i = 0; i < mochilaSalva.length; i++) {
	        mochila.setItem(i, mochilaSalva[i]);
	    }
	    livroEstudo = livroSalvo;

	    for (int i = 0; i < lateralSalva.length; i++) {
	        lateral.setItem(i, lateralSalva[i]);
	    }

	    hotbar.definirCapacidade(capacidadeSalva);
        for (int i = 1; i < hotbarSalva.length; i++) {
            hotbar.setItem(i, hotbarSalva[i]);
	    }
        livroEstudoPortatil=null;
        if (dados.contem("inventario.projetoEmLeitura.tipo")) {
            ItemStack projeto = dados.item("inventario.projetoEmLeitura");
            if (projeto!=null && projeto.projeto()!=null) hotbar.receberColeta(projeto);
        }
        for (Missao livro : Missao.values())
            if (livro.ferramenta==null && jornada.concluiu(livro)) guardarLivroLido(livro);
        jornada.entregarLivrosAntigos(hotbar);
        if (!dados.contem("inventario.progressoPorLivro")) {
            java.util.List<ItemStack> volumes = new java.util.ArrayList<>();
            if (livroEstudo != null) volumes.add(livroEstudo);
            for (int i = 1; i < Hotbar.TOTAL_SLOTS; i++) if (hotbar.getItem(i) != null) volumes.add(hotbar.getItem(i));
            for (int i = 0; i < totalMochila; i++) if (mochila.getItem(i) != null) volumes.add(mochila.getItem(i));
            experiencia.migrarProgressoLivros(volumes);
        }
        if (selecionavaLampiao) {
            for (int i = 0; i < lateral.TOTAL_SLOT; i++) {
                if (lateral.getItem(i) != null) {
                    equipamento = i;
                    break;
                }
            }
        }
        hotbar.restaurarSelecao(slot, equipamento);
        lampioesPendentes = lampioesDoSave;
        pecasMotorPendentes = pecasPendentesDoSave;
        entregarItensPendentes();
	}

	public synchronized void entregarItensPendentes() {
		if (pecasMotorPendentes != 0) entregarPecasMotorNaMochila();
		while (lampioesPendentes > 0 && hotbar.receberColeta(TipoItem.LAMPIAO)) lampioesPendentes--;
	}

	private void entregarPecasMotorNaMochila() {
		for (int i = 0; i < Barco.PECAS_MOTOR.size(); i++) {
			int peca = 1 << i;
			if ((pecasMotorPendentes & peca) != 0 && mochila.adicionar(Barco.PECAS_MOTOR.get(i)))
				pecasMotorPendentes &= ~peca;
		}
	}
	
}
