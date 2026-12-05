package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.Font;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.Spritsheet;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;
import plataformas.Plataforma;

public class BarcoInterior extends Scene {

	private static final BufferedImage IMAGEM = new Spritsheet("/res/veiculos/barcoInterior.png").spritsheet;

	// A arte tem 208 x 128; acompanha a escala do mundo.
	private static final int LARGURA = Barco.escala(208);
	private static final int ALTURA = Barco.escala(128);

	// Ajuste caso a linha do piso da imagem seja diferente.
	private static final int PISO_Y = Barco.escala(127);
	private static final int TETO_Y = Barco.escala(12);
	private static final int ALCAPAO_X = Barco.escala(103);
	private static final int ALCANCE_ALCAPAO = Barco.escala(16);
	private static final int VOLANTE_X = Barco.escala(165);
	private static final int ASSENTO_X = Barco.escala(156);
	private static final int PORTA_X = Barco.escala(26);
	private static final int TICKS_SENTAR = 25;
	private static final int QUADROS_SENTAR = 5;

	private enum Volante { LIVRE, ESCOLHENDO, PARTIDA }

	private final Player jogador;
	private final Scene exterior;
	private final Barco barco;
	private final PoraoDoBarco porao;
	private final BufferedImage[] sentar = new BufferedImage[QUADROS_SENTAR];
	private volatile Volante volante = Volante.LIVRE;
	private volatile boolean navegarSelecionado;
	private int ticksSentar;
	private NavegacaoBarco navegacao;

	private final Plataforma piso = new Plataforma(-Barco.escala(32), PISO_Y, LARGURA + Barco.escala(32), 1);

	public BarcoInterior(Player jogador, Hotbar hotbar, Scene exterior, Barco barco) {
		super(hotbar);

		this.jogador = jogador;
		this.exterior = exterior;
		this.barco = barco;
		this.porao = new PoraoDoBarco(jogador, hotbar, this, barco);
		var folha = new Spritsheet("/res/Spritesheetudo1.0.png");
		for (int i = 0; i < sentar.length; i++) sentar[i] = folha.getSprite(400 + i * 16, 64, 16, 32);

		configurarLarguraCenario(LARGURA);
	}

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
			navegarSelecionado = true;
			CenarioDoAbrigo.posicionarNaEntrada(player, ASSENTO_X, PISO_Y);
			player.direcaoAtual = player.direita;
			volante = Volante.ESCOLHENDO;
			return true;
		}
		if (alcancaSaida(player)) {
			if (navegacao != null && navegacao.explorando()) return navegacao.sairAoConves();
			return Game.sceneManager.atravessarPorta(exterior, barco.getSaidaX(player), barco.getSaidaY(player));
		}
		return alcancaAlcapao(player) && porao.descer(player, ALCAPAO_X);
	}

	public boolean menuVolanteAberto() { return volante != Volante.LIVRE; }

	public void receberTeclaVolante(int tecla, boolean novoPressionamentoJ) {
		if (volante != Volante.ESCOLHENDO) return;
		switch (tecla) {
			case KeyEvent.VK_A, KeyEvent.VK_LEFT, KeyEvent.VK_W, KeyEvent.VK_UP -> navegarSelecionado = true;
			case KeyEvent.VK_D, KeyEvent.VK_RIGHT, KeyEvent.VK_S, KeyEvent.VK_DOWN -> navegarSelecionado = false;
			case KeyEvent.VK_K, KeyEvent.VK_ESCAPE -> volante = Volante.LIVRE;
			case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
				if (novoPressionamentoJ || tecla == KeyEvent.VK_ENTER)
					volante = navegarSelecionado ? Volante.PARTIDA : Volante.LIVRE;
			}
			default -> { }
		}
	}

	boolean voltarDaAtracacao() {
		Rectangle corpo = jogador.getHitbox();
		int x = jogador.getX() + ASSENTO_X - Barco.escala(18) - (int) corpo.getCenterX();
		return Game.sceneManager.irPara(this, x, getEntradaY());
	}

	boolean voltarDoPorao(Player player) {
		return CenarioDoAbrigo.viajar(player, this, ALCAPAO_X + Barco.escala(25), PISO_Y, false);
	}

	public int getEntradaX() {
		Rectangle corpo = jogador.getHitbox();

		return Barco.escala(39) - (corpo.x - jogador.getX());
	}

	public int getEntradaY() {
		Rectangle corpo = jogador.getHitbox();

		return PISO_Y - (corpo.y - jogador.getY()) - corpo.height;
	}

	@Override
	public void tick() {
		// Continua o movimento do mesmo barco enquanto estamos dentro.
		barco.atualizarFlutuacao();
		if (volante != Volante.LIVRE) {
			if (ticksSentar < TICKS_SENTAR && ++ticksSentar == TICKS_SENTAR) audios.Audio.tocarSentarCadeira();
			if (volante == Volante.PARTIDA && ticksSentar == TICKS_SENTAR) {
				if (navegacao == null)
					navegacao = new NavegacaoBarco(jogador, getHotbarSave(), this, (Pier) exterior, barco,
							Game.sceneManager.getWorldMap());
				volante = Volante.LIVRE;
				if (navegacao.explorando()) navegacao.retomar();
				else navegacao.partir();
			}
			return;
		}

		jogador.tick();
		Gravity.apply(jogador);
		Collision.plataforma(jogador, piso);

		Rectangle corpo = jogador.getHitbox();

		// Mantém a parede direita.
		int direita = LARGURA - Barco.escala(8);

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

		if (corpo.x < Barco.escala(5))
			jogador.setX(jogador.getX() + Barco.escala(5) - corpo.x);

		jogador.atualizarQuedaSemPulo();
	}

	private double getEscalaSala() {
		// Mantém a sala inteira dentro da tela.
		return Math.min(getZoom(), Math.min((double) Game.CANVASWIDTH / LARGURA, (double) Game.CANVASHEIGHT / ALTURA));
	}

	private double getTelaX() {
		return (Game.CANVASWIDTH - LARGURA * getEscalaSala()) / 2.0;
	}

	private double getTelaY() {
		double centro = (Game.CANVASHEIGHT - ALTURA * getEscalaSala()) / 2.0;

		return centro + barco.getDeslocamentoFlutuacao() * getEscalaSala();
	}

	@Override
	public void render(Graphics g) {
		java.awt.Graphics2D sala = (java.awt.Graphics2D) g.create();

		try {
			sala.translate(getTelaX(), getTelaY());
			sala.scale(getEscalaSala(), getEscalaSala());

			sala.clipRect(0, 0, LARGURA, ALTURA);

			sala.drawImage(IMAGEM, 0, 0, LARGURA, ALTURA, null);
			int portaY = PISO_Y - Barco.escala(35);
			int meiaPorta = Barco.escala(11);
			sala.setColor(new Color(110, 50, 48));
			sala.fillRect(PORTA_X - meiaPorta, portaY, meiaPorta * 2, PISO_Y - portaY);
			sala.setColor(new Color(224, 140, 103));
			sala.drawRect(PORTA_X - meiaPorta, portaY, meiaPorta * 2, PISO_Y - portaY);
			sala.fillRect(PORTA_X + meiaPorta - 7, portaY + Barco.escala(20), 3, 4);
			int meiaLargura = Barco.escala(13);
			sala.setColor(new Color(53, 31, 27));
			sala.fillRect(ALCAPAO_X - meiaLargura, PISO_Y - Barco.escala(2), meiaLargura * 2, Barco.escala(3));
			sala.setColor(new Color(165, 109, 55));
			sala.fillRect(ALCAPAO_X - meiaLargura, PISO_Y - Barco.escala(2), Barco.escala(3), Barco.escala(2));
			sala.fillRect(ALCAPAO_X + meiaLargura - Barco.escala(3), PISO_Y - Barco.escala(2), Barco.escala(3), Barco.escala(2));
			if (volante == Volante.LIVRE) {
				jogador.render(sala);
			} else {
				int quadro = Math.min(sentar.length - 1, ticksSentar * QUADROS_SENTAR / TICKS_SENTAR);
				SpritePixel.desenhar(sala, sentar[quadro], ASSENTO_X - Barco.escala(8), PISO_Y - Barco.escala(32),
						Barco.escala(16), Barco.escala(32), null);
			}
		} finally {
			sala.dispose();
		}
		if (volante == Volante.ESCOLHENDO) renderizarMenuVolante(g);
	}

	private void renderizarMenuVolante(Graphics g) {
		Graphics menu = g.create(Game.CANVASWIDTH / 2 - 152, Game.CANVASHEIGHT - 108, 304, 79);
		try {
			menu.setColor(new Color(22, 25, 32, 245));
			menu.fillRect(0, 0, 304, 79);
			menu.setColor(new Color(214, 184, 137));
			menu.drawRect(0, 0, 303, 78);
			menu.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
			desenharOpcao(menu, 13, "Navegar", new Color(38, 120, 66), navegarSelecionado);
			desenharOpcao(menu, 156, "Desistir", new Color(156, 49, 53), !navegarSelecionado);
			menu.setColor(Color.WHITE);
			menu.drawString("Setas  ·  J confirmar  ·  K voltar", 51, 65);
		} finally {
			menu.dispose();
		}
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

		return new java.awt.Point((int) Math.round(getTelaX() + corpo.getCenterX() * getEscalaSala()),
				(int) Math.round(getTelaY() + corpo.getCenterY() * getEscalaSala()));
	}
}
