package inventario;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

final class EnigmaEstudos {
	static final int LADO = 4;
	static final int TAMANHO = 32;
	private static final int LESTE = 2, OESTE = 8;
	private static final int LINHA_ENTRADA = 1, LINHA_SAIDA = 2;
	private static final int ENTRADA = LINHA_ENTRADA * LADO;
	private static final int SAIDA = LINHA_SAIDA * LADO + LADO - 1;
	private static final int DURACAO_FLUXO = engine.GameLoop.FREQUENCIA / 2;
	private static final int[] CONEXOES = {6, 12, 5, 3, 9, 10};
	private static final int[] DX = {0, 1, 0, -1};
	private static final int[] DY = {-1, 0, 1, 0};
	private static final int[] COMPRIMENTOS = {7, 7, 9, 9, 11, 13, 15};
	private static final BufferedImage[] SPRITES = carregarSprites();
	private final int[] pecas = new int[LADO * LADO];
	private record Trecho(int posicao, int entrada, int saida) {}
	private List<Trecho> caminho = List.of();
	private double inicioFluxo;
	private double fluxoVisivel;
	private int ticksFluxo;
	private int selecionado = ENTRADA;
	private int origem = -1;
	private boolean resolvido;

	EnigmaEstudos(int etapasConcluidas) {
		var sorteio = ThreadLocalRandom.current();
		List<Integer> rota = new ArrayList<>();
		if (!montarRota(ENTRADA, COMPRIMENTOS[etapasConcluidas], rota, sorteio))
			throw new IllegalStateException("Não foi possível montar a rota de Marcenaria.");
		for (int i = 0; i < pecas.length; i++) pecas[i] = sorteio.nextInt(CONEXOES.length);
		for (int i = 0; i < rota.size(); i++) {
			int atual = rota.get(i);
			int entrada = i == 0 ? OESTE : direcaoEntre(atual, rota.get(i - 1));
			int saida = i == rota.size() - 1 ? LESTE : direcaoEntre(atual, rota.get(i + 1));
			for (int peca = 0; peca < CONEXOES.length; peca++) {
				if (CONEXOES[peca] == (entrada | saida)) pecas[atual] = peca;
			}
		}
		int[] solucao = pecas.clone();
		int diferentes;
		boolean conectado;
		do {
			for (int i = pecas.length - 1; i > 0; i--) trocar(i, sorteio.nextInt(i + 1));
			diferentes = 0;
			for (int posicao : rota)
				if (pecas[posicao] != solucao[posicao]) diferentes++;
			conectado = atualizarConexao();
		} while (conectado || diferentes < 3 + etapasConcluidas);
	}

	private static boolean montarRota(int posicao, int restantes, List<Integer> rota, ThreadLocalRandom sorteio) {
		int x = posicao % LADO, y = posicao / LADO;
		int distancia = Math.abs(SAIDA % LADO - x) + Math.abs(LINHA_SAIDA - y);
		if (rota.contains(posicao) || distancia >= restantes) return false;
		if (posicao == SAIDA && restantes != 1) return false;
		rota.add(posicao);
		if (restantes == 1) {
			if (posicao == SAIDA) return true;
		} else {
			int direcoes = 0b1111;
			while (direcoes != 0) {
				int escolha = sorteio.nextInt(Integer.bitCount(direcoes));
				int candidatas = direcoes;
				for (int i = 0; i < escolha; i++) candidatas &= candidatas - 1;
				int direcao = Integer.numberOfTrailingZeros(candidatas);
				direcoes &= ~(1 << direcao);
				int nx = x + DX[direcao], ny = y + DY[direcao];
				if (nx >= 0 && nx < LADO && ny >= 0 && ny < LADO
						&& montarRota(ny * LADO + nx, restantes - 1, rota, sorteio)) return true;
			}
		}
		rota.removeLast();
		return false;
	}

	private static int direcaoEntre(int origem, int destino) {
		return switch (destino - origem) {
			case -LADO -> 1;
			case 1 -> LESTE;
			case LADO -> 4;
			case -1 -> OESTE;
			default -> throw new IllegalArgumentException("Casas precisam ser vizinhas.");
		};
	}

	private static BufferedImage[] carregarSprites() {
		var folha = new graficos.Spritsheet("/res/menus/blocos-marcenaria.png");
		var sprites = new BufferedImage[CONEXOES.length];
		for (int i = 0; i < sprites.length; i++)
			sprites[i] = folha.getSprite(i % 3 * TAMANHO, i / 3 * TAMANHO, TAMANHO, TAMANHO);
		return sprites;
	}

	void clicar(int coluna, int linha) {
		selecionado = linha * LADO + coluna;
		confirmar();
	}

	void confirmar() {
		if (resolvido) return;
		if (origem < 0) {
			origem = selecionado;
			atualizarConexao();
			audios.Audio.tocarPegarBlocoEstudo();
			return;
		}
		trocar(origem, selecionado);
		origem = -1;
		audios.Audio.tocarColocarBlocoEstudo();
		resolvido = atualizarConexao();
	}

	boolean atualizarFluxo() {
		if (ticksFluxo < DURACAO_FLUXO) {
			ticksFluxo++;
			double progresso = ticksFluxo / (double) DURACAO_FLUXO;
			fluxoVisivel = inicioFluxo + (caminho.size() - inicioFluxo) * progresso;
		}
		return resolvido && ticksFluxo == DURACAO_FLUXO;
	}

	boolean estaResolvido() {
		return resolvido;
	}

	boolean soltar() {
		if (origem < 0) return false;
		selecionado = origem;
		origem = -1;
		audios.Audio.tocarColocarBlocoEstudo();
		atualizarConexao();
		return true;
	}

	void mover(int dx, int dy) {
		if (resolvido) return;
		int x = selecionado % LADO + dx, y = selecionado / LADO + dy;
		if (x < 0 || x >= LADO || y < 0 || y >= LADO) return;
		selecionado = y * LADO + x;
		audios.Audio.tocarDirecional();
	}

	private void trocar(int a, int b) {
		int peca = pecas[a];
		pecas[a] = pecas[b];
		pecas[b] = peca;
	}

	private boolean atualizarConexao() {
		List<Trecho> conectado = new ArrayList<>();
		boolean[] visitado = new boolean[pecas.length];
		boolean completo = false;
		int x = 0, y = LINHA_ENTRADA, entrada = OESTE;
		for (int i = 0; i < pecas.length; i++) {
			int posicao = y * LADO + x;
			if (posicao == origem) break;
			int peca = CONEXOES[pecas[posicao]];
			if ((peca & entrada) == 0 || visitado[posicao]) break;
			visitado[posicao] = true;
			int saida = peca & ~entrada;
			int direcao = Integer.numberOfTrailingZeros(saida);
			conectado.add(new Trecho(posicao, Integer.numberOfTrailingZeros(entrada), direcao));
			x += DX[direcao];
			y += DY[direcao];
			if (x < 0 || y < 0 || x >= LADO || y >= LADO) {
				completo = x == LADO && y == LINHA_SAIDA && saida == LESTE;
				break;
			}
			entrada = 1 << ((direcao + 2) % 4);
		}
		if (!caminho.equals(conectado)) {
			int prefixo = 0;
			while (prefixo < caminho.size() && prefixo < conectado.size()
					&& caminho.get(prefixo).equals(conectado.get(prefixo))) prefixo++;
			inicioFluxo = Math.min(fluxoVisivel, prefixo);
			fluxoVisivel = inicioFluxo;
			caminho = conectado;
			ticksFluxo = inicioFluxo == caminho.size() ? DURACAO_FLUXO : 0;
		}
		return completo;
	}

	void render(Graphics g, int esquerda, int topo, boolean foco) {
		for (int i = 0; i < pecas.length; i++) {
			if (i == origem) continue;
			int x = esquerda + (i % LADO) * TAMANHO;
			int y = topo + (i / LADO) * TAMANHO;
			g.drawImage(SPRITES[pecas[i]], x, y, null);
		}
		desenharFluxo(g, esquerda, topo);
		if (resolvido && ticksFluxo == DURACAO_FLUXO) {
			int x = esquerda + LADO * TAMANHO;
			int y = topo + LINHA_SAIDA * TAMANHO + 15;
			g.setColor(new Color(0x4cceff));
			g.fillRect(x - 1, y - 1, 7, 3);
			g.fillOval(x + 2, y - 4, 8, 9);
			g.setColor(new Color(0xc8faff));
			g.fillOval(x + 4, y - 2, 4, 5);
		}
		if (!foco || resolvido) return;
		int x = esquerda + selecionado % LADO * TAMANHO;
		int y = topo + selecionado / LADO * TAMANHO;
		graficos.SeletorAnimado.desenhar(g, new java.awt.Rectangle(x, y, TAMANHO, TAMANHO),
				origem >= 0 ? Color.CYAN : Color.YELLOW);
		if (origem >= 0) {
			g.setColor(new Color(0, 0, 0, 90));
			g.fillRect(x + 5, y + 5, TAMANHO - 1, TAMANHO - 1);
			g.drawImage(SPRITES[pecas[origem]], x + 3, y + 3, null);
		}
	}

	private void desenharFluxo(Graphics g, int esquerda, int topo) {
		for (int i = 0; i < caminho.size() && i < fluxoVisivel; i++) {
			Trecho trecho = caminho.get(i);
			int cx = esquerda + trecho.posicao() % LADO * TAMANHO + 15;
			int cy = topo + trecho.posicao() / LADO * TAMANHO + 15;
			int entrada = trecho.entrada(), saida = trecho.saida();
			int ex = cx + DX[entrada] * (DX[entrada] > 0 ? 16 : 15);
			int ey = cy + DY[entrada] * (DY[entrada] > 0 ? 16 : 15);
			int sx = cx + DX[saida] * (DX[saida] > 0 ? 16 : 15);
			int sy = cy + DY[saida] * (DY[saida] > 0 ? 16 : 15);
			double progresso = Math.min(1, fluxoVisivel - i) * 2;
			desenharLinha(g, ex, ey, cx, cy, Math.min(1, progresso));
			if (progresso > 1) desenharLinha(g, cx, cy, sx, sy, progresso - 1);
		}
	}

	private static void desenharLinha(Graphics g, int x, int y, int fimX, int fimY, double progresso) {
		int fx = x + (int) Math.round((fimX - x) * progresso);
		int fy = y + (int) Math.round((fimY - y) * progresso);
		boolean vertical = x == fimX;
		g.setColor(new Color(0x55cbef));
		g.fillRect(Math.min(x, fx) - (vertical ? 1 : 0), Math.min(y, fy) - (vertical ? 0 : 1),
				Math.abs(fx - x) + (vertical ? 3 : 1), Math.abs(fy - y) + (vertical ? 1 : 3));
		g.setColor(new Color(0xd0ffff));
		g.drawLine(x, y, fx, fy);
	}
}
