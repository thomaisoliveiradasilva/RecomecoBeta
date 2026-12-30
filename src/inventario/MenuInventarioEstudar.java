package inventario;

import java.awt.Graphics;
import java.awt.Color;
import java.awt.Font;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import construcao.MesaEstudos;
import graficos.Spritsheet;
import main.Game;
import items.TipoItem;
import world.Scene;

public final class MenuInventarioEstudar {

	private static final int TOTAL_FRAMES = 5;
	private static final int TEMPO_POR_FRAME = 8;

	// Coordenadas dentro do sprite da mesa, sem WORLD_SCALE.
	private static final int CENTRO_CADEIRA_X = 23;
	private static final int BASE_CADEIRA_Y = 32;

	private static final Spritsheet FOLHA_MENU = Spritsheet.inventario();
	private static final BufferedImage LIVRO_NO_ENCAIXE =
			new Spritsheet("/res/items/livro-marceneiro.png").getSprite(0, 0, 32, 32);
	private final BufferedImage imagemMenu = FOLHA_MENU.getSprite(1120, 0, 560, 336);
	private final BufferedImage imagemEstudar = FOLHA_MENU.getSprite(1680, 0, 560, 336);
	private static final Rectangle BARRA_RESERVA_XP = new Rectangle(232, 65, 106, 7);
	private static final int CONTADOR_RESERVA_X = 207, LARGURA_CONTADOR_RESERVA = 18;
	private static final int NIVEL_Y = 218;
	private static final int PASSO_NIVEL = 23;
	private static final Rectangle BARRA_LEITURA = new Rectangle(246, 101, 47, 8);
	private static final Rectangle SLOT_ESTUDO = new Rectangle(208, 89, 32, 32);
	private static final int TABULEIRO_X = 402, TABULEIRO_Y = 65;
	private static final int SLOTS_MOCHILA = BackpackGrid.COLUNAS * BackpackGrid.LINHAS;
	private static final String[] ABAS = {"Ler", "Estudar", "Enigma"};
	private static final String[] RECEITAS_PRIMEIRO_VOLUME = {
			"Bancada do marceneiro", "Armário de livros", "Bloco de madeira"
	};
	static final boolean EXIGIR_LEITURA_PARA_RECEITAS = false;
	private static final int CENTRO_ESTUDO = 269;
	private static final Rectangle BOTAO_ESTUDO = new Rectangle(199, 163, 140, 17);
	private static final int BRILHO_NIVEL_TICKS = 12;
	private static final int BRILHOS_NIVEL = 5;
	private static final int COMETA_XP_TICKS = 18;
	private static final int IMPACTO_XP_TICKS = 8;
	private static final int TICKS_POR_SEGUNDO = engine.GameLoop.FREQUENCIA;
	private static final int ACELERACAO_XP_TICKS = 2 * TICKS_POR_SEGUNDO;
	private static final int XP_POR_SEGUNDO_INICIAL = 240;
	private static final int XP_POR_SEGUNDO_MAXIMO = 720;
	private static final Color TINTA = new Color(0x412b21);
	private int aba;
    private static final int DURACAO_PROJETO=90;
    private int leituraProjeto;
    private final EstanteProjetos estante = new EstanteProjetos();

    synchronized void mostrarLivroAprendido(Missao livro) {
        focoAbas=false;
        focoSlotEstudo=true;
        estante.receber(livro);
    }

    private Missao projetoNoSlot() {
        return leituraPortatil && aba==0 && livroSelecionado!=null ? livroSelecionado.projeto() : null;
    }

    private int abaApontada;
	private boolean focoAbas;
	private boolean focoHotbar;
	private int slotMochila;
	private ItemStack livroSelecionado;
	private java.awt.Point mouseLivro;
	private boolean focoSlotEstudo;
	private int slotHotbar;
	private boolean transferindo;
	private boolean estudandoComMouse;
	private int ticksTransferenciaXp;
	private int saldoTransferenciaXp;
	private TipoItem itemEstudado;
    private int destaqueEstudo;
	private int cometaXp;
	private int impactoXp;
	private int comemoracaoNivel;
	private boolean mostrandoResultado;
	private int nivelAntesDaLeitura;
	private EnigmaEstudos enigma;
	private boolean focoEnigma;

	private final BufferedImage[] sentar = new BufferedImage[TOTAL_FRAMES];

	private record Pedido(MesaEstudos mesa, Scene cena, int slot) {
	}

	private volatile Pedido pedido;
	private volatile boolean ativo;
	private volatile boolean fecharSolicitado;

	private MesaEstudos mesa;
	private boolean leituraPortatil;
	private Scene cena;
	private boolean menuAberto;
	private int frame;
	private int tempo;

	public boolean estaAtivo() {
		return ativo;
	}

	public boolean estaNaAbaInventario() {
		return ativo && leituraPortatil && Game.inventoryMenuAtivo != null && Game.inventoryMenuAtivo.estaAberto();
	}

	synchronized void sairDaAbaInventario() {
		if (estaNaAbaInventario()) fechar();
	}

	// O teclado solicita; o tick do jogo inicia a animação.
	public synchronized boolean solicitar(MesaEstudos mesa, Scene cena) {

		if (ativo || mesa == null || !mesa.estaPronta()) {
			return false;
		}

		pedido = new Pedido(mesa, cena, inventario().getHotbar().getIndice());
		ativo = true;
		audios.Audio.tocarConfirmar();
		return true;
	}

	record PosicaoLeitura(int aba, int abaApontada, int mochila, int hotbar,
			boolean focoAbas, boolean focoSlot, boolean focoHotbar) {}

	synchronized PosicaoLeitura posicaoLeitura() {
		return estaNaAbaInventario() ? new PosicaoLeitura(aba, abaApontada, slotMochila, slotHotbar,
				focoAbas, focoSlotEstudo, focoHotbar) : null;
	}

	synchronized void retomarLeituraPortatil(Scene cena, PosicaoLeitura posicao) {
		if (!solicitarLeituraPortatil(cena)) return;
		aba = posicao.aba();
		abaApontada = posicao.abaApontada();
		slotMochila = posicao.mochila();
		slotHotbar = posicao.hotbar();
		focoAbas = posicao.focoAbas();
		focoSlotEstudo = posicao.focoSlot();
		focoHotbar = posicao.focoHotbar();
	}

	public synchronized boolean solicitarLeituraPortatil(Scene cena) {
		if (ativo || cena == null) return false;
		Hotbar hotbar = inventario().getHotbar();
		int slot = hotbar.getIndice();
		leituraPortatil = true;
        inventario().jornada().entregarLivrosAntigos(inventario().getHotbar());
		pedido = new Pedido(null, cena, slot);
		ativo = true;
		audios.Audio.tocarConfirmar();
		return true;
	}

	public void solicitarFechar() {
		fecharSolicitado = true;
	}

	public synchronized void pararTransferenciaXp() {
		transferindo = false;
		estudandoComMouse = false;
		ticksTransferenciaXp = 0;
		saldoTransferenciaXp = 0;
	}

	public synchronized void soltarMouse() {
		if (estudandoComMouse) pararTransferenciaXp();
	}

	public synchronized void soltarTeclaEstudo() {
		if (!estudandoComMouse) pararTransferenciaXp();
	}

	public synchronized void tick() {
        estante.tick();
        if (destaqueEstudo>0) destaqueEstudo--;
		if (fecharSolicitado) {
			fechar();
			return;
		}

		Pedido inicio = pedido;

		if (inicio != null) {
			pedido = null;

			mesa = inicio.mesa();
			if (!leituraPortatil || !focoHotbar) slotHotbar = inicio.slot();
			cena = inicio.cena();

			if (Game.sceneManager.getCurrentScene() != cena) {
				fechar();
				return;
			}
			if (!leituraPortatil) {
				inventario().guardarLivroEstudo(slotHotbar);
				ItemStack livro = encontrarLivro();
				if (livro != null) prepararLivro(livro);
			}
			if (leituraPortatil) {
				menuAberto = true;
			} else {
				for (int i = 0; i < TOTAL_FRAMES; i++) {
					sentar[i] = Game.sprite.getSprite(400 + i * 16, 64, 16, 32);
				}
				frame = 0;
				tempo = 0;
				menuAberto = false;
			}

			Game.player.iniciarIdleAoEntrar();
		}

		if (!ativo) {
			return;
		}

		if (Game.sceneManager.getCurrentScene() != cena || !leituraPortatil && (!mesa.estaPronta() || mesa.estaDestruido())) {

			fechar();
			return;
		}

		if (menuAberto) atualizarLuzXp();
        if(menuAberto && projetoNoSlot()!=null){
            if (leituraProjeto>0) emitirLuzXp();
            if(leituraProjeto>0 && ++leituraProjeto>=DURACAO_PROJETO){
                var livro=projetoNoSlot();
                fechar();
                Game.inventoryMenuAtivo.abrirProjetoLido(livro);
            }
            return;
        }

        if (menuAberto) {
            atualizarEstudo();
			return;
		}

		tempo++;

		if (tempo >= TEMPO_POR_FRAME) {
			tempo = 0;

			if (frame < TOTAL_FRAMES - 1) {
				frame++;
			} else {
				// O último frame também permanece por 8 ticks.
				audios.Audio.tocarSentarCadeira();
				menuAberto = true;
			}
		}
	}

	private static Inventory inventario() {
		return Game.inventoryMenuAtivo.getInventory();
	}

	private static Experiencia experiencia() {
		return inventario().getExperiencia();
	}

	private BackpackGrid mochila() {
		return inventario().getCursor().getMochila();
	}

	private ItemStack encontrarLivro() {
		Hotbar hotbar = inventario().getHotbar();
		ItemStack selecionado = hotbar.getItem(slotHotbar);
		if (ehLivro(selecionado)) return selecionado;
		for (int i = 0; i < inventario().getHotbar().capacidade(); i++) {
			ItemStack pilha = hotbar.getItem(i);
			if (ehLivro(pilha)) return pilha;
		}
		for (int i = 0; i < SLOTS_MOCHILA; i++) {
			ItemStack pilha = mochila().getItem(i);
			if (ehLivro(pilha)) return pilha;
		}
		return inventario().getLivroEstudo();
	}

	private boolean ehLivro(ItemStack pilha) {
        return pilha != null && (leituraPortatil ? pilha.livroDeLeitura() : pilha.getMetaEstudo()>0);
	}

	private boolean livroCorreto(ItemStack livro) {
		return ehLivro(livro) && livro.projeto()==null && !livro.isEstudoConcluido() && experiencia().podeLerLivro(livro.getTipo());
	}

	private void prepararLivro(ItemStack livro) {
		concluirEnigmaPendente();
		pararTransferenciaXp();
		leituraProjeto=0;
        livroSelecionado = livro;
		inventario().definirLivroEstudoPortatil(livro);
		enigma = null;
		mostrandoResultado = false;
		focoEnigma = false;
		cometaXp = impactoXp = 0;
	}

	private void concluirEstudoMaterial() {
        destaqueEstudo=96;
		pararTransferenciaXp();
		audios.Audio.tocarConcluirEstudo();
	}

	public static boolean receitaAprendida(int receita) {
		return Game.inventoryMenuAtivo != null && Game.inventoryMenuAtivo.getInventory().jornada().liberou(receita);
	}

	static int nivelReceita(int receita) {
		if (!EXIGIR_LEITURA_PARA_RECEITAS) return 0;
		return switch (receita) {
			case construcao.MesaMarceneiro.RECEITA_CONSTRUTOR, construcao.ArmarioLivros.RECEITA_CONSTRUTOR,
					plataformaTiles.BlocoMadeira.RECEITA_CONSTRUTOR -> 1;
			case 0, 1, 3 -> 2;
			case construcao.PortaInterior.RECEITA_CONSTRUTOR, construcao.Alcapao.RECEITA_CONSTRUTOR -> 3;
			case 2 -> Integer.MAX_VALUE; // Serra circular ainda não tem nível de desbloqueio.
			case plataformaTiles.CoberturaMaquinas.RECEITA_CONSTRUTOR -> 0;
			default -> 0;
		};
	}

	private void emitirLuzXp() {
        if (cometaXp!=0) return;
        cometaXp=COMETA_XP_TICKS;
        audios.Audio.tocarXpEstudo();
    }

    private void atualizarLuzXp() {
		if (impactoXp > 0) impactoXp--;
		if (cometaXp > 0 && --cometaXp == 0) impactoXp = IMPACTO_XP_TICKS;
		}

    private void atualizarEstudo() {
        if (comemoracaoNivel > 0 && --comemoracaoNivel == 0)
			audios.Audio.tocarConcluirEstudo();
		else if (comemoracaoNivel > 0 && comemoracaoNivel % BRILHO_NIVEL_TICKS == 0)
			audios.Audio.tocarXpEstudo();
		if (enigma != null && !mostrandoResultado && enigma.atualizarFluxo()) concluirEnigma();
		if (aba == 1 && transferindo && itemEstudado != null) {
			emitirLuzXp();
			if (experiencia().transferirXpItem(itemEstudado)) concluirEstudoMaterial();
			return;
		}
		if (aba == 0 && transferindo && livroCorreto(livroSelecionado)) {
			Experiencia xp = experiencia();
			int xpPorSegundo = XP_POR_SEGUNDO_INICIAL
					+ (XP_POR_SEGUNDO_MAXIMO - XP_POR_SEGUNDO_INICIAL) * ticksTransferenciaXp / ACELERACAO_XP_TICKS;
			ticksTransferenciaXp = Math.min(ticksTransferenciaXp + 1, ACELERACAO_XP_TICKS);
			saldoTransferenciaXp += xpPorSegundo;
			int quantidade = saldoTransferenciaXp / TICKS_POR_SEGUNDO;
			saldoTransferenciaXp %= TICKS_POR_SEGUNDO;
			if (xp.transferirXpMarcenaria(quantidade)) {
				audios.Audio.tocarXpEstudo();
				if (cometaXp == 0) cometaXp = COMETA_XP_TICKS;
				if (xp.enigmaMarcenariaDisponivel()) {
					audios.Audio.tocarConcluirEstudo();
					pararTransferenciaXp();
					abrirEnigma();
					return;
				}
			}
			if (xp.xpParaEstudo() > 0) return;
		}
		pararTransferenciaXp();
	}

	private void abrirEnigma() {
		if (!livroCorreto(livroSelecionado) || !experiencia().enigmaMarcenariaDisponivel()) return;
		if (enigma == null) enigma = new EnigmaEstudos(livroSelecionado.getTipo().getNivelLivroMarceneiro() - 1);
		selecionarAba(2);
		focoEnigma = true;
	}

	private boolean mostrarEnigma() {
		return mostrandoResultado || livroCorreto(livroSelecionado) && experiencia().enigmaMarcenariaDisponivel();
	}

	private int totalAbasVisiveis() {
		return !leituraPortatil && mostrarEnigma() ? ABAS.length : ABAS.length - 1;
	}

	private void estudar() {
        if (projetoNoSlot()!=null) {
            if (leituraProjeto==0 && !Game.inventoryMenuAtivo.temItemNoCursor()
                    && inventario().jornada().faltaLer(projetoNoSlot())) {
                leituraProjeto=1;
                audios.Audio.tocarConfirmar();
            }
            return;
        }
		if ((leituraPortatil || aba == 1) && Game.inventoryMenuAtivo.temItemNoCursor()) return;
		Experiencia xp = experiencia();
		if (aba == 1) {
			transferindo = itemEstudado != null && !xp.estudoItemConcluido(itemEstudado);
		} else if (aba == 0 && livroCorreto(livroSelecionado)) {
			if (xp.enigmaMarcenariaDisponivel()) abrirEnigma();
			else if (xp.xpParaEstudo() > 0) transferindo = true;
		}
	}

	private void selecionarAba(int destino) {
		boolean mudouSubmenu = destino != aba && destino < 2;
		if (aba == 1 && destino != 1) {
			Game.inventoryMenuAtivo.devolverItemNaMao();
			Game.inventoryMenuAtivo.devolverPilhaEmEstudo();
			itemEstudado = null; destaqueEstudo=0;
		} else if (leituraPortatil && aba != 1) devolverItemAoSlot();
		mouseLivro = null;
		focoSlotEstudo = false;
		pararTransferenciaXp();
		cometaXp = impactoXp = 0;
		focoEnigma = false;
		aba = abaApontada = destino;
		focoAbas = false;
		if (mudouSubmenu) audios.Audio.tocarConfirmar();
	}

	private ItemStack itemSobSeletor() {
		return focoHotbar ? inventario().getHotbar().getItem(slotHotbar) : mochila().getItem(slotMochila);
	}

	public synchronized void receberTecla(int tecla) {
        if (estante.foco) {
            estante.tecla(tecla);
            if (!estante.foco) focoSlotEstudo=true;
            return;
        }
        if (leituraPortatil && aba!=2 && focoSlotEstudo && leituraProjeto==0
                && !Game.inventoryMenuAtivo.temItemNoCursor() && (tecla==KeyEvent.VK_D || tecla==KeyEvent.VK_RIGHT)) {
            estante.foco=true;
            audios.Audio.tocarDirecional();
            return;
        }
        if (projetoNoSlot()!=null && tecla==KeyEvent.VK_U) { estudar(); return; }
        if (leituraProjeto>0 && tecla!=KeyEvent.VK_K && tecla!=KeyEvent.VK_ESCAPE && tecla!=KeyEvent.VK_BACK_SPACE) return;
		if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE || tecla == KeyEvent.VK_BACK_SPACE) {
			if (aba == 1 && Game.inventoryMenuAtivo.temItemNoCursor()) {
				confirmarDevolucaoItem();
			} else if (estaNaAbaInventario()) {
				if (Game.inventoryMenuAtivo.temItemNoCursor()) devolverItemAoSlot();
				else solicitarFechar();
			}
			else if (transferindo) pararTransferenciaXp();
			else if (focoEnigma) {
				if (!enigma.estaResolvido()) enigma.soltar();
				focoEnigma = false;
				focoAbas = true;
			} else solicitarFechar();
			return;
		}

		if (!menuAberto) return;
		int dx = switch (tecla) {
			case KeyEvent.VK_A, KeyEvent.VK_LEFT -> -1;
			case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> 1;
			default -> 0;
		};
		int dy = switch (tecla) {
			case KeyEvent.VK_W, KeyEvent.VK_UP -> -1;
			case KeyEvent.VK_S, KeyEvent.VK_DOWN -> 1;
			default -> 0;
		};
		boolean confirmar = tecla == KeyEvent.VK_J || tecla == KeyEvent.VK_ENTER;
		if (dx != 0 || dy != 0 || confirmar) mouseLivro = null;
		if (focoEnigma) {
			if (confirmar) enigma.confirmar();
			else if (dx != 0 || dy != 0) enigma.mover(dx, dy);
		} else if (focoAbas) {
			if (dx < 0 && abaApontada == 0 && aba != 2) focarMochilaPelaDireita(0);
			else if (dx != 0) abaApontada = Math.clamp(abaApontada + dx, 0, totalAbasVisiveis() - 1);
			else if (confirmar) selecionarAba(abaApontada);
			else if (dy < 0 && estaNaAbaInventario()) focarHotbarDaLeitura(areaAba(abaApontada).getCenterX());
			else if (dy > 0 && !estaNaAbaInventario()) {
				focoAbas = false;
				focoSlotEstudo = aba != 2;
			}
		} else if (tecla == KeyEvent.VK_U) {
			if (aba == 2) abrirEnigma();
			else estudar();
		} else if (aba == 2 && !focoHotbar) {
			if (confirmar) abrirEnigma();
			else if (dy < 0 && estaNaAbaInventario()) focarHotbarDaLeitura(areaAba(aba).getCenterX());
			else if (dy < 0) focoAbas = true;
		} else if (focoSlotEstudo) {
			if (confirmar) confirmarSlotEstudo();
			else if (dy < 0) {
				focoSlotEstudo = false;
				if (estaNaAbaInventario()) focarHotbarDaLeitura(SLOT_ESTUDO.getCenterX());
				else focarSubmenu();
			} else if (dx < 0) {
				int linha = focoHotbar ? BackpackGrid.LINHAS - 1 : slotMochila / BackpackGrid.COLUNAS;
				focarMochilaPelaDireita(linha);
			} else if (dy > 0) focoSlotEstudo = false;
		} else if (confirmar) {
			confirmarOrigem(focoHotbar, focoHotbar ? slotHotbar : slotMochila, itemSobSeletor());
		} else if (dx != 0 || dy != 0) {
			moverInventario(dx, dy);
			audios.Audio.tocarDirecional();
		}
	}

	private void moverInventario(int dx, int dy) {
		if (focoHotbar) {
			if (dy < 0 && slotHotbar < BackpackGrid.COLUNAS) {
				slotMochila = (BackpackGrid.LINHAS - 1) * BackpackGrid.COLUNAS + slotHotbar;
				focoHotbar = false;
			} else if (dy < 0 || dx > 0 && slotHotbar == inventario().getHotbar().capacidade() - 1) {
				focoSlotEstudo = true;
			} else {
				slotHotbar = Math.clamp(slotHotbar + dx, 0, inventario().getHotbar().capacidade() - 1);
			}
			return;
		}

		int coluna = slotMochila % BackpackGrid.COLUNAS;
		int linha = slotMochila / BackpackGrid.COLUNAS;
		if (dx > 0 && coluna == BackpackGrid.COLUNAS - 1) {
			if (linha == 0) focarSubmenu();
			else focoSlotEstudo = true;
			return;
		}
		linha += dy;
		coluna = Math.clamp(coluna + dx, 0, BackpackGrid.COLUNAS - 1);
		if (linha < 0 && estaNaAbaInventario()) focarHotbarDaLeitura(slotMochila(slotMochila).getCenterX());
		else if (linha < 0) focarSubmenu();
		else if (linha >= BackpackGrid.LINHAS) {
			focoHotbar = true;
			slotHotbar = Math.min(coluna,inventario().getHotbar().capacidade()-1);
		} else slotMochila = linha * BackpackGrid.COLUNAS + coluna;
	}

	private void focarHotbarDaLeitura(double centro) {
		double menor = Double.POSITIVE_INFINITY;
		for (int i = 0; i < inventario().getHotbar().capacidade(); i++) {
			double distancia = Math.abs(slotHotbar(i).getCenterX() - centro);
			if (distancia >= menor) continue;
			menor = distancia;
			slotHotbar = i;
		}
		focoAbas = focoSlotEstudo = false;
		focoHotbar = true;
	}

	private void focarMochilaPelaDireita(int linha) {
		focoAbas = focoSlotEstudo = focoHotbar = false;
		slotMochila = linha * BackpackGrid.COLUNAS + BackpackGrid.COLUNAS - 1;
	}

	private void focarSubmenu() {
		focoAbas = true;
		abaApontada = aba;
	}

	private void concluirEnigmaPendente() {
		if (enigma != null && enigma.estaResolvido() && !mostrandoResultado) concluirEnigma();
	}

	private void concluirEnigma() {
		Experiencia xp = experiencia();
		nivelAntesDaLeitura = xp.etapasMarcenaria();
		xp.concluirMarcenaria();
		xp.acumular(10);
		focoEnigma = false;
		mostrandoResultado = true;
		audios.Audio.tocarConcluirEstudo();
		comemoracaoNivel = xp.etapasMarcenaria() > nivelAntesDaLeitura ? BRILHOS_NIVEL * BRILHO_NIVEL_TICKS : 0;
		audios.Audio.tocarXpEstudo();
	}

	private static Rectangle slotHotbar(int slot) {
		return InventoryMenu.slotHotbarInventario(slot);
	}

	private static Rectangle slotMochila(int slot) {
		return InventoryMenu.slotMochilaInventario(slot);
	}

	private Rectangle areaAba(int indice) {
		return indice == 2 ? new Rectangle(433, 43, 66, 17)
				: new Rectangle(197 + indice * 73, 40, 72, 12);
	}

	public synchronized void clicar(int x, int y) {
		x -= (Game.CANVASWIDTH - imagemMenu.getWidth()) / 2;
		y -= (Game.CANVASHEIGHT - imagemMenu.getHeight()) / 2;
        if (leituraProjeto>0) return;
        if (leituraPortatil && aba!=2 && !Game.inventoryMenuAtivo.temItemNoCursor() && estante.clicar(x,y)) {
            focoAbas=false;
            focoSlotEstudo=true;
            return;
        }
        if (!menuAberto) {
			if (estaNaAbaInventario() && pedido != null) {
				if (areaAba(0).contains(x, y)) selecionarAba(0);
				else if (areaAba(1).contains(x, y)) selecionarAba(1);
				else if (SLOT_ESTUDO.contains(x, y)) {
					focoSlotEstudo = true;
					confirmarSlotEstudo();
				} else {
					selecionarSlotComMouse(x, y);
				}
				mouseLivro = new java.awt.Point(x, y);
			}
			return;
		}
		for (int i = 0; i < totalAbasVisiveis(); i++) {
			if (areaAba(i).contains(x, y)) {
				if (i == aba) return;
				if (focoEnigma && !enigma.estaResolvido()) enigma.soltar();
				selecionarAba(i);
				return;
			}
		}
		if (aba == 2) {
			int coluna = x - TABULEIRO_X, linha = y - TABULEIRO_Y;
			int lado = EnigmaEstudos.LADO * EnigmaEstudos.TAMANHO;
			if (coluna >= 0 && coluna < lado && linha >= 0 && linha < lado) {
				if (!focoEnigma) abrirEnigma();
				if (focoEnigma) enigma.clicar(coluna / EnigmaEstudos.TAMANHO, linha / EnigmaEstudos.TAMANHO);
			}
			return;
		}
		if (BOTAO_ESTUDO.contains(x, y) && acaoEstudo(experiencia()) != null) {
			estudar();
			estudandoComMouse = transferindo;
			return;
		}
		if (SLOT_ESTUDO.contains(x, y)) {
			boolean apenasFocarLivro = aba == 0 && livroSelecionado != null && !focoSlotEstudo
					&& !Game.inventoryMenuAtivo.temItemNoCursor();
			focoAbas = false;
			focoSlotEstudo = aba == 1 || leituraPortatil || livroSelecionado != null;
			if (!apenasFocarLivro) confirmarSlotEstudo();
			mouseLivro = new java.awt.Point(x, y);
			return;
		}
		mouseLivro = new java.awt.Point(x, y);
		selecionarSlotComMouse(x, y);
	}

	public synchronized void moverMouse(int x, int y) {
		if (!Game.inventoryMenuAtivo.temItemNoCursor()) return;
		mouseLivro = new java.awt.Point(x - (Game.CANVASWIDTH - imagemMenu.getWidth()) / 2,
				y - (Game.CANVASHEIGHT - imagemMenu.getHeight()) / 2);
	}

	private void confirmarSlotEstudo() {
		if (aba == 1) {
			Game.inventoryMenuAtivo.confirmarSlotEstudoItem(InventoryArea.ESTUDO_ITEM, 0);
			atualizarItemNoSlot();
		} else if (!leituraPortatil) {
			abrirEnigma();
		} else {
			confirmarMovimentoLivro(InventoryArea.ESTUDO, 0);
		}
	}

	private void selecionarSlotComMouse(int x, int y) {
		for (int i = 0; i < SLOTS_MOCHILA; i++) {
			if (slotMochila(i).contains(x, y)) {
				focoSlotEstudo = false;
				focoAbas = focoHotbar = false;
				slotMochila = i;
				confirmarOrigem(false, i, mochila().getItem(i));
				return;
			}
		}
		for (int i = 0; i < inventario().getHotbar().capacidade(); i++) {
			if (slotHotbar(i).contains(x, y)) {
				focoSlotEstudo = false;
				focoAbas = false;
				focoHotbar = true;
				slotHotbar = i;
				confirmarOrigem(true, i, inventario().getHotbar().getItem(i));
				return;
			}
		}
	}

	private void confirmarOrigem(boolean naHotbar, int indice, ItemStack pilha) {
		InventoryArea area = naHotbar ? InventoryArea.HOTBAR : InventoryArea.MOCHILA;
		if (aba == 1) {
			Game.inventoryMenuAtivo.confirmarSlotEstudoItem(area, indice);
		} else if (leituraPortatil) {
			confirmarMovimentoLivro(area, indice);
		} else if (ehLivro(pilha)) {
			if (pilha != livroSelecionado) prepararLivro(pilha);
			audios.Audio.tocarConfirmar();
		}
	}

	private void confirmarDevolucaoItem() {
		Game.inventoryMenuAtivo.devolverItemNaMao();
		atualizarItemNoSlot();
	}

	private void atualizarItemNoSlot() {
		ItemStack pilha = Game.inventoryMenuAtivo.getPilhaEmEstudo();
		if (pilha==null || pilha.getTipo()!=itemEstudado) destaqueEstudo=0;
        itemEstudado = pilha == null ? null : pilha.getTipo();
		pararTransferenciaXp();
		cometaXp = impactoXp = 0;
	}

	private void confirmarMovimentoLivro(InventoryArea area, int indice) {
		concluirEnigmaPendente();
		Game.inventoryMenuAtivo.confirmarSlotLeitura(area, indice);
		atualizarLivroNoSlot();
	}

	private void devolverItemAoSlot() {
		Game.inventoryMenuAtivo.devolverItemNaMao();
		atualizarLivroNoSlot();
	}

	private void atualizarLivroNoSlot() {
		ItemStack livro = inventario().getLivroEstudoPortatil();
		if (livro != livroSelecionado) prepararLivro(livro);
	}

	// Recebe o Graphics do mundo, com câmera e escala já aplicadas.
	public boolean renderJogador(Graphics g) {
		if (!ativo || mesa == null || sentar[frame] == null) {
			return false;
		}

		int largura = (int) (16 * Game.WORLD_SCALE);
		int altura = (int) (32 * Game.WORLD_SCALE);

		int centroX = mesa.getX() + (int) (CENTRO_CADEIRA_X * Game.WORLD_SCALE);

		int baseY = mesa.getY() + (int) (BASE_CADEIRA_Y * Game.WORLD_SCALE);

		g.drawImage(sentar[frame], centroX - largura / 2, baseY - altura, largura, altura, null);

		return true;
	}

	// Recebe o Graphics da interface, sem câmera.
	public synchronized void render(Graphics g) {
		if (!ativo || !menuAberto) {
			return;
		}

		int x = (Game.CANVASWIDTH - imagemMenu.getWidth()) / 2;
		int y = (Game.CANVASHEIGHT - imagemMenu.getHeight()) / 2;

		Graphics desenho = g.create();
		try {
			desenho.translate(x, y);
			renderPainel(desenho, inventario(), false, true);
		} finally {
			desenho.dispose();
		}
	}

	synchronized void renderAbaInventario(Graphics g, Inventory inventario) {
		Graphics desenho = g.create();
		try {
			desenho.translate((Game.CANVASWIDTH - imagemMenu.getWidth()) / 2,
					(Game.CANVASHEIGHT - imagemMenu.getHeight()) / 2);
			renderPainel(desenho, inventario, true, estaNaAbaInventario() && menuAberto);
		} finally {
			desenho.dispose();
		}
	}

	private void renderPainel(Graphics g, Inventory inventario, boolean dentroDoInventario, boolean foco) {
		BufferedImage fundo = aba == 1 ? imagemEstudar : imagemMenu;
		if (aba == 1 || !mostrarEnigma()) {
			// A faixa lisa acima do tabuleiro conserva as bordas da página.
			int largura = fundo.getWidth(), altura = fundo.getHeight();
			g.drawImage(fundo, 0, 0, 384, altura, 0, 0, 384, altura, null);
			g.drawImage(fundo, 384, 0, largura, 60, 384, 0, largura, 60, null);
			g.drawImage(fundo, 384, 60, largura, 198, 384, 58, largura, 59, null);
			g.drawImage(fundo, 384, 198, largura, altura, 384, 198, largura, altura, null);
		} else g.drawImage(fundo, 0, 0, null);
		Experiencia xp = inventario.getExperiencia();
		long reserva = xp.xpParaEstudo();
		Experiencia.desenharReserva(g, reserva, BARRA_RESERVA_XP.x, BARRA_RESERVA_XP.y,
				BARRA_RESERVA_XP.width, BARRA_RESERVA_XP.height, CONTADOR_RESERVA_X,
				BARRA_RESERVA_XP.y, LARGURA_CONTADOR_RESERVA);
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 8));
		g.setColor(Color.WHITE);
		centralizar(g, "Reserva de XP", CENTRO_ESTUDO, 36);
		desenharAbas(g);
		desenharInventario(g, inventario);

		boolean focoItens = foco && !estante.foco && !focoAbas && aba != 2;
		ItemStack itemNaMao = foco && (leituraPortatil || aba == 1) ? Game.inventoryMenuAtivo.getItemNaMao() : null;
		ItemStack origemSelecionada = focoItens && !focoSlotEstudo ? itemSobSeletor() : null;
		ItemStack destinoPrevisto = itemNaMao != null ? itemNaMao : origemSelecionada;

		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
		g.setColor(TINTA);
		if (dentroDoInventario && aba == 2) centralizar(g, "Enigma", 467, 55);
		if (aba == 0 && ehLivro(destinoPrevisto) || aba == 1 && destinoPrevisto != null) {
			desenharDestaqueSlotEstudo(g);
		}
		desenharEstudo(g, xp);
		if (aba != 1) desenharNivelMarcenaria(g, xp);
        if (dentroDoInventario && aba!=2) estante.render(g,inventario);
		if (foco && aba != 2) desenharAcaoEstudo(g, xp);
		if (aba == 2 && enigma != null) enigma.render(g, TABULEIRO_X, TABULEIRO_Y, focoEnigma);

		ItemStack destacado = origemSelecionada;
		if (focoItens && focoSlotEstudo) {
			destacado = aba == 1 ? Game.inventoryMenuAtivo.getPilhaEmEstudo() : livroSelecionado;
		}
		if (aba==1 && destaqueEstudo>0 && itemEstudado!=null) {
            if ((destaqueEstudo/12)%2==1) {
                g.setColor(new Color(0xffdf80));
                g.fillRoundRect(9,292,352,38,6,6);
            }
            InventoryMenu.desenharDescricaoItem(g,itemEstudado,InventoryMenu.descricaoConhecida(itemEstudado),12,292);
        } else if (estante.foco) {
            g.setColor(TINTA);
            TeclasMenu.linha(g,"Setas para consultar os livros     K para voltar",17,310);
        } else if (destacado != null) {
			InventoryMenu.desenharDescricaoItem(g, destacado.getNome(), InventoryMenu.descricaoConhecida(destacado.getTipo()), 12, 292,344);
		} else if (foco) {
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			g.setColor(TINTA);
			TeclasMenu.linha(g,ajuda(xp), 17, 308);
			TeclasMenu.linha(g,estaNaAbaInventario() ? "↑ no topo: abas superiores   J/A: acessar"
					: "↑ no topo: Ler e Estudar   K / B: voltar", 12, 324);
		}
		if (focoItens) {
			Rectangle selecao = focoSlotEstudo ? SLOT_ESTUDO
					: focoHotbar ? slotHotbar(slotHotbar) : slotMochila(slotMochila);
			if (itemNaMao != null && mouseLivro != null) {
				if (SLOT_ESTUDO.contains(mouseLivro)) selecao = SLOT_ESTUDO;
				else selecao = new Rectangle(mouseLivro.x - 10, mouseLivro.y - 10, 20, 20);
			}
			graficos.SeletorAnimado.desenhar(g, selecao, Color.YELLOW);
			if (itemNaMao != null) {
				int x = (Game.CANVASWIDTH - imagemMenu.getWidth()) / 2;
				int y = (Game.CANVASHEIGHT - imagemMenu.getHeight()) / 2;
				var origem = new Rectangle(selecao);
				origem.translate(x, y);
				Graphics movimento = g.create();
				try {
					movimento.translate(-x, -y);
					Game.inventoryMenuAtivo.desenharItemEmMovimento(movimento, origem);
				} finally {
					movimento.dispose();
				}
			}
		}
	}

	private void desenharAbas(Graphics g) {
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
		for (int i = 0; i < totalAbasVisiveis(); i++) {
			Rectangle area = areaAba(i);
			if (i == 2) {
				g.setColor(new Color(i == aba ? 0x75463c : 0x231c19));
				g.fillRect(area.x, area.y, area.width, area.height);
			}
			g.setColor(i == aba ? Color.WHITE : new Color(0xffdfa9));
			centralizar(g, ABAS[i], (int) area.getCenterX(), area.y + (i == 2 ? 12 : 10));
			if (focoAbas && i == abaApontada) { area.grow(-3,-1); g.setColor(Color.YELLOW); g.drawRect(area.x,area.y,area.width-1,area.height-1); }
		}
	}

	private void desenharInventario(Graphics g, Inventory inventario) {
		BackpackGrid mochila = inventario.getCursor().getMochila();
		for (int i = 0; i < SLOTS_MOCHILA; i++) {
			ItemStack pilha = mochila.getItem(i);
			if (pilha == null) continue;
			Rectangle area = slotMochila(i);
			InventoryMenu.desenharItemMochila(g, pilha, area.x, area.y, pilha.getQuantidade(), 0);
		}
		Hotbar hotbar = inventario.getHotbar();
        hotbar.mascarar(g,33,223);
		for (int i = 0; i < inventario().getHotbar().capacidade(); i++) {
			Rectangle area = slotHotbar(i);
			Game.inventoryMenuAtivo.desenharItemHotbar(g, hotbar.getItem(i), area.x, area.y);
		}
	}

	private static void desenharIcone(Graphics g, TipoItem tipo, Rectangle area) {
		BufferedImage imagem = tipo.getSprite();
		int x = area.x + (area.width - imagem.getWidth()) / 2;
		int y = area.y + (area.height - imagem.getHeight()) / 2 - 1
				- (tipo.getNivelLivroMarceneiro() > 0 ? 1 : 0);
		graficos.SpritePixel.desenhar(g, imagem, x, y, null);
	}

	private void desenharDestaqueSlotEstudo(Graphics g) {
		long periodo = 1_200_000_000L;
		double fase = Math.floorMod(System.nanoTime(), periodo) / (double) periodo;
		double pulso = (1 + Math.sin(fase * 2 * Math.PI)) / 2;
		int x = SLOT_ESTUDO.x + 1;
		int y = SLOT_ESTUDO.y + 1;
		int largura = SLOT_ESTUDO.width - 2;
		int altura = SLOT_ESTUDO.height - 2;
		g.setColor(new Color(255, 200, 83, 35 + (int) (pulso * 65)));
		g.fillRect(x, y, largura, altura);
		g.setColor(new Color(255, 222, 129, 125 + (int) (pulso * 130)));
		g.drawRect(x, y, largura - 1, altura - 1);
	}

	private void desenharEstudo(Graphics g, Experiencia xp) {
		ItemStack pilha = aba == 1 ? null : livroSelecionado;
		TipoItem tipo = aba == 1 ? itemEstudado : pilha == null ? null : pilha.getTipo();
		g.setFont(InventoryMenu.FONTE_DETALHES_ITEM);
		g.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
		if (tipo == null) {
			if (aba == 1) {
				centralizar(g, "Pegue um item e coloque", CENTRO_ESTUDO, 149);
				centralizar(g, "no espaço de estudo.", CENTRO_ESTUDO, 163);
			}
			return;
		}
		if (pilha == null) {
			if (transferindo) {
				int brilho = (int) (95 + 55 * Math.sin(cometaXp * Math.PI / 9));
				g.setColor(new Color(255, 205, 88, brilho));
				g.fillOval(SLOT_ESTUDO.x + 2, SLOT_ESTUDO.y + 2, 28, 28);
			}
			desenharIcone(g, tipo, SLOT_ESTUDO);
		} else {
			graficos.SpritePixel.desenhar(g, LIVRO_NO_ENCAIXE, SLOT_ESTUDO.x, SLOT_ESTUDO.y + 1, null);
		}
		if (projetoNoSlot()!=null) {
            boolean lido=!inventario().jornada().faltaLer(projetoNoSlot());
            int progresso=lido ? DURACAO_PROJETO : leituraProjeto;
            desenharBarraXp(g,BARRA_LEITURA,progresso,DURACAO_PROJETO);
            desenharXp(g,BARRA_LEITURA,(100*progresso/DURACAO_PROJETO)+"%");
            desenharTransferenciaXp(g,BARRA_RESERVA_XP,BARRA_LEITURA);
            g.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
            centralizar(g,projetoNoSlot().premio,CENTRO_ESTUDO,144);
            if (lido || leituraProjeto>0) centralizar(g,lido?"Projeto aprendido":"Lendo...",CENTRO_ESTUDO,159);
            else TeclasMenu.linha(g,"Pressione U",CENTRO_ESTUDO-(g.getFontMetrics().stringWidth("Pressione U")+7)/2,159);
            return;
        }
        long progresso = pilha == null ? xp.progressoEstudoItem(tipo) : pilha.getXpEstudo();
		long meta = pilha == null ? Experiencia.metaEstudoItem(tipo) : pilha.getMetaEstudo();
		desenharBarraXp(g, BARRA_LEITURA, progresso, meta);
		desenharXp(g, BARRA_LEITURA, progresso + "/" + meta);
		g.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
		if (pilha == null) {
			centralizar(g, tipo.getNome(), CENTRO_ESTUDO, 143);
			if (xp.estudoItemConcluido(tipo)) {
				g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
				centralizar(g, "Item estudado", CENTRO_ESTUDO, 165);
			} else {
                g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,9));
                centralizar(g,"Item precisa ser estudado",CENTRO_ESTUDO,153);
                centralizar(g,"???????",CENTRO_ESTUDO,162);
            }
			desenharTransferenciaXp(g, BARRA_LEITURA, BARRA_RESERVA_XP);
		} else {
			if (tipo == TipoItem.LIVRO_MARCENEIRO_I) {
				for (int i = 0; i < RECEITAS_PRIMEIRO_VOLUME.length; i++) {
					centralizar(g, RECEITAS_PRIMEIRO_VOLUME[i], CENTRO_ESTUDO, 138 + i * 11);
				}
			} else if (tipo.ehLivroSecretoMarceneiro()) {
				centralizar(g, "Receitas supremas", CENTRO_ESTUDO, 150);
			}
			desenharTransferenciaXp(g, BARRA_RESERVA_XP, BARRA_LEITURA);
		}
	}

	private void desenharNivelMarcenaria(Graphics g, Experiencia xp) {
		int inicio = 467 - (Experiencia.NIVEIS_MARCENARIA * PASSO_NIVEL - 3) / 2;
		g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
		for (int i = 0; i < Experiencia.NIVEIS_MARCENARIA; i++) {
			int x = inicio + i * PASSO_NIVEL;
			boolean concluido = xp.volumeConcluido(i + 1);
			g.setColor(concluido ? new Color(0xffda52) : new Color(0x69432e));
			g.fillRoundRect(x, NIVEL_Y, PASSO_NIVEL - 3, 13, 4, 4);
			g.setColor(concluido ? TINTA : Color.WHITE);
			centralizar(g, Integer.toString(i + 1), x + (PASSO_NIVEL - 3) / 2, NIVEL_Y + 10);
		}
		if (xp.livroSecretoDesbloqueado()) {
			g.setColor(TINTA);
			centralizar(g, "Livro secreto desbloqueado", 467, NIVEL_Y + 27);
		}
		int nivel = xp.etapasMarcenaria();
		if (comemoracaoNivel > 0 && nivel > 0)
			desenharBrilhoNivel(g, inicio + (nivel - 1) * PASSO_NIVEL + (PASSO_NIVEL - 3) / 2, NIVEL_Y + 6);
	}

	private String acaoEstudo(Experiencia xp) {
		if (aba == 1) return itemEstudado != null && !xp.estudoItemConcluido(itemEstudado)
				? transferindo ? "Estudando..." : "Segure U para estudar" : null;
		if (projetoNoSlot()!=null) return null;
        if (!livroCorreto(livroSelecionado)) return null;
		if (xp.enigmaMarcenariaDisponivel()) return "Resolver enigma";
		return xp.xpParaEstudo() > 0 ? "Ler livro" : null;
	}

	private void desenharAcaoEstudo(Graphics g, Experiencia xp) {
		String acao = acaoEstudo(xp);
		if (acao == null) return;
		if (aba==1) {
            g.setFont(InventoryMenu.FONTE_DETALHES_ITEM);
            g.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
            int base=BOTAO_ESTUDO.y+12;
            if (transferindo) centralizar(g,acao,CENTRO_ESTUDO,base);
            else {
                int x=CENTRO_ESTUDO-(g.getFontMetrics().stringWidth("Segure  para estudar")+15)/2;
                g.drawString("Segure",x,base);
                x+=g.getFontMetrics().stringWidth("Segure ");
                g.drawString(" para estudar",x+15,base);
                TeclasMenu.tecla(g,x,base-11+(int)Math.round(2*Math.sin(System.nanoTime()/130000000.0)),15,14,"U");
            }
            return;
        }
        g.setColor(transferindo ? new Color(0x513220) : new Color(0x69432e));
		g.fillRoundRect(BOTAO_ESTUDO.x, BOTAO_ESTUDO.y, BOTAO_ESTUDO.width, BOTAO_ESTUDO.height, 5, 5);
		g.setColor(Color.WHITE);
		g.setFont(InventoryMenu.FONTE_DETALHES_ITEM);
		if (acao.contains(" U ")) TeclasMenu.linha(g, acao, CENTRO_ESTUDO - (g.getFontMetrics().stringWidth(acao)+7)/2, BOTAO_ESTUDO.y+12);
		else centralizar(g, acao, CENTRO_ESTUDO, BOTAO_ESTUDO.y + 13);
	}

	private String ajuda(Experiencia xp) {
		if (focoAbas) return "←/→: escolher aba   J/A: abrir   ↓: voltar à página";
		if (focoEnigma) return "Ligue a entrada à saída   J/A ou clique: mover peça";
		if (aba == 2) {
			if (mostrandoResultado) return "Enigma resolvido. Livro concluído.";
			return xp.enigmaMarcenariaDisponivel() ? "J/A ou clique no tabuleiro para resolver"
					: "Complete a leitura do livro para liberar o enigma.";
		}
		if (transferindo) return "Solte U / Y ou o botão do mouse para pausar";
		if (aba == 1 && Game.inventoryMenuAtivo.temItemNoCursor())
			return "Leve o item ao espaço de estudo e confirme com J/A ou clique.";
		if (aba == 1) return itemEstudado == null ? "J/A ou clique: pegar um item para estudar"
				: xp.estudoItemConcluido(itemEstudado) ? "Escolha outro tipo de item para ganhar mais XP."
				: "Segure U / Y ou o botão do mouse para estudar";
		if (leituraPortatil && Game.inventoryMenuAtivo.temItemNoCursor())
			return ehLivro(Game.inventoryMenuAtivo.getItemNaMao())
					? "Vá até o slot de leitura e confirme com J/A ou clique"
					: "J/A ou clique: guardar item na mochila ou na barra";
		if (projetoNoSlot()!=null) return !inventario().jornada().faltaLer(projetoNoSlot()) ? "Projeto aprendido" :
                leituraProjeto>0 ? "Lendo o projeto..." : "Pressione U para aprender o projeto";
        if (livroSelecionado == null) return "J/A ou clique: pegar livro";
		if (livroSelecionado.isEstudoConcluido()) return "Escolha outro livro na mochila ou na barra.";
		if (!xp.podeLerLivro(livroSelecionado.getTipo())) return "Conclua os cinco volumes para ler o livro secreto.";
		if (xp.enigmaMarcenariaDisponivel()) return "U / Y ou clique em Resolver enigma";
		return xp.xpParaEstudo() == 0 ? "Estude um item para encher a reserva de XP."
				: "Segure U / Y ou o botão Ler livro para investir XP";
	}

	private static void centralizar(Graphics g, String texto, int centro, int base) {
		g.drawString(texto, centro - g.getFontMetrics().stringWidth(texto) / 2, base);
	}

	private static void desenharBarraXp(Graphics g, Rectangle area, long xp, long meta) {
		Experiencia.desenharPreenchimento(g, area.x, area.y, area.width, area.height, xp, meta);
	}

	private static void desenharXp(Graphics g, Rectangle area, String texto) {
		var metricas = g.getFontMetrics();
		int x = area.x + (area.width - metricas.stringWidth(texto)) / 2;
		int base = area.y + (area.height + metricas.getAscent() - metricas.getDescent()) / 2;
		g.setColor(Color.WHITE);
		g.drawString(texto, x, base);
	}

	private void desenharTransferenciaXp(Graphics g, Rectangle origem, Rectangle destino) {
		int centroX = (int) destino.getCenterX();
		int centroY = (int) destino.getCenterY();
		if (impactoXp > 0) {
			int raio = 2 + (IMPACTO_XP_TICKS - impactoXp);
			g.setColor(new Color(255, 210, 107, impactoXp * 22));
			g.drawRect(centroX - raio, centroY - raio / 2, raio * 2, raio);
			g.fillRect(centroX - raio - 2, centroY, 2, 1);
			g.fillRect(centroX + 1 + raio, centroY, 2, 1);
		}
		if (cometaXp == 0) return;
		for (int rastro = 6; rastro >= 0; rastro--) {
			double t = Math.max(0, (COMETA_XP_TICKS - cometaXp - rastro) / (double) (COMETA_XP_TICKS - 1));
			int x = (int) Math.round(origem.getCenterX() * (1 - t) + centroX * t + Math.sin(Math.PI * t) * 28);
			int y = (int) Math.round(origem.getCenterY() * (1 - t) + centroY * t);
			if (rastro == 0) {
				g.setColor(new Color(255, 165, 60, 94));
				g.fillOval(x - 5, y - 5, 11, 11);
				g.setColor(new Color(0xffc55c));
				g.fillRect(x - 4, y, 9, 1);
				g.fillRect(x, y - 4, 1, 9);
				g.setColor(new Color(0xffffe4));
				g.fillRect(x - 1, y - 1, 3, 3);
			} else {
				g.setColor(new Color(255, 172, 68, 225 - rastro * 26));
				int lado = rastro < 3 ? 3 : 1;
				g.fillRect(x - lado / 2, y - lado / 2, lado, lado);
			}
		}
	}

	private static void desenharBrilhoNivel(Graphics g, int x, int y) {
		g.setColor(new Color(255, 190, 34, 120));
		g.fillRect(x - 3, y - 3, 11, 15);
		g.setColor(new Color(0xffe268));
		g.drawRect(x - 1, y - 1, 6, 10);
		g.fillRect(x + 2, y - 4, 1, 3);
		g.fillRect(x + 2, y + 10, 1, 3);
		g.setColor(new Color(0xffffdb));
		g.fillRect(x, y, 5, 9);
	}

	private void fechar() {
        estante.fechar();
        leituraProjeto=0;
		concluirEnigmaPendente();
		if (aba == 1) {
			Game.inventoryMenuAtivo.devolverItemNaMao();
			Game.inventoryMenuAtivo.devolverPilhaEmEstudo();
		}
		if (leituraPortatil) Game.inventoryMenuAtivo.devolverLivroDoEstudo();
		inventario().definirLivroEstudoPortatil(null);
		leituraPortatil = false;
		livroSelecionado = null;
		mouseLivro = null;
		focoSlotEstudo = false;
		aba = abaApontada = slotMochila = 0;
		focoAbas = false;
		pedido = null;
		fecharSolicitado = false;
		menuAberto = false;
		mesa = null;
		cena = null;
		frame = 0;
		tempo = 0;
		focoHotbar = false;
		pararTransferenciaXp();
		cometaXp = 0;
		impactoXp = 0;
		comemoracaoNivel = 0;
		mostrandoResultado = false;
		enigma = null;
		focoEnigma = false;
		itemEstudado = null; destaqueEstudo=0;

		ativo = false;
	}
}

