package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;
import objetos.Objeto;
import objetos.Ponte;
import plataformas.Plataforma;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;
import tiles.GroundTile;
import tiles.Rio;
import tiles.Tile;

public class Pier extends SceneRecursos {
	private static final BufferedImage FAROL = new Spritsheet("/res/COSTRUÇAO/CASAS/casa-farol.png").spritsheet;
	private static final int PORTA_FAROL = 383;
	private static final int LARGURA_FAROL = (int) (FAROL.getWidth() * Game.WORLD_SCALE);
	private static final int ALTURA_FAROL = (int) (FAROL.getHeight() * Game.WORLD_SCALE);
	private static final int FAROL_X = PORTA_FAROL - (int) (83 * Game.WORLD_SCALE);
	private static final int ACESSO_ABRIGO = 600;
	private static final int ACESSO_FLORESTA = 744;
	private static final int PISO_PONTE = 285;
	private static final int INICIO_PONTE = 550;
	private static final int FIM_PONTE = INICIO_PONTE + CostaPontaDePedra.LARGURA_TABLADO;
	private static final int LARGURA_PIER = 1520;
	private static final int SUPERFICIE = 307;
	private static final int PE_FLUTUANDO = SUPERFICIE + 38;
	private static final int PROFUNDIDADE = 510;
	private static final Point[] RELEVO = {
			new Point(INICIO_PONTE, PISO_PONTE), new Point(640, 396), new Point(816, 466),
			new Point(1056, PROFUNDIDADE), new Point(LARGURA_PIER, PROFUNDIDADE)
	};
	private final PlataformaInclinada fundoDoMar = new PlataformaInclinada(RELEVO);
	private final BufferedImage terrenoSubmerso;
	private boolean nadando;
	private int tempoNado;
	private int direcaoNado;
	private static final int FAROL_Y = PISO_PONTE - ALTURA_FAROL;

	private boolean pertoDoAcesso(Player jogador, int acesso) {
		return estaPisandoNaPonte(jogador) && CenarioDoAbrigo.perto(jogador, acesso, PISO_PONTE, 29);
	}

	@Override
	public boolean temPortaEmContato(Player jogador) {
		return (barco != null && barco.podeEntrar(jogador))
				|| pertoDoAcesso(jogador, ACESSO_ABRIGO) || pertoDoAcesso(jogador, ACESSO_FLORESTA)
				|| CenarioDoAbrigo.perto(jogador, PORTA_FAROL, PISO_PONTE, 24)
				|| super.temPortaEmContato(jogador);
	}

	@Override
	public boolean interagirPorta(Player jogador) {
		if (CenarioDoAbrigo.podeInteragir(jogador)) {
			if (barco != null && barco.podeEntrar(jogador)) return barco.entrar(jogador, hotbar, this);
			if (CenarioDoAbrigo.perto(jogador, PORTA_FAROL, PISO_PONTE, 24))
				return Game.sceneManager.getCasaFarol().entrar(jogador);
			if (pertoDoAcesso(jogador, ACESSO_ABRIGO))
				return Game.sceneManager.getSobAPonte().entrarPeloPier(jogador);
			if (pertoDoAcesso(jogador, ACESSO_FLORESTA))
				return Game.sceneManager.getFloresta().entrarPeloPier(jogador);
		}
		return super.interagirPorta(jogador);
	}

	boolean voltarAoPier(Player jogador) {
		if (!Game.sceneManager.irPara(this, PLAYER_ENTRADA_X, PLAYER_ENTRADA_Y)) return false;
		jogador.direcaoAtual = jogador.direita;
		return true;
	}
	boolean voltarDoFarol(Player jogador) {
		return CenarioDoAbrigo.viajar(jogador, this, PORTA_FAROL + 32, PISO_PONTE, true);
	}

	java.awt.Point centroDaLuzDoFarol() {
		return new java.awt.Point(FAROL_X + (int) (72 * Game.WORLD_SCALE), FAROL_Y + (int) (56 * Game.WORLD_SCALE));
	}
	
	public List<Tile> tiles;
	public List<Rio>mar;

	// SPRITES DO CENARIO
	public Spritsheet sprite;
	public BufferedImage backgroundPier;
	public Ponte ponte;
	public Barco barco;

	// POSIÇÃO ONDE O PLAYER APARECE QUANDO ENTRA A NA PRAIA
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 225;
	
	// CONTRUTOR
	public Pier(Player player, Hotbar hotbar) {
		
		// CRIANDO OS OBJETOS 
		super(player, hotbar);
		configurarLarguraCenario(LARGURA_PIER);
		plataformas = new ArrayList<>();
        objetos = new ArrayList<>();
		mar = new ArrayList<>();
		tiles = new ArrayList<>();

		// CRIANDO OS OBJETOS PARA ADICIONAR AS IMAGEMS DO BACKGROUND E CENARIO 
		sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
		backgroundPier = new Spritsheet("/res/backgroundPier.png").getSprite(0, 0, 416, 160);
		
		plataformas.add(new Plataforma(-MARGEM_CHAO, PISO_PONTE, INICIO_PONTE + MARGEM_CHAO, 16));
		plataformas.add(new PlataformaAtravessavel(INICIO_PONTE, PISO_PONTE, FIM_PONTE - INICIO_PONTE));
		plataformas.add(fundoDoMar);
		ponte = new Ponte(INICIO_PONTE,252,112, 48,sprite.getSprite(256, 224, 112, 64)); // ADICIONANDO PONTE
		barco = new Barco(775, 120, 112, 49, sprite.getSprite(400,112,208,112)); // ADICONA BARCO 
		
        objetos.add(ponte);
        objetos.add(barco);

		int TILE_WORLD_SIZE = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);
		
		var areia = sprite.getSprite(32, 192, 16, 32);
		terrenoSubmerso = criarTerrenoSubmerso(areia);
		var areiaDeFundo = sprite.getSprite(32, 208, 16, 16);
		var margemAgua = sprite.getSprite(0, 208, 16, 16);
		for (int x = -664; x < INICIO_PONTE; x += TILE_WORLD_SIZE) {
			tiles.add(new GroundTile(x, 276, areia));
			tiles.add(new GroundTile(x, 340, areiaDeFundo));
		}
		for (int x = -664; x < getLarguraCenario(); x += TILE_WORLD_SIZE)
			mar.add(new tiles.AguaFundo(x, SUPERFICIE + 33, margemAgua));
		for (int x = 0; x < getLarguraCenario(); x += TILE_WORLD_SIZE)
			mar.add(new tiles.Mar(x, SUPERFICIE, margemAgua));

	}
	
	public boolean estaPisandoNaPonte(Player jogador) {
	    if (ponte == null) return false;
        java.awt.Rectangle corpo = jogador.getHitbox();

	    int centroDosPes = corpo.x + corpo.width / 2;
	    int alturaDosPes = corpo.y + corpo.height;

	    // USA A LARGURA DESENHADA, INCLUINDO WORLD_SCALE.
	    boolean sobreMadeira =
	        centroDosPes >= ponte.getX()
	        && centroDosPes < ponte.getX()
	            + ponte.getLarguraVisual();

	    // O TABLADO COMEÇA NA LINHA 16 DO SPRITE ORIGINAL.
	    int alturaTablado = ponte.getY()
	        + (int) (16 * Game.WORLD_SCALE);

	    // O CHÃO ATUAL ESTÁ UM PIXEL ABAIXO DO TOPO VISUAL DO TABLADO.
	    boolean pesNoTablado =
	        Math.abs(alturaDosPes - alturaTablado) <= 1;

	    return sobreMadeira && pesNoTablado;
	}
	
	@Override
	protected int getLimiteInferiorVisivel() { return PROFUNDIDADE + 55; }

	@Override
	protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
		return super.getTopoCameraDesejado(jogador, alturaVisivel)
				+ Math.max(0, jogador.getHitbox().getMaxY() - PISO_PONTE);
	}

	private boolean podeDescerDaPonte(int centro) {
		return centro >= INICIO_PONTE && centro < FIM_PONTE && fundoDoMar.alturaEm(centro) >= PE_FLUTUANDO;
	}

	private boolean podeSubirNoBarco(int centro) {
		return barco != null && barco.getPontoAtracado() == null
				&& centro >= barco.getX() - 12 && centro <= barco.getX() + Barco.escala(24);
	}

	@Override
	protected void atualizarMovimentoDoJogador() {
		Rectangle corpo = player.getHitbox();
		int centro = (int) corpo.getCenterX();
		boolean naAgua = centro >= INICIO_PONTE && corpo.getMaxY() >= PE_FLUTUANDO
				&& fundoDoMar.alturaEm(centro) >= PE_FLUTUANDO && !player.estaNaEscada();
		if (!naAgua) {
			nadando = false;
			tempoNado = 0;
			direcaoNado = 0;
			super.atualizarMovimentoDoJogador();
			return;
		}

		if (player.up && corpo.getMaxY() <= PE_FLUTUANDO + 10 && CenarioDoAbrigo.podeInteragir(player)) {
			if (podeSubirNoBarco(centro)) {
				int popa = barco.getX() + Barco.escala(22);
				subirDaAgua(popa, barco.getConves().y);
				return;
			}
			if (podeDescerDaPonte(centro)) {
				subirDaAgua(centro, PISO_PONTE);
				return;
			}
		}

		int direcao = (player.right ? 1 : 0) - (player.left ? 1 : 0);
		if (!nadando) player.vy = Math.clamp(player.vy, -2, 2);
		tempoNado = nadando && direcao == direcaoNado ? tempoNado + 1 : 0;
		direcaoNado = direcao;
		nadando = true;
		player.nadar(direcaoNado * 2);
	}

	private void subirDaAgua(int centro, int piso) {
		CenarioDoAbrigo.posicionarNaEntrada(player, centro, piso);
		player.confirmarApoioPulo();
		nadando = false;
	}

	@Override
	protected boolean jogadorColideComBarco() { return !nadando; }

	@Override
	protected void aplicarGravidadeAoJogador() {
		if (!nadando) {
			super.aplicarGravidadeAoJogador();
			return;
		}
		Rectangle corpo = player.getHitbox();
		int fundo = fundoDoMar.alturaEm((int) corpo.getCenterX());
		double alvo = player.down ? 2.4 : -2.2;
		player.vy += (alvo - player.vy) * 0.24;
		int offsetPes = (int) corpo.getMaxY() - player.getY();
		double pes = player.getYPreciso() + offsetPes + player.vy;
		double destino = Math.clamp(pes, Math.min(PE_FLUTUANDO, fundo), fundo);
		player.y = destino - offsetPes;
		if (destino != pes) player.vy = 0;
	}

	// METODO ENTRADA NA PRAIA
	public void entradaNaPraia() {
		
		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);
		
		// PLAYER OLHANDO PARA DIREITA
		player.direcaoAtual = player.direita;
		
	}

	@Override
	protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) {
		return area.intersects(FAROL_X, FAROL_Y, LARGURA_FAROL, ALTURA_FAROL);
	}

	@Override
	protected boolean renderizaNaCamadaDeObjetos(Objeto objeto) {
		return objeto != ponte && objeto != barco;
	}

	@Override
	public void render(Graphics g) {
		renderizarPier(g, false, 0);
	}

	void renderizarManobra(Graphics g, int deslocamentoBarco) {
		renderizarPier(g, true, deslocamentoBarco);
	}

	private void renderizarPier(Graphics g, boolean manobrando, int deslocamentoBarco) {
		
		iniciarCamera2D(g, player);
		renderizarFundo(g,backgroundPier);		
		renderizarAstros(g, 130);
		
		desenharFundoDoMar(g);

		Graphics praia = g.create();
		try {
			praia.clipRect(-664, 276, INICIO_PONTE + 664, 96);
			for (Tile tile : tiles) tile.render(praia);
		} finally {
			praia.dispose();
		}
		graficos.SpritePixel.desenhar(g, FAROL, FAROL_X, FAROL_Y, LARGURA_FAROL, ALTURA_FAROL, null);
		if (!manobrando && CenarioDoAbrigo.perto(player, PORTA_FAROL, PISO_PONTE, 24))
			CenarioDoAbrigo.placa(g, "Loja da Vovó · J", PORTA_FAROL, PISO_PONTE - 68);
		
		renderizarConstrucoes(g);
		
		if (ponte != null) {
			ponte.render(g);
		}
		// PLAYER
		
        renderizarObjetos(g);
        renderizarCarrocasAtras(g);
        
        // Ordem visual: carroças, escadas e jogador com sua carga.
        renderizarEscadasProntas(g);

        if (!manobrando) player.renderTroncos(g);
		if (barco != null && (manobrando || barco.getPontoAtracado() == null)) {
			Graphics desenhoBarco = g.create();
			try {
				desenhoBarco.translate(deslocamentoBarco, 0);
				if (manobrando) barco.render(desenhoBarco);
				else barco.renderizarCamada(desenhoBarco, false);
			} finally {
				desenhoBarco.dispose();
			}
		}
		renderizarItensNoChao(g);
		if (!manobrando && !nadando) player.render(g);
		if (!manobrando && barco != null && barco.getPontoAtracado() == null) {
			barco.renderizarCamada(g, true);
		}
		if (!manobrando && nadando)
			player.renderNado(g, tempoNado, direcaoNado, player.getY() + 28 > SUPERFICIE + 16);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);

		if (!manobrando) player.renderObjetoNasMaos(g);
		for (objetos.EfeitoImpacto efeito : efeitosImpacto) {
			efeito.render(g);
		}


		for(Rio mar : mar) {
			mar.render(g);
		}
      
		if (!manobrando) renderizarAcessoAoMar(g);

		// RENDERIZA A HOTBAR POR CIMA DE TODOS O CENARIO
		renderizarInterface(g);
	}



	private void desenharFundoDoMar(Graphics g) {
		int fim = getLarguraCenario();
		g.setColor(new Color(0x1d6580));
		g.fillRect(INICIO_PONTE, SUPERFICIE, fim - INICIO_PONTE, PROFUNDIDADE - SUPERFICIE + 55);
		g.setColor(new Color(0x19566d));
		g.fillRect(INICIO_PONTE, 383, fim - INICIO_PONTE, PROFUNDIDADE - 383 + 55);
		g.setColor(new Color(0x174859));
		g.fillRect(INICIO_PONTE, 447, fim - INICIO_PONTE, PROFUNDIDADE - 447 + 55);
		g.drawImage(terrenoSubmerso, INICIO_PONTE, PISO_PONTE - 9, null);
	}

	private static BufferedImage criarTerrenoSubmerso(BufferedImage areia) {
		int topo = PISO_PONTE - 9;
		int base = PROFUNDIDADE + 55;
		var terreno = new Polygon();
		for (Point ponto : RELEVO) terreno.addPoint(ponto.x, ponto.y - 9);
		terreno.addPoint(LARGURA_PIER, base);
		terreno.addPoint(INICIO_PONTE, base);
		var imagem = new BufferedImage(LARGURA_PIER - INICIO_PONTE, base - topo, BufferedImage.TYPE_INT_ARGB);
		Graphics2D chao = imagem.createGraphics();
		try {
			chao.translate(-INICIO_PONTE, -topo);
			chao.clip(terreno);
			CostaPontaDePedra.texturizarTerreno(chao, areia, terreno, INICIO_PONTE, LARGURA_PIER, topo, base);
			chao.setColor(new Color(0x6332576b, true));
			chao.fillRect(INICIO_PONTE, SUPERFICIE, LARGURA_PIER - INICIO_PONTE, base - SUPERFICIE);
		} finally {
			chao.dispose();
		}
		return imagem;
	}

	private void renderizarAcessoAoMar(Graphics g) {
		Rectangle corpo = player.getHitbox();
		int centro = (int) corpo.getCenterX();
		if (nadando && corpo.getMaxY() <= PE_FLUTUANDO + 10) {
			if (podeSubirNoBarco(centro))
				CenarioDoAbrigo.placa(g, "W / ↑  Subir no barco", centro, SUPERFICIE - 86);
			else if (podeDescerDaPonte(centro))
				CenarioDoAbrigo.placa(g, "W / ↑  Subir no píer", centro, SUPERFICIE - 86);
		} else if (estaPisandoNaPonte(player) && podeDescerDaPonte(centro)
				&& !pertoDoAcesso(player, ACESSO_ABRIGO) && !pertoDoAcesso(player, ACESSO_FLORESTA)) {
			CenarioDoAbrigo.placa(g, "S / ↓ + K  Descer para o mar", centro, PISO_PONTE - 72);
		}
	}

    // APONTA PARA OS OBJETOS RESTAURADOS, NÃO PARA OS OBJETOS INICIAIS.
    @Override protected void atualizarReferenciasSave() {
        ponte = null;
        barco = null;
        for (Objeto objeto : objetos) {
            if (objeto instanceof Ponte p) ponte = p;
            if (objeto instanceof Barco b) barco = b;
        }
    }

}
