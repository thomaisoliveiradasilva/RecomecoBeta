package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import audios.Audio;
import construcao.Alcapao;
import construcao.Escada;
import construcao.MesaEstudos;
import construcao.PortaInterior;
import graficos.Spritsheet;
import items.TipoItem;
import main.Game;

public final class MenuConstrucao {

	static final boolean CONSTRUCAO_UNIFICADA = true;

	private static final int LARGURA = 560;
	private static final int ALTURA = 336;
	private static final int PASSO = 27;
	private static final int TOCHA_ARTESANAL = 0;
	private static final int ESCADA_ARTESANAL = 1;
	private static final Color TINTA = new Color(255, 242, 208);
	private static final int DETALHES_X = 398;


	private static final Font FONTE_TITULO = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	static final long VOO_COMETA_MS = 100;
	static final long BRILHO_CHEGADA_MS = 60;


	private final InventoryMenu inventario;
	private static final int LINHAS_RECEITAS = 5;
	private static final int SLOTS_POR_PAGINA = LINHAS_RECEITAS * ConstructionGrid.COLUNAS;
	private static final int PAGINAS_RECEITAS = 2;
	private final ConstructionGrid receitas = new ConstructionGrid(PAGINAS_RECEITAS * SLOTS_POR_PAGINA);
	private final BufferedImage imagem =
			Spritsheet.inventario().getSprite(560, 0, LARGURA, ALTURA);
	private final Font fonte = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
	private final int x = (Game.CANVASWIDTH - LARGURA) / 2;
	private final int y = (Game.CANVASHEIGHT - ALTURA) / 2;
	private enum Foco { MOCHILA, HOTBAR, RECEITAS, PAGINAS }
	private Foco foco = Foco.MOCHILA;
	private int receita;
	private int paginaReceitas;
    private Missao livroEmAbertura;
    private int slotEmAbertura=-1;
    private int tempoAbertura;
    private static final int TICKS_VIBRACAO=40;

    private int encontrarProjeto(Missao livro){
        for(int i=0;i<PAGINAS_RECEITAS*SLOTS_POR_PAGINA;i++)
            if(receitas.getIcone(i)!=null && receitas.getIdConstrutor(i)==livro.projetoPrincipal())return i;
        throw new IllegalArgumentException("Projeto sem receita: "+livro);
    }

    BufferedImage iconeProjeto(Missao livro){ return receitas.getIcone(encontrarProjeto(livro)); }

    synchronized void mostrarProjeto(Missao livro){
        reiniciar();
        livroEmAbertura=livro;
        tempoAbertura=-36;
        foco=Foco.RECEITAS;
        receita=slotEmAbertura=encontrarProjeto(livro);
        paginaReceitas=receita/SLOTS_POR_PAGINA;
    }

    synchronized Missao atualizarAbertura(){
        if(livroEmAbertura==null)return null;
        if(++tempoAbertura==TICKS_VIBRACAO){
            if(inventario.getInventory().arquivarProjeto(livroEmAbertura)){
                aviso="Projeto desbloqueado!";
                Audio.tocarConcluirEstudo();
            }
        }
        if(tempoAbertura>=TICKS_VIBRACAO+38){
            Missao pronto=livroEmAbertura;
            livroEmAbertura=null;
            slotEmAbertura=-1;
            return pronto;
        }
        return null;
    }
	private int setaPagina = 1;
	private int indiceHotbar;
	private String aviso = "";
	private record CometaFabricacao(int receita, Inventory.DestinoFabricacao destino, long inicio) {}
	private volatile CometaFabricacao cometaFabricacao;
	private CometaFabricacao cometaComSom;
	private final java.util.ArrayDeque<Integer> fabricacoesPendentes = new java.util.ArrayDeque<>();
	private int teclaFabricacaoPressionada;
	private boolean mouseFabricacaoPressionado;
	private boolean repeticaoSemMaterial;

	public MenuConstrucao(InventoryMenu inventario) {
		this.inventario = inventario;
		receitas.carregarConstrucaoManual();
	}

	public synchronized void reiniciar() {
		foco = Foco.MOCHILA;
		receita = TOCHA_ARTESANAL;
		paginaReceitas = 0;
		indiceHotbar = inventario.getHotbar().getIndice();
		aviso = "";
		cometaFabricacao = null;
		cometaComSom = null;
		fabricacoesPendentes.clear();
		soltarBotoesFabricacao();
	}

	record Posicao(Foco foco, int receita, int pagina, int hotbar, int seta) {}

	Posicao posicao() { return new Posicao(foco, receita, paginaReceitas, indiceHotbar, setaPagina); }

	void restaurarPosicao(Posicao posicao) {
		foco = posicao.foco();
		receita = posicao.receita();
		paginaReceitas = posicao.pagina();
		indiceHotbar = posicao.hotbar();
		setaPagina = posicao.seta();
	}

	private Rectangle slotReceita(int indice) {
		return new Rectangle(x + 204 + (indice % ConstructionGrid.COLUNAS) * PASSO,
				y + 40 + linhaDaReceita(indice) * PASSO, 26, 26);
	}

	private static int linhaDaReceita(int indice) {
		return indice % SLOTS_POR_PAGINA / ConstructionGrid.COLUNAS;
	}

	private int inicioDaPagina() { return paginaReceitas * SLOTS_POR_PAGINA; }

	synchronized boolean mudarPagina(int direcao) {
		int destino = paginaReceitas + direcao;
		if (destino < 0 || destino >= PAGINAS_RECEITAS || inventario.temItemNoCursor()) return false;
		int inicio = destino * SLOTS_POR_PAGINA;
		for (int i = inicio; i < inicio + SLOTS_POR_PAGINA; i++) {
			if (receitas.getIcone(i) == null) continue;
			paginaReceitas = destino;
			receita = i;
			foco = Foco.RECEITAS;
			soltarBotoesFabricacao();
			aviso = "";
			Audio.tocarDirecional();
			return true;
		}
		return false;
	}

	private Rectangle areaSetaPagina(int direcao) {
		return new Rectangle(x + (direcao < 0 ? 200 : 322), y + 205, 24, 17);
	}

	private void acionarSetaPagina() {
		if (mudarPagina(setaPagina)) {
			if (paginaReceitas == 0) setaPagina = 1;
			if (paginaReceitas == PAGINAS_RECEITAS - 1) setaPagina = -1;
		}
		foco = Foco.PAGINAS;
	}

	private void confirmar() {
		if (foco == Foco.PAGINAS) {
			acionarSetaPagina();
			return;
		}
		if (foco == Foco.MOCHILA) {
			aviso = "";
			inventario.confirmarSlotMochila(mochila().getIndice());
			return;
		}
		if (foco == Foco.HOTBAR) {
			aviso = "";
			inventario.confirmarSlotHotbar(indiceHotbar);
			return;
		}
		if (!liberada(receita)) {
			aviso = "Complete o pedido e leia o projeto em Ler e Estudar.";
			return;
		}
		if (produtoFabricado(receita) != null) {
			repeticaoSemMaterial = false;
			if (cometaFabricacao != null) fabricacoesPendentes.addLast(receita);
			else iniciarFabricacao(receita);
			return;
		}

		int id = receitas.getIdConstrutor(receita);
		if (inventario.iniciarProjetoManual(id)) {
			Audio.tocarConfirmar();
			return;
		}
		var cena = Game.sceneManager == null ? null : Game.sceneManager.getCurrentScene();
		if (cena != null && cena.bloqueadaEmInterior(id)) {
			aviso = "Construa em área aberta.";
		} else {
			aviso = id == plataformaTiles.ProjetoJangada.RECEITA_CONSTRUTOR ? "Coloque o projeto na água de um rio."
					: exigeInterior(id) && cena != null && !cena.ambienteFechado()
					? "Este projeto exige um local fechado." : "Não é possível construir aqui agora.";
		}
	}

	private static boolean exigeInterior(int id) {
		return id == MesaEstudos.RECEITA_CONSTRUTOR || id == PortaInterior.RECEITA_CONSTRUTOR
				|| id == Alcapao.RECEITA_CONSTRUTOR;
	}

	public synchronized boolean fabricarTocha() {
		return fabricarInstantaneo(TOCHA_ARTESANAL, TipoItem.TOCHA);
	}

	private boolean liberada(int indice) {
		var jornada = inventario.getInventory().jornada();
		var produto = produtoFabricado(indice);
		return produto == null ? jornada.liberou(receitas.getIdConstrutor(indice)) : jornada.liberou(produto);
	}

	private static TipoItem produtoFabricado(int receita) {
		return switch (receita) {
			case TOCHA_ARTESANAL -> TipoItem.TOCHA;
			case ESCADA_ARTESANAL -> TipoItem.ESCADA;
			case ConstructionGrid.SLOT_MOTOR_SERRA -> TipoItem.MOTOR_SERRA;
			case ConstructionGrid.SLOT_ENGRENAGEM -> TipoItem.ENGRENAGEM_PRINCIPAL;
			case ConstructionGrid.SLOT_CORREIA -> TipoItem.CORREIA_DE_COMANDO;
			case ConstructionGrid.SLOT_FILTRO -> TipoItem.FILTRO_DE_OLEO;
			case ConstructionGrid.SLOT_AMOLADOR -> TipoItem.AMOLADOR;
			case ConstructionGrid.SLOT_MOTOR_REFORCADO -> TipoItem.MOTOR_SERRA_REFORCADO;
			case ConstructionGrid.SLOT_MOTOR_INDUSTRIAL -> TipoItem.MOTOR_SERRA_INDUSTRIAL;
			case ConstructionGrid.SLOT_LAMPIAO -> TipoItem.LAMPIAO;
			case ConstructionGrid.SLOT_BALDE_MADEIRA -> TipoItem.BALDE_MADEIRA;
			case ConstructionGrid.SLOT_BALDE_METAL -> TipoItem.BALDE_METAL;
			default -> null;
		};
	}

	private void iniciarFabricacao(int indiceReceita) {
		if (fabricarInstantaneo(indiceReceita, produtoFabricado(indiceReceita))) return;
		repeticaoSemMaterial = true;
		aviso = switch (indiceReceita) {
			case ESCADA_ARTESANAL -> "Precisa de " + Escada.MATERIAL_NECESSARIO + " gravetos.";
			case ConstructionGrid.SLOT_MOTOR_SERRA -> "Precisa de ferro reforçado, cobre e espaço.";
			case ConstructionGrid.SLOT_ENGRENAGEM -> "Precisa de 2 lingotes de ferro reforçado e espaço.";
			case ConstructionGrid.SLOT_CORREIA -> "Precisa de 2 bambus, 1 serragem e espaço.";
			case ConstructionGrid.SLOT_FILTRO -> "Precisa de 1 lingote de cobre, 1 carvão e espaço.";
			case ConstructionGrid.SLOT_AMOLADOR -> "Precisa de ferro reforçado, 10 gravetos e 10 pedras.";
			case ConstructionGrid.SLOT_MOTOR_REFORCADO -> "Precisa de 2 lingotes de aço, 2 de cobre e espaço.";
			case ConstructionGrid.SLOT_MOTOR_INDUSTRIAL -> "Precisa de 4 aços reforçados, 3 cobres e espaço.";
			case ConstructionGrid.SLOT_LAMPIAO -> "Precisa de 4 gravetos, 2 minérios de cobre e espaço.";
			case ConstructionGrid.SLOT_BALDE_MADEIRA -> "Precisa de " + ConstructionGrid.BARROTES_POR_BALDE
					+ " barrotes pequenos e espaço no inventário.";
			case ConstructionGrid.SLOT_BALDE_METAL -> "Precisa de " + ConstructionGrid.FERRO_POR_BALDE
					+ " lingotes de ferro reforçado e espaço no inventário.";
			default -> "Precisa de 1 carvão, 1 tronco cortado e espaço no inventário.";
		};
	}

	synchronized void atualizarFabricacao(long agora) {
		CometaFabricacao cometa = cometaFabricacao;
		if (cometa == null) return;
		long ms = (agora - cometa.inicio()) / 1_000_000;
		if (ms >= VOO_COMETA_MS) tocarChegada(cometa);
		if (ms < VOO_COMETA_MS + BRILHO_CHEGADA_MS) return;

		cometaFabricacao = null;
		while (cometaFabricacao == null && !fabricacoesPendentes.isEmpty()) {
			iniciarFabricacao(fabricacoesPendentes.removeFirst());
		}
		if (cometaFabricacao == null && !repeticaoSemMaterial && foco == Foco.RECEITAS && produtoFabricado(receita) != null
				&& (teclaFabricacaoPressionada != 0 || mouseFabricacaoPressionado)) {
			iniciarFabricacao(receita);
		}
	}

	synchronized void soltarTeclaFabricacao(int tecla) {
		if (teclaFabricacaoPressionada == tecla) teclaFabricacaoPressionada = 0;
	}

	synchronized void soltarMouseFabricacao() {
		mouseFabricacaoPressionado = false;
	}

	synchronized void soltarBotoesFabricacao() {
		teclaFabricacaoPressionada = 0;
		mouseFabricacaoPressionado = false;
	}

	private boolean fabricarInstantaneo(int indiceReceita, TipoItem produto) {
		var destino = inventario.getInventory().fabricar(produto, receitas.getMateriais(indiceReceita));
		if (destino == null) return false;

		cometaFabricacao = new CometaFabricacao(indiceReceita, destino, System.nanoTime());
		aviso = receitas.getReceita(indiceReceita) + (destino.area() == InventoryArea.HOTBAR
				? " criada e guardada na hotbar." : " criada e guardada na mochila.");
		Audio.tocarConfirmar();
		return true;
	}

	// Retorna true quando o jogador pede para fechar o menu.
	public synchronized boolean receberTecla(int tecla) {
        if(livroEmAbertura!=null && tempoAbertura<TICKS_VIBRACAO)return false;
		switch (tecla) {
		case KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE -> { return true; }
		case KeyEvent.VK_K -> {
			soltarBotoesFabricacao();
			if (inventario.temItemNoCursor()) {
				inventario.devolverItemNaMao();
				return false;
			}
			Audio.tocarDirecional();
			return true;
		}
		case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
			if (foco == Foco.RECEITAS && produtoFabricado(receita) != null) {
				if (teclaFabricacaoPressionada == tecla) return false;
				teclaFabricacaoPressionada = tecla;
			}
			confirmar();
		}
		case KeyEvent.VK_W, KeyEvent.VK_UP -> {
			boolean topo = foco == Foco.MOCHILA && mochila().getLinha() == 0
					|| foco == Foco.RECEITAS
					&& encontrarReceitaNaColuna(receita % ConstructionGrid.COLUNAS, linhaDaReceita(receita) - 1, -1) < 0;
			if (topo) {
				soltarBotoesFabricacao();
				double centro = foco == Foco.RECEITAS ? slotReceita(receita).getCenterX()
						: slotMochila(mochila().getIndice()).getCenterX();
				indiceHotbar = hotbarAlinhada(centro);
				foco = Foco.HOTBAR;
				Audio.tocarDirecional();
				return false;
			}
			mover(0, -1);
		}
		case KeyEvent.VK_PAGE_UP -> mudarPagina(-1);
		case KeyEvent.VK_PAGE_DOWN -> mudarPagina(1);
		case KeyEvent.VK_S, KeyEvent.VK_DOWN -> mover(0, 1);
		case KeyEvent.VK_A, KeyEvent.VK_LEFT -> mover(-1, 0);
		case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> mover(1, 0);
		default -> { }
		}
		return false;
	}

	private void mover(int dx, int dy) {
		soltarBotoesFabricacao();
		if (foco == Foco.PAGINAS) {
			if (dy < 0) foco = Foco.RECEITAS;
			else if (dy > 0) {
				indiceHotbar = hotbarAlinhada(areaSetaPagina(setaPagina).getCenterX());
				foco = Foco.HOTBAR;
			} else setaPagina = dx;
			aviso = "";
			Audio.tocarDirecional();
			return;
		}
		if (foco == Foco.HOTBAR) {
			if (dx != 0) {
				indiceHotbar = Math.floorMod(indiceHotbar + dx, inventario.getHotbar().capacidade());
			} else if (dy < 0) {
				int destino = inventario.temItemNoCursor() ? -1 : receitaAcimaDaHotbar();
				if (destino >= 0) {
					receita = destino;
					foco = Foco.RECEITAS;
				} else {
					mochila().setColuna(Math.min(indiceHotbar, BackpackGrid.COLUNAS - 1));
					mochila().setLinha(BackpackGrid.LINHAS - 1);
					foco = Foco.MOCHILA;
				}
			} else {
				return;
			}
			aviso = "";
			Audio.tocarDirecional();
			return;
		}
		if (foco == Foco.MOCHILA) {
			BackpackGrid mochila = mochila();
			int coluna = mochila.getColuna() + dx;
			int linha = mochila.getLinha() + dy;
			if (linha == BackpackGrid.LINHAS) {
				indiceHotbar = Math.min(mochila.getColuna(), inventario.getHotbar().capacidade()-1);
				foco = Foco.HOTBAR;
			} else if (coluna == BackpackGrid.COLUNAS && !inventario.temItemNoCursor()) {
				int destino = encontrarReceitaNaColuna(0, Math.min(mochila.getLinha(), LINHAS_RECEITAS - 1), -1);
				if (destino >= 0) receita = destino;
				foco = Foco.RECEITAS;
			} else if (coluna >= 0 && coluna < BackpackGrid.COLUNAS && linha >= 0 && linha < BackpackGrid.LINHAS) {
				mochila.setColuna(coluna);
				mochila.setLinha(linha);
			} else {
				return;
			}
			aviso = "";
			Audio.tocarDirecional();
			return;
		}
		int coluna = receita % ConstructionGrid.COLUNAS + dx;
		if (coluna < 0) {
			mochila().setColuna(BackpackGrid.COLUNAS - 1);
			mochila().setLinha(linhaDaReceita(receita));
			foco = Foco.MOCHILA;
		} else if (dy != 0) {
			int linha = linhaDaReceita(receita) + dy;
			int destino = encontrarReceitaNaColuna(coluna, linha, dy);
			if (destino >= 0) {
				receita = destino;
			} else if (dy > 0) {
				if (inventario.temItemNoCursor()) {
					indiceHotbar = hotbarAlinhadaComReceita(receita);
					foco = Foco.HOTBAR;
				} else {
					setaPagina = paginaReceitas + 1 < PAGINAS_RECEITAS ? 1 : -1;
					foco = Foco.PAGINAS;
				}
			} else {
				return;
			}
		} else {
			if (coluna >= ConstructionGrid.COLUNAS) return;
			int destino = inicioDaPagina() + linhaDaReceita(receita) * ConstructionGrid.COLUNAS + coluna;
			if (receitas.getIcone(destino) == null) return;
			receita = destino;
		}
		aviso = "";
		Audio.tocarDirecional();
	}

	private int encontrarReceitaNaColuna(int coluna, int linha, int direcao) {
		for (; linha >= 0 && linha < LINHAS_RECEITAS; linha += direcao) {
			int destino = inicioDaPagina() + linha * ConstructionGrid.COLUNAS + coluna;
			if (receitas.getIcone(destino) != null) return destino;
		}
		return -1;
	}

	private int hotbarAlinhadaComReceita(int indiceReceita) {
		return hotbarAlinhada(slotReceita(indiceReceita).getCenterX());
	}

	private int hotbarAlinhada(double centro) {
		int melhorSlot = 0;
		double menorDistancia = Double.POSITIVE_INFINITY;
		for (int i = 0; i < inventario.getHotbar().capacidade(); i++) {
			double distancia = Math.abs(slotHotbar(i).getCenterX() - centro);
			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				melhorSlot = i;
			}
		}
		return melhorSlot;
	}

	private int receitaAcimaDaHotbar() {
		Rectangle origem = slotHotbar(indiceHotbar);
		int melhorReceita = -1;
		double menorDistancia = Double.POSITIVE_INFINITY;
		for (int coluna = 0; coluna < ConstructionGrid.COLUNAS; coluna++) {
			int destino = encontrarReceitaNaColuna(coluna, LINHAS_RECEITAS - 1, -1);
			if (destino < 0) continue;
			Rectangle slot = slotReceita(destino);
			if (slot.x >= origem.getMaxX() || slot.getMaxX() <= origem.x) continue;
			if (destino == receita && hotbarAlinhadaComReceita(destino) == indiceHotbar) return destino;
			double distancia = Math.abs(slot.getCenterX() - origem.getCenterX());
			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				melhorReceita = destino;
			}
		}
		return melhorReceita;
	}

	public synchronized void clicar(int mouseX, int mouseY) {
        if(livroEmAbertura!=null && tempoAbertura<TICKS_VIBRACAO)return;
		if (!inventario.temItemNoCursor()) {
			int direcao = areaSetaPagina(-1).contains(mouseX, mouseY) ? -1
					: areaSetaPagina(1).contains(mouseX, mouseY) ? 1 : 0;
			if (direcao != 0) {
				setaPagina = direcao;
				acionarSetaPagina();
				return;
			}
		}
		for (int i = 0; i < inventario.getHotbar().capacidade(); i++) {
			if (slotHotbar(i).contains(mouseX, mouseY)) {
				indiceHotbar = i;
				foco = Foco.HOTBAR;
				confirmar();
				return;
			}
		}
		for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
			if (slotMochila(i).contains(mouseX, mouseY)) {
				mochila().setColuna(i % BackpackGrid.COLUNAS);
				mochila().setLinha(i / BackpackGrid.COLUNAS);
				foco = Foco.MOCHILA;
				confirmar();
				return;
			}
		}
		if (inventario.temItemNoCursor()) return;
		for (int i = inicioDaPagina(); i < inicioDaPagina() + SLOTS_POR_PAGINA; i++) {
			if (receitas.getIcone(i) != null && slotReceita(i).contains(mouseX, mouseY)) {
				receita = i;
				foco = Foco.RECEITAS;
				mouseFabricacaoPressionado = produtoFabricado(i) != null;
				confirmar();
				return;
			}
		}
	}

	private BackpackGrid mochila() {
		return inventario.getInventory().getCursor().getMochila();
	}

	private void renderMochila(Graphics g, CometaFabricacao cometa, long tempoCometa) {
		BackpackGrid mochila = mochila();

		for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
			desenharSlotComProduto(g, mochila.getItem(i), slotMochila(i), InventoryArea.MOCHILA, i, cometa, tempoCometa);
		}
	}

	private void desenharTitulo(java.awt.Graphics2D g) {
		g.setFont(FONTE_TITULO);
		g.setColor(TINTA);
		g.drawString("Construção", x + DETALHES_X, y + 32);
	}

	private Rectangle slotMochila(int indice) {
		Rectangle area = InventoryMenu.slotMochilaInventario(indice);
		area.translate(x, y);
		return area;
	}
	private static int saltoDeMola(long ms) {
		double t = (ms - VOO_COMETA_MS) / (double) BRILHO_CHEGADA_MS;
		if (t < 0 || t >= 1) return 0;
		return (int) Math.round(9 * Math.abs(Math.sin(3 * Math.PI * t)) * (1 - t) * (1 - t));
	}

	private void renderCometaFabricacao(Graphics g, CometaFabricacao cometa, long ms) {
		if (cometa == null || ms >= VOO_COMETA_MS + BRILHO_CHEGADA_MS) return;

		var slot = cometa.destino();
		Rectangle destino = slot.area() == InventoryArea.HOTBAR ? slotHotbar(slot.indice()) : slotMochila(slot.indice());
		if (ms >= VOO_COMETA_MS) tocarChegada(cometa);
		if (cometa.receita() / SLOTS_POR_PAGINA == paginaReceitas)
			desenharCometa(g, slotReceita(cometa.receita()), destino, ms, null, new Color(0xffb237));
	}

	static void desenharCometa(Graphics g, Rectangle origem, Rectangle destino, long ms, BufferedImage item, Color brilho) {
		if (ms >= VOO_COMETA_MS + BRILHO_CHEGADA_MS) return;
		if (ms >= VOO_COMETA_MS) {
			double restante = 1 - (ms - VOO_COMETA_MS) / (double) BRILHO_CHEGADA_MS;
			g.setColor(comOpacidade(brilho, (int) (115 * restante)));
			g.fillRect(destino.x, destino.y, destino.width, destino.height);
			g.setColor(comOpacidade(brilho.brighter(), (int) (255 * restante)));
			g.drawRect(destino.x, destino.y, destino.width - 1, destino.height - 1);

			// A bola quica para o lado enquanto o item aparece no centro.
			double quique = (ms - VOO_COMETA_MS) / (BRILHO_CHEGADA_MS * 0.4);
			if (quique < 1) {
				int px = (int) Math.round(destino.getCenterX() + 10 * quique);
				int py = (int) destino.getCenterY() - saltoDeMola(ms);
				g.setColor(comOpacidade(brilho.brighter(), (int) (235 * (1 - quique))));
				g.fillOval(px - 3, py - 3, 7, 7);
			}
			return;
		}

		for (int rastro = 7; rastro >= 0; rastro--) {
			double t = (ms - rastro * (VOO_COMETA_MS / 35.0)) / VOO_COMETA_MS;
			if (t < 0) continue;
			double avance = t * t * (3 - 2 * t);
			int px = (int) Math.round(origem.getCenterX() * (1 - avance) + destino.getCenterX() * avance);
			int py = (int) Math.round(origem.getCenterY() * (1 - avance) + destino.getCenterY() * avance
					- 30 * Math.sin(Math.PI * avance));
			int raio = rastro == 0 ? 5 : 3;
			g.setColor(comOpacidade(brilho, 140 - rastro * 15));
			g.fillOval(px - raio, py - raio, raio * 2 + 1, raio * 2 + 1);
			if (rastro == 0) {
				g.setColor(brilho.brighter());
				g.fillOval(px - 3, py - 3, 7, 7);
				g.setColor(Color.WHITE);
				g.fillOval(px - 2, py - 2, 3, 3);
				if (item != null) MenuMissoes.desenharImagem(g, item, px - 10, py - 10, 20, 20);
			}
		}
	}

	private static Color comOpacidade(Color cor, int alpha) {
		return new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), alpha);
	}

	private synchronized void tocarChegada(CometaFabricacao cometa) {
		if (cometaFabricacao != cometa || cometaComSom == cometa) return;
		cometaComSom = cometa;
		Audio.tocarConcluirFabricacao();
	}

	private Rectangle slotHotbar(int indice) {
		Rectangle area = InventoryMenu.slotHotbarInventario(indice);
		area.translate(x, y);
		return area;
	}

	private void renderHotbar(Graphics g, CometaFabricacao cometa, long tempoCometa) {
		Hotbar hotbar = inventario.getHotbar();
		for (int i = 0; i < inventario.getHotbar().capacidade(); i++) {
			desenharSlotComProduto(g, hotbar.getItem(i), slotHotbar(i), InventoryArea.HOTBAR, i, cometa, tempoCometa);
		}
	}

	private void desenharSlotComProduto(Graphics g, ItemStack pilha, Rectangle slot, InventoryArea area,
			int indice, CometaFabricacao cometa, long tempoCometa) {
		if (pilha == null) return;
		int quantidade = pilha.getQuantidade();
		int salto = 0;
		if (cometa != null && cometa.destino().area() == area && cometa.destino().indice() == indice) {
			if (tempoCometa < VOO_COMETA_MS) quantidade--;
			else salto = saltoDeMola(tempoCometa);
		}
		if (area == InventoryArea.MOCHILA) {
			InventoryMenu.desenharItemMochila(g, pilha, slot.x, slot.y, quantidade, salto);
		} else {
			inventario.desenharItemHotbar(g, pilha, slot.x, slot.y, quantidade, salto);
		}
	}

	private void renderDetalhes(Graphics g) {
		g.setColor(TINTA);
		if (foco != Foco.RECEITAS) {
			g.drawString("→ na borda da mochila: receitas", x + DETALHES_X, y + 56);
			return;
		}
		g.drawString(receitas.getReceita(receita), x + DETALHES_X, y + 80);
		BufferedImage previa = receitas.getPrevia(receita);
		double escala = Math.min(3, Math.min(120.0 / previa.getWidth(), 96.0 / previa.getHeight()));
		int largura = Math.max(1, (int) Math.round(previa.getWidth() * escala));
		int altura = Math.max(1, (int) Math.round(previa.getHeight() * escala));
		g.drawImage(previa, x + DETALHES_X + (128 - largura) / 2, y + 83 + (96 - altura) / 2, largura, altura, null);

		int py = y + 179;
		for (ItemStack material : receitas.getMateriais(receita)) {
			BufferedImage icone = material.getTipo().getSprite();
			g.drawImage(icone, x + DETALHES_X, py, 14, 14, null);
			g.drawString(custoMaterial(material) + " × " + material.getNome(), x + DETALHES_X + 19, py + 11);
			py += 19;
		}
		if (receitas.getIdConstrutor(receita) == Alcapao.RECEITA_CONSTRUTOR) {
			g.drawImage(TipoItem.ESCADA.getSprite(), x + DETALHES_X, py, 16, 16, null);
			g.drawString(Alcapao.ESCADAS_NECESSARIAS + " × Escada pronta", x + DETALHES_X + 19, py + 11);
			py += 19;
		}
		if (exigeInterior(receitas.getIdConstrutor(receita))) {
			g.drawString("Exige um local fechado.", x + DETALHES_X, py + 10);
		}
	}

	private int custoMaterial(ItemStack material) {
		int base = material.getQuantidade();
		int id = receitas.getIdConstrutor(receita);
		return produtoFabricado(receita) != null
				|| id == construcao.Galpao.RECEITA_CONSTRUTOR
				|| id == plataformaTiles.CoberturaMaquinas.RECEITA_CONSTRUTOR
				|| id == plataformaTiles.BombaDagua.RECEITA_CONSTRUTOR
				|| id == plataformaTiles.ForjaRustica.RECEITA_CONSTRUTOR
				|| id == construcao.Longarina.RECEITA_CONSTRUTOR ? base
				: inventario.getInventory().getExperiencia().custoProjeto(material.getTipo(), base);
	}

	private record DescricaoSelecao(String nome, String detalhes) {}

	private DescricaoSelecao descricaoDoSeletor() {
		return switch (foco) {
			case MOCHILA -> descricaoDoItem(mochila().getItem(mochila().getIndice()),
					"Direita na borda: receitas | Baixo: hotbar");
			case HOTBAR -> descricaoDoItem(inventario.getHotbar().getItem(indiceHotbar),
					"Cima: receitas ou mochila | J / A: colocar | K / B: voltar");

			case PAGINAS -> new DescricaoSelecao(
					setaPagina < 0 ? "Página anterior" : "Próxima página", "J ou clique para trocar de página.");
			case RECEITAS -> {
				if (receita==slotEmAbertura && tempoAbertura<TICKS_VIBRACAO)
                    yield new DescricaoSelecao(receitas.getReceita(receita), "Livro lido! Abrindo o cadeado...");
                if (!liberada(receita)) yield new DescricaoSelecao(receitas.getReceita(receita), "Complete o pedido e leia o projeto em Ler e Estudar.");
				var materiais = new java.util.StringJoiner(", ");
				for (ItemStack material : receitas.getMateriais(receita))
					materiais.add(custoMaterial(material) + " × " + material.getNome());
				if (receitas.getIdConstrutor(receita) == Alcapao.RECEITA_CONSTRUTOR)
					materiais.add(Alcapao.ESCADAS_NECESSARIAS + " × escada pronta");
				String detalhe = "Materiais: " + materiais + ".";
				if (exigeInterior(receitas.getIdConstrutor(receita))) detalhe += " Exige um local fechado.";
				if (world.Scene.receitaExigeAreaAberta(receitas.getIdConstrutor(receita)))
					detalhe += switch (receitas.getIdConstrutor(receita)) {
						case construcao.Galpao.RECEITA_CONSTRUTOR, plataformaTiles.BombaDagua.RECEITA_CONSTRUTOR -> " Construa em área aberta.";
						default -> " Construa ao ar livre ou no galpão.";
					};
				if (receitas.getIdConstrutor(receita) == construcao.Galpao.RECEITA_CONSTRUTOR)
					detalhe += " Dê " + construcao.Galpao.GOLPES + " marteladas. Use J na porta para levar cargas e carroças.";
				if (receitas.getIdConstrutor(receita) == plataformaTiles.CoberturaMaquinas.RECEITA_CONSTRUTOR)
					detalhe += " Encoste as peças no projeto e dê 10 marteladas.";
				if (receitas.getIdConstrutor(receita) == plataformaTiles.BombaDagua.RECEITA_CONSTRUTOR)
					detalhe += " Deixe um balde sob o bocal e aperte J várias vezes na alavanca.";
				if (receitas.getIdConstrutor(receita) == plataformaTiles.ForjaRustica.RECEITA_CONSTRUTOR)
					detalhe += " Finalize com " + plataformaTiles.ForjaRustica.MARTELADAS + " marteladas e use J sob a cobertura.";
				yield new DescricaoSelecao(receitas.getReceita(receita), detalhe);
			}
		};
	}

	private static DescricaoSelecao descricaoDoItem(ItemStack pilha, String ajudaSlotVazio) {
		if (pilha == null) return new DescricaoSelecao("Slot vazio", ajudaSlotVazio);
		return new DescricaoSelecao(pilha.getNome(), InventoryMenu.descricaoConhecida(pilha.getTipo()));
	}

	private void renderDescricao(Graphics g) {
		DescricaoSelecao descricao = descricaoDoSeletor();
		Graphics texto = g.create(x + 20, y + 289, 350, 39);
		try {
			texto.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
			texto.setFont(InventoryMenu.FONTE_TITULO);
			texto.drawString(descricao.nome(), 0, 11);
			texto.setFont(InventoryMenu.FONTE_DETALHES_ITEM);
			var medidas = texto.getFontMetrics();
			int linhaY = 23;
			int fim = aviso.isEmpty() ? 35 : 23;
			var linha = new StringBuilder();
			for (String palavra : input.Dicas.texto(descricao.detalhes()).split("\\s+")) {
				if (!linha.isEmpty() && medidas.stringWidth(linha + " " + palavra) > 350) {
					texto.drawString(linha.toString(), 0, linhaY);
					linhaY += InventoryMenu.ESPACAMENTO_DETALHES_ITEM;
					linha.setLength(0);
					if (linhaY > fim) break;
				}
				if (!linha.isEmpty()) linha.append(' ');
				linha.append(palavra);
			}
			if (linhaY <= fim) texto.drawString(linha.toString(), 0, linhaY);
			if (!aviso.isEmpty()) texto.drawString(aviso, 0, 35);
		} finally {
			texto.dispose();
		}
	}

	public void render(Graphics g, boolean focado) {
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		try {
			desenho.drawImage(imagem, x, y, null);
			desenharTitulo(desenho);
			desenho.setFont(fonte);
			CometaFabricacao cometa = cometaFabricacao;
			long tempoCometa = cometa == null ? 0 : (System.nanoTime() - cometa.inicio()) / 1_000_000;
			renderHotbar(desenho, cometa, tempoCometa);
			renderMochila(desenho, cometa, tempoCometa);

			for (int i = inicioDaPagina(); i < inicioDaPagina() + SLOTS_POR_PAGINA; i++) {
				BufferedImage icone = receitas.getIcone(i);
				if (icone == null) continue;
				Rectangle slot = slotReceita(i);
				boolean destaque=i==slotEmAbertura;
                int tremor=destaque && tempoAbertura>=0 && tempoAbertura<TICKS_VIBRACAO ? 2*((tempoAbertura/2)%2==0?-1:1):0;
                if(destaque && tempoAbertura>=TICKS_VIBRACAO)
                    graficos.BrilhoPremio.desenhar(desenho,slot.x+13,slot.y+13,18);
                desenho.drawImage(liberada(i) ? icone : ConstructionGrid.CADEADO, slot.x + 5+tremor, slot.y + 5, 16, 16, null);
			}
			desenho.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
			String pagina = (paginaReceitas + 1) + " / " + PAGINAS_RECEITAS;
			desenho.drawString(pagina, x + 273 - desenho.getFontMetrics().stringWidth(pagina) / 2, y + 218);
			Rectangle seletor = switch (foco) {
				case MOCHILA -> slotMochila(mochila().getIndice());
				case HOTBAR -> slotHotbar(indiceHotbar);

				case RECEITAS -> slotReceita(receita);
				case PAGINAS -> areaSetaPagina(setaPagina);
			};
			if (focado) graficos.SeletorAnimado.desenhar(desenho, seletor, Color.YELLOW);
			renderDetalhes(desenho);
			renderCometaFabricacao(desenho, cometa, tempoCometa);
			inventario.desenharItemEmMovimento(desenho, seletor);
			if (focado) renderDescricao(desenho);
            if (slotEmAbertura>=0 && tempoAbertura<0) {
                Rectangle alvo=slotReceita(slotEmAbertura);
                EstanteProjetos.cometa(desenho,x+224,y+105,alvo.x+13,alvo.y+13,36+tempoAbertura);
            }
		} finally {
			desenho.dispose();
		}
	}
}


