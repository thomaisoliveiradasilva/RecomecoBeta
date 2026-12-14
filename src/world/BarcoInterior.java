package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.ArteInteriorBarco;
import graficos.Spritsheet;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;
import plataformas.Plataforma;

public class BarcoInterior extends Scene {

	private static final BufferedImage IMAGEM = ArteInteriorBarco.CABINE;
	private static final int LARGURA = Barco.escala(IMAGEM.getWidth());
	private static final int ALTURA = Barco.escala(IMAGEM.getHeight());

	// Ajuste caso a linha do piso da imagem seja diferente.
	private static final int PISO_Y = Barco.escala(127);
	private static final int TETO_Y = Barco.escala(12);
	private static final int ALCAPAO_X = Barco.escala(103);
	private static final int ALCANCE_ALCAPAO = Barco.escala(16);
	private static final int VOLANTE_X = Barco.escala(165);
	private static final int ASSENTO_X = Barco.escala(161);
	private static final int ASSENTO_Y = Barco.escala(117);
	private static final int PORTA_X = Barco.escala(26);
	private static final int QUADROS_SENTAR = 3;
	private static final int TICKS_POR_QUADRO_SENTAR = 8;
	private static final int TICKS_SENTAR = QUADROS_SENTAR * TICKS_POR_QUADRO_SENTAR;
	private static final int MENU_X = (Game.CANVASWIDTH - 372) / 2;
	private static final int MENU_Y = Game.CANVASHEIGHT - 99;
	private static final Rectangle PILOTAR = new Rectangle(24, 29, 152, 32);
	private static final Rectangle LEVANTAR = new Rectangle(196, 29, 152, 32);
	private static final Spritsheet ARTE_MENU = new Spritsheet("/res/menus/inventario.png");
	private static final BufferedImage PERGAMINHO = ARTE_MENU.getSprite(2308, 638, 372, 48);
	private static final BufferedImage BOTAO_MENU = ARTE_MENU.getSprite(2497, 386, 152, 32);

	private enum Volante { LIVRE, SENTANDO, ESCOLHENDO, PARTIDA }

	private final Player jogador;
	private final Scene exterior;
	private final Barco barco;
	private final PoraoDoBarco porao;
	private final BufferedImage[] sentar = new BufferedImage[QUADROS_SENTAR];
	private volatile Volante volante = Volante.LIVRE;
	private volatile boolean navegarSelecionado;
	private int ticksSentar;
	private NavegacaoBarco navegacao;
	private ConvesNoMar convesParaMergulhoCosteiro;

	private final Plataforma piso = new Plataforma(-Barco.escala(32), PISO_Y, LARGURA + Barco.escala(32), 1);

	public BarcoInterior(Player jogador, Hotbar hotbar, Scene exterior, Barco barco) {
		super(hotbar);

		this.jogador = jogador;
		this.exterior = exterior;
		this.barco = barco;
		this.porao = new PoraoDoBarco(jogador, hotbar, this, barco);
		var folha = new Spritsheet("/res/Spritesheetudo1.0-DESKTOP-QI9LDSU.png");
		for (int i = 0; i < sentar.length; i++) sentar[i] = folha.getSprite(912 + i * 16, 64, 16, 32);

		configurarLarguraCenario(LARGURA);
	}

	@Override public boolean usaSomDePassoNaMadeira() { return true; }

	@Override
	public boolean ambienteFechado() {
		return true;
	}

	@Override
	public java.util.List<Plataforma> getPlataformasConstrucao() {
		return java.util.List.of(piso);
	}

	@Override
	public boolean temPortaEmContato(Player player) {
		return alcancaVolante(player) || alcancaAlcapao(player) || alcancaSaida(player);
	}

	private boolean alcancaSaida(Player player) {
		return CenarioDoAbrigo.perto(player, PORTA_X, PISO_Y, Barco.escala(12));
	}

	private boolean alcancaAlcapao(Player player) {
		return CenarioDoAbrigo.perto(player, ALCAPAO_X, PISO_Y, ALCANCE_ALCAPAO);
	}

	private boolean alcancaVolante(Player player) {
		return exterior instanceof Pier && CenarioDoAbrigo.perto(player, VOLANTE_X, PISO_Y, Barco.escala(18));
	}

	@Override
	public boolean interagirPorta(Player player) {
		if (!CenarioDoAbrigo.podeInteragir(player) || player.estaNaEscada() || player.segurando
				|| player.temTransporteTroncos() || player.estaCarregandoEscada()) return false;
		if (alcancaVolante(player) && volante == Volante.LIVRE) {
			ticksSentar = 0;
			navegarSelecionado = podeNavegar();
			CenarioDoAbrigo.posicionarNaEntrada(player, ASSENTO_X, PISO_Y);
			player.direcaoAtual = player.direita;
			volante = Volante.SENTANDO;
			return true;
		}
		if (alcancaSaida(player)) {
			if (navegacao != null && navegacao.explorando()) return navegacao.sairAoConves();
			PontoDesembarque ponto = barco.getPontoAtracado();
			if (ponto != null) return Game.sceneManager.getCais(ponto).desembarcar(player);
			return Game.sceneManager.atravessarPorta(exterior, barco.getSaidaX(player), barco.getSaidaY(player));
		}
		return alcancaAlcapao(player) && porao.descer(player, ALCAPAO_X);
	}

	public boolean menuVolanteAberto() { return volante != Volante.LIVRE; }

	private boolean podeNavegar() {
		return (navegacao != null && navegacao.explorando()) || barco.podeDarPartida();
	}

	public void receberTeclaVolante(int tecla, boolean novoPressionamentoJ) {
		if (volante == Volante.LIVRE || volante == Volante.PARTIDA) return;
		if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE) {
			volante = Volante.LIVRE;
			return;
		}
		if (volante != Volante.ESCOLHENDO) return;
		switch (tecla) {
			case KeyEvent.VK_A, KeyEvent.VK_LEFT, KeyEvent.VK_W, KeyEvent.VK_UP -> navegarSelecionado = podeNavegar();
			case KeyEvent.VK_D, KeyEvent.VK_RIGHT, KeyEvent.VK_S, KeyEvent.VK_DOWN -> navegarSelecionado = false;
			case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
				if (novoPressionamentoJ || tecla == KeyEvent.VK_ENTER)
					volante = navegarSelecionado && podeNavegar() ? Volante.PARTIDA : Volante.LIVRE;
			}
			default -> { }
		}
	}

	boolean voltarDaAtracacao() {
		Rectangle corpo = jogador.getHitbox();
		int x = jogador.getX() + ASSENTO_X - Barco.escala(18) - (int) corpo.getCenterX();
		if (!Game.sceneManager.irPara(this, x, getEntradaY())) return false;
		jogador.direcaoAtual = jogador.direita;
		return true;
	}

	boolean lancarSubmarino() {
		if (navegacao != null && navegacao.explorando()) return navegacao.lancarSubmarino();
		if (convesParaMergulhoCosteiro == null)
			convesParaMergulhoCosteiro = new ConvesNoMar(jogador, getHotbarSave(), this, barco);
		return convesParaMergulhoCosteiro.lancarSubmarino(OceanoProfundo.Regiao.MAR_ABERTO);
	}

	boolean voltarDoPorao(Player player) {
		return CenarioDoAbrigo.viajar(player, this, ALCAPAO_X + Barco.escala(25), PISO_Y, false);
	}

	void registrarCenasSave(java.util.Map<String, Scene> cenas) {
		cenas.put("barco.cabine", this);
		cenas.put("barco.porao", porao);
		cenas.put("barco.maquinas", porao.maquinasParaSave());
		cenas.put("barco.salaSubmarino", porao.salaSubmarinoParaSave());
		if (navegacao != null) {
			cenas.put("barco.navegacao", navegacao);
			cenas.put("barco.conves", navegacao.convesParaSave());
		}
		if (convesParaMergulhoCosteiro != null) cenas.put("barco.convesCosteiro", convesParaMergulhoCosteiro);
	}

	void salvarNavegacao(save.DadosSave d) {
		if (navegacao != null) navegacao.salvarPosicaoDoBarco(d);
	}

	void prepararCenasSave(save.DadosSave d, String local, WorldMap mapa) {
		if (local.equals("barco.convesCosteiro"))
			convesParaMergulhoCosteiro = new ConvesNoMar(jogador, getHotbarSave(), this, barco);
		if (d.contem("barco.mar.x")) {
			navegacao = new NavegacaoBarco(jogador, getHotbarSave(), this, (Pier) exterior, barco, mapa);
			navegacao.restaurarPosicaoDoBarco(d);
		}
	}

	public int getEntradaX() {
		Rectangle corpo = jogador.getHitbox();

		return Barco.escala(39) - (corpo.x - jogador.getX());
	}

	public int getEntradaY() {
		Rectangle corpo = jogador.getHitbox();

		return PISO_Y - (corpo.y - jogador.getY()) - corpo.height;
	}

	@Override protected boolean temLimitesLateraisParaWallJump() { return true; }
	@Override public int getParedeEsquerdaVeiculos() { return Barco.escala(5); }
	@Override public int getParedeDireitaVeiculos() { return LARGURA - Barco.escala(8); }
	@Override protected Rectangle corpoParaLimitesLaterais(Player jogador) { return jogador.getHitbox(); }

	@Override
	public void tick() {
		// Continua o movimento do mesmo barco enquanto estamos dentro.
		barco.atualizarFlutuacao();
		if (volante != Volante.LIVRE) {
			if (volante == Volante.SENTANDO) {
				if (++ticksSentar == (QUADROS_SENTAR - 1) * TICKS_POR_QUADRO_SENTAR)
					audios.Audio.tocarSentarCadeira();
				if (ticksSentar >= TICKS_SENTAR) volante = Volante.ESCOLHENDO;
			} else if (volante == Volante.PARTIDA) {
				if (navegacao == null)
					navegacao = new NavegacaoBarco(jogador, getHotbarSave(), this, (Pier) exterior, barco,
							Game.sceneManager.getWorldMap());
				volante = Volante.LIVRE;
				if (navegacao.explorando()) navegacao.retomar();
				else if (barco.darPartida()) navegacao.partir();
			}
			return;
		}

		prepararSaltoParede(jogador);
		jogador.tick();
		aplicarImpulsoParede(jogador);
		limitarQuedaNaParede(jogador);
		Gravity.apply(jogador);
		Collision.plataforma(jogador, piso);

		Rectangle corpo = jogador.getHitbox();

		// Mantém a parede direita.
		int direita = getParedeDireitaVeiculos();

		if (corpo.getMaxX() > direita) {
			jogador.setX(jogador.getX() + direita - (int) corpo.getMaxX());
		}

		// Teto interno.
		corpo = jogador.getHitbox();

		if (corpo.y < TETO_Y) {
			jogador.setY(jogador.getY() + TETO_Y - corpo.y);
			jogador.vy = 0;
		}

		corpo = jogador.getHitbox();

		if (corpo.x < getParedeEsquerdaVeiculos())
			jogador.setX(jogador.getX() + getParedeEsquerdaVeiculos() - corpo.x);

		jogador.atualizarQuedaSemPulo();
		atualizarPoseDeParede(jogador);
	}

	private double getEscalaSala() {
		// Mantém a sala inteira dentro da tela.
		return Math.min(Math.max(1.0, getZoom()),
				Math.min((double) Game.CANVASWIDTH / LARGURA, (double) Game.CANVASHEIGHT / ALTURA));
	}

	private double getTelaX() {
		return (Game.CANVASWIDTH - LARGURA * getEscalaSala()) / 2.0;
	}

	private double getTelaY() {
		return (Game.CANVASHEIGHT - ALTURA * getEscalaSala()) / 2.0;
	}

	@Override
	public void render(Graphics g) {
		java.awt.Graphics2D sala = (java.awt.Graphics2D) g.create();

		try {
			sala.transform(barco.transformacaoBalanco(Game.CANVASWIDTH / 2.0, Game.CANVASHEIGHT / 2.0, getEscalaSala()));
			sala.translate(getTelaX(), getTelaY());
			sala.scale(getEscalaSala(), getEscalaSala());

			sala.clipRect(0, 0, LARGURA, ALTURA);

			SpritePixel.desenhar(sala, IMAGEM, 0, 0, LARGURA, ALTURA, null);
			if (volante == Volante.LIVRE) {
				jogador.render(sala);
				if (alcancaVolante(jogador) && !podeNavegar())
					CenarioDoAbrigo.placa(sala, barco.motorReparado() ? "Sem combustível" : "Motor avariado",
							VOLANTE_X, PISO_Y - Barco.escala(48));
			} else {
				int quadro = Math.min(sentar.length - 1, ticksSentar / TICKS_POR_QUADRO_SENTAR);
				int spriteY = quadro == sentar.length - 1 ? ASSENTO_Y - Barco.escala(25) : PISO_Y - Barco.escala(31);
				SpritePixel.desenhar(sala, sentar[quadro], ASSENTO_X - Barco.escala(8), spriteY,
						Barco.escala(16), Barco.escala(32), null);
			}
		} finally {
			sala.dispose();
		}
		Game.cicloDiaNoite.renderEscuridao(g, getCentroPlayerNaTela(jogador), this, jogador);
		if (volante == Volante.ESCOLHENDO) renderizarMenuVolante(g);
	}

	private void renderizarMenuVolante(Graphics g) {
		Graphics menu = g.create(MENU_X, MENU_Y, 372, 86);
		try {
			desenharFundoMenu(menu);
			menu.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
			menu.setColor(new Color(0x412b21));
			escreverCentralizado(menu, "Volante do barco", 186, 20);
			boolean pronto = podeNavegar();
			String primeiraOpcao = pronto ? "Pilotar" : barco.motorReparado() ? "Sem combustível" : "Motor avariado";
			desenharBotaoVolante(menu, PILOTAR, primeiraOpcao, navegarSelecionado, pronto);
			desenharBotaoVolante(menu, LEVANTAR, "Levantar", !navegarSelecionado, true);
			menu.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
			menu.setColor(new Color(0x412b21));
			String ajuda = pronto ? "Setas selecionam  ·  J confirma  ·  K volta"
					: barco.motorReparado() ? "Abasteça na sala de máquinas." : "Repare o motor na sala de máquinas.";
			escreverCentralizado(menu, ajuda, 186, 76);
		} finally {
			menu.dispose();
		}
	}

	public boolean clicarVolante(int x, int y) {
		if (volante != Volante.ESCOLHENDO) return menuVolanteAberto();
		x -= MENU_X;
		y -= MENU_Y;
		if (PILOTAR.contains(x, y) && podeNavegar()) volante = Volante.PARTIDA;
		else if (LEVANTAR.contains(x, y)) volante = Volante.LIVRE;
		return true;
	}

	static void desenharFundoMenu(Graphics g) {
		SpritePixel.desenhar(g, PERGAMINHO, 0, 0, 372, 86, null);
	}

	static void desenharBotaoVolante(Graphics g, Rectangle area, String texto, boolean selecionado, boolean ativo) {
		SpritePixel.desenhar(g, BOTAO_MENU, area.x, area.y, null);
		if (selecionado) graficos.SeletorAnimado.desenhar(g, area, new Color(0xffdc89));
		g.setColor(new Color(ativo ? 0xffe1a4 : 0xbea391));
		escreverCentralizado(g, texto, (int) area.getCenterX(), area.y + 21);
	}

	static void escreverCentralizado(Graphics g, String texto, int centro, int y) {
		g.drawString(texto, centro - g.getFontMetrics().stringWidth(texto) / 2, y);
	}

	static void desenharOpcao(Graphics g, int x, String texto, Color cor, boolean selecionada) {
		g.setColor(cor);
		g.fillRect(x, 12, 135, 31);
		g.setColor(selecionada ? new Color(255, 220, 89) : new Color(32, 36, 43));
		g.drawRect(x, 12, 134, 30);
		g.setColor(Color.WHITE);
		g.drawString(texto, x + (135 - g.getFontMetrics().stringWidth(texto)) / 2, 32);
	}

	@Override
	public java.awt.Point getCentroPlayerNaTela(Player player) {
		Rectangle corpo = player.getHitbox();
		return projetarNaCabine(corpo.getCenterX(), corpo.getCenterY());
	}

	@Override
	public java.awt.Point getCabecaPlayerNaTela(Player player) {
		return projetarNaCabine(player.getHitbox().getCenterX(), Game.getJogadorVisualY(player));
	}

	private java.awt.Point projetarNaCabine(double x, double y) {
		double escala = getEscalaSala();
		var ponto = new java.awt.geom.Point2D.Double(getTelaX() + x * escala, getTelaY() + y * escala);
		var balanco = barco.transformacaoBalanco(Game.CANVASWIDTH / 2.0, Game.CANVASHEIGHT / 2.0, escala);
		balanco.transform(ponto, ponto);
		return new java.awt.Point((int) Math.round(ponto.x), (int) Math.round(ponto.y));
	}
}
