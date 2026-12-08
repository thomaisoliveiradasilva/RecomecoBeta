package objetos;

import java.awt.Rectangle;
import java.awt.Point;
import java.awt.Graphics;
import java.awt.geom.AffineTransform;

import inventario.Inventory;
import inventario.ItemStack;
import items.TipoItem;
import java.awt.image.BufferedImage;

import entidades.Player;
import main.Game;
import world.Scene;
import world.Collision;
import plataformas.PlataformaInclinada;
import world.BarcoInterior;
import world.Pier;
import world.PontoDesembarque;

public class Barco extends Objeto {

	// Coordenadas na imagem original do exterior.
	private static final int BORDA_CONVES_Y = 71;
	private static final int CONVES_Y = 80;
	private static final int PISO_POPA_Y = 83;
	private static final int PISO_PROA_Y = 66;
	private static final int TETO_Y = 16;
	private static final int TETO_X = 48;
	private static final int TETO_LARGURA = 112;
	public static final int CENTRO_PORTA = 76;
	private static final int LIMITE_PROA = 202;
	private static final int FIM_PROA = 208;

	private double fase;
	private int deslocamentoAnterior;
	public static final java.util.List<TipoItem> PECAS_MOTOR = java.util.List.of(
			TipoItem.ENGRENAGEM_PRINCIPAL, TipoItem.CORREIA_DE_COMANDO, TipoItem.FILTRO_DE_OLEO);
	public static final int CAPACIDADE_TANQUE = 4;
	private static final int TODAS_AS_PECAS = (1 << PECAS_MOTOR.size()) - 1;
	private volatile int pecasMotor;
	private volatile int combustivel;
	private volatile PontoDesembarque pontoAtracado;

	private BarcoInterior interior;

	public Barco(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
	}

	public PontoDesembarque getPontoAtracado() { return pontoAtracado; }

	public void atracarEm(PontoDesembarque ponto) { pontoAtracado = ponto; }

	public int getFlutuacaoY() { return deslocamentoAnterior; }

	public boolean temPecaMotor(int slot) {
		return (pecasMotor & (1 << slot)) != 0;
	}

	public boolean motorReparado() { return pecasMotor == TODAS_AS_PECAS; }
	public int getCombustivel() { return combustivel; }
	public boolean podeDarPartida() { return motorReparado() && combustivel > 0; }

	public synchronized boolean instalarPecaMotor(Inventory inventario, int slot) {
		TipoItem peca = PECAS_MOTOR.get(slot);
		if (temPecaMotor(slot) || !inventario.consumirMateriais(new ItemStack[] {new ItemStack(peca, 1)}))
			return false;
		pecasMotor |= 1 << slot;
		return true;
	}

	public synchronized boolean abastecerMotor(Inventory inventario) {
		if (combustivel >= CAPACIDADE_TANQUE
				|| !inventario.consumirMateriais(new ItemStack[] {new ItemStack(TipoItem.CARVAO, 1)}))
			return false;
		combustivel++;
		return true;
	}

	public synchronized boolean darPartida() {
		if (!podeDarPartida()) return false;
		combustivel--;
		return true;
	}

	@Override
	public synchronized void salvarEstado(save.DadosSave dados, String chave) {
		super.salvarEstado(dados, chave);
		dados.inteiro(chave + ".pecasMotor", pecasMotor);
		dados.inteiro(chave + ".combustivelMotor", combustivel);
		PontoDesembarque ponto = pontoAtracado;
		if (ponto != null) dados.texto(chave + ".pontoAtracado", ponto.name());
	}

	@Override
	public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {

		super.carregarEstado(d, c, cena, contexto);
		boolean motorLegado = d.contem(c + ".motorInstalado") && d.logico(c + ".motorInstalado");
		pecasMotor = d.contem(c + ".pecasMotor") ? d.inteiro(c + ".pecasMotor") & TODAS_AS_PECAS
				: motorLegado ? TODAS_AS_PECAS : 0;
		combustivel = d.contem(c + ".combustivelMotor")
				? Math.clamp(d.inteiro(c + ".combustivelMotor"), 0, CAPACIDADE_TANQUE)
				: motorLegado ? 1 : 0;
		pontoAtracado = d.contem(c + ".pontoAtracado") ? PontoDesembarque.valueOf(d.texto(c + ".pontoAtracado")) : null;

		// Altura inicial do barco, inclusive em partidas salvas.
		setY(120);

		// Reinicia a flutuação nessa altura.
		fase = 0;
		deslocamentoAnterior = 0;
	}

	public static int escala(int valor) {
		return (int) Math.round(valor * Game.WORLD_SCALE);
	}

	public int alturaDaBordaDoConves() { return getY() + escala(BORDA_CONVES_Y); }

	public static int profundidadeDoConves() { return escala(CONVES_Y - BORDA_CONVES_Y); }

	public Rectangle getConves() {
		return new Rectangle(getX() - escala(8), getY() + escala(CONVES_Y), escala(FIM_PROA + 8), 1);
	}

	public Rectangle getTeto() {
		return new Rectangle(getX() + escala(TETO_X), getY() + escala(TETO_Y), escala(TETO_LARGURA), 1);
	}

	public Rectangle getEntrada() {
		Rectangle conves = getConves();

		int alturaEntrada = escala(32);

		return new Rectangle(getX() + escala(CENTRO_PORTA - 10), conves.y - alturaEntrada, escala(20), alturaEntrada);
	}

	public static int limiteProa(int origemX) {
		return origemX + escala(LIMITE_PROA);
	}

	public static PlataformaInclinada criarPisoConves(int origemX, int alturaConves) {
		int popa = alturaConves + escala(PISO_POPA_Y - CONVES_Y);
		int proa = alturaConves + escala(PISO_PROA_Y - CONVES_Y);
		return new PlataformaInclinada(
				new Point(origemX - escala(8), popa),
				new Point(origemX + escala(10), popa),
				new Point(origemX + escala(18), alturaConves),
				new Point(origemX + escala(156), alturaConves),
				new Point(origemX + escala(176), proa),
				new Point(limiteProa(origemX), proa));
	}

	private boolean estaNoPisoDoConves(Player jogador) {
		var piso = criarPisoConves(getX(), getConves().y);
		Rectangle corpo = jogador.getHitbox();
		int centro = (int) corpo.getCenterX();
		return centro >= piso.getX() && centro < limiteProa(getX()) && jogador.getVy() >= 0
				&& Math.abs(corpo.getMaxY() - piso.alturaEm(centro)) <= 1;
	}

	private Rectangle getPonta() {
		int topo = getTeto().y - escala(40);
		return new Rectangle(limiteProa(getX()), topo, escala(FIM_PROA - LIMITE_PROA),
				getY() + escala(96) - topo);
	}

	private boolean estaApoiado(Player jogador, Rectangle apoio) {
		Rectangle corpo = jogador.getHitbox();

		return jogador.getVy() >= 0 && corpo.x < apoio.getMaxX() && corpo.getMaxX() > apoio.x
				&& Math.abs(corpo.getMaxY() - apoio.y) <= 1;
	}

	// Avança a flutuação sem transportar o jogador externo.
	public int atualizarFlutuacao() {
		fase = (fase + Math.PI * 2.0 / 240.0) % (Math.PI * 2.0);

		int deslocamento = (int) Math.round(Math.sin(fase) * escala(2));

		y += deslocamento - deslocamentoAnterior;
		deslocamentoAnterior = deslocamento;

		return deslocamento;
	}

	// Usado quando o jogador está no exterior.
	public void atualizarFlutuacao(Player jogador) {
		boolean levarJogador = !jogador.estaNaEscada()
				&& (estaNoPisoDoConves(jogador) || estaApoiado(jogador, getTeto()));

		int anterior = deslocamentoAnterior;
		int atual = atualizarFlutuacao();

		if (levarJogador) {
			jogador.y += atual - anterior;
		}
	}

	public AffineTransform transformacaoBalanco(double centroX, double centroY, double escalaVertical) {
		AffineTransform balanco = AffineTransform.getTranslateInstance(0, Math.round(deslocamentoAnterior * escalaVertical));
		balanco.rotate(Math.toRadians(1.5) * Math.sin(fase + Math.PI / 3), centroX, centroY);
		return balanco;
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
		Rectangle ponta = getPonta();
		Rectangle corpo = jogador.getCorpoParaParede();
		if (corpo.getMaxY() > ponta.y && corpo.y < ponta.getMaxY()) {
			if (corpoAntes.getCenterX() < ponta.x && corpo.getMaxX() > ponta.x) {
				jogador.setX(jogador.getX() + ponta.x - (int) corpo.getMaxX());
			} else if (corpoAntes.x >= ponta.getMaxX() && corpo.x < ponta.getMaxX()) {
				jogador.setX(jogador.getX() + (int) ponta.getMaxX() - corpo.x);
			}
		}

		apoiar(jogador, getTeto(), pesAntes);
		var piso = criarPisoConves(getX(), getConves().y);
		int centroAntes = (int) corpoAntes.getCenterX();
		int alturaAntes = piso.alturaEm(centroAntes);
		int folgaEmbarque = escala(4);
		if (centroAntes <= getX() + escala(10) && corpoAntes.getMaxY() > alturaAntes
				&& corpoAntes.getMaxY() <= alturaAntes + folgaEmbarque) {
			// A popa sobe e desce alguns pixels em relação ao píer.
			corpoAntes = new Rectangle(corpoAntes);
			corpoAntes.translate(0, alturaAntes - (int) corpoAntes.getMaxY());
		}
		Collision.plataforma(jogador, piso, corpoAntes);
	}

	public boolean podeEntrar(Player jogador) {
		return pontoAtracado == null && estaNoPisoDoConves(jogador) && jogador.getHitbox().intersects(getEntrada());
	}

	public boolean entrar(Player jogador, inventario.Hotbar hotbar, Scene exterior) {
		if (Game.sceneManager.estaEmTransicao() || jogador.estaNaEscada() || jogador.segurando
				|| jogador.temTransporteTroncos() || jogador.estaPuxandoCarroca()) {
			return false;
		}

		// Só entra pelo convés, nunca ao passar sobre o teto.
		return podeEntrar(jogador) && entrarNaCabine(jogador, hotbar, exterior);
	}

	public boolean embarcarNoCais(Player jogador, inventario.Hotbar hotbar, Pier pierPrincipal) {
		if (pontoAtracado == null || jogador.segurando || jogador.temTransporteTroncos()
				|| jogador.estaCarregandoEscada() || jogador.estaPuxandoCarroca()) return false;
		return entrarNaCabine(jogador, hotbar, pierPrincipal);
	}

	private boolean entrarNaCabine(Player jogador, inventario.Hotbar hotbar, Scene exterior) {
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
