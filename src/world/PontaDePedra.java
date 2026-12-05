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
import plataformas.Plataforma;
import objetos.Objeto;
import objetos.Pedra;
import tiles.GroundTile;
import tiles.Tile;
public class PontaDePedra extends SceneRecursos {
	private static final int ACESSO_ROCHA_X = 112;
	private static final int PISO = 295;

	public List<Objeto> objeto = objetos;
	private BufferedImage praiaPequena;

	// POSIÇÃO ONDE O PLAYER APARECE QUANDO ENTRA A NA PRAIA
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 235;
	// GUARDA OS SPRITES DE AREIA DO CHÃO.
	private final List<Tile> tilesAreia = new ArrayList<>();

	public PontaDePedra(Player player, Hotbar hotbar) {

		super(player, hotbar);
		configurarLarguraCenario(2400);
		this.player = player;
		this.praiaPequena = new Spritsheet("/res/praia_pequena.png").getSprite(0, 0, 416, 160);
		plataformas = new ArrayList<>();
		plataformas.add(new Plataforma(-MARGEM_CHAO, PISO, getLarguraCenario() + MARGEM_CHAO, 16));
		renovarPedras();
		
		// USA O MESMO SPRITE DE AREIA DA PRAIA PEQUENA.
		Spritsheet folhaChao = new Spritsheet("/res/Spritesheetudo1.0.png");

		BufferedImage areia = folhaChao.getSprite(32, 192, 16, 32);

		// USA A LARGURA REAL DO SPRITE NA ESCALA DO MUNDO.
		int larguraTile = (int) (areia.getWidth() * Game.WORLD_SCALE);

		// MANTÉM O MESMO AJUSTE VISUAL DA PRAIA PEQUENA:
		// O SPRITE COMEÇA 9 PIXELS ACIMA DA COLISÃO DO CHÃO.
		int areiaY = PISO - 9;

		// PREENCHE TODA A LARGURA DO CENÁRIO.
		for (int x = 0; x < getLarguraCenario(); x += larguraTile) {
		    tilesAreia.add(new GroundTile(x, areiaY, areia));
		    tilesAreia.add(new GroundTile(x, areiaY + (int) (32 * Game.WORLD_SCALE),
		            areia.getSubimage(0, 16, 16, 16)));
		    tilesAreia.add(new tiles.AguaFundo(x, areiaY + (int) (32 * Game.WORLD_SCALE),
		            folhaChao.getSprite(0, 208, 16, 16)));
		}

	}

	// Renova somente os recursos naturais; construções e cargas permanecem no cenário.
	public void renovarPedras() {
		objetos.removeIf(obj -> obj instanceof Pedra && !player.transportaObjeto(obj));
		var sorteio = java.util.concurrent.ThreadLocalRandom.current();
		List<Pedra.Veio> veios = new ArrayList<>();
		for (Pedra.Veio veio : Pedra.Veio.values()) {
			int quantidade = sorteio.nextInt(4, 9);
			for (int i = 0; i < quantidade; i++) veios.add(veio);
		}
		java.util.Collections.shuffle(veios);
		List<Integer> posicoes = new ArrayList<>();
		// Mantém a entrada livre e espaça as pedras para permitir a exploração.
		for (int x = 224; x < getLarguraCenario() - 96; x += 64)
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
	}

	@Override
	public boolean temPortaEmContato(Player jogador) {
		return CenarioDoAbrigo.perto(jogador, ACESSO_ROCHA_X, PISO, 34) || super.temPortaEmContato(jogador);
	}

	@Override
	public boolean interagirPorta(Player jogador) {
		if (CenarioDoAbrigo.perto(jogador, ACESSO_ROCHA_X, PISO, 34) && CenarioDoAbrigo.podeInteragir(jogador))
			return Game.sceneManager.getPassagemEntreIlhas().entrarDaPonta(jogador);
		return super.interagirPorta(jogador);
	}

	boolean voltarDaPassagem(Player jogador) {
		if (!CenarioDoAbrigo.viajar(jogador, this, ACESSO_ROCHA_X + 48, PISO, true)) return false;
		jogador.direcaoAtual = jogador.direita;
		return true;
	}

	// METODO ENTRADA NO CENARIO PONTA DE PEDRA
	public void entradaPontaDePedra() {

		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);

		// PLAYER OLHANDO PARA DIREITA
		player.direcaoAtual = player.direita;

	}

	@Override
	public void render(Graphics g) {
		iniciarCamera2D(g, player);

		renderizarFundo(g, praiaPequena);
		renderizarAstros(g, 130);
		// POR ENQUANTO APENAS UM FUNDO DE TESTE
//		g.setColor(Color.GRAY);
//		g.fillRect(0, 0, Game.WIDTH, Game.HEIGHT);

		// DESENHA A AREIA ANTES DAS CONSTRUÇÕES, OBJETOS E JOGADOR.
		for (Tile tile : tilesAreia) {
		    tile.render(g);
		}

		EntradaNaRocha.desenhar(g, ACESSO_ROCHA_X, PISO);

		renderizarConstrucoes(g);

		// DESENHA OS OBJETOS NO MUNDO ANTES DO JOGADOR.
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



		for (objetos.EfeitoImpacto efeito : efeitosImpacto)
			efeito.render(g);
		// A ESCADA JÁ É DESENHADA NO OMBRO PELO PLAYER.
		// IMPEDE QUE ELA TAMBÉM APAREÇA NA POSIÇÃO ANTIGA DO CENÁRIO.
		player.renderObjetoNasMaos(g);
		

		// REDENRIZA A HOTBAR
		renderizarInterface(g);
	}

}
