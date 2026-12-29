package world;

import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import plataformas.Plataforma;

public class CasaInterior extends SceneRecursos {

	// CARREGA O BACKGROUND UMA ÚNICA VEZ.
	private static final BufferedImage BACKGROUND = new Spritsheet(
			"/res/construções/interior das casas/" + "InteriroCasaRusticaDeMadeira.png").spritsheet;

	private static final double ESCALA_INTERIOR = 2.0;
    private static final BufferedImage FUNDO_SEM_PORTA = criarFundo(false);
    private static final BufferedImage FUNDO_COMODO = criarFundo(true);

	// PRESERVA A PROPORÇÃO ORIGINAL DA ARTE.
	public static final int LARGURA = escala(BACKGROUND.getWidth());
	public static final int ALTURA = escala(BACKGROUND.getHeight());

	// TOPO DO TRONCO QUE FORMA O PISO, NA LINHA 192 DO PNG.
	static final int PISO_Y = escala(192);
	static final int ESPESSURA_COLUNA = escala(16);

	private final Player jogador;
	private final Scene exterior;
	private final int larguraSala;


	// COORDENADAS DA PORTA MEDIDAS NO PNG ATUALIZADO.
	private construcao.PortaInterior portaSaida;
    private final construcao.PortaInterior portaOrigem;

	private int retornoX;
	private int retornoY;
	private int cameraVertical;

	public CasaInterior(Player jogador, Hotbar hotbar, Scene exterior) {
        this(jogador,hotbar,exterior,null);
    }

    public CasaInterior(Player jogador, Hotbar hotbar, Scene exterior, construcao.PortaInterior portaOrigem) {

		this(jogador, hotbar, exterior, portaOrigem, LARGURA);
	}

	protected CasaInterior(Player jogador, Hotbar hotbar, Scene exterior, construcao.PortaInterior portaOrigem, int larguraSala) {
		super(jogador, hotbar);
		this.larguraSala = larguraSala;

		this.jogador = jogador;
		this.exterior = exterior;
        this.portaOrigem = portaOrigem;
        portaSaida = criarPortaSaida();
        adicionarPortaInterior(portaSaida);
		plataformas = List.of(new Plataforma(0, PISO_Y, larguraSala, 1));

		// PERMITE À CÂMERA MOSTRAR AS EXTREMIDADES DA SALA.
		configurarLarguraCenario(larguraSala);
	}

    private static BufferedImage criarFundo(boolean vazio) {
        return ArteCasas.decorar(parede(vazio),192,false);
    }

    static BufferedImage parede(boolean vazio) {
        var fundo = new BufferedImage(BACKGROUND.getWidth(),BACKGROUND.getHeight(),BufferedImage.TYPE_INT_ARGB);
        Graphics g = fundo.createGraphics();
        try {
            g.drawImage(BACKGROUND,0,0,null);
            // A porta era parte da arte: recompõe a parede para poder movê-la livremente.
            g.drawImage(BACKGROUND,32,140,72,192,160,140,200,192,null);
            if (vazio) g.drawImage(BACKGROUND,88,136,136,178,160,136,208,178,null);
        } finally { g.dispose(); }
        return fundo;
    }

    private construcao.PortaInterior criarPortaSaida() {
        return construcao.PortaInterior.criarSaida(escala(24),PISO_Y-construcao.PortaInterior.TAMANHO);
    }
    public construcao.PortaInterior getPortaSaida() { return portaSaida; }

    @Override public Runnable prepararEstadoMundo(save.DadosSave dados,String chave,save.ContextoMundo contexto) {
        Runnable mundo = super.prepararEstadoMundo(dados,chave,contexto);
        return () -> {
            mundo.run();
            if (dados.contem(chave + ".retornoX")) {
                retornoX = dados.inteiro(chave + ".retornoX");
                retornoY = dados.inteiro(chave + ".retornoY");
                cameraVertical = dados.inteiro(chave + ".cameraVertical");
            }
            portaSaida = getPortasInteriores().stream().filter(construcao.PortaInterior::ehSaida).findFirst().orElse(null);
            if (portaSaida == null) { portaSaida = criarPortaSaida(); adicionarPortaInterior(portaSaida); }
            if (portaOrigem == null)
                portaSaida.moverPara(new Rectangle(portaSaida.getHitbox().x, PISO_Y-portaSaida.getHitbox().height, portaSaida.getHitbox().width, portaSaida.getHitbox().height));
        };
    }

	static int escala(int valor) {
		return (int) Math.round(valor * ESCALA_INTERIOR);
	}

	@Override public void salvarEstadoMundo(save.DadosSave d, String chave) {
		super.salvarEstadoMundo(d, chave);
		d.inteiro(chave + ".retornoX", retornoX);
		d.inteiro(chave + ".retornoY", retornoY);
		d.inteiro(chave + ".cameraVertical", cameraVertical);
	}

	public void prepararRetorno(int x, int y) {
		retornoX = x;
		retornoY = y;

		Rectangle corpo = jogador.getHitbox();

		int pesJogador = y + (corpo.y - jogador.getY()) + corpo.height;

		Integer pisoExterior = null;

		// LOCALIZA O CHÃO SOB O JOGADOR NA CENA DE ORIGEM.
		for (Plataforma plataforma : exterior.getPlataformasConstrucao()) {

			boolean abaixoDoJogador = plataforma.getY() >= pesJogador - 1;

			boolean alinhadaHorizontalmente = corpo.x < plataforma.getX() + plataforma.getWidth()
					&& corpo.x + corpo.width > plataforma.getX();

			if (abaixoDoJogador && alinhadaHorizontalmente
					&& (pisoExterior == null || plataforma.getY() < pisoExterior)) {
				pisoExterior = plataforma.getY();
			}
		}

		// SEM PLATAFORMA, USA A ALTURA DOS PÉS COMO REFERÊNCIA.
		int alturaReferencia = pisoExterior != null ? pisoExterior : pesJogador;

		// REFERÊNCIA DO PISO EXTERNO ANTES DE LIMITAR O ENQUADRAMENTO.
		cameraVertical = PISO_Y - (alturaReferencia - exterior.getCameraY());
	}

	private double getTelaX() {
        double zoom = getZoom();
        double largura = larguraSala * zoom;
        if (largura <= Game.CANVASWIDTH) {
            return Game.alinharPixelDaTela((Game.CANVASWIDTH - largura) / 2.0);
        }
        Rectangle corpo = jogador.getHitbox();
        double centro = (Game.getJogadorVisualX(jogador)
                + corpo.x - jogador.getX() + corpo.width / 2.0) * zoom;
        double camera = Math.max(0, Math.min(
                centro - Game.CANVASWIDTH / 2.0, largura - Game.CANVASWIDTH));
        return -Game.alinharPixelDaTela(camera);
    }

	@Override public double getZoom() { return 1.0; }

    protected double getTelaY() {
        int limite=Game.CANVASHEIGHT-PISO_Y;
        return Game.alinharPixelDaTela(Math.clamp(-cameraVertical,limite-32,limite-24));
    }

	@Override
	public Point getCentroPlayerNaTela(Player player) {
		Rectangle corpo = player.getHitbox();

		// USA A MESMA CÂMERA EMPREGADA NO DESENHO DA SALA.
		return new Point((int) Math.round(getTelaX() + (corpo.getCenterX() + Game.getJogadorVisualX(player) - player.getX()) * getZoom()),
				(int) Math.round(getTelaY() + (corpo.getCenterY() + Game.getJogadorVisualY(player) - player.getY()) * getZoom()));
	}

	@Override public double getCameraRenderX() { return -getTelaX() / getZoom(); }
	@Override public double getCameraRenderY() { return -getTelaY() / getZoom(); }
	@Override public int getCameraY() { return (int)Math.floor(getCameraRenderY()); }
	@Override public int getLimiteSuperiorConstrucao() { return escala(16); }
	@Override public boolean ambienteFechado() { return true; }

	@Override protected boolean temLimitesLateraisParaWallJump() { return true; }
	@Override public boolean usaSomDePassoNaMadeira() { return true; }
	@Override public int getParedeEsquerdaVeiculos() { return ESPESSURA_COLUNA; }
	@Override public int getParedeDireitaVeiculos() { return larguraSala - ESPESSURA_COLUNA; }
	@Override public int getLimiteInferiorConstrucao() { return PISO_Y; }
	@Override protected boolean permiteSaidaPelasBordas() { return false; }

	@Override
	public boolean sairDaEscadaParaPiso(Player jogador) {
		Rectangle corpo = jogador.getHitbox();
		double pes = jogador.getYPreciso() + corpo.y - jogador.getY() + corpo.height;
        if (Math.abs(pes - PISO_Y) > 1.5) return false;
        int piso = PISO_Y;
		jogador.setY(piso - corpo.height - (corpo.y - jogador.getY()));
		jogador.confirmarApoioPulo();
		return true;
	}

    @Override public Rectangle destinoConstrucaoEdicao(objetos.Objeto objeto, int mouseX, int mouseY) {
        Rectangle destino = super.destinoConstrucaoEdicao(objeto, mouseX, mouseY);
        if (objeto == portaSaida && portaOrigem == null) destino.y = PISO_Y-destino.height;
        return destino;
    }

	@Override
	public boolean localLivreSobreSuperficie(objetos.Objeto objeto, Player player, Rectangle area, boolean sobreporJogador) {
        if (objeto == portaSaida && portaOrigem == null && area.y + area.height != PISO_Y) return false;
		if (area.x < getParedeEsquerdaVeiculos() || area.getMaxX() > getParedeDireitaVeiculos()
                || objeto instanceof construcao.PortaInterior && objeto != portaSaida
                    && area.intersects(portaSaida.getHitbox())) return false;
		return super.localLivreSobreSuperficie(objeto, player, area, sobreporJogador);
	}

	@Override
	public int getLimiteSuperiorVisivel() {
		return getCameraY();
	}

	public int getEntradaX() {
		Rectangle corpo = jogador.getHitbox();
		int deslocamentoX = corpo.x - jogador.getX();

		// CENTRALIZA A HITBOX DO JOGADOR NA PORTA DESENHADA.
		Rectangle porta = portaSaida.getHitbox();
        return porta.x + (porta.width - corpo.width) / 2 - deslocamentoX;
	}

	public int getEntradaY() {
		Rectangle corpo = jogador.getHitbox();
		int deslocamentoY = corpo.y - jogador.getY();

		// COLOCA OS PÉS EXATAMENTE SOBRE O PISO.
		return (int)portaSaida.getHitbox().getMaxY() - corpo.height - deslocamentoY;
	}

	@Override
	public boolean temPortaEmContato(Player player) { return super.temPortaEmContato(player); }

	@Override
	public boolean interagirPorta(Player player) {
		boolean comCarroca = this instanceof GalpaoInterior && player.estaPuxandoCarroca() && portaEmContato(portaSaida, player);
		if (!comCarroca && temInteracaoCarrocaPrioritaria(player)) return false;
		if (player.estaUsandoFerramenta() || player.pegando || player.colocando || player.pegandoItem
				|| (player.estaPuxandoCarroca() && !comCarroca)) {
			return false;
		}

		// A SAÍDA USA A MESMA ÁREA DA PORTA DO BA CKGROUND.
		if (!portaEmContato(portaSaida, player)) {
            return super.interagirPorta(player);
        }

		int destinoX = retornoX, destinoY = retornoY;
        if (portaOrigem != null) {
            Rectangle origem = portaOrigem.getHitbox(), corpo = player.getHitbox();
            destinoX = origem.x + (origem.width-corpo.width)/2 - (corpo.x-player.getX());
            destinoY = (int)origem.getMaxY() - corpo.height - (corpo.y-player.getY());
        }
		if (this instanceof Subsolo) {
			boolean saiu = Game.sceneManager.irPara(exterior, destinoX, destinoY);
			if (saiu) audios.Audio.tocarAbrirPorta();
			return saiu;
		}
		return Game.sceneManager.atravessarPorta(exterior, destinoX, destinoY);
	}

	@Override
	public void tick() {
		super.tick();

		// LIMITES INTERNOS DA ARTE: AS COLUNAS LATERAIS TÊM 16 PIXELS.
		int paredeEsquerda = getParedeEsquerdaVeiculos();
		int paredeDireita = getParedeDireitaVeiculos();
		int teto = getLimiteSuperiorConstrucao();

		// As paredes laterais bloqueiam o corpo inteiro. O piso usa a colisão dos pés.
		Rectangle corpo = jogador.getCorpoParaParede();
        int offsetX = corpo.x - jogador.getX();
        int minimoX = paredeEsquerda - offsetX;
        int maximoX = paredeDireita - corpo.width - offsetX;
        double x = jogador.getXPreciso();
        if (x < minimoX) jogador.setX(minimoX);
        else if (x > maximoX) jogador.setX(maximoX);
        jogador.atualizarCargaAposTransicao();

		corpo = jogador.getHitbox();

		if (corpo.y < teto) {
			jogador.setY(jogador.getY() + teto - corpo.y);
			jogador.vy = 0;
		}
	}

	protected void desenharFundo(Graphics sala) {
		sala.drawImage(portaOrigem == null ? FUNDO_SEM_PORTA : FUNDO_COMODO, 0, 0, LARGURA, ALTURA, null);
	}

	@Override
	public void render(Graphics g) {
		definirCameraRender(getCameraRenderX(), getCameraRenderY());
		java.awt.Graphics2D sala = (java.awt.Graphics2D) g.create();

		try {
			// COMPARTILHA A CÂMERA ENTRE A SALA, O JOGADOR E OS ITENS.
			sala.translate(getTelaX(), getTelaY());
			sala.scale(getZoom(), getZoom());

			sala.clipRect(0, 0, larguraSala, ALTURA);

			// ARTE, JOGADOR E ITENS COMPARTILHAM O MESMO EIXO.
			desenharFundo(sala);
			renderizarConstrucoes(sala);
			renderizarObjetos(sala);
			renderizarCarrocasAtras(sala);
			jogador.renderTroncos(sala);
			jogador.render(sala);
			renderizarCarrocasNaFrente(sala);
			renderizarPuxadoresCarrocasNaFrente(sala);
			for (objetos.EfeitoImpacto efeito : efeitosImpacto) efeito.render(sala);
			renderizarItensNoChao(sala);
			jogador.renderObjetoNasMaos(sala);
			renderizarInterface(sala);

		} finally {
			sala.dispose();
		}

		// A HOTBAR É APRESENTADA PELO GAME EM PIXELS FÍSICOS INTEIROS.
	}

}

