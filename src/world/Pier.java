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
	private static final BufferedImage VOVO = new Spritsheet("/res/Npcs/vovo.png").spritsheet;
	private static final int VOVO_X = 375;
	private static final int VOVO_PES = 285;

	private boolean pertoDaVovo(Player jogador) {
		java.awt.Rectangle corpo = jogador.getHitbox();
		return Math.abs(corpo.getCenterX() - (VOVO_X + 15)) <= 35
				&& Math.abs(corpo.getMaxY() - VOVO_PES) <= 8;
	}

	public boolean interagirVovo(Player jogador, inventario.InventoryMenu menu) {
		return pertoDaVovo(jogador) && !jogador.segurando && !jogador.temTransporteTroncos()
				&& !jogador.estaPuxandoCarroca() && !jogador.estaUsandoFerramenta()
				&& !jogador.pegando && !jogador.pegandoItem && !jogador.colocando && menu.abrirLojaVovo();
	}

	private void renderizarVovo(Graphics g) {
		g.drawImage(VOVO, VOVO_X, VOVO_PES - 70, 30, 70, null);
		if (pertoDaVovo(player) && (Game.inventoryMenuAtivo == null || !Game.inventoryMenuAtivo.estaAberto())) {
			Graphics textoNpc = g.create();
			try {
				textoNpc.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 10));
				String texto = "J / X  Vovó";
				int x = VOVO_X + 15 - textoNpc.getFontMetrics().stringWidth(texto) / 2;
				textoNpc.setColor(java.awt.Color.BLACK);
				textoNpc.drawString(texto, x + 1, VOVO_PES - 74);
				textoNpc.setColor(java.awt.Color.WHITE);
				textoNpc.drawString(texto, x, VOVO_PES - 75);
			} finally {
				textoNpc.dispose();
			}
		}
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
	protected boolean renderizaNaCamadaDeObjetos(Objeto objeto) {
		return objeto != ponte && objeto != barco;
	}

	@Override
	public void render(Graphics g) {
		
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
		
		renderizarConstrucoes(g);
		
		if (ponte != null) ponte.render(g);
		// PLAYER
		
        renderizarObjetos(g);
        renderizarCarrocasAtras(g);
        
        // Ordem visual: carroças, escadas e jogador com sua carga.
        renderizarEscadasProntas(g);

        player.renderTroncos(g);
		if (barco != null) barco.render(g);
		renderizarItensNoChao(g);
		renderizarVovo(g);
		player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);

		player.renderObjetoNasMaos(g);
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
