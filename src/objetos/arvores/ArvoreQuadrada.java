package objetos.arvores;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import graficos.Spritsheet;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import objetos.Objeto;

public class ArvoreQuadrada extends Objeto {

	public enum Estado {
		EM_PE, CAINDO, NO_CHAO, SEPARANDO, TRONCO
	}

	private Estado estado = Estado.EM_PE;
	private int golpes, tempoQueda, golpesNoChao, tempoSeparacao, golpesTronco;
	private boolean madeiraPendente;
	private Toco tocoPendente;
	private static final BufferedImage[] FRAMES = carregarFrames();
    private static final java.awt.Rectangle AREA_CAIDA = calcularAreaCaida();
	private static final int FRAMES_QUEDA = 17;
	private static final BufferedImage[] COPAS_CAIDAS = carregarCopasCaidas();
	private boolean cairParaEsquerda;
	private int frameAtualQueda;
	private static final int MACHADADAS_POR_MADEIRA_ANTIGO = 20;
	private static final int SERRADAS_POR_TRONCO_CORTADO = 8;
	private static final int MACHADADAS_PARA_DERRUBAR = 20;
	private static final int SERRADAS_PARA_DERRUBAR = 60;
	private static final int SERRADAS_POR_MACHADADA = SERRADAS_PARA_DERRUBAR / MACHADADAS_PARA_DERRUBAR;
	private static final int MADEIRAS_POR_TRONCO = 4;
	private static final int RENDIMENTO_ANTERIOR = 8;
	private static final int RENDIMENTO_ANTIGO = 40;
	private static final int INICIO_TRONCO_SPRITE = 66;
	private static final int LARGURA_TRONCO_SPRITE = 43;
	private static final int LARGURA_PONTA_TRONCO_SPRITE = 7;
	private static final BufferedImage SPRITE_TRONCO =
			FRAMES[20].getSubimage(INICIO_TRONCO_SPRITE, 96, LARGURA_TRONCO_SPRITE, 16);
	private int larguraRestanteSprite = LARGURA_TRONCO_SPRITE;

	private int madeirasExtraidas;

	private int serradasEmPe;

	// TEMPOS POR FRAME A 60 TICKS/S: A QUICADA E O BALANCO DA ARVORE AINDA EM PE.
	// PROLONGA OS FRAMES 6 A 11; DEPOIS A ARVORE TOMBA SEM PAUSA LONGA NO CHAO.
	// MANTEM O POUSO FINAL EM 1,50 S PARA ACOMPANHAR O AUDIO EM 2X.

	private static final int[] DURACAO_FRAMES_QUEDA = { 5, 5, 4, 4, 3, 3, 8, 8, 8, 8, 8, 8, 5, 5, 4, 4, 8 };
	private static final int TICKS_SEPARACAO = 5;

	private static BufferedImage[] carregarFrames() {
		Spritsheet folha = new Spritsheet("/res/arvores/arvores_anin.png");
		BufferedImage[] frames = new BufferedImage[21];

		// QUEDA: X=32 ATE X=2592, INCLUSIVE (17 FRAMES). SEPARACAO: OS 4 SEGUINTES.
		for (int i = 0; i < frames.length; i++)
			frames[i] = folha.getSprite(32 + i * 160, 0, 160, 112);
		return frames;
	}

	public int getMadeirasExtraidas() {
		return madeirasExtraidas;
	}

    private static java.awt.Rectangle calcularAreaCaida() {
        BufferedImage imagem = FRAMES[16];
        int x0 = 160, y0 = 112, x1 = 65, y1 = -1;
        // X < 66 contém o toco independente, que não pertence mais à árvore caída.
        for (int y = 0; y < imagem.getHeight(); y++)
            for (int x = 66; x < imagem.getWidth(); x++)
                if ((imagem.getRGB(x, y) >>> 24) != 0) {
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
        return new java.awt.Rectangle(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
    }

    @Override public java.awt.Rectangle getAreaAtaque() {
        if (estado != Estado.NO_CHAO) return getHitbox();
        int sx = cairParaEsquerda ? 112 - AREA_CAIDA.x - AREA_CAIDA.width : AREA_CAIDA.x;
        return new java.awt.Rectangle(getX() + (int)(sx * Game.WORLD_SCALE),
                getY() + (int)(AREA_CAIDA.y * Game.WORLD_SCALE),
                (int)(AREA_CAIDA.width * Game.WORLD_SCALE), (int)(AREA_CAIDA.height * Game.WORLD_SCALE));
    }

	public java.awt.Rectangle getAreaAtaque(TipoItem ferramenta) {
		if (estado != Estado.NO_CHAO) return getAreaAtaque();
		if (ferramenta == TipoItem.SERROTE)
			return areaParteCaida(INICIO_TRONCO_SPRITE, 96, larguraRestanteSprite, 16);

		int inicioCopa = INICIO_TRONCO_SPRITE + LARGURA_TRONCO_SPRITE;
		return areaParteCaida(inicioCopa, AREA_CAIDA.y, AREA_CAIDA.x + AREA_CAIDA.width - inicioCopa,
				AREA_CAIDA.height);
	}

	private java.awt.Rectangle areaParteCaida(int x, int y, int largura, int altura) {
		int offsetX = cairParaEsquerda ? 112 - x - largura : x;
		return new java.awt.Rectangle(getX() + (int) (offsetX * Game.WORLD_SCALE),
				getY() + (int) (y * Game.WORLD_SCALE), (int) (largura * Game.WORLD_SCALE),
				(int) (altura * Game.WORLD_SCALE));
	}

	private void extrairMadeiras() {
		int restantes = MADEIRAS_POR_TRONCO - madeirasExtraidas;
		madeirasExtraidas += restantes <= 2 ? restantes : 1;
	}

	private static BufferedImage[] carregarCopasCaidas() {
		BufferedImage[] copas = new BufferedImage[4];
		for (int frame = 0; frame < copas.length; frame++) {
			BufferedImage original = FRAMES[FRAMES_QUEDA - 1 + frame];
			BufferedImage copa = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
			int inicioFolhas = INICIO_TRONCO_SPRITE;
			for (int y = 0; y < original.getHeight(); y++) {
				// A silhueta das folhas avança sobre o tronco na parte de baixo do sprite.
				if (y >= 95) {
					for (int x = INICIO_TRONCO_SPRITE; x < original.getWidth(); x++) {
						int cor = original.getRGB(x, y);
						if ((cor >>> 24) != 0 && ((cor >> 8) & 255) > ((cor >> 16) & 255) + 12) {
							inicioFolhas = x - 1;
							break;
						}
					}
				}
				for (int x = inicioFolhas; x < original.getWidth(); x++)
					copa.setRGB(x, y, original.getRGB(x, y));
			}
			copas[frame] = copa;
		}
		return copas;
	}

	// CONTRUTOR
	public ArvoreQuadrada(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, FRAMES[0]);
		configurarHitbox(96, 160, 32, 64);
	}

	// CRIA UM TRONCO GRANDE JÁ SEPARADO DA ÁRVORE PARA TESTES.
	public static ArvoreQuadrada criarTroncoCarregavel(int x, int chaoY) {
		int larguraTronco = (int) (LARGURA_TRONCO_SPRITE * Game.WORLD_SCALE);
		int alturaTronco = (int) (16 * Game.WORLD_SCALE);

		ArvoreQuadrada tronco = new ArvoreQuadrada(x, chaoY - alturaTronco, larguraTronco, alturaTronco, null);

		// USA O MESMO ESTADO E SPRITE DOS TRONCOS OBTIDOS DAS ÁRVORES.
		tronco.estado = Estado.TRONCO;
		tronco.sprite = SPRITE_TRONCO;

		// AJUSTA A COLISÃO AO TAMANHO DO TRONCO.
		tronco.configurarHitbox(0, 0, larguraTronco, alturaTronco);

		// NÃO GERA TOCO, MATERIAIS OU ANIMAÇÃO DE QUEDA.
		tronco.madeiraPendente = false;
		tronco.tocoPendente = null;
		tronco.vy = 0;

		return tronco;
	}

	// LADO QUE A ARVORE CAI
	public void definirLadoDaQueda(double centroJogadorX) {
		// SO DEFINE O LADO ENQUANTO A ARVORE ESTA EM PE.
		if (estado == Estado.EM_PE) {
			cairParaEsquerda = centroJogadorX > getHitbox().getCenterX();
		}
	}

	// GETER
	public Estado getEstado() {
		return estado;
	}

	@Override
	public void render(Graphics g) {
		if (estaDestruido())
			return;

		if (estado == Estado.TRONCO) {
			desenharTronco(g, sprite, getX() + getDeslocamentoTremor(), getY(), false);
			return;
		}

		// A MADEIRA FICA PARADA. A COPA DESCE MAIS 1 PIXEL DURANTE O TREMOR.
		if (estado == Estado.EM_PE) {
			// A COPA VAI ATE Y=56, INCLUINDO AS TRES LINHAS INFERIORES E O CONTORNO.
			// SEPARA O TRONCO EM X=48..63 PARA NAO MOVER A MADEIRA JUNTO DAS FOLHAS.
			desenharParte(g, 48, 55, 16, 57, 0);
			int tremor = getDeslocamentoTremor();
			desenharParte(g, 0, 0, 160, 55, tremor);
			desenharParte(g, 0, 55, 48, 2, tremor);
			desenharParte(g, 64, 55, 96, 2, tremor);
		} else if (estado == Estado.NO_CHAO || estado == Estado.SEPARANDO) {
			int tremor = estado == Estado.NO_CHAO ? getDeslocamentoTremor() : 0;
			if (larguraRestanteSprite == LARGURA_TRONCO_SPRITE) {
				desenharParte(g, 66, 0, 94, 96, tremor);
				desenharParte(g, 66, 96, 94, 16, 0);
			} else {
				if (larguraRestanteSprite > 0) {
					var area = areaParteCaida(INICIO_TRONCO_SPRITE, 96, larguraRestanteSprite, 16);
					desenharTronco(g, SPRITE_TRONCO, area.x, area.y, cairParaEsquerda);
				}
				int quadro = estado == Estado.NO_CHAO ? 0 : 1 + Math.min(3, tempoSeparacao / TICKS_SEPARACAO);
				if (quadro < COPAS_CAIDAS.length) {
					desenharParte(g, COPAS_CAIDAS[quadro], 66, 0, 94, 96, tremor);
					desenharParte(g, COPAS_CAIDAS[quadro], 66, 96, 94, 16, 0);
				}
			}
		} else if (estado == Estado.CAINDO) {
			// O TOCO JA EXISTE SEPARADAMENTE: NAO RECRIA SUA IMAGEM NOS FRAMES DA QUEDA.
			desenharParte(g, 0, 0, 160, 96, 0);
			desenharParte(g, 0, 96, 48, 16, 0);
			desenharParte(g, 66, 96, 94, 16, 0);
		} else {
			desenharParte(g, 0, 0, sprite.getWidth(), sprite.getHeight(), 0);
		}
	}

	private void desenharTronco(Graphics g, BufferedImage imagem, int x, int y, boolean espelhar) {
		int largura = (int) (larguraRestanteSprite * Game.WORLD_SCALE);
		int altura = (int) (16 * Game.WORLD_SCALE);
		int inicio = espelhar ? x + largura : x;
		int fim = espelhar ? x : x + largura;
		int larguraCorpo = Math.max(0, larguraRestanteSprite - LARGURA_PONTA_TRONCO_SPRITE);
		int fimCorpo = inicio + (espelhar ? -1 : 1) * (int) (larguraCorpo * Game.WORLD_SCALE);
		int inicioPonta = LARGURA_TRONCO_SPRITE - LARGURA_PONTA_TRONCO_SPRITE;
		if (larguraCorpo > 0)
			g.drawImage(imagem, inicio, y, fimCorpo, y + altura, 0, 0, larguraCorpo, 16, null);
		g.drawImage(imagem, fimCorpo, y, fim, y + altura, inicioPonta, 0, LARGURA_TRONCO_SPRITE, 16, null);
	}

	private void desenharParte(Graphics g, int sx, int sy, int largura, int altura, int tremor) {
		desenharParte(g, sprite, sx, sy, largura, altura, tremor);
	}

	private void desenharParte(Graphics g, BufferedImage imagem, int sx, int sy, int largura, int altura, int tremor) {
		int dx = getX() + (int) (sx * Game.WORLD_SCALE) + tremor;
		int dy = getY() + (int) (sy * Game.WORLD_SCALE) + (tremor != 0 ? 1 : 0);

		int larguraDesenho = (int) (largura * Game.WORLD_SCALE);
		int alturaDesenho = (int) (altura * Game.WORLD_SCALE);

		boolean espelhar = cairParaEsquerda && estado != Estado.EM_PE && estado != Estado.TRONCO
				&& (estado != Estado.CAINDO || frameAtualQueda >= 12);

		if (espelhar) {
			// ESPELHA A QUEDA AO REDOR DO CENTRO DO TRONCO DEPOIS DE SEPARADO, ESPELHA
			// DENTRO DO PROPRIO TRONCO.
			int eixoDuplo = estado == Estado.TRONCO ? width : (int) (112 * Game.WORLD_SCALE);

			dx = getX() + eixoDuplo - (int) ((sx + largura) * Game.WORLD_SCALE) + tremor;
		}
		if (!g.hitClip(dx, dy, larguraDesenho, alturaDesenho)) {
			return;
		}
		if (espelhar) {

			g.drawImage(imagem, dx + larguraDesenho, dy, dx, dy + alturaDesenho, sx, sy, sx + largura, sy + altura,
					null);
		} else {
			g.drawImage(imagem, dx, dy, dx + larguraDesenho, dy + alturaDesenho, sx, sy, sx + largura, sy + altura,
					null);
		}
	}

	public boolean podeCarregar() {
		return estado == Estado.TRONCO && madeirasExtraidas < MADEIRAS_POR_TRONCO;
	}

	public boolean estaInteiraCaida() {
		return estado == Estado.NO_CHAO && larguraRestanteSprite == LARGURA_TRONCO_SPRITE;
	}

	public static int larguraDaArvore() { return (int) (FRAMES[0].getWidth() * Game.WORLD_SCALE); }
	public static int alturaDaArvore() { return (int) (FRAMES[0].getHeight() * Game.WORLD_SCALE); }

	@Override
	public boolean estaDestruido() {
		return estado == Estado.TRONCO && larguraRestanteSprite == 0;
	}

	// ENTREGA O TOCO UMA UNICA VEZ PARA A CENA, SEM DUPLICAR NOS TICKS SEGUINTES.
	public Toco consumirTocoPendente() {
		Toco resultado = tocoPendente;
		tocoPendente = null;
		return resultado;
	}

	public boolean consumirMadeiraPendente() {
		boolean resultado = madeiraPendente;
		madeiraPendente = false;
		return resultado;
	}

	public java.awt.Rectangle getAreaQuedaGravetos() {
		java.awt.Rectangle tronco = getHitbox();
		int fimTronco = INICIO_TRONCO_SPRITE + LARGURA_TRONCO_SPRITE;
		int larguraCopa = (int) ((AREA_CAIDA.x + AREA_CAIDA.width - fimTronco) * Game.WORLD_SCALE);
		int larguraOriginal = (int) (LARGURA_TRONCO_SPRITE * Game.WORLD_SCALE);
		int x = cairParaEsquerda ? tronco.x - (larguraOriginal - tronco.width) - larguraCopa
				: tronco.x + larguraOriginal;
		return new java.awt.Rectangle(x, tronco.y, larguraCopa, tronco.height);
	}

	public int getGolpesTronco() {
		return golpesTronco;
	}

	private int larguraAposCorte() {
		int partesRestantes = MADEIRAS_POR_TRONCO - madeirasExtraidas;
		return (LARGURA_TRONCO_SPRITE * partesRestantes + MADEIRAS_POR_TRONCO - 1) / MADEIRAS_POR_TRONCO;
	}

	@Override
	public int getWidth() {
		return estado == Estado.TRONCO ? (int) (larguraRestanteSprite * Game.WORLD_SCALE) : super.getWidth();
	}

	@Override
	public java.awt.Rectangle getHitbox() {
		java.awt.Rectangle area = super.getHitbox();

		if (estado == Estado.TRONCO) {
			area.width = getWidth();
		}

		return area;
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		return ferramenta != null && !ferramenta.estaSemDurabilidade() && switch (ferramenta.getTipo()) {
			case SERROTE -> podeSerrar();
			case MACHADO -> podeSerCortada();
			default -> false;
		};
	}

	public boolean podeSerrar() {
		return podeSerCortada() && madeirasExtraidas < MADEIRAS_POR_TRONCO;
	}

	private boolean podeSerCortada() {
		return !estaQuebrando() && (estado == Estado.EM_PE || estado == Estado.NO_CHAO || podeCarregar());
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		return receberGolpe(ferramenta, 1);
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta, int multiplicador) {
		if (!podeReceberGolpe(ferramenta))
			return false;
		if (ferramenta.getTipo() == TipoItem.MACHADO && (estado == Estado.NO_CHAO || estado == Estado.TRONCO)) {
			audios.Audio.tocarCorteLenha();
		} else {
			audios.Audio.tocarImpactoFerramenta(ferramenta.getTipo());
		}
		iniciarTremor();
		if (estado == Estado.TRONCO && ferramenta.getTipo() == TipoItem.MACHADO) return true;
		int nivel = Math.clamp(ferramenta.getNivelFerramenta(), 1, 6);
		multiplicador = multiplicador * nivel + ferramenta.bonusDeGume();

		if (estado == Estado.EM_PE) {
			if (ferramenta.getTipo() == TipoItem.SERROTE) {
				serradasEmPe = Math.min(MACHADADAS_PARA_DERRUBAR * SERRADAS_POR_MACHADADA, serradasEmPe + nivel);
			}
			else golpes = Math.min(MACHADADAS_PARA_DERRUBAR, golpes + multiplicador);
			if (golpes * SERRADAS_POR_MACHADADA + serradasEmPe
					>= MACHADADAS_PARA_DERRUBAR * SERRADAS_POR_MACHADADA) {
				estado = Estado.CAINDO;
				tempoQueda = 0;
				frameAtualQueda = 0;
				sprite = FRAMES[0];
				// LIBERA O TOCO PARA RECEBER GOLPES ASSIM QUE A QUEDA COMECA.
				// A CENA RETIRA ESTA REFERENCIA UMA VEZ E MANTEM O TOCO INDEPENDENTE.
				tocoPendente = new Toco(getX() + 96, getY() + 192,
						FRAMES[FRAMES_QUEDA - 1].getSubimage(48, 96, 17, 16));
				// O SOM COMECA NA TRANSICAO PARA A QUEDA E NAO SE REPETE NO POUSO.
				audios.Audio.tocarArvoreCaindo();
			}
		} else if (ferramenta.getTipo() == TipoItem.SERROTE) {
			int cortesAntes = golpesTronco / SERRADAS_POR_TRONCO_CORTADO;
			golpesTronco = Math.min(MADEIRAS_POR_TRONCO * SERRADAS_POR_TRONCO_CORTADO, golpesTronco + nivel);
			if (golpesTronco / SERRADAS_POR_TRONCO_CORTADO > cortesAntes) {
				extrairMadeiras();
			}

			if (madeirasExtraidas == MADEIRAS_POR_TRONCO) {
				audios.Audio.tocarMadeiraQuebrando();
			}
		} else {
			golpesNoChao = Math.min(5, golpesNoChao + multiplicador);
			if (golpesNoChao == 5) {
				estado = Estado.SEPARANDO;
				tempoSeparacao = 0;
				sprite = FRAMES[FRAMES_QUEDA];

				audios.Audio.tocarMadeiraQuebrando();
			}

		}
		return true;
	}

	@Override
	public void tick() {
		super.tick();

		if (larguraRestanteSprite > larguraAposCorte()) larguraRestanteSprite--;
		if (estado == Estado.CAINDO) {
			tempoQueda++;
			// AVANCA USANDO O TEMPO DE CADA FRAME, SEM REPETIR OU REINICIAR O SOM.
			int frame = 0;
			int tempoRestante = tempoQueda;
			while (frame < FRAMES_QUEDA && tempoRestante >= DURACAO_FRAMES_QUEDA[frame]) {
				tempoRestante -= DURACAO_FRAMES_QUEDA[frame];
				frame++;
			}

			frameAtualQueda = Math.min(FRAMES_QUEDA - 1, frame);
			sprite = FRAMES[frameAtualQueda];

			if (frame == FRAMES_QUEDA) {
				estado = Estado.NO_CHAO;
				int offsetChaoX = cairParaEsquerda ? (int) (112 * Game.WORLD_SCALE) - 132 - 80 : 132;
				configurarHitbox(offsetChaoX, 192, 80, 32);
				// O TOCO FOI CRIADO NO INICIO; NAO O RECRIA SE JA TIVER SIDO CORTADO.
			}
		} else if (estado == Estado.SEPARANDO) {
			tempoSeparacao++;
			sprite = FRAMES[FRAMES_QUEDA + Math.min(3, tempoSeparacao / TICKS_SEPARACAO)];

			if (tempoSeparacao >= 4 * TICKS_SEPARACAO) {
				estado = Estado.TRONCO;
				// INCLUI AS DUAS EXTREMIDADES E O CONTORNO DO TRONCO COMPLETO.
				sprite = SPRITE_TRONCO;

				int larguraTronco = (int) (LARGURA_TRONCO_SPRITE * Game.WORLD_SCALE);
				var areaTronco = areaParteCaida(INICIO_TRONCO_SPRITE, 96, larguraRestanteSprite, 16);
				setX(areaTronco.x);
				setY(areaTronco.y);

				width = larguraTronco;
				height = (int) (16 * Game.WORLD_SCALE);
				configurarHitbox(0, 0, width, height);
				madeiraPendente = true;
			}
		}
	}

	// SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
	@Override
	public void salvarEstado(save.DadosSave d, String c) {
		super.salvarEstado(d, c);

		d.texto(c + ".estado", estado.name());
		d.inteiro(c + ".golpes", golpes);
		d.inteiro(c + ".serradasEmPe", serradasEmPe);
		d.inteiro(c + ".tempoQueda", tempoQueda);
		d.inteiro(c + ".golpesNoChao", golpesNoChao);
		d.inteiro(c + ".tempoSeparacao", tempoSeparacao);
		d.inteiro(c + ".golpesTronco", golpesTronco);
		d.logico(c + ".madeiraPendente", madeiraPendente);
		d.logico(c + ".cairParaEsquerda", cairParaEsquerda);
		d.inteiro(c + ".frameAtualQueda", frameAtualQueda);
		d.logico(c + ".tocoPendente", tocoPendente != null);
		d.inteiro(c + ".troncosCortadosExtraidos", madeirasExtraidas);
		if (tocoPendente != null)
			save.ObjetosSave.salvar(d, c + ".toco", tocoPendente);
	}

	// RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
	@Override
	public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
		super.carregarEstado(d, c, cena, contexto);

		estado = Estado.valueOf(d.texto(c + ".estado"));
		golpes = d.intervalo(c + ".golpes", 0, MACHADADAS_PARA_DERRUBAR);
		serradasEmPe = d.contem(c + ".serradasEmPe")
				? d.intervalo(c + ".serradasEmPe", 0, MACHADADAS_PARA_DERRUBAR * SERRADAS_POR_MACHADADA)
				: 0;
		tempoQueda = d.intervalo(c + ".tempoQueda", 0, 200);
		golpesNoChao = d.intervalo(c + ".golpesNoChao", 0, 5);
		tempoSeparacao = d.intervalo(c + ".tempoSeparacao", 0, 20);
		golpesTronco = d.intervalo(c + ".golpesTronco", 0, RENDIMENTO_ANTIGO * SERRADAS_POR_TRONCO_CORTADO);
		madeiraPendente = d.logico(c + ".madeiraPendente");
		cairParaEsquerda = d.logico(c + ".cairParaEsquerda");
		frameAtualQueda = d.intervalo(c + ".frameAtualQueda", 0, 16);
		if (d.contem(c + ".troncosCortadosExtraidos")) {
			madeirasExtraidas = Math.min(MADEIRAS_POR_TRONCO,
					d.intervalo(c + ".troncosCortadosExtraidos", 0, RENDIMENTO_ANTERIOR));
		} else {
			int machadadasTronco = d.contem(c + ".machadadasTronco")
					? d.intervalo(c + ".machadadasTronco", 0, RENDIMENTO_ANTIGO * MACHADADAS_POR_MADEIRA_ANTIGO)
					: 0;
			int extraidas = d.contem(c + ".madeirasExtraidas")
					? d.intervalo(c + ".madeirasExtraidas", 0, RENDIMENTO_ANTIGO)
					: Math.min(RENDIMENTO_ANTIGO,
							(golpesTronco / 2) * 2 + machadadasTronco / MACHADADAS_POR_MADEIRA_ANTIGO);
			madeirasExtraidas = extraidas * MADEIRAS_POR_TRONCO / RENDIMENTO_ANTIGO;
			golpesTronco %= 2;
		}
		larguraRestanteSprite = larguraAposCorte();
		if (d.logico(c + ".tocoPendente"))
			tocoPendente = save.ObjetosSave.lerComo(d, c + ".toco", Toco.class, cena, contexto);
		sprite = switch (estado) {
		case EM_PE -> FRAMES[0];
		case CAINDO -> FRAMES[frameAtualQueda];
		case NO_CHAO -> FRAMES[FRAMES_QUEDA - 1];
		case SEPARANDO -> FRAMES[FRAMES_QUEDA + Math.min(3, tempoSeparacao / TICKS_SEPARACAO)];
		case TRONCO -> SPRITE_TRONCO;
		};
	}

}
