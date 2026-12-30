package input;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import javax.swing.Timer;
import audios.Audio;

import entidades.Player;
import inventario.InventoryMenu;
import main.Game;
import world.BarcoInterior;
import world.SalaDeMaquinas;
import world.NavegacaoBarco;
import world.WorldMap;
import world.Scene;

public class Keyboard implements KeyListener, FocusListener {

	private final java.util.Set<Integer> teclasTeclado = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private final java.util.Set<Integer> teclasControle = java.util.concurrent.ConcurrentHashMap.newKeySet();
	private boolean voltarEdicaoPressionado;
	private boolean acaoMousePressionada;
	private boolean tabPressionado;
    private boolean espacoPressionado, escapePressionado;
	private final java.util.Set<Integer> direcionaisBloqueadosRetorno = java.util.concurrent.ConcurrentHashMap.newKeySet();
	public void atualizarBloqueioTransicao() {
		direcionaisBloqueadosRetorno.removeIf(tecla -> !teclasTeclado.contains(tecla) && !teclasControle.contains(tecla));
		if (Game.sceneManager == null || !Game.sceneManager.estaEmTransicao()) return;
		for (int tecla : teclasTeclado)
			if (ehDirecionalConstrucao(tecla)) direcionaisBloqueadosRetorno.add(tecla);
		for (int tecla : teclasControle)
			if (ehDirecionalConstrucao(tecla)) direcionaisBloqueadosRetorno.add(tecla);
		player.setUp(false);
		player.setDown(false);
		player.setLeft(false);
		player.setRight(false);
		player.cancelarAcao();
	}

	public void comandoControle(int tecla, boolean pressionado) {
		atualizarBloqueioTransicao();
		if (pressionado) {
			boolean novo = teclasControle.add(tecla);
            if (!novo && (player.celebrandoPremio() || tecla==KeyEvent.VK_M)) return;
			if (!novo && inventoryMenu.estaComAmoladorAberto()) return;
			if (ehDirecionalConstrucao(tecla)) atualizarBloqueioTransicao();

			if (tecla == KeyEvent.VK_J && acaoMousePressionada) {
				return;
			}

			if (!teclasTeclado.contains(tecla) || !novo) {
				processarPressionamento(tecla);
			}

		} else {
			teclasControle.remove(tecla);
			atualizarBloqueioTransicao();

			if (tecla == KeyEvent.VK_J && acaoMousePressionada) {
				return;
			}

			if (!teclasTeclado.contains(tecla)) {
				processarSoltura(tecla);
			}
		}
	}

	int paginaOuHotbar(boolean proxima) {
        if(inventoryMenu.estaComBauAberto()) return proxima?KeyEvent.VK_PAGE_DOWN:KeyEvent.VK_PAGE_UP;
        return proxima?KeyEvent.VK_O:KeyEvent.VK_Q;
    }

    public int teclaYControle() {
		if (Game.estudoMesa.estaAtivo() || inventoryMenu.estaComLojaVovoAberta()
				|| inventoryMenu.estaComAmoladorAberto()) return KeyEvent.VK_U;
		if (!inventoryMenu.estaAberto() && Game.sceneManager != null
				&& Game.sceneManager.getCurrentScene() instanceof world.ConvesNoMar conves && conves.pilotandoSubmarino())
			return KeyEvent.VK_I;
		return inventoryMenu.estaAberto() ? KeyEvent.VK_I : KeyEvent.VK_U;
	}

	public void cancelarControle() {
        if(inventoryMenu.getInventory().jornada().falando()){inventoryMenu.getInventory().jornada().voltarPergunta();return;}
        var entrega=inventoryMenu.getInventory().jornada().menu();
        if(entrega!=null){ entrega.tecla(KeyEvent.VK_K); return; }
        // B segue as mesmas etapas de voltar/cancelar usadas por K nos menus.
        if (inventoryMenu.estaAberto() || inventoryMenu.estaAbrindoBau() || Game.estudoMesa.estaAtivo()) {
            processarPressionamento(KeyEvent.VK_K);
            processarSoltura(KeyEvent.VK_K);
            return;
        }

		if (Game.sceneManager != null && Game.sceneManager.getCurrentScene() instanceof world.SalaDoSubmarino submarino
				&& submarino.painelAberto()) {
			submarino.receberTecla(KeyEvent.VK_K, false);
			return;
		}

		if (Game.sceneManager != null && Game.sceneManager.getCurrentScene() instanceof world.CaisDeDesembarque cais
				&& cais.oficinaAberta()) {
			cais.teclaOficina(KeyEvent.VK_K, false);
			return;
		}

		if (Game.editorBau != null && Game.editorBau.estaAtivo()) {
			Game.editorBau.cancelar();
			return;
		}

		if (Game.construtor != null && Game.construtor.estaPosicionando()) {
			pararRepeticaoConstrucao();
			Game.construtor.cancelar();
		} else if (inventoryMenu.getHotbar().seletorEquipamentosAberto()) {
			inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);
		}
	}

	// A confirma menus/construções e pula no cenário lateral; X interage e pega.
	public int teclaAControle() {
        if(inventoryMenu.getInventory().jornada().falando() || inventoryMenu.getInventory().jornada().menu()!=null)return KeyEvent.VK_J;
		if (Game.menuInicial.estaAberto()) {
			return KeyEvent.VK_J;
		}

		if (Game.sceneManager == null || Game.sceneManager.estaEmTransicao())
			return KeyEvent.VK_UNDEFINED;
		if (Game.estudoMesa.estaAtivo() || inventoryMenu.estaAberto()
				|| (Game.construtor != null && Game.construtor.estaPosicionando())
                || (Game.editorBau != null && Game.editorBau.estaAtivo()))
			return KeyEvent.VK_J;
		if (inventoryMenu.getHotbar().seletorEquipamentosAberto()) {
			inventoryMenu.getHotbar().fecharSeletorEquipamentos(true);
			return KeyEvent.VK_UNDEFINED;
		}
		Scene scene = Game.sceneManager.getCurrentScene();

		if (scene instanceof BarcoInterior cabine && cabine.menuVolanteAberto()
				|| scene instanceof SalaDeMaquinas sala && sala.painelMotorAberto()
				|| scene instanceof world.SalaDoSubmarino submarino && submarino.painelAberto()
				|| scene instanceof world.CaisDeDesembarque cais && cais.oficinaAberta()
				|| scene instanceof NavegacaoBarco navegacao && (!navegacao.emManobra() || navegacao.podeAtracarNaOficina()))
			return KeyEvent.VK_J;

		if (scene instanceof WorldMap || (!player.estaCarregandoEscada() && scene.temSerraSobCoberturaEmContato(player)))
			return KeyEvent.VK_J;

		return KeyEvent.VK_K;
	}

	public void comandoMouse(boolean pressionado) {
		if (acaoMousePressionada == pressionado) {
			return;
		}

		acaoMousePressionada = pressionado;

		// J ou controle já estão mantendo a mesma ação.
		if (teclasTeclado.contains(KeyEvent.VK_J) || teclasControle.contains(KeyEvent.VK_J)) {
			return;
		}

		if (pressionado) {
			processarPressionamento(KeyEvent.VK_J);
		} else {
			processarSoltura(KeyEvent.VK_J);
		}
	}

	public int teclaXControle() {
		// BLOQUEIA COMANDOS DURANTE A TRANSIÇÃO.
		if (Game.sceneManager == null || Game.sceneManager.estaEmTransicao()) {
			return KeyEvent.VK_UNDEFINED;
		}

		// CONFIRMA A FERRAMENTA SELECIONADA.
		if (!inventoryMenu.estaAberto() && (Game.construtor == null || !Game.construtor.estaPosicionando())
				&& inventoryMenu.getHotbar().seletorEquipamentosAberto()) {
			return KeyEvent.VK_UNDEFINED;
		}

		// X E J COMPARTILHAM A MESMA ORDEM DE PRIORIDADE.
		return KeyEvent.VK_J;
	}

	private boolean comandoAtivo(int tecla) {
		if (direcionaisBloqueadosRetorno.contains(tecla)) return false;
		return teclasTeclado.contains(tecla) || teclasControle.contains(tecla)
				|| (tecla == KeyEvent.VK_J && acaoMousePressionada);
	}

	// Reaplica somente estados contínuos; confirmar, pular e atacar continuam por
	// toque.
	public void sincronizarControle() {
		atualizarBloqueioTransicao();

		boolean livre = !player.celebrandoPremio() && !inventoryMenu.getInventory().jornada().falando() && inventoryMenu.getInventory().jornada().menu()==null
                && !Game.menuInicial.estaAberto() && Game.sceneManager != null
				&& !Game.sceneManager.estaEmTransicao() && !inventoryMenu.estaAberto() && !inventoryMenu.estaAbrindoBau()
				&& !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& (Game.construtor == null || !Game.construtor.estaPosicionando())
				&& (Game.editorBau == null || !Game.editorBau.estaAtivo()) && !Game.estudoMesa.estaAtivo();
		player.setLeft(livre && (comandoAtivo(KeyEvent.VK_A) || comandoAtivo(KeyEvent.VK_LEFT)));
		player.setRight(livre && (comandoAtivo(KeyEvent.VK_D) || comandoAtivo(KeyEvent.VK_RIGHT)));
		player.setUp(livre && (comandoAtivo(KeyEvent.VK_W) || comandoAtivo(KeyEvent.VK_UP)));
		// RECONHECE BAIXO NO MAPA E NOS CENÁRIOS LATERAIS.
		player.setDown(livre && (comandoAtivo(KeyEvent.VK_S) || comandoAtivo(KeyEvent.VK_DOWN)));
		player.setCorridaPressionada(
				livre && !(Game.sceneManager.getCurrentScene() instanceof WorldMap) && comandoAtivo(KeyEvent.VK_L));
		if (!livre || !comandoAtivo(KeyEvent.VK_K))
			player.setPuloPressionado(false);
		if (!livre || !comandoAtivo(KeyEvent.VK_J))
			player.definirBombeamentoContinuo(false);
		if (!livre || !comandoAtivo(KeyEvent.VK_U)) {
		    player.setUsoFerramentaContinuo(false);
		}
	}



	public void soltarControle() {
		for (int tecla : new java.util.HashSet<>(teclasControle)) {
			comandoControle(tecla, false);
		}

		sincronizarControle();
	}

	private Player player;
	private InventoryMenu inventoryMenu;
	private boolean sPressionado;
	private Scene cenaEmColeta;
	private Scene cenaEmDescarte;
	private boolean jPressionado;
	private boolean iPressionado;
	private boolean uPressionado;
	private boolean backspacePressionado;
	private static final int INTERVALO_PEGAR_ITEM_MS = 100;
	private final Timer repeticaoItem;

	// GUARDA OS DIRECIONAIS PRESSIONADOS DURANTE O POSICIONAMENTO.
	private final java.util.Set<Integer> direcionaisConstrucao = new java.util.HashSet<>();
	private Timer repeticaoConstrucao = null;
	private long inicioMovimentoConstrucao;

	// =====================================================
	// CONSTRUTOR
	// =====================================================

	public Keyboard(Player player, InventoryMenu inventoryMenu) {

		this.player = player;

		// USA O MESMO INVENTÁRIO CRIADO PELO GAME
		this.inventoryMenu = inventoryMenu;
		// REPETE NO MESMO FLUXO DOS EVENTOS DO TECLADO.
		repeticaoItem = new Timer(INTERVALO_PEGAR_ITEM_MS, event -> {
			if (iPressionado && inventoryMenu.estaAberto()) {
				inventoryMenu.pegarUmItem();
			} else {
				repeticaoItemParar();
			}
		});
		// UMA PAUSA CURTA PERMITE PEGAR SÓ UMA UNIDADE COM UM TOQUE.
		repeticaoItem.setInitialDelay(250);

		// CONTROLA A REPETIÇÃO SEM DEPENDER DA VELOCIDADE DO TECLADO DO WINDOWS.
		repeticaoConstrucao = new Timer(90, event -> {
			if (Game.construtor == null || !Game.construtor.estaPosicionando() || direcionaisConstrucao.isEmpty()) {

				pararRepeticaoConstrucao();
				return;
			}

			moverDirecionaisConstrucao();

			long tempoMs = (System.nanoTime() - inicioMovimentoConstrucao) / 1_000_000L;

			// DIMINUI O INTERVALO PARA AUMENTAR A VELOCIDADE.
			int intervalo;

			if (tempoMs < 500) {
				intervalo = 90;
			} else if (tempoMs < 1000) {
				intervalo = 45;
			} else if (tempoMs < 1500) {
				intervalo = 20;
			} else {
				intervalo = 10;
			}

			repeticaoConstrucao.setDelay(intervalo);
		});

		// UM TOQUE CURTO MOVE APENAS UM PIXEL.
		repeticaoConstrucao.setInitialDelay(250);

	}

	public boolean seletorFerramentasAberto() {
		return inventoryMenu.getHotbar().seletorEquipamentosAberto();
	}

	// IDENTIFICA AS TECLAS USADAS PARA POSICIONAR A CONSTRUÇÃO.
	private boolean ehDirecionalConstrucao(int tecla) {
		return tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT || tecla == KeyEvent.VK_D
				|| tecla == KeyEvent.VK_RIGHT || tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP
				|| tecla == KeyEvent.VK_S || tecla == KeyEvent.VK_DOWN;
	}

	// INICIA O MOVIMENTO SOMENTE NO PRIMEIRO PRESSIONAMENTO.
	private void pressionarDirecionalConstrucao(int tecla) {
		// IGNORA AS REPETIÇÕES AUTOMÁTICAS ENVIADAS PELO WINDOWS.
		if (!direcionaisConstrucao.add(tecla)) {
			return;
		}

		moverDirecionaisConstrucao();

		if (!repeticaoConstrucao.isRunning()) {
			inicioMovimentoConstrucao = System.nanoTime();
			repeticaoConstrucao.setDelay(90);
			repeticaoConstrucao.restart();
		}
	}

	// ENVIA MOVIMENTOS DE UM PIXEL PARA O CONSTRUTOR.
	private void moverDirecionaisConstrucao() {
		boolean esquerda = direcionaisConstrucao.contains(KeyEvent.VK_A)
				|| direcionaisConstrucao.contains(KeyEvent.VK_LEFT);

		boolean direita = direcionaisConstrucao.contains(KeyEvent.VK_D)
				|| direcionaisConstrucao.contains(KeyEvent.VK_RIGHT);

		boolean cima = direcionaisConstrucao.contains(KeyEvent.VK_W) || direcionaisConstrucao.contains(KeyEvent.VK_UP);

		boolean baixo = direcionaisConstrucao.contains(KeyEvent.VK_S)
				|| direcionaisConstrucao.contains(KeyEvent.VK_DOWN);

		int dx = (direita ? 1 : 0) - (esquerda ? 1 : 0);
		int dy = (baixo ? 1 : 0) - (cima ? 1 : 0);

		if (dx != 0 || dy != 0) {
			Game.construtor.mover(dx, dy);
		}
	}

	// PARA A REPETIÇÃO E REINICIA A ACELERAÇÃO.
	private void pararRepeticaoConstrucao() {
		if (Game.construtor != null) {
			for (int tecla : new int[] { KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_LEFT,
					KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN }) {
				Game.construtor.definirTecla(tecla, false);
			}
		}
		repeticaoConstrucao.stop();
		direcionaisConstrucao.clear();
		inicioMovimentoConstrucao = 0;
	}

	private void repeticaoItemParar() {
		repeticaoItem.stop();
	}

	@Override
	public void focusLost(FocusEvent e) {
		inventoryMenu.soltarBotoesFabricacao();

		tabPressionado = false;
        espacoPressionado = escapePressionado = false;
		acaoMousePressionada = false;
		voltarEdicaoPressionado = false;

		if (Game.editorBau != null && Game.editorBau.estaAtivo()) {
			Game.editorBau.cancelar();
		}

		teclasTeclado.clear();
		teclasControle.clear();
		Game.estudoMesa.pararTransferenciaXp();

		// EVITA MOVIMENTO PRESO AO SAIR DA JANELA DO JOGO.
		pararRepeticaoConstrucao();

		inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);
		repeticaoItemParar();
		iPressionado = false;
		jPressionado = false;
		sPressionado = false;
		uPressionado = false;
        inventoryMenu.soltarVenda();
		backspacePressionado = false;
		pararComandosDoPlayer();
		if (Game.construtor != null && Game.construtor.estaPosicionando())
			Game.construtor.cancelar();
	}

	@Override
	public void focusGained(FocusEvent e) {
	}

	// PARA QUALQUER MOVIMENTO OU AÇÃO PENDENTE DO JOGODARO
	private void pararComandosDoPlayer() {

		// DESATIVA A CORRIDA AO ABRIR MENUS OU PERDER O FOCO DA JANELA.
		player.setCorridaPressionada(false);
		player.setUsoFerramentaContinuo(false);
		player.setPuloPressionado(false);
		player.definirBombeamentoContinuo(false);
		player.cancelarDescidaApoio();
		pararColetaContinua();
		pararDescarteContinuo();

		player.setUp(false);
		player.setDown(false);
		player.setLeft(false);
		player.setRight(false);
		player.cancelarAcao();

	}

	private void pararDescarteContinuo() {
		if (cenaEmDescarte != null) {
			cenaEmDescarte.setDescarteContinuo(false);
			cenaEmDescarte = null;
		}
	}

	private void pararColetaContinua() {
		if (cenaEmColeta != null) {
			cenaEmColeta.setColetaContinua(false);
			cenaEmColeta = null;
		}
	}

	public void prepararTrocaDeMenu(Player jogador) {
		pararRepeticaoConstrucao();
		repeticaoItemParar();
		pararComandosDoPlayer();

		teclasTeclado.clear();
		teclasControle.clear();
		Game.estudoMesa.pararTransferenciaXp();

		iPressionado = false;
		sPressionado = false;
		uPressionado = false;
        inventoryMenu.soltarVenda();
		backspacePressionado = false;

		// J será liberado no keyReleased.
		// Isso evita confirmar duas telas com o mesmo pressionamento.
		this.player = jogador;
	}

	// =====================================================
	// TECLA PRESSIONADA
	// =====================================================

	@Override
	public void keyPressed(KeyEvent e) {
		atualizarBloqueioTransicao();
		int tecla = e.getKeyCode();

		boolean novo = teclasTeclado.add(tecla);
        if(novo)Dicas.teclado();
        if (!novo && (player.celebrandoPremio() || tecla == KeyEvent.VK_M)) return;
        if (player.celebrandoPremio() && tecla == KeyEvent.VK_F5) { player.iniciarIdleAoEntrar(); return; }
		if (tecla == KeyEvent.VK_F5 && Game.sceneManager != null && !Game.menuInicial.estaAberto()) {
			if (novo) Game.saves.solicitarSalvar();
			return;
		}
		if (!novo && inventoryMenu.estaComAmoladorAberto()) return;
		if (ehDirecionalConstrucao(tecla)) atualizarBloqueioTransicao();

		if (!novo && Game.estudoMesa.estaAtivo()
				&& (tecla == KeyEvent.VK_J || tecla == KeyEvent.VK_ENTER || tecla == KeyEvent.VK_K
						|| tecla == KeyEvent.VK_TAB || tecla == KeyEvent.VK_U))
			return;

		if (tecla == KeyEvent.VK_J && acaoMousePressionada) {
			return;
		}

		if (!teclasControle.contains(tecla) || !novo) {
			processarPressionamento(tecla);
		}
	}

	public boolean atualizarSeletorAnalogico(double x, double y, boolean iniciar) {

		var hotbar = inventoryMenu.getHotbar();

		boolean bloqueado = Game.menuInicial.estaAberto() || Game.sceneManager == null
				|| Game.sceneManager.estaEmTransicao() || inventoryMenu.estaAberto() || Game.estudoMesa.estaAtivo()
				|| (Game.construtor != null && Game.construtor.estaPosicionando())
				|| (Game.editorBau != null && Game.editorBau.estaAtivo()) || player.estaPuxandoCarroca()
				|| player.estaUsandoFerramenta();

		if (!bloqueado) {
			bloqueado = Game.sceneManager.getCurrentScene() instanceof WorldMap;
		}

		if (bloqueado) {
			if (!iniciar) {
				hotbar.fecharSeletorEquipamentos(false);
			}
			return false;
		}

		if (iniciar) {
			// Um seletor já aberto pelo teclado continua sob seu controle.
			if (hotbar.seletorEquipamentosAberto()) {
				return false;
			}

			pararComandosDoPlayer();
			hotbar.abrirSeletorEquipamentos();
		}

		if (!hotbar.seletorEquipamentosAberto()) {
			return false;
		}

		hotbar.selecionarEquipamentoPorDirecao(x, y);
		return true;
	}

	public void finalizarSeletorAnalogico(boolean confirmar) {
		inventoryMenu.getHotbar().fecharSeletorEquipamentos(confirmar);

		sincronizarControle();
	}

	private boolean abrirManutencaoSerra() {
		if (player.temTransporteTroncos() || player.estaCarregandoEscada()
				|| !Game.sceneManager.getCurrentScene().abrirSerraParaManutencao(player, inventoryMenu)) {
			return false;
		}
		prepararEntradaMenu();
		return true;
	}

	private boolean abrirSerraSobCobertura() {
		if (player.estaCarregandoEscada()
				|| !Game.sceneManager.getCurrentScene().abrirSerraSobCoberturaEmContato(player, inventoryMenu)) {
			return false;
		}
		prepararEntradaMenu();
		return true;
	}

	private void prepararEntradaMenu() {
		inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);
		pararColetaContinua();
		pararDescarteContinuo();
		repeticaoItemParar();
		pararComandosDoPlayer();
		player.iniciarIdleAoEntrar();
	}

	private void processarPressionamento(int tecla) {
        if (player.celebrandoPremio()) {
            player.iniciarIdleAoEntrar();
            if (tecla!=KeyEvent.VK_BACK_SPACE && tecla!=KeyEvent.VK_PAUSE && tecla!=KeyEvent.VK_M) return;
        }
		if (direcionaisBloqueadosRetorno.contains(tecla)) return;
		if (Game.sceneManager != null && !Game.sceneManager.estaEmTransicao() && !Game.menuInicial.estaAberto()) {
			Scene cena = Game.sceneManager.getCurrentScene();
			var jornada=inventoryMenu.getInventory().jornada();
            if(jornada.falando()){
                switch(tecla) {
                    case KeyEvent.VK_K -> jornada.voltarPergunta();
                    case KeyEvent.VK_W,KeyEvent.VK_UP -> jornada.moverVertical(-1);
                    case KeyEvent.VK_S,KeyEvent.VK_DOWN -> jornada.moverVertical(1);
                    case KeyEvent.VK_A,KeyEvent.VK_LEFT -> jornada.moverOpcao(-1);
                    case KeyEvent.VK_D,KeyEvent.VK_RIGHT -> jornada.moverOpcao(1);
                }
                if(tecla==KeyEvent.VK_J && !jPressionado){
                    jPressionado=true;
                    if(world.Rota.conversaExterna(cena))jornada.avancarFala();
                    else cena.falarComLenhador(player);
                }
                return;
            }
            var entrega=jornada.menu();
            if(entrega!=null){
                if(tecla==KeyEvent.VK_J && jPressionado)return;
                if(tecla==KeyEvent.VK_J)jPressionado=true;
                entrega.tecla(tecla);
                return;
            }
            if (tecla==KeyEvent.VK_M && !Game.estudoMesa.estaAtivo()
                    && (!inventoryMenu.estaAberto() || inventoryMenu.estaComMissoesAbertas())
                    && !Game.construtor.estaPosicionando() && !Game.editorBau.estaAtivo()) {
                prepararEntradaMenu();
                inventoryMenu.alternarMissoes();
                return;
            }
            if (cena instanceof world.CaisDeDesembarque cais && cais.oficinaAberta()) {
				boolean novoJ = tecla == KeyEvent.VK_J && !jPressionado;
				if (tecla == KeyEvent.VK_J) jPressionado = true;
				if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
				cais.teclaOficina(tecla, novoJ);
				return;
			}
			if (cena instanceof world.SalaDoSubmarino submarino && submarino.painelAberto()) {
				boolean novoJ = tecla == KeyEvent.VK_J && !jPressionado;
				if (tecla == KeyEvent.VK_J) jPressionado = true;
				if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
				submarino.receberTecla(tecla, novoJ);
				return;
			}
			if (cena instanceof SalaDeMaquinas sala && sala.painelMotorAberto()) {
				boolean novoJ = tecla == KeyEvent.VK_J && !jPressionado;
				if (tecla == KeyEvent.VK_J) jPressionado = true;
				if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
				sala.receberTeclaMotor(tecla, novoJ);
				return;
			}
			if (cena instanceof BarcoInterior cabine && cabine.menuVolanteAberto()) {
				boolean novoJ = tecla == KeyEvent.VK_J && !jPressionado;
				if (tecla == KeyEvent.VK_J) jPressionado = true;
				if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
				cabine.receberTeclaVolante(tecla, novoJ);
				return;
			}
			if (cena instanceof NavegacaoBarco navegacao) {
				if (navegacao.perguntaAberta()) {
					boolean novoJ = tecla == KeyEvent.VK_J && !jPressionado;
					if (tecla == KeyEvent.VK_J) jPressionado = true;
					navegacao.responderPergunta(tecla, novoJ);
					return;
				}
				if (navegacao.aceitaDirecao()) {
					switch (tecla) {
						case KeyEvent.VK_A, KeyEvent.VK_LEFT -> player.setLeft(true);
						case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> player.setRight(true);
						case KeyEvent.VK_W, KeyEvent.VK_UP -> player.setUp(true);
						case KeyEvent.VK_S, KeyEvent.VK_DOWN -> player.setDown(true);
						case KeyEvent.VK_U -> {
							if (!uPressionado) navegacao.abrirPergunta();
							uPressionado = true;
						}
						case KeyEvent.VK_J -> {
							if (!jPressionado) navegacao.interagirPorta(player);
							jPressionado = true;
						}
						default -> { }
					}
				}
				return;
			}
		}
		if (tecla == KeyEvent.VK_PAUSE) tecla = KeyEvent.VK_BACK_SPACE;

		if (tecla == KeyEvent.VK_BACK_SPACE && !Game.menuInicial.estaAberto()) {
			if (backspacePressionado) return;
			backspacePressionado = true;
            
			if (inventoryMenu.estaAbrindoBau()) inventoryMenu.cancelarAberturaBau();
			if (Game.estudoMesa.estaAtivo()) Game.estudoMesa.solicitarFechar();
			inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();
			inventoryMenu.alternarMochila();
			return;
		}

		if (inventoryMenu.estaAbrindoBau()) {
			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE)
				inventoryMenu.cancelarAberturaBau();
			return;
		}

		if (tecla == KeyEvent.VK_SPACE) {
            if (espacoPressionado) return;
            espacoPressionado = true;
        }
        if (tecla == KeyEvent.VK_ESCAPE) {
            if (escapePressionado) return;
            escapePressionado = true;
        }

        // Enquanto escolhe a ferramenta, os comandos ficam no seletor.
		if (inventoryMenu.getHotbar().seletorEquipamentosAberto()) {

			if (tecla == KeyEvent.VK_J) {
				jPressionado = true;
				finalizarSeletorAnalogico(true);
				return;
			}

			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_SPACE || tecla == KeyEvent.VK_ESCAPE) {
                finalizarSeletorAnalogico(false);
                if (tecla == KeyEvent.VK_ESCAPE) {
                    pararComandosDoPlayer();
                    inventoryMenu.alternar();
                }
				return;
			}

			if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT || tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP
					|| tecla == KeyEvent.VK_Q) {

				inventoryMenu.getHotbar().moverSeletorEquipamentos(-1);

			} else if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT || tecla == KeyEvent.VK_S
					|| tecla == KeyEvent.VK_DOWN || tecla == KeyEvent.VK_O) {

				inventoryMenu.getHotbar().moverSeletorEquipamentos(1);
			}

			return;
		}

		if (inventoryMenu.estaComOficinaAberta()) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();
			if (tecla == KeyEvent.VK_J) {
				if (jPressionado)
					return;
				jPressionado = true;
			}
			if (tecla == KeyEvent.VK_U) {
				if (uPressionado) return;
				uPressionado = true;
			}
			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {
				voltarEdicaoPressionado = true;
			}
			if (tecla == KeyEvent.VK_TAB) {
				if (tabPressionado)
					return;
				tabPressionado = true;
			}
			inventoryMenu.receberTeclaOficina(tecla);
			return;
		}

		if (Game.estudoMesa.estaAtivo()) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();

			if (Game.estudoMesa.estaNaAbaInventario()) {
				if (tecla == KeyEvent.VK_TAB) {
					if (!tabPressionado) {
						inventoryMenu.alternarPainelConstrucao();
						tabPressionado = true;
					}
					return;
				}
			}

			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {

				// Evita que segurar K provoque um pulo ao fechar.
				voltarEdicaoPressionado = true;
			}
			Game.estudoMesa.receberTecla(tecla);

			return;
		}

		if (Game.menuInicial.estaAberto()) {
			pararComandosDoPlayer();

			if (tecla == KeyEvent.VK_J) {
				// UMA CONFIRMAÇÃO POR PRESSIONAMENTO.
				if (!jPressionado) {
					Game.menuInicial.receberTecla(tecla);
				}

				jPressionado = true;
			} else {
				Game.menuInicial.receberTecla(tecla);
			}

			return;
		}

		// Evita que segurar K cancele o editor e depois faça o jogador pular.
		if (voltarEdicaoPressionado && (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE)) {
			return;
		}

		if (!inventoryMenu.estaAberto() && Game.editorBau != null && Game.editorBau.estaAtivo()) {

			pararComandosDoPlayer();

			if (ehDirecionalConstrucao(tecla)) {
				Game.editorBau.definirTecla(tecla, true);

			} else if (tecla == KeyEvent.VK_J) {

				if (!jPressionado) {
					jPressionado = true;

					Audio.tocarConfirmar();
					Game.editorBau.confirmar();
				}

			} else if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {

				voltarEdicaoPressionado = true;

				if (tecla == KeyEvent.VK_K) {
					Audio.tocarColocarNoSlot();
				}
				Game.editorBau.voltar();
			}

			return;
		}

		if (!inventoryMenu.estaAberto() && Game.editorBau != null && Game.editorBau.estaAtivo()) {

			pararComandosDoPlayer();

			if (tecla == KeyEvent.VK_ESCAPE || tecla == KeyEvent.VK_K) {
				Game.editorBau.cancelar();
			}

			return;
		}

		boolean novoPressionamentoS = tecla == KeyEvent.VK_S && !sPressionado;
		boolean novoPressionamentoJ = tecla == KeyEvent.VK_J && !jPressionado;
		boolean novoPressionamentoI = tecla == KeyEvent.VK_I && !iPressionado;
		boolean novoPressionamentoU = tecla == KeyEvent.VK_U && !uPressionado;

		if (tecla == KeyEvent.VK_I) {
			iPressionado = true;
		}

		if (tecla == KeyEvent.VK_S) {
			sPressionado = true;
		}

		if (tecla == KeyEvent.VK_J) {
			jPressionado = true;
		}

		if (tecla == KeyEvent.VK_U) {
			uPressionado = true;
		}

		// RECEBE OS COMANDOS DO POSICIONAMENTO ANTES DO JOGADOR.
		if (!inventoryMenu.estaAberto() && Game.construtor != null && Game.construtor.estaPosicionando()) {

			if (ehDirecionalConstrucao(tecla)) {
				Game.construtor.definirTecla(tecla, true);

			} else if (tecla == KeyEvent.VK_J && novoPressionamentoJ) {
				pararRepeticaoConstrucao();
				Game.construtor.confirmar();

			} else if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {

				pararRepeticaoConstrucao();
				Game.construtor.cancelar();
			}

			return;
		}

		if (inventoryMenu.estaComAmoladorAberto()) {
			pararComandosDoPlayer();
			inventoryMenu.receberTeclaAmolador(tecla);
			return;
		}

		if (inventoryMenu.estaComLojaVovoAberta()) {
			pararComandosDoPlayer();
			if (tecla == KeyEvent.VK_J && !novoPressionamentoJ) return;
			if (tecla == KeyEvent.VK_U && !novoPressionamentoU) return;
			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
			inventoryMenu.receberTeclaLojaVovo(tecla);
			return;
		}

		if(inventoryMenu.teclaProfissao(tecla))return;
        if (inventoryMenu.estaComMissoesAbertas()) {
			pararComandosDoPlayer();
			if (tecla == KeyEvent.VK_J && !novoPressionamentoJ) return;
			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) voltarEdicaoPressionado = true;
			inventoryMenu.receberTeclaMissoes(tecla);
			return;
		}

		// Tab e o botão equivalente do controle alternam o painel de construção.
		if (tecla == KeyEvent.VK_TAB) {
			if (tabPressionado) {
				return;
			}

			tabPressionado = true;

			pararComandosDoPlayer();

			inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);

			inventoryMenu.alternarPainelConstrucao();
			return;
		}

		// Escape também abre a serra coberta ou que precisa de motor.
		if (tecla == KeyEvent.VK_ESCAPE
				&& !inventoryMenu.estaAberto()
				&& (abrirManutencaoSerra() || abrirSerraSobCobertura())) {
			return;
		}

		// O PAINEL RECEBE AS TECLAS ANTES DO INVENTÁRIO COMUM.
		if (inventoryMenu.estaComPainelConstrucaoAberto()) {
			pararComandosDoPlayer();

			if (tecla == KeyEvent.VK_J && !novoPressionamentoJ) {
				return;
			}

			if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {

				voltarEdicaoPressionado = true;
			}

			inventoryMenu.receberTeclaPainelConstrucao(tecla);
			return;
		}

		// =================================================
		// ABRIR / FECHAR INVENTÁRIO
		// ESCAPE
		// =================================================

		if (tecla == KeyEvent.VK_ESCAPE) {
			inventoryMenu.getHotbar().fecharSeletorEquipamentos(false);

			repeticaoItemParar();
			pararComandosDoPlayer();
			if (inventoryMenu.estaAberto()) inventoryMenu.alternar();
			else inventoryMenu.alternarMochila();

			return;
		}

		// =================================================
		// SE O INVENTÁRIO ESTIVER ABERTO
		// =================================================
		if (inventoryMenu.estaAberto()) {

			// K devolve o item, zera o corte selecionado ou sai do menu da serra.
			if (tecla == KeyEvent.VK_K && inventoryMenu.estaComSerraAberta()) {

				repeticaoItemParar();
				pararComandosDoPlayer();

				inventoryMenu.voltarNaSerra();

				// IMPEDE QUE K SEJA PROCESSADO COMO COMANDO DO JOGADOR.
				return;
			}

			if (inventoryMenu.estaComBauAberto()
					&& (tecla == KeyEvent.VK_PAGE_UP || tecla == KeyEvent.VK_PAGE_DOWN)) {
				if (inventoryMenu.trocarPaginaBau(tecla == KeyEvent.VK_PAGE_UP ? -1 : 1)) audios.Audio.tocarDirecional();
				return;
			}

			// K FECHA O MENU DO BAÚ.
			if (tecla == KeyEvent.VK_K && inventoryMenu.estaComBauAberto()) {

				repeticaoItemParar();
				pararComandosDoPlayer();
				inventoryMenu.alternar();
				return;
			}

			// K FECHA O INVENTÁRIO DO MARCENEIRO.
			if (tecla == KeyEvent.VK_K && inventoryMenu.estaComOficinaAberta()) {

				repeticaoItemParar();
				pararComandosDoPlayer();

				voltarEdicaoPressionado = true;
				inventoryMenu.alternar();

				return;
			}

			// K volta às abas; quando já está nelas, fecha o inventário.
			if (tecla == KeyEvent.VK_K) {
				repeticaoItemParar();
				pararComandosDoPlayer();
				voltarEdicaoPressionado = true;
				inventoryMenu.voltarOuFechar();
				return;
			}

			// ---------------------------------------------
			// CIMA
			// ---------------------------------------------

			if (tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP) {

				inventoryMenu.cima();
			}

			// ---------------------------------------------
			// BAIXO
			// ---------------------------------------------

			else if (tecla == KeyEvent.VK_S || tecla == KeyEvent.VK_DOWN) {

				inventoryMenu.baixo();
			}

			// ---------------------------------------------
			// ESQUERDA
			// ---------------------------------------------

			else if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT) {

				inventoryMenu.esquerda();
			}

			// ---------------------------------------------
			// DIREITA
			// ---------------------------------------------

			else if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT) {

				inventoryMenu.direita();
			}

			// ---------------------------------------------
			// CONFIRMAR
			// ---------------------------------------------

			else if (tecla == KeyEvent.VK_J) {

				// EXIGE SOLTAR E PRESSINAR J NOVEMTNE PARA COLOCAR A PILHA
				if (novoPressionamentoJ) {
					if (inventoryMenu.iniciarConstrucaoSelecionada()) {
						repeticaoItemParar();
						pararComandosDoPlayer();
					} else {
						inventoryMenu.confirmar();
					}
				}
			}

			else if (tecla == KeyEvent.VK_I) {
				if (novoPressionamentoI) {
					inventoryMenu.pegarUmItem();
					repeticaoItem.restart();
				}
			}
			else if (tecla == KeyEvent.VK_U && novoPressionamentoU) {
				if(!inventoryMenu.usarMochila())inventoryMenu.alternarFiltroCatalogo();
			}

			// IMPORTANTE:
			// NÃO DEIXA O PLAYER RECEBER AS TECLAS
			return;
		}

		// A carga ao alcance tem prioridade sobre os menus do cenário.
		boolean priorizarCarga = novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& Game.sceneManager.getCurrentScene() instanceof world.SceneRecursos recursosDaCena
				&& !player.estaEmPosturaBaixa() && !player.estaCarregandoEscada()
				&& recursosDaCena.temObjetoSoltoParaPegar(player);

		if (novoPressionamentoJ && !priorizarCarga && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& (inventoryMenu.getHotbar().getIndice() == 0 || inventoryMenu.getHotbar().getItemSelecionado() == null)
				&& !Game.sceneManager.getCurrentScene().temItemColetavel(player)
				&& Game.sceneManager.getCurrentScene().abrirBauEmContato(player, inventoryMenu)) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();
			player.iniciarIdleAoEntrar();
			return;
		}

		if ((tecla == KeyEvent.VK_J && novoPressionamentoJ || tecla == KeyEvent.VK_K)
				&& Game.sceneManager.getCurrentScene().comandoJangada(tecla == KeyEvent.VK_K)) return;

		if (tecla == KeyEvent.VK_I && Game.sceneManager.getCurrentScene() instanceof world.ConvesNoMar conves
				&& conves.pilotandoSubmarino()) {
			if (novoPressionamentoI) conves.alternarFarolSubmarino();
			return;
		}

		if (player.estaBombeando()) {
			if (novoPressionamentoJ) {
				player.repetirBombeamento();
				player.definirBombeamentoContinuo(true);
			}
			return;
		}

		if (novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& (world.Rota.interagir(Game.sceneManager.getCurrentScene(),player) || Game.sceneManager.getCurrentScene().falarComLenhador(player))) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(false);
			return;
		}

		if (novoPressionamentoJ && player.down && !(Game.sceneManager.getCurrentScene() instanceof WorldMap)
				&& !inventoryMenu.getHotbar().seletorEquipamentosAberto() && player.iniciarGolpeParaBaixo()) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(false);
			return;
		}

		// Com um item selecionado e de frente para o funil, J alimenta o triturador.
		// Fora do alcance dele, J ainda recolhe itens no chão.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap) && !player.estaUsandoFerramenta()
				&& !player.pegando && !player.colocando && !player.pegandoItem && !player.segurando
				&& !player.temTransporteTroncos() && !player.estaCarregandoEscada() && !player.estaPuxandoCarroca()) {

			Scene cena = Game.sceneManager.getCurrentScene();

			var barra = inventoryMenu.getHotbar();
			var pilha = barra.getItemSelecionado();
			if (barra.getIndice() > 0 && pilha != null
					&& !player.estaNaEscada() && !player.estaEmPosturaBaixa()
					&& cena.destinoItemNoTriturador(player, pilha) != null) {
				pararColetaContinua();
				repeticaoItemParar();
				player.setAction(false);
				cenaEmDescarte = cena;
				cena.solicitarDescarte(barra.getIndice());
				cena.setDescarteContinuo(true);
				return;
			}

			if (priorizarCarga) {
				pararColetaContinua();
				pararDescarteContinuo();
				repeticaoItemParar();
				player.setAction(true);
				return;
			}

			if (cena.temItemColetavel(player)) {
				pararDescarteContinuo();
				repeticaoItemParar();

				player.setAction(false);

				cenaEmColeta = cena;
				cena.solicitarColeta();
				cenaEmColeta.setColetaContinua(true);

				return;
			}
		}

		// A carroça precede as demais interações após a coleta.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap)
				&& !player.estaEmPosturaBaixa()
				&& Game.sceneManager.getCurrentScene().temInteracaoCarrocaPrioritaria(player)) {

			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();

			player.setAction(true);
			return;
		}


		if (novoPressionamentoJ && Game.sceneManager.getCurrentScene().encontrarBaldeAoAlcance(player) != null) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(true);
			return;
		}

		if (novoPressionamentoJ && Game.sceneManager.getCurrentScene().acionarBombaDagua(player)) {
			player.definirBombeamentoContinuo(true);
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(false);
			return;
		}

		if (novoPressionamentoJ && Game.sceneManager.getCurrentScene().abrirForjaEmContato(player, inventoryMenu)) {
			pararComandosDoPlayer();
			repeticaoItemParar();
			player.iniciarIdleAoEntrar();
			return;
		}

		// O contato com a serra precede as demais interações do cenário.
		if (novoPressionamentoJ
				&& Game.sceneManager.getCurrentScene().abrirSerraEmContato(player, inventoryMenu)) {
			prepararEntradaMenu();
			return;
		}

		if (player.estaEmPosturaBaixa() && tecla == KeyEvent.VK_J) return;

		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && player.temCargaQueImpedeNado()
				&& Game.sceneManager.getCurrentScene().jogadorEstaNaAgua()) {
			pararColetaContinua();
			pararDescarteContinuo();
			player.setAction(true);
			return;
		}

		if (tecla == KeyEvent.VK_J && novoPressionamentoJ
				&& !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !player.segurando && !player.temTransporteTroncos() && !player.estaPuxandoCarroca()
				&& !player.pegando && !player.colocando && !player.pegandoItem && !player.estaUsandoFerramenta()) {
			var pilha = inventoryMenu.getHotbar().getItemSelecionado();
			var cena = Game.sceneManager.getCurrentScene();
			if (cena instanceof world.SceneRecursos recursos && pilha != null && pilha.getTipo() == items.TipoItem.AMOLADOR) {
				pararColetaContinua();
				pararDescarteContinuo();
				repeticaoItemParar();
				recursos.solicitarColocacaoAmolador(inventoryMenu.getHotbar().getIndice());
				return;
			}
			if (cena instanceof world.SceneRecursos recursos) {
				var amolador = recursos.encontrarAmolador(player);
				if (amolador != null && inventoryMenu.abrirAmolador(amolador)) {
					pararColetaContinua();
					pararDescarteContinuo();
					repeticaoItemParar();
					pararComandosDoPlayer();
					return;
				}
			}
			if (!(cena instanceof WorldMap) && pilha != null && pilha.getTipo() == items.TipoItem.LAMPIAO) {
				pararColetaContinua();
				pararDescarteContinuo();
				cena.solicitarColocacaoLampiao(inventoryMenu.getHotbar().getIndice());
				return;
			}
		}

		if (tecla == KeyEvent.VK_J && novoPressionamentoJ
				&& Game.sceneManager.abrirLojaDaVovo(inventoryMenu)) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();
			return;
		}

        // Diante da escada, a carga nas mãos e os objetos do chão vêm primeiro.
        if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
                && !player.estaCarregandoEscada()
                && !(Game.sceneManager.getCurrentScene() instanceof WorldMap)
                && Game.sceneManager.getCurrentScene().temEscadaEmContato(player)
                && !player.estaUsandoFerramenta() && !player.pegando && !player.colocando && !player.pegandoItem) {
            Scene cena = Game.sceneManager.getCurrentScene();
            repeticaoItemParar();
            pararColetaContinua();
            pararDescarteContinuo();
            if (player.segurando || player.temTransporteTroncos() || player.estaPuxandoCarroca()) {
                player.setAction(true);
            } else if (cena.temItemColetavel(player)) {
                player.setAction(false);
                cenaEmColeta = cena;
                cena.solicitarColeta();
                cena.setColetaContinua(true);
            } else if (cena.temCargaSoltaParaPegar(player)) {
                player.setAction(true);
            } else if (inventoryMenu.getHotbar().getIndice() != 0
                    && inventoryMenu.getHotbar().getItemSelecionado() != null) {
                player.setAction(false);
                cenaEmDescarte = cena;
                cena.setDescarteContinuo(true);
            } else {
                player.setAction(true);
            }
            return;
        }


		// Diante da porta, primeiro recolhe o que estiver no chão; depois permite atravessar com a carga.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& Game.sceneManager.getCurrentScene().temPortaEmContato(player)
				&& !player.estaUsandoFerramenta() && !player.pegando && !player.colocando && !player.pegandoItem) {
			Scene cena = Game.sceneManager.getCurrentScene();
			if (!player.segurando && !player.temTransporteTroncos() && !player.estaCarregandoEscada()
					&& !player.estaPuxandoCarroca() && cena.temItemColetavel(player)) {
				pararDescarteContinuo(); repeticaoItemParar(); player.setAction(false);
				cenaEmColeta = cena; cena.solicitarColeta(); cena.setColetaContinua(true);
				return;
			}
			if (cena.temObjetoSoltoParaPegar(player)) {
				pararColetaContinua(); pararDescarteContinuo(); repeticaoItemParar();
				player.setAction(true);
				return;
			}
			if (cena.interagirPorta(player)) {
				repeticaoItemParar(); pararComandosDoPlayer();
				return;
			}
		}

		// Direcional + J/X na escada guarda a carga, mesmo perto de uma serra.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && player.estaNaEscada()
				&& player.temTransporteTroncos() && player.left != player.right
				&& !inventoryMenu.getHotbar().seletorEquipamentosAberto()) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(true);
			return;
		}

		if (tecla == KeyEvent.VK_J && novoPressionamentoJ
				&& !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& (Game.sceneManager.getCurrentScene().encontrarCargaOmbroAoAlcance(player) != null
					|| Game.sceneManager.getCurrentScene().encontrarLampiaoNoChao(player) != null
					|| Game.sceneManager.getCurrentScene().encontrarTrituradorAoAlcance(player) != null)) {
			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			player.setAction(true);
			return;
		}

		// J NA MESA PRONTA INICIA A ANIMAÇÃO DE SENTAR.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {

			Scene cena = Game.sceneManager.getCurrentScene();

			construcao.MesaEstudos mesa = cena.encontrarMesaEstudosEmContato(player);

			if (mesa != null && Game.estudoMesa.solicitar(mesa, cena)) {

				pararColetaContinua();
				pararDescarteContinuo();
				repeticaoItemParar();
				pararComandosDoPlayer();

				return;
			}
		}

		// Colocar ou lançar o item fora das mesas.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {

			if (player.estaUsandoFerramenta() || player.pegando || player.colocando || player.pegandoItem) {
				return;
			}

			// Objeto carregado nas mãos/ombro:
			// o cenário executa a colocação existente.
			if (player.segurando || player.temTransporteTroncos() || player.estaCarregandoEscada()) {

				pararColetaContinua();
				pararDescarteContinuo();
				repeticaoItemParar();

				player.setAction(true);
				return;
			}

			// Abre a fornalha antes de descartar o combustível selecionado.
			if (inventoryMenu.getHotbar().getIndice() != 0 && inventoryMenu.getHotbar().getItemSelecionado() != null) {
				Scene cena = Game.sceneManager.getCurrentScene();
				var tipo = inventoryMenu.getHotbar().getItemSelecionado().getTipo();
				if (construcao.Fornalha.aceitaAbastecimento(tipo) && cena.abrirFornalhaEmContato(player, inventoryMenu)) {
					pararColetaContinua();
					pararDescarteContinuo();
					repeticaoItemParar();
					pararComandosDoPlayer();
					player.iniciarIdleAoEntrar();
					return;
				}

				pararColetaContinua();
				repeticaoItemParar();

				player.setAction(false);

				cenaEmDescarte = cena;
				var alcanceBau = player.getHitbox();
				alcanceBau.grow(8, 2);
				if (cena.colideComBau(alcanceBau)) cena.solicitarDescarte(inventoryMenu.getHotbar().getIndice());
				cenaEmDescarte.setDescarteContinuo(true);
				return;
			}
		}


		// J NA BANCADA PRONTA ABRE AS RECEITAS Das oficinas
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap)
				&& (Game.sceneManager.getCurrentScene()
			            .abrirFornalhaEmContato(player, inventoryMenu)
			    || Game.sceneManager.getCurrentScene()
			            .abrirFerreiroEmContato(player, inventoryMenu)
			    || Game.sceneManager.getCurrentScene()
			            .abrirMarceneiroEmContato(player, inventoryMenu))) {

			pararColetaContinua();
			pararDescarteContinuo();
			repeticaoItemParar();
			pararComandosDoPlayer();

			player.iniciarIdleAoEntrar();
			return;
		}


		// PEGAR E SOLTAR ITENS TEM PRIORIDADE SOBRE AS INTERAÇÕES.
		if (tecla == KeyEvent.VK_J && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& !(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {

			// Segurar J não deve acabar abrindo uma máquina.
			if (!novoPressionamentoJ) {
				return;
			}

			if (player.estaUsandoFerramenta() || player.pegando || player.colocando || player.pegandoItem) {
				return;
			}

			Scene cena = Game.sceneManager.getCurrentScene();

			// Primeiro, coloca o objeto carregado no chão.
			// Também preserva J para soltar a carroça.
			if (player.segurando || player.temTransporteTroncos() || player.estaCarregandoEscada()
					|| player.estaPuxandoCarroca()) {

				pararColetaContinua();
				pararDescarteContinuo();

				player.setAction(true);
				return;
			}

			// Depois, coleta os itens soltos ao alcance.
			if (cena.temItemColetavel(player)) {
				pararDescarteContinuo();
				player.setAction(false);

				cenaEmColeta = cena;
				cena.solicitarColeta();
				cenaEmColeta.setColetaContinua(true);
				return;
			}

			// Sem item coletável, descarta o item selecionado.
			// O slot 0 continua reservado aos equipamentos.
			if (inventoryMenu.getHotbar().getIndice() != 0 && inventoryMenu.getHotbar().getItemSelecionado() != null) {

				pararColetaContinua();
				player.setAction(false);

				cenaEmDescarte = cena;
				cenaEmDescarte.setDescarteContinuo(true);
				return;
			}
		}

		// J ENTRA OU SAI PELA PORTA.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& Game.sceneManager.getCurrentScene().interagirPorta(player)) {

			repeticaoItemParar();
			pararComandosDoPlayer();
			return;
		}

		// ENVIA J PARA OS OBJETOS PRIORITÁRIOS.
		if (tecla == KeyEvent.VK_J && novoPressionamentoJ && !inventoryMenu.getHotbar().seletorEquipamentosAberto()
				&& Game.sceneManager.getCurrentScene().temInteracaoObjetoPrioritaria(player)) {

			// IMPEDE QUE J INICIE O DESCARTE DE ITENS DA HOTBAR.
			pararDescarteContinuo();

			// A CENA EXECUTA A PEGADA, A TRANSFERÊNCIA OU A PUXADA.
			player.setAction(true);
			return;
		}

		// RESERVA J PARA SOLTAR A CARROÇA, SEM DESCARTAR ITENS.
		if (player.estaPuxandoCarroca()) {
			if (tecla == KeyEvent.VK_J) {
				player.setAction(true);
				return;
			}

			// BLOQUEIA COLETA, FERRAMENTAS E EQUIPAMENTOS DURANTE A PUXADA.
			if (tecla == KeyEvent.VK_S || tecla == KeyEvent.VK_U || tecla == KeyEvent.VK_SPACE
					|| tecla == KeyEvent.VK_ESCAPE) {
				return;
			}
		}

		// =================================================
		// PLAYER
		// =================================================
		if (tecla == KeyEvent.VK_SPACE) {
			// NO MAPA TOPDOWN, NÃO ABRE O SELETOR DE FERRAMENTAS.
			if (Game.sceneManager.getCurrentScene() instanceof WorldMap) {
				return;
			}

			pararComandosDoPlayer();
			inventoryMenu.getHotbar().abrirSeletorEquipamentos();
			return;
		}

		if (inventoryMenu.getHotbar().seletorEquipamentosAberto()) {
			if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT || tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP
					|| tecla == KeyEvent.VK_Q) {
				inventoryMenu.getHotbar().moverSeletorEquipamentos(-1);
			} else if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT || tecla == KeyEvent.VK_S
					|| tecla == KeyEvent.VK_DOWN || tecla == KeyEvent.VK_O) {
				inventoryMenu.getHotbar().moverSeletorEquipamentos(1);
			}
			return;
		}

		// ATIVA A CORRIDA NOS CENARIOS LATERAIS AO SEGURAR L.
		if (tecla == KeyEvent.VK_L) {
			if (!(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {
				player.setCorridaPressionada(true);
			}
			return;
		}

		if (tecla == KeyEvent.VK_K) {
			if (!(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {
				if (player.down) player.solicitarDescidaApoio();
				player.setPuloPressionado(true);
			}
			return;
		}

		if (tecla == KeyEvent.VK_U) {
			if (novoPressionamentoU && !(Game.sceneManager.getCurrentScene() instanceof WorldMap)) {
				// O TICK DO PLAYER PAUSA A CAMINHADA DURANTE O GOLPE, SEM ESQUECER A DIREÇÃO.
				pararColetaContinua();
				pararDescarteContinuo();
				player.setAction(false);
				var barra=inventoryMenu.getHotbar();
                var fruta=barra.getItemSelecionado();
                if(fruta!=null && fruta.getTipo().cura()>0){
                    if(player.getVida()>0 && player.getVida()<Player.VIDA_MAXIMA
                            && !player.segurando && !player.estaUsandoFerramenta()
                            && barra.retirarDoSlot(barra.getIndice(),fruta.getTipo(),1)==1){
                        player.setVida(player.getVida()+fruta.getTipo().cura());
                        audios.Audio.tocarConfirmar();
                    }
                    return;
                }
                player.setUsoFerramentaContinuo(player.iniciarUsoFerramentaDirecional());
			}

			return;
		}

		// IMPEDE NOVAS AÇÕES E TROCAS DE HOTBAT DRUANTE O GOLPE
		if (player.estaUsandoFerramenta()) {
			// GUARDA TAMBÉM DIREÇÕES PRESSIONADAS DEPOIS QUE O ATAQUE COMEÇOU.
			if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT)
				player.setLeft(true);
			else if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT)
				player.setRight(true);
			else if (tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP)
				player.setUp(true);
			return;
		}

		if (tecla == KeyEvent.VK_Q) {
			inventoryMenu.getHotbar().esquerda();
			Audio.tocarDirecional();
			return;

		}

		else if (tecla == KeyEvent.VK_O) {
			inventoryMenu.getHotbar().direita();
			Audio.tocarDirecional();
			return;
		}

		if (tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP) {

			player.setUp(true);
		}

		else if (tecla == KeyEvent.VK_S || tecla == KeyEvent.VK_DOWN) {
			// PERMITE COMBINAR BAIXO COM O BOTÃO DE PULO.
			if (!player.down && !(Game.sceneManager.getCurrentScene() instanceof WorldMap))
				player.registrarToqueBaixo();
			player.setDown(true);
		}

		else if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT) {

			player.setRight(true);
		}

		else if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT) {

			player.setLeft(true);
		}

		else if (tecla == KeyEvent.VK_J) {

			// INICIA A REPETIÇÃO UMA VEZ; O LOOP CONTROLA O INTERVALO.
			if (!novoPressionamentoJ)
				return;
			// NO SLOT DE EQUIPAMENTO, J CONTINUA SENDO A AÇÃO DE PEGAR/COLOCAR OBJETOS.
			if (inventoryMenu.getHotbar().getIndice() != 0 && !(Game.sceneManager.getCurrentScene() instanceof WorldMap)
					&& inventoryMenu.getHotbar().getItemSelecionado() != null && !player.segurando) {
				cenaEmDescarte = Game.sceneManager.getCurrentScene();
				cenaEmDescarte.setDescarteContinuo(true);
			} else {
				player.setAction(true);
			}
		}
	}

	// =====================================================
	// TECLA SOLTA
	// =====================================================

	@Override
	public void keyReleased(KeyEvent e) {
		int tecla = e.getKeyCode();

		teclasTeclado.remove(tecla);
		atualizarBloqueioTransicao();

		if (tecla == KeyEvent.VK_J && acaoMousePressionada) {
			return;
		}

		if (!teclasControle.contains(tecla)) {
			processarSoltura(tecla);
		}
	}

	private void processarSoltura(int tecla) {
		if (tecla == KeyEvent.VK_J) player.definirBombeamentoContinuo(false);
		if (tecla == KeyEvent.VK_J || tecla == KeyEvent.VK_ENTER) inventoryMenu.soltarTeclaFabricacao(tecla);
		if (tecla == KeyEvent.VK_U && !comandoAtivo(KeyEvent.VK_U))
			Game.estudoMesa.soltarTeclaEstudo();
		if (tecla == KeyEvent.VK_U && !comandoAtivo(KeyEvent.VK_U)) {
            inventoryMenu.soltarUAmolador();
            inventoryMenu.soltarVenda();
        }
		if (tecla == KeyEvent.VK_PAUSE) tecla = KeyEvent.VK_BACK_SPACE;
		if (Game.construtor != null && ehDirecionalConstrucao(tecla)) {
			Game.construtor.definirTecla(tecla, false);
		}

		if (tecla == KeyEvent.VK_TAB) {
			tabPressionado = false;
		}

		if (Game.editorBau != null && ehDirecionalConstrucao(tecla)) {
			Game.editorBau.definirTecla(tecla, false);
		}

		if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {
			voltarEdicaoPressionado = false;
		}

		// Solta direções mesmo se um menu foi aberto entre pressionar e soltar.
		if (tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP)
			player.setUp(false);
		if (tecla == KeyEvent.VK_S || tecla == KeyEvent.VK_DOWN)
			player.setDown(false);
		if (tecla == KeyEvent.VK_A || tecla == KeyEvent.VK_LEFT)
			player.setLeft(false);
		if (tecla == KeyEvent.VK_D || tecla == KeyEvent.VK_RIGHT)
			player.setRight(false);

		// VOLTA A ANDAR QUANDO A TECLA L FOR SOLTA.
		if (tecla == KeyEvent.VK_L) {
			player.setCorridaPressionada(false);
		}

		if (tecla == KeyEvent.VK_K)
			player.setPuloPressionado(false);

		// REMOVE SOMENTE A TECLA QUE FOI SOLTA.
		if (direcionaisConstrucao.remove(tecla) && direcionaisConstrucao.isEmpty()) {
			pararRepeticaoConstrucao();
		}

		if (tecla == KeyEvent.VK_BACK_SPACE)
            backspacePressionado = false;
        if (tecla == KeyEvent.VK_ESCAPE) escapePressionado = false;
        if (tecla == KeyEvent.VK_SPACE) espacoPressionado = false;

		if (tecla == KeyEvent.VK_I) {
			iPressionado = false;
			repeticaoItemParar();
		}

		if (tecla == KeyEvent.VK_S) {
			sPressionado = false;
			pararColetaContinua();
			player.setDown(false);
		}

		if (tecla == KeyEvent.VK_J) {
			jPressionado = false;
			pararColetaContinua();
			pararDescarteContinuo();
			player.setAction(false);
		}

		if (tecla == KeyEvent.VK_U) {
			uPressionado = false;
			player.setUsoFerramentaContinuo(false);
		}

		// =================================================
		// SE O INVENTÁRIO ESTIVER ABERTO
		// =================================================

		if (inventoryMenu.estaAberto()) {

			return;
		}

		// =================================================
		// PLAYER
		// =================================================

		if (tecla == KeyEvent.VK_W) {

			player.setUp(false);
		}

		else if (tecla == KeyEvent.VK_S) {

			player.setDown(false);
		}

		else if (tecla == KeyEvent.VK_D) {

			player.setRight(false);
		}

		else if (tecla == KeyEvent.VK_A) {

			player.setLeft(false);
		}

		else if (tecla == KeyEvent.VK_J) {

			player.setAction(false);
		}
	}

	// =====================================================
	// TECLA DIGITADA
	// =====================================================

	@Override
	public void keyTyped(KeyEvent e) {

		// NÃO UTILIZAMOS
	}
}
