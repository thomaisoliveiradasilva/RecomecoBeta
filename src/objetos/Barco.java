package objetos;

import java.awt.Rectangle;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entidades.Player;
import main.Game;
import world.Scene;
import world.BarcoInterior;

public class Barco extends Objeto {

	// Coordenadas na imagem original do exterior.
	private static final int CONVES_Y = 80;
	private static final int TETO_Y = 16;
	private static final int TETO_X = 48;
	private static final int TETO_LARGURA = 112;
	public static final int CENTRO_PORTA = 76;

	private double fase;
	private int deslocamentoAnterior;

	private BarcoInterior interior;

	public Barco(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
	}

	@Override
	public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {

		super.carregarEstado(d, c, cena, contexto);

		// Altura inicial do barco, inclusive em partidas salvas.
		setY(120);

		// Reinicia a flutuação nessa altura.
		fase = 0;
		deslocamentoAnterior = 0;
	}

	public static int escala(int valor) {
		return (int) Math.round(valor * Game.WORLD_SCALE);
	}

	public Rectangle getConves() {
		return new Rectangle(getX() - escala(8), getY() + escala(CONVES_Y) + 12, escala(200), 1);
	}

	public Rectangle getTeto() {
		return new Rectangle(getX() + escala(TETO_X), getY() + escala(TETO_Y), escala(TETO_LARGURA), 1);
	}

	public Rectangle getEntrada() {
		Rectangle conves = getConves();

		int alturaEntrada = escala(32);

		return new Rectangle(getX() + escala(CENTRO_PORTA - 10), conves.y - alturaEntrada, escala(20), alturaEntrada);
	}

	private Rectangle getPonta() {
		return new Rectangle(getX() + escala(192), getY() + escala(64), escala(8), escala(32));
	}

	private boolean estaApoiado(Player jogador, Rectangle apoio) {
		Rectangle corpo = jogador.getHitbox();

		return jogador.getVy() >= 0 && corpo.x < apoio.getMaxX() && corpo.getMaxX() > apoio.x
				&& Math.abs(corpo.getMaxY() - apoio.y) <= 1;
	}

	// Avança a flutuação sem transportar o jogador externo.
	public int atualizarFlutuacao() {
		fase += Math.PI * 2.0 / 240.0;

		int deslocamento = (int) Math.round(Math.sin(fase) * escala(2));

		y += deslocamento - deslocamentoAnterior;
		deslocamentoAnterior = deslocamento;

		return deslocamento;
	}

	// Usado quando o jogador está no exterior.
	public void atualizarFlutuacao(Player jogador) {
		boolean levarJogador = !jogador.estaNaEscada()
				&& (estaApoiado(jogador, getConves()) || estaApoiado(jogador, getTeto()));

		int anterior = deslocamentoAnterior;
		int atual = atualizarFlutuacao();

		if (levarJogador) {
			jogador.y += atual - anterior;
		}
	}

	public int getDeslocamentoFlutuacao() {
		return deslocamentoAnterior;
	}

	private void apoiar(Player jogador, Rectangle apoio, double pesAntes) {
		if (jogador.estaNaEscada() || jogador.getVy() < 0) {
			return;
		}

		Rectangle corpo = jogador.getHitbox();

		int offsetPes = corpo.y - jogador.getY() + corpo.height;

		double pesAgora = jogador.y + offsetPes;

		boolean alinhado = corpo.x < apoio.getMaxX() && corpo.getMaxX() > apoio.x;

		if (alinhado && pesAntes <= apoio.y && pesAgora >= apoio.y) {
			jogador.setY(apoio.y - offsetPes);
			jogador.vy = 0;
			jogador.confirmarApoioPulo();
		}
	}

	public void colidir(Player jogador, Rectangle corpoAntes, double pesAntes) {
		// Verifica o teto primeiro para quem cai de cima.
		apoiar(jogador, getTeto(), pesAntes);
		apoiar(jogador, getConves(), pesAntes);

		Rectangle ponta = getPonta();
		Rectangle corpo = jogador.getHitbox();

		if (!corpo.intersects(ponta)) {
			return;
		}

		if (corpoAntes.getMaxX() <= ponta.x) {
			jogador.setX(jogador.getX() + ponta.x - (int) corpo.getMaxX());
		} else if (corpoAntes.x >= ponta.getMaxX()) {
			jogador.setX(jogador.getX() + (int) ponta.getMaxX() - corpo.x);
		}
	}

	public boolean podeEntrar(Player jogador) {
		return estaApoiado(jogador, getConves()) && jogador.getHitbox().intersects(getEntrada());
	}

	public boolean entrar(Player jogador, inventario.Hotbar hotbar, Scene exterior) {
		if (Game.sceneManager.estaEmTransicao() || jogador.estaNaEscada() || jogador.segurando
				|| jogador.temTransporteTroncos() || jogador.estaPuxandoCarroca()) {
			return false;
		}

		// Só entra pelo convés, nunca ao passar sobre o teto.
		if (!podeEntrar(jogador)) return false;

		if (interior == null) {
			interior = new BarcoInterior(jogador, hotbar, exterior, this);
		}

		return Game.sceneManager.irPara(interior, interior.getEntradaX(), interior.getEntradaY());
	}

	public void renderizarCamada(Graphics g, boolean casco) {
		Graphics camada = g.create();
		try {
			int corte = getY() + escala(72);
			int topo = casco ? corte : getY();
			int altura = casco ? escala(112 - 72) : corte - topo;
			camada.clipRect(getX(), topo, getLarguraVisual(), altura);
			render(camada);
		} finally {
			camada.dispose();
		}
	}

	public int getSaidaX(Player jogador) {
		Rectangle corpo = jogador.getHitbox();

		return getX() + escala(CENTRO_PORTA - 24) - (corpo.x - jogador.getX());
	}

	public int getSaidaY(Player jogador) {
		Rectangle corpo = jogador.getHitbox();

		return getConves().y - (corpo.y - jogador.getY()) - corpo.height;
	}
}
