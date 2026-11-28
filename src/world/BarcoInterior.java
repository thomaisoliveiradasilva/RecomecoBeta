package world;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.Spritsheet;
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

	private final Player jogador;
	private final Scene exterior;
	private final Barco barco;

	private final Plataforma piso = new Plataforma(-Barco.escala(32), PISO_Y, LARGURA + Barco.escala(32), 1);

	public BarcoInterior(Player jogador, Hotbar hotbar, Scene exterior, Barco barco) {
		super(hotbar);

		this.jogador = jogador;
		this.exterior = exterior;
		this.barco = barco;

		configurarLarguraCenario(LARGURA);
	}

	@Override
	public boolean ambienteFechado() {
		return true;
	}

	public int getEntradaX() {
		Rectangle corpo = jogador.getHitbox();

		// Aparece afastado da saída automática.
		return Barco.escala(40) - (corpo.x - jogador.getX());
	}

	public int getEntradaY() {
		Rectangle corpo = jogador.getHitbox();

		return PISO_Y - (corpo.y - jogador.getY()) - corpo.height;
	}

	@Override
	public void tick() {
		// Continua o movimento do mesmo barco enquanto estamos dentro.
		barco.atualizarFlutuacao();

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

		// Mais da metade do corpo passou da borda esquerda.
		if (corpo.getCenterX() < 0 && !Game.sceneManager.estaEmTransicao()) {
			Game.sceneManager.irPara(exterior, barco.getSaidaX(jogador), barco.getSaidaY(jogador));

			return;
		}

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

			jogador.render(sala);
		} finally {
			sala.dispose();
		}
	}

	@Override
	public java.awt.Point getCentroPlayerNaTela(Player player) {
		Rectangle corpo = player.getHitbox();

		return new java.awt.Point((int) Math.round(getTelaX() + corpo.getCenterX() * getEscalaSala()),
				(int) Math.round(getTelaY() + corpo.getCenterY() * getEscalaSala()));
	}
}
