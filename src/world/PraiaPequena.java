package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Player;
import main.Game;
import objetos.Objeto;
import plataformas.Plataforma;
import tiles.GroundTile;
import tiles.Rio;
import tiles.Tile;
import graficos.Spritsheet;
import inventario.Hotbar;
import objetos.arvores.ArvoreQuadrada;
import objetos.PecaMadeira;
import items.TipoItem;

public class PraiaPequena extends SceneRecursos {

	public List<Tile> tiles;

	// AGREGAÇÃO DOS TILES DO CENARIO
	public List<Rio> mar;

	// POSIÇÃO ONDE O PLAYER APARECE QUANDO ENTRA A NA PRAIA
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 225;

	public BufferedImage backgroundPraiaPequena; // BACKGROUND DO CENARIO PRAIA PEQUENA
	public Spritsheet sprite; // SPRITES DO JOGO

	// CONTRUTOR
	@Override public Runnable prepararEstadoMundo(save.DadosSave dados, String chave, save.ContextoMundo contexto) {
        var restaurar=super.prepararEstadoMundo(dados,chave,contexto);
        return () -> {
            restaurar.run();
            // Antes do aluguel a primeira entrada era a carroça de teste na praia.
            if(!dados.contem("mundo.cenas.ferroVelho.baus.quantidade") && !objetos.isEmpty()
                    && objetos.get(0) instanceof veiculos.Carroca c && c.getX()==25
                    && c.getY()==297-(int)(32*Game.WORLD_SCALE) && !c.alugada()
                    && !c.temCargaParaDesmontagem() && c.listarFilaViagem().size()==1)
                objetos.remove(0);
        };
    }

    public PraiaPequena(Player player, Hotbar hotbar) {

		// JOGADOR
		super(player, hotbar);
		configurarLarguraCenario(2400);
		espalharLixo();
		this.player = player;

		// CRIANDO OBJETOS PARA SEREM COLOCADOS NO CENARIO
		plataformas = new ArrayList<>();
		mar = new ArrayList<>();
		tiles = new ArrayList<>();

		sprite = new Spritsheet("/res/Spritesheetudo1.0.png");// TODOS OS SPRITES DO JOGO
		backgroundPraiaPequena = new Spritsheet("/res/praia_pequena.png").getSprite(0, 0, 416, 384); // BACKGROUND

		plataformas.add(new Plataforma(-MARGEM_CHAO, 285, getLarguraCenario() + MARGEM_CHAO, 16));
		

		// COLOCA A SERRA PERTO DA ENTRADA PARA TESTAR O MENU.
		int serraX = 350;
		// APOIA A BASE DA SERRA NO CHÃO, QUE ESTÁ EM Y = 285.
		int serraY = 285 - construcao.SerraCircular.ALTURA;

		// CRIA A SERRA PRONTA E REGISTRA NA LISTA DO CENÁRIO.
		adicionarSerraCircular(construcao.SerraCircular.criarProntaParaTeste(serraX, serraY));

		int longarinaX = serraX - construcao.Longarina.LARGURA; // POSICIONA A LONGARINA À ESQUERDA DA SERRA, COM 20
																// PIXELS DE ESPAÇO.
		int longarinaY = 285 - construcao.Longarina.ALTURA; // APOIA A BASE DA LONGARINA NO MESMO CHÃO DA SERRA.

		// REGISTRA A LONGARINA PRONTA NO CENÁRIO.
		adicionarLongarina(construcao.Longarina.criarProntaParaTeste(longarinaX, longarinaY));

		// POSICIONA O BAÚ À DIREITA DA SERRA COM ESPAÇO ENTRE ELES.
		int bauX = serraX + construcao.SerraCircular.LARGURA;
		int bauY = 285 - construcao.Bau.ALTURA; // APOIA A BASE DO BAÚ NO CHÃO.

		// REGISTRA UM BAÚ PRONTO E COM INVENTÁRIO VAZIO PARA TESTES.
		adicionarBau(construcao.Bau.criarProntoParaTeste(bauX, bauY));

		// ÁRVORES DEPOIS DO BAÚ, COM 500 PIXELS ENTRE AS POSIÇÕES.
		int larguraArvore = (int) (160 * Game.WORLD_SCALE);
		int alturaArvore = (int) (112 * Game.WORLD_SCALE);
		int primeiraArvoreX = bauX + construcao.Bau.LARGURA + 50;
		
		for (int x = primeiraArvoreX; x + larguraArvore <= getLarguraCenario(); x += 500) {
			objetos.add(new ArvoreQuadrada(x, 285 - alturaArvore, 160, 112, null));
		}

		// ADICIONA TILE NO CENARIO
		int TILE_WORLD_SIZE = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);

		for (int i = 0; i < getLarguraCenario() / TILE_WORLD_SIZE + 1; i++) {

			tiles.add(new GroundTile(i * TILE_WORLD_SIZE, 276, sprite.getSprite(32, 192, 16, 32)));
			// SEGUNDA FILEIRA DE AREIA COBRE A ÁREA REVELADA PELA CÂMERA.
			tiles.add(new GroundTile(i * TILE_WORLD_SIZE, 340, sprite.getSprite(32, 208, 16, 16)));
			mar.add(new tiles.AguaFundo(i * TILE_WORLD_SIZE, 340, sprite.getSprite(0, 208, 16, 16)));
			mar.add(new tiles.Mar(i * TILE_WORLD_SIZE, 308, sprite.getSprite(0, 208, 16, 16)));
		}
		
		adicionarTroncosParaTeste();
		// PEÇAS NO CHÃO PARA TESTES.
		int quantidadePorTipo = 50;
		int chaoY = 285;

		TipoItem[] tipos = {
		    TipoItem.LINHA,
		    TipoItem.TABUA,
		    TipoItem.COLUNA
		};

		// Posição horizontal de cada grupo: linhas, tábuas e colunas.
		int[] posicoesX = { 700, 850, 1000 };

		for (int grupo = 0; grupo < tipos.length; grupo++) {
		    for (int i = 0; i < quantidadePorTipo; i++) {
		        PecaMadeira peca = new PecaMadeira(
		            posicoesX[grupo], 0, tipos[grupo]
		        );

		        // O Y representa o topo: descontamos a altura
		        // para deixar a base da peça apoiada no chão.
		        peca.setY(chaoY - peca.getHeight());

		        objetos.add(peca);
		    }
		}
		
	}

	private void adicionarTroncosParaTeste() {
		objetos.arvores.ArvoreQuadrada primeiraArvore = null;

		// LOCALIZA A PRIMEIRA ÁRVORE DO CENÁRIO.
		for (Objeto obj : objetos) {
			if (obj instanceof objetos.arvores.ArvoreQuadrada arvore) {
				primeiraArvore = arvore;
				break;
			}
		}

		if (primeiraArvore == null) {
			return;
		}

		int chaoY = 285;
		int larguraTronco = (int) (130 * Game.WORLD_SCALE);

		int inicioX = Math.max(0, primeiraArvore.getHitbox().x - larguraTronco + 130);

		// QUANTIDADE DE TRONCOS PARA TESTAR.
		int quantidade = 10;

		for (int i = 0; i < quantidade; i++) {
			// CRIA UM TRONCO CARREGÁVEL APOIADO NO CHÃO.
			// CHAMA O MÉTODO PELA CLASSE PARA CRIAR UM NOVO TRONCO.
			ArvoreQuadrada tronco = ArvoreQuadrada.criarTroncoCarregavel(inicioX, chaoY);

			// ADICIONA O TRONCO AO CENÁRIO.
			objetos.add(tronco);
		}
	}

	

	// METODO ENTRADA NA PRAIA PEQUENA
	public void entradaNaPraiaPequena() {

		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);

		// PLAYER OLHANDO PARA DIREITA
		player.direcaoAtual = player.direita;

	}

	@Override
	public void render(Graphics g) {
		iniciarCamera2D(g, player);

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

		// DESENHA OS OBJETOS NO MUNDO ANTES DO JOGADOR.
		renderizarObjetos(g);


		// CARROÇA SOLTA OU DURANTE A APROXIMAÇÃO AO CABO.
		renderizarCarrocasAtras(g);
		
        // Ordem visual: carroças, escadas e jogador com sua carga.

		player.renderTroncos(g);
		player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);





		for (objetos.EfeitoImpacto efeito : efeitosImpacto)
			efeito.render(g);
		// A ESCADA JÁ É DESENHADA NO OMBRO PELO PLAYER.
		// IMPEDE QUE ELA TAMBÉM APAREÇA NA POSIÇÃO ANTIGA DO CENÁRIO.
		renderizarItensNoChao(g);
		player.renderObjetoNasMaos(g);

		// COLISION BARRA DE TESTE
		// renderizarColisoes(g);

		// DESENHA O HOTBAR
		renderizarInterface(g);

	}

}
