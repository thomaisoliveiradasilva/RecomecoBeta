package construcao;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import items.ItemColetavel;
import items.TipoItem;
import main.Game;
import audios.Audio;

public class AnimacaoCorte {

	// TEMPO PARA ATRAVESSAR A BANCADA E CAIR.
	private static final int TEMPO_BANCADA = 30;
	private static final int TEMPO_QUEDA = 24;

	// POSIÇÕES EM PIXELS DA ARTE ORIGINAL DA SERRA.
	// AJUSTE ESTES DOIS VALORES PARA ALINHAR COM SEU SPRITE.
	private static final int ALTURA_BANCADA = 9;
	private static final int POSICAO_LAMINA = 24;

	// IMPEDE QUE O SOM RECOMECE A CADA ATUALIZAÇÃO.
	private boolean somCorteTocado;
	private final SerraCircular serra;
	private final TipoItem produto;
	// SPRITE DO TRONCO GRANDE, IGUAL AO USADO NO MENU DA SERRA.
	private static final BufferedImage TRONCO_GRANDE = new graficos.Spritsheet("/res/arvores/arvores_anin.png")
			.getSprite(32 + 20 * 160 + 66, 96, 43, 16);

	// GUARDA O SPRITE DO TRONCO QUE VAI PASSAR NA SERRA.
	private final BufferedImage madeira;

	private final List<Estilhaco> estilhacos = new ArrayList<>();

	private final int larguraMadeira;
	private final int alturaMadeira;
	// DIMENSÕES DO TRECHO VISÍVEL NO SPRITE ORIGINAL.
	private final int larguraRecorte;
	private final int alturaRecorte;
	private int inicioX;
	private int fimX;
	private int bancadaY;
	private int chaoY;
	private int laminaX;
	private final int larguraCenario;
	private int tempo;
	private int passagemSave;
	private double madeiraX;
	private double madeiraY;

	// INFORMA QUANTAS PASSAGENS CADA RECEITA EXECUTA.
	public static int getTotalPassagens(TipoItem produto) {
		switch (produto) {
		case BARROTE:
		case TABUA:
		case LINHA:
			return 4;

		case BARROTE_GRANDE:
		case COLUNA:
		case LENHA:
			return 2;
		default:
			return 1;
		}
	}

	// PRESERVA AS CHAMADAS QUE NÃO INFORMAM A PASSAGEM.
	public AnimacaoCorte(SerraCircular serra, TipoItem produto, int larguraCenario) {
		this(serra, produto, larguraCenario, 0);
	}

	// CONTRUTOR
	public AnimacaoCorte(SerraCircular serra, TipoItem produto, int larguraCenario, int passagem) {

		this.serra = serra;
		this.passagemSave = passagem;
		this.produto = produto;
		this.larguraCenario = larguraCenario;

		// DEFINE AS RECEITAS QUE UTILIZAM O TRONCO GRANDE.
		boolean usaTroncoGrande = produto == TipoItem.MADEIRA
				|| produto == TipoItem.TABUA || produto == TipoItem.LINHA || produto == TipoItem.COLUNA;

		// MOSTRA NA SERRA O TRONCO CORRESPONDENTE À RECEITA.
		madeira = usaTroncoGrande ? TRONCO_GRANDE : TipoItem.MADEIRA.getSprite();

		if (produto == TipoItem.MADEIRA) {
			BufferedImage pequeno = TipoItem.MADEIRA.getSprite();

			// PRIMEIRA PASSAGEM = INTEIRO; DÉCIMA PASSAGEM = TAMANHO PEQUENO.
			double progresso = Math.max(0, Math.min(9, passagem)) / 9.0;

			// REDUZ O COMPRIMENTO E A ESPESSURA A CADA PASSAGEM.
			larguraRecorte = (int) Math
					.round(madeira.getWidth() + (pequeno.getWidth() - madeira.getWidth()) * progresso);

			alturaRecorte = (int) Math
					.round(madeira.getHeight() + (pequeno.getHeight() - madeira.getHeight()) * progresso);
		} else if (produto == TipoItem.TABUA || produto == TipoItem.BARROTE_GRANDE || produto == TipoItem.LINHA
				|| produto == TipoItem.COLUNA) {
			int totalPassagens = getTotalPassagens(produto);
			int passagemAtual = Math.max(0, Math.min(totalPassagens - 1, passagem));

			// QUATRO PASSAGENS: O TRONCO GRANDE PERDE ESPESSURA TRÊS VEZES.
			double fracaoRestante = (totalPassagens - passagemAtual) / (double) totalPassagens;

			// PRESERVA O COMPRIMENTO PARA PRODUZIR TÁBUAS LONGAS.
			larguraRecorte = madeira.getWidth();

			// REMOVE UMA CAMADA HORIZONTAL A CADA CORTE.
			alturaRecorte = Math.max(1, (int) Math.round(madeira.getHeight() * fracaoRestante));

		} else {
			int totalPassagens = getTotalPassagens(produto);

			// LIMITA A PASSAGEM AO INTERVALO DA RECEITA.
			int passagemAtual = Math.max(0, Math.min(totalPassagens - 1, passagem));

			// CALCULA A PARTE DO TRONCO QUE RESTA EM CADA PASSAGEM.
			double fracaoRestante = (totalPassagens - passagemAtual) / (double) totalPassagens;

			// PRESERVA O COMPRIMENTO ORIGINAL DO TRONCO PEQUENO.
			larguraRecorte = madeira.getWidth();

			// REMOVE CAMADAS HORIZONTAIS, DIMINUINDO SOMENTE A ALTURA.
			alturaRecorte = Math.max(1, (int) Math.round(madeira.getHeight() * fracaoRestante));
		}

		// USA O TAMANHO RECORTADO NO MOVIMENTO E NO CONTATO COM A LÂMINA.
		larguraMadeira = (int) (larguraRecorte * Game.WORLD_SCALE);
		alturaMadeira = (int) (alturaRecorte * Game.WORLD_SCALE);

		// COMEÇA NA EXTREMIDADE ESQUERDA DA BANCADA.
		inicioX = serra.getX();

		// TERMINA COM A MADEIRA INTEIRA FORA DA EXTREMIDADE DIREITA.
		fimX = serra.getX() + serra.getWidth() + 4;

		bancadaY = serra.getY() + (int) (ALTURA_BANCADA * Game.WORLD_SCALE);

		laminaX = serra.getX() + (int) (POSICAO_LAMINA * Game.WORLD_SCALE);

		// USA A BASE DA SERRA COMO ALTURA DO CHÃO.
		chaoY = serra.getY() + serra.getHeight();

		madeiraX = inicioX;
		madeiraY = bancadaY - alturaMadeira;
	}

	public void tick() {
		tick(true);
	}

	void moverComSerra(int dx, int dy) {
		inicioX += dx;
		fimX += dx;
		laminaX += dx;
		bancadaY += dy;
		chaoY += dy;
		madeiraX += dx;
		madeiraY += dy;
		estilhacos.clear();
	}

	public void tick(boolean emitirSom) {
		tempo++;

		// ATUALIZA E REMOVE OS ESTILHAÇOS ENCERRADOS.
		for (int i = estilhacos.size() - 1; i >= 0; i--) {
			Estilhaco estilhaco = estilhacos.get(i);
			estilhaco.tick();

			if (estilhaco.terminou()) {
				estilhacos.remove(i);
			}
		}

		if (tempo <= TEMPO_BANCADA) {

			// MOVE A MADEIRA DA ESQUERDA PARA A DIREITA.
			double progresso = (double) tempo / TEMPO_BANCADA;

			madeiraX = inicioX + (fimX - inicioX) * progresso;
			madeiraY = bancadaY - alturaMadeira;

			// GERA LASCAS SOMENTE ENQUANTO A MADEIRA TOCA A LÂMINA.
			boolean passandoNaLamina = madeiraX <= laminaX && madeiraX + larguraMadeira >= laminaX;

			// TOCA UMA VEZ QUANDO A MADEIRA ENCOSTA NA LÂMINA.
			if (passandoNaLamina && !somCorteTocado) {
				if (emitirSom) {
					Audio.serraCircular();
				}

				somCorteTocado = true;
			}

			if (passandoNaLamina && tempo % 3 == 0) {
				for (int i = 0; i < 3; i++) {
					estilhacos.add(new Estilhaco(laminaX, bancadaY - 2));
				}
			}

		} else {

			// A QUEDA ACELERA CONFORME O TEMPO AVANÇA.
			double progresso = Math.min(1.0, (double) (tempo - TEMPO_BANCADA) / TEMPO_QUEDA);

			madeiraX = fimX;

			double inicioY = bancadaY - alturaMadeira;
			double destinoY = chaoY - alturaMadeira;

			madeiraY = inicioY + (destinoY - inicioY) * progresso * progresso;
		}
	}

	public boolean terminou() {
		return tempo >= TEMPO_BANCADA + TEMPO_QUEDA;
	}

	public ItemColetavel criarProduto() {

		// O PRODUTO SÓ EXISTE COMO ITEM COLETÁVEL NO FIM DA QUEDA.
		ItemColetavel item = new ItemColetavel(0, 0, produto);

		int produtoX = Math.max(0, Math.min(fimX, larguraCenario - item.getWidth()));

		int produtoY = Math.max(0, chaoY - item.getHeight());

		item.setX(produtoX);
		item.setY(produtoY);

		return item;
	}

	public void render(Graphics g) {
		int x = (int) Math.round(madeiraX);
		int y = (int) Math.round(madeiraY);

		// RETIRA A PARTE SUPERIOR E A EXTREMIDADE DIREITA DO TRONCO.
		int recorteY = madeira.getHeight() - alturaRecorte;

		// DESENHA SOMENTE O TRECHO RESTANTE, SEM COMPRIMIR O SPRITE.
		g.drawImage(madeira, x, y, x + larguraMadeira, y + alturaMadeira, 0, recorteY, larguraRecorte,
				recorteY + alturaRecorte, null);

		// MANTÉM AS LASCAS POR CIMA DO TRONCO.
		for (Estilhaco estilhaco : estilhacos) {
			estilhaco.render(g);
		}
	}

	// CADA ESTILHAÇO POSSUI POSIÇÃO, VELOCIDADE E TEMPO DE VIDA.
	private static class Estilhaco {

		private double x;
		private double y;
		private double vx;
		private double vy;
		private int idade;
		private final Color cor;

		Estilhaco(double x, double y) {
			this.x = x;
			this.y = y;

			ThreadLocalRandom random = ThreadLocalRandom.current();

			vx = random.nextDouble(-1.8, 1.8);
			vy = random.nextDouble(-3.0, -1.0);

			cor = random.nextBoolean() ? new Color(177, 122, 65) : new Color(222, 177, 108);
		}

		void tick() {
			idade++;

			x += vx;
			y += vy;

			// A GRAVIDADE PUXA A LASCA PARA BAIXO.
			vy += 0.18;
		}

		boolean terminou() {
			return idade >= 24;
		}

		void render(Graphics g) {
			g.setColor(cor);

			// DESENHA UMA PEQUENA LASCA DE MADEIRA.
			g.fillRect((int) Math.round(x), (int) Math.round(y), 3, 2);
		}
	}

	// PARTÍCULAS DECORATIVAS SÃO RECRIADAS PELO JOGO; O PRODUTO É PRESERVADO.
	public void salvarEstado(save.DadosSave d, String c) {
		d.texto(c + ".produto", produto.name());
		d.inteiro(c + ".passagem", passagemSave);
		d.inteiro(c + ".larguraCenario", larguraCenario);

		d.inteiro(c + ".tempo", tempo);
		d.decimal(c + ".madeiraX", madeiraX);
		d.decimal(c + ".madeiraY", madeiraY);
		d.logico(c + ".somCorteTocado", somCorteTocado);
	}

	public static AnimacaoCorte carregarEstado(save.DadosSave d, String c, SerraCircular serra) {
		TipoItem produto = TipoItem.valueOf(d.texto(c + ".produto"));
		save.ObjetosSave.validarProduto(produto);
		int passagem = d.intervalo(c + ".passagem", 0, getTotalPassagens(produto) - 1);
		AnimacaoCorte a = new AnimacaoCorte(serra, produto, d.intervalo(c + ".larguraCenario", 1, 100000), passagem);
		a.tempo = d.intervalo(c + ".tempo", 0, 54);
		a.madeiraX = d.decimal(c + ".madeiraX");
		a.madeiraY = d.decimal(c + ".madeiraY");
		a.somCorteTocado = d.logico(c + ".somCorteTocado");
		return a;
	}

}
