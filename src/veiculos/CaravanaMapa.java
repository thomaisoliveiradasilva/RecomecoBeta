package veiculos;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import entidades.Player;
import graficos.Spritsheet;

public final class CaravanaMapa {

	// Índices das linhas, começando em zero.
	private static final int LINHA_BAIXO = 0;
	private static final int LINHA_ESQUERDA = 1;
	private static final int LINHA_DIREITA = 2;
	private static final int LINHA_CIMA = 3;

	private static final int DISTANCIA_ENTRE_CARROCAS = 18;
	private static final int DISTANCIA_DO_JOGADOR = 12;

	private record Marca(double x, double y, double distancia, int direcao) {
	}

	private record Desenho(int indice, Marca marca) {
	}

	private final Player jogador;
	private final List<Carroca> carrocas = new ArrayList<>();
	private final List<Marca> caminho = new ArrayList<>();
	private final BufferedImage[][] sprites = new BufferedImage[4][4];

	private double distanciaPercorrida;
	private double ultimoX;
	private double ultimoY;
	private boolean movimentando;

	public CaravanaMapa(Player jogador) {
		this.jogador = jogador;

		Spritsheet folha = new Spritsheet("/res/Spritesheetudo1.0.png");

		for (int linha = 0; linha < 4; linha++) {
			for (int frame = 0; frame < 4; frame++) {
				sprites[linha][frame] = folha.getSprite(240 + frame * 16, 64 + linha * 16, 16, 16);
			}
		}
	}

	public boolean temCarrocas() {
		return !carrocas.isEmpty();
	}

	public List<Carroca> getCarrocas() {
		return List.copyOf(carrocas);
	}

	public void definirCarrocas(List<Carroca> novas) {
		if (novas.size() > 5 || (!novas.isEmpty() && !novas.equals(novas.get(0).listarFilaViagem()))) {
			throw new IllegalArgumentException("Caravana inválida.");
		}

		carrocas.clear();
		carrocas.addAll(novas);
		reiniciarCaminho();
	}

	public void limpar() {
		carrocas.clear();
		caminho.clear();
		movimentando = false;
	}

	private double centroX() {
		return jogador.getXPreciso() + jogador.mapaIdle[0].getWidth() / 2.0;
	}

	private double centroY() {
		return jogador.getYPreciso() + jogador.mapaIdle[0].getHeight() / 2.0;
	}

	private int direcaoAtual() {
		return jogador.direcaoAtualTop == jogador.topIdle ? jogador.topDown : jogador.direcaoAtualTop;
	}

	public void reiniciarCaminho() {
		caminho.clear();
		distanciaPercorrida = 0;
		movimentando = false;

		ultimoX = centroX();
		ultimoY = centroY();

		if (carrocas.isEmpty()) {
			return;
		}

		int direcao = direcaoAtual();

		int dx = direcao == jogador.topRight ? 1 : direcao == jogador.topLeft ? -1 : 0;

		int dy = direcao == jogador.topDown ? 1 : direcao == jogador.topUp ? -1 : 0;

		int comprimento = (carrocas.size() + 2) * DISTANCIA_ENTRE_CARROCAS;

		for (int distancia = comprimento; distancia >= 0; distancia--) {

			caminho.add(new Marca(ultimoX - dx * distancia, ultimoY - dy * distancia, -distancia, direcao));
		}
	}

	public void atualizar() {
		if (carrocas.isEmpty()) {
			return;
		}

		double x = centroX();
		double y = centroY();
		double movimento = Math.hypot(x - ultimoX, y - ultimoY);

		movimentando = movimento > 0.0001;

		if (!movimentando) {
			return;
		}

		distanciaPercorrida += movimento;

		caminho.add(new Marca(x, y, distanciaPercorrida, direcaoAtual()));

		ultimoX = x;
		ultimoY = y;

		double limite = distanciaPercorrida - (carrocas.size() + 2) * DISTANCIA_ENTRE_CARROCAS;

		while (caminho.size() > 2 && caminho.get(1).distancia() < limite) {
			caminho.remove(0);
		}
	}

	private Marca localizar(double distancia) {
		Marca anterior = caminho.get(0);

		for (int i = 1; i < caminho.size(); i++) {
			Marca atual = caminho.get(i);

			if (atual.distancia() >= distancia) {
				double trecho = atual.distancia() - anterior.distancia();

				double progresso = trecho <= 0 ? 0
						: Math.max(0, Math.min(1, (distancia - anterior.distancia()) / trecho));

				return new Marca(anterior.x() + (atual.x() - anterior.x()) * progresso,
						anterior.y() + (atual.y() - anterior.y()) * progresso, distancia, atual.direcao());
			}

			anterior = atual;
		}

		return anterior;
	}

	private int linhaSprite(int direcao) {
		return switch (direcao) {
		case 1 -> LINHA_CIMA;
		case 2 -> LINHA_BAIXO;
		case 3 -> LINHA_ESQUERDA;
		case 4 -> LINHA_DIREITA;
		default -> LINHA_BAIXO;
		};
	}

	// false: atrás do jogador; true: na frente do jogador.
	public void render(Graphics g, boolean frente) {
		if (carrocas.isEmpty() || caminho.isEmpty()) {
			return;
		}

		List<Desenho> desenhos = new ArrayList<>();
		double distanciaVisual = distanciaPercorrida - Math.hypot(
				jogador.getXPreciso() - main.Game.getJogadorVisualX(jogador),
				jogador.getYPreciso() - main.Game.getJogadorVisualY(jogador));

		for (int i = 0; i < carrocas.size(); i++) {
			Marca marca = localizar(distanciaVisual - DISTANCIA_DO_JOGADOR - i * DISTANCIA_ENTRE_CARROCAS);

			if ((marca.y() > centroY()) == frente) {
				desenhos.add(new Desenho(i, marca));
			}
		}

		desenhos.sort(Comparator.comparingDouble(desenho -> desenho.marca().y()));

		int frame = movimentando ? ((int) (distanciaPercorrida / 2)) % 4 : 0;

		for (Desenho desenho : desenhos) {
			Marca marca = desenho.marca();

			g.drawImage(sprites[linhaSprite(marca.direcao())][frame], (int) Math.round(marca.x()) - 8,
					(int) Math.round(marca.y()) - 8, null);
		}
	}
}
