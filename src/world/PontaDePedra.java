package world;

import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import plataformas.Plataforma;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;
import objetos.Objeto;
import objetos.Pedra;
public class PontaDePedra extends SceneRecursos {
    @Override public boolean usaSomDePassoNaMadeira(){
        var pes=player.getHitbox();
        return Math.abs(pes.getMaxY()-PISO)<=3 && pes.getCenterX()>=PIER_X && pes.getCenterX()<=PIER_X+PIER_LARGURA;
    }
	private static final int ACESSO_ROCHA_X = 585;
	private static final int PISO = 295;
	private static final int LARGURA_CENARIO = 3200;
	private static final int INICIO_DA_PRAIA = 1280;
	private static final int LARGURA_DA_PRAIA = LARGURA_CENARIO - INICIO_DA_PRAIA;
	private static final int LIMITE_CHEGADA = INICIO_DA_PRAIA + 440;
	private static final int SUPERFICIE = 328;
	private static final int PE_FLUTUANDO = SUPERFICIE + 38;
	private static final int PIER_X_NA_ARTE = LARGURA_DA_PRAIA - 24;
	private static final int PIER_LARGURA = CostaPontaDePedra.LARGURA_TABLADO;
	private static final int PIER_X = LARGURA_CENARIO - PIER_X_NA_ARTE - PIER_LARGURA;
	private static final int PISO_CAVERNA = 490;
	private static final Point[] RELEVO = {new Point(0, 518), new Point(210, 506), new Point(450, PISO_CAVERNA),
			new Point(720, PISO_CAVERNA), new Point(858, 461), new Point(1030, 392),
			new Point(1196, 320), new Point(INICIO_DA_PRAIA, PISO), new Point(LARGURA_CENARIO, PISO)};

	public List<Objeto> objeto = objetos;
	private final BufferedImage praiaPequena;
	@Override int fundoLixo(int x){return solo.alturaEm(x);}
    private final PlataformaInclinada solo = new PlataformaInclinada(RELEVO);
	private final CostaPontaDePedra costa;
	private final NadoCosteiro nado = new NadoCosteiro();
	@Override NadoCosteiro nadoParaSave() { return nado; }
	private int tempoAgua;

	private static Point[] relevoEspelhado() {
		Point[] perfil = new Point[RELEVO.length];
		for (int i = 0; i < perfil.length; i++) {
			Point ponto = RELEVO[perfil.length - 1 - i];
			perfil[i] = new Point(LARGURA_CENARIO - ponto.x, ponto.y);
		}
		return perfil;
	}

	// POSIÇÃO ONDE O PLAYER APARECE QUANDO ENTRA A NA PRAIA
	public final int PLAYER_ENTRADA_X = LIMITE_CHEGADA - 40;
	public final int PLAYER_ENTRADA_Y = 235;

	public PontaDePedra(Player player, Hotbar hotbar) {

		super(player, hotbar);
		configurarLarguraCenario(LARGURA_CENARIO);
		this.praiaPequena = new Spritsheet("/res/praia_pequena.png").getSprite(0, 0, 416, 160);
		plataformas.add(new Plataforma(INICIO_DA_PRAIA, PISO, LARGURA_DA_PRAIA + MARGEM_CHAO, 16));
		plataformas.add(solo);
		plataformas.add(new PlataformaAtravessavel(PIER_X, PISO, PIER_LARGURA));
		costa = new CostaPontaDePedra(relevoEspelhado(), SUPERFICIE, PIER_X_NA_ARTE, PISO, PIER_LARGURA);
		renovarPedras();
        espalharLixo();
	}

	@Override protected int getLimiteInferiorVisivel() { return 558; }

	@Override public boolean jogadorEstaNaAgua() { return nado.ativo(); }

	@Override public boolean objetoNaAgua(Rectangle corpo) {
		return tocaColunaDeAgua(corpo, SUPERFICIE, solo.alturaEm((int) corpo.getCenterX()));
	}

	@Override protected int limiteChegadaPelaDireita() { return LIMITE_CHEGADA; }

	@Override
	protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
		double costaVisivel = Math.clamp((INICIO_DA_PRAIA + 300 - jogador.getXPreciso()) / 300, 0, 1);
		return Math.max(getLimiteSuperiorVisivel(),
				getLimiteSuperiorVisivel() + 108 * costaVisivel + Math.max(0, jogador.getYPreciso() + 40 - SUPERFICIE));
	}

	@Override
	protected void atualizarMovimentoDoJogador() {
		tempoAgua++;
		nado.atualizarRespingos();
		if (nado.subindoAoApoio()) return;
		Rectangle corpo = player.getHitbox();
		int centro = (int) corpo.getCenterX();
		boolean dentroDaAgua = (corpo.getMaxY() >= PE_FLUTUANDO || nado.saltandoNaSuperficie())
				&& solo.alturaEm(centro) >= PE_FLUTUANDO;
		if (!dentroDaAgua || player.estaNaEscada()) {
			nado.sair(player, SUPERFICIE);
			super.atualizarMovimentoDoJogador();
			return;
		}
		if (nado.querSubirAoApoio(player, PE_FLUTUANDO) && centro >= PIER_X - 18
				&& centro < PIER_X + PIER_LARGURA) {
			int ponto = Math.clamp(centro, PIER_X + 9, PIER_X + PIER_LARGURA - 9);
			nado.subirAoApoio(player, ponto, PISO);
			return;
		}
		nado.movimentar(player);
	}

	@Override
	public void renderizarProfundidade(Graphics g) {
        int centro = (int) player.getHitbox().getCenterX();
        nado.renderProfundidadeCosteira(g, solo.alturaEm(centro) - PE_FLUTUANDO);
    }

    @Override
    protected void aplicarGravidadeAoJogador() {
		if (!nado.ativo()) {
			var corpo = player.getHitbox();
			super.aplicarGravidadeAoJogador();
			nado.registrarEntrada(player, corpo.getMaxY(), SUPERFICIE, solo.alturaEm((int) corpo.getCenterX()));
			return;
		}
		int centro = (int) player.getHitbox().getCenterX();
		nado.ajustarProfundidade(player, SUPERFICIE, PE_FLUTUANDO, solo.alturaEm(centro));
	}

	// Renova somente os recursos naturais; construções e cargas permanecem no cenário.
	public void renovarPedras() {
		objetos.removeIf(obj -> obj instanceof Pedra && !player.transportaObjeto(obj));
		var sorteio = java.util.concurrent.ThreadLocalRandom.current();
		List<Pedra.Veio> veios = new ArrayList<>();
		for (var veio : List.of(Pedra.Veio.COMUM, Pedra.Veio.FERRO, Pedra.Veio.COBRE)) {
			int quantidade = sorteio.nextInt(4, 9);
			for (int i = 0; i < quantidade; i++) veios.add(veio);
		}
		java.util.Collections.shuffle(veios);
		List<Integer> posicoes = new ArrayList<>();
		// Mantém a entrada livre e espaça as pedras para permitir a exploração.
		for (int x = INICIO_DA_PRAIA + 96; x < LARGURA_CENARIO - 224; x += 64)
			posicoes.add(x + sorteio.nextInt(25));
		java.util.Collections.shuffle(posicoes);
		int proximo = 0;
		for (int x : posicoes) {
			if (proximo == veios.size()) break;
			var pedra = new Pedra(x, PISO - 32, veios.get(proximo));
			if (!localLivreSobreSuperficie(pedra, player, pedra.getHitbox(), false)) continue;
			if (coletorItens.temItemNaArea(pedra.getHitbox())) continue;
			objetos.add(pedra);
			proximo++;
		}
		for (int x : new int[] {250, 805, 950}) {
			var pedra = new Pedra(x, solo.alturaEm(x + 15) - 32, Pedra.Veio.SAL_GEMA);
			Rectangle area = pedra.getHitbox();
			if (!player.getHitbox().intersects(area) && !coletorItens.temItemNaArea(area)
					&& objetos.stream().noneMatch(obj -> obj.getHitbox().intersects(area))) objetos.add(pedra);
		}
	}

	@Override
	public boolean temPortaEmContato(Player jogador) {
		return pertoDaCaverna(jogador) || super.temPortaEmContato(jogador);
	}

	@Override
	public boolean interagirPorta(Player jogador) {
		if (pertoDaCaverna(jogador) && CenarioDoAbrigo.podeInteragir(jogador))
			return Game.sceneManager.getPassagemEntreIlhas().entrarDaPonta(jogador);
		return super.interagirPorta(jogador);
	}

	private boolean pertoDaCaverna(Player jogador) {
		Rectangle corpo = jogador.getHitbox();
		return Math.abs(corpo.getCenterX() - ACESSO_ROCHA_X) <= 34
				&& corpo.getMaxY() >= PISO_CAVERNA - 40
				&& corpo.getMaxY() <= PISO_CAVERNA + 3;
	}

	boolean voltarDaPassagem(Player jogador) {
		if (!CenarioDoAbrigo.viajar(jogador, this, ACESSO_ROCHA_X + 48, PE_FLUTUANDO, true)) return false;
		jogador.direcaoAtual = jogador.direita;
		return true;
	}

	// METODO ENTRADA NO CENARIO PONTA DE PEDRA
	public void entradaPontaDePedra() {

		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);

		player.direcaoAtual = player.esquerda;

	}

	@Override
	public void render(Graphics g) {
		iniciarCamera2D(g, player);

		renderizarFundo(g, praiaPequena);
		renderizarAstros(g, 130);
		costa.renderFundo(g, tempoAgua);

		EntradaNaRocha.desenhar(g, ACESSO_ROCHA_X, PISO_CAVERNA, 0.65);

		renderizarConstrucoes(g);

		// DESENHA OS OBJETOS NO MUNDO ANTES DO JOGADOR.
		renderizarObjetos(g);
		renderizarCarrocasAtras(g);       // ADICIONAR
		
		// PILHA ATRAS DO JOGADOR, COM O ROSTO E AS MAOS VISIVEIS.
        // Ordem visual: carroças, escadas e jogador com sua carga.

		player.renderTroncos(g);
		if (nado.ativo()) nado.render(g, player);
		else player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);



		for (objetos.EfeitoImpacto efeito : efeitosImpacto)
			efeito.render(g);
		// A ESCADA JÁ É DESENHADA NO OMBRO PELO PLAYER.
		// IMPEDE QUE ELA TAMBÉM APAREÇA NA POSIÇÃO ANTIGA DO CENÁRIO.
		renderizarItensNoChao(g);
		player.renderObjetoNasMaos(g);
		if (nado.mergulhando())
			costa.renderBolhas(g, player.getX() + 16, player.getY() + 18, tempoAgua);
		costa.renderSuperficie(g);
		nado.renderRespingos(g);
		nado.renderFolego(g, player);

		// REDENRIZA A HOTBAR
		renderizarInterface(g);
	}

}
