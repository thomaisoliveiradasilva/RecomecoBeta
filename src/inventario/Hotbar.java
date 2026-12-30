package inventario;

// DECLARAÇÃO DE IMPORTS
import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import items.TipoItem;

import graficos.Spritsheet;
import main.Game;

// AREA DE RAPIDO ACESSO DOS ITENS NA MÃO DO JOGADOR
public class Hotbar {
	private final graficos.EntradaMenu entradaSeletor = new graficos.EntradaMenu();

	// VARIAVEIS
	public static final int TOTAL_SLOTS = 10;
	private static final BufferedImage FUNDO_PAINEL = new Spritsheet("/res/menus/hotbar.png").getSprite(0, 48, 80, 16);
	private final ItemStack[] slots;
	private int indice;
    private int capacidade = TOTAL_SLOTS;

    public int capacidade() { return capacidade; }

    void definirCapacidade(int total) {
        capacidade = Math.clamp(total, 1, TOTAL_SLOTS);
        indice = Math.min(indice, capacidade - 1);
    }

    void mascarar(Graphics g, int x, int y) {
        if (capacidade == TOTAL_SLOTS) return;
        Graphics painel = g.create();
        int inicio = x + capacidade * 31;
        int largura = (TOTAL_SLOTS - capacidade) * 31;
        painel.setColor(new java.awt.Color(0xffa365));
        painel.fillRect(inicio, y-1, largura+2, 33);
        painel.setColor(new java.awt.Color(0x38191c));
        painel.drawLine(inicio,y,inicio,y+30);
        painel.dispose();
    }
	private LGrid lateral;
	private BackpackGrid mochila;
	private int equipamentoSelecionado;
	private int cursorEquipamento;
	private volatile boolean seletorAberto;
	private BufferedImage arteEquipamentos;
	public BufferedImage hotbar;
	private int direcaoAnalogicaAnterior;

	public static void desenharFundoPainel(Graphics g, int x, int y, int largura, int altura) {
		g.drawImage(FUNDO_PAINEL, x, y, largura, altura, null);
	}

	// Inicializa os slots e a imagem da barra de itens.
	public Hotbar() {
		slots = new ItemStack[TOTAL_SLOTS];
		indice = 0;

		hotbar = new Spritsheet("/res/menus/hotbar.png").getSprite(0, 270, 322, 34);
	}

	// Inicializa o acesso às ferramentas e o bloco do seletor.
	public Hotbar(LGrid lateral) {
		this();
		this.lateral = lateral;

		arteEquipamentos = new Spritsheet("/res/menus/hotbar.png").getSprite(32, 0, 32, 32);
	}

	// USA A MESMA MOCHILA EXIBIDA NO INVENTÁRIO PARA RECEBER O EXCEDENTE.
	public Hotbar(LGrid lateral, BackpackGrid mochila) {
		this(lateral);
		this.mochila = mochila;
	}

	private java.util.List<Integer> equipamentosDisponiveis() {
		java.util.List<Integer> equipamentos = new java.util.ArrayList<>();

		if (lateral != null) {
			for (int i = 0; i < 10; i++) {
				if (lateral.getItem(i) != null) {
					equipamentos.add(i);
				}
			}
		}

		return equipamentos;
	}

	public boolean podeReceberColeta(TipoItem tipo) {
		return podeAdicionar(tipo) || (mochila != null && mochila.podeAdicionar(tipo));
	}

	// PRIORIZA A HOTBAR E ENVIA PARA A MOCHILA SOMENTE QUANDO NÃO HÁ ESPAÇO.
	public boolean receberColeta(TipoItem tipo) {
		return adicionar(tipo) || (mochila != null && mochila.adicionar(tipo));
	}

	// METODO EQUIPA O ITEN SELECIONADO NO SLOT 0 DA HOTBAR
	public void abrirSeletorEquipamentos() {
		if (lateral == null || seletorAberto)
			return;
		entradaSeletor.reiniciar();
		cursorEquipamento = equipamentoSelecionado;

		direcaoAnalogicaAnterior = 0;

		java.util.List<Integer> equipamentos = equipamentosDisponiveis();

		if (equipamentos.isEmpty()) {
			return;
		}

		if (!equipamentos.contains(cursorEquipamento)) {
			cursorEquipamento = equipamentos.get(0);
		}

		seletorAberto = true;
		audios.Audio.tocarDirecional();
	}

	// // METODO QUE ABRE O SELETOR DE ARMAS E FERRAMENTAS
	public boolean seletorEquipamentosAberto() {
		return seletorAberto;
	}

	// METODO QUE MOVE O SELETOR NO ATALHO FERRAMENTAS
	public void moverSeletorEquipamentos(int passo) {
		if (!seletorAberto || passo == 0) {
			return;
		}

		java.util.List<Integer> equipamentos = equipamentosDisponiveis();

		if (equipamentos.isEmpty()) {
			return;
		}

		int atual = equipamentos.indexOf(cursorEquipamento);

		if (atual < 0) {
			atual = 0;
		}

		int proximo = Math.floorMod(atual + Integer.signum(passo), equipamentos.size());

		int escolhido = equipamentos.get(proximo);

		if (cursorEquipamento != escolhido) {
			cursorEquipamento = escolhido;
			audios.Audio.tocarDirecional();
		}
	}

	// METODO QUE FECHA O ATALHO DAS FERRAMENTAS
	public void fecharSeletorEquipamentos(boolean confirmar) {
		if (!seletorAberto)
			return;
		if (confirmar && lateral.getItem(cursorEquipamento) != null) {
			equipamentoSelecionado = cursorEquipamento;
			indice = 0;
			audios.Audio.tocarColocarNoSlot();
		}
		seletorAberto = false;
	}

	public int getEquipamentoSelecionado() {
		return equipamentoSelecionado;
	}

	public boolean temLampiao() {
		for (ItemStack item : slots) {
			if (item != null && item.getTipo() == TipoItem.LAMPIAO) return true;
		}
		if (mochila != null) {
			for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
				ItemStack item = mochila.getItem(i);
				if (item != null && item.getTipo() == TipoItem.LAMPIAO) return true;
			}
		}
		return false;
	}

	private int encontrarEspacoFerramentaColetada() {
		for (int i = 1; i < capacidade; i++) {
			if (slots[i] == null) {
				return i;
			}
		}

		return -1;
	}

	private int vagaPremio(){
        if(mochila!=null) for(int i=0;i<BackpackGrid.COLUNAS*BackpackGrid.LINHAS;i++)
            if(mochila.getItem(i)==null)return i;
        return -1;
    }
    public boolean cabePremio(ItemStack pilha){
        return pilha.getTipo()==TipoItem.PROJETO_LENHADOR ? podeReceberColeta(pilha) : vagaPremio()>=0;
    }
    public boolean receberPremio(ItemStack pilha){
        if(pilha.getTipo()==TipoItem.PROJETO_LENHADOR)return receberColeta(pilha);
        int vaga=vagaPremio();
        if(vaga<0)return false;
        pilha.definirFerramentaNova(true);
        mochila.setItem(vaga,pilha);
        return true;
    }

    private final long[] coleta=new long[TOTAL_SLOTS];

    public boolean podeReceberColeta(ItemStack conteudo) {
		if (!conteudo.getTipo().podeEquiparNaLateral()) {
			return podeReceberColeta(conteudo.getTipo());
		}

		if (encontrarEspacoFerramentaColetada() != -1) {
			return true;
		}

		if (mochila != null) {
			for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {

				if (mochila.getItem(i) == null) {
					return true;
				}
			}
		}

		return false;
	}

	public int receberPilhaColetada(ItemStack conteudo) {
		int recebidos = 0;

		for (int i = 0; i < conteudo.getQuantidade(); i++) {
			if (!receberColeta(conteudo)) {
				break;
			}

			recebidos++;
		}

		return recebidos;
	}

	public void selecionarEquipamentoPorDirecao(double x, double y) {
		if (!seletorAberto) {
			return;
		}

		int direcao = Math.abs(x) < 0.5 ? 0 : x > 0 ? 1 : -1;

		if (direcao != 0 && direcao != direcaoAnalogicaAnterior) {
			moverSeletorEquipamentos(direcao);
		}

		direcaoAnalogicaAnterior = direcao;
	}

	public boolean receberColeta(ItemStack conteudo) {
		if (conteudo.livroDeLeitura()) {
			int destino = encontrarSlotDisponivel(conteudo.getTipo());
			if (destino != -1) {
				slots[destino] = conteudo.copiar(1);
            coleta[destino]=System.nanoTime();
				return true;
			}
			if (mochila != null) for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
				if (mochila.getItem(i) == null) {
					mochila.setItem(i, conteudo.copiar(1));
					return true;
				}
			}
			return false;
		}
		if (!conteudo.getTipo().podeEquiparNaLateral()) {
			return receberColeta(conteudo.getTipo());
		}

		int destino = encontrarEspacoFerramentaColetada();

		if (destino != -1) {
			slots[destino] = conteudo.copiar(1);
            coleta[destino]=System.nanoTime();
			return true;
		}

		if (mochila != null) {
			for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {

				if (mochila.getItem(i) == null) {
					mochila.setItem(i, conteudo.copiar(1));
					return true;
				}
			}
		}

		return false;
	}

	public void restaurarSelecao(int slotSelecionado, int equipamento) {

		if (slotSelecionado < 0 || slotSelecionado >= TOTAL_SLOTS || equipamento < 0 || equipamento >= 10) {
			throw new IllegalArgumentException("Seleção da hotbar inválida no save.");
		}

		indice = Math.min(slotSelecionado, capacidade-1);
		equipamentoSelecionado = equipamento;
		cursorEquipamento = equipamento;
		seletorAberto = false;
	}

	// METODO QUE DESENHA O SELETOR NO ATALHO DAS FERRAMENTAS
	public void renderSeletorEquipamentos(Graphics g, int centroX, int cabecaY, int pesY) {
		if (!seletorAberto) { entradaSeletor.reiniciar(); return; }
		entradaSeletor.desenhar(g, this, desenho -> renderConteudoSeletor(desenho, centroX, cabecaY, pesY));
	}

	private void renderConteudoSeletor(Graphics g, int centroX, int cabecaY, int pesY) {

		if (!seletorAberto || lateral == null) {
			return;
		}

		if (Game.inventoryMenuAtivo != null && Game.inventoryMenuAtivo.estaComBauAberto()) {
			return;
		}

		java.util.List<Integer> equipamentos = equipamentosDisponiveis();

		if (equipamentos.isEmpty()) {
			return;
		}

		int atual = equipamentos.indexOf(cursorEquipamento);

		if (atual < 0) {
			atual = 0;
		}

		int quantidade = equipamentos.size();
		int vizinhosEsquerda = Math.min(2, quantidade / 2);
		int vizinhosDireita = Math.min(2, quantidade - 1 - vizinhosEsquerda);

		int margemEsquerda = Math.max(16, vizinhosEsquerda * 26 + 8);
		int margemDireita = Math.max(16, vizinhosDireita * 26 + 8);

		int deslocamentoEntrada = entradaSeletor.getDeslocamentoDesenhado();
		int centro = Math.clamp(centroX + deslocamentoEntrada, margemEsquerda + 4,
				Game.CANVASWIDTH - margemDireita - 4) - deslocamentoEntrada;

		int topoLivre = Y_CENARIO + alturaCenario() + 8;
		int acima = cabecaY - 40;
		int abaixo = pesY + 8;
		int y = acima >= topoLivre ? acima : abaixo;
		y = Math.clamp(y, topoLivre, Game.CANVASHEIGHT - 36);

		Graphics desenho = g.create();

		try {
			desenho.drawImage(arteEquipamentos, centro - 16, y, null);

			for (int deslocamento = -vizinhosEsquerda; deslocamento <= vizinhosDireita; deslocamento++) {

				int posicao = Math.floorMod(atual + deslocamento, quantidade);

				ItemStack item = lateral.getItem(equipamentos.get(posicao));

				BufferedImage imagem = item.getIcone();

				int iconeCentroX = centro + deslocamento * 26;

				int imagemX = iconeCentroX - imagem.getWidth() / 2;
				int imagemY = y + (32 - imagem.getHeight()) / 2;

				desenho.drawImage(imagem, imagemX, imagemY, null);

			}
		} finally {
			desenho.dispose();
		}
	}

	// PROCURA PRIMEIRO UMA PRILHA DO MESMO TIPO COM ESPAÇO
	private int encontrarSlotDisponivel(TipoItem tipo) {
		int primeiroSlot = lateral == null && tipo.podeEquiparNaLateral() ? 0 : 1;

		for (int i = primeiroSlot; i < capacidade; i++) {

			ItemStack pilha = slots[i];

			if (pilha != null && pilha.getTipo() == tipo && pilha.getQuantidade() < tipo.getLimitePilha()) {
				return i;
			}
		}

		// SE NÃO EXISTIR UMA PILHA COMPATÍVEL, PROCURA UM SLOT VAZIO.
		for (int i = primeiroSlot; i < capacidade; i++) {

			if (slots[i] == null) {
				return i;
			}
		}

		// MENOS UM INDICE QUE NÃO EXISTE ESPACO
		return -1;
	}

	// CONSULTA O ESPAÇO SEM ALERAR O INVENTÁRIO
	public boolean podeAdicionar(TipoItem tipo) {
		return encontrarSlotDisponivel(tipo) != -1;
	}

	// ADICIONAR UMA UNIDADE E INFOMRA SE A OPERAÇÃO FUNCIONOU
	public boolean adicionar(TipoItem tipo) {
		return adicionarERetornarSlot(tipo) >= 0;
	}

	int adicionarERetornarSlot(TipoItem tipo) {
		int destino = encontrarSlotDisponivel(tipo);

		if (destino == -1) {
			return -1;
		}

		if (slots[destino] == null) {

			// CRIAR UMA NOVA PILHA
			slots[destino] = new ItemStack(tipo, 1);

		} else {

			// AUMENTA UMAPILHA EXISTENTE.
			ItemStack pilha = slots[destino];
			pilha.setQuantidade(pilha.getQuantidade() + 1);
		}

        coleta[destino]=System.nanoTime();
		return destino;
	}

	// NAVEGAÇÃO
	public void esquerda() {

		// SE ESTIVER NO PRIMERIO SLOT VAI PARA O ULTIMO
		if (indice == 0) {
			indice = capacidade - 1;
		} else {
			indice--;
		}
	}

	// NAVEGAR PARA BAIXO

	// NAVEGAÇÃO PARA DIREITA
	public void direita() {

		// SE ESTIVER NO ULTIMO SLOT, VOLTA PARA O PRIMEIRO
		if (indice == capacidade - 1) {
			indice = 0;
		} else {
			indice++;
		}
	}

	// RETIRA UMA UNIDADE E LIBERA O SLOT QUANDO A PILHA ACABA.
	public void removerUmaUnidade(int slot) {
		ItemStack pilha = getItem(slot);
		if (pilha == null)
			return;
		if (pilha.getQuantidade() == 1) {
			setItem(slot, null);
		} else {
			pilha.setQuantidade(pilha.getQuantidade() - 1);
		}
	}

	public int retirarDoSlot(int slot, TipoItem tipo, int limite) {
		if (slot < 0 || slot >= TOTAL_SLOTS || limite <= 0) return 0;
		ItemStack pilha = getItem(slot);
		if (pilha == null || pilha.getTipo() != tipo) return 0;
		int retirados = Math.min(limite, pilha.getQuantidade());
		if (retirados == pilha.getQuantidade()) setItem(slot, null);
		else pilha.setQuantidade(pilha.getQuantidade() - retirados);
		return retirados;
	}

	public void selecionar(int indice) {
		if (indice >= 0 && indice < capacidade) {
			this.indice = indice;
		}
	}

	// RETORNA O ITEM DE UM SLOT
	public ItemStack getItem(int indice) {
		if (indice == 0 && lateral != null)
			return lateral.getItem(equipamentoSelecionado);
		return slots[indice];
	}

	// RETONA O ITEM ATUALMENTE SELECIONADO
	public ItemStack getItemSelecionado() {

		return getItem(indice);
	}

	// METODO DE ACESSO GET AND SET
	public int getIndice() {

		return indice;
	}

	public void setIndice(int indice) {

		selecionar(Math.min(indice, capacidade-1));
	}

	static final int Y_CENARIO = 8;

	int larguraCenario() {
		return capacidade*32+2;
	}

	int alturaCenario() {
		return hotbar.getHeight();
	}

	int xCenario() {
		return (Game.CANVASWIDTH - larguraCenario()) / 2;
	}

	int indiceNoCenario(int x, int y) {
		int localX = x - xCenario();
		if (localX < 0 || localX >= capacidade * 32 || y < Y_CENARIO || y >= Y_CENARIO + alturaCenario()) return -1;
		return localX / 32;
	}

	public java.awt.Rectangle areaNoCenario() {
		return new java.awt.Rectangle(xCenario(), Y_CENARIO, larguraCenario(), alturaCenario());
	}

	public void render(Graphics g) {
		if (Game.inventoryMenuAtivo != null && Game.inventoryMenuAtivo.estaComBauAberto()) return;
		int x=xCenario(), y=Y_CENARIO;
        desenharBarra(g, x, y);
        Graphics dicas=g.create();
        try {
            if(capacidade>1) tecla(dicas,"Q",x-5,y+2);
            if(capacidade>1) tecla(dicas,"O",x+larguraCenario()+5,y+2);
            tecla(dicas,"U",x-5,y+alturaCenario()-9);
            tecla(dicas,"SPACE",x+16,y+alturaCenario()+1);
        } finally { dicas.dispose(); }
	}

	private void tecla(Graphics g,String texto,int centro,int y) {
        int largura=texto.equals("SPACE") ? (input.Dicas.xbox()?18:40) : 13;
        TeclasMenu.tecla(g,centro-largura/2,y-1,largura,13,texto);
    }

    // PRANCHAS DE VERIFICAÇÃO DOS ASSETS. O JOGO USA render() NA CAMADA
	// COMPARTILHADA.
	public void renderNaTela(Graphics g, int x, int y, int largura, int altura, double escalaCena) {
		int escala = Math.max(1, Math.min((int) Math.ceil(escalaCena),
				Math.min(largura / larguraCenario(), altura / (hotbar.getHeight() + 8))));
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		try {
			desenho.translate(x + (largura - larguraCenario() * escala) / 2,
					y + altura - (hotbar.getHeight() + 8) * escala);
			desenho.scale(escala, escala);
			desenho.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
					java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			desenharBarra(desenho, 0, 0);
		} finally {
			desenho.dispose();
		}
	}

	private void desenharBarra(Graphics g, int x, int y) {
		desenharBarra(g, x, y, -1);
	}

	void desenharBarra(Graphics g, int x, int y, int slotEmVoo) {

		// DESENHA O SPRITE DA HOTBAR
		int fim=x+capacidade*32;
        g.drawImage(hotbar,x,y,fim,y+34,0,0,capacidade*32,34,null);
        g.drawImage(hotbar,fim,y,fim+2,y+34,320,0,322,34,null);

		// DESENHA O ÍCONE E A QUANTIDADE DE CADA SLOT OCUPADO.
		for (int i = 0; i < capacidade; i++) {

			ItemStack pilha = getItem(i);

			if (pilha == null) {
				continue;
			}
			int quantidade = pilha.getQuantidade() - (i == slotEmVoo ? 1 : 0);
			if (quantidade <= 0) continue;

			int slotX = x + i * 32;

			// PRESERVA TODOS OS ÍCONES NO TAMANHO ORIGINAL, INCLUSIVE BARROTES.
			BufferedImage imagem = pilha.tochaApagada() ? graficos.ArteTocha.ICONE_APAGADO : pilha.getIcone();
			int imagemX = slotX + (32 - imagem.getWidth()) / 2;
			boolean lingote = graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) != null;
			int imagemY = y + (lingote ? Math.max(0, 26 - imagem.getHeight()) : 2 + (24 - imagem.getHeight()) / 2);
			double t=(System.nanoTime()-coleta[i])/240_000_000.0;
            if(coleta[i]!=0 && t>=0 && t<1){
                double escala=1+0.32*Math.sin(2*Math.PI*t)*(1-t);
                int w=(int)Math.round(imagem.getWidth()*escala), h=(int)Math.round(imagem.getHeight()*escala);
                g.drawImage(imagem,slotX+(32-w)/2,imagemY+(imagem.getHeight()-h)/2-(int)(6*Math.sin(Math.PI*t)),w,h,null);
            } else g.drawImage(imagem, imagemX, imagemY, null);

            if (pilha.getMetaEstudo() > 0)
				Experiencia.desenharProgressoLivro(g, pilha, imagemX, imagemY + imagem.getHeight() + 1, imagem.getWidth());
			else if (!pilha.getTipo().ehEquipamentoForjavel())
				graficos.NumerosPixel.desenharQuantidade(g, quantidade, slotX + 29, y + 30);
		}

		// CALCULA A POSIÇÃO DO SELETOR NO SLOT ATUAL
		int seletorX = x + indice * 32;

		// DESENHA UMA BORDA AMARELA NO ITEM SELECIONADO
		g.setColor(Color.YELLOW);
		graficos.SeletorAnimado.desenhar(g, new java.awt.Rectangle(seletorX, y + 2, 33, 31));

	}

	// METODO GET AND SET
	public boolean aceita(int indice, ItemStack item) {
		return indice >= 0 && indice < TOTAL_SLOTS && (item==null || indice<capacidade)
				&& (indice != 0 || item == null || item.getTipo().podeEquiparNaLateral());
	}

	public void setItem(int indice, ItemStack item) {
		if (!aceita(indice, item)) {
			throw new IllegalArgumentException(
					"Slot inválido ou item não permitido: o slot 0 aceita apenas armas e ferramentas.");
		}
		if (indice == 0 && lateral != null)
			lateral.setItem(equipamentoSelecionado, item);
		else
			slots[indice] = item;

	}
}
