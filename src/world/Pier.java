package world;

import java.awt.Graphics;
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
		configurarLarguraCenario(1200);
		plataformas = new ArrayList<>();
        objetos = new ArrayList<>();
		mar = new ArrayList<>();
		tiles = new ArrayList<>();

		// CRIANDO OS OBJETOS PARA ADICIONAR AS IMAGEMS DO BACKGROUND E CENARIO 
		sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
		backgroundPier = new Spritsheet("/res/backgroundPier.png").getSprite(0, 0, 416, 160);
		
		plataformas.add(new Plataforma(-MARGEM_CHAO, 285, 774 + MARGEM_CHAO, 16));
		ponte = new Ponte(550,252,112, 48,sprite.getSprite(256, 224, 112, 64)); // ADICIONANDO PONTE
		barco = new Barco(775, 120, 112, 49, sprite.getSprite(400,112,208,112)); // ADICONA BARCO 
		
        objetos.add(ponte);
        objetos.add(barco);

		int TILE_WORLD_SIZE = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);
		
		// TILES DO CHAO DO JOGO 
		for(int i = 0; i < getLarguraCenario() / TILE_WORLD_SIZE + 1; i++) {
			
			tiles.add(new GroundTile(i * TILE_WORLD_SIZE - 664, 276, sprite.getSprite(32, 192,  16,  32))); // AREIA
			tiles.add(new GroundTile(i * TILE_WORLD_SIZE - 664, 340, sprite.getSprite(32, 208, 16, 16)));
			mar.add(new tiles.AguaFundo(i * TILE_WORLD_SIZE - 664, 340, sprite.getSprite(0, 208, 16, 16)));
			mar.add(new tiles.Mar(i * TILE_WORLD_SIZE, 307, sprite.getSprite(0, 208, 16, 16)));
			
		}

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
		
		// PLATAFORMA 
//		for(Plataforma plataforma : plataformas) {
//			plataforma.render(g);
//		}

		for(Tile tile : tiles) {
			tile.render(g);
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
		if (!manobrando) player.render(g);
		if (!manobrando && barco != null && barco.getPontoAtracado() == null) {
			barco.renderizarCamada(g, true);
		}
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);

		if (!manobrando) player.renderObjetoNasMaos(g);
		for (objetos.EfeitoImpacto efeito : efeitosImpacto) {
			efeito.render(g);
		}


		for(Rio mar : mar) {
			mar.render(g);
		}
      
		// RENDERIZA A HOTBAR POR CIMA DE TODOS O CENARIO
		renderizarInterface(g);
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
