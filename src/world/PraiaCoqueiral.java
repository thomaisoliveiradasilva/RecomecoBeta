package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Objeto;
import objetos.Pedra;
import objetos.EfeitoImpacto;
import objetos.arvores.ArvoreQuadrada;
import objetos.arvores.Toco;
import plataformas.Plataforma;
import tiles.GroundTile;
import tiles.Rio;
import tiles.Tile;

public class PraiaCoqueiral extends SceneRecursos {

	public List<Tile> tiles;
	public List<Rio> mar;

	// POSIÇÃO ONDE O PLAYER APARECE QUANDO ENTRA A NA PRAIA
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 225;

	public Spritsheet sprite;
	public BufferedImage backgroundPraiaPequena;

	// CONTRUTOR
	public PraiaCoqueiral(Player player, Hotbar hotbar) {

		super(player, hotbar);
		configurarLarguraCenario(3840);
		this.player = player;
		plataformas = new ArrayList<>();
		objetos = new ArrayList<>();
		mar = new ArrayList<>();
		tiles = new ArrayList<>();

		sprite = new Spritsheet("/res/Spritesheetudo1.0.png");// TODOS OS SPRITES DO JOGO
		backgroundPraiaPequena = new Spritsheet("/res/praia_pequena.png").getSprite(0, 0, 416, 160); // BACKGROUND

		plataformas.add(new Plataforma(-MARGEM_CHAO, 285, getLarguraCenario() + MARGEM_CHAO, 16));
		povoarRecursos(285);

		// ADICIONA TILE NO CENARIO
		int TILE_WORLD_SIZE = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);

		for (int i = 0; i < getLarguraCenario() / TILE_WORLD_SIZE + 1; i++) {

			tiles.add(new GroundTile(i * TILE_WORLD_SIZE, 276, sprite.getSprite(32, 192, 16, 32)));
			tiles.add(new GroundTile(i * TILE_WORLD_SIZE, 340, sprite.getSprite(32, 208, 16, 16)));
			mar.add(new tiles.AguaFundo(i * TILE_WORLD_SIZE, 340, sprite.getSprite(0, 208, 16, 16)));
			mar.add(new tiles.Mar(i * TILE_WORLD_SIZE, 308, sprite.getSprite(0, 208, 16, 16)));
		}
	}

	// METODO ENTRADA NA PRAIA COQUEIRAL
    public void renovarArvores() {
        objetos.removeIf(objeto -> objeto instanceof Toco
                || objeto instanceof ArvoreQuadrada arvore
                    && arvore.getEstado() != ArvoreQuadrada.Estado.EM_PE
                    && arvore.getEstado() != ArvoreQuadrada.Estado.TRONCO
                    && !player.transportaObjeto(arvore));
        for (int x = 80; x + 348 < getLarguraCenario(); x += 360) {
            final int origemX = x;
            boolean existente = objetos.stream().anyMatch(objeto -> objeto instanceof ArvoreQuadrada arvore
                    && arvore.getEstado() == ArvoreQuadrada.Estado.EM_PE && arvore.getX() == origemX);
            if (existente) continue;
            var arvore = new ArvoreQuadrada(x, 285 - 224, 160, 112, null);
            if (localLivreSobreSuperficie(arvore, player, arvore.getHitbox(), false)) objetos.add(arvore);
        }
    }

	public void entradaNaPraiaCoqueiral() {

		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);

		// PLAYER OLHANDO PARA DIREITA
		player.direcaoAtual = player.direita;

	}

	@Override
	public void render(Graphics g) {
		iniciarCamera2D(g, player);

		// POR ENQUANTO APENAS UM FUNDO DE TESTE
		renderizarFundo(g, backgroundPraiaPequena);
		renderizarAstros(g, 130);

		// DESENHA TODOS OS TILES
		for (Tile tile : tiles) {
			tile.render(g);
		}

		// RIO
		for (Rio rio : mar) {
			rio.render(g);
		}

		// PLATAFORMA
//		for(Plataforma plataforma : plataformas) {
//			plataforma.render(g);
//	 	}

		// PLAYER
		renderizarConstrucoes(g);

		renderizarObjetos(g);
		renderizarCarrocasAtras(g);       // ADICIONAR
		
		// PILHA ATRAS DO JOGADOR, COM O ROSTO E AS MAOS VISIVEIS.
        // Ordem visual: carroças, escadas e jogador com sua carga.
        renderizarEscadasProntas(g);

		player.renderTroncos(g);
		renderizarItensNoChao(g);
		player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);


		for (EfeitoImpacto efeito : efeitosImpacto)
			efeito.render(g);
		// A ESCADA JÁ É DESENHADA NO OMBRO PELO PLAYER.
		// IMPEDE QUE ELA TAMBÉM APAREÇA NA POSIÇÃO ANTIGA DO CENÁRIO.
		player.renderObjetoNasMaos(g);

		// DESENHA HOTBAR
		renderizarInterface(g);

	}

}
