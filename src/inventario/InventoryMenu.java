package inventario;

import java.awt.AlphaComposite;
// DECLARAÇÃO DE IMPORTS
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.imageio.ImageIO;

import audios.Audio;

// AQUI DESENHAMOS O MENU
public class InventoryMenu {
	private final graficos.EntradaMenu entradaMenu = new graficos.EntradaMenu();

	private Inventory inventory;
	private BufferedImage menu;
	private MenuSerraCircular menuSerra;
	private int indiceHotbarCenario; // GUARDA O SLOT SELECIONADO NA HOTBAR DO CENÁRIO
	private InventoryArea areaOrigem;
	private int indiceOrigem;
	private ItemStack itemNaMao;
	private InventoryArea origemLivroEstudo;
	private ItemStack pilhaEmEstudo;
	private InventoryArea origemPilhaEmEstudo;
	private int indiceOrigemPilhaEmEstudo;
	private int indiceOrigemLivroEstudo;
	private static final int ESPACAMENTO_CATEGORIA = 33;
	private static final int LARGURA_ABA = 30, ALTURA_ABA = 26;
	private static final int TOPO_ABA = 7 - graficos.Spritsheet.ORIGEM_INVENTARIO;
	private final BufferedImage abasOriginais;
	private static final int[] POSICOES_ABAS = {28, 58, 89, 120, 227, 258, 289, 320};
	private static final Rectangle FILTRO_CATALOGO = new Rectangle(393, 39, 149, 18);
	private boolean apenasItensEstudados;
	private static final int HOTBAR_X = 33, HOTBAR_Y = 223, HOTBAR_PASSO = 31, HOTBAR_ALTURA = 30;
	private static final int LARGURA_MENU = 560;
	private static final int ALTURA_MENU = 336;

	private volatile String mensagemSave = "Salve a partida neste local.";
	private volatile long mostrarAvisoSaveAte;
	private boolean focoBotoesEdicao;
	private MenuConstrucao painelConstrucao;
	private boolean painelConstrucaoAberto;
	private final MenuMarceneiro menuMarceneiro = new MenuMarceneiro(this);
	private final MenuFerreiro menuFerreiro = new MenuFerreiro(this);
	private final MenuForja menuForja = new MenuForja(this);
	private final MenuFornalha menuFornalha = new MenuFornalha(this);

	// 0 = mover; 1 = desmontar.
	private int botaoEdicaoSelecionado;

	private BufferedImage menuOpcoes;
	private boolean focoOpcoes;
	private int opcaoSelecionada;

	// Coordenadas dos botões dentro do recorte 560 × 336.
	private static final Rectangle[] BOTOES_OPCOES = { new Rectangle(73, 50, 62, 12), new Rectangle(73, 66, 62, 12),
			new Rectangle(73, 81, 62, 12) };

	// POSIÇÕES INTERNAS DOS SLOTS NO RECORTE DO MENU.
	private static final int BAU_MOCHILA_X = 37;
	private static final int BAU_GRADE_X = 218;
	private static final int BAU_GRADE_Y = 40;

	// AS DUAS GRADES CONTINUAM COM SLOTS DE 26 PIXELS.
	private static final int BAU_PASSO = 27;
	private static final int BAU_SLOT = 26;
	private static final int BAU_TOTAL_ATALHOS = 5;

	// Na arte atual, o primeiro atalho (setas) está alinhado à primeira linha das grades.
	private static final int BAU_ATALHOS_X = 180;
	private static final int BAU_ATALHOS_Y = BAU_GRADE_Y;
	private static final int BAU_ATALHOS_LARGURA = 29;
	private static final int BAU_ATALHOS_ALTURA = 26;

	// POSIÇÃO ATUALIZADA DA HOTBAR DENTRO DO MENU.
	private static final int BAU_HOTBAR_X = 35;
	private static final int BAU_HOTBAR_Y = 221;
	private static final int BAU_HOTBAR_PASSO = 31;
	private static final int BAU_HOTBAR_LARGURA = 30;
	private static final int BAU_HOTBAR_ALTURA = 30;

	// DIMENSÕES DO RECORTE COMPLETO DO MENU DO BAÚ.
	// UTILIZADAS PARA CALCULAR A ESCALA E CENTRALIZAR O PAINEL.
	private static final int MENU_BAU_LARGURA = LARGURA_MENU;
	private static final int MENU_BAU_ALTURA = ALTURA_MENU;

	private BufferedImage menuCatalogo;
	private final BufferedImage menuMapa;
	// IMAGEM DO TRONCO GRANDE QUE O JOGADOR CARREGA NO OMBRO.
	// USA O MESMO RECORTE DO TRONCO SEPARADO DA ÁRVORE.
	private final BufferedImage iconeTroncoGrande = new graficos.Spritsheet("/res/arvores/arvores_anin.png")
			.getSprite(32 + 20 * 160 + 66, 96, 43, 16); // POSIÇÃO DO INVENTARIO

	// MESMA FONTE UTILIZADA NO MENU DA SERRA CIRCULAR.
	private static final Font FONTE_MENU = new Font(Font.SANS_SERIF, Font.LAYOUT_LEFT_TO_RIGHT, 10);
	static final Font FONTE_TITULO = FONTE_MENU.deriveFont(Font.BOLD, 12f);
	static final Font FONTE_DETALHES_ITEM = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
	static final Color TINTA_DETALHES_ITEM = new Color(0x412b21);
	static final int ESPACAMENTO_DETALHES_ITEM = 12;
	private static final int ESPACAMENTO_MOCHILA = 27;

	static Rectangle slotMochilaInventario(int indice) {
		return new Rectangle(35 + indice % BackpackGrid.COLUNAS * ESPACAMENTO_MOCHILA,
				39 + indice / BackpackGrid.COLUNAS * ESPACAMENTO_MOCHILA,
				ESPACAMENTO_MOCHILA, ESPACAMENTO_MOCHILA);
	}

	static Rectangle slotHotbarInventario(int indice) {
		return new Rectangle(HOTBAR_X + indice * HOTBAR_PASSO, HOTBAR_Y, HOTBAR_PASSO, HOTBAR_ALTURA);
	}

	private construcao.Bau bauAberto;
	private world.Scene cenaBauAberto;
	private record AnimacaoBau(world.Scene cena, construcao.Bau bau, boolean fechando) {}
	private volatile AnimacaoBau animacaoBau;
	private static final int TICKS_POR_QUADRO_BAU = engine.GameLoop.FREQUENCIA / 10;
	private int ticksAnimacaoBau;
	private BufferedImage menuBau;

	// 0 = MOCHILA; 1 = ATALHOS; 2 = ITENS DO BAÚ. 3 = HOTBAR
	private int focoBau;
	private int slotBau;
	private int paginaBau;
	private int atalhoBau;
	private boolean retirarParaHotbar;

	private final int x = (main.Game.CANVASWIDTH - LARGURA_MENU) / 2;
	private final int y = (main.Game.CANVASHEIGHT - ALTURA_MENU) / 2;

	// TAMANHO DO SLOT
	private int slot = 25;

	// CONTRUTOR
	private final BufferedImage arteExperiencia;
	private static final graficos.Spritsheet HUD = new graficos.Spritsheet("/res/menus/hotbar.png");
	private static final BufferedImage arteExperienciaHud = HUD.getSprite(247, 64, 73, 13);
	private static final BufferedImage arteSaldoHud = HUD.getSprite(208, 93, 128, 22);
	private static final BufferedImage CORACAO = HUD.getSprite(192, 33, 17, 14);
	private static final BufferedImage CORACAO_VAZIO = criarCoracaoVazio();

	private static BufferedImage criarCoracaoVazio() {
		var vazio = new BufferedImage(CORACAO.getWidth(), CORACAO.getHeight(), BufferedImage.TYPE_INT_ARGB);
		var g = vazio.createGraphics();
		try {
			g.drawImage(CORACAO, 0, 0, null);
			g.setComposite(java.awt.AlphaComposite.SrcAtop.derive(0.8f));
			g.setColor(new Color(0x201928));
			g.fillRect(0, 0, vazio.getWidth(), vazio.getHeight());
		} finally { g.dispose(); }
		return vazio;
	}

	private MenuMissoes menuMissoes;
	private MenuLojaVovo menuLojaVovo;
	private final MenuAmolador menuAmolador = new MenuAmolador(this);
	private boolean lojaVovoAberta;
	private boolean missoesAbertas;
	private boolean focoMissoes;

	public InventoryMenu() {

		inventory = new Inventory();
		menuMissoes = new MenuMissoes(inventory);
		painelConstrucao = new MenuConstrucao(this);
		menuSerra = new MenuSerraCircular(this);
		indiceHotbarCenario = inventory.getHotbar().getIndice();
		BufferedImage folha = carregarArteMenu();
		abasOriginais = folha.getSubimage(0, 7, 350, ALTURA_ABA);
		BufferedImage imagemMenus = graficos.Spritsheet.conteudoInventario(folha);

		menuOpcoes = imagemMenus.getSubimage(3520, 0, LARGURA_MENU, ALTURA_MENU);

		// PRIMEIRO MENU: MOCHILA, EQUIPAMENTOS E LATERAL.
		menu = imagemMenus.getSubimage(0, 0, LARGURA_MENU, ALTURA_MENU);
		arteExperiencia = menu.getSubimage(206, 128, 73, 14);

		menuCatalogo = imagemMenus.getSubimage(2240, 0, LARGURA_MENU, ALTURA_MENU);
		menuMapa = imagemMenus.getSubimage(2800, 0, LARGURA_MENU, ALTURA_MENU);
		menuBau = imagemMenus.getSubimage(0, 352, LARGURA_MENU, ALTURA_MENU);
	}
	public boolean estaComFornalhaAberta() {
		return estaAberto() && menuFornalha.estaAberto();
	}

	public void atualizarFornalhaAberta() {
		menuFornalha.atualizarFornalha();
	}

	public boolean abrirFornalha(world.Scene cena, construcao.Fornalha fornalha) {

		if (fornalha == null || !fornalha.estaPronta() || fornalha.estaDestruido() || fornalha.estaQuebrando()
				|| fornalha.estaMarcadoParaDesmontar() || estaAberto() || itemNaMao != null) {
			return false;
		}

		alternar();
		menuFornalha.abrir(cena, fornalha);

		Audio.tocarConfirmar();
		return true;
	}

	public boolean estaComFerreiroAberto() {
		return estaAberto() && menuFerreiro.estaAberto();
	}

	public boolean estaComOficinaAberta() {
		return estaComMarceneiroAberto() || estaComFerreiroAberto() || estaComFornalhaAberta() || menuForja.estaAberto();
	}

	public boolean abrirForja(plataformaTiles.ForjaRustica forja) {
		if (estaAberto() || itemNaMao != null || !forja.estaPronta() || forja.estaDestruido()
				|| forja.estaQuebrando() || forja.estaMarcadoParaDesmontar()) return false;
		alternar();
		menuForja.abrir(forja);
		Audio.tocarConfirmar();
		return true;
	}

	public boolean abrirFerreiro(world.Scene cena, construcao.MesaFerreiro mesa) {

		if (MenuConstrucao.CONSTRUCAO_UNIFICADA || mesa == null || !mesa.estaPronta() || mesa.estaDestruido()
				|| estaAberto() || itemNaMao != null) {
			return false;
		}

		alternar();
		menuFerreiro.abrir(cena, mesa);
		Audio.tocarConfirmar();

		return true;
	}

	public void receberTeclaOficina(int tecla) {
	    if (menuForja.estaAberto()) {
	        menuForja.receberTecla(tecla);
	    } else if (estaComFornalhaAberta()) {
	        menuFornalha.receberTecla(tecla);
	    } else if (estaComFerreiroAberto()) {
	        menuFerreiro.receberTecla(tecla);
	    } else if (estaComMarceneiroAberto()) {
	        menuMarceneiro.receberTecla(tecla);
	    }
	}

	void consultarReceitasDaFornalha() {
		if (!estaComFornalhaAberta() || temItemNoCursor()) return;
		menuForja.abrirConsultaFornalha();
		Audio.tocarDirecional();
	}

	public void clicarOficina(int mouseX, int mouseY) {
	    if (menuForja.estaAberto()) {
	        menuForja.clicar(mouseX, mouseY);
	    } else if (estaComFornalhaAberta()) {
	        menuFornalha.clicar(mouseX, mouseY);
	    } else if (estaComFerreiroAberto()) {
	        menuFerreiro.clicar(mouseX, mouseY);
	    } else if (estaComMarceneiroAberto()) {
	        menuMarceneiro.clicar(mouseX, mouseY);
	    }
	}

	public boolean estaComPainelConstrucaoAberto() {
		return estaAberto() && bauAberto == null && painelConstrucaoAberto;
	}

	public void alternarPainelConstrucao() {
		if (estaComPainelConstrucaoAberto()) {
			alternar();
			return;
		}

		if (bauAberto != null || estaComSerraAberta() || estaComOficinaAberta()) return;
		if (!estaAberto()) alternar();
		else {
			if (itemNaMao != null) devolverItemNaMao();
			if (itemNaMao != null) return;
		}
		selecionarAba(InventoryCategory.CONTRUIR);
		painelConstrucao.reiniciar();
		entrarNaAba();

		audios.Audio.tocarDirecional();
	}

	public void alternarMochila() {
		if (estaAberto() && (bauAberto != null || estaComSerraAberta() || estaComOficinaAberta()
				|| estaComLojaVovoAberta() || missoesAbertas || estaComAmoladorAberto())) {
			alternar();
		}
		boolean abrir = !estaAberto();
		alternar();
		if (abrir) {
			selecionarAba(InventoryCategory.MOCHILA);
			inventory.getCursor().selecionarSlot(InventoryArea.MOCHILA, 0, 0);
			Audio.tocarDirecional();
		}
	}

	public void receberTeclaPainelConstrucao(int tecla) {
		if (!estaComPainelConstrucaoAberto()) {
			return;
		}

		if (painelConstrucao.receberTecla(tecla)) {
			painelConstrucaoAberto = false;
			inventory.getCursor().voltarParaCategorias(InventoryCategory.CONTRUIR);
		}
	}

	public boolean clicarPainelConstrucao(int mouseX, int mouseY) {
		if (!estaAberto() || inventory.getCategoriaAtual() != InventoryCategory.CONTRUIR || bauAberto != null
				|| estaComSerraAberta() || estaComOficinaAberta() || lojaVovoAberta || missoesAbertas) return false;
		if (!new Rectangle(x, y + 28, LARGURA_MENU, ALTURA_MENU - 28).contains(mouseX, mouseY)) return false;
		if (!painelConstrucaoAberto) entrarNaAba();
		painelConstrucao.clicar(mouseX, mouseY);
		return true;
	}

	BufferedImage iconeProjeto(Missao livro){ return painelConstrucao.iconeProjeto(livro); }

    void abrirProjetoLido(Missao livro){
        selecionarAba(InventoryCategory.CONTRUIR);
        entrarNaAba();
        painelConstrucao.mostrarProjeto(livro);
    }

    public boolean teclaProfissao(int tecla){
        var prof=inventory.capitulo.profissoes;
        if(!estaAberto() || inventory.getCategoriaAtual()!=InventoryCategory.PROFISSOES || !prof.foco)return false;
        prof.tecla(tecla);
        return true;
    }
    public void atualizarFabricacao() {
        if(estaAberto() && inventory.getCategoriaAtual()==InventoryCategory.PROFISSOES)
            inventory.capitulo.profissoes.tick(inventory.getExperiencia());
        atualizarDestaque();
        Missao lido=painelConstrucao.atualizarAbertura();
        if (lido!=null && estaComPainelConstrucaoAberto()) {
            selecionarAba(InventoryCategory.ESTUDOS);
            entrarNaAba();
            main.Game.estudoMesa.mostrarLivroAprendido(lido);
        }
		long agora = System.nanoTime();
		menuForja.atualizarEntrega(agora);
		if (estaComPainelConstrucaoAberto()) painelConstrucao.atualizarFabricacao(agora);
		var loja = menuLojaVovo;
		if (loja != null && lojaVovoAberta) loja.atualizarEntrega(agora);
		menuAmolador.tick();
	}

	public void soltarTeclaFabricacao(int tecla) {
		painelConstrucao.soltarTeclaFabricacao(tecla);
	}

	public void soltarMouseFabricacao() {
		painelConstrucao.soltarMouseFabricacao();
	}

	public void soltarBotoesFabricacao() {
		painelConstrucao.soltarBotoesFabricacao();
	}

	private boolean podeMostrarBotoesEdicao() {
		InventoryCategory categoria = inventory.getCategoriaAtual();
		return estaAberto() && bauAberto == null && !estaComSerraAberta()
				&& !estaComPainelConstrucaoAberto() && !estaComOficinaAberta()
				&& categoria == InventoryCategory.MOCHILA;
	}

	private Rectangle getRetanguloBotaoEdicao(int indice) {
		return new Rectangle(x + 206 + indice * 17, y + 156, 16, 16);
	}

	private boolean navegarBotoesEdicao(int dx, int dy) {
		if (!podeMostrarBotoesEdicao() || itemNaMao != null) return false;

		InventoryCursor cursor = inventory.getCursor();
		if (focoBotoesEdicao) {
			moverCursor(() -> moverDoBotaoEdicao(cursor, dx, dy));
			return true;
		}

		InventoryArea area = cursor.getArea();
		if (area != InventoryArea.MOCHILA && area != InventoryArea.EQUIPAMENTOS
				&& area != InventoryArea.LATERAL) return false;
		if (area == InventoryArea.MOCHILA
				&& (dx <= 0 || cursor.getMochila().getColuna() != BackpackGrid.COLUNAS - 1)) return false;

		Rectangle origem = getRetanguloCursor();
		int melhor = -1;
		double menorDistancia = Double.POSITIVE_INFINITY;
		for (int i = 0; i < 3; i++) {
			Rectangle botao = getRetanguloBotaoEdicao(i);
			double espaco = dx != 0
					? (dx > 0 ? botao.x - origem.getMaxX() : origem.x - botao.getMaxX())
					: (dy > 0 ? botao.y - origem.getMaxY() : origem.y - botao.getMaxY());
			double alinhamento = dx != 0
					? Math.abs(origem.getCenterY() - botao.getCenterY())
					: Math.abs(origem.getCenterX() - botao.getCenterX());
			double alcance = dx != 0 ? (origem.height + botao.height) / 2.0 : (origem.width + botao.width) / 2.0;
			if (espaco < 0 || espaco > (dx != 0 ? 65 : 45) || alinhamento >= alcance) continue;
			double distancia = espaco + alinhamento;
			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				melhor = i;
			}
		}
		if (melhor < 0) return false;

		final int destino = melhor;
		moverCursor(() -> {
			focoBotoesEdicao = true;
			botaoEdicaoSelecionado = destino;
		});
		return true;
	}

	private void moverDoBotaoEdicao(InventoryCursor cursor, int dx, int dy) {
		int vizinho = botaoEdicaoSelecionado + dx;
		if (dx != 0 && vizinho >= 0 && vizinho < 3) {
			botaoEdicaoSelecionado = vizinho;
		} else if (dx < 0) {
			cursor.selecionarSlot(InventoryArea.MOCHILA, BackpackGrid.COLUNAS - 1, 4);
			focoBotoesEdicao = false;
		} else if (dx > 0) {
			cursor.selecionarSlot(InventoryArea.LATERAL, 4, 0);
			focoBotoesEdicao = false;
		} else if (dy > 0) {
			int coluna = botaoEdicaoSelecionado == 0 ? 0 : 1;
			cursor.selecionarSlot(InventoryArea.LATERAL, coluna, 1);
			focoBotoesEdicao = false;
		} else if (dy < 0) {
			cursor.selecionarSlot(InventoryArea.EQUIPAMENTOS, botaoEdicaoSelecionado == 2 ? 1 : 0,
					EquipmentGrid.LINHAS - 1);
			focoBotoesEdicao = false;
		}
	}

	private void ativarBotaoEdicao(int indice) {
		if (!podeMostrarBotoesEdicao() || itemNaMao != null || main.Game.editorBau == null) {

			return;
		}

		world.Scene cena = main.Game.sceneManager.getCurrentScene();

		boolean iniciou = switch (indice) {
		case 0 -> main.Game.editorBau.iniciarDesfazer(cena);
		case 1 -> main.Game.editorBau.iniciar(cena, false);
		case 2 -> main.Game.editorBau.iniciar(cena, true);
		default -> false;
		};

		if (iniciou) {
			Audio.tocarConfirmar();

			java.awt.Point centro = cena.getCentroPlayerNaTela(main.Game.player);

			alternar();

			main.Game.editorBau.moverMouse(centro.x, centro.y);
		}
	}

	public boolean clicarOpcoes(int mouseX, int mouseY) {
		if (!estaAberto() || bauAberto != null || estaComSerraAberta() || itemNaMao != null) {

			return false;
		}

		if (inventory.getCategoriaAtual() != InventoryCategory.OPCAO) {

			return false;
		}

		for (int i = 0; i < BOTOES_OPCOES.length; i++) {
			Rectangle botao = BOTOES_OPCOES[i];

			Rectangle area = new Rectangle(x + botao.x, y + botao.y, botao.width, botao.height);

			if (area.contains(mouseX, mouseY)) {
				focoBotoesEdicao = false;
				opcaoSelecionada = i;
				focoOpcoes = true;

				confirmarOpcao();
				return true;
			}
		}

		return false;
	}

	public boolean clicarAbas(int mouseX, int mouseY) {
		if (!estaAberto() || bauAberto != null || estaComSerraAberta()
				|| lojaVovoAberta || missoesAbertas || estaComOficinaAberta()) return false;
		for (InventoryCategory categoria : InventoryCategory.values()) {
			if (!getRetanguloAba(categoria.ordinal()).contains(mouseX, mouseY)) continue;
			if (podeSelecionarAba(categoria)) {
				selecionarAba(categoria);
				entrarNaAba();
				Audio.tocarConfirmar();
			}
			return true;
		}
		return false;
	}

	private InventoryCategory abaDestacada() {
		return InventoryCategory.values()[inventory.getCursor().getCategoria()];
	}

	private void destacarAba(InventoryCategory categoria) {
		if (main.Game.estudoMesa.estaNaAbaInventario()) main.Game.estudoMesa.sairDaAbaInventario();
		painelConstrucao.soltarBotoesFabricacao();
		inventory.capitulo.profissoes.foco=false;
        painelConstrucaoAberto = focoBotoesEdicao = focoMissoes = focoOpcoes = false;
		inventory.getCursor().voltarParaCategorias(categoria);
	}

	private void selecionarAba(InventoryCategory categoria) {
		if (main.Game.estudoMesa != null && main.Game.estudoMesa.estaNaAbaInventario()) {
			main.Game.estudoMesa.sairDaAbaInventario();
		}
		painelConstrucao.soltarBotoesFabricacao();
		inventory.capitulo.profissoes.foco=false;
        painelConstrucaoAberto = focoBotoesEdicao = focoMissoes = focoOpcoes = false;
		inventory.getCursor().voltarParaCategorias(categoria);
		inventory.confirmarCategoria();
		if (abaCatalogo()) inventory.getCursor().getCatalogo().atualizarFiltro(inventory.getExperiencia(), apenasItensEstudados);
	}

	private boolean abaCatalogo() {
		InventoryCategory categoria = inventory.getCategoriaAtual();
		return categoria == InventoryCategory.CRIAR;
	}

	public void alternarFiltroCatalogo() {
		if (!estaAberto() || !abaCatalogo() || itemNaMao != null) return;
		apenasItensEstudados = !apenasItensEstudados;
		inventory.getCursor().getCatalogo().atualizarFiltro(inventory.getExperiencia(), apenasItensEstudados);
		Audio.tocarDirecional();
	}

	private void entrarNaAba() {
		InventoryCursor cursor = inventory.getCursor();
		switch (inventory.getCategoriaAtual()) {
			case CONTRUIR -> painelConstrucaoAberto = true;
			case ESTUDOS -> {
				if (main.Game.sceneManager != null && main.Game.estudoMesa != null) {
					main.Game.estudoMesa.solicitarLeituraPortatil(main.Game.sceneManager.getCurrentScene());
				}
			}
			case MOCHILA -> cursor.selecionarSlot(InventoryArea.MOCHILA, cursor.getMochila().getColuna(), cursor.getMochila().getLinha());
			case MAPA -> cursor.restaurarPosicao(new InventoryCursor.Posicao(InventoryArea.DESCRICAO, 0, 0));
			case CRIAR -> {
				if (cursor.getCatalogo().linhas() > 0) cursor.focarCatalogo();
			}
			case PROFISSOES -> inventory.capitulo.profissoes.foco=true;
            case MISSOES -> {menuMissoes.abrir(); focoMissoes = true;}
			case OPCAO -> {
				focoOpcoes = true;
			}
		}
	}

	private boolean navegarAbasECatalogo(int dx, int dy) {
		if (!estaAberto() || bauAberto != null || estaComSerraAberta() || estaComOficinaAberta()
				|| lojaVovoAberta || estaComMissoesAbertas() || painelConstrucaoAberto || focoOpcoes || focoBotoesEdicao) return false;
		InventoryCursor cursor = inventory.getCursor();
		if (cursor.getArea() == InventoryArea.CATEGORIAS) {
			if (dx != 0) {
				int indice = Math.clamp(cursor.getCategoria() + dx, 0, POSICOES_ABAS.length - 1);
				InventoryCategory destino = InventoryCategory.values()[indice];
				if (destino != abaDestacada() && podeSelecionarAba(destino)) {
					destacarAba(destino);
					Audio.tocarDirecional();
				}
			}
			return true;
		}
		if (cursor.getArea() == InventoryArea.HOTBAR && dy != 0) {
			switch (inventory.getCategoriaAtual()) {
				case CRIAR, OPCAO, PROFISSOES, MISSOES, MAPA -> {
					entrarNaAba();
					Audio.tocarDirecional();
					return true;
				}
				default -> { }
			}
		}
		if (abaCatalogo() && cursor.getArea() == InventoryArea.CATALOGO) {
			CatalogoEstudos catalogo = cursor.getCatalogo();
			int linha = catalogo.linha() + dy;
			if (linha < 0) {
				focarHotbarAlinhada();
				return true;
			} else if (linha >= catalogo.linhas()) {
				if (!catalogo.mudarPagina(1)) return true;
				linha = 0;
			}
			catalogo.selecionar(Math.clamp(catalogo.coluna() + dx, 0, catalogo.ultimaColuna(linha)), linha);
			Audio.tocarDirecional();
			return true;
		}
		if (dy < 0 && switch (cursor.getArea()) {
			case MOCHILA -> cursor.getMochila().getLinha() == 0;
			case DESCRICAO -> inventory.getCategoriaAtual() == InventoryCategory.MAPA;
			case EQUIPAMENTOS -> cursor.getEquipamentos().getLinhas() == 0;
			case LATERAL -> cursor.getLateral().getLinha() == 0 && cursor.getLateral().getColuna() == 0;
			default -> false;
		}) {
			focarHotbarAlinhada();
			return true;
		}
		return false;
	}

	private void focarHotbarAlinhada() {
		alinharHotbar(getRetanguloCursor().getCenterX());
	}

	private void alinharHotbar(double centroX) {
		int indice = 0;
		double menorDistancia = Double.POSITIVE_INFINITY;
		for (int i = 0; i < inventory.getHotbar().capacidade(); i++) {
			double distancia = Math.abs(x + slotHotbarInventario(i).getCenterX() - centroX);
			if (distancia >= menorDistancia) continue;
			menorDistancia = distancia;
			indice = i;
		}
		inventory.getCursor().selecionarSlot(InventoryArea.HOTBAR, indice, 0);
		Audio.tocarDirecional();
	}

	private boolean podeSelecionarAba(InventoryCategory categoria) {
		return itemNaMao == null || categoria == InventoryCategory.ESTUDOS && itemNaMao.livroDeLeitura();
	}

	public boolean clicarItensDaMochila(int mouseX, int mouseY) {
		if (!estaAberto() || inventory.getCategoriaAtual() != InventoryCategory.MOCHILA
				|| bauAberto != null || estaComSerraAberta() || lojaVovoAberta || missoesAbertas
				|| estaComOficinaAberta() || estaComPainelConstrucaoAberto()) return false;

		InventoryCursor cursor = inventory.getCursor();
		int localX = mouseX - x - 35;
		int localY = mouseY - y - 39;
		if (localX >= 0 && localX < BackpackGrid.COLUNAS * ESPACAMENTO_MOCHILA
				&& localY >= 0 && localY < BackpackGrid.LINHAS * ESPACAMENTO_MOCHILA) {
			int coluna = localX / ESPACAMENTO_MOCHILA;
			int linha = localY / ESPACAMENTO_MOCHILA;
			focoBotoesEdicao = false;
			cursor.selecionarSlot(InventoryArea.MOCHILA, coluna, linha);
			confirmarSlotMochila(cursor.getMochila().getIndice());
			return true;
		}

        for(int i=0;i<cursor.getLateral().TOTAL_SLOT;i++) {
            if(!slotLateral(i).contains(mouseX-x,mouseY-y))continue;
            focoBotoesEdicao=false;
            cursor.selecionarSlot(InventoryArea.LATERAL,i%5,i/5);
            confirmarSlot(InventoryArea.LATERAL,i);
            return true;
        }
        localX = mouseX - x - HOTBAR_X;
		localY = mouseY - y - HOTBAR_Y;
		if (localX >= 0 && localX < inventory.getHotbar().capacidade() * HOTBAR_PASSO && localY >= 0 && localY < HOTBAR_ALTURA) {
			int indice = localX / HOTBAR_PASSO;
			focoBotoesEdicao = false;
			cursor.selecionarSlot(InventoryArea.HOTBAR, indice, 0);
			confirmarSlotHotbar(indice);
			return true;
		}
		return false;
	}

	public boolean clicarCatalogo(int mouseX, int mouseY) {
		if (!estaAberto() || itemNaMao != null || bauAberto != null || estaComSerraAberta()
				|| lojaVovoAberta || missoesAbertas) return false;

		InventoryCursor cursor = inventory.getCursor();
		if (!abaCatalogo()) return false;
		CatalogoEstudos catalogo = cursor.getCatalogo();
		int localX = mouseX - x;
		int localY = mouseY - y;
		if (FILTRO_CATALOGO.contains(localX, localY)) {
			alternarFiltroCatalogo();
			return true;
		}
		boolean selecionou = catalogo.clicar(localX, localY);
		if (!selecionou && localY >= 205 && localY < 220) {
			if (localX >= 35 && localX < 58) selecionou = catalogo.mudarPagina(-1);
			if (localX >= 146 && localX < 170) selecionou = catalogo.mudarPagina(1);
		}
		if (!selecionou) return false;

		cursor.focarCatalogo();
		Audio.tocarDirecional();
		return true;
	}

	public boolean clicarEstudos(int mouseX, int mouseY) {
		if (!estaAberto() || inventory.getCategoriaAtual() != InventoryCategory.ESTUDOS
				|| bauAberto != null || estaComSerraAberta() || estaComOficinaAberta()
				|| estaComPainelConstrucaoAberto() || !new Rectangle(x + 33, y, LARGURA_MENU - 33, ALTURA_MENU)
						.contains(mouseX, mouseY)) return false;
		entrarNaAba();
		if (main.Game.estudoMesa == null || !main.Game.estudoMesa.estaNaAbaInventario()) return false;
		main.Game.estudoMesa.clicar(mouseX, mouseY);
		return true;
	}

	private boolean estaNasOpcoes() {
		return estaAberto() && bauAberto == null && !estaComSerraAberta()
				&& inventory.getCategoriaAtual() == InventoryCategory.OPCAO && focoOpcoes;
	}

	private Rectangle getRetanguloOpcao() {
		Rectangle botao = BOTOES_OPCOES[opcaoSelecionada];

		return new Rectangle(x + botao.x, y + botao.y, botao.width, botao.height);
	}

	private void moverOpcao(int direcao) {
		moverCursor(() -> {
			opcaoSelecionada = Math.max(0, Math.min(BOTOES_OPCOES.length - 1, opcaoSelecionada + direcao));
		});
	}

	private void confirmarOpcao() {
		switch (opcaoSelecionada) {
		case 0 -> {
			mostrarMensagemSave("Salvando...");
			main.Game.saves.solicitarSalvar();
		}

		case 1 -> main.Game.solicitarAcaoMenu(main.Game.AcaoMenu.MENU_INICIAL);

		case 2 -> main.Game.solicitarAcaoMenu(main.Game.AcaoMenu.SAIR);
		}
	}

	private void renderDescricaoBotoesEdicao(Graphics g) {
		String titulo = switch (botaoEdicaoSelecionado) {
		case 0 -> "Cancelar desmontagem";
		case 1 -> "Mover objetos criados no cenário";
		case 2 -> "Desmontar objetos criados no cenário";
		default -> "";
		};

		String ajuda = switch (botaoEdicaoSelecionado) {
		case 0 -> "J: selecionar um objeto e retirar a marcação.";
		case 1 -> "J: selecionar um objeto e escolher o destino.";
		case 2 -> "J: marcar um objeto para cinco marteladas.";
		default -> "";
		};

		inventory.getDescricao().definir(titulo, ajuda);
		Graphics texto = g.create();
		try {
			int px = x + 12;
			int py = y + 296;
			texto.clipRect(px, py, 360, 39);
			texto.setColor(new Color(92, 51, 37));
			texto.setFont(FONTE_MENU);
			texto.drawString(titulo, px, py + 10);
			TeclasMenu.linha(texto,ajuda, px, py + 24);
		} finally {
			texto.dispose();
		}
	}

	private void renderDescricaoOpcoes(Graphics g) {
		if (focoBotoesEdicao) {
			renderDescricaoBotoesEdicao(g);
			return;
		}
		Graphics texto = g.create();

		try {
			int px = x + 12;
			int py = y + 296;

			texto.clipRect(px, py, 360, 32);
			texto.setColor(new Color(92, 51, 37));
			texto.setFont(FONTE_MENU);

			String ajuda = !focoOpcoes ? "J / A ou ↓ para acessar as opções." : switch (opcaoSelecionada) {
			case 0 -> mensagemSave;
			case 1 -> "Volta ao menu inicial sem salvar automaticamente.";
			default -> "Fecha o jogo sem salvar.";
			};

			texto.drawString("OPÇÕES", px, py + 10);
			TeclasMenu.linha(texto,ajuda, px, py + 23);
		} finally {
			texto.dispose();
		}
	}

	private BufferedImage carregarArteMenu() {
		try {
			return ImageIO.read(getClass().getResource("/res/menus/inventario.png"));
		} catch (IOException | IllegalArgumentException e) {
			throw new IllegalStateException("Não foi possível carregar a arte do inventário.", e);
		}
	}

	// ABRIR
	public boolean estaComMissoesAbertas() {
		return missoesAbertas || focoMissoes;
	}

	public boolean estaComLojaVovoAberta() {
		return lojaVovoAberta;
	}

	public boolean abrirLojaVovo() { return abrirLoja(false,false); }
    public boolean abrirFerroVelho() { return abrirLoja(true,false); }
    public boolean usarMochila(){
        var cursor=inventory.getCursor();
        if(inventory.getCategoriaAtual()!=InventoryCategory.MOCHILA || cursor.getArea()!=InventoryArea.MOCHILA || itemNoCursor()!=null)return false;
        var grade=cursor.getMochila();
        int i=grade.getIndice();
        var pilha=grade.getItem(i);
        if(pilha==null || pilha.getTipo()!=items.TipoItem.MOCHILA || getHotbar().capacidade()>=Hotbar.TOTAL_SLOTS)return false;
        grade.setItem(i,null);
        getHotbar().definirCapacidade(getHotbar().capacidade()+1);
        audios.Audio.tocarConfirmar();
        return true;
    }

    void comprarMochilaNico(){
        if(abrirFerroVelho())menuLojaVovo.selecionarMochilaNico();
    }

    void abrirCatalogoNico(boolean aluguel){
        if(abrirFerroVelho())menuLojaVovo.abrirCatalogoNico(aluguel);
    }
    public boolean abrirLojaLenhador(){return abrirLoja(false,true);}
    public boolean abrirFrutaria(){return abrirLoja(false,false,true);}
    private boolean abrirLoja(boolean ferroVelho,boolean lenhador) {
        return abrirLoja(ferroVelho,lenhador,false);
    }
    public boolean abrirLojaFerreiro(){return abrirLoja(false,false,false,true);}
    private boolean abrirLoja(boolean ferroVelho,boolean lenhador,boolean frutas) {
        return abrirLoja(ferroVelho,lenhador,frutas,false);
    }
    private boolean abrirLoja(boolean ferroVelho,boolean lenhador,boolean frutas,boolean ferreiro) {
		if (estaAberto() || itemNaMao != null) return false;
		alternar();
		menuLojaVovo = new MenuLojaVovo(this,ferroVelho,lenhador,frutas,ferreiro);
		lojaVovoAberta = true;
		Audio.tocarConfirmar();
		return true;
	}

	public void soltarVenda(){
        inventory.capitulo.profissoes.segurando=false;
        var loja=menuLojaVovo;
        if(loja!=null)loja.soltarVenda();
    }

    public void receberTeclaLojaVovo(int tecla) {
		switch (tecla) {
			case java.awt.event.KeyEvent.VK_K, java.awt.event.KeyEvent.VK_ESCAPE,
					java.awt.event.KeyEvent.VK_BACK_SPACE -> {
				if (itemNaMao != null) devolverItemNaMao();
				else alternar();
			}
			default -> menuLojaVovo.receberTecla(tecla);
		}
	}

	public void apontarLoja(int x,int y) {
        if(lojaVovoAberta)menuLojaVovo.apontar(x,y);
    }

    public boolean clicarLojaVovo(int mouseX, int mouseY) {
		if (!lojaVovoAberta) return false;
		menuLojaVovo.clicar(mouseX, mouseY);
		return true;
	}

	public boolean dividirPilhaNaLoja(int x, int y) {
		if (!lojaVovoAberta) return false;
		menuLojaVovo.dividirPilha(x, y);
		return true;
	}

	public void rolarLojaVovo(int x, int y, int passos) {
		if (lojaVovoAberta) menuLojaVovo.rolar(x, y, passos);
	}

	public void arrastarRolagemLojaVovo(int y) {
		if (lojaVovoAberta) menuLojaVovo.arrastarRolagem(y);
	}

	public void soltarRolagemLojaVovo() {
		if (lojaVovoAberta) menuLojaVovo.soltarRolagem();
	}

	public boolean abrirAmolador(objetos.Amolador amolador) {
		if (estaAberto() || itemNaMao != null) return false;
		alternar();
		menuAmolador.abrir(amolador);
		Audio.tocarConfirmar();
		return true;
	}

	public boolean estaComAmoladorAberto() { return menuAmolador.estaAberto(); }

	public void receberTeclaAmolador(int tecla) {
		switch (tecla) {
			case java.awt.event.KeyEvent.VK_K, java.awt.event.KeyEvent.VK_ESCAPE, java.awt.event.KeyEvent.VK_BACK_SPACE -> {
				menuAmolador.soltarU();
				if (itemNaMao != null) devolverItemNaMao();
				else alternar();
			}
			default -> menuAmolador.tecla(tecla);
		}
	}

	public void soltarUAmolador() { menuAmolador.soltarU(); }

	public boolean clicarAmolador(int x, int y, boolean dividir) {
		if (!estaComAmoladorAberto()) return false;
		menuAmolador.clicar(x, y, dividir);
		return true;
	}

	public void renderSaldo(Graphics g) {
		Economia economia = inventory.getEconomia();
		Graphics desenho = g.create();
		try {
			int xSaldo = main.Game.CANVASWIDTH - world.CicloDiaNoite.MARGEM_RELOGIO - arteSaldoHud.getWidth();
			int ySaldo = world.CicloDiaNoite.baseRelogio() + 4;
			desenho.drawImage(arteSaldoHud, xSaldo, ySaldo, null);

			String saldo = Integer.toString(economia.saldo());
			// As notas ocupam os 40 pixels da direita.
			desenho.setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
			var fonteSaldo = desenho.getFontMetrics();
			int xValor = xSaldo + arteSaldoHud.getWidth() - 44 - fonteSaldo.stringWidth(saldo);
			int yValor = ySaldo + (arteSaldoHud.getHeight() + fonteSaldo.getAscent() - fonteSaldo.getDescent()) / 2;
			desenho.setColor(Color.BLACK);
			desenho.drawString(saldo, xValor + 1, yValor + 1);
			desenho.setColor(Color.WHITE);
			desenho.drawString(saldo, xValor, yValor);

			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
			renderAvisoMissao(desenho);
        } finally { desenho.dispose(); }
    }

    public void renderAvisoMissao(Graphics g) {
        Graphics desenho=g.create();
        try {
            int bordaDireita = main.Game.CANVASWIDTH - world.CicloDiaNoite.MARGEM_RELOGIO;
			boolean abrirMenu = avisoPresente || proximaFerramenta()!=null;
            if (inventory.jornada().falando()) return;
            boolean pronta=inventory.jornada().pronta(main.Game.player);
            boolean mapa=main.Game.sceneManager!=null && (main.Game.sceneManager.getCurrentScene() instanceof world.WorldMap
                    || main.Game.sceneManager.getCurrentScene() instanceof world.NavegacaoBarco);
            var jornada=inventory.jornada();
            boolean extra=jornada.agenda() || jornada.fogoAtivo() || jornada.servico()!=null;
            boolean nova=inventory.capitulo.novidade();
            if (nova || abrirMenu || pronta || extra || mapa && jornada.temPedido()) {
                String titulo = abrirMenu ? "Ver inventário - Pressione Backspace" : inventory.jornada().premioPendente()
                        ? "Pegue o prêmio [M]" : jornada.faltaMachado() ? "Compre o machado [M]" : pronta ? (jornada.procuraNico()?"Venda ao Nico [M]":"Volte ao lenhador [M]") : (jornada.atual()==null?"":jornada.atual().titulo)+" [M]";
                if(nova && !abrirMenu)titulo="Missão atualizada [M]";
                else if(!abrirMenu && !pronta && extra){
                    titulo=jornada.agenda()?"Ferreiro · Domingo 10h [M]":jornada.fogoAtivo()?
                        (jornada.lareira()==1?"Lareira do lenhador [M]":"Lareira da vovó [M]"):"Serviço pago [M]";
                }
                titulo=input.Dicas.texto(titulo);
                desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                int largura = desenho.getFontMetrics().stringWidth(titulo)+44;
				int altura = 26;
				int xAviso = bordaDireita - largura;
				int yAviso = main.Game.CANVASHEIGHT - altura - world.CicloDiaNoite.MARGEM_RELOGIO;
				Hotbar.desenharFundoPainel(desenho, xAviso, yAviso, largura, altura);
				desenho.setColor(MenuMissoes.TINTA);
				var medidas = desenho.getFontMetrics();
				int espacoComIcone = 20;
				int xIcone = xAviso + (largura - espacoComIcone - medidas.stringWidth(titulo)) / 2;
				MenuMissoes.desenharExclamacao(desenho, xIcone, yAviso + 7);
				desenho.drawString(titulo, xIcone + espacoComIcone,
						yAviso + (altura + medidas.getAscent() - medidas.getDescent()) / 2);
			}
		} finally {
			desenho.dispose();
		}
	}

	public void alternarMissoes() {
		if (estaComMissoesAbertas()) {
			sairDasMissoes();
			return;
		}
		if (estaAberto() || itemNaMao != null) return;
		alternar();
		missoesAbertas = true;
        menuMissoes.abrir();
        Audio.tocarConfirmar();
	}

	private void sairDasMissoes() {
		if (missoesAbertas) {
			alternar();
		} else {
			focoMissoes = false;
			inventory.getCursor().voltarParaCategorias(InventoryCategory.MISSOES);
			Audio.tocarDirecional();
		}
	}

	public void receberTeclaMissoes(int tecla) {
		switch (tecla) {
			case java.awt.event.KeyEvent.VK_W, java.awt.event.KeyEvent.VK_UP -> {
				if (focoMissoes && menuMissoes.estaNaPrimeiraLinha())
				{
					alinharHotbar(menuMissoes.centroDaSelecao());
					focoMissoes = false;
				} else menuMissoes.receberTecla(tecla);
			}
			case java.awt.event.KeyEvent.VK_K, java.awt.event.KeyEvent.VK_ESCAPE,
					java.awt.event.KeyEvent.VK_BACK_SPACE -> {
				sairDasMissoes();
			}
			default -> menuMissoes.receberTecla(tecla);
		}
	}

	public boolean clicarMissoes(int mouseX, int mouseY) {
		if (!missoesAbertas && (!estaAberto() || inventory.getCategoriaAtual() != InventoryCategory.MISSOES
				|| bauAberto != null || estaComSerraAberta() || estaComOficinaAberta()
				|| estaComPainelConstrucaoAberto())) return false;
		if (!missoesAbertas && clicarAbas(mouseX, mouseY)) return true;
		if (menuMissoes.clicar(mouseX, mouseY) && !missoesAbertas) focoMissoes = true;
		return estaComMissoesAbertas();
	}

	public synchronized void alternar() {
		missoesAbertas = focoMissoes = false;
		lojaVovoAberta = false;
        soltarVenda();
		entradaMenu.reiniciar();

		menuMarceneiro.fechar();
		menuFerreiro.fechar();
		menuForja.fechar();
		menuFornalha.fechar();
		inventory.getCursor().getConstrucoes().limpar();
		painelConstrucaoAberto = false;
		focoBotoesEdicao = false;
		botaoEdicaoSelecionado = 0;
		focoOpcoes = false;

		// DEVOLVE A PILHA À ORIGEM QUANDO HOUVER ESPAÇO AO FECHAR.
		if (inventory.estaAberto()) {
			devolverItemNaMao();
		}
		menuAmolador.fechar();

		// SE O INVENTARIO ESTA FECHADO, ELE SERÁ ABERTO AGORA
		if (!inventory.estaAberto()) {
			// SALVA O SELETOR ATUAL DO HOTBAR DO CÉNARIO 2D
			indiceHotbarCenario = inventory.getHotbar().getIndice();

			inventory.alternar();
			return;
		}

		// SE O INVENTÁRIO ESTÁ ABERTO, ELE SERÁ FECHADO AGORA.
		inventory.alternar();

		// RESTAURA S SELEÇÃO QUE EXISTIA NO CENÁRIO ANTES DA PAUSA.
		inventory.getHotbar().setIndice(indiceHotbarCenario);

		// TOCA O SOM SOMENTE QUANDO ESTÁ FECHANDO UM BAÚ.
		if (bauAberto != null) {
			ticksAnimacaoBau = 0;
			animacaoBau = new AnimacaoBau(cenaBauAberto, bauAberto, true);
			Audio.tocarFecharBau();
		}

		bauAberto = null;
		cenaBauAberto = null;
		// DESCARTA SOMENTE O ESTADO DO MENU, SEM CONSUMIR MATERIAIS.
		menuSerra.fechar();
	}

	public void mostrarMensagemSave(String mensagem) {
		mensagemSave = mensagem;
	}

	public void mostrarResultadoSave(String mensagem) {
		mostrarMensagemSave(mensagem);
		mostrarAvisoSaveAte = System.nanoTime() + 3_000_000_000L;
	}

	public void renderAvisoSave(Graphics g) {
		if (estaAberto() || System.nanoTime() >= mostrarAvisoSaveAte) return;
		Graphics aviso = g.create();
		try {
			aviso.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 12));
			int largura = aviso.getFontMetrics().stringWidth(mensagemSave) + 20;
			int esquerda = (main.Game.CANVASWIDTH - largura) / 2;
			int y = main.Game.CANVASHEIGHT - 38;
			aviso.setColor(new java.awt.Color(36, 24, 19));
			aviso.fillRect(esquerda, y, largura, 22);
			aviso.setColor(new java.awt.Color(255, 238, 203));
			aviso.drawString(mensagemSave, esquerda + 10, y + 15);
		} finally {
			aviso.dispose();
		}
	}

	public boolean temItemNoCursor() {
		return itemNaMao != null;
	}

	public int getSlotAntesDoMenu() {
		return indiceHotbarCenario;
	}

	// RETORNA O METODO SE O MEUNU ESTA ABERTO
	public boolean estaAberto() {

		return inventory.estaAberto();
	}

	// NAVEGAÇÃO
	public void cima() {
		if (navegarAbasECatalogo(0, -1)) return;

		if (navegarBotoesEdicao(0, -1)) {
			return;
		}

		if (estaNasOpcoes()) {
			if (opcaoSelecionada == 0) {
				focarHotbarAlinhada();
				focoOpcoes = false;
			}
			else moverOpcao(-1);
			return;
		}

		if (estaComSerraAberta()) {
			menuSerra.mover(0, -1);
			return;
		}

		moverCursor(() -> {
			if (bauAberto != null) {
				moverBau(0, -1);
			} else {
				inventory.getCursor().cima();
			}
		});
	}

	public void baixo() {
		if (navegarAbasECatalogo(0, 1)) return;

		if (navegarBotoesEdicao(0, 1)) {
			return;
		}

		if (estaNasOpcoes()) {
			moverOpcao(1);
			return;
		}

		if (estaComSerraAberta()) {
			menuSerra.mover(0, 1);
			return;
		}

		moverCursor(() -> {
			if (bauAberto != null) {
				moverBau(0, 1);
			} else {
				inventory.getCursor().baixo();
			}
		});
	}

	public void esquerda() {
		if (navegarAbasECatalogo(-1, 0)) return;

		if (navegarBotoesEdicao(-1, 0)) {
			return;
		}

		if (estaNasOpcoes()) {
			return;
		}

		if (estaComSerraAberta()) {
			menuSerra.mover(-1, 0);
			return;
		}

		moverCursor(() -> {
			if (bauAberto != null) {
				moverBau(-1, 0);
			} else {
				inventory.getCursor().esquerda();
			}
		});
	}

	public void direita() {
		if (navegarAbasECatalogo(1, 0)) return;

		if (navegarBotoesEdicao(1, 0)) {
			return;
		}

		if (estaNasOpcoes()) {
			return;
		}

		if (estaComSerraAberta()) {
			menuSerra.mover(1, 0);
			return;
		}

		moverCursor(() -> {
			if (bauAberto != null) {
				moverBau(1, 0);
			} else {
				inventory.getCursor().direita();
			}
		});
	}

	public void voltarOuFechar() {
        if (itemNaMao != null) {
            devolverItemNaMao();
            return;
        }
		if (estaAberto() && !focoBotoesEdicao && !focoOpcoes
				&& inventory.getCursor().getArea() == InventoryArea.CATEGORIAS) {
			alternar();
		} else {
			voltarParaCategorias();
		}
	}

	public void voltarParaCategorias() {

		if (focoBotoesEdicao) {
			moverCursor(() -> focoBotoesEdicao = false);
			return;
		}

		if (!estaAberto() || estaComBauAberto() || estaComSerraAberta()) {
			return;
		}

		InventoryCursor cursor = inventory.getCursor();

		if (estaNasOpcoes()) {
			focoOpcoes = false;
			cursor.voltarParaCategorias(inventory.getCategoriaAtual());
			Audio.tocarDirecional();
			return;
		}

		if (cursor.getArea() == InventoryArea.CATEGORIAS) {
			return;
		}

		moverCursor(() -> cursor.voltarParaCategorias(inventory.getCategoriaAtual()));
	}

	private void moverCursor(Runnable movimento) {
		Rectangle posicaoAnterior = getRetanguloCursor();
		movimento.run();
		// TOCA APENAS QUANDO A SETA MUDA DE POSIÇÃO COM O MENU ABERTO.
		if (estaAberto() && !posicaoAnterior.equals(getRetanguloCursor())) {
			Audio.tocarDirecional();
		}
	}

	public synchronized boolean solicitarAberturaBau(world.Scene cena, construcao.Bau bau) {
		if (animacaoBau != null || !bauPodeAbrir(bau)) return false;
		ticksAnimacaoBau = 0;
		bau.mostrarQuadroAbertura(0);
		animacaoBau = new AnimacaoBau(cena, bau, false);
		Audio.tocarAbrirBau();
		return true;
	}

	public boolean estaAbrindoBau() {
		AnimacaoBau animacao = animacaoBau;
		return animacao != null && !animacao.fechando();
	}

	public synchronized void cancelarAberturaBau() {
		if (animacaoBau != null && !animacaoBau.fechando()) cancelarAnimacaoBau();
	}

	public synchronized void cancelarAnimacaoBau() {
		if (animacaoBau != null) animacaoBau.bau().mostrarQuadroAbertura(-1);
		animacaoBau = null;
	}

	public synchronized void atualizarAnimacaoBau(world.Scene cenaAtual) {
		AnimacaoBau animacao = animacaoBau;
		if (animacao == null) return;
		construcao.Bau bau = animacao.bau();
		if (animacao.cena() != cenaAtual || bau.estaDestruido()
				|| (!animacao.fechando() && !bauPodeAbrir(bau))) {
			cancelarAnimacaoBau();
			return;
		}

		int quadro = ++ticksAnimacaoBau / TICKS_POR_QUADRO_BAU;
		if (quadro < construcao.Bau.QUADROS_ABERTURA) {
			if (animacao.fechando()) quadro = construcao.Bau.QUADROS_ABERTURA - 1 - quadro;
			bau.mostrarQuadroAbertura(quadro);
			return;
		}
		if (animacao.fechando()) bau.mostrarQuadroAbertura(-1);
		else abrirBau(cenaAtual, bau);
		animacaoBau = null;
	}

	private boolean bauPodeAbrir(construcao.Bau bau) {
		return bau != null && bau.estaPronta() && !bau.estaDestruido()
				&& !bau.estaQuebrando() && !bau.estaMarcadoParaDesmontar()
				&& !estaAberto() && itemNaMao == null;
	}

	private void abrirBau(world.Scene cena, construcao.Bau bau) {
		alternar();

		bauAberto = bau;
		cenaBauAberto = cena;
		focoBau = 0;
		retirarParaHotbar = false;
		slotBau = 0;
		paginaBau = 0;
		atalhoBau = 0;

		BackpackGrid mochila = inventory.getCursor().getMochila();
		mochila.setColuna(0);
		mochila.setLinha(0);

	}

	public boolean estaComBauAberto() {
		return estaAberto() && bauAberto != null;
	}

	private void confirmarNoBau() {
		BackpackGrid mochila = inventory.getCursor().getMochila();
		BauGrid grade = bauAberto.getInventarioBau();

		boolean mudou = false;

		if (focoBau == 0) {
			mudou = grade.guardarPilha(mochila, mochila.getIndice());

		} else if (focoBau == 3) {
			mudou = grade.guardarPilhaHotbar(inventory.getHotbar(), inventory.getHotbar().getIndice());

		} else if (focoBau == 2) {
			mudou = retirarParaHotbar ? grade.retirarPilhaHotbar(inventory.getHotbar(), indiceNaPaginaBau(slotBau))
					: grade.retirarPilha(mochila, indiceNaPaginaBau(slotBau));

		} else {

			switch (atalhoBau) {
			case 0:
				mudou = grade.guardarTiposExistentes(mochila);
				break;

			case 1:
				grade.organizar();
				mudou = true;
				break;

			case 2:
				mudou = grade.retirarConteudo(mochila, true);
				break;

			case 3:
				mudou = grade.retirarConteudo(mochila, false);
				break;

			case 4:
				// RESERVADO.
				break;
			}
		}

		if (mudou) {
			Audio.tocarConfirmar();
		}
	}

	public boolean estaComSerraAberta() {
		return estaAberto() && menuSerra.estaAberto();
	}

	public boolean abrirSerra(world.Scene cena, construcao.SerraCircular serra, construcao.Longarina longarina) {

		if (serra == null || !serra.estaPronta() || estaAberto()
				|| (serra.motorOperacional() && itemNaMao != null && !itemNaMao.getTipo().ehMotorDaSerra())) {

			return false;
		}

		// ABRE A MESMA PAUSA UTILIZADA PELO INVENTÁRIO E PELO BAÚ.
		alternar();

		menuSerra.abrir(cena, serra, longarina);
		Audio.tocarConfirmar();
		return true;
	}

	// ENCAMINHA A AÇÃO DE VOLTAR PARA O MENU DA SERRA.
	public void voltarNaSerra() {

		if (!estaComSerraAberta()) {
			return;
		}

		if (menuSerra.voltar()) {
			alternar();
		}
	}

	public boolean clicarMenuSerra(int x, int y) {
		if (!estaComSerraAberta()) return false;
		if (menuSerra.clicar(x, y)) alternar();
		return true;
	}

	public void soltarItemNaMaquina(int x, int y) {
		if (estaComFornalhaAberta() && !menuForja.estaAberto()) menuFornalha.soltarItem(x, y);
		if (estaComSerraAberta()) menuSerra.soltarItem(x, y);
	}

	public void moverMouseNaMaquina(int x, int y) {
		if (estaComFornalhaAberta() && !menuForja.estaAberto()) menuFornalha.moverMouse(x, y);
		if (estaComSerraAberta()) menuSerra.moverMouse(x, y);
	}

	// LOCALIZA UM SLOT DAS DUAS GRADES DO MENU DO BAÚ.
	private Rectangle getSlotGradeBau(boolean ladoBau, int indice) {
		int inicioX = ladoBau ? BAU_GRADE_X : BAU_MOCHILA_X;
		int colunas = ladoBau ? BauGrid.COLUNAS : BackpackGrid.COLUNAS;

		return new Rectangle(x + inicioX + (indice % colunas) * BAU_PASSO,
				y + BAU_GRADE_Y + (indice / colunas) * BAU_PASSO, BAU_SLOT, BAU_SLOT);
	}

	// USA AS MESMAS POSIÇÕES DO DESENHO DOS ITENS.
	private Rectangle getCursorBau() {
		BackpackGrid mochila = inventory.getCursor().getMochila();

		if (focoBau == 0) {
			int indice = mochila.getLinha() * BackpackGrid.COLUNAS + mochila.getColuna();

			return getSlotGradeBau(false, indice);
		}

		if (focoBau == 2) {
			return getSlotGradeBau(true, slotBau);
		}

		if (focoBau == 1) {
			// USA A POSIÇÃO DOS BOTÕES, SEM SELECIONAR O ÍCONE DECORATIVO.
			return new Rectangle(x + BAU_ATALHOS_X, y + BAU_ATALHOS_Y + atalhoBau * BAU_PASSO, BAU_ATALHOS_LARGURA,
					BAU_ATALHOS_ALTURA);
		}

		// REUTILIZA O MESMO RETÂNGULO DO DESENHO DA HOTBAR.
		return getSlotHotbarBau(inventory.getHotbar().getIndice());
	}

	// CENTRALIZA AS COORDENADAS DA HOTBAR PARA ITENS E SELETOR.
	private Rectangle getSlotHotbarBau(int indice) {
		return new Rectangle(x + BAU_HOTBAR_X + indice * BAU_HOTBAR_PASSO, y + BAU_HOTBAR_Y, BAU_HOTBAR_LARGURA,
				BAU_HOTBAR_ALTURA);
	}

	private int indiceNaPaginaBau(int slot) {
		return paginaBau * BauGrid.TOTAL_SLOTS + slot;
	}

	public boolean trocarPaginaBau(int direcao) {
		if (!estaComBauAberto()) return false;
		int paginas = bauAberto.getInventarioBau().capacidade() / BauGrid.TOTAL_SLOTS;
		int destino = paginaBau + direcao;
		if (destino < 0 || destino >= paginas) return false;
		paginaBau = destino;
		return true;
	}

	private void moverBau(int dx, int dy) {
		BackpackGrid mochila = inventory.getCursor().getMochila();
		Hotbar hotbar = inventory.getHotbar();

		// NAVEGA PELA HOTBAR ABAIXO DAS DUAS GRADES.
		if (focoBau == 3) {
			retirarParaHotbar = true;

			if (dx != 0) {
				hotbar.setIndice(Math.floorMod(hotbar.getIndice() + dx, inventory.getHotbar().capacidade()));
			}

			if (dy != 0) {
				int indice = hotbar.getIndice();

				if (indice < BackpackGrid.COLUNAS) {
					focoBau = 0;
					retirarParaHotbar = false;

					mochila.setColuna(indice);
					mochila.setLinha(dy < 0 ? BackpackGrid.LINHAS - 1 : 0);
				} else {
					focoBau = 2;

					int coluna = Math.min(BauGrid.COLUNAS - 1, indice - BackpackGrid.COLUNAS);

					int linha = dy < 0 ? BauGrid.LINHAS - 1 : 0;
					slotBau = linha * BauGrid.COLUNAS + coluna;
				}
			}

			return;
		}

		// A MOCHILA SE CONECTA DIRETAMENTE À GRADE DO BAÚ.
		if (focoBau == 0) {
			retirarParaHotbar = false;

			if ((dy < 0 && mochila.getLinha() == 0) || (dy > 0 && mochila.getLinha() == BackpackGrid.LINHAS - 1)) {

				hotbar.setIndice(mochila.getColuna());
				focoBau = 3;
				retirarParaHotbar = true;

			} else if (dx > 0 && mochila.getColuna() == BackpackGrid.COLUNAS - 1) {

				// CONVERTE A LINHA DA MOCHILA PARA O BOTÃO MAIS PRÓXIMO.
				focoBau = 1;
				atalhoBau = Math.max(0, Math.min(BAU_TOTAL_ATALHOS - 1, mochila.getLinha() - 1));

			} else {
				mochila.setColuna(Math.max(0, Math.min(BackpackGrid.COLUNAS - 1, mochila.getColuna() + dx)));

				mochila.setLinha(Math.max(0, Math.min(BackpackGrid.LINHAS - 1, mochila.getLinha() + dy)));
			}

			return;
		}

		// OS ATALHOS CONECTAM A MOCHILA AO BAÚ.
		if (focoBau == 1) {
			if (dx < 0) {
				// O PRIMEIRO BOTÃO CORRESPONDE À SEGUNDA LINHA DA MOCHILA.
				focoBau = 0;
				retirarParaHotbar = false;

				mochila.setColuna(BackpackGrid.COLUNAS - 1);
				mochila.setLinha(Math.min(BackpackGrid.LINHAS - 1, atalhoBau + 1));

			} else if (dx > 0) {
				// ENTRA NA LINHA DO BAÚ ALINHADA AO BOTÃO.
				focoBau = 2;

				int linhaDestino = Math.min(BauGrid.LINHAS - 1, atalhoBau + 1);

				slotBau = linhaDestino * BauGrid.COLUNAS;

			} else if (dy != 0) {
				atalhoBau = Math.max(0, Math.min(BAU_TOTAL_ATALHOS - 1, atalhoBau + dy));
			}

			return;
		}

		// NAVEGA PELOS TRINTA SLOTS DO BAÚ.
		int coluna = slotBau % BauGrid.COLUNAS;
		int linha = slotBau / BauGrid.COLUNAS;

		if ((dy < 0 && linha == 0) || (dy > 0 && linha == BauGrid.LINHAS - 1)) {
			if (trocarPaginaBau(dy)) {
				slotBau = (dy > 0 ? 0 : BauGrid.LINHAS - 1) * BauGrid.COLUNAS + coluna;
				return;
			}

			hotbar.setIndice(BackpackGrid.COLUNAS + coluna);
			focoBau = 3;
			retirarParaHotbar = true;
		} else if (dx < 0 && coluna == 0) {
			// SAI DO BAÚ E VOLTA AOS ATALHOS CENTRAIS.
			focoBau = 1;
			atalhoBau = Math.min(BAU_TOTAL_ATALHOS - 1, linha);

		} else {

			coluna = Math.max(0, Math.min(BauGrid.COLUNAS - 1, coluna + dx));

			linha = Math.max(0, Math.min(BauGrid.LINHAS - 1, linha + dy));

			slotBau = linha * BauGrid.COLUNAS + coluna;
		}
	}

	private void renderMenuBau(Graphics g) {
		construcao.Bau bauAtual = bauAberto;

		if (bauAtual == null) {
			return;
		}

		Graphics2D desenho = (Graphics2D) g.create();

		try {
			// Fundo, itens e cursor usam a mesma escala.
			double escala = Math.min(1.0, Math.min((main.Game.CANVASWIDTH - 8.0) / MENU_BAU_LARGURA,
					(main.Game.CANVASHEIGHT - 8.0) / MENU_BAU_ALTURA));

			double telaX = (main.Game.CANVASWIDTH - MENU_BAU_LARGURA * escala) / 2.0;
			double telaY = (main.Game.CANVASHEIGHT - MENU_BAU_ALTURA * escala) / 2.0;

			desenho.translate(telaX - x * escala, telaY - y * escala);
			desenho.scale(escala, escala);

			// DESENHA SOMENTE A NOVA ARTE COMPLETA DO BAÚ.
			desenho.drawImage(menuBau, x, y, null);
			desenho.setFont(FONTE_MENU);
			if (bauAtual instanceof construcao.ArmarioLivros) {
				desenho.setColor(new Color(0xd1a16a));
				desenho.fillRect(x + 214, y + 11, 23, 26);
				desenho.drawImage(construcao.ArmarioLivros.getIcone(), x + 218, y + 17, null);
				desenho.setColor(new Color(0xffe5b6));
				desenho.drawString("Armário de livros", x + 258, y + 27);
			}

			BackpackGrid mochila = inventory.getCursor().getMochila();

			// MOCHILA À ESQUERDA.
			for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {

				desenharPilhaNoSlot(desenho, mochila.getItem(i), getSlotGradeBau(false, i));
			}

			// BAÚ NO CENTRO.
			BauGrid grade = bauAtual.getInventarioBau();

			for (int i = 0; i < BauGrid.TOTAL_SLOTS; i++) {
				desenharPilhaNoSlot(desenho, grade.getItem(indiceNaPaginaBau(i)), getSlotGradeBau(true, i));
			}

			// HOTBAR ABAIXO DAS DUAS GRADES.
            inventory.getHotbar().mascarar(desenho,BAU_HOTBAR_X,BAU_HOTBAR_Y);
			for (int i = 0; i < inventory.getHotbar().capacidade(); i++) {
				// O ITEM E O SELETOR UTILIZAM EXATAMENTE A MESMA ÁREA.
				Rectangle area = getSlotHotbarBau(i);

				desenharPilhaNoSlot(desenho, inventory.getHotbar().getItem(i), area);
			}

			String[] nomes = { "Guardar tipos existentes", "Organizar por tipo", "Retirar metade", "Retirar tudo",
					"Reservado" };

			String instrucao = input.Dicas.texto(focoBau == 1 ? nomes[atalhoBau] : "J: transferir pilha");
			if (focoBau != 1 && bauAtual instanceof construcao.ArmarioLivros)
				instrucao += "   |   Livros e pergaminhos";

			// TEXTO DENTRO DO PAINEL INFERIOR DA NOVA ARTE.
			desenho.setColor(new Color(92, 51, 37));
			ItemStack destacado = switch (focoBau) {
				case 0 -> mochila.getItem(mochila.getIndice());
				case 2 -> grade.getItem(indiceNaPaginaBau(slotBau));
				case 3 -> inventory.getHotbar().getItem(inventory.getHotbar().getIndice());
				default -> null;
			};
			int paginas = grade.capacidade() / BauGrid.TOTAL_SLOTS;
			if (paginas > 1) {
				String textoPagina = (paginaBau + 1) + "/" + paginas + (input.Dicas.xbox()?"  LB / RB":"  PgUp / PgDn");
				int larguraTexto = desenho.getFontMetrics().stringWidth(textoPagina);
				desenho.setColor(new Color(0xffe5b6));
				desenho.drawString(textoPagina, x + BAU_GRADE_X + BauGrid.COLUNAS * BAU_PASSO - larguraTexto - 3, y + 34);
				desenho.setColor(new Color(92, 51, 37));
			}
			if (destacado == null) TeclasMenu.linha(desenho,instrucao, x + 12, y + 314);
			else BalaoItem.desenhar(desenho,getRetanguloCursor(),destacado,descricaoConhecida(destacado.getTipo()),null,0,0);

			Rectangle cursor = getCursorBau();

			desenho.setColor(Color.YELLOW);
			graficos.SeletorAnimado.desenhar(desenho, cursor);
		} finally {
			desenho.dispose();
		}
	}

	// DESENHA ÍCONE E QUANTIDADE DENTRO DOS LIMITES DO SLOT.
	void desenharPilhaNoSlot(Graphics g, ItemStack pilha, Rectangle area) {

		if (pilha == null) {
			return;
		}

		BufferedImage imagem = pilha.getIcone();
		boolean material = graficos.ArteForja.iconeMaterialInventario(pilha.getTipo()) != null;

		// Deixa uma margem dentro da grade e reserva a parte de baixo para a quantidade.
		boolean po = material && graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) == null;
		int larguraMaxima = po ? area.width - 2 : Math.min(area.width - 4, material || pilha.getMetaEstudo() > 0 ? 24 : 16);
		int alturaDisponivel = area.height - graficos.NumerosPixel.ALTURA - 3;
		int alturaMaxima = Math.min(alturaDisponivel, material || pilha.getMetaEstudo() > 0 ? 23 : 16);
		double escala = Math.min(1.0, Math.min((double) larguraMaxima / imagem.getWidth(),
				(double) alturaMaxima / imagem.getHeight()));

		int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
		int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));

		int iconeX = area.x + (area.width - largura) / 2;
		int iconeY = area.y + 1 + (alturaDisponivel - altura) / 2;

		graficos.SpritePixel.desenhar(g, imagem, iconeX, iconeY, largura, altura, null);
		if (pilha.getMetaEstudo() > 0) {
			Experiencia.desenharProgressoLivro(g, pilha, iconeX, iconeY + altura + 1, largura);
			return;
		}

		g.setFont(FONTE_MENU);

		graficos.NumerosPixel.desenharQuantidade(g, pilha.getQuantidade(), area.x + area.width - 2,
				area.y + area.height - 2);
	}

	private Rectangle getRetanguloAba(int indice) {
		return new Rectangle(x + POSICOES_ABAS[indice], y + TOPO_ABA, LARGURA_ABA, ALTURA_ABA);
	}
	// RETORNA O SLOT SELECIONADO NA ÁREA ATUAL.
	private int getIndiceDeArea(InventoryArea area) {
		InventoryCursor cursor = inventory.getCursor();

		switch (area) {

		case MOCHILA:
			return cursor.getMochila().getIndice();
		case HOTBAR:
			return inventory.getHotbar().getIndice();
		case LATERAL:
			return cursor.getLateral().getIndice();

		default:
			throw new IllegalArgumentException("Esta área não possui slots de itens");
		}
	}

	public boolean estaComMarceneiroAberto() {
		return estaAberto() && menuMarceneiro.estaAberto();
	}

	public boolean abrirMarceneiro(world.Scene cena, construcao.MesaMarceneiro bancada) {
		if (MenuConstrucao.CONSTRUCAO_UNIFICADA || bancada == null || !bancada.estaPronta() || bancada.estaDestruido()
				|| estaAberto() || itemNaMao != null)
			return false;
		alternar();
		menuMarceneiro.abrir(cena, bancada);
		Audio.tocarConfirmar();
		return true;
	}

	public void receberTeclaMarceneiro(int tecla) {
		if (estaComMarceneiroAberto())
			menuMarceneiro.receberTecla(tecla);
	}

	public void clicarMarceneiro(int mouseX, int mouseY) {
		if (estaComMarceneiroAberto())
			menuMarceneiro.clicar(mouseX, mouseY);
	}

	boolean iniciarProjetoManual(int receita) {
		if (!estaComPainelConstrucaoAberto() || itemNaMao != null
				|| main.Game.sceneManager == null || main.Game.construtor == null) return false;
		if (!main.Game.construtor.iniciar(main.Game.sceneManager.getCurrentScene(), receita)) return false;
		alternar();
		return true;
	}

	public boolean iniciarConstrucaoSelecionada() {
		return false;
	}

	// METODO CONFIRMAR
	public void confirmar() {

		if (focoBotoesEdicao) {
			ativarBotaoEdicao(botaoEdicaoSelecionado);
			return;
		}

		if (estaNasOpcoes()) {
			confirmarOpcao();
			return;
		}

		if (!inventory.estaAberto()) {
			return;
		}

		// ENCAMINHA J PARA O MENU DA SERRA.
		if (estaComSerraAberta()) {
			if (menuSerra.confirmar()) {
				alternar();
			}

			return;
		}

		if (bauAberto != null) {
			confirmarNoBau();
			return;
		}

		InventoryCursor cursor = inventory.getCursor();
		InventoryArea area = cursor.getArea();

		if (area == InventoryArea.CATEGORIAS) {
			InventoryCategory destino = abaDestacada();
			if (podeSelecionarAba(destino)) {
				if (destino != inventory.getCategoriaAtual()) selecionarAba(destino);
				entrarNaAba();
			}
			return;
		}
		// NÃO MOVIMENTA ITENS NA TELA DE OPÇÕES
		if (inventory.getCategoriaAtual() == InventoryCategory.OPCAO) {
			return;
		}

		// NESTA ATUALIZAÇÃO, OS DESTINOS SÃO HOTBAR E MOCHILA
		if (area != InventoryArea.HOTBAR && area != InventoryArea.MOCHILA && area != InventoryArea.LATERAL) {
			return;
		}

		int indice = getIndiceDeArea(area);
		confirmarSlot(area, indice);
	}

	void confirmarSlotMochila(int indice) {
		confirmarSlot(InventoryArea.MOCHILA, indice);
	}

	void confirmarSlotHotbar(int indice) {
		confirmarSlot(InventoryArea.HOTBAR, indice);
	}

	ItemStack getItemNaMao() {
		return itemNaMao;
	}

	ItemStack getPilhaEmEstudo() {
		return pilhaEmEstudo;
	}

	void confirmarSlotEstudoItem(InventoryArea area, int indice) {
		if (area == InventoryArea.ESTUDO_ITEM) {
			if (itemNaMao != null && pilhaEmEstudo != null) return;
			if (itemNaMao != null && areaOrigem != InventoryArea.ESTUDO_ITEM) {
				origemPilhaEmEstudo = areaOrigem;
				indiceOrigemPilhaEmEstudo = indiceOrigem;
			}
		} else {
			// Mantém o espaço de devolução livre enquanto o item estiver em estudo.
			if (pilhaEmEstudo != null && area == origemPilhaEmEstudo && indice == indiceOrigemPilhaEmEstudo) return;
			if (areaOrigem == InventoryArea.ESTUDO_ITEM && lerItem(area, indice) != null) return;
		}
		confirmarSlot(area, indice);
		if (pilhaEmEstudo == null && areaOrigem != InventoryArea.ESTUDO_ITEM) origemPilhaEmEstudo = null;
	}

	void devolverPilhaEmEstudo() {
		if (areaOrigem == InventoryArea.ESTUDO_ITEM) devolverItemNaMao();
		if (pilhaEmEstudo == null) return;
		escreverItem(origemPilhaEmEstudo, indiceOrigemPilhaEmEstudo, pilhaEmEstudo);
		pilhaEmEstudo = null;
		origemPilhaEmEstudo = null;
	}

	public void salvarPilhaEmEstudo(save.DadosSave dados) {
		if (pilhaEmEstudo == null) return;
		String slot = switch (origemPilhaEmEstudo) {
			case MOCHILA -> "mochila." + indiceOrigemPilhaEmEstudo;
			case LATERAL -> "lateral." + indiceOrigemPilhaEmEstudo;
			case HOTBAR -> indiceOrigemPilhaEmEstudo == 0
					? "lateral." + getHotbar().getEquipamentoSelecionado() : "hotbar." + indiceOrigemPilhaEmEstudo;
			default -> throw new IllegalStateException("Origem inválida para item em estudo.");
		};
		dados.item("inventario." + slot, pilhaEmEstudo);
	}

	void confirmarSlotLeitura(InventoryArea area, int indice) {
		ItemStack livroAnterior = inventory.getLivroEstudoPortatil();
		InventoryArea origem = areaOrigem;
		int indiceOrigemAnterior = indiceOrigem;
		confirmarSlot(area, indice);
		if (inventory.getLivroEstudoPortatil() != null && inventory.getLivroEstudoPortatil() != livroAnterior
				&& !(area == InventoryArea.ESTUDO && origem == InventoryArea.ESTUDO)) {
			origemLivroEstudo = area == InventoryArea.ESTUDO ? origem : area;
			indiceOrigemLivroEstudo = area == InventoryArea.ESTUDO ? indiceOrigemAnterior : indice;
		}
	}

	void devolverLivroDoEstudo() {
		devolverItemNaMao();
		ItemStack livro = inventory.getLivroEstudoPortatil();
		if (livro == null) {
			origemLivroEstudo = null;
			return;
		}
		if (origemLivroEstudo != null && lerItem(origemLivroEstudo, indiceOrigemLivroEstudo) == null) {
			escreverItem(origemLivroEstudo, indiceOrigemLivroEstudo, livro);
		} else {
			// Ao colocar um livro no estudo, pelo menos um slot do inventário fica livre.
			inventory.getHotbar().receberPilhaColetada(livro);
		}
		inventory.definirLivroEstudoPortatil(null);
		origemLivroEstudo = null;
	}

	void confirmarSlot(InventoryArea area, int indice) {
		if (!slotAceita(area, indice, itemNaMao)) return;

		if (itemNaMao == null) {
			itemNaMao = lerItem(area, indice);
			if (itemNaMao != null) {
				areaOrigem = area;
				indiceOrigem = indice;
				escreverItem(area, indice, null);
				Audio.tocarColeta();
			}
			return;
		}

		ItemStack destino = lerItem(area, indice);
		// SÓ JUNTA AS PILHAS SE AINDA HOUVER ESPAÇO NO DESTINO.
		if (area != InventoryArea.AMOLADOR && destino != null && destino.mesmoEquipamento(itemNaMao)
				&& destino.getQuantidade() < destino.getTipo().getLimitePilha()) {
			int transferir = Math.min(itemNaMao.getQuantidade(),
					destino.getTipo().getLimitePilha() - destino.getQuantidade());
			destino.setQuantidade(destino.getQuantidade() + transferir);
			int restante = itemNaMao.getQuantidade() - transferir;
			if (restante == 0) {
				itemNaMao = null;
				areaOrigem = null;
			} else {
				itemNaMao.setQuantidade(restante);
			}
			Audio.tocarColocarNoSlot();
			return;
		}

		// Só troca se for possível devolver a pilha do destino ao slot de origem.
		if (destino != null) {
			if (!slotAceita(areaOrigem, indiceOrigem, destino) || lerItem(areaOrigem, indiceOrigem) != null) return;
			escreverItem(areaOrigem, indiceOrigem, destino);
		}
		escreverItem(area, indice, itemNaMao);
		itemNaMao = null;
		areaOrigem = null;
		Audio.tocarColocarNoSlot();
	}

	ItemStack itemNoCursor() {
		return itemNaMao;
	}

	synchronized int abastecerFornalhaComCursor(construcao.Fornalha fornalha, int entrada, boolean naChuva) {
		ItemStack pilha = itemNaMao;
		int transferidos = fornalha.abastecerDoCursor(entrada, pilha, naChuva);
		if (transferidos > 0) {
			int restante = pilha.getQuantidade() - transferidos;
			if (restante > 0) pilha.setQuantidade(restante);
			else {
				itemNaMao = null;
				areaOrigem = null;
			}
		}
		return transferidos;
	}

	boolean instalarMotorComCursor(construcao.SerraCircular serra, boolean naChuva) {
		ItemStack pilha = itemNaMao;
		if (pilha == null) return false;
		if (!serra.instalarMotorDoCursor(pilha.getTipo(), naChuva, anterior -> {
			ItemStack motor = new ItemStack(anterior, 1);
			if (pilha.getQuantidade() > 1) {
				// Reserva a origem para K poder devolver os motores restantes.
				if (lerItem(areaOrigem, indiceOrigem) != null) return false;
				escreverItem(areaOrigem, indiceOrigem, pilha);
				try {
					return getHotbar().receberColeta(motor);
				} finally {
					escreverItem(areaOrigem, indiceOrigem, null);
				}
			}
			if (!slotAceita(areaOrigem, indiceOrigem, motor)) return false;
			itemNaMao = motor;
			return true;
		})) return false;
		if (pilha.getQuantidade() > 1) pilha.setQuantidade(pilha.getQuantidade() - 1);
		else if (itemNaMao == pilha) {
			itemNaMao = null;
			areaOrigem = null;
		}
		return true;
	}

	private boolean slotAceita(InventoryArea area, int indice, ItemStack item) {
		return switch (area) {
			case HOTBAR -> inventory.getHotbar().aceita(indice, item);
			case LATERAL -> inventory.getCursor().getLateral().aceita(item);
			case MOCHILA -> true;
            case ESTUDO_ITEM -> item==null || item.projeto()==null;
			case ESTUDO -> item == null || item.livroDeLeitura();
			case AMOLADOR -> objetos.Amolador.aceita(item);
			default -> false;
		};
	}

	// I: RETIRA UMA UNIDADE DO SLOT E COLOCA NA MÃO.
	public void pegarUmItem() {

		if (focoBotoesEdicao) {
			return;
		}

		// NÃO PERMITE MOVIMENTAR ITENS DO INVENTÁRIO OCULTO.
		if (estaComSerraAberta()) {
			return;
		}

		if (bauAberto != null) {
			return;
		}

		if (!inventory.estaAberto() || inventory.getCategoriaAtual() == InventoryCategory.OPCAO) {
			return;
		}

		InventoryCursor cursor = inventory.getCursor();
		InventoryArea area = cursor.getArea();

		//
		if (area != InventoryArea.MOCHILA && area != InventoryArea.HOTBAR && area != InventoryArea.LATERAL) {
			return;
		}
		int indice = getIndiceDeArea(area);
		pegarUmItem(area, indice);
	}

	void pegarUmItem(InventoryArea area, int indice) {
		ItemStack pilha = lerItem(area, indice);
		//
		if (pilha == null) {
			return;
		}

		if (itemNaMao == null) {
			itemNaMao = pilha.copiar(1);
			areaOrigem = area;
			indiceOrigem = indice;
		} else {
			if (!itemNaMao.mesmoEquipamento(pilha)
					|| itemNaMao.getQuantidade() == itemNaMao.getTipo().getLimitePilha()) {
				return;
			}
			itemNaMao.setQuantidade(itemNaMao.getQuantidade() + 1);
		}

		if (pilha.getQuantidade() == 1) {
			escreverItem(area, indice, null);
		} else {
			pilha.setQuantidade(pilha.getQuantidade() - 1);
		}
		Audio.tocarColeta();
	}

	void devolverItemNaMao() {
		if (itemNaMao == null) {
			return;
		}
		ItemStack origem = lerItem(areaOrigem, indiceOrigem);
		if (origem == null) {
			escreverItem(areaOrigem, indiceOrigem, itemNaMao);
		} else if (areaOrigem != InventoryArea.AMOLADOR && origem.mesmoEquipamento(itemNaMao)
				&& origem.getQuantidade() + itemNaMao.getQuantidade() <= origem.getTipo().getLimitePilha()) {
			origem.setQuantidade(origem.getQuantidade() + itemNaMao.getQuantidade());
		} else {
			// SEM ESPAÇO NA ORIGEM, CONSERVA A PILHA NA MÃO ATÉ REABRIR.
			return;
		}
		itemNaMao = null;
		areaOrigem = null;
		Audio.tocarColocarNoSlot();
	}

	// METODO SELECIONA UM SLOT DA HOTBAR
	public void selecionarHotbar(int indice) {
		inventory.getHotbar().selecionar(indice);
	}

	// METODO CONSULTA UMA PILHA NA HOTBAR OU NA MOCHILA
	private ItemStack lerItem(InventoryArea area, int indice) {
		switch (area) {
		case HOTBAR:
			return inventory.getHotbar().getItem(indice);
		case MOCHILA:
			return inventory.getCursor().getMochila().getItem(indice);
		case LATERAL:
			return inventory.getCursor().getLateral().getItem(indice);
		case ESTUDO:
			return inventory.getLivroEstudoPortatil();
		case ESTUDO_ITEM:
			return pilhaEmEstudo;
		case AMOLADOR:
			return menuAmolador.ferramenta();

		default:
			throw new IllegalArgumentException("esta área não armazena intes.");

		}
	}

	// METODO ALTERA UMA PILHA NA HOTBAR OU NA MOCHILA
	private void escreverItem(InventoryArea area, int indice, ItemStack item) {

		switch (area) {
		case HOTBAR:
			inventory.getHotbar().setItem(indice, item);
			break;

		case MOCHILA:
			inventory.getCursor().getMochila().setItem(indice, item);
			break;

		case LATERAL:
			inventory.getCursor().getLateral().setItem(indice, item);
			break;
		case ESTUDO:
			inventory.definirLivroEstudoPortatil(item);
			break;
		case ESTUDO_ITEM:
			pilhaEmEstudo = item;
			break;
		case AMOLADOR:
			menuAmolador.definirFerramenta(item);
			break;

		default:
			throw new IllegalArgumentException("Esta área não armazena itens.");
		}

	}

	// METODO RETORNA A POSIÇÃO DO LELETOR EM CADA ÁREA DO MENU.
	private Rectangle getRetanguloCursor() {

		if (focoBotoesEdicao) {
			return getRetanguloBotaoEdicao(botaoEdicaoSelecionado);
		}

		if (estaNasOpcoes()) {
			return getRetanguloOpcao();
		}

		if (bauAberto != null) {
			return getCursorBau();
		}

		InventoryCursor cursor = inventory.getCursor();

		switch (cursor.getArea()) {

		case HOTBAR:
			Rectangle hotbar = slotHotbarInventario(cursor.getHotbar().getIndice());
			hotbar.translate(x, y);
			return hotbar;
		case MOCHILA:
			Rectangle mochila = slotMochilaInventario(cursor.getMochila().getIndice());
			mochila.translate(x, y);
			return mochila;
		case CATALOGO:
			Rectangle item = cursor.getCatalogo().retanguloSelecionado();
			item.translate(x, y);
			return item;
		case EQUIPAMENTOS:
			return new Rectangle(x + 252 + cursor.getEquipamentos().getColuna() * 27,
					y + 39 + cursor.getEquipamentos().getLinhas() * 27, slot + 2, slot + 2);
		case LATERAL:
			LGrid lateral = cursor.getLateral();
			return new Rectangle(lateral.getLinha() == 0 ? x + 312 : x + 205 + lateral.getColuna() * 27,
					lateral.getLinha() == 0 ? y + 39 + lateral.getColuna() * 27 : y + 174, slot + 2, slot + 2);
		case DESCRICAO:
			return new Rectangle(x + 41, y + 195, 256, 67);
		case CONSTRUCOES:
			ConstructionGrid construcoes = cursor.getConstrucoes();

			return new Rectangle(x + 205 + construcoes.getColuna() * ESPACAMENTO_MOCHILA,
					y + 39 + construcoes.getLinha() * ESPACAMENTO_MOCHILA, slot + 2, slot + 2);
		case CATEGORIAS:
			return getRetanguloAba(cursor.getCategoria());
		default:
			return new Rectangle(x + 14, y + 296 + cursor.getCategoria() * ESPACAMENTO_CATEGORIA, 360, 32);

		}
	}

	public boolean clicarEdicaoBau(int mouseX, int mouseY) {
		if (!podeMostrarBotoesEdicao()) {
			return false;
		}

		for (int indice = 0; indice < 3; indice++) {
			Rectangle botao = getRetanguloBotaoEdicao(indice);

			if (botao.contains(mouseX, mouseY)) {
				ativarBotaoEdicao(indice);
				return true;
			}
		}

		return false;
	}

	// DESENHA O MENU QUANDO O INVENTÁRIO ESTÁ ABERTO.m
	public void render(Graphics g) {
		if (!estaAberto()) { entradaMenu.reiniciar(); return; }
		Object chave = estaComAmoladorAberto() ? menuAmolador
				: lojaVovoAberta ? menuLojaVovo
				: missoesAbertas ? menuMissoes
				: menuForja.estaAberto() ? menuForja
				: estaComFornalhaAberta() ? menuFornalha
				: estaComFerreiroAberto() ? menuFerreiro
				: estaComMarceneiroAberto() ? menuMarceneiro
				: estaComSerraAberta() ? menuSerra
				: bauAberto != null ? bauAberto : inventory;
		if (chave == inventory) {
			entradaMenu.reiniciar();
			renderConteudo(g);
		} else {
			entradaMenu.desenhar(g, chave, this::renderConteudo);
		}
	}

	public java.awt.Point converterMouseMenu(int mouseX, int mouseY) {
		return new java.awt.Point(mouseX - (estaAberto() ? entradaMenu.getDeslocamentoDesenhado() : 0), mouseY);
	}

	private void renderConteudo(Graphics g) {
		if (estaComAmoladorAberto()) {
			menuAmolador.render(g);
			return;
		}
		if (lojaVovoAberta) {
			menuLojaVovo.render(g);
			return;
		}
		if (missoesAbertas) {
			menuMissoes.render(g, true, true);
			return;
		}

		// COM O INVENTÁRIO FECHADO, NÃO DESENHA O MENU.
		if (!inventory.estaAberto()) {
			return;
		}

		if (bauAberto != null) {
			renderMenuBau(g);
			return;
		}

		if (menuForja.estaAberto()) {
			menuForja.render(g);
			return;
		}
		if (estaComFornalhaAberta()) {
		    menuFornalha.render(g);
		    return;
		}
		
		if (estaComFerreiroAberto()) {
			menuFerreiro.render(g);
			return;
		}

		if (estaComMarceneiroAberto()) {
			menuMarceneiro.render(g);
			return;
		}
		if (estaComSerraAberta()) {
			menuSerra.render(g);
			return;
		}

		if (inventory.getCategoriaAtual() == InventoryCategory.CONTRUIR) {
			painelConstrucao.render(g, painelConstrucaoAberto);
			desenharAbasInventario(g);
			if (!painelConstrucaoAberto) desenharAbaEmFoco(g);
			return;
		}

		if(inventory.getCategoriaAtual()==InventoryCategory.PROFISSOES){
            inventory.capitulo.profissoes.render(g,inventory.getExperiencia());
            desenharAbasInventario(g);
            return;
        }
        if (inventory.getCategoriaAtual() == InventoryCategory.MISSOES) {
			Graphics2D conteudo = recortarConteudoDasAbas(g);
			try {
				menuMissoes.render(conteudo, false, focoMissoes);
			} finally {
				conteudo.dispose();
			}
			desenharAbasInventario(g);
			if (!focoMissoes && inventory.getCursor().getArea() == InventoryArea.HOTBAR) {
				renderHotbar(g);
				desenharCursor(g);
			} else if (!focoMissoes) desenharAbaEmFoco(g);
			return;
		}
		if (inventory.getCategoriaAtual() == InventoryCategory.ESTUDOS) {
			Graphics2D conteudo = recortarConteudoDasAbas(g);
			try {
				main.Game.estudoMesa.renderAbaInventario(conteudo, inventory);
			} finally {
				conteudo.dispose();
			}
			desenharAbasInventario(g);
			if (!main.Game.estudoMesa.estaNaAbaInventario()) {
				desenharItemEmMovimento(g);
				desenharAbaEmFoco(g);
			}
			return;
		}

		if (inventory.getCategoriaAtual() == InventoryCategory.MAPA) {
			renderizarAbaMapa(g);
			desenharAbasInventario(g);
			if (inventory.getCursor().getArea() == InventoryArea.HOTBAR) {
				renderHotbar(g);
				desenharCursor(g);
			} else if (inventory.getCursor().getArea() == InventoryArea.CATEGORIAS) desenharAbaEmFoco(g);
			return;
		}

		if (inventory.getCategoriaAtual() == InventoryCategory.OPCAO) {
			desenharArteMenu(g);
			renderHotbar(g);
			if (focoOpcoes) {
				renderDescricaoOpcoes(g);
				desenharCursor(g);
			} else if (inventory.getCursor().getArea() == InventoryArea.HOTBAR) desenharCursor(g);
			else desenharAbaEmFoco(g);
			return;
		}

		desenharArteMenu(g);
		if (abaCatalogo()) {
			renderCatalogo(g);
			renderHotbar(g);
		} else {
			inventory.getExperiencia().renderInventario(g, arteExperiencia, x + 206, y + 128);
			renderMochila(g);
			renderHotbar(g);
			renderItensLateral(g);
            desenharDestaque(g);
            if(inventory.getCategoriaAtual()==InventoryCategory.MOCHILA && inventory.getCursor().getArea()!=InventoryArea.CATEGORIAS){
                Graphics dicas=g.create();
                dicas.setFont(new Font("SansSerif",Font.BOLD,11));
                dicas.setColor(MenuMissoes.TINTA);
                TeclasMenu.linha(dicas,"J  Mover    I  Pegar um    K  Voltar",x+14,y+302);
                var grade=inventory.getCursor().getMochila();
                var atual=grade.getItem(grade.getIndice());
                if(inventory.getCursor().getArea()==InventoryArea.MOCHILA && atual!=null && atual.getTipo()==items.TipoItem.MOCHILA)
                    TeclasMenu.linha(dicas,"U  Usar mochila e liberar um espaço",x+14,y+320);
                dicas.dispose();
            }
            renderDescricao(g);
        }
		// O ICON EM MOVIMENTO FICA SOBRE OS ITENS NO MENU.
		desenharItemEmMovimento(g);

		// DESENHA O CURSOR POR ÚLTIMO, ACIMA DOS ITENS.
		if (inventory.getCursor().getArea() == InventoryArea.CATEGORIAS && !focoBotoesEdicao)
			desenharAbaEmFoco(g);
		else desenharCursor(g);
	}

	private void desenharAbaEmFoco(Graphics g) {
		String nome = abaDestacada().getNome();
		inventory.getDescricao().definir(nome, "");
		Graphics texto = g.create();
		try {
			texto.setColor(new Color(92, 51, 37));
			texto.setFont(FONTE_TITULO);
			texto.drawString(nome, x + 12, y + 303);
		} finally {
			texto.dispose();
		}
	}

	private void renderCatalogo(Graphics g) {
		InventoryCursor cursor = inventory.getCursor();
		Graphics pagina = g.create();
		try {
			pagina.translate(x, y);
			CatalogoEstudos catalogo = cursor.getCatalogo();
			boolean foco = cursor.getArea() == InventoryArea.CATALOGO;
			pagina.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
			pagina.setColor(new Color(60, 40, 25));
			pagina.drawString(apenasItensEstudados ? "Itens estudados" : "Todos os itens", 398, 32);
			pagina.setFont(FONTE_MENU);
			pagina.drawRect(FILTRO_CATALOGO.x, FILTRO_CATALOGO.y, FILTRO_CATALOGO.width, FILTRO_CATALOGO.height);
			TeclasMenu.linha(pagina,apenasItensEstudados ? "U  Mostrar todos" : "U  Mostrar estudados", 399, 52);
			if (catalogo.linhas() == 0) {
				pagina.setFont(FONTE_MENU);
				pagina.drawString("Estude um item na aba Livros.", 398, 72);
			}
			catalogo.renderGrade(pagina, inventory.getExperiencia());
			if (catalogo.paginas() > 1) {
				pagina.setColor(new Color(92, 51, 37));
				pagina.setFont(FONTE_MENU);
				if (catalogo.pagina() > 0) pagina.drawString("◀", 42, 216);
				if (catalogo.pagina() + 1 < catalogo.paginas()) pagina.drawString("▶", 155, 216);
				pagina.drawString((catalogo.pagina() + 1) + " / " + catalogo.paginas(), 89, 216);
			}
			if (foco) catalogo.renderDetalhes(pagina, 12, 292, 350);
		} finally {
			pagina.dispose();
		}
	}

	private Graphics2D recortarConteudoDasAbas(Graphics g) {
		Graphics2D conteudo = (Graphics2D) g.create();
		conteudo.clipRect(x, y, LARGURA_MENU, ALTURA_MENU);
		return conteudo;
	}

	private void renderizarAbaMapa(Graphics g) {
		Graphics pagina = recortarConteudoDasAbas(g);
		try {
			graficos.SpritePixel.desenhar(pagina, menuMapa, x, y, null);
			pagina.setColor(TINTA_DETALHES_ITEM);
			pagina.setFont(FONTE_TITULO);
			pagina.drawString("Mapa do cenário", x + 40, y + 57);
			Rectangle quadro = new Rectangle(x + 40, y + 75, 298, 101);
			var cena = main.Game.sceneManager == null ? null : main.Game.sceneManager.getCurrentScene();
			if (cena != null && cena.renderizarMapaInventario(pagina, quadro)) {
				pagina.setColor(TINTA_DETALHES_ITEM);
				pagina.setFont(FONTE_MENU);
				int legendaY = quadro.y + quadro.height + 20;
				pagina.drawString("Amarelo · Sua posição", x + 40, legendaY);
				pagina.drawString("Azul · Entradas e saídas", x + 200, legendaY);
			} else {
				pagina.setFont(FONTE_MENU);
				pagina.drawString("Sem mapa neste cenário.", quadro.x + 4, quadro.y + 20);
			}
		} finally {
			pagina.dispose();
		}
	}

	private void desenharAbasInventario(Graphics g) {
		Graphics abas = g.create();
		try {
			// A faixa inclui a aba amarela reservada e todos os ícones originais.
			abas.drawImage(abasOriginais, x, y + TOPO_ABA, null);
            var profissao=getRetanguloAba(InventoryCategory.PROFISSOES.ordinal());
            abas.drawImage(items.TipoItem.MACHADO.getSprite(),profissao.x+4,profissao.y+4,20,20,null);
			InventoryCategory selecionada = inventory.getCursor().getArea() == InventoryArea.CATEGORIAS
					? abaDestacada() : inventory.getCategoriaAtual();
			graficos.SeletorAnimado.desenhar(abas, getRetanguloAba(selecionada.ordinal()), Color.YELLOW);
			if(inventory.jornada().livroPendente()!=null){
                Rectangle livros=getRetanguloAba(InventoryCategory.ESTUDOS.ordinal());
                MenuMissoes.desenharExclamacao(abas,livros.x+livros.width-13,livros.y+1);
            }
            if (inventory.jornada().pronta(main.Game.player)) {
                Rectangle missoes = getRetanguloAba(InventoryCategory.MISSOES.ordinal());
				MenuMissoes.desenharExclamacao(abas, missoes.x + missoes.width - 13, missoes.y + 1);
			}
		} finally {
			abas.dispose();
		}
	}
	// RENDERIZA AS CONTRUÇOES
	private void renderConstrucoes(Graphics g) {

		ConstructionGrid grade = inventory.getCursor().getConstrucoes();

		Graphics desenho = g.create();

		try {
			desenho.setFont(FONTE_MENU);

			for (int i = 0; i < ConstructionGrid.TOTAL_SLOTS; i++) {
				String receita = grade.getReceita(i);

				if (receita == null) {
					continue;
				}

				int coluna = i % ConstructionGrid.COLUNAS;
				int linha = i / ConstructionGrid.COLUNAS;

				int px = x + 205 + coluna * ESPACAMENTO_MOCHILA;
				int py = y + 39 + linha * ESPACAMENTO_MOCHILA;

				BufferedImage icone = grade.getIcone(i);

				if (icone != null) {
					boolean disponivel = inventory.temMateriais(grade.getMateriais(i));

					Graphics2D imagem = (Graphics2D) desenho.create();

					try {
						imagem.setComposite(
								AlphaComposite.getInstance(AlphaComposite.SRC_OVER, disponivel ? 1.0f : 0.30f));

						MenuMissoes.desenharImagem(imagem,icone,px+2,py+2,24,19);

					} finally {
						imagem.dispose();
					}
				}

			}

			if (inventory.getCursor().getArea() == InventoryArea.CONSTRUCOES) {
				BufferedImage previa = grade.getPreviaSelecionada();

				if (previa != null) {
					// ÁREA INTERNA DO PAINEL CLARO À DIREITA.
					int painelX = x + 402;
					int painelY = y + 10;
					int painelLargura = 148;
					int painelAltura = 270;

					// CENTRALIZA SEM ALTERAR O TAMANHO DA IMAGEM.
					int previaX = painelX + (painelLargura - previa.getWidth()) / 2;
					int previaY = painelY + (painelAltura - previa.getHeight()) / 2 - 100;

					desenho.drawImage(previa, previaX, previaY, null);

					ItemStack[] custo = grade.getMateriaisSelecionados();

					if (custo != null) {
						int materialY = previaY + previa.getHeight() + 10;

						desenho.setFont(FONTE_MENU);

						for (ItemStack material : custo) {
							int disponivel = inventory.contarMaterial(material.getTipo());
							int necessario = material.getQuantidade();

							desenho.setColor(
									disponivel >= necessario ? new Color(45, 100, 45) : new Color(150, 45, 35));
							desenho.drawImage(material.getTipo().getSprite(), painelX + 4, materialY, 16, 16, null);
							desenho.drawString(material.getNome(), painelX + 26, materialY + 8);
							graficos.NumerosPixel.desenharTexto(desenho, disponivel + "/" + necessario, painelX + 26,
									materialY + 19);
							materialY += 22;
						}
					}

				}
			}

		} finally {
			desenho.dispose();
		}
	}

	// DESCRIÇÃO DO SLOT SOB O CURSOR, SEM USAR O ITEM CARREGADO NA MÃO.
	private void renderDescricao(Graphics g) {
		if (focoBotoesEdicao) {
			renderDescricaoBotoesEdicao(g);
			return;
		}

		ItemDescription descricao = inventory.getDescricao();
		descricao.limpar();

		if (inventory.getCategoriaAtual() == InventoryCategory.OPCAO) {
			renderDescricaoOpcoes(g);
			return;
		}

		InventoryArea area = inventory.getCursor().getArea();

		// MOSTRA A DESCRIÇÃO DA RECEITA SELECIONADA.
		if (area == InventoryArea.CONSTRUCOES) {
			ConstructionGrid grade = inventory.getCursor().getConstrucoes();

			String receita = grade.getReceitaSelecionada();

			if (receita == null) {
				return;
			}

			// A LONGARINA OCUPA O ÍNDICE 1 DA GRADE DE RECEITAS.
			boolean longarinaSelecionada = grade.getIndice() == 1;
			boolean fornalhaSelecionada = grade.getIdConstrutorSelecionado() == construcao.Fornalha.RECEITA_CONSTRUTOR;

			String informacao = "";

			if (longarinaSelecionada) {
				informacao = "Armazena até " + construcao.Longarina.CAPACIDADE + " troncos.";
			}
			if (fornalhaSelecionada) informacao = "Precisa ser acesa com pederneira para produzir.";

			descricao.definir(receita, informacao);

			Graphics texto = g.create();

			try {
				int px = x + 12;
				int py = y + 296;
				int largura = 360;

				// LIMITA O DESENHO À ÁREA DE DESCRIÇÃO DO LIVRO.
				texto.clipRect(px, py, largura, 39);
				texto.setColor(new Color(92, 51, 37));

				// NOME DA CONSTRUÇÃO.
				texto.setFont(FONTE_MENU);

				texto.drawString(descricao.getNome(), px, py + 9);
				if (fornalhaSelecionada) texto.drawString(informacao, px, py + 23);

				if (longarinaSelecionada) {
					// MOSTRA O TRONCO GRANDE AO LADO DA INFORMAÇÃO.
					texto.drawImage(iconeTroncoGrande, px, py + 13, 43, 16, null);

					texto.setFont(FONTE_MENU);

					// CAPACIDADE DE ARMAZENAMENTO DA LONGARINA.
					graficos.NumerosPixel.desenharTexto(texto, descricao.getDescricao(), px + 51, py + 20);

					// EXPLICA A FINALIDADE DOS TRONCOS ARMAZENADOS.
					texto.drawString("Madeira guardada para corte.", px + 51, py + 30);
				}
			} finally {
				texto.dispose();
			}

			return;
		}

		if (area != InventoryArea.MOCHILA && area != InventoryArea.HOTBAR && area != InventoryArea.LATERAL)
			return;
		ItemStack item = lerItem(area, getIndiceDeArea(area));

		if (item == null)
			return;

		items.TipoItem tipo = item.getTipo();
		descricao.definir(item.getNome(), descricaoConhecida(tipo));
		BalaoItem.desenhar(g,getRetanguloCursor(),item,descricao.getDescricao(),null,0,0);
	}

	static String descricaoConhecida(items.TipoItem tipo) {
        if(tipo==items.TipoItem.MOCHILA)return "Mochila nova • +1 espaço na barra.";
        var menu=main.Game.inventoryMenuAtivo;
        return menu!=null && menu.getInventory().getExperiencia().estudoItemConcluido(tipo)
                ? tipo.getDescricao() : "Item precisa ser estudado. ???????";
    }

    static void desenharDescricaoItem(Graphics g, items.TipoItem tipo, String descricao, int px, int py) {
		desenharDescricaoItem(g, tipo, descricao, px, py, 344);
	}

	static void desenharDescricaoItem(Graphics g, items.TipoItem tipo, String descricao,
			int px, int py, int largura) {
		desenharDescricaoItem(g, tipo.getNome(), descricao, px, py, largura);
	}

	static void desenharDescricaoItem(Graphics g, String nome, String descricao,
			int px, int py, int largura) {
		Graphics texto = g.create();

		try {
			texto.clipRect(px, py, largura, 39);
			texto.setColor(TINTA_DETALHES_ITEM);
			texto.setFont(FONTE_TITULO);
			int baseTitulo = py + 11;
			texto.drawString(nome, px, baseTitulo);
			texto.drawLine(px, baseTitulo + 3, px + largura - 1, baseTitulo + 3);
			texto.setFont(FONTE_DETALHES_ITEM);
			var metricas = texto.getFontMetrics();
			String linha = "";
			int linhaY = baseTitulo + 13;

			for (String palavra : descricao.split("\\s+")) {
				String tentativa = linha.isEmpty() ? palavra : linha + " " + palavra;
				if (!linha.isEmpty() && metricas.stringWidth(tentativa) > largura) {
					texto.drawString(linha, px, linhaY);
					linhaY += ESPACAMENTO_DETALHES_ITEM;
					linha = palavra;
				} else {
					linha = tentativa;
				}
			}
			texto.drawString(linha, px, linhaY);
		} finally {
			texto.dispose();
		}
	}

	private void desenharArteMenu(Graphics g) {
		BufferedImage arte = switch (inventory.getCategoriaAtual()) {
		case CRIAR -> menuCatalogo;
		case OPCAO -> menuOpcoes;
		default -> menu;
		};

		Graphics2D conteudo = recortarConteudoDasAbas(g);
		try {
			graficos.SpritePixel.desenhar(conteudo, arte, x, y, null);
		} finally {
			conteudo.dispose();
		}
		desenharAbasInventario(g);
	}

	// DESENHA UM ÍCONE E SUA QUANTIDADE
	private void desenharPilha(Graphics g, ItemStack pilha, int px, int py, int tamanho) {

		if (pilha == null) {
			return;
		}

		// USA A FONTE ÚNICA PARA MEDIR E DESENHAR A QUANTIDADE.
		g.setFont(FONTE_MENU);

		if (pilha.getTipo() == items.TipoItem.TABUA || pilha.getMetaEstudo() > 0
				|| graficos.ArteForja.iconeMaterialInventario(pilha.getTipo()) != null) {
			BufferedImage imagem = pilha.getIcone();

			// CENTRALIZA O SPRITE NO TAMANHO ORIGINAL.
			int imagemX = px + (tamanho - imagem.getWidth()) / 2;
			boolean lingote = graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) != null;
			int imagemY = py + (lingote ? tamanho - imagem.getHeight() : (tamanho - imagem.getHeight()) / 2);

			graficos.SpritePixel.desenhar(g, imagem, imagemX, imagemY, null);
		} else {
			// PRESERVA O TAMANHO ATUAL DOS OUTROS ÍCONES.
			MenuMissoes.desenharImagem(g,pilha.getIcone(),px,py,tamanho,tamanho);
		}

		if (pilha.getMetaEstudo() > 0)
			Experiencia.desenharProgressoLivro(g, pilha, px, py + tamanho + 1, tamanho);
		else
			graficos.NumerosPixel.desenharQuantidade(g, pilha.getQuantidade(), px + tamanho, py + 25);

	}

	public void reiniciarPartida() {
		menuAmolador.fechar();

		menuMarceneiro.fechar();
		menuFerreiro.fechar();
		menuForja.fechar();
		menuFornalha.fechar();
		painelConstrucaoAberto = false;
		focoBotoesEdicao = false;
		botaoEdicaoSelecionado = 0;
		menuSerra.fechar();

		inventory = new Inventory();
		painelConstrucao.reiniciar();
		menuMissoes = new MenuMissoes(inventory);
		missoesAbertas = focoMissoes = lojaVovoAberta = false;
        soltarVenda();
		menuSerra = new MenuSerraCircular(this);

		indiceHotbarCenario = inventory.getHotbar().getIndice();

		itemNaMao = null;
		areaOrigem = null;
		indiceOrigem = 0;

		cancelarAnimacaoBau();
		if (bauAberto != null) bauAberto.mostrarQuadroAbertura(-1);
		bauAberto = null;
		cenaBauAberto = null;
		focoBau = 0;
		slotBau = 0;
		paginaBau = 0;
		atalhoBau = 0;
		retirarParaHotbar = false;

		focoOpcoes = false;
		opcaoSelecionada = 0;

		mensagemSave = "Salve a partida neste local.";
		mostrarAvisoSaveAte = 0;
	}

	// DESENHA A PILHA MAIOR, ACOMPANHANDO O SELETOR.
	private void desenharItemEmMovimento(Graphics g) {
		desenharItemEmMovimento(g, getRetanguloCursor());
	}

	void desenharItemEmMovimento(Graphics g, Rectangle seletor) {
		if (itemNaMao == null) {
			return;
		}

		ItemStack pilha = itemNaMao;

		BufferedImage material = graficos.ArteForja.iconeMaterialInventario(pilha.getTipo());
		int tamanho = 24;
		if (material != null) {
			boolean lingote = graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) != null;
			tamanho = lingote ? 28 : Math.max(28, material.getWidth());
		}

		// CENTRALIZA O ÍCONE ABAIXO DO SELETOR.
		int px = seletor.x + (seletor.width - tamanho) / 2 + 10;
		int py = seletor.y + seletor.height - 8;

		Font fonteOriginal = g.getFont(); // GUARDA A FONTE ATUAL
		g.setFont(FONTE_MENU);// FONTE ÚNICA DA QUANTIDADE.

		// IMPEDE QUE O ÍCONE SEJA CORTADO PELA BORDA DA TELA.
		// NA HOTBAR, ELE SOBE UM POUCO POR FALTA DE ESPAÇO ABAIXO.
		px = Math.max(0, Math.min(px, main.Game.CANVASWIDTH - tamanho - 2));
		py = Math.max(0, Math.min(py, main.Game.CANVASHEIGHT - tamanho - 2));

		desenharPilha(g, pilha, px, py, tamanho);
		g.setFont(fonteOriginal);
	}

	// DESENHA AS PILHAS ENPILHADAS NA MOCHILA
	private void renderMochila(Graphics g) {

		BackpackGrid mochila = inventory.getCursor().getMochila();

		for (int i = 0; i < BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {

			ItemStack pilha = mochila.getItem(i);

			if (pilha == null) {
				continue;
			}

			Rectangle area = slotMochilaInventario(i);
			desenharItemMochila(g, pilha, x + area.x, y + area.y);
		}

	}

	void desenharItemMochila(Graphics g, ItemStack pilha, int px, int py) {
		if (pilha == null) return;
		desenharItemMochila(g, pilha, px, py, pilha.getQuantidade(), 0);
	}

	static void desenharItemMochila(Graphics g, ItemStack pilha, int px, int py, int quantidade, int salto) {
		if (pilha == null || quantidade <= 0) return;
		if (pilha.getMetaEstudo() > 0) {
			BufferedImage imagem = pilha.getIcone();
			int imagemX = px + (ESPACAMENTO_MOCHILA - imagem.getWidth()) / 2;
			int imagemY = py + (ESPACAMENTO_MOCHILA - imagem.getHeight()) / 2 - 2 - salto;
			graficos.SpritePixel.desenhar(g, imagem, imagemX, imagemY, null);
			Experiencia.desenharProgressoLivro(g, pilha, imagemX, imagemY + imagem.getHeight() + 1, imagem.getWidth());
		} else {
			BufferedImage imagem = pilha.tochaApagada() ? graficos.ArteTocha.ICONE_APAGADO : pilha.getIcone();
			boolean lingote = graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) != null;
			boolean material = graficos.ArteForja.iconeMaterialInventario(pilha.getTipo()) != null;
			double escala = material ? 1.0 : Math.min(1.0, 20.0 / Math.max(imagem.getWidth(), imagem.getHeight()));
			int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
			int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
			graficos.SpritePixel.desenhar(g, imagem, px + (ESPACAMENTO_MOCHILA - largura) / 2,
					py + (lingote ? Math.max(0, ESPACAMENTO_MOCHILA - 1 - altura) : (ESPACAMENTO_MOCHILA - altura) / 2 - 1) - salto, largura, altura, null);
			if (!pilha.getTipo().ehEquipamentoForjavel()) graficos.NumerosPixel.desenharQuantidade(g, quantidade, px + 26, py + 25);
		}
	}

	// DESENHA SOMENTE OS ITENS; OS SLOTS JÁ FAZEM PARTE DA ARTE DO MENU.
	private record Destaque(ItemStack item, Rectangle slot) {}
    private volatile boolean avisoPresente;
    public void avisarPresente() { avisoPresente=true; }
    private Destaque destaque;
    private int tempoLuz;

    private Rectangle slotLateral(int i) {
        return new Rectangle(i < 5 ? 312 : 205+(i-5)*ESPACAMENTO_MOCHILA,
                i < 5 ? 39+i*ESPACAMENTO_MOCHILA : 174, ESPACAMENTO_MOCHILA, ESPACAMENTO_MOCHILA);
    }

    private Destaque proximaFerramenta() {
        var cursor = inventory.getCursor();
        for (int i=0; i<cursor.getLateral().TOTAL_SLOT; i++) {
            var item = cursor.getLateral().getItem(i);
            if (item!=null && item.ferramentaNova()) return new Destaque(item,slotLateral(i));
        }
        for (int i=1; i<inventory.getHotbar().capacidade(); i++) {
            var item = getHotbar().getItem(i);
            if (item!=null && item.ferramentaNova()) return new Destaque(item,slotHotbarInventario(i));
        }
        for (int i=0; i<BackpackGrid.COLUNAS*BackpackGrid.LINHAS; i++) {
            var item = cursor.getMochila().getItem(i);
            if (item!=null && item.ferramentaNova()) return new Destaque(item,slotMochilaInventario(i));
        }
        return null;
    }

    private void atualizarDestaque() {
        if (podeMostrarBotoesEdicao()) avisoPresente=false;
        var novo = podeMostrarBotoesEdicao() && !lojaVovoAberta && !missoesAbertas && !estaComAmoladorAberto()
                ? proximaFerramenta() : null;
        if (!java.util.Objects.equals(novo,destaque)) tempoLuz=0;
        destaque=novo;
        if (novo==null) return;
        if (++tempoLuz==38) Audio.tocarConcluirFabricacao();
        if (tempoLuz>=88) {
            novo.item().definirFerramentaNova(false);
            destaque=null;
        }
    }

    private void desenharDestaque(Graphics g) {
        var alvo=destaque;
        if (alvo==null) return;
        Rectangle origem=slotHotbarInventario(0);
        int dx=x+(int)alvo.slot().getCenterX(), dy=y+(int)alvo.slot().getCenterY();
        if (tempoLuz<38) {
            for (int i=12; i>=0; i--) {
                double t=Math.max(0,tempoLuz-i)/38.0;
                int px=(int)Math.round(dx+(1-t)*(x+origem.getCenterX()-dx));
                int py=(int)Math.round(dy+(1-t)*(y+origem.getCenterY()-dy)-58*Math.sin(Math.PI*t));
                int r=4-i/4;
                g.setColor(new java.awt.Color(255,196,48,218-16*i));
                g.fillOval(px-r,py-r,2*r,2*r);
                if(i==0) {
                    graficos.BrilhoPremio.desenhar(g,px,py,11);
                    g.setColor(java.awt.Color.WHITE);
                    g.fillRect(px-6,py-1,13,3);
                    g.fillRect(px-1,py-6,3,13);
                }
            }
        } else {
            int raio=16+(int)(4*Math.cos((tempoLuz-38)*.27));
            graficos.BrilhoPremio.desenhar(g,dx,dy,raio);
            g.setColor(new java.awt.Color(255,242,121));
            g.drawRect(dx-13,dy-13,26,26);
            g.drawImage(alvo.item().getIcone(),dx-8,dy-9,16,16,null);
        }
    }

    private void renderItensLateral(Graphics g) {
		LGrid lateral = inventory.getCursor().getLateral();
		Graphics desenho = g.create();
		try {
			desenho.setFont(FONTE_MENU);
			for (int i = 0; i < lateral.TOTAL_SLOT; i++) {
				ItemStack pilha = lateral.getItem(i);
				if (pilha == null)
					continue;
				Rectangle slot = slotLateral(i);
                int px = x+slot.x, py = y+slot.y;
				desenho.drawImage(pilha.getIcone(), px + 6, py + 4, 16, 16, null);
				if (pilha.getQuantidade() > 1) {
					graficos.NumerosPixel.desenharQuantidade(desenho, pilha.getQuantidade(), px + 25, py + 24);
				}
			}
		} finally {
			desenho.dispose();
		}
	}

	// DESENHA OS ITENS DA HOTBAR DENTRO DO INVENTÁRIO.
	public void renderHotbarCenario(Graphics g) {
		getHotbar().render(g);
	}

	public void renderIndicadores(Graphics g) {
		int vida = main.Game.player == null ? entidades.Player.VIDA_MAXIMA : main.Game.player.getVida();
		int x = 8, y = Hotbar.Y_CENARIO;
		int passo = CORACAO.getWidth() + 2;
		int pontos = entidades.Player.VIDA_POR_CORACAO;
		for (int i = 0; i < entidades.Player.CORACOES; i++) {
			int px = x + i * passo;
			int restante = Math.clamp(vida - i * pontos, 0, pontos);
			if (restante < pontos) g.drawImage(CORACAO_VAZIO, px, y, null);
			int largura = Math.round(CORACAO.getWidth() * restante / (float) pontos);
			int altura = CORACAO.getHeight();
			if (largura > 0) g.drawImage(CORACAO, px, y, px + largura, y + altura, 0, 0, largura, altura, null);
		}
		inventory.getExperiencia().renderHud(g, arteExperienciaHud, x, y + CORACAO.getHeight() + 3,
				passo * entidades.Player.CORACOES - 2);
	}

	public void renderHotbar(Graphics g) {
        getHotbar().mascarar(g,x+HOTBAR_X,y+HOTBAR_Y);

		// ACESSA A MESMA HOTBAR UTILIZADA NO CENÁRIO 2D.
		Hotbar hotbar = inventory.getHotbar();

		for (int i = 0; i < inventory.getHotbar().capacidade(); i++) {

			ItemStack pilha = hotbar.getItem(i);

			if (pilha == null) {
				continue;
			}

			// MANTÉM O ALINHAMENTO COM A ARTE DO INVENTARIO
			Rectangle area = slotHotbarInventario(i);
			desenharItemHotbar(g, pilha, x + area.x, y + area.y);
		}

	}

	void desenharItemHotbar(Graphics g, ItemStack pilha, int px, int py) {
		if (pilha == null) return;
		desenharItemHotbar(g, pilha, px, py, pilha.getQuantidade(), 0);
	}

	void desenharItemHotbar(Graphics g, ItemStack pilha, int px, int py, int quantidade, int salto) {
		if (pilha == null || quantidade <= 0) return;
		BufferedImage imagem = pilha.tochaApagada() ? graficos.ArteTocha.ICONE_APAGADO : pilha.getIcone();
		int ajusteLivro = pilha.getMetaEstudo() > 0 ? 1 : 0;
		boolean lingote = graficos.ArteForja.iconeLingoteInventario(pilha.getTipo()) != null;
		int imagemY = py + (lingote ? Math.max(0, 26 - imagem.getHeight()) : 2 + (24 - imagem.getHeight()) / 2) - ajusteLivro - salto;
		int imagemX = px + (32 - imagem.getWidth()) / 2 - ajusteLivro;
		graficos.SpritePixel.desenhar(g, imagem, imagemX, imagemY, null);
		if (pilha.getMetaEstudo() > 0)
			Experiencia.desenharProgressoLivro(g, pilha, imagemX, imagemY + imagem.getHeight() + 1, imagem.getWidth());
		else if (!pilha.getTipo().ehEquipamentoForjavel())
			graficos.NumerosPixel.desenharQuantidade(g, quantidade, px + 28, py + 28);
	}

	// =====================================================
	// CURSOR
	// =====================================================
	private void desenharCursor(Graphics g) {
		graficos.SeletorAnimado.desenhar(g, getRetanguloCursor());
	}

	// GET AND SETER
	// RETORNA O ITEM QUE O JOGADOR ESTA SEGURANDO
	public ItemStack getItemSelecionado() {
		return inventory.getHotbar().getItemSelecionado();
	}


	// RETORNA A HOTBAR PARA SER USADA PELOS CENARIOS
	public Hotbar getHotbar() {
		return inventory.getHotbar();
	}

	public boolean estaMovendoLampiao() {
		return itemNaMao != null && itemNaMao.getTipo() == items.TipoItem.LAMPIAO;
	}

	public Inventory getInventory() {
		return inventory;
	}
}



