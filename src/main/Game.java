package main;

import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;

import javax.swing.JFrame;

import graficos.Spritsheet;
import entidades.Player;
import input.Keyboard;
import engine.GameLoop;
import world.Scene;
import world.SceneManager;
import inventario.InventoryMenu;
import audios.Audio;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.GraphicsConfiguration;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import javax.swing.SwingUtilities;
import java.util.function.Consumer;

public class Game extends Canvas {

	// O CANVAS CUIDA DO JOGO; O MOTOR CONTROLA SUA THREAD E O TEMPO.
	private static final long serialVersionUID = 1L;
	private final engine.ApresentadorQuadro apresentador = new engine.ApresentadorQuadro(3);
	public static JFrame jframe;
	private final GameLoop motor = new GameLoop(this::tick, this::renderInterpolado, this::frequenciaMonitor);
	private static final engine.MovimentoVisual movimentoJogador = new engine.MovimentoVisual();
	private static double fracaoVisual = 1;
	private GraphicsConfiguration monitorAtual;
	private int frequenciaTela = 60;

	private int frequenciaMonitor() {
		return frequenciaTela;
	}

	private void renderInterpolado(double fracao) {
		fracaoVisual = fracao;
		try { render(); } finally { fracaoVisual = 1; }
	}

	public static double getFracaoVisual() { return fracaoVisual; }

	public static double getJogadorVisualX(Player p) {
		return movimentoJogador.x(sceneManager == null ? null : sceneManager.getCurrentScene(), p.getXPreciso(), fracaoVisual);
	}

	public static double getJogadorVisualY(Player p) {
		return movimentoJogador.y(sceneManager == null ? null : sceneManager.getCurrentScene(), p.getYPreciso(), fracaoVisual);
	}


	// TAMANAHO ESCALA DO MUNCO
	public static final int CANVASWIDTH = 640;
	public static final int CANVASHEIGHT = 360;
	public static int WIDTH = CANVASWIDTH * 2;
	public static int HEIGHT = CANVASHEIGHT * 2;
	private static long passosMundo;
	public static construcao.EditorBau editorBau;

	public enum AcaoMenu {
		MENU_INICIAL, SAIR
	}

	private static final java.util.concurrent.atomic.AtomicReference<AcaoMenu> acaoMenuSolicitada = new java.util.concurrent.atomic.AtomicReference<>();

	public static void solicitarAcaoMenu(AcaoMenu acao) {
		acaoMenuSolicitada.compareAndSet(null, acao);
	}

	public static long getPassosMundo() {
		return passosMundo;
	}

	public static int TILE_SIZE = 16;
	public static final double WORLD_SCALE = 2;
	private boolean telaCheia;
	private boolean f11Pressionado;
	private Rectangle limitesJanela;
	private volatile boolean alterandoTela;
	public static final world.CicloDiaNoite cicloDiaNoite = new world.CicloDiaNoite();
	public static final inventario.MenuInicial menuInicial = new inventario.MenuInicial();
	public static final save.SaveManager saves = new save.SaveManager();

	public static InventoryMenu inventoryMenuAtivo;

	// BACKGROUND DO JOGO CENAS E SPRITES
	private BufferedImage fundo;
	private BufferedImage quadroFinal;
	private static volatile int escalaApresentacao = 1;
	public static Spritsheet sprite;
	public static final inventario.MenuInventarioEstudar estudoMesa = new inventario.MenuInventarioEstudar();
	public static Player player;
	public static InventoryMenu inventoryMenu;

	// CENAS DO JOGO
	public static SceneManager sceneManager;
	public static construcao.Construtor construtor;

	// MENSAGEM DOS ITENS COLETADOS.
	public static final inventario.AvisoColeta avisoColeta = new inventario.AvisoColeta();

	// ENTRADAS DO TECLADO
	public Keyboard keyboard;

	public Game() {

		initFrame(); // INICIA O FRAME DO JOGO

		// UMA ÚNICA RASTERIZAÇÃO; A APRESENTAÇÃO SE AJUSTA À ÁREA DA JANELA.
		fundo = new BufferedImage(CANVASWIDTH, CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);

		// SPRITES DE TODO O JOGO
		sprite = new Spritsheet("/res/Spritesheetudo1.0.png");

		// JOGADOR
		player = new Player(40, 100, 16, 32, sprite.getSprite(112, 64, 16, 32));

		// INVENTÁRIO
		inventoryMenu = new InventoryMenu();
		inventoryMenuAtivo = inventoryMenu;

		// CARREGA OS EFEITOS ANTES DE COMEÇAR AS AÇÕES DO JOGO
		Audio.carregar();

		// GERENCIA TODAS AS CENAS DO JOGO
		sceneManager = new SceneManager(player, inventoryMenu.getHotbar());
		construtor = new construcao.Construtor(player);
		editorBau = new construcao.EditorBau(player);
		menuInicial.definirContinuarDisponivel(saves.temSaveValido());

		// ADICIONA ENTRADAS DO TECLADO
		keyboard = new Keyboard(player, inventoryMenu);
		addKeyListener(keyboard);
		addFocusListener(keyboard);
		configurarMouseOpcoes();
		javax.swing.SwingUtilities.invokeLater(() -> new input.XboxController(this, keyboard).start());

	}

	private void prepararTecladoParaMenu() {
		if (javax.swing.SwingUtilities.isEventDispatchThread()) {
			keyboard.prepararTrocaDeMenu(player);
			return;
		}

		try {
			javax.swing.SwingUtilities.invokeAndWait(() -> keyboard.prepararTrocaDeMenu(player));

		} catch (InterruptedException erro) {
			Thread.currentThread().interrupt();

			throw new IllegalStateException("Troca de menu interrompida.", erro);

		} catch (java.lang.reflect.InvocationTargetException erro) {
			throw new IllegalStateException("Não foi possível preparar a entrada.", erro.getCause());
		}
	}

	private boolean processarAcaoMenu() {
		AcaoMenu acao = acaoMenuSolicitada.getAndSet(null);

		if (acao == null) {
			return false;
		}

		saves.cancelarSolicitacao();

		if (acao == AcaoMenu.SAIR) {
			Audio.fechar();
			System.exit(0);
			return true;
		}

		menuInicial.abrir(saves.temSaveValido());
		Audio.pararSomChuva();
		prepararTecladoParaMenu();

		if (inventoryMenu.estaAberto()) {
			inventoryMenu.alternar();
		}

		Audio.definirPausado(true);
		return true;
	}

	private void reiniciarPartida() {
		saves.cancelarSolicitacao();

		player = new Player(300, 170, 16, 32, sprite.getSprite(112, 64, 16, 32));

		inventoryMenu.reiniciarPartida();
		inventoryMenuAtivo = inventoryMenu;

		sceneManager = new SceneManager(player, inventoryMenu.getHotbar());

		construtor = new construcao.Construtor(player);

		cicloDiaNoite.restaurarTempo(new world.CicloDiaNoite().getTempoSalvo());

		passosMundo = 0;
		prepararTecladoParaMenu();
	}

	public static int getEscalaApresentacao() {
		return escalaApresentacao;
	}

	public static double alinharPixelDaTela(double coordenada) {
		return engine.EscalaPixel.alinhar(coordenada, escalaApresentacao);
	}

	private PixelViewport calcularAreaDeApresentacao() {
		AffineTransform dpi = getGraphicsConfiguration().getDefaultTransform();
		int largura = Math.max(1, (int) Math.round(getWidth() * dpi.getScaleX()));
		int altura = Math.max(1, (int) Math.round(getHeight() * dpi.getScaleY()));
		return PixelViewport.calcular(largura, altura, CANVASWIDTH, CANVASHEIGHT);
	}

	private void prepararResolucaoFinal() {
		GraphicsConfiguration configuracao = getGraphicsConfiguration();
		if (monitorAtual != configuracao) {
			monitorAtual = configuracao;
			int hz = configuracao.getDevice().getDisplayMode().getRefreshRate();
			frequenciaTela = hz > 0 ? hz : 60;
		}
		PixelViewport area = calcularAreaDeApresentacao();
		// O mundo mantém a grade inteira. A apresentação ajusta o quadro ao monitor.
		int novaEscala = Math.max(1, Math.min(area.largura() / CANVASWIDTH, area.altura() / CANVASHEIGHT));
		if (quadroFinal == null || escalaApresentacao != novaEscala) {
			quadroFinal = new BufferedImage(CANVASWIDTH * novaEscala, CANVASHEIGHT * novaEscala, BufferedImage.TYPE_INT_RGB);
		}
		escalaApresentacao = novaEscala;
	}

	private void configurarPixels(Graphics2D desenho) {
		desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
		desenho.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		desenho.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		desenho.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
	}

	private void desenharMundo(Consumer<Graphics2D> conteudo) {
		Graphics2D desenho = quadroFinal.createGraphics();
		try {
			configurarPixels(desenho);
			desenho.scale(escalaApresentacao, escalaApresentacao);
			conteudo.accept(desenho);
		} finally {
			desenho.dispose();
		}
	}

	public void initFrame() {
		jframe = new JFrame("CONQUISTA DO PARAISO");
		jframe.setIconImages(iconesDaJanela());
		GraphicsConfiguration configuracao = jframe.getGraphicsConfiguration();
		Rectangle area = new Rectangle(configuracao.getBounds());
		Insets margens = Toolkit.getDefaultToolkit().getScreenInsets(configuracao);
		area.x += margens.left;
		area.y += margens.top;
		area.width -= margens.left + margens.right;
		area.height -= margens.top + margens.bottom;
		this.setIgnoreRepaint(true);
		jframe.add(this);
		jframe.setResizable(true);
		this.setPreferredSize(new Dimension(CANVASWIDTH, CANVASHEIGHT));
		jframe.pack();
		Insets bordas = jframe.getInsets();
		// O TAMANHO ÚTIL EXCLUI A BARRA DE TÍTULO E USA PIXELS FÍSICOS DO MONITOR.
		AffineTransform dpiInicial = configuracao.getDefaultTransform();
		int disponivelX = (int) Math.floor((area.width - bordas.left - bordas.right) * dpiInicial.getScaleX());
		int disponivelY = (int) Math.floor((area.height - bordas.top - bordas.bottom) * dpiInicial.getScaleY());
		int escalaInicial = Math.max(1, Math.min(2, Math.min(disponivelX / CANVASWIDTH, disponivelY / CANVASHEIGHT)));
		this.setPreferredSize(new Dimension((int) Math.ceil(CANVASWIDTH * escalaInicial / dpiInicial.getScaleX()),
				(int) Math.ceil(CANVASHEIGHT * escalaInicial / dpiInicial.getScaleY())));
		jframe.pack();
		jframe.setMinimumSize(new Dimension(
				Math.min(area.width,
						(int) Math.ceil(CANVASWIDTH / dpiInicial.getScaleX()) + bordas.left + bordas.right),
				Math.min(area.height,
						(int) Math.ceil(CANVASHEIGHT / dpiInicial.getScaleY()) + bordas.top + bordas.bottom)));
		jframe.setLocationRelativeTo(null);
		jframe.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		this.setFocusable(true);
		this.setFocusTraversalKeysEnabled(false);
		this.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent evento) {
				if (evento.getKeyCode() == KeyEvent.VK_F11 && !f11Pressionado) {
					f11Pressionado = true;
					alternarTelaCheia();
				}
			}

			@Override
			public void keyReleased(KeyEvent evento) {
				if (evento.getKeyCode() == KeyEvent.VK_F11)
					f11Pressionado = false;
			}
		});
		this.addFocusListener(new java.awt.event.FocusAdapter() {
			@Override
			public void focusLost(java.awt.event.FocusEvent evento) {
				f11Pressionado = false;
			}
		});
		// EXIBE DIRETAMENTE EM TELA CHEIA NO MONITOR ATUAL, SEM PISCAR A JANELA NORMAL.
		alternarTelaCheia();
	}

	static java.util.List<BufferedImage> iconesDaJanela() {
		BufferedImage rosto = new Spritsheet("/res/icone-heroi.png").spritsheet;
		return java.util.stream.IntStream.of(16, 32, 48, 64).mapToObj(tamanho -> {
			var imagem = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
			Graphics2D desenho = imagem.createGraphics();
			try {
				desenho.setComposite(java.awt.AlphaComposite.Src);
				graficos.SpritePixel.desenhar(desenho, rosto, 0, 0, tamanho, tamanho, null);
			} finally {
				desenho.dispose();
			}
			return imagem;
		}).toList();
	}

	// TELA CHEIA SEM MUDAR A RESOLUÇÃO OU A FREQUÊNCIA DO MONITOR.
	private void alternarTelaCheia() {
		if (!SwingUtilities.isEventDispatchThread()) {
			SwingUtilities.invokeLater(this::alternarTelaCheia);
			return;
		}
		alterandoTela = true;
		try {
			if (!telaCheia)
				limitesJanela = jframe.getBounds();
			Rectangle monitor = jframe.getGraphicsConfiguration().getBounds();
			jframe.dispose();
			telaCheia = !telaCheia;
			jframe.setUndecorated(telaCheia);
			jframe.setBounds(telaCheia ? monitor : limitesJanela);
			jframe.setVisible(true);
			requestFocusInWindow();
		} finally {
			alterandoTela = false;
		}
	}

	// CONDIG PRINCIPAL DO JOGO
	public static void main(String[] args) throws Exception {
		if (input.XboxRuntime.launchWithLibraryIfNeeded(Game.class, args))
			return;
		Game[] jogo = new Game[1];
		SwingUtilities.invokeAndWait(() -> jogo[0] = new Game());
		jogo[0].start();

	}

	private java.awt.Point converterMouseParaTela(java.awt.event.MouseEvent evento) {

		AffineTransform dpi = getGraphicsConfiguration().getDefaultTransform();

		PixelViewport area = calcularAreaDeApresentacao();

		double px = evento.getX() * dpi.getScaleX() - area.x();

		double py = evento.getY() * dpi.getScaleY() - area.y();

		if (px < 0 || py < 0 || px >= area.largura() || py >= area.altura()) {
			return null;
		}

		int mouseX = (int) Math.floor(px * CANVASWIDTH / area.largura());
		int mouseY = (int) Math.floor(py * CANVASHEIGHT / area.altura());
		return inventoryMenu != null && !estudoMesa.estaAtivo() ? inventoryMenu.converterMouseMenu(mouseX, mouseY)
				: new java.awt.Point(mouseX, mouseY);
	}

	private void configurarMouseOpcoes() {
		addMouseListener(new java.awt.event.MouseAdapter() {

			@Override
			public void mousePressed(java.awt.event.MouseEvent evento) {
                if (player!=null && player.celebrandoPremio()) return;

				if (sceneManager == null || sceneManager.estaEmTransicao()) {
					return;
				}

				java.awt.Point ponto = converterMouseParaTela(evento);

				// Ignora as faixas fora da imagem do jogo.
				if (ponto == null) {
					return;
				}

				requestFocusInWindow();
                var jornada=inventoryMenu.getInventory().jornada();
                if (!menuInicial.estaAberto() && !inventoryMenu.estaAberto() && jornada.falando()) {
                    if(evento.getButton()==1) jornada.clicarOpcao(ponto.x,ponto.y);
                    return;
                }
                var entrega=jornada.menu();
                if (!menuInicial.estaAberto() && entrega!=null) {
                    if(evento.getButton()==1)entrega.clicar(ponto.x,ponto.y);
                    else entrega.tecla(java.awt.event.KeyEvent.VK_K);
                    return;
                }

                if (!menuInicial.estaAberto() && sceneManager.getCurrentScene() instanceof world.BarcoInterior cabine
						&& cabine.menuVolanteAberto()) {
					if (evento.getButton() == java.awt.event.MouseEvent.BUTTON1) cabine.clicarVolante(ponto.x, ponto.y);
					return;
				}

				if (!menuInicial.estaAberto() && sceneManager.getCurrentScene() instanceof world.SalaDeMaquinas sala
						&& sala.painelMotorAberto()) {
					if (evento.getButton() == java.awt.event.MouseEvent.BUTTON1)
						sala.clicarPainelMotor(ponto.x, ponto.y);
					return;
				}

				if (!menuInicial.estaAberto() && sceneManager.getCurrentScene() instanceof world.CaisDeDesembarque cais
						&& cais.oficinaAberta()) {
					if (evento.getButton() == java.awt.event.MouseEvent.BUTTON1) cais.clicarOficina(ponto.x, ponto.y);
					return;
				}

				if (!menuInicial.estaAberto() && !inventoryMenu.estaAberto() && !estudoMesa.estaAtivo()
						&& sceneManager.getCurrentScene() instanceof world.SalaDoSubmarino submarino) {
					if (evento.getButton() == java.awt.event.MouseEvent.BUTTON1 && submarino.clicar(ponto.x, ponto.y)) return;
					if (submarino.painelAberto()) return;
				}

				// Mantém o botão direito cancelando o editor.
				if (evento.getButton() == java.awt.event.MouseEvent.BUTTON3) {
					if (inventoryMenu.clicarAmolador(ponto.x, ponto.y, true)) return;
					if (inventoryMenu.dividirPilhaNaLoja(ponto.x, ponto.y)) return;

					if (!inventoryMenu.estaAberto() && editorBau != null && editorBau.estaAtivo()) {

						editorBau.cancelar();
					}

					return;
				}

				if (evento.getButton() != java.awt.event.MouseEvent.BUTTON1) {
					return;
				}
				if (inventoryMenu.clicarAmolador(ponto.x, ponto.y, false)) return;

				if (estudoMesa.estaAtivo()) {
					if (estudoMesa.estaNaAbaInventario() && inventoryMenu.clicarAbas(ponto.x, ponto.y)) return;
					estudoMesa.clicar(ponto.x, ponto.y);
					return;
				}

				if (!inventoryMenu.estaAberto() && construtor != null && construtor.estaPosicionando()) {
					construtor.moverMouse(ponto.x, ponto.y);
					keyboard.comandoMouse(true);
					return;
				}

				// No editor, o clique confirma na posição do mouse.
				if (!inventoryMenu.estaAberto() && editorBau != null && editorBau.estaAtivo()) {

					editorBau.clicar(ponto.x, ponto.y);
					return;
				}

				if (!menuInicial.estaAberto() && (inventoryMenu.clicarLojaVovo(ponto.x, ponto.y)
						|| inventoryMenu.clicarMissoes(ponto.x, ponto.y)
						|| inventoryMenu.clicarMenuSerra(ponto.x, ponto.y))) return;

				if (inventoryMenu.estaComOficinaAberta()) {
					inventoryMenu.clicarOficina(ponto.x, ponto.y);
					return;
				}
				// Preserva os botões que já recebem cliques.
				if (!menuInicial.estaAberto()) {
					if (inventoryMenu.clicarAbas(ponto.x, ponto.y)
							|| inventoryMenu.clicarPainelConstrucao(ponto.x, ponto.y)
							|| inventoryMenu.clicarEstudos(ponto.x, ponto.y)
							|| inventoryMenu.clicarCatalogo(ponto.x, ponto.y)
							|| inventoryMenu.clicarItensDaMochila(ponto.x, ponto.y)) {
						return;
					}

					if (inventoryMenu.clicarEdicaoBau(ponto.x, ponto.y)) {
						return;
					}

					if (inventoryMenu.clicarOpcoes(ponto.x, ponto.y)) {
						return;
					}
				}
			}

			@Override
			public void mouseReleased(java.awt.event.MouseEvent evento) {

				if (evento.getButton() == java.awt.event.MouseEvent.BUTTON1) {
					inventoryMenu.soltarRolagemLojaVovo();

					java.awt.Point ponto = converterMouseParaTela(evento);
					if (ponto != null) inventoryMenu.soltarItemNaMaquina(ponto.x, ponto.y);
					else inventoryMenu.soltarItemNaMaquina(-1, -1);
					inventoryMenu.soltarMouseFabricacao();
					estudoMesa.soltarMouse();
					keyboard.comandoMouse(false);
				}
			}
		});

		addMouseWheelListener(evento -> {
			var ponto = converterMouseParaTela(evento);
			if (ponto != null) inventoryMenu.rolarLojaVovo(ponto.x, ponto.y, evento.getWheelRotation());
		});

		addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {

			@Override
			public void mouseMoved(java.awt.event.MouseEvent evento) {
                if(inventoryMenu.estaComLojaVovoAberta()){
                    var ponto=converterMouseParaTela(evento);
                    if(ponto!=null) inventoryMenu.apontarLoja(ponto.x,ponto.y);
                    return;
                }

				if (inventoryMenu.estaComFornalhaAberta() || inventoryMenu.estaComSerraAberta()) {
					java.awt.Point ponto = converterMouseParaTela(evento);
					if (ponto == null) inventoryMenu.moverMouseNaMaquina(-1, -1);
					else inventoryMenu.moverMouseNaMaquina(ponto.x, ponto.y);
					return;
				}

				if (estudoMesa.estaNaAbaInventario()) {
					java.awt.Point ponto = converterMouseParaTela(evento);
					if (ponto != null) estudoMesa.moverMouse(ponto.x, ponto.y);
					return;
				}

				if (inventoryMenu.estaAberto() || ((editorBau == null || !editorBau.estaAtivo())
						&& (construtor == null || !construtor.estaPosicionando()))) {
					return;
				}

				java.awt.Point ponto = converterMouseParaTela(evento);

				if (ponto != null) {
					if (editorBau != null && editorBau.estaAtivo())
						editorBau.moverMouse(ponto.x, ponto.y);
					if (construtor != null && construtor.estaPosicionando())
						construtor.moverMouse(ponto.x, ponto.y);
				}
			}

			@Override
			public void mouseDragged(java.awt.event.MouseEvent evento) {
				if (inventoryMenu.estaComLojaVovoAberta()) {
					var ponto = converterMouseParaTela(evento);
					if (ponto != null) inventoryMenu.arrastarRolagemLojaVovo(ponto.y);
					return;
				}
				mouseMoved(evento);
			}
		});
	}

	private Graphics2D criarGraphicsDoFundo() {
		Graphics2D desenho = fundo.createGraphics();
		configurarPixels(desenho);
		return desenho;
	}

	public void start() {
		motor.start();
	}

	public void stop() {
		motor.stop();
	}

	// METODO QUE ATUALIZA O JOGO
	public void tick() {
		try {
			tickLogica();
		} finally {
			// Cada amostra representa um passo completo, incluindo colisões e transições.
			if (player != null && sceneManager != null)
				movimentoJogador.registrar(sceneManager.getCurrentScene(), player.getXPreciso(), player.getYPreciso());
		}
	}

	private void tickLogica() {

		if (processarAcaoMenu()) {
			return;
		}

		// A TELA INICIAL RECEBE OS COMANDOS; O MUNDO FICA PARADO.
		if (menuInicial.estaAberto()) {
			Audio.definirPausado(true);
			menuInicial.tick();

			inventario.MenuInicial.Acao acao = menuInicial.consumirAcao();

			if (acao != null) {
				switch (acao) {
				case NOVO_JOGO -> {
					reiniciarPartida();
                    inventoryMenu.getInventory().capitulo.iniciar();
                    sceneManager.iniciarNoAbrigo();
					sceneManager.clarearPartida();
					menuInicial.fechar();
					Audio.definirPausado(false);
				}

				case CONTINUAR -> {
					reiniciarPartida();

					if (saves.continuar()) {
						sceneManager.clarearPartida();
						menuInicial.fechar();
						Audio.definirPausado(false);
					}

				}

				case SAIR -> {
					Audio.fechar();
					System.exit(0);
				}

				}
			}

			return;
		}

		// A animação da chuva avança também enquanto a simulação do cenário está pausada.
		cicloDiaNoite.atualizarAnimacaoChuva();

		// ATUALIZA O EFEITO E CONGELA O CENÁRIO DURANTE A TROCA.
		if (sceneManager.estaEmTransicao()) {
			inventoryMenu.cancelarAnimacaoBau();
			keyboard.atualizarBloqueioTransicao();
			Audio.pausarSomChuva();
			sceneManager.tickTransicao();
			Audio.definirPausado(true);
			if (!sceneManager.estaEmTransicao()) {
				atualizarChuva(sceneManager.getCurrentScene(), true);
			}
			return;
		}

		estudoMesa.tick();
		inventoryMenu.atualizarAnimacaoBau(sceneManager.getCurrentScene());

		// O menu controla sua animação enquanto o mundo fica pausado.
		if (estudoMesa.estaAtivo()) {
			Audio.definirPausado(true);
			atualizarChuva(sceneManager.getCurrentScene(), false);
			return;
		}

		construtor.tick();
		editorBau.tick();
		saves.processarSolicitacao();

		boolean pausado = inventoryMenu.estaAberto() || inventoryMenu.estaAbrindoBau()
				|| inventoryMenu.getHotbar().seletorEquipamentosAberto()
				|| construtor.estaPosicionando() || editorBau.estaAtivo();

		// SINCRONIZA A PAUSA DOS SONS COM A PAUSA DO CENARIvO.
		Audio.definirPausado(pausado);
		inventoryMenu.atualizarFabricacao();
		inventoryMenu.getInventory().entregarItensPendentes();

		if (pausado) {
			inventoryMenu.atualizarFornalhaAberta();
			atualizarChuva(sceneManager.getCurrentScene(), false);
			return;
		}

		var conversa=inventoryMenu.getInventory().jornada();
        if (!conversa.falando() && conversa.menu()==null) cicloDiaNoite.tick();
		Scene cenaAntes = sceneManager.getCurrentScene();
		int xAntes = player.getX();
		double xPrecisoAntes = player.getXPreciso();
		int frameAntes = player.getFramePasso();

		cenaAntes.atualizarSomSerras(player);

		// ATUALIZA A CENA SOMENTE UMA VEZ.
		if(world.Rota.conversaExterna(cenaAntes))conversa.atualizarFala();
        else cenaAntes.tick();
        world.Rota.tick(cenaAntes,player);
		sceneManager.atualizarMaquinasDoMundo();
		passosMundo++;
		Audio.atualizarSomSerrote(sceneManager.getCurrentScene().serroteEmContato(player));
		Scene cenaDepois = sceneManager.getCurrentScene();
		int frameDepois = player.getFramePasso();

		cenaDepois.atualizarSomSerras(player);
		cenaDepois.atualizarSomFornalhas(player);
		cenaDepois.atualizarSomTrituradores(player);
		atualizarChuva(cenaDepois, true);
		Audio.atualizarSomPederneira(player.estaUsandoPederneira());


		boolean mesmaCena = cenaAntes == cenaDepois;
		boolean rastejando = player.estaRastejando();
		boolean seMoveu = rastejando ? player.getXPreciso() != xPrecisoAntes : player.getX() != xAntes;
		boolean noChao = player.getVy() == 0;

		boolean mudouFrame = frameDepois != frameAntes;

		// PONTOS INICIAIS PARA AJUSTAR O CONTATO DOS DOIS PÉS.
		boolean peTocouChao = frameDepois == 0 || frameDepois == 3;

		// EXECUTA UMA VEZ NO INÍCIO DE CADA FRAME DE PISADA.
		if (mesmaCena && seMoveu && noChao && mudouFrame && peTocouChao
				&& !player.estaNaEscada() && !cenaDepois.jogadorEstaNaAgua()) {
			if(cenaDepois.sobrePisoDeMadeira(player)
                    || cenaDepois instanceof world.Pier pier && pier.estaPisandoNaPonte(player)){
                Audio.tocarPassoNaMadeira();
            } else if(!(cenaDepois instanceof world.WorldMap)) Audio.tocarPassoNaAreia();
		}

	}

	private void atualizarChuva(Scene cena, boolean avancarUmidade) {
		float intensidade = cicloDiaNoite.intensidadeChuva();
		if (avancarUmidade && intensidade > 0f) cena.atualizarTochaNaMao(player);
		if (intensidade == 0f) {
			Audio.pararSomChuva();
			if (avancarUmidade) player.atualizarUmidadeDaChuva(false);
			return;
		}

		Audio.AmbienteChuva ambiente = Audio.AmbienteChuva.EXTERIOR;
		if (cena instanceof world.Subsolo) {
			ambiente = Audio.AmbienteChuva.SILENCIOSO;
		} else if (cena.ambienteFechado()
				|| inventoryMenu.estaComLojaVovoAberta() || !cena.estaNaChuva(player.getHitbox())) {
			ambiente = Audio.AmbienteChuva.INTERIOR;
		}
		if (avancarUmidade) player.atualizarUmidadeDaChuva(ambiente == Audio.AmbienteChuva.EXTERIOR);
		Audio.atualizarSomChuva(intensidade, ambiente, world.CicloDiaNoite.SEGUNDOS_FIM_CHUVA);
	}

	public void render() {
		if (alterandoTela || !isDisplayable() || getWidth() <= 0 || getHeight() <= 0)
			return;
		BufferStrategy buffer = getBufferStrategy();
		if (buffer == null) {
			try {
				createBufferStrategy(3);
			} catch (IllegalStateException janelaRecriada) {
				// O F11 pode recriar a janela durante esta chamada.
			}
			return;
		}
		prepararResolucaoFinal();
		desenharQuadro();
		apresentar(buffer);
	}

	// CADA CAMADA POSSUI SEU PRÓPRIO GRAPHICS, SEM HERDAR A CÂMERA OU A FONTE DE
	// OUTRA.
	private void desenharCamada(Consumer<Graphics2D> conteudo) {
		Graphics2D desenho = criarGraphicsDoFundo();
		try {
			conteudo.accept(desenho);
		} finally {
			desenho.dispose();
		}
	}

	private void desenharQuadro() {
		Graphics2D limpar = quadroFinal.createGraphics();
		try {
			limpar.setColor(Color.BLACK);
			limpar.fillRect(0, 0, quadroFinal.getWidth(), quadroFinal.getHeight());
		} finally {
			limpar.dispose();
		}

		Graphics2D limparInterface = fundo.createGraphics();
		try {
			limparInterface.setComposite(java.awt.AlphaComposite.Clear);
			limparInterface.fillRect(0, 0, CANVASWIDTH, CANVASHEIGHT);
		} finally {
			limparInterface.dispose();
		}

		if (menuInicial.estaAberto()) {
			desenharCamada(menuInicial::render);
		} else {
			Scene cena = sceneManager.getCurrentScene();
			desenharMundo(cena::render);
			desenharMundo(construtor::renderPrevia);
			desenharMundo(editorBau::renderPrevia);
			desenharCamada(g -> cicloDiaNoite.renderChuva(g, cena));
			desenharMundo(cena::renderFagulhasNoExterior);
			desenharCamada(editorBau::renderSeletor);

			boolean exibeHudLateral = !(cena instanceof world.WorldMap || cena instanceof world.NavegacaoBarco);
			if (!inventoryMenu.estaAberto() && !estudoMesa.estaAtivo() && exibeHudLateral) {
				desenharCamada(inventoryMenu.getHotbar()::render);
				desenharCamada(inventoryMenu::renderIndicadores);
				desenharCamada(cena::renderizarProfundidade);
				desenharCamada(inventoryMenu::renderSaldo);
				desenharCamada(editorBau::renderInstrucoes);
			}
			desenharCamada(construtor::renderInstrucoes);
			if (!estudoMesa.estaAtivo() || estudoMesa.estaNaAbaInventario())
				desenharCamada(inventoryMenu::render);
			desenharCamada(avisoColeta::render);
			if(!inventoryMenu.estaAberto())desenharCamada(g2->world.Rota.render(g2,sceneManager.getCurrentScene(),player));
            desenharCamada(inventoryMenu::renderAvisoSave);
			if (!inventoryMenu.estaAberto() && !estudoMesa.estaAtivo()
					&& !construtor.estaPosicionando() && !editorBau.estaAtivo()) {
				desenharCamada(cicloDiaNoite::renderRelogio);
                if (!exibeHudLateral) desenharCamada(inventoryMenu::renderAvisoMissao);
			}
			if (exibeHudLateral) {
				java.awt.Point cabeca = cena.getCabecaPlayerNaTela(player);
				java.awt.Point centro = cena.getCentroPlayerNaTela(player);
				int pesY = Math.max(cabeca.y, 2 * centro.y - cabeca.y);
				desenharCamada(g -> inventoryMenu.getHotbar().renderSeletorEquipamentos(g, cabeca.x, cabeca.y, pesY));
			}
			if (!estudoMesa.estaNaAbaInventario()) desenharCamada(estudoMesa::render);
			if (cena instanceof world.SalaDeMaquinas sala && sala.painelMotorAberto())
				desenharCamada(sala::renderPainelMotor);
			if (cena instanceof world.SalaDoSubmarino submarino && submarino.painelAberto())
				desenharCamada(submarino::renderPainel);
			if (cena instanceof world.CaisDeDesembarque cais && cais.oficinaAberta())
				desenharCamada(cais::renderPainelOficina);
            var entrega=inventoryMenu.getInventory().jornada().menu();
            if(entrega!=null)desenharCamada(entrega::render);
		}

		Graphics2D compor = quadroFinal.createGraphics();
		try {
			configurarPixels(compor);
			compor.drawImage(fundo, 0, 0, quadroFinal.getWidth(), quadroFinal.getHeight(), null);
		} finally {
			compor.dispose();
		}
	}

	private void apresentar(BufferStrategy buffer) {
		apresentador.apresentar(buffer, () -> !alterandoTela && isDisplayable(), this::apresentarQuadro);
	}

	private void apresentarQuadro(Graphics2D tela) {
		AffineTransform dpi = getGraphicsConfiguration().getDefaultTransform();
		int largura = Math.max(1, (int) Math.round(getWidth() * dpi.getScaleX()));
		int altura = Math.max(1, (int) Math.round(getHeight() * dpi.getScaleY()));
		tela.scale(1.0 / dpi.getScaleX(), 1.0 / dpi.getScaleY());
		configurarPixels(tela);

		PixelViewport area = PixelViewport.calcular(largura, altura, CANVASWIDTH, CANVASHEIGHT);
		if (quadroFinal == null) return;
		// Evita repetir e pular colunas de pixels quando a janela exige escala fracionária.
        if (area.largura()!=quadroFinal.getWidth() || area.altura()!=quadroFinal.getHeight())
            tela.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        tela.drawImage(quadroFinal, area.x(), area.y(), area.largura(), area.altura(), null);

		if (!menuInicial.estaAberto()) {
			Graphics2D transicao = (Graphics2D) tela.create();
			try {
				transicao.translate(area.x(), area.y());
				transicao.scale((double) area.largura() / CANVASWIDTH, (double) area.altura() / CANVASHEIGHT);
				sceneManager.renderTransicao(transicao);
			} finally {
				transicao.dispose();
			}
		}
	}

	public int getWIDTH() {
		return this.WIDTH;
	}

	public int getHEIGTH() {
		return this.HEIGHT;
	}

}
