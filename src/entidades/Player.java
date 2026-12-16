package entidades;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import objetos.arvores.ArvoreQuadrada;
import veiculos.Carroca;
import world.Scene;

public class Player extends Entity {
	private volatile plataformaTiles.BombaDagua bombaEmUso;

	public boolean estaBombeando() {
		var bomba = bombaEmUso;
		return bomba != null && bomba.animandoAlavanca();
	}

	public void repetirBombeamento() {
		var bomba = bombaEmUso;
		if (bomba != null) bomba.enfileirarBombeada();
	}

	public void definirBombeamentoContinuo(boolean ativo) {
		var bomba = bombaEmUso;
		if (bomba != null) bomba.definirBombeamentoContinuo(ativo);
	}

	public void iniciarBombeamento(plataformaTiles.BombaDagua bomba) {
		var corpo = getHitbox();
		direcaoAtual = direita;
		setX(bomba.getX() + (int) (4 * Game.WORLD_SCALE));
		setY(bomba.getY() + bomba.getHeight() - (corpo.y - getY() + corpo.height));
		vy = 0;
		setPuloPressionado(false);
		setUsoFerramentaContinuo(false);
		bombaEmUso = bomba;
	}
	public static final int VIDA_MAXIMA = 100;
	private static final int TEMPO_PINGANDO = 3 * engine.GameLoop.FREQUENCIA;
	private int umidadeDaChuva;
	private int vida = VIDA_MAXIMA;

	public int getVida() {
		return vida;
	}

	public void setVida(int vida) {
		this.vida = Math.max(0, Math.min(VIDA_MAXIMA, vida));
	}
	private construcao.Escada escadaNoOmbro;
	private boolean naEscada;
	private boolean bloquearReentradaEscada;
	private int tempoSomEscada;
	private int frameEscada, tempoEscada;
	private final BufferedImage[] escaladaSprites = new BufferedImage[2];
	private final BufferedImage[] puloEscadaSprites = new BufferedImage[3];
	private final BufferedImage[] escaladaComEscadaSprites = new BufferedImage[2];
	private final BufferedImage[] corpoSerrote = new BufferedImage[5];
	private final BufferedImage[] animacaoSerrote = new BufferedImage[5];
	private final BufferedImage[] animacaoPederneira = new BufferedImage[5];

	private static final int LINHA_SERROTE = 4;
	private static final int LINHA_PEDERNEIRA = 5;
	private static final int BATIDAS_POR_FAGULHA = 4;
	private int batidasPederneira;
	private static final double DURACAO_FRAME_SERROTE_MS = 30.0;

	private double tempoSerroteMs;

	// Posição da ferramenta relativa ao canto superior esquerdo
	// do frame 16x32 do herói. Ajuste conforme a posição da mão.
	private static final int SERROTE_OFFSET_X = 10;
	private static final int SERROTE_OFFSET_Y = 15;
	private static final int PEDERNEIRA_OFFSET_X = SERROTE_OFFSET_X;
	private static final int PEDERNEIRA_OFFSET_Y = SERROTE_OFFSET_Y;

	public boolean estaNaEscada() {
		return naEscada;
	}

	public void iniciarNaEscada() {
		naEscada = true;
		noChao = pulando = false;
		vy = 0;
	}

	public boolean estaCarregandoEscada() {
		return escadaNoOmbro != null;
	}

	public construcao.Escada getEscadaNoOmbro() {
		return escadaNoOmbro;
	}

	public void pegarEscada(construcao.Escada escada) {
		escadaNoOmbro = escada;
		objetoSegurando = escada;
		segurando = true;
		naEscada = false;
		walkIndex = walkFrames = 0;
		mostrarColetaDeObjeto(escada);
	}

	public void soltarEscada() {
		escadaNoOmbro = null;
		objetoSegurando = null;
		segurando = false;
	}

	public boolean estaUsandoSerrote() {
		return usandoFerramenta && linhaFerramentas == LINHA_SERROTE;
	}

	public java.awt.Point getContatoFerramenta(Rectangle alvo) {
		java.awt.geom.Area contato = new java.awt.geom.Area(getCabecaFerramentaNoMundo());

		contato.intersect(new java.awt.geom.Area(alvo));

		if (contato.isEmpty()) {
			return null;
		}

		Rectangle limites = contato.getBounds();

		return new java.awt.Point(limites.x + limites.width / 2, limites.y + limites.height / 2);
	}

	private boolean atualizarEscalada() {
		if (naEscada && left != right && !pedidoPulo
				&& Game.sceneManager.getCurrentScene().sairDaEscadaParaPiso(this)) {
			naEscada = false;
			vy = 0;
			return false;
		}

		if (bloquearReentradaEscada) {
			if (!up && !down)
				bloquearReentradaEscada = false;
			return false;
		}
		// Conserva o estado de escalada até o pulo calcular seu impulso.
		if (pedidoPulo)
			return false;

		// Permite escalar com escadas, troncos e peças serradas no ombro.
		if (((left || right) && !naEscada) || (segurando && !estaCarregandoEscada() && !temTransporteTroncos())
				|| puxandoCarroca || alinhandoComCarroca || pegando || colocando || pegandoItem || usandoFerramenta) {

			naEscada = false;
			return false;
		}

		java.awt.Rectangle faixa = Game.sceneManager.getCurrentScene().encontrarFaixaEscada(this);
		if (faixa == null || (!naEscada && !up && !down)) {
			naEscada = false;
			return false;
		}

		java.awt.Rectangle corpo = getHitbox();
		int offsetX = corpo.x - getX();
		int offsetPes = corpo.y - getY() + corpo.height;
		double velocidadeEscalada = 1.5 / (1.0 + 0.15 * getPesoCargaEquivalente());
		int sentidoHorizontal = left == right ? 0 : (left ? -1 : 1);
		double xAntes = x;
		double xDepois = naEscada ? x + sentidoHorizontal * velocidadeEscalada
				: Game.sceneManager.getCurrentScene().getCentroEscalada(faixa) - corpo.width / 2 - offsetX;
		double centroDepois = xDepois + offsetX + corpo.width / 2.0;
		if (sentidoHorizontal != 0 && (centroDepois < faixa.x || centroDepois >= faixa.getMaxX())) {
			naEscada = false;
			return false;
		}

		naEscada = true;
		pulando = false;
		noChao = false;
		tempoAterrissagem = 0;
		vy = 0;
		movimentacao = 0;
		ajusteIdleAposTroncoX = 0;

		x = xDepois;
		if (sentidoHorizontal != 0) direcaoAtual = sentidoHorizontal < 0 ? esquerda : direita;
		double pesAntes = y + offsetPes;
		int sentido = up == down ? 0 : (up ? -1 : 1);
		double pesDepois = Math.max(faixa.y,
				Math.min(faixa.getMaxY(), pesAntes + sentido * velocidadeEscalada));
		y = pesDepois - offsetPes;
		posicionarCargaNoOmbro();

		if (pesDepois != pesAntes || xDepois != xAntes) {
			// MANTÉM A VELOCIDADE ATUAL DA ANIMAÇÃO.
			if (++tempoEscada >= 8) {
				tempoEscada = 0;
				frameEscada = (frameEscada + 1) % escaladaSprites.length;
			}

			// MESMO SOM NA SUBIDA E NA DESCIDA, COM INTERVALO MAIOR.
			if (++tempoSomEscada >= 14) {
				tempoSomEscada = 0;
				Audio.tocarSubindoEscada();
			}
		} else {
			tempoSomEscada = 0;
		}

		// NO TOPO OU NA BASE, DEVOLVE O APOIO PARA A FÍSICA NORMAL.
		if ((sentido < 0 && pesDepois <= faixa.y) || (sentido > 0 && pesDepois >= faixa.getMaxY())) {
			naEscada = false;
		}
		return true;
	}

	private void renderEscadaNoOmbro(Graphics g, boolean somenteCorpo) {
		boolean animandoPulo = pulando || (tempoAterrissagem > 0 && movimentacao == 0);

		BufferedImage corpo;

		if (animandoPulo) {
			int frame;

			if (tempoAterrissagem > 0) {
				frame = 2;
			} else if (!puloPressionado || vy >= 0) {
				frame = 0;
			} else {
				frame = 1;
			}

			corpo = puloEscadaSprites[frame];
		} else {
			corpo = movimentacao == 0 ? andarTronco[0]
					: (corridaPressionada ? corridaTroncoSprites[walkIndex] : andarTronco[walkIndex + 1]);
		}

		int largura = (int) (16 * Game.WORLD_SCALE);
		int altura = (int) (32 * Game.WORLD_SCALE);

		// MANTÉM A COMPENSAÇÃO DO SPRITE PARADO SOMENTE NO CHÃO.
		int ajusteX = !animandoPulo && movimentacao == 0
				? ajusteIdleAposTroncoX + (int) Game.WORLD_SCALE * (direcaoAtual == direita ? 1 : -1)
				: 0;

		int corpoX = getX() + ajusteX;

		// A ESCADA ACOMPANHA A POSIÇÃO DO JOGADOR DURANTE O PULO.
		if (!somenteCorpo) construcao.Escada.renderNoOmbro(g, getX(), getY(), direcaoAtual == direita);

		g.drawImage(corpo, direcaoAtual == direita ? corpoX : corpoX + largura, getY(),
				direcaoAtual == direita ? largura : -largura, altura, null);
	}

	// REFERÊNCIA À MESMA HOTBAR USADA PELO INVENTÁRIO E PELOS CENÁRIOS.
	private Hotbar hotbar;

	public void setHotbar(Hotbar hotbar) {
		this.hotbar = hotbar;
	}

	private ItemStack getItemSelecionadoNaHotbar() {
		// O SLOT DE ARMAS NÃO USA O ÍCONE NEM A POSTURA DE CARREGAR MATERIAIS.
		if (hotbar == null || hotbar.getIndice() == 0)
			return null;
		return hotbar.getItemSelecionado();
	}

	private boolean estaComEscadaSelecionada() {
		if (segurando || temTransporteTroncos() || puxandoCarroca || alinhandoComCarroca) return false;
		ItemStack item = getItemSelecionadoNaHotbar();
		return item != null && item.getTipo() == TipoItem.ESCADA;
	}

	// PARA PUXAR A CARROÇA MELHOR
	private boolean alinhandoComCarroca;
	private int destinoCarrocaX;

	// DIREÇÕES DO JOGADOR
	public volatile boolean right, left, up, down;
	public boolean estavaAndando = false;
	public double speed = 2.5;

	// SEIS FRAMES DA CORRIDA PUXANDO A CARROCA.
	private final BufferedImage[] corridaCarrocaSprites = new BufferedImage[6];

	// SEIS FRAMES DA CORRIDA CARREGANDO TRONCOS.
	private final BufferedImage[] corridaTroncoSprites = new BufferedImage[6];

	// CONTROLA A CORRIDA ENQUANTO A TECLA L ESTIVER PRESSIONADA.
	private volatile boolean corridaPressionada;

	// VELOCIDADE DA CORRIDA E TEMPO DE CADA FRAME.
	private static final double VELOCIDADE_CORRIDA = 4.0;
	private static final int CORRIDA_MAX_FRAMES = 5;

	// SEIS FRAMES DA CORRIDA; A ESQUERDA USA O MESMO SPRITE ESPELHADO.
	private final BufferedImage[] corridaSprites = new BufferedImage[6];

	public void setCorridaPressionada(boolean ativo) {
		corridaPressionada = ativo;
	}

	// DIREÇÃO NO CENARIO 2D
	public int direita = 1, esquerda = 0;
	public int direcaoAtual = direita;

	// DIREÇÃO NO MAPA TOPDOWN
	public int topIdle = 0, topUp = 1, topDown = 2, topLeft = 3, topRight = 4;
	public int direcaoAtualTop = topIdle;
	public double speedTopDown = 0.6;
	public boolean andandoTopDown = false;

	// BOTÃO DE AÇÃO
	public volatile boolean action = false;
	public boolean actionAnterior = false;
	private boolean acaoPendente;

	// BOTAO DE PEGAR ITEM
	public boolean pegandoItem = false;

	// HITBOX
	private int hitboxOffsetX = 0;
	private int hitboxOffsetY = 0;
	private int hitboxWidth;
	private int hitboxHeight;

	private boolean puxandoCarroca;

	// ANIMAÇÃO DO PLAYER NO MAPA TOPDOWN //

	// VARIAVEL DO JOGADOR NO MAPA MUNDIAL
	public BufferedImage[] mapaUp, mapaDown, mapaLeft, mapaRight, mapaIdle;

	// ANIMAÇÃO DO CORPO USANDO FERRAMENTAS OU ARMAS
	private final BufferedImage[] ataqueCorpo = new BufferedImage[4];
	private final BufferedImage[][] ataqueHorizontalSprites = new BufferedImage[3][6];
	private boolean ataqueDirecional;
	private boolean ataqueHorizontal;
	private static final int INTERVALO_VERTICAL_TICKS = 3;
	private static final int JANELA_COMBO_TICKS = 45;
	private int intervaloVertical;
	private int tempoCombo;
	private TipoItem ferramentaCombo;
	private boolean ultimoGolpeHorizontal;
	private boolean ultimoGolpeFechouPar;
	private boolean golpeFechaPar;
	private int multiplicadorGolpe = 1;
	private static final int FRAME_IMPACTO_HORIZONTAL = 3;
	private static final int LARGURA_ATAQUE_HORIZONTAL = 48;
	private static final int MARGEM_CORPO_ATAQUE_HORIZONTAL = 16;
	private static final int[] LINHAS_ATAQUE_HORIZONTAL = { 64, 160, 112 }; // Machado, picareta e marreta.
	private static final Rectangle AREA_IMPACTO_HORIZONTAL = new Rectangle(24, 15, 8, 12);

	// LINHAS: MACHADO, PICARETA, MARETA E ENXADA
	private final BufferedImage[][] ataqueFerramentas = new BufferedImage[4][4];
	private final java.awt.geom.Area[] cabecasFerramentas = new java.awt.geom.Area[4];
	private final java.awt.geom.Area[][] cabecasArco = new java.awt.geom.Area[3][4];
	private boolean golpeAcertou;
	public void confirmarImpactoFerramenta() {
		if (!golpeAcertou && ferramentaDoGolpe != null) ferramentaDoGolpe.desgastar();
		golpeAcertou = true;
		if (usandoFerramenta && ataqueDirecional && linhaFerramentas < 3
				&& estaNoFrameImpacto()) {
			ferramentaCombo = ferramentaDoGolpe.getTipo();
			ultimoGolpeHorizontal = ataqueHorizontal;
			ultimoGolpeFechouPar = golpeFechaPar;
			tempoCombo = JANELA_COMBO_TICKS;
		}
	}

	public int getMultiplicadorGolpe() {
		return multiplicadorGolpe;
	}

	public int getDanoParaDerrubarArvore() {
		return golpeFechaPar ? 3 : 1;
	}

	public boolean estaNoImpactoVertical() {
		return usandoFerramenta && linhaFerramentas < ataqueFerramentas.length
				&& !ataqueHorizontal && estaNoFrameImpacto();
	}
	public boolean estaNoFrameImpacto() {
		return ataqueIndex == (ataqueHorizontal ? FRAME_IMPACTO_HORIZONTAL : FRAME_IMPACTO);
	}
	public boolean deveTocarImpactoNoChao() {
		return linhaFerramentas >= 3 || (estaNoFrameImpacto() && ataqueFrames == 0 && !golpeAcertou);
	}

	private static final Rectangle[] RECORTES_CABECAS = { new Rectangle(35, 35, 10, 13), new Rectangle(37, 30, 6, 18),
			new Rectangle(36, 34, 8, 14), new Rectangle(31, 43, 11, 5) };
	private static final int FRAME_IMPACTO = 2;
	// Cada recorte tem 48x48; os frames não são igualmente espaçados na folha.
	private static final int[][] RECORTES_X_FERRAMENTAS = { { 0, 48, 96, 144 }, // MACHADO
			{ 0, 48, 112, 176 }, // PICARETA
			{ 0, 46, 112, 176 }, // MARRETA
			{ 0, 48, 96, 160 } // ENXADA
	};
	// Coordenadas da mão no corpo e da empunhadura em cada célula da ferramenta.
	private static final Point[] MAO_ATAQUE_VERTICAL = {
			new Point(1, 8), new Point(13, 13), new Point(15, 23), new Point(15, 23)
	};
	private static final Point[][] EMPUNHADURAS_VERTICAIS = {
			{ new Point(15, 24), new Point(32, 25), new Point(31, 39), new Point(30, 38) },
			{ new Point(16, 19), new Point(31, 25), new Point(30, 39), new Point(30, 38) },
			{ new Point(16, 19), new Point(33, 26), new Point(31, 40), new Point(31, 39) }
	};
	private static final int[] AJUSTES_X_ENXADA = { -1, 0, -3, 0 };
	private static final int[] AJUSTES_Y_ENXADA = { 2, 0, 0, 1 };

	private boolean usandoFerramenta;
	private ItemStack ferramentaDoGolpe;
	private ItemStack impactoPendente;

	public java.awt.Point getOrigemFagulha() {
		int contatoX = PEDERNEIRA_OFFSET_X + 8;
		int xLocal = direcaoAtaque == esquerda ? 16 - contatoX : contatoX;
		return new java.awt.Point(getX() + (int) (xLocal * Game.WORLD_SCALE),
				getY() + (int) ((PEDERNEIRA_OFFSET_Y + 8) * Game.WORLD_SCALE));
	}

	public int getDirecaoFagulha() {
		return direcaoAtaque == esquerda ? -1 : 1;
	}

	public ItemStack consumirImpactoFerramenta() {
		ItemStack impacto = impactoPendente;
		impactoPendente = null;
		return impacto;
	}

	public Rectangle getAreaImpactoFerramenta() {
		return getCabecaFerramentaNoMundo().getBounds();
	}

	public boolean cabecaFerramentaAtinge(Rectangle alvo) {

		return getCabecaFerramentaNoMundo().intersects(alvo);
	}

	private java.awt.Shape getCabecaFerramentaNoMundo() {
		if (linhaFerramentas == LINHA_PEDERNEIRA)
			return new java.awt.geom.Area();
		if (linhaFerramentas == LINHA_SERROTE) {
			BufferedImage imagem = animacaoSerrote[ataqueIndex];

			java.awt.geom.Area area = new java.awt.geom.Area();

			// Usa somente os pixels visíveis da ferramenta.
			for (int y = 0; y < imagem.getHeight(); y++) {
				for (int x = 0; x < imagem.getWidth(); x++) {
					if ((imagem.getRGB(x, y) >>> 24) != 0) {
						area.add(new java.awt.geom.Area(new Rectangle(x, y, 1, 1)));
					}
				}
			}

			java.awt.geom.AffineTransform transformacao = new java.awt.geom.AffineTransform();

			transformacao.translate(getX(), getY());
			transformacao.scale(Game.WORLD_SCALE, Game.WORLD_SCALE);

			if (direcaoAtaque == esquerda) {
				transformacao.translate(16, 0);
				transformacao.scale(-1, 1);
			}

			transformacao.translate(SERROTE_OFFSET_X, SERROTE_OFFSET_Y);

			return transformacao.createTransformedShape(area);
		}
		java.awt.geom.AffineTransform transformacao = new java.awt.geom.AffineTransform();
		transformacao.translate(getX(), getY());
		transformacao.scale(Game.WORLD_SCALE, Game.WORLD_SCALE);
		if (direcaoAtaque == esquerda) {
			transformacao.translate(16, 0);
			transformacao.scale(-1, 1);
		}
		if (ataqueHorizontal) {
			return usandoFerramenta && estaNoFrameImpacto()
					? transformacao.createTransformedShape(AREA_IMPACTO_HORIZONTAL) : new java.awt.geom.Area();
		}
		int frame = linhaFerramentas < 3 ? Math.min(ataqueIndex, 3) : FRAME_IMPACTO;
		transformacao.concatenate(transformacaoFerramentaVertical(frame));
		return transformacao.createTransformedShape(linhaFerramentas < 3
				? cabecasArco[linhaFerramentas][frame] : cabecasFerramentas[linhaFerramentas]);
	}

	private java.awt.geom.AffineTransform transformacaoFerramentaVertical(int frame) {
		if (linhaFerramentas >= EMPUNHADURAS_VERTICAIS.length) {
			return java.awt.geom.AffineTransform.getTranslateInstance(
					-16 + AJUSTES_X_ENXADA[frame], -16 + AJUSTES_Y_ENXADA[frame]);
		}
		Point mao = MAO_ATAQUE_VERTICAL[frame];
		Point cabo = EMPUNHADURAS_VERTICAIS[linhaFerramentas][frame];
		var transformacao = java.awt.geom.AffineTransform.getTranslateInstance(mao.x, mao.y);
		transformacao.translate(-cabo.x, -cabo.y);
		return transformacao;
	}

	private volatile boolean usoFerramentaContinuo;
	private int ataqueIndex;
	private int ataqueFrames;
	private int linhaFerramentas;
	private int direcaoAtaque;

	private static final int TICKS_POR_FRAME_ATAQUE = 3;

	// CONTROLE DE ANIMAÇÃO IDLE TOPDOWN
	public int idleMapaIndex = 0;
	public int idleMapaFrames = 0;
	public int idleMapaMaxFrames = 15; // VELOCIDADE DOS FRAMESm

	// CONTROLE DE ANIMAÇAÕ DO PLAYER CENARIO 2D
	public int movimentacao = 0;
	public int frames = 0, maxFrames = 6, index = 0, maxIndex = 3;
	public int walkFrames = 0, walkMaxFrames = 6;
	public int idleIndex = 0, walkIndex = 0;
	public int idleFrames = 0, idleMaxFrames = 13;

	// CONTROLE DE ANIAMÇAÕ CAMINHADA
	public int mapaIndex = 0;
	public int mapaFrames = 0;
	public int mapaMaxFrames = 6;

	// VETORES DO JOGADOR NO CENARIO 2D
	public BufferedImage[] playerRight;
	public BufferedImage[] playerLeft;
	public BufferedImage[] idleRight, idleLeft;
	public BufferedImage[] idleCarregandoRight, idleCarregandoLeft;
	public BufferedImage[] carregandoRight;
	public BufferedImage[] carregandoLeft;
	public BufferedImage[] pegarRight;
	public BufferedImage[] pegarLeft;
	public BufferedImage[] pegarItemRight;
	public BufferedImage[] pegarItemLeft;

	// CONTROLE DE ANIMAÇÕES DO JOGADOR PEGANDO COISAS
	public int pegarIndex = 0;
	public int pegarFrames = 0;
	public int pegarMaxFrames = 6;
	public boolean pegando = false;
	public boolean segurando = false;
	public boolean colocando = false;
	public double progressoColocar = 1.0;

	// POSIÇÃO DO OBJETO NO INÍCO DA ANIMAÇÃO
	public int objetoPegarX;
	public int objetoPegarY;

	// POSIÇÃO FINAL DO OBJETO NO CHAO
	public int objetoColocarFinalX;
	public int objetoColocarFinalY;
	private int objetoColocarInicioX, objetoColocarInicioY;
	private static final int OFFSET_Y_OBJETO_NA_MAO = 8;

	// CONTROLE DE ANIMAÇÃO DO JOGADOR CARREGANDO COISAS
	public int idleCarregandoIndex = 0;
	public int idleCarregandoFrames = 0;
	public int idleCarregandoMaxFrames = 13;
	public int carregandoIndex = 0;
	public int carregandoFrames = 0;
	public int carregandoMaxFrames = 6;

	// CONTROLE DE ANIMAÇÃO DO JOGODOR PEGANDO ITEMS COLETAVEIS PARA O INVENTARIO
	public int pegarItemIndex = 0;
	public int pegarItemFrames = 0;
	public int pegarItemMaxFrames = 6;

	// GUARDANDO OBJETO PEGO NO PLAYER
	public Object objetoSegurando;

	// DISTINGUE OS APOIOS ATRAVESSÁVEIS DO CHÃO SÓLIDO.
	private boolean apoioAtravessavel;
	private boolean descendoDoApoio;
	private double alturaApoioIgnorado;

	// TRANSPORTE EXCLUSIVO DE TRONCOS: A LISTA GUARDA A PILHA DE BAIXO PARA CIMA.
	private final java.util.List<objetos.Objeto> troncos = new java.util.ArrayList<>();
	private objetos.Objeto troncoEmMovimento;
	private static final int ALTURA_MAXIMA_CARGA_PX = 48;
	private int tempoTronco, frameAndarTronco, tempoAndarTronco;
	private int ajusteIdleAposTroncoX;
	private final BufferedImage[] andarTronco = new BufferedImage[7];
	private final BufferedImage[] pegarMaisTronco = new BufferedImage[2];

	// LINHAR COM A CARROÇA
	public void iniciarAlinhamentoCarroca(int destinoX) {
		destinoCarrocaX = destinoX;
		alinhandoComCarroca = true;
	}

	public boolean estaAlinhandoComCarroca() {
		return alinhandoComCarroca;
	}

	private void atualizarAlinhamentoCarroca() {
		double distancia = destinoCarrocaX - x;

		if (Math.abs(distancia) < 0.01) {
			x = destinoCarrocaX;
			alinhandoComCarroca = false;
			return;
		}

		// GUARDA AS TECLAS PARA USAR A ANIMACAO DE CAMINHADA.
		boolean direitaAnterior = right;
		boolean esquerdaAnterior = left;
		double inicioX = x;

		right = distancia > 0;
		left = distancia < 0;

		andandoCarregando();

		right = direitaAnterior;
		left = esquerdaAnterior;

		// LIMITA O PASSO PARA NAO PASSAR DO PONTO.
		double passo = Math.min(Math.abs(distancia), Math.abs(x - inicioX));
		x = inicioX + Math.copySign(passo, distancia);

		if (Math.abs(destinoCarrocaX - x) < 0.01) {
			x = destinoCarrocaX;
			alinhandoComCarroca = false;
		}
	}

	public objetos.Objeto getCargaOmbroNoTopo() {
		return troncos.isEmpty() ? null : troncos.get(troncos.size() - 1);
	}

	public int getQuantidadeTroncos() {
		int total = 0;
		for (var carga : troncos)
			if (carga instanceof ArvoreQuadrada arvore && arvore.podeCarregar())
				total++;
		return total;
	}

	public static boolean aceitaCargaOmbro(objetos.Objeto objeto) {
		return (objeto instanceof objetos.PecaMadeira peca && objetos.PecaMadeira.aceita(peca.getTipo()))
				|| (objeto instanceof ArvoreQuadrada arvore && (arvore.podeCarregar() || arvore.estaInteiraCaida()));
	}

	public int getAlturaCargaOmbro() {
		int altura = 0;
		for (var carga : troncos)
			altura += carga instanceof ArvoreQuadrada arvore && arvore.estaInteiraCaida()
					? (int) (64 * Game.WORLD_SCALE) : carga.getHeight();
		return altura;
	}

	public double getPesoCargaEquivalente() {
		if (estaCarregandoEscada())
			return 1.0;
		if (segurando && !temTransporteTroncos() && objetoSegurando instanceof Entity objeto)
			return objeto.getHeight() / (16.0 * Game.WORLD_SCALE);
		return getAlturaCargaOmbro() / (16.0 * Game.WORLD_SCALE);
	}

	private void posicionarCargaNoOmbro() {
		for (int i = 0; i < troncos.size(); i++) {
			objetos.Objeto carga = troncos.get(i);
			carga.setX(troncoOmbroX(carga));
			carga.setY(troncoOmbroY(i, alturaApoioNoOmbro(carga)));
			carga.vy = 0;
		}
	}

	public boolean cabeCargaOmbro(objetos.Objeto carga) {
		if (!aceitaCargaOmbro(carga) || carga.estaDestruido() || carga.estaQuebrando()) return false;
		if (carga instanceof ArvoreQuadrada arvore && arvore.estaInteiraCaida()) return troncos.isEmpty();
		return getAlturaCargaOmbro() + carga.getHeight() <= (int) (ALTURA_MAXIMA_CARGA_PX * Game.WORLD_SCALE);
	}

	public boolean ombroComCapacidadeMaxima() {
		return getAlturaCargaOmbro() >= (int) (ALTURA_MAXIMA_CARGA_PX * Game.WORLD_SCALE);
	}

	public boolean transportaObjeto(Object obj) {
		return obj == objetoSegurando || troncos.contains(obj) || obj == troncoEmMovimento;
	}

	public java.util.List<objetos.Objeto> getObjetosTransportados() {
		var objetos = new java.util.LinkedHashSet<objetos.Objeto>(troncos);
		if (objetoSegurando instanceof objetos.Objeto objeto)
			objetos.add(objeto);
		if (escadaNoOmbro != null)
			objetos.add(escadaNoOmbro);
		if (troncoEmMovimento != null)
			objetos.add(troncoEmMovimento);
		return java.util.List.copyOf(objetos);
	}

	public void atualizarCargaAposTransicao() {
		if (!troncos.isEmpty())
			posicionarCargaNoOmbro();
		else if (segurando && escadaNoOmbro == null)
			atualizarPosicaoObjeto();
	}

	public boolean temTransporteTroncos() {
		return !troncos.isEmpty() || troncoEmMovimento != null;
	}
	public Rectangle getAreaInteracaoTroncos() {
		return new Rectangle(getX() + Math.min(0, ajusteIdleAposTroncoX) - 1, getY() - 1,
				(int) (16 * Game.WORLD_SCALE) + Math.abs(ajusteIdleAposTroncoX) + 2,
				(int) (32 * Game.WORLD_SCALE) + 2);
	}

	// USA A MESMA POSICAO PARA VALIDAR O ESPACO LIVRE E PARA TERMINAR A ANIMACAO.
	public Rectangle getDestinoTronco() {
		if (troncos.isEmpty()) {
			return new Rectangle();
		}

		objetos.Objeto tronco = troncos.get(troncos.size() - 1);
		Rectangle corpo = tronco.getHitbox();
		int offsetX = corpo.x - tronco.getX();
		int destinoX = getX() + (direcaoAtual == direita ? 34 : -corpo.width - 2);
		destinoX = limitarXObjeto(tronco, destinoX - offsetX) + offsetX;
		int pes = (int) getHitbox().getMaxY();
		Rectangle destino = new Rectangle(destinoX, pes - corpo.height, corpo.width, corpo.height);
		Integer entrada = Game.sceneManager.getCurrentScene().alturaEntradaTriturador(destino, pes, tronco);
		if (entrada != null) destino.y = entrada - corpo.height + 1;
		return destino;
	}

	public boolean iniciarPegarTronco(objetos.arvores.ArvoreQuadrada tronco) {
		return iniciarPegarCargaOmbro(tronco);
	}

	public boolean iniciarPegarCargaOmbro(objetos.Objeto tronco) {
		if (!cabeCargaOmbro(tronco) || transportaObjeto(tronco) || troncoEmMovimento != null || pegando || colocando
				|| pegandoItem || usandoFerramenta || (segurando && troncos.isEmpty()))
			return false;
		troncoEmMovimento = tronco;
		objetoPegarX = tronco.getX();
		objetoPegarY = tronco.getY();
		tempoTronco = 0;
		pegando = true;
		Audio.tocarPegarBloco();
		return true;
	}

	public ArvoreQuadrada guardarTroncoNaCarroca(Carroca carroca) {
		if (troncos.isEmpty() || !(troncos.get(troncos.size() - 1) instanceof ArvoreQuadrada))
			return null;
		return (ArvoreQuadrada) guardarCargaNaCarroca(carroca);
	}

	public objetos.Objeto guardarCargaNaCarroca(Carroca carroca) {

		if (troncos.isEmpty() || troncoEmMovimento != null || pegando || colocando || pegandoItem
				|| estaUsandoFerramenta()) {
			return null;
		}

		int ultimo = troncos.size() - 1;
		objetos.Objeto tronco = troncos.get(ultimo);

		// SO RETIRA DO MOBMRO SE A CARRCA ACEITAR
		if (!carroca.guardarCarga(tronco)) {
			return null;
		}

		troncos.remove(ultimo);
		Audio.tocarColocarObjeto();

		// SO CONITNUA SEGURAND SE AINDA EXISTIREM TRONCOS
		segurando = !troncos.isEmpty();

		objetoSegurando = troncos.isEmpty() ? null : troncos.get(troncos.size() - 1);
		alinharIdleAposDepositoTronco();

		return tronco;
	}

	public objetos.Pedra guardarPedraNaCarroca(Carroca carroca) {
		if (!segurando || !(objetoSegurando instanceof objetos.Pedra pedra) || pegando || colocando
				|| pegandoItem || estaUsandoFerramenta() || !carroca.guardarCarga(pedra))
			return null;
		segurando = false;
		objetoSegurando = null;
		alinharIdleAposDepositoTronco();
		Audio.tocarColocarObjeto();
		return pedra;
	}

	public boolean iniciarPegarObjetoSolto(objetos.Objeto objeto) {
		if (segurando || temTransporteTroncos() || pegando || colocando || pegandoItem || usandoFerramenta
				|| estaCarregandoEscada() || objeto.estaQuebrando() || objeto.estaDestruido())
			return false;
		objeto.pararTremor();
		objetoSegurando = objeto;
		pegando = true;
		iniciarAnimacaoPegar();
		return true;
	}

	public ArvoreQuadrada guardarTroncoNaLongarina(construcao.Longarina longarina) {
		if (troncos.isEmpty() || !(troncos.get(troncos.size() - 1) instanceof ArvoreQuadrada))
			return null;
		return (ArvoreQuadrada) guardarCargaNaLongarina(longarina);
	}

	public objetos.Objeto guardarCargaNaLongarina(construcao.Longarina longarina) {
		if (troncos.isEmpty() || troncoEmMovimento != null || pegando || colocando || pegandoItem
				|| estaUsandoFerramenta())
			return null;
		int ultimo = troncos.size() - 1;
		objetos.Objeto tronco = troncos.get(ultimo);
		if (!longarina.guardarCarga(tronco))
			return null;
		troncos.remove(ultimo);
		segurando = !troncos.isEmpty();
		objetoSegurando = troncos.isEmpty() ? null : troncos.get(troncos.size() - 1);
		alinharIdleAposDepositoTronco();
		Audio.tocarColocarObjeto();
		return tronco;
	}

	private void alinharIdleAposDepositoTronco() {
		if (!troncos.isEmpty())
			return;
		// O idle sem carga tem o corpo um pixel do sprite à frente do idle com troncos.
		ajusteIdleAposTroncoX = (int) Game.WORLD_SCALE * (direcaoAtual == direita ? -1 : 1);
		idleIndex = idleFrames = 0;
	}

	public void iniciarColocarTronco() {
		if (troncos.isEmpty() || pegando || colocando)
			return;
		// RETIRA SOMENTE O TRONCO DO TOPO; OS OUTROS CONTINUAM APOIADOS NO OMBRO.
		Rectangle destino = getDestinoTronco();
		troncoEmMovimento = troncos.remove(troncos.size() - 1);
		objetoColocarInicioX = troncoEmMovimento.getX();
		objetoColocarInicioY = troncoEmMovimento.getY();
		Rectangle corpo = troncoEmMovimento.getHitbox();
		objetoColocarFinalX = destino.x - (corpo.x - troncoEmMovimento.getX());
		objetoColocarFinalY = destino.y - (corpo.y - troncoEmMovimento.getY());
		tempoTronco = 0;
		colocando = true;
	}

	private int troncoOmbroX(Entity tronco) {
		// CENTRALIZA O TRONCO NO OMBRO DO SPRITE E ESPELHA O APOIO PARA A ESQUERDA.
		if (tronco instanceof ArvoreQuadrada arvore && arvore.estaInteiraCaida()) {
			Rectangle corpo = arvore.getHitbox();
			return getX() + (direcaoAtual == direita ? 24 : 8) - ((int) corpo.getCenterX() - arvore.getX());
		}
		return getX() + (direcaoAtual == direita ? 24 : 8) - tronco.getWidth() / 2;
	}

	private int alturaApoioNoOmbro(Entity carga) {
		return carga instanceof ArvoreQuadrada arvore && arvore.estaInteiraCaida()
				? (int) carga.getHitbox().getMaxY() - carga.getY() : carga.getHeight();
	}

	private int troncoOmbroY(int nivel, int alturaPeca) {
		int balanço = movimentacao == 1 && (frameAndarTronco == 1 || frameAndarTronco == 4) ? 2 : 0;
		int alturaAbaixo = 0;
		for (int i = 0; i < nivel; i++)
			alturaAbaixo += troncos.get(i).getHeight();
		return getY() + (int) (16 * Game.WORLD_SCALE) + balanço - alturaAbaixo - alturaPeca;
	}

	private void atualizarTransporteTroncos() {

		if (pegando || colocando) {
			tempoTronco++;
			int duracao = pegando && troncos.isEmpty() ? 24 : 12;
			double progresso = Math.min(1.0, tempoTronco / (double) duracao);
			if (pegando)
				moverObjetoEmArco(troncoEmMovimento, objetoPegarX, objetoPegarY, troncoOmbroX(troncoEmMovimento),
						troncoOmbroY(troncos.size(), alturaApoioNoOmbro(troncoEmMovimento)), progresso, 8);
			else {
				Rectangle contato = new Rectangle(troncoEmMovimento.getHitbox());
				moverObjetoEmArco(troncoEmMovimento, objetoColocarInicioX, objetoColocarInicioY, objetoColocarFinalX,
						objetoColocarFinalY, progresso, 0);
				Scene cena = Game.sceneManager == null ? null : Game.sceneManager.getCurrentScene();
				construcao.Longarina longarina = cena == null || !objetos.PilhaMadeira.aceita(troncoEmMovimento) ? null
						: cena.encontrarLongarinaTocada(contato.union(troncoEmMovimento.getHitbox()));
				if (longarina != null) {
					if (!cena.guardarCargaEmColocacao(longarina, troncoEmMovimento)) {
						troncos.add(troncoEmMovimento);
						cancelarAcao();
					}
					troncoEmMovimento = null;
					colocando = false;
					alinharIdleAposDepositoTronco();
				}
			}

			if (tempoTronco >= duracao) {
				if (pegando) {
					troncos.add(troncoEmMovimento);
					mostrarColetaDeObjeto(troncoEmMovimento);
				} else if (colocando && troncoEmMovimento != null) {
					Audio.tocarColocarObjeto();
				}

				troncoEmMovimento = null;
				pegando = false;
				colocando = false;
			}

		} else {

			// USA A VELOCIDADE DE CORRIDA ENQUANTO L ESTIVER PRESSIONADO.
			double velocidadeBase = velocidadeDeMovimento();

			// MANTÉM A REDUCAO DE VELOCIDADE CONFORME A QUANTIDADE DE TRONCOS.
			double cargaEquivalente = getAlturaCargaOmbro() / (16.0 * Game.WORLD_SCALE);
			double velocidade = velocidadeBase / (1.0 + 0.25 * cargaEquivalente);

			if (right && !left) {
				x += velocidade;
				direcaoAtual = direita;
				movimentacao = 1;
			}
			if (left && !right) {
				x -= velocidade;
				direcaoAtual = esquerda;
				movimentacao = 1;
			}
			if (movimentacao == 1) {
				// FRAME 0 E SOMENTE IDLE. A CAMINHADA COMECA EM 1 E REPETE DE 1 A 6.
				if (frameAndarTronco == 0)
					frameAndarTronco = 1;
				// ACELERA OS PASSOS NA CORRIDA E MANTÉM O PESO DOS TRONCOS NA ANIMACAO.
				int duracaoFrame = (corridaPressionada ? CORRIDA_MAX_FRAMES : 7) + (int) Math.ceil(cargaEquivalente);

				if (++tempoAndarTronco >= duracaoFrame) {
					tempoAndarTronco = 0;
					frameAndarTronco = frameAndarTronco == 6 ? 1 : frameAndarTronco + 1;
				}
			} else {
				tempoAndarTronco = 0;
				frameAndarTronco = 0;
			}
		}

		posicionarCargaNoOmbro();

		segurando = !troncos.isEmpty();
		objetoSegurando = troncoEmMovimento != null ? troncoEmMovimento
				: troncos.isEmpty() ? null : troncos.get(troncos.size() - 1);
	}

	public void renderTroncosNaPosicaoAtual(Graphics g) {
		// DESENHA ATRAS DO CORPO PARA O TRONCO APOIAR NO OMBRO SEM COBRIR O ROSTO.
		for (var tronco : troncos)
			tronco.render(g);
		if (troncoEmMovimento != null)
			troncoEmMovimento.render(g);
	}

	private void renderCarregandoTroncos(Graphics g) {

		// ESCOLHE A CORRIDA OU A CAMINHADA CARREGANDO TRONCOS.
		BufferedImage frame;

		if (corridaPressionada && movimentacao == 1 && !pegando && !colocando) {
			// CONVERTE OS PASSOS DE 1 A 6 PARA OS INDICES DE 0 A 5.
			int indiceCorrida = Math.max(0, Math.min(5, frameAndarTronco - 1));
			frame = corridaTroncoSprites[indiceCorrida];
		} else {
			// USA O FRAME PARADO OU A CAMINHADA NORMAL.
			frame = andarTronco[movimentacao == 1 ? frameAndarTronco : 0];
		}

		if (pegando && troncos.isEmpty()) {
			frame = pegarRight[Math.min(3, tempoTronco / 6)];
		} else if (pegando || colocando) {
			int indice = Math.min(1, tempoTronco / 6);
			frame = pegarMaisTronco[colocando ? 1 - indice : indice];
		}
		int largura = (int) (16 * Game.WORLD_SCALE), altura = (int) (32 * Game.WORLD_SCALE);
		g.drawImage(frame, direcaoAtual == direita ? getX() : getX() + largura, getY(),
				direcaoAtual == direita ? largura : -largura, altura, null);
	}

	// PULO VARIAVEL: VALORES EM PIXELS/TICK (60 TICKS POR SEGUNDO).
	private final BufferedImage[] puloSprites = new BufferedImage[3];
	private final BufferedImage[] deslizeParedeSprites = new BufferedImage[4];
	private static final int TICKS_POR_QUADRO_DESLIZE_PAREDE = 4;
	private static final int[] ANCORA_MAO_DESLIZE = {26, 25, 26, 25};
	private static final int APROXIMACAO_VISUAL_DA_PAREDE = (int) (2 * Game.WORLD_SCALE);
	private int ladoDeslizeParede;
	private int faceDeslizeParede;
	private int quadroDeslizeParede;
	private int ticksDeslizeParede;
	private final BufferedImage[] flutuacaoSprites = new BufferedImage[4];
	private final BufferedImage[] flutuacaoSubmersaSprites = new BufferedImage[6];
	private final BufferedImage[] nadoLateralSprites = new BufferedImage[4];
	private final BufferedImage[] puloComItemSprites = new BufferedImage[3];
	private volatile boolean puloPressionado;
	private volatile boolean pedidoPulo;
	private boolean noChao, pulando;
	public boolean estaApoiadoNoChao() { return noChao && !pulando && !naEscada; }
	private enum Postura { EM_PE, DEITANDO, DEITADO, LEVANTANDO }
	private volatile Postura postura = Postura.EM_PE;
	private final BufferedImage[] deitarSprites = new BufferedImage[5];
	private final BufferedImage[] viradaPortaSprites = new BufferedImage[3];
	private volatile int quadroViradaPorta = -1;
	private volatile boolean entradaAjoelhada;
	private final BufferedImage[] rastejarSprites = new BufferedImage[7];
	private static final int TICKS_POR_FRAME_POSTURA = 5;
	private static final int ALTURA_DEITADO = (int) (16 * Game.WORLD_SCALE);
	private static final int ALTURA_TRANSICAO_DEITAR = (int) (26 * Game.WORLD_SCALE);
	private static final int LARGURA_DEITADO = (int) (32 * Game.WORLD_SCALE);
	private static final int BORDA_TRANSPARENTE_DIREITA_DEITADO = (int) Game.WORLD_SCALE;
	private static final double VELOCIDADE_RASTEJO = 0.85;
	private static final double VELOCIDADE_RASTEJO_RAPIDO = 1.4;
	private static final double VELOCIDADE_RECUO_AO_DEITAR = 1.5;
	private static final int JANELA_DOIS_TOQUES_BAIXO = engine.GameLoop.FREQUENCIA * 3 / 10;
	private final java.util.concurrent.atomic.AtomicInteger toquesBaixo = new java.util.concurrent.atomic.AtomicInteger();
	private int tempoSegundoToqueBaixo;
	private double destinoAoDeitar;
	private int framePostura, ticksPostura, frameRastejo, ticksRastejo;

	public boolean estaEmPosturaBaixa() {
		return postura != Postura.EM_PE;
	}

	public boolean estaRastejando() {
		return postura == Postura.DEITADO && movimentacao == 1;
	}

	public void registrarToqueBaixo() {
		if (postura == Postura.EM_PE)
			toquesBaixo.updateAndGet(toques -> Math.min(2, toques + 1));
	}

	private boolean podeDeitar() {
		return noChao && !pulando && !pedidoPulo && !naEscada && !segurando && !temTransporteTroncos()
				&& !estaCarregandoEscada() && !puxandoCarroca && !alinhandoComCarroca && !usandoFerramenta
				&& !pegando && !colocando && !pegandoItem
				&& Game.sceneManager.getCurrentScene().encontrarFaixaEscada(this) == null;
	}

	private boolean temEspacoParaPostura(Rectangle corpo) {
		var cena = Game.sceneManager.getCurrentScene();
		if (cena.ambienteFechado()
				&& (corpo.x < cena.getParedeEsquerdaVeiculos() || corpo.getMaxX() > cena.getParedeDireitaVeiculos()))
			return false;
		for (var plataforma : cena.getPlataformasConstrucao()) {
			int altura = plataforma.alturaEm((int) corpo.getCenterX());
			if (corpo.intersects(plataforma.getX(), altura, plataforma.getWidth(), plataforma.getHeight()))
				return false;
		}
		return true;
	}

	private boolean tentarLevantar() {
		Rectangle deitado = getHitbox();
		Rectangle emPe = getCorpoEmPe();
		for (var piso : Game.sceneManager.getCurrentScene().getPlataformasConstrucao()) {
			if (!(piso instanceof plataformas.PlataformaInclinada)) continue;
			int centro = (int) deitado.getCenterX();
			int novoCentro = (int) emPe.getCenterX();
			int fim = piso.getX() + piso.getWidth();
			if (centro < piso.getX() || centro >= fim || novoCentro < piso.getX() || novoCentro >= fim) continue;
			if (Math.abs(deitado.getMaxY() - piso.alturaEm(centro)) > 1) continue;
			emPe.translate(0, piso.alturaEm(novoCentro) - (int) emPe.getMaxY());
			break;
		}
		if (!temEspacoParaPostura(emPe)) return false;
		setY(emPe.y);
		postura = Postura.LEVANTANDO;
		framePostura = 1;
		ticksPostura = 0;
		return true;
	}

	private void iniciarDeitar() {
		Rectangle deitado = getHitboxDeitado();
		Rectangle emPe = getCorpoEmPe();
		int recuo = direcaoAtual == direita ? -1 : 1;
		for (int distancia = 0; distancia <= LARGURA_DEITADO / 2; distancia++) {
			if (temEspacoParaPostura(deitado)) {
				destinoAoDeitar = distancia == 0 ? x : getX() + distancia * recuo;
				postura = Postura.DEITANDO;
				framePostura = 1;
				ticksPostura = frameRastejo = ticksRastejo = 0;
				ajusteIdleAposTroncoX = 0;
				tempoAterrissagem = 0;
				return;
			}
			deitado.translate(recuo, 0);
			emPe.translate(recuo, 0);
			if (!temEspacoParaPostura(emPe)) return;
		}
	}

	private boolean atualizarPostura() {
		int toques = toquesBaixo.getAndSet(0);
		if (tempoSegundoToqueBaixo > 0) tempoSegundoToqueBaixo--;
		if (postura == Postura.EM_PE && toques > 0 && podeDeitar()) {
			if (toques == 2 || tempoSegundoToqueBaixo > 0) {
				tempoSegundoToqueBaixo = 0;
				iniciarDeitar();
			} else {
				tempoSegundoToqueBaixo = JANELA_DOIS_TOQUES_BAIXO;
			}
		} else if (postura != Postura.EM_PE || toques > 0) {
			tempoSegundoToqueBaixo = 0;
		}
		if (!estaEmPosturaBaixa()) return false;

		pedidoPulo = false;
		movimentacao = 0;
		if (postura == Postura.DEITANDO) {
			if (x != destinoAoDeitar) {
				double restante = destinoAoDeitar - x;
				double proximoX = x + Math.copySign(Math.min(Math.abs(restante), VELOCIDADE_RECUO_AO_DEITAR), restante);
				Rectangle apoio = getCorpoEmPe();
				apoio.translate((int) proximoX - getX(), 0);
				if (temEspacoParaPostura(apoio)) x = proximoX;
				else postura = Postura.EM_PE;
				return true;
			}
			if (framePostura == 1 && !temEspacoParaPostura(getHitboxDeitado())) {
				postura = Postura.EM_PE;
				return true;
			}
			if (++ticksPostura >= TICKS_POR_FRAME_POSTURA) {
				ticksPostura = 0;
				if (framePostura == deitarSprites.length - 1) postura = Postura.DEITADO;
				else framePostura++;
			}
		} else if (postura == Postura.LEVANTANDO) {
			if (++ticksPostura >= TICKS_POR_FRAME_POSTURA) {
				ticksPostura = 0;
				if (framePostura == 0) postura = Postura.EM_PE;
				else framePostura--;
			}
		} else if (up && noChao && tentarLevantar()) {
			return true;
		} else if (postura == Postura.DEITADO && left != right) {
			int sentido = right ? 1 : -1;
			direcaoAtual = right ? direita : esquerda;
			double velocidade = corridaPressionada ? VELOCIDADE_RASTEJO_RAPIDO : VELOCIDADE_RASTEJO;
			x += sentido * velocidade;
			movimentacao = 1;
			if (++ticksRastejo >= TICKS_POR_FRAME_POSTURA) {
				ticksRastejo = 0;
				frameRastejo = (frameRastejo + 1) % rastejarSprites.length;
			}
		}
		return true;
	}

	private Rectangle getCorpoEmPe() {
		if (Game.sceneManager.getCurrentScene() instanceof world.Subsolo)
			return new Rectangle(getX(), getY(), (int) (16 * Game.WORLD_SCALE), hitboxOffsetY + hitboxHeight);
		return new Rectangle(getX() + hitboxOffsetX, getY(), hitboxWidth, hitboxOffsetY + hitboxHeight);
	}

	private Rectangle getHitboxDeitado() {
		int x = getX() - (int) (8 * Game.WORLD_SCALE);
		if (direcaoAtual == direita) x -= BORDA_TRANSPARENTE_DIREITA_DEITADO;
		return new Rectangle(x,
				getY() + hitboxOffsetY + hitboxHeight - ALTURA_DEITADO,
				LARGURA_DEITADO, ALTURA_DEITADO);
	}

	public int getOffsetTopoColisaoSolida() {
		if (postura == Postura.DEITADO) return hitboxOffsetY + hitboxHeight - ALTURA_DEITADO;
		if (postura == Postura.DEITANDO)
			return hitboxOffsetY + hitboxHeight - ALTURA_TRANSICAO_DEITAR;
		return 0;
	}

	public Rectangle getCorpoParaParede() {
		if (postura == Postura.DEITADO) return getHitboxDeitado();
		int topo = getOffsetTopoColisaoSolida();
		return new Rectangle(getX(), getY() + topo, (int) (16 * Game.WORLD_SCALE), hitboxOffsetY + hitboxHeight - topo);
	}
	private int tempoPulo, tempoAterrissagem;
	private static final double IMPULSO_PULO = 3.5;
	private double fatorPesoPulo = 1.0;
	private static final double CORTE_PULO = 2.0;
	private static final int TEMPO_SUSTENTACAO = 18;
	private final java.util.concurrent.atomic.AtomicBoolean pedidoDescidaApoio =
			new java.util.concurrent.atomic.AtomicBoolean();

	public void solicitarDescidaApoio() {
		pedidoDescidaApoio.set(true);
	}

	public void cancelarDescidaApoio() {
		pedidoDescidaApoio.set(false);
	}

	private boolean iniciarDescidaApoio() {
		if (!noChao || !apoioAtravessavel || pegando || colocando || pegandoItem || usandoFerramenta
				|| puxandoCarroca || alinhandoComCarroca) return false;

		alturaApoioIgnorado = y + getHitbox().getMaxY() - getY();
		descendoDoApoio = true;
		apoioAtravessavel = false;
		noChao = false;
		pulando = true;
		tempoPulo = 0;
		tempoAterrissagem = 0;
		y += 2;
		vy = 1;
		return true;
	}

	public void setPuloPressionado(boolean ativo) {
		if (ativo && !puloPressionado)
			pedidoPulo = true;
		puloPressionado = ativo;
		if (!ativo)
			pedidoPulo = false;
	}

	public boolean consumirPedidoPulo() {
		if (!pedidoPulo) return false;
		pedidoPulo = false;
		return true;
	}

	private void atualizarPulo() {
		if (tempoAterrissagem > 0)
			tempoAterrissagem--;
		if (consumirPedidoPulo()) {
			// Pulo salta da escada; baixo + pulo solta sem impulso para cima.
			if (naEscada) {
				naEscada = false;
				bloquearReentradaEscada = true;
				noChao = false;
				apoioAtravessavel = false;
				tempoPulo = 0;
				tempoAterrissagem = 0;
				pulando = true;
				if (down) {
					Rectangle corpo = getHitbox();
					alturaApoioIgnorado = y + corpo.y - getY() + corpo.height;
					descendoDoApoio = true;
					tempoPulo = TEMPO_SUSTENTACAO;
					vy = 1;
				} else {
					descendoDoApoio = false;
					fatorPesoPulo = 1.0 / (1.0 + 0.20 * getPesoCargaEquivalente());
					vy = -IMPULSO_PULO * fatorPesoPulo;
					Audio.tocarJump();
				}
				return;
			}

			// BAIXO + PULO ATRAVESSA SOMENTE OS APOIOS ELEVADOS.
			if (down && noChao) {
				iniciarDescidaApoio();
				return;
			}

			if (noChao && !pegando && !colocando && !pegandoItem && !usandoFerramenta && !puxandoCarroca
					&& !alinhandoComCarroca) {

				fatorPesoPulo = 1.0 / (1.0 + 0.20 * getPesoCargaEquivalente());
				vy = -IMPULSO_PULO * fatorPesoPulo;
				Audio.tocarJump();

				pulando = true;
				noChao = false;
				tempoPulo = 0;
				tempoAterrissagem = 0;
			}
		}
	}

	// ATIVA A ANIMAÇÃO DE QUEDA AO SAIR ANDANDO DE UM APOIO.
	public void atualizarQuedaSemPulo() {
		if (naEscada)
			return;

		if (!noChao && vy > 0 && !pulando) {
			pulando = true;

			// INICIA DIRETAMENTE A QUEDA, SEM IMPULSO DE PULO.
			tempoPulo = TEMPO_SUSTENTACAO;
			tempoAterrissagem = 0;
			apoioAtravessavel = false;
		}
	}

	// CHAMADO PELA GRAVIDADE ANTES DO MOVIMENTO; A COLISAO CONFIRMA O APOIO.
	public void prepararFisicaPulo() {
		noChao = false;
		if (!pulando)
			return;
		if (vy < 0) {
			if (!puloPressionado) {
				vy = Math.max(vy, -CORTE_PULO);
				tempoPulo = TEMPO_SUSTENTACAO;
			} else if (tempoPulo < TEMPO_SUSTENTACAO) {
				vy -= 0.16 * fatorPesoPulo; // SEGURAR K REDUZ A DESACELERACAO DA SUBIDA.
				if (tempoPulo == 12)
					vy -= 0.8 * fatorPesoPulo; // PEQUENA SUBIDA EXTRA NO FINAL.
			}
		}
		tempoPulo++;
	}

	public void confirmarApoioPulo() {

		// ATERRISSAR ENCERRA A DESCIDA; O CHÃO É SÓLIDO POR PADRÃO.
		apoioAtravessavel = false;
		descendoDoApoio = false;

		noChao = true;

		if (pulando) {
			// TOCA UMA VEZ AO ATERRISSAR APÓS PULAR OU CAIR.
			audios.Audio.tocarColocarObjeto();

			pulando = false;
			tempoAterrissagem = 8;
		}
	}

	// CONSTRUTOR
	public Player(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);

		// ENTIDADE PLAYER NO CENARIO 2D
		playerRight = new BufferedImage[6]; // PLAYER CENARIO
		playerLeft = new BufferedImage[6]; // PLAYER CENARIO
		idleRight = new BufferedImage[6]; // PLAYR CENARIO
		idleLeft = new BufferedImage[6]; // PLAYER CENARIO
		idleCarregandoRight = new BufferedImage[6];
		idleCarregandoLeft = new BufferedImage[6];

		// ENTIDADE PLAYER PEGANDO OBJETOS OU COISAS
		pegarRight = new BufferedImage[6];
		pegarLeft = new BufferedImage[6];
		carregandoRight = new BufferedImage[6];
		carregandoLeft = new BufferedImage[6];

		// ENTIDADE PLAYER PEGANDO ITEMS NO CENARIO PARA O INVENTARIO
		pegarItemRight = new BufferedImage[3];
		pegarItemLeft = new BufferedImage[3];

		// OBJETO PLAYER NO CENARIO MAPA TOPDOWN
		mapaIdle = new BufferedImage[4];
		mapaUp = new BufferedImage[4];
		mapaDown = new BufferedImage[4];
		mapaLeft = new BufferedImage[4];
		mapaRight = new BufferedImage[4];

		// HITBOX DO PLAYER
		this.hitboxOffsetX = 5;
		this.hitboxOffsetY = 52;
		this.hitboxWidth = width - 10;
		this.hitboxHeight = 12;

		this.animation();
		for (int quadro = 0; quadro < viradaPortaSprites.length; quadro++)
			viradaPortaSprites[quadro] = Game.sprite.getSprite(304 + quadro * 16, 64, 16, 32);
		for (int i = 0; i < deitarSprites.length; i++) {
			// Os dois primeiros quadros usam células mais estreitas, com os pés na mesma linha.
			int coluna = i < 2 ? 560 + i * 16 : 592 + (i - 2) * 32;
			deitarSprites[i] = Game.sprite.getSprite(coluna, 64, i < 2 ? 16 : 32, 32);
		}
		for (int i = 0; i < rastejarSprites.length; i++) {
			rastejarSprites[i] = Game.sprite.getSprite(688 + i * 32, 64, 32, 32);
		}
		// TRES CELULAS DE 16x32: X=16,32,48; Y=64.
		for (int i = 0; i < 3; i++)
			puloSprites[i] = Game.sprite.getSprite(16 + i * 16, 64, 16, 32);
		for (int i = 0; i < 3; i++)
			puloComItemSprites[i] = Game.sprite.getSprite(1072 + i * 16, 32, 16, 32);
		for (int i = 0; i < flutuacaoSprites.length; i++) {
			flutuacaoSprites[i] = Game.sprite.getSprite(640 + i * 32, 96, 32, 48);
			nadoLateralSprites[i] = Game.sprite.getSprite(768 + i * 32, 96, 32, 48);
		}
		for (int i = 0; i < flutuacaoSubmersaSprites.length; i++) {
			flutuacaoSubmersaSprites[i] = Game.sprite.getSprite(640 + i * 32, 144, 32, 48);
		}
		for (int i = 0; i < deslizeParedeSprites.length; i++) {
			deslizeParedeSprites[i] = Game.sprite.getSprite(1120 + i * 32, 0, 32, 32);
		}
		this.animationMap();
		this.carregarAnimacoesFerramentas();
		// NOVOS SPRITES: SETE FRAMES EM X=576..672 E DOIS PARA EMPILHAR EM X=688..704.
		for (int i = 0; i < 7; i++)
			andarTronco[i] = Game.sprite.getSprite(576 + i * 16, 0, 16, 32);
		for (int i = 0; i < 2; i++)
			pegarMaisTronco[i] = Game.sprite.getSprite(688 + i * 16, 0, 16, 32);
		// PULO CARREGANDO A ESCADA: X = 1072, 1088 E 1104.
		for (int i = 0; i < puloEscadaSprites.length; i++) {
			puloEscadaSprites[i] = Game.sprite.getSprite(1072 + i * 16, 0, 16, 32);
		}

	}

	// IGNORA O APOIO ABANDONADO E OUTROS NA MESMA ALTURA.
	public boolean deveIgnorarApoio(int altura) {
		return descendoDoApoio && altura <= alturaApoioIgnorado + 2;
	}

	// CONFIRMA APOIO EM TRONCOS, CONSTRUÇÕES E CARROÇAS.
	public void confirmarApoioAtravessavel() {
		confirmarApoioPulo();
		apoioAtravessavel = true;
	}

	// REINICIA A ANIMAÇÃO AO ENTRAR EM UM CENÁRIO.
	public void iniciarIdleAoEntrar() {
		ticksSaidaDaAgua = 0;
		definirBombeamentoContinuo(false);
		bombaEmUso = null;
// NÃO CONSERVA O ESTADO DE ESCALADA AO TROCAR DE CENÁRIO.
		bloquearReentradaEscada = false;
		postura = Postura.EM_PE;
		quadroViradaPorta = -1;
		entradaAjoelhada = false;
		toquesBaixo.set(0);
		tempoSegundoToqueBaixo = 0;
		intervaloVertical = tempoCombo = 0;
		multiplicadorGolpe = 1;
		golpeFechaPar = false;
		naEscada = false;
		frameEscada = tempoEscada = 0;

		ajusteIdleAposTroncoX = 0;
		setUp(false);
		setDown(false);
		setLeft(false);
		setRight(false);
		cancelarAcao();

		setCorridaPressionada(false);

		// IDLE DO CENÁRIO 2D.
		movimentacao = 0;
		estavaAndando = false;

		idleIndex = 0;
		idleFrames = 0;
		walkIndex = 0;
		walkFrames = 0;

		// IDLE QUANDO ESTIVER SEGURANDO UM ITEM.
		idleCarregandoIndex = 0;
		idleCarregandoFrames = 0;
		carregandoIndex = 0;
		carregandoFrames = 0;

		// IDLE DO MAPA TOP DOWN.
		andandoTopDown = false;
		direcaoAtualTop = topIdle;
		idleMapaIndex = 0;
		idleMapaFrames = 0;
		mapaIndex = 0;
		mapaFrames = 0;

		// REMOVE A POSE DE PULO DA CENA ANTERIOR.
		// LIMPA A DESCIDA AO TROCAR DE CENA.
		apoioAtravessavel = false;
		descendoDoApoio = false;
		pulando = false;
		pedidoPulo = false;
		tempoAterrissagem = 0;
		atualizarDeslizeNaParede(0, 0);
		vy = 0;
		setPuloPressionado(false);
		cancelarDescidaApoio();
	}

	public void restaurarPosicaoNoMapa(double posicaoX, double posicaoY) {
		iniciarIdleAoEntrar();
		x = posicaoX;
		y = posicaoY;
	}

	// METODO QUE CARREGA AS SPRITES DO JOGADOR
	public void animation() {
// OS DOIS FRAMES NOVOS COMEÇAM DEPOIS DO ÚLTIMO FRAME DA CORRIDA.
		for (int i = 0; i < escaladaSprites.length; i++)
			escaladaSprites[i] = Game.sprite.getSprite(1008 + i * 16, 0, 16, 32);

		// ANIMAÇÃO IDLE DIREITA
		for (int i = 0; i < 6; i++) {
			idleRight[i] = Game.sprite.getSprite(0 + (i * 16), 0, 16, 32);
		}

		// ANIMAÇAÕ IDLE ESQUERDA
		for (int i = 0; i < 6; i++) {
			idleLeft[i] = Game.sprite.getSprite(80 - (i * 16), 32, 16, 32);
		}

		// ANIMCAÇÃO IDLE SEGURNADO OBJETO DIREITA
		for (int i = 0; i < 6; i++) {
			idleCarregandoRight[i] = Game.sprite.getSprite(368 + (i * 16), 0, 16, 32);
		}
		// ANIMAÇÃO IDLE SEGURNADO OBJEOT ESQUERDA
		for (int i = 0; i < 6; i++) {
			idleCarregandoLeft[i] = Game.sprite.getSprite(448 - (i * 16), 32, 16, 32);
		}

		// ANIMAÇÃO ANDA DIREITA
		for (int i = 0; i < 6; i++) {
			playerRight[i] = Game.sprite.getSprite(96 + (i * 16), 0, 16, 32);
		}

		// ANIMAÇÃO ANDA ESQUERDA
		for (int i = 0; i < 6; i++) {
			playerLeft[i] = Game.sprite.getSprite(176 - (i * 16), 32, 16, 32);
		}

		// ANIMAÇAO CARREGANDO PARA DIREITA
		for (int i = 0; i < 6; i++) {
			carregandoRight[i] = Game.sprite.getSprite(272 + (i * 16), 0, 16, 32);
		}

		// ANIMAÇÃO CARREGANDO PARA ESQUERDA
		for (int i = 0; i < 6; i++) {
			carregandoLeft[i] = Game.sprite.getSprite(352 - (i * 16), 32, 16, 32);
		}

		// ANIMAÇÃO DE PEGAR COISAS PELA DIREITA
		for (int i = 0; i < 6; i++) {
			pegarRight[i] = Game.sprite.getSprite(192 + (i * 16), 0, 16, 32);
		}

		// ANIMAÇÃO DE PEGAR COISAS PELA ESQUERDA
		for (int i = 0; i < 6; i++) {
			pegarLeft[i] = Game.sprite.getSprite(256 - (i * 16), 32, 16, 32);
		}

		// ANIMAÇAÕ DE PEGAR ITEMS PARA O INVENTARIO
		for (int i = 0; i < 3; i++) {
			pegarItemRight[i] = Game.sprite.getSprite(528 + (i * 16), 0, 16, 32);

		}

		for (int i = 0; i < 3; i++) {
			pegarItemLeft[i] = Game.sprite.getSprite(528 + (i * 16), 32, 16, 32);
		}

		// CARREGA OS SEIS FRAMES DE CORRIDA EM Y=0, COM TAMANHO 16X32.
		// POSICOES X: 720, 736, 752, 768, 784 E 800.
		for (int i = 0; i < corridaSprites.length; i++) {
			corridaSprites[i] = Game.sprite.getSprite(720 + i * 16, 0, 16, 32);
		}

		// CARREGA A CORRIDA PUXANDO A CARROCA EM Y=0, COM CELULAS DE 16X32.
		// POSICOES X: 816, 832, 848, 864, 880 E 896.
		for (int i = 0; i < corridaCarrocaSprites.length; i++) {
			corridaCarrocaSprites[i] = Game.sprite.getSprite(816 + i * 16, 0, 16, 32);
		}

		// CARREGA A CORRIDA COM TRONCOS EM Y=0, COM CELULAS DE 16X32.
		// POSICOES X: 912, 928, 944, 960, 976 E 992.
		for (int i = 0; i < corridaTroncoSprites.length; i++) {
			corridaTroncoSprites[i] = Game.sprite.getSprite(912 + i * 16, 0, 16, 32);
		}

		// ESCALADA CARREGANDO OUTRA ESCADA NO OMBRO.
		for (int i = 0; i < escaladaComEscadaSprites.length; i++) {
			escaladaComEscadaSprites[i] = Game.sprite.getSprite(1040 + i * 16, 0, 16, 32);
		}

	}

	// ANIMAÇÕES DAS FERRAMENTAS
	private void carregarAnimacoesFerramentas() {
		Spritsheet folha = new Spritsheet("/res/animação das armas/aninFerramentas.png");

		for (int linha = 0; linha < ataqueHorizontalSprites.length; linha++) {
			for (int frame = 0; frame < ataqueHorizontalSprites[linha].length; frame++) {
				ataqueHorizontalSprites[linha][frame] = Game.sprite.getSprite(
						912 + frame * LARGURA_ATAQUE_HORIZONTAL, LINHAS_ATAQUE_HORIZONTAL[linha],
						LARGURA_ATAQUE_HORIZONTAL, 32);
			}
		}

		for (int frame = 0; frame < 5; frame++) {
			corpoSerrote[frame] = Game.sprite.getSprite(480 + frame * 16, 64, 16, 32);

			animacaoSerrote[frame] = folha.getSprite(frame * 32, 208, 32, 16);
			animacaoPederneira[frame] = folha.getSprite(frame * 16, 192, 16, 16);
		}

		for (int frame = 0; frame < 4; frame++) {
			ataqueCorpo[frame] = Game.sprite.getSprite(464 + frame * 16, 0, 16, 32);

			for (int linha = 0; linha < 4; linha++) {
				ataqueFerramentas[linha][frame] = folha.getSprite(RECORTES_X_FERRAMENTAS[linha][frame], linha * 48, 48,
						48);
			}
		}
		for (int linha = 0; linha < cabecasFerramentas.length; linha++) {
			java.awt.geom.Area cabeca = new java.awt.geom.Area();
			Rectangle recorte = RECORTES_CABECAS[linha];
			BufferedImage imagem = ataqueFerramentas[linha][FRAME_IMPACTO];
			for (int y = recorte.y; y < recorte.y + recorte.height; y++) {
				for (int x = recorte.x; x < recorte.x + recorte.width; x++) {
					int pixel = imagem.getRGB(x, y);
					int vermelho = (pixel >>> 16) & 255;
					int azul = pixel & 255;
					// Ignora transparencia e os pixels marrons do cabo dentro do recorte.
					if ((pixel >>> 24) != 0 && vermelho <= azul + 15)
						cabeca.add(new java.awt.geom.Area(new Rectangle(x, y, 1, 1)));
				}
			}
			cabecasFerramentas[linha] = cabeca;
		}
		for (int linha = 0; linha < 3; linha++) {
			for (int frame = 0; frame < 4; frame++) {
				var area = new java.awt.geom.Area();
				BufferedImage imagem = ataqueFerramentas[linha][frame];
				for (int y = 0; y < imagem.getHeight(); y++)
					for (int x = 0; x < imagem.getWidth(); x++) {
						int pixel = imagem.getRGB(x, y);
						if ((pixel >>> 24) != 0 && ((pixel >>> 16) & 255) <= (pixel & 255) + 15)
							area.add(new java.awt.geom.Area(new Rectangle(x, y, 1, 1)));
					}
				cabecasArco[linha][frame] = area;
			}
		}
	}

	// METODO DE ANIMAÇÃO DO MAPA
	public void animationMap() {

		for (int i = 0; i < 4; i++) {

			mapaIdle[i] = Game.sprite.getSprite(112 + (i * 16), 64, 16, 16);
			mapaDown[i] = Game.sprite.getSprite(112 + (i * 16), 80, 16, 16);
			mapaUp[i] = Game.sprite.getSprite(112 + (i * 16), 96, 16, 16);
			mapaLeft[i] = Game.sprite.getSprite(176 + (i * 16), 80, 16, 16);
			mapaRight[i] = Game.sprite.getSprite(176 + (i * 16), 96, 16, 16);

		}

	}

	// INICIA A ANIMAÇÃO DE PEGAR
	public void iniciarAnimacaoPegar() {

		if (objetoSegurando == null) {
			return;
		}

		// A CENA JÁ DEFINE pegando = true ANTES DE INICIAR ESTA ANIMAÇÃO.
		if (usandoFerramenta || pegandoItem || colocando || segurando) {
			return;
		}

		Entity objeto = (Entity) objetoSegurando;

		// GUARDA ONDE O OBJETO ESTAVA NO CHÃO
		objetoPegarX = objeto.getX();
		objetoPegarY = objeto.getY();
		objeto.vy = 0;
		pegarIndex = 0;
		pegarFrames = 0;
		// TOCA UMA VEZ, NO INÍCIO DA ANIMAÇÃO DE PEGAR O OBJETO.
		Audio.tocarPegarBloco();

	}

	public void iniciarAnimacaoPegarItem() {
		iniciarAnimacaoPegarItem(pegarItemMaxFrames);
	}

	private int framesPorSpriteColeta = 6;

	public void iniciarAnimacaoPegarItem(int framesPorSprite) {

		// NÃO REIICNOA A ANIMAÇAÕ EUANTO ELA JÁ ESTIVER ACONTECENDO
		if (usandoFerramenta || pegandoItem || pegando || colocando || segurando) {
			return;
		}

		pegarItemIndex = 0;
		pegarItemFrames = 0;
		framesPorSpriteColeta = Math.max(1, framesPorSprite);
		pegandoItem = true;
	}

	// DISPARA A ANIAMÇÃO DE PEGAR ITEmS PARA O INVENTARIO
	public void animacaoPegarItem() {

		pegarItemFrames++;

		// CONTROLA POR QUANTO TEMP CADA SPRITE APARECE
		if (pegarItemFrames >= framesPorSpriteColeta) {
			pegarItemFrames = 0;
			pegarItemIndex++;

			// LIMITE DE ANIMAÇÃO ATÉ 3 FRAMES
			if (pegarItemIndex >= pegarItemRight.length) {
				pegarItemIndex = 0;
				pegandoItem = false;
			}

			// ADICIONAR O ITEM A HOTBAR OU NA MOCHILA

		}
	}

	// DISPARA A ANIMAÇÃO DE PEGAR ALGUM OBJETO
	public void animacaoPegar() {

		pegarFrames++;

		// ATUALIZA A APOSIÃO DO OBJETO A CADA TICK
		atualizarPosicaoObjetoPegar();

		if (pegarFrames >= pegarMaxFrames) {

			pegarFrames = 0;
			pegarIndex++;

			// LIMITA A ANIMAÇÃO ATÉ O FRAME 4
			if (pegarIndex >= 5) {
				pegarIndex = 4;
			}

			// TERMINOU A ANIMAÇÃO
			if (pegarIndex >= 4 && pegarFrames == 0) {

				pegando = false;
				segurando = true;

				atualizarPosicaoObjeto();
				if (objetoSegurando instanceof objetos.Objeto objeto) mostrarColetaDeObjeto(objeto);

			}
		}
	}

	private void mostrarColetaDeObjeto(objetos.Objeto objeto) {
		String nome = switch (objeto) {
			case ArvoreQuadrada tronco -> "TRONCO GRANDE";
			case objetos.PecaMadeira peca -> peca.getTipo().getNome();
			case objetos.Pedra pedra -> switch (pedra.getVeio()) {
				case COMUM -> "PEDRA";
				case FERRO -> "PEDRA DE FERRO";
				case COBRE -> "PEDRA DE COBRE";
				case SAL_GEMA -> "PEDRA DE SAL-GEMA";
			};
			case objetos.Balde balde -> balde.getNome();
			case objetos.Caixa caixa -> "CAIXA";
			case construcao.Escada escada -> "ESCADA";
			case null, default -> null;
		};
		if (nome == null) return;
		BufferedImage icone = switch (objeto) {
			case objetos.PecaMadeira peca -> peca.getTipo().getSprite();
			case construcao.Escada escada -> TipoItem.ESCADA.getSprite();
			case objetos.Pedra pedra when pedra.getVeio() == objetos.Pedra.Veio.COMUM -> TipoItem.PEDRA.getSprite();
			default -> objeto.getImagemDoObjeto();
		};
		Game.avisoColeta.mostrarCarga(nome, icone);
	}

	// METODO ESTA USANDO FERRAMENTA
	public boolean estaUsandoFerramenta() {
		return usandoFerramenta;
	}

	public void setUsoFerramentaContinuo(boolean ativo) {
		usoFerramentaContinuo = ativo;
		if (!ativo && linhaFerramentas == LINHA_PEDERNEIRA) {
			usandoFerramenta = false;
			ataqueIndex = 0;
			ataqueFrames = 0;
			tempoSerroteMs = 0;
			batidasPederneira = 0;
			impactoPendente = null;
		}
		// Inicia o som no próprio comando de uso, sem esperar o próximo tick.
		audios.Audio.atualizarSomPederneira(estaUsandoPederneira());
	}

	public boolean estaUsandoPederneira() {
		return usoFerramentaContinuo && usandoFerramenta && linhaFerramentas == LINHA_PEDERNEIRA;
	}

	// METODO QUE INICIA USO DAS FERRAMENTAS
	public void iniciarUsoFerramenta() {
		iniciarUsoFerramenta(false);
	}

	public boolean iniciarGolpeParaBaixo() {
		var ferramenta = hotbar == null ? null : hotbar.getItem(0);
		if (ferramenta == null) return false;
		return switch (ferramenta.getTipo()) {
			case MACHADO, ESPADA, PICARRETA, MARRETA, MACA_DE_GUERRA -> iniciarUsoFerramenta(true);
			default -> false;
		};
	}

	public boolean estaNoChao() { return noChao; }

	public void atualizarDeslizeNaParede(int lado, int face) {
		faceDeslizeParede = face;
		if (lado != ladoDeslizeParede || lado == 0) {
			ladoDeslizeParede = lado;
			quadroDeslizeParede = ticksDeslizeParede = 0;
		} else if (quadroDeslizeParede < deslizeParedeSprites.length - 1
				&& ++ticksDeslizeParede >= TICKS_POR_QUADRO_DESLIZE_PAREDE) {
			ticksDeslizeParede = 0;
			quadroDeslizeParede++;
		}
	}

	public void saltarDaParede(int direcao) {
		atualizarDeslizeNaParede(0, 0);
		noChao = apoioAtravessavel = descendoDoApoio = false;
		pulando = true;
		tempoPulo = tempoAterrissagem = 0;
		fatorPesoPulo = 1.0;
		direcaoAtual = direcao > 0 ? direita : esquerda;
		vy = -4.2;
		audios.Audio.tocarJump();
	}

	public boolean iniciarUsoFerramentaDirecional() {
		return iniciarUsoFerramenta(true);
	}

	private boolean iniciarUsoFerramenta(boolean direcional) {
		if (naEscada || estaEmPosturaBaixa())
			return false;

		// FERRAMENTAS DE GOLPE SÓ PODEM SER USADAS COM APOIO NO CHÃO.
		if (pulando || !noChao) {
			return false;
		}

		// A ferramenta equipada pode ser usada com qualquer slot selecionado.
		if (hotbar == null) {
			return false;
		}

		// NÃO MISTGURA O ATAQUE COM OUTRAS AÇÕES
		if (usandoFerramenta || pegandoItem || pegando || colocando || segurando) {
			return usandoFerramenta;
		}

		ItemStack equipamento = hotbar.getItem(0);

		if (equipamento == null || equipamento.estaSemDurabilidade()) {
			return false;
		}

		switch (equipamento.getTipo().name()) {
		case "MACHADO":
		case "ESPADA":
			linhaFerramentas = 0;
			break;
		case "PICARRETA":
			linhaFerramentas = 1;
			break;
		case "MARRETA":
		case "MACA_DE_GUERRA":
			linhaFerramentas = 2;
			break;
		case "ENXADA":
			linhaFerramentas = 3;
			break;
		case "PEDERNEIRA":
			linhaFerramentas = LINHA_PEDERNEIRA;
			batidasPederneira = BATIDAS_POR_FAGULHA - 1;
			break;
		case "SERROTE":
			linhaFerramentas = LINHA_SERROTE;
			break;

		default:
			return false;
		}

		// GUARDA A DIREÇÃO E A FERRAMENTA ATÉ TERMINAR O GOLPE
		boolean golpeDirecional = direcional && linhaFerramentas < 3;
		boolean horizontal = golpeDirecional && !down;
		if (golpeDirecional && !horizontal && intervaloVertical > 0) return true;
		multiplicadorGolpe = golpeDirecional && tempoCombo > 0 && ferramentaCombo == equipamento.getTipo()
				&& horizontal != ultimoGolpeHorizontal ? 3 : 1;
		golpeFechaPar = multiplicadorGolpe == 3 && !ultimoGolpeFechouPar;
		tempoCombo = 0;
		intervaloVertical = 0;
		ataqueDirecional = direcional;
		ataqueHorizontal = horizontal;
		direcaoAtaque = direcaoAtual;
		ferramentaDoGolpe = equipamento;
		golpeAcertou = false;
		impactoPendente = null;
		ataqueIndex = 0;
		ataqueFrames = 0;
		tempoSerroteMs = 0;
		usandoFerramenta = true;
		return true;
	}

	public java.util.List<ArvoreQuadrada> retirarTroncosParaSerra(int quantidade) {

		java.util.List<ArvoreQuadrada> retirados = new java.util.ArrayList<>();

		if (quantidade <= 0 || quantidade > getQuantidadeTroncos() || troncoEmMovimento != null || pegando || colocando
				|| pegandoItem || usandoFerramenta) {
			return retirados;
		}

		for (int i = troncos.size() - 1; i >= 0 && retirados.size() < quantidade; i--) {
			if (troncos.get(i) instanceof ArvoreQuadrada bruto && bruto.podeCarregar()) {
				retirados.add(bruto);
				troncos.remove(i);
			}
		}

		segurando = !troncos.isEmpty();
		objetoSegurando = segurando ? troncos.get(troncos.size() - 1) : null;

		alinharIdleAposDepositoTronco();

		return retirados;
	}

	// O teclado e o loop do jogo consultam a coleta em threads diferentes.
	private static final ThreadLocal<BufferedImage[]> MASCARAS_COLETA = ThreadLocal.withInitial(() -> {
		int largura = (int) (17 * Game.WORLD_SCALE) + 2;
		int altura = (int) (32 * Game.WORLD_SCALE) + 2;
		return new BufferedImage[] { new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB),
				new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB) };
	});

	public boolean podePegarObjeto(Entity objeto) {
		if (estaEmPosturaBaixa()) return false;
		Rectangle area = getAreaInteracaoTroncos();
		Rectangle proximidade = objeto.getHitbox();
		proximidade.grow(4, 4);
		if (!proximidade.intersects(area)) return false;

		BufferedImage[] mascaras = MASCARAS_COLETA.get();
		BufferedImage jogador = mascaras[0];
		BufferedImage alvo = mascaras[1];
		Graphics2D desenhoJogador = prepararMascaraColeta(jogador, area);
		Graphics2D desenhoAlvo = prepararMascaraColeta(alvo, area);
		try {
			renderCorpo(desenhoJogador, true);
			objeto.renderParaColeta(desenhoAlvo);
		} finally {
			desenhoJogador.dispose();
			desenhoAlvo.dispose();
		}
		for (int y = 1; y < area.height - 1; y++) {
			for (int x = 1; x < area.width - 1; x++) {
				if (jogador.getRGB(x, y) >>> 24 == 0) continue;
				if (((alvo.getRGB(x, y) | alvo.getRGB(x - 1, y) | alvo.getRGB(x + 1, y)
						| alvo.getRGB(x, y - 1) | alvo.getRGB(x, y + 1)) >>> 24) != 0) return true;
			}
		}
		return false;
	}

	private static Graphics2D prepararMascaraColeta(BufferedImage imagem, Rectangle area) {
		Graphics2D desenho = imagem.createGraphics();
		desenho.setComposite(java.awt.AlphaComposite.Clear);
		desenho.fillRect(0, 0, imagem.getWidth(), imagem.getHeight());
		desenho.setComposite(java.awt.AlphaComposite.SrcOver);
		desenho.translate(-area.x, -area.y);
		return desenho;
	}

	// METODO QUE MOVIMENTA O OBJETO DO CHÃO PARA A AMAO DO JOGADOR
	public void atualizarPosicaoObjetoPegar() {
		if (objetoSegurando == null)
			return;
		Entity objeto = (Entity) objetoSegurando;
		// MESMO EIXO DO OBJETO JÁ SEGURADO, INCLUSIVE O DESLOCAMENTO DO IDLE.
		int destinoX = getX() + offsetXObjetoNasMaos(objeto);
		int movimentoY = idleCarregandoIndex == 2 ? 2
				: (idleCarregandoIndex == 1 || idleCarregandoIndex == 3 ? 1 : (idleCarregandoIndex == 5 ? -1 : 0));
		int destinoY = getY() + OFFSET_Y_OBJETO_NA_MAO + movimentoY;
		double progresso = Math.min(1.0, (pegarIndex + pegarFrames / (double) pegarMaxFrames) / 4.0);
		moverObjetoEmArco(objeto, objetoPegarX, objetoPegarY, destinoX, destinoY, progresso, 8.0);
	}

	// ATUALIZA POSIÇÃO DO OBJETO SE MEXENDO NA MÃO DO PLAYER
	public void atualizarPosicaoObjeto() {

		if (objetoSegurando == null) {
			return;
		}

		Entity objeto = (Entity) objetoSegurando;
		objeto.vy = 0;
		int offsetX = offsetXObjetoNasMaos(objeto);

		// MOVIMENTO VERTICAL DO OBJETO
		int movimentoY = 0;

		// OBJETO ACOMPANHA O IDLE DO PLAYER
		if (idleCarregandoIndex == 1) {
			movimentoY = 1;
		}

		else if (idleCarregandoIndex == 2) {
			movimentoY = 2;
		}

		else if (idleCarregandoIndex == 3) {
			movimentoY = 1;
		} else if (idleCarregandoIndex == 4) {
			movimentoY = 0;
		} else if (idleCarregandoIndex == 5) {
			movimentoY = -1;
		}

		int offsetY = OFFSET_Y_OBJETO_NA_MAO + (objeto instanceof objetos.Pedra ? 0 : movimentoY);

		objeto.setX(getX() + offsetX);
		objeto.setY(getY() + offsetY);

	}

	private int offsetXObjetoNasMaos(Entity objeto) {
		if (direcaoAtual == direita) return 28;
		return objeto instanceof construcao.Triturador ? 4 - objeto.getWidth() : -28;
	}

	// ATUALIZA A APOSIÇÃO DO OBJETO SENDO COLOCADO NO CHÃO
	public void atualizarPosicaoObjetoColocar() {
		double progresso = Math.min(1.0, (4 - pegarIndex + pegarFrames / (double) pegarMaxFrames) / 4.0);
		progressoColocar = 1.0 - progresso;
	}

	private void moverObjetoEmArco(Entity objeto, int inicioX, int inicioY, int destinoX, int destinoY,
			double progresso, double altura) {

		int posicaoX = (int) Math.round(inicioX + (destinoX - inicioX) * progresso);

		objeto.setX(limitarXObjeto(objeto, posicaoX));
		objeto.setY((int) Math
				.round(inicioY + (destinoY - inicioY) * progresso - 4.0 * altura * progresso * (1.0 - progresso)));
		objeto.vy = 0;
	}

	// INICIAR ANIMAÇÃO COLOCAR
	public void iniciarAnimacaoColocar() {

		// Escadas são recolocadas pelo cenário, com validação do destino.
		if (estaCarregandoEscada() || objetoSegurando == null) {
			return;
		}

		Entity objeto = (Entity) objetoSegurando;
		objeto.setX(limitarXObjeto(objeto, objeto.getX()));
		if (objeto instanceof objetos.Objeto carga) {
			Scene cena = Game.sceneManager.getCurrentScene();
			Rectangle corpo = carga.getHitbox();
			if (!(carga instanceof objetos.Balde balde) || !cena.posicionarBaldeSobBomba(balde, this)) {
				int pes = (int) getHitbox().getMaxY();
				if (carga instanceof objetos.Pedra) {
					var entrada = cena.destinoEntradaTriturador(corpo, pes, direcaoAtual == direita, carga);
					if (entrada != null) {
						carga.setX(carga.getX() + entrada.x - corpo.x);
						carga.setY(carga.getY() + entrada.y - (int) corpo.getMaxY() + 1);
					}
				} else {
					Integer entrada = cena.alturaEntradaTriturador(corpo, pes, carga);
					if (entrada != null) carga.setY(carga.getY() + entrada - (int) corpo.getMaxY() + 1);
				}
			}
			carga.iniciarQuedaSolto();
		} else
			objeto.vy = 0;
		// A queda passa imediatamente à física do cenário; a animação move somente os
		// braços.
		objetoSegurando = null;
		segurando = false;

		// COMEÇO DO ULTIMO FRAME DA ANIMAÇÃO DE PEGAR FRAME 4
		pegarIndex = 4;
		pegarFrames = 0;

		// COMEÇA 100% NA MÃO
		progressoColocar = 1.0;

		colocando = true;
	}

	// ANIMAÇÃO COLOCAR OBJETO DEVOLTA NO CHAO
	public void animacaoColocar() {

		pegarFrames++;

		// ATUALICAR A POSIÇÃO DO OBJETO DESCENDO PARA O CHÃO
		atualizarPosicaoObjetoColocar();

		if (pegarFrames >= pegarMaxFrames) {

			pegarFrames = 0;
			pegarIndex--;

			// TERMINOU A ANIMAÇÃO
			if (pegarIndex <= 0) {

				pegarIndex = 0;

				colocando = false;
				segurando = false;

				// REINICIA IDLE
				idleIndex = 0;
				idleFrames = 0;

				// LIMPA O OBJETO DA MÃO
				objetoSegurando = null;

			}
		}
	}

	// DEFINE QUE O JOGADOR VAI CONTINUAR SEGURANDO O OBJETO APOS PEGAR
	public synchronized boolean apertouAction() {
		boolean apertou = acaoPendente || (action && !actionAnterior);
		acaoPendente = false;
		actionAnterior = action;
		return apertou;
	}

	public void idleCarregando() {

		idleCarregandoFrames++;

		if (idleCarregandoFrames >= idleCarregandoMaxFrames) {

			idleCarregandoFrames = 0;
			idleCarregandoIndex++;

			if (idleCarregandoIndex >= 6) {
				idleCarregandoIndex = 0;
			}
		}
	}

	// METODO DA MOVIMENTAÇÃO
	public void idleAndando() {

		// SEGURAR L AUMENTA A VELOCIDADE DO MOVIMENTO.
		double velocidadeAtual = velocidadeDeMovimento();

		// MOVER PARA DIREITA 2D
		if (right && !left) {
			x += velocidadeAtual;
			movimentacao = 1;
			direcaoAtual = direita;
		}

		// MOVER PARA ESQUERDA 2D
		if (left && !right) {
			x -= velocidadeAtual;
			movimentacao = 1;
			direcaoAtual = esquerda;
		}

		if (movimentacao == 1) {

			walkFrames++;

			// ACELERA A ANIMACAO ENQUANTO O JOGADOR CORRE.
			int duracaoFrame = corridaPressionada ? CORRIDA_MAX_FRAMES : walkMaxFrames;

			if (walkFrames >= duracaoFrame / fatorMovimentoAquatico) {
				walkFrames = 0;

				walkIndex++;

				if (walkIndex >= 6) {
					walkIndex = 0;
				}
			}

		}

		// ANIMAÇÃO IDLE 2D
		else {

			idleFrames++;

			if (idleFrames >= idleMaxFrames / fatorMovimentoAquatico) {
				idleFrames = 0;

				idleIndex++;

				if (idleIndex >= 6) {
					idleIndex = 0;
				}
			}
		}

		// QUANDO PARA DE ANDAR REINICIA ANIMAÇÃO IDLE 2D
		if (movimentacao == 0 && estavaAndando) {
			idleIndex = 0;
			idleFrames = 0;
		}

		estavaAndando = (movimentacao == 1);

	}

	// CAMINHANDO SEGURNADO COISAS
	public void andandoCarregando() {

		// PERMITE CORRER CARREGANDO ITEM, OBJETO OU PUXANDO A CARROÇA.
		// MANTÉM A VELOCIDADE NORMAL DURANTE O ALINHAMENTO COM O CABO.
		double velocidadeAtual = velocidadeDeMovimento();

		// DIREITA
		if (right && !left) {
			x += velocidadeAtual;
			movimentacao = 1;
			direcaoAtual = direita;
		}

		// ESQUERDA
		if (left && !right) {
			x -= velocidadeAtual;
			movimentacao = 1;
			direcaoAtual = esquerda;
		}

		// ANIMAÇAÕ ANDANDO SEGURANDO ALGUMA COISA
		if (movimentacao == 1) {

			carregandoFrames++;

			// SÓ TROCA O SPRITE DEPOIS DE ALGNS FRAMES
			if (carregandoFrames >= carregandoMaxFrames / fatorMovimentoAquatico) {

				carregandoFrames = 0;
				carregandoIndex++;

				if (carregandoIndex >= 6) {
					carregandoIndex = 0;
				}
			}

			// ZERA O IDLE DE SEGURANDO
			idleCarregandoIndex = 0;
			idleCarregandoFrames = 0;

		} else {

			// QUANDO PARAR, VOLTA PARA O PRIMERO FRAME
			carregandoIndex = 0;
			carregandoFrames = 0;

			idleCarregando();
		}
	}

	// METODO DE ATUALIZAR USO DAS FERRAMENTAS
	public void atualizarUsoFerramenta() {
		ataqueFrames++;

		if (linhaFerramentas == LINHA_PEDERNEIRA) {
			tempoSerroteMs += 1000.0 / engine.GameLoop.FREQUENCIA;
			while (tempoSerroteMs >= 80.0) {
				tempoSerroteMs -= 80.0;
				ataqueIndex++;
				if (ataqueIndex == FRAME_IMPACTO) {
					if (++batidasPederneira == BATIDAS_POR_FAGULHA) {
						impactoPendente = ferramentaDoGolpe;
						batidasPederneira = 0;
					}
				}
				if (ataqueIndex >= animacaoPederneira.length) {
					ataqueIndex = 0;
					if (!usoFerramentaContinuo) {
						usandoFerramenta = false;
						batidasPederneira = 0;
						break;
					}
				}
			}
			return;
		}
		if (linhaFerramentas == LINHA_SERROTE) {
			tempoSerroteMs += 1000.0 / engine.GameLoop.FREQUENCIA;

			double duracao = DURACAO_FRAME_SERROTE_MS;
			while (tempoSerroteMs >= duracao) {
				tempoSerroteMs -= duracao;
				ataqueIndex++;

				// Um impacto por ciclo, ao entrar no terceiro frame.
				if (ataqueIndex == FRAME_IMPACTO) {
					impactoPendente = ferramentaDoGolpe;
				}

				if (ataqueIndex >= corpoSerrote.length) {
					ataqueIndex = 0;
					usandoFerramenta = false;

					if (usoFerramentaContinuo) {
						iniciarUsoFerramenta(ataqueDirecional);
					}

					break;
				}
			}

			return;
		}

		int totalFrames = ataqueHorizontal ? ataqueHorizontalSprites[linhaFerramentas].length : ataqueCorpo.length;
		if (ataqueFrames >= TICKS_POR_FRAME_ATAQUE) {
			ataqueFrames = 0;
			ataqueIndex++;
			if (estaNoFrameImpacto())
				impactoPendente = ferramentaDoGolpe;

			if (ataqueIndex >= totalFrames) {
				ataqueIndex = 0;
				usandoFerramenta = false;
				if (ataqueDirecional && !ataqueHorizontal && linhaFerramentas < 3)
					intervaloVertical = INTERVALO_VERTICAL_TICKS;
				if (usoFerramentaContinuo)
					iniciarUsoFerramenta(ataqueDirecional);
			}
		}
	}

	// RETORNA O FRAME DA CAMINHADA QUE ESTÁ SENDO EXIBIDO.
	public int getFramePasso() {
		if (estaEmPosturaBaixa()) return postura == Postura.DEITADO ? frameRastejo : -1;
		if (naEscada)
			return -1;
		if (estaCarregandoEscada() || estaComEscadaSelecionada())
			return walkIndex;

		if (temTransporteTroncos()) {
			return frameAndarTronco - 1;
		}

		if (puxandoCarroca || segurando || getItemSelecionadoNaHotbar() != null) {
			return carregandoIndex;
		}

		return walkIndex;
	}

	// UPDATE
	public void tick() {
		if (ticksSaidaDaAgua > 0) ticksSaidaDaAgua--;
		if (estaBombeando()) {
			movimentacao = 0;
			return;
		}
		bombaEmUso = null;
		atualizarIntervalosFerramenta();
		if (pedidoDescidaApoio.getAndSet(false) && iniciarDescidaApoio()) {
			pedidoPulo = false;
			postura = Postura.EM_PE;
			tempoSegundoToqueBaixo = 0;
			toquesBaixo.set(0);
		}
		if (atualizarPostura()) return;
		if (atualizarEscalada())
			return;

		atualizarPulo();
		atualizarAcoesEMovimento();
	}

	private void atualizarAcoesEMovimento() {
		if (right != left || temTransporteTroncos() || alinhandoComCarroca || pulando)
			ajusteIdleAposTroncoX = 0;

		if (alinhandoComCarroca) {
			atualizarAlinhamentoCarroca();
			return;
		}

		movimentacao = 0;
		if (estaCarregandoEscada()) {
			// REUTILIZA A VELOCIDADE E O CICLO DE CAMINHADA/CORRIDA EXISTENTES.
			idleAndando();
			return;
		}
		if (temTransporteTroncos()) {
			atualizarTransporteTroncos();
			return;
		}

		// ANIMAÇÃO DE USAR FERRAMENTA
		if (usandoFerramenta) {
			atualizarUsoFerramenta();
			return;
		}

		// ANIMAÇÃO DE COLETAR ITEM PARA O INVENTÁRIO
		if (pegandoItem) {
			animacaoPegarItem();
		}

		// PEGANDO
		else if (pegando) {
			animacaoPegar();

			// COLOCANDO
		} else if (colocando) {
			animacaoColocar();
		}

		else if (estaComEscadaSelecionada()) {
			idleAndando();
		}

		// SEGURNADO E ANDANDO
		else if (puxandoCarroca || segurando || getItemSelecionadoNaHotbar() != null) {
			andandoCarregando();

			// NORMAL
		} else {
			idleAndando();
		}

		// ATUALIZA A POSIÇÃO DO OBJETO
		if (segurando && !colocando) {
			atualizarPosicaoObjeto();
		}

	}

	private void atualizarIntervalosFerramenta() {
		if (tempoCombo > 0) tempoCombo--;
		if (intervaloVertical > 0) {
			intervaloVertical--;
			if (usoFerramentaContinuo && !usandoFerramenta) iniciarUsoFerramentaDirecional();
		}
	}

	private double fatorMovimentoAquatico = 1.0;
	private static final int DURACAO_SAIDA_DA_AGUA = 30;
	private int ticksSaidaDaAgua;
	private double velocidadeAoSairDaAgua;

	public boolean temCargaQueImpedeNado() {
		return estaPuxandoCarroca() || temTransporteTroncos() || objetoSegurando instanceof objetos.Pedra
				|| objetoSegurando instanceof construcao.Triturador;
	}

	private double velocidadeDeMovimento() {
		if (fatorMovimentoAquatico != 1.0) return speed * fatorMovimentoAquatico;
		double normal = corridaPressionada && !alinhandoComCarroca ? VELOCIDADE_CORRIDA : speed;
		double restante = ticksSaidaDaAgua / (double) DURACAO_SAIDA_DA_AGUA;
		return normal + (Math.min(normal, velocidadeAoSairDaAgua) - normal) * restante * restante;
	}

	public void iniciarSaidaDaAgua(boolean noFundo) {
		velocidadeAoSairDaAgua = speed * fatorDeMovimentoNaAgua(noFundo);
		ticksSaidaDaAgua = DURACAO_SAIDA_DA_AGUA;
	}

	private double fatorDeMovimentoNaAgua(boolean noFundo) {
		if (noFundo) return 0.30;
		if (segurando || temTransporteTroncos()) return 0.48;
		return corridaPressionada ? 1.25 : 0.80;
	}

	public void nadar(boolean noFundo, boolean avancarAcao) {
		noChao = noFundo;
		pulando = apoioAtravessavel = descendoDoApoio = false;
		tempoAterrissagem = 0;
		cancelarDescidaApoio();
		postura = Postura.EM_PE;
		toquesBaixo.set(0);
		atualizarIntervalosFerramenta();
		if (!avancarAcao && (pegando || colocando || pegandoItem)) return;
		fatorMovimentoAquatico = fatorDeMovimentoNaAgua(noFundo);
		try {
			atualizarAcoesEMovimento();
		} finally {
			fatorMovimentoAquatico = 1.0;
		}
	}

	public void renderNado(Graphics g, int tempo, int direcaoNado, boolean mergulhando, boolean submerso, int ticksPorQuadro) {
		BufferedImage[] quadros = submerso ? flutuacaoSubmersaSprites
				: direcaoNado == 0 ? flutuacaoSprites : nadoLateralSprites;
		int duracaoQuadro = submerso ? ticksPorQuadro / 2 : ticksPorQuadro;
		BufferedImage pose = quadros[tempo / duracaoQuadro % quadros.length];
		Rectangle corpo = getHitbox();
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		try {
			int sentido = direcaoNado == 0 ? (direcaoAtual == esquerda ? -1 : 1) : direcaoNado;
			double oscilacao = mergulhando ? 0 : Math.sin(tempo / 16.0);
			double centro = Game.getJogadorVisualX(this) + corpo.getCenterX() - getX();
			double pes = Game.getJogadorVisualY(this) + corpo.getMaxY() - getY() + oscilacao;
			desenho.translate(centro, pes);
			desenho.scale(sentido, 1);
			// Alinha o topo da cabeça das duas faixas na transição pela superfície.
			graficos.SpritePixel.desenhar(desenho, pose, -32, submerso ? -84 : -96, 64, 96, null);
		} finally {
			desenho.dispose();
		}
	}

	public void renderEscaladaDaAgua(Graphics g, int tempo, boolean emPe) {
		java.awt.Graphics2D desenho = criarDesenhoPreciso(g);
		try {
			BufferedImage pose = emPe ? (direcaoAtual == esquerda ? idleLeft[0] : idleRight[0])
					: escaladaSprites[tempo / 6 % escaladaSprites.length];
			desenharSprite(desenho, pose);
		} finally {
			desenho.dispose();
		}
	}

	// UPDATE MAPA
	public void tickTopDown() {
// NÃO CONSERVA O ESTADO DE ESCALADA AO TROCAR DE CENÁRIO.
		naEscada = false;
		frameEscada = tempoEscada = 0;

		noChao = pulando = false;
		pedidoPulo = false;
		tempoAterrissagem = 0;
		vy = 0;

		boolean andando = false;

		// DIREITA
		if (right && !left) {
			x += speedTopDown;
			direcaoAtualTop = topRight;
			andando = true;
		}

		// ESQUERDA
		if (left && !right) {
			x -= speedTopDown;
			direcaoAtualTop = topLeft;
			andando = true;
		}

		// CIMA
		if (up && !down) {
			y -= speedTopDown;
			direcaoAtualTop = topUp;
			andando = true;

		}

		// BAIXO
		if (down && !up) {
			y += speedTopDown;
			direcaoAtualTop = topDown;
			andando = true;

		}

		// GUARDA O ESTADO
		andandoTopDown = andando;

		// ============================================
		// ANIMAÇÕES
		// ============================================

		if (andando) { // ANIMAÇÃO DE CAMINHADA NO MAPA

			mapaFrames++;

			if (mapaFrames >= mapaMaxFrames) {

				mapaFrames = 0;
				mapaIndex++;

				if (mapaIndex >= 4) {
					mapaIndex = 0;
				}
			}

			// RESETA O IDLE
			idleMapaIndex = 0;
			idleMapaFrames = 0;

		} else { // ANIMAÇÃO DO IDLE

			idleMapaFrames++;

			if (idleMapaFrames >= idleMapaMaxFrames) {

				idleMapaFrames = 0;
				idleMapaIndex++;

				if (idleMapaIndex >= 4) {
					idleMapaIndex = 0;
				}
			}

			// PARADO RESETA A CAMINHADA
			mapaIndex = 0;
			mapaFrames = 0;
		}
	}

	public void configurarHitbox(int offsetX, int offsetY, int width, int height) {

		this.hitboxOffsetX = offsetX;
		this.hitboxOffsetY = offsetY;
		this.hitboxWidth = width;
		this.hitboxHeight = height;
	}

	// DESENHA O JOGADOR NA ESCALA CORRETA
	public void desenharSprite(Graphics g, BufferedImage imagem) {

		if (imagem == null) {
			return;
		}

		int largura = (int) (imagem.getWidth() * Game.WORLD_SCALE);
		int altura = (int) (imagem.getHeight() * Game.WORLD_SCALE);

		g.drawImage(imagem, getX(), getY(), largura, altura, null);

	}

	// RENDERIZA PLAYER NO MAPA MUNDE
	public void renderTopDown(Graphics g) {

		BufferedImage imagemAtual = mapaIdle[idleMapaIndex];

		// PARADO
		if (!andandoTopDown) {
			imagemAtual = mapaIdle[idleMapaIndex];
		}

		// CIMA
		else if (direcaoAtualTop == topUp) {
			imagemAtual = mapaUp[mapaIndex];
		}

		// BAIXO
		else if (direcaoAtualTop == topDown) {
			imagemAtual = mapaDown[mapaIndex];
		}

		// ESQUERDA
		else if (direcaoAtualTop == topLeft) {
			imagemAtual = mapaLeft[mapaIndex];
		}

		// DIREITA
		else if (direcaoAtualTop == topRight) {
			imagemAtual = mapaRight[mapaIndex];
		}

		java.awt.Graphics2D desenho = criarDesenhoPreciso(g);
		try {
			desenho.drawImage(imagemAtual, getX(), getY(), null);
		} finally {
			desenho.dispose();
		}

	}

	private int limitarXObjeto(Entity objeto, int destinoX) {
		Scene cena = Game.sceneManager.getCurrentScene();
		if (objeto instanceof construcao.Triturador) return cena.limitarXConstrucao(destinoX, objeto.getWidth());
		int larguraCenario = cena.getLarguraCenario();
		if (objeto instanceof ArvoreQuadrada arvore && arvore.estaInteiraCaida()) {
			Rectangle arte = arvore.getAreaAtaque();
			int offset = arte.x - arvore.getX();
			return Math.max(-offset, Math.min(destinoX, larguraCenario - arte.width - offset));
		}

		int limiteDireito = Math.max(0, larguraCenario - objeto.getLarguraVisual());

		return Math.max(0, Math.min(destinoX, limiteDireito));
	}

	private java.awt.Graphics2D criarDesenhoPreciso(Graphics g) {
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		double visualX = Game.getJogadorVisualX(this), visualY = Game.getJogadorVisualY(this);
		double ajusteX = visualX - getX();
		double ajusteY = visualY - getY();
		if (ladoDeslizeParede != 0) {
			visualX = faceDeslizeParede;
			ajusteX = 0;
		}
		java.awt.geom.AffineTransform transformacao = desenho.getTransform();
		double escalaX = transformacao.getScaleX();
		double escalaY = transformacao.getScaleY();
		if (transformacao.getShearX() == 0 && transformacao.getShearY() == 0 && escalaX != 0 && escalaY != 0) {
			// Alinha depois do zoom, da câmera e da escala da janela. A física mantém
			// sua posição fracionária; apenas a origem do desenho ocupa pixels inteiros.
			double telaX = visualX * escalaX + transformacao.getTranslateX();
			double telaY = visualY * escalaY + transformacao.getTranslateY();
			ajusteX += (Math.round(telaX) - telaX) / escalaX;
			ajusteY += (Math.round(telaY) - telaY) / escalaY;
		}
		desenho.translate(ajusteX, ajusteY);
		return desenho;
	}

	@Override
	public void render(Graphics g) {
		var bomba = bombaEmUso;
		if (bomba != null && bomba.desenharJogador(g)) return;
		java.awt.Graphics2D desenho = criarDesenhoPreciso(g);
		try {
			renderCorpo(desenho);
			renderPingosDoCorpo(desenho);
		} finally {
			desenho.dispose();
		}
	}

	public void atualizarUmidadeDaChuva(boolean exposto) {
		if (exposto) umidadeDaChuva = TEMPO_PINGANDO;
		else if (umidadeDaChuva > 0) umidadeDaChuva--;
	}

	private void renderPingosDoCorpo(Graphics g) {
		if (umidadeDaChuva == 0 || umidadeDaChuva == TEMPO_PINGANDO) return;

		int tempoSecando = TEMPO_PINGANDO - umidadeDaChuva;
		int opacidade = Math.min(205, umidadeDaChuva * 205 / engine.GameLoop.FREQUENCIA);
		int escala = (int) Game.WORLD_SCALE;
		int frente = direcaoAtual == direita ? 1 : -1;
		int topo = getY() + getOffsetTopoColisaoSolida();
		int centro = getX() + 8 * escala + ajusteIdleAposTroncoX;
		int nuca = centro + frente * escala;
		int alturaCabeca = topo + 4 * escala;
		int alturaOmbros = topo + 13 * escala;
		if (postura == Postura.DEITADO) {
			Rectangle corpoDeitado = getHitboxDeitado();
			nuca = (int) corpoDeitado.getCenterX() + frente * 8 * escala;
			centro = nuca - frente * 6 * escala;
			alturaCabeca = topo + 3 * escala;
			alturaOmbros = topo + 6 * escala;
		}
		int pes = getY() + hitboxOffsetY + hitboxHeight;
		g.setColor(new java.awt.Color(143, 207, 240, opacidade));
		for (int i = 0; i < 4; i++) {
			int tempoGota = tempoSecando - i * 6;
			if (tempoGota < 0) continue;
			int idade = tempoGota % (31 + i * 3);
			int lado = i % 2 == 0 ? -1 : 1;
			boolean vemDaCabeca = i < 2;
			int origemX = vemDaCabeca ? nuca + lado * escala : centro + lado * 4 * escala;
			int origemY = vemDaCabeca ? alturaCabeca : alturaOmbros;
			int y = origemY + idade / 2 + idade * idade / 14;
			if (y + 2 >= pes) continue;
			int desvio = vemDaCabeca ? Math.min(idade / 4, escala) : idade / 5;
			g.fillRect(origemX + lado * desvio, y, 2, idade < 5 ? 2 : 3);
		}
	}

	public void renderTroncos(Graphics g) {
		java.awt.Graphics2D desenho = criarDesenhoPreciso(g);
		try {
			renderTroncosNaPosicaoAtual(desenho);
		} finally {
			desenho.dispose();
		}
	}

	public void renderObjetoNasMaos(Graphics g) {
		if (temTransporteTroncos() || estaCarregandoEscada()
				|| !(objetoSegurando instanceof objetos.Objeto objeto))
			return;

		if (!segurando) {
			objeto.render(g);
			return;
		}
		// A mesma interpolação e o mesmo alinhamento em pixels usados pelo corpo.
		Graphics desenho = criarDesenhoPreciso(g);
		try {
			objeto.render(desenho);
		} finally {
			desenho.dispose();
		}
	}

	public boolean podeSentarParaEstudar() {
		return noChao && !estaEmPosturaBaixa() && !naEscada && !pulando && !alinhandoComCarroca && !usandoFerramenta && !pegando && !colocando
				&& !pegandoItem && !segurando && !temTransporteTroncos() && !estaPuxandoCarroca();
	}

	// RENDERIZA PLAYER NO CENARIO 2D
	public void renderCorpo(Graphics g) {
		renderCorpo(g, false);
	}

	public void definirQuadroViradaPorta(int quadro) {
		quadroViradaPorta = quadro;
	}

	public void definirEntradaAjoelhada(boolean ativa) {
		entradaAjoelhada = ativa;
	}

	private void renderEntradaNoChao(Graphics g) {
		BufferedImage frame = deitarSprites[1];
		int escala = (int) Game.WORLD_SCALE;
		int largura = frame.getWidth() * escala;
		int altura = frame.getHeight() * escala;
		int x = (int) getHitbox().getCenterX() - largura / 2;
		int piso = (int) getHitbox().getMaxY();
		boolean espelhar = direcaoAtual == esquerda;
		g.drawImage(frame, espelhar ? x + largura : x, piso - altura,
				espelhar ? -largura : largura, altura, null);
	}

	private void renderDeslizeNaParede(Graphics g) {
		BufferedImage quadro = deslizeParedeSprites[quadroDeslizeParede];
		Rectangle corpo = getCorpoParaParede();
		int largura = (int) (quadro.getWidth() * Game.WORLD_SCALE);
		int altura = (int) (quadro.getHeight() * Game.WORLD_SCALE);
		int ancoraMao = (int) (ANCORA_MAO_DESLIZE[quadroDeslizeParede] * Game.WORLD_SCALE);
		boolean paredeADireita = ladoDeslizeParede > 0;
		int x = faceDeslizeParede - ladoDeslizeParede * (ancoraMao - APROXIMACAO_VISUAL_DA_PAREDE);
		int y = corpo.y + corpo.height - altura;
		Graphics desenho = g.create();
		try {
			desenho.clipRect(paredeADireita ? faceDeslizeParede - largura : faceDeslizeParede, y, largura, altura);
			desenho.drawImage(quadro, x, y, paredeADireita ? largura : -largura, altura, null);
		} finally {
			desenho.dispose();
		}
	}

	private void renderCorpo(Graphics g, boolean somenteCorpo) {
		if (!somenteCorpo && Game.estudoMesa.renderJogador(g)) {
			return;
		}

		if (entradaAjoelhada) {
			renderEntradaNoChao(g);
			return;
		}

		int quadroPorta = quadroViradaPorta;
		if (quadroPorta >= 0) {
			int largura = (int) (16 * Game.WORLD_SCALE);
			int altura = (int) (32 * Game.WORLD_SCALE);
			boolean espelhar = direcaoAtual == esquerda;
			g.drawImage(viradaPortaSprites[quadroPorta], espelhar ? getX() + largura : getX(), getY(),
					espelhar ? -largura : largura, altura, null);
			return;
		}

		if (estaEmPosturaBaixa()) {
			BufferedImage frame = estaRastejando()
					? rastejarSprites[frameRastejo] : deitarSprites[framePostura];
			int largura = (int) (frame.getWidth() * Game.WORLD_SCALE);
			int altura = (int) (frame.getHeight() * Game.WORLD_SCALE);
			int x = getX() + ((int) (16 * Game.WORLD_SCALE) - largura) / 2;
			int y = getY() + hitboxOffsetY + hitboxHeight - altura;
			boolean espelhar = direcaoAtual == esquerda;
			g.drawImage(frame, espelhar ? x + largura : x, y, espelhar ? -largura : largura, altura, null);
			return;
		}

		if (naEscada) {
			if (estaCarregandoEscada() || estaComEscadaSelecionada()) {
				// DESENHA A ESCADA ATRÁS DO CORPO.
				if (!somenteCorpo) construcao.Escada.renderNoOmbro(g, getX(), getY(), direcaoAtual == direita);

				// USA A POSTURA DE ESCALADA COM CARGA.
				desenharSprite(g, escaladaComEscadaSprites[frameEscada]);
			} else {
				desenharSprite(g,
						temTransporteTroncos() ? escaladaComEscadaSprites[frameEscada] : escaladaSprites[frameEscada]);
			}

			return;
		}

		if (estaCarregandoEscada()
				|| (estaComEscadaSelecionada() && !usandoFerramenta && !pegandoItem && !pegando && !colocando)) {
			renderEscadaNoOmbro(g, somenteCorpo);
			return;
		}

		if (ladoDeslizeParede != 0) {
			renderDeslizeNaParede(g);
			return;
		}

		if (pulando || (tempoAterrissagem > 0 && movimentacao == 0)) {

			// MANTÉM O SEGUNDO FRAME ENQUANTO K ESTIVER PRESSIONADO E O JOGADOR SUBIR.
			// TROCA PARA O PRIMEIRO FRAME AO SOLTAR K OU ATINGIR A ALTURA MÁXIMA.
			// USA O TERCEIRO FRAME DURANTE A ATERRISSAGEM.
			int frame;

			if (tempoAterrissagem > 0) {
				frame = 2;
			} else if (!puloPressionado || vy >= 0) {
				frame = 0;
			} else {
				frame = 1;
			}

			int largura = (int) (16 * Game.WORLD_SCALE);
			int altura = (int) (32 * Game.WORLD_SCALE);
			ItemStack itemNoPulo = getItemSelecionadoNaHotbar();
			BufferedImage corpo = temTransporteTroncos() ? puloEscadaSprites[frame]
					: segurando || itemNoPulo != null ? puloComItemSprites[frame] : puloSprites[frame];
			g.drawImage(corpo, direcaoAtual == direita ? getX() : getX() + largura, getY(),
					direcaoAtual == direita ? largura : -largura, altura, null);
			if (!somenteCorpo && !segurando && !temTransporteTroncos() && itemNoPulo != null)
				desenharItemDaHotbar(g, itemNoPulo);
			return;
		}
		if (temTransporteTroncos()) {
			renderCarregandoTroncos(g);
			return;
		}
		ItemStack itemSelecionado = getItemSelecionadoNaHotbar();

		if (usandoFerramenta) {
			renderUsoFerramenta(g);
			return;
		}

		// DESENHA A ANIMAÇÃO DE 3 FRAMES PARA COLETAR O ITEM.
		if (pegandoItem) {

			if (direcaoAtual == direita) {
				desenharSprite(g, pegarItemRight[pegarItemIndex]);
			} else {
				desenharSprite(g, pegarItemLeft[pegarItemIndex]);

			}

			return;
		}

		// PEGANDO OU SEGURNADO OBJETO
		if (pegando || colocando) {

			if (direcaoAtual == direita) {
				desenharSprite(g, pegarRight[pegarIndex]);
			} else {
				desenharSprite(g, pegarLeft[pegarIndex]);
			}
			return;
		}

		// USA A MESMA ANIMAÇÃO PARA CORRER CARREGANDO OU PUXANDO A CARROÇA.
		if ((puxandoCarroca || segurando || itemSelecionado != null) && corridaPressionada && !alinhandoComCarroca
				&& movimentacao == 1) {

			int largura = (int) (16 * Game.WORLD_SCALE);
			int altura = (int) (32 * Game.WORLD_SCALE);

			// ESPELHA O CORPO QUANDO CORRE PARA A ESQUERDA.
			g.drawImage(corridaCarrocaSprites[carregandoIndex], direcaoAtual == direita ? getX() : getX() + largura,
					getY(), direcaoAtual == direita ? largura : -largura, altura, null);

			// MANTÉM O ITEM DA HOTBAR VISÍVEL DURANTE A CORRIDA.
			if (!somenteCorpo && !puxandoCarroca && !segurando && itemSelecionado != null) {
				desenharItemDaHotbar(g, itemSelecionado);
			}

			return;
		}

		// ANDANDO SEGURNADO OBJETO
		if (puxandoCarroca || segurando || itemSelecionado != null) {

			// ANDANDO
			if (movimentacao == 1) {

				if (direcaoAtual == direita) {
					desenharSprite(g, carregandoRight[carregandoIndex]);
				} else {
					desenharSprite(g, carregandoLeft[carregandoIndex]);
				}
			}
			// PARADO
			else {
				if (direcaoAtual == direita) {
					desenharSprite(g, idleCarregandoRight[idleCarregandoIndex]);
				} else {
					desenharSprite(g, idleCarregandoLeft[idleCarregandoIndex]);
				}
			}
			// CAIXA E BALDE JÁ SÃO DESENHADOS PELO CENÁRIO.
			if (!somenteCorpo && !puxandoCarroca && !segurando && itemSelecionado != null) {
				desenharItemDaHotbar(g, itemSelecionado);
			}
			return;
		}

		// IDLE DIREITA
		if (direcaoAtual == direita && movimentacao == 0) {
			desenharIdleAposTronco(g, idleRight[idleIndex]);
		}

		// IDLE ESQUERDA
		if (direcaoAtual == esquerda && movimentacao == 0) {
			desenharIdleAposTronco(g, idleLeft[idleIndex]);
		}

		// DESENHA A CAMINHADA OU A CORRIDA CONFORME A TECLA L.
		if (movimentacao == 1) {
			if (corridaPressionada) {
				int largura = (int) (16 * Game.WORLD_SCALE);
				int altura = (int) (32 * Game.WORLD_SCALE);

				// ESPELHA O FRAME QUANDO O JOGADOR CORRE PARA A ESQUERDA.
				g.drawImage(corridaSprites[walkIndex], direcaoAtual == direita ? getX() : getX() + largura, getY(),
						direcaoAtual == direita ? largura : -largura, altura, null);
			} else if (direcaoAtual == direita) {
				desenharSprite(g, playerRight[walkIndex]);
			} else {
				desenharSprite(g, playerLeft[walkIndex]);
			}
		}

	}

	private void desenharIdleAposTronco(Graphics g, BufferedImage frame) {
		Graphics desenho = g.create();
		try {
			desenho.translate(ajusteIdleAposTroncoX, 0);
			desenharSprite(desenho, frame);
		} finally {
			desenho.dispose();
		}
	}

	// DESENHA UTILIZAÇÃO DE FERRAMENTA
	public void renderUsoFerramenta(Graphics g) {
		Graphics2D desenho = (Graphics2D) g.create();

		try {
			desenho.translate(getX(), getY());
			desenho.scale(Game.WORLD_SCALE, Game.WORLD_SCALE);

			// ESPELHA CORPO E FERRAMENTA JUNTO
			if (direcaoAtaque == esquerda) {
				desenho.translate(16, 0);
				desenho.scale(-1, 1);
			}

			if (linhaFerramentas == LINHA_PEDERNEIRA) {
				desenho.drawImage(corpoSerrote[ataqueIndex], 0, 0, null);
				desenho.drawImage(animacaoPederneira[ataqueIndex], PEDERNEIRA_OFFSET_X, PEDERNEIRA_OFFSET_Y, null);
				return;
			}
			if (linhaFerramentas == LINHA_SERROTE) {
				desenho.drawImage(corpoSerrote[ataqueIndex], 0, 0, null);

				desenho.drawImage(animacaoSerrote[ataqueIndex], SERROTE_OFFSET_X, SERROTE_OFFSET_Y, null);

				return;
			}

			if (ataqueHorizontal) {
				desenho.drawImage(ataqueHorizontalSprites[linhaFerramentas][ataqueIndex],
						-MARGEM_CORPO_ATAQUE_HORIZONTAL, 0, null);
				return;
			}
			desenho.drawImage(ataqueCorpo[ataqueIndex], 0, 0, null);

			desenho.drawImage(ataqueFerramentas[linhaFerramentas][ataqueIndex],
					transformacaoFerramentaVertical(ataqueIndex), null);
		} finally {

			desenho.dispose();
		}
	}

	// O ÍCONE É APENAS A REPRESENTAÇÃO DA PILHA; NÃO CRIA UM ITEM NO CENÁRIO.
	private void desenharItemDaHotbar(Graphics g, ItemStack item) {
		int movimentoY = 0;
		switch (idleCarregandoIndex) {
		case 1:
		case 3:
			movimentoY = 1;
			break;
		case 2:
			movimentoY = 2;
			break;
		case 5:
			movimentoY = -1;
			break;
		default:
			break;
		}
		BufferedImage imagem = item.tochaApagada() ? graficos.ArteTocha.ICONE_APAGADO : item.getIcone();
		int largura = graficos.ArteForja.larguraItemNoCenario(item.getTipo(), imagem);
		int altura = graficos.ArteForja.alturaItemNoCenario(item.getTipo(), imagem);

		// MESMA BASE USADA NO INÍCIO DO ARCO DE DESCARTE.
		int larguraVisualPlayer = (int) (16 * Game.WORLD_SCALE);
		int itemX = getX() + larguraVisualPlayer / 2 - largura / 2 + (direcaoAtual == direita ? 22 : -18);
		int itemY = getHitbox().y + getHitbox().height - altura - 24 + movimentoY;
		g.drawImage(imagem, itemX, itemY, largura, altura, null);
	}

	public ItemStack getTochaNaMao() {
		ItemStack item = getItemSelecionadoNaHotbar();
		return item != null && item.getTipo() == TipoItem.TOCHA && !segurando && !temTransporteTroncos()
				&& !estaCarregandoEscada() && !usandoFerramenta ? item : null;
	}

	public Rectangle getAreaChamaNaMao() {
		int x = getX() + (int) (8 * Game.WORLD_SCALE) + (direcaoAtual == direita ? 22 : -18);
		int y = (int) getHitbox().getMaxY() - (int) (12 * Game.WORLD_SCALE) - 24;
		return new Rectangle(x - 4, y - 4, 8, 8);
	}

	// GETTER
	public boolean getUp() {
		return this.up;
	}

	public boolean getDown() {
		return this.down;
	}

	public boolean getRight() {
		return this.right;
	}

	public boolean getLeft() {
		return this.left;
	}

	public boolean getAction() {
		return this.action;
	}

	// SET
	public void setUp(boolean up) {
		this.up = up;
	}

	public void setDown(boolean down) {
		this.down = down;
	}

	public void setRight(boolean right) {
		this.right = right;
	}

	public void setLeft(boolean left) {
		this.left = left;
	}

	public synchronized void setAction(boolean j) {
		boolean apertou = j && !action;
		this.action = j;
		if (apertou) acaoPendente = true;
	}

	public synchronized void cancelarAcao() {
		action = false;
		actionAnterior = false;
		acaoPendente = false;
	}

	public void setPuxandoCarroca(boolean puxando) {
		puxandoCarroca = puxando;

		// OLHA PARA A DIREITA AO SEGURAR A CARROÇA.
		if (puxando) {
			direcaoAtual = direita;
		}

		if (!puxando) {
			alinhandoComCarroca = false;
		}

		// REINICIA AS ANIMACOES AO ENGATAR OU SOLTAR.
		carregandoIndex = 0;
		carregandoFrames = 0;
		idleCarregandoIndex = 0;
		idleCarregandoFrames = 0;

		idleIndex = 0;
		idleFrames = 0;
	}

	// INFORMA SE O JOGADOR ESTÁ PUXANDO A CARROÇA.
	public boolean estaPuxandoCarroca() {
		return puxandoCarroca;
	}

	// ÁREA REAL ONDE O PLAYER PODE PEGAR OBJETOS
	public Rectangle getAreaPegar() {

		int alcance = 4;
		int offset = -8;

		// VIRADO PARA DIREITA
		if (direcaoAtual == direita) {
			return new Rectangle(this.getX() + this.getWidth() - offset, this.getY() + 30, alcance,
					this.getHeight() - 15);
		}
		// VIRADO PARA ESQUERDA
		else {
			return new Rectangle(this.getX() - alcance + offset + 10, this.getY() + 30, alcance, this.getHeight() - 15);
		}
	}

	@Override
	public Rectangle getHitbox() {
		if (postura == Postura.DEITADO) return getHitboxDeitado();
		return new Rectangle(getX() + hitboxOffsetX, getY() + hitboxOffsetY, hitboxWidth, hitboxHeight);
	}

}
