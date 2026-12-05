package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Entity;
import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import itens.materiais.ItemCarvao;
import itens.materiais.ItemPedra;
import main.Game;
import objetos.Balde;
import objetos.Bambu;
import objetos.Caixa;
import objetos.EfeitoImpacto;
import objetos.Objeto;
import objetos.Pedra;
import objetos.Poco;
import plataformas.Plataforma;

public class ForestBambu extends SceneRecursos {
	static final BufferedImage ARTE = carregarFundo();
	private static final int PORTA_FUNDO_X = 932;
	private static final int PISO_ANTERIOR = 295;
	private static final int DESLOCAMENTO_Y = 72;
	private static final int PISO = PISO_ANTERIOR + DESLOCAMENTO_Y;
	private static final int LARGURA_ARTE = (int) (ARTE.getWidth() * Game.WORLD_SCALE);
	private static final int ALTURA_ARTE = (int) (ARTE.getHeight() * Game.WORLD_SCALE);
	private static final int TOPO_REFERENCIA = PISO_ANTERIOR - (int) (160 * Game.WORLD_SCALE);
	private static final int TOPO_ARTE = TOPO_REFERENCIA + DESLOCAMENTO_Y - 8;
	private static final Color COR_FUNDO = new Color(ARTE.getRGB(0, 0));
	private static final int TOPO_CHAO = PISO - (int) (3 * Game.WORLD_SCALE);
	private static final int MARGEM_RIO = PISO + (int) (6 * Game.WORLD_SCALE);
	private final BufferedImage terra;
	private final BufferedImage rio;

	// POSIÇÃO DO PLAYER NA FLORESTA DOS BAMBUS
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 235 + DESLOCAMENTO_Y;
	
	public List<Entity> entidades; // LISTA DE ENTIDADES
	
	public static Spritsheet sprite; // SPRITES DO JOGO
	
    public static Bambu b1,b2,b3; // BAMBUS COLETAVEIS
    public static Caixa caixa; // CAIXA
    public static Balde balde; // BALDE;
    public static Poco poco; // POÇO;
    public static Pedra pedra; // PEDRA
    
    public static BufferedImage b4; // BAMBUS BACKGROUND
    public static BufferedImage chao; // TILES DOO CHAO

    // CONTRUTOR
	public ForestBambu(Player player, Hotbar hotbar) {
		
		super(player, hotbar);
		
		// CRIAÇÃO DOS OBJETOS PARA SEREM COLOCADOS NO CENARIO
        entidades = new ArrayList<Entity>();
        objetos = new ArrayList<>();
        plataformas = new ArrayList<>();
        
        sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        terra = sprite.getSprite(64, 160, 16, 32);
        rio = sprite.getSprite(80, 192, 16, 16);
        configurarLarguraCenario(LARGURA_ARTE);
        plataformas.add(new Plataforma(-MARGEM_CHAO, PISO, getLarguraCenario() + MARGEM_CHAO, 16));

        // BAMBU BACKGROUND
        
        // ARVORES DROPAO BAMBU
        // BAMBUS
        b1 = new Bambu(345, -120, 16, 192,sprite.getSprite(368, 80, 16, 208)); // BAMBU 1
        b2 = new Bambu(480, -120, 16, 192,sprite.getSprite(368, 80,  16, 208 )); // BAMBU 2 
        b3 = new Bambu(50,  -120, 16, 192,sprite.getSprite(368, 80, 16, 208)); // BAMBU 3
        
        // PEDRAS
        pedra = new Pedra(88,264,16,16,sprite.getSprite(16, 448, 16, 16)); // PEDRA 1
        
        // OBJETOS 
        caixa = new Caixa(298,264,16,16,sprite.getSprite(16, 416 , 16, 16)); 
        balde = new Balde(120,264,16,16,sprite.getSprite(112, 176, 16, 16));
        poco = new Poco(168,264,64,16,sprite.getSprite(192, 240,  64, 16));
        
        // ADICIONANDO OS BOJETOS NO CENARIO 
        objetos.add(poco);
        objetos.add(b1);
        objetos.add(b2);
        objetos.add(b3); // BACKGROUND
        objetos.add(pedra);
        objetos.add(caixa);
        objetos.add(balde); 
        
     // OS OBJETOS JÁ NASCEM APOIADOS NO CHÃO.
        int alturaChao = plataformas.get(0).getY();

        for (Objeto objeto : objetos) {
            java.awt.Rectangle hitbox = objeto.getHitbox();

            int deslocamentoY = hitbox.y - objeto.getY();

            objeto.setY(
                    alturaChao - deslocamentoY - hitbox.height
            );

            objeto.vy = 0;
        }
        adicionarBambusExtras();

     int itemY = PISO - (int) (16 * Game.WORLD_SCALE);

     // CADA INSTÂNCIA REPRESENTA UMA UNIDADE DO RECURSO.
     coletorItens.adicionar(new ItemPedra(380-16, itemY));
     coletorItens.adicionar(new ItemPedra(380-32, itemY));
     coletorItens.adicionar(new ItemPedra(10, itemY));
     coletorItens.adicionar(new ItemPedra(13, itemY));
     coletorItens.adicionar(new ItemPedra(14, itemY));
     coletorItens.adicionar(new ItemPedra(15, itemY));
     coletorItens.adicionar(new ItemPedra(16, itemY));
     
     // CARVAO
     coletorItens.adicionar(new ItemCarvao(20, itemY));
     coletorItens.adicionar(new ItemCarvao(21, itemY));
     coletorItens.adicionar(new ItemCarvao(22, itemY));
     coletorItens.adicionar(new ItemCarvao(23, itemY));
     coletorItens.adicionar(new ItemCarvao(24, itemY));
     coletorItens.adicionar(new ItemCarvao(25, itemY));
     
     // MADERIA
     coletorItens.adicionar(new items.ItemColetavel(460, itemY, items.TipoItem.MADEIRA_FINA));

	}

	private static BufferedImage carregarFundo() {
		var original = new Spritsheet("/res/backgroundBambu1.0.png").spritsheet;
		var realce = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < original.getHeight(); y++) {
			for (int x = 0; x < original.getWidth(); x++) {
				int pixel = original.getRGB(x, y);
				int cor = switch (pixel & 0xffffff) {
					case 0x5c612f -> 0x99943c;
					case 0x514e11 -> 0xc1a641;
					default -> pixel & 0xffffff;
				};
				realce.setRGB(x, y, (pixel & 0xff000000) | cor);
			}
		}
		return realce;
	}

	private void adicionarBambusExtras() {
		var arteBambu = sprite.getSprite(368, 80, 16, 208);
		for (int x : new int[] {574, 665, 758, 850}) {
			var bambu = new Bambu(x, 0, 16, 192, arteBambu);
			bambu.setY(PISO - (int) bambu.getHitbox().getMaxY());
			objetos.add(bambu);
		}
	}

	@Override
	public boolean temPortaEmContato(Player jogador) {
		return CenarioDoAbrigo.perto(jogador, PORTA_FUNDO_X, PISO, 32) || super.temPortaEmContato(jogador);
	}

	@Override
	public boolean interagirPorta(Player jogador) {
		if (CenarioDoAbrigo.perto(jogador, PORTA_FUNDO_X, PISO, 32) && CenarioDoAbrigo.podeInteragir(jogador)) {
			return Game.sceneManager.getBambuzalProfundo().entrar(jogador);
		}
		return super.interagirPorta(jogador);
	}

	boolean voltarDoFundo(Player jogador) {
		if (!CenarioDoAbrigo.viajar(jogador, this, PORTA_FUNDO_X - 38, PISO, true)) return false;
		jogador.direcaoAtual = jogador.esquerda;
		return true;
	}
	
	// METODO QUE PERMITE ENTRAR NA FLORESTA
	public void entrarNaFlorestaBambu() {
		
		player.setX(PLAYER_ENTRADA_X);
		player.setY(PLAYER_ENTRADA_Y);
		
		player.direcaoAtual = player.direita;
	}
	
	// METODO QUE VERIFCA A COLIÇÃO DOS OBJETOS COM O PLAYER
	public boolean colidiu(Entity a, Entity b ) {
		
		return  a.getX() < b.getX() + b.getWidth() && 
				a.getX() + a.getWidth() > b.getX() &&
				a.getY() < b.getY() + b.getHeight() &&
				a.getY() + a.getHeight() > b.getY();
	}

	@Override
	public List<Entity> getEntidadesConstrucao() {
		return entidades;
	}

	@Override
	protected boolean centralizarCenarioEstreito() {
		return true;
	}

	@Override
	protected int getLimiteInferiorVisivel() {
		return TOPO_REFERENCIA + ALTURA_ARTE;
	}

	@Override
	public int getLimiteSuperiorVisivel() {
		return Math.min(TOPO_REFERENCIA, (int) Math.floor(getLimiteInferiorVisivel() - Game.CANVASHEIGHT / getZoom()));
	}

	@Override
	public int getLimiteInferiorConstrucao() {
		return PISO;
	}

	void renderizarCenario(Graphics g) {
		preencherFundoDaCamera(g, COR_FUNDO);
		int topoVisivel = (int) Math.floor(getCameraRenderY());
		if (topoVisivel < TOPO_ARTE) {
			SpritePixel.desenhar(g, ARTE, 0, topoVisivel, LARGURA_ARTE, TOPO_ARTE,
					0, 0, ARTE.getWidth(), 1, null);
		}
		SpritePixel.desenhar(g, ARTE, 0, TOPO_ARTE, LARGURA_ARTE, ALTURA_ARTE, null);

		int larguraTile = (int) (terra.getWidth() * Game.WORLD_SCALE);
		int alturaTerra = (int) (terra.getHeight() * Game.WORLD_SCALE);
		int alturaRio = (int) (rio.getHeight() * Game.WORLD_SCALE);
		int fimMargem = MARGEM_RIO + alturaRio;
		int base = getLimiteInferiorVisivel();
		Graphics terreno = g.create(0, TOPO_CHAO, LARGURA_ARTE, base - TOPO_CHAO);
		try {
			terreno.translate(0, -TOPO_CHAO);
			for (int x = 0; x < LARGURA_ARTE; x += larguraTile) {
				SpritePixel.desenhar(terreno, terra, x, TOPO_CHAO, larguraTile, alturaTerra, null);
				SpritePixel.desenhar(terreno, rio, x, MARGEM_RIO, larguraTile, alturaRio, null);
				if (fimMargem < base) {
					SpritePixel.desenhar(terreno, rio, x, fimMargem, x + larguraTile, base,
							0, rio.getHeight() - 1, rio.getWidth(), rio.getHeight(), null);
				}
			}
		} finally {
			terreno.dispose();
		}
	}

	@Override
	public void render(Graphics g) {
		iniciarCamera2D(g, player);
		renderizarCenario(g);
        renderizarConstrucoes(g);
		BambuzalProfundo.desenharPorta(g, PORTA_FUNDO_X, PISO);
        
        // USA A MESMA SEPARAÇÃO DE OBJETOS E CARROÇAS DAS PRAIAS.
        renderizarObjetos(g);
        renderizarCarrocasAtras(g);

        // RENDERIZA TODAS AS ENTIDADES
        for(int i = 0; i < entidades.size(); i++) {
            Entity entidade = entidades.get(i);
            entidade.render(g);
        }
        
        // JOGADOR GRANDE 2D
        // Ordem visual: carroças, escadas e jogador com sua carga.
        renderizarEscadasProntas(g);

        player.renderTroncos(g);
        renderizarItensNoChao(g);
		player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);

        

		for (EfeitoImpacto efeito : efeitosImpacto) efeito.render(g);

        // RENDERIZA A HITBOX PAR TESTE
//        player.renderDebug(g);
//        balde.renderDebug(g);
//        pedra.renderDebug(g);
//        caixa.renderDebug(g);
//          b1.renderDebug(g);
//          b2.renderDebug(g);
//          b3.renderDebug(g);
        
        // OBJETO SENDO PEGADO OU SEGURADO
        player.renderObjetoNasMaos(g);
     
        // RENDERIZA O HOTBAR POR CIMA DE TODO O CENARIO 
        renderizarInterface(g);
	}



    @Override public void salvarEstadoMundo(save.DadosSave dados, String chave) {
        super.salvarEstadoMundo(dados, chave);
        dados.inteiro(chave + ".alturaPiso", PISO);
        dados.logico(chave + ".bambusExtras", true);
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave dados, String chave, save.ContextoMundo contexto) {
        String chavePiso = chave + ".alturaPiso";
        int pisoSalvo = dados.contem(chavePiso) ? dados.intervalo(chavePiso, 0, 10000) : PISO_ANTERIOR;
        int deslocamento = PISO - pisoSalvo;
        Runnable restaurar = prepararPosicoesDoSave(dados, chave, contexto, deslocamento);
        if (dados.contem(chave + ".bambusExtras")) return restaurar;
        return () -> {
            restaurar.run();
            adicionarBambusExtras();
        };
    }

    private Runnable prepararPosicoesDoSave(save.DadosSave dados, String chave, save.ContextoMundo contexto, int deslocamento) {
        if (deslocamento == 0) return super.prepararEstadoMundo(dados, chave, contexto);
        var propriedades = dados.copiarPropriedades();
        var ajustados = new save.DadosSave(propriedades);
        var posicaoDaCena = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(chave)
                + "\\.[^.]+\\.\\d+\\.y");
        var trajetoDeItem = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(chave)
                + "\\.itens\\.\\d+\\.(inicioY|destinoY)");
        for (String campo : propriedades.stringPropertyNames()) {
            if (posicaoDaCena.matcher(campo).matches()) {
                ajustados.decimal(campo, dados.decimal(campo) + deslocamento);
            } else if (trajetoDeItem.matcher(campo).matches()) {
                ajustados.inteiro(campo, dados.inteiro(campo) + deslocamento);
            }
        }
        return super.prepararEstadoMundo(ajustados, chave, contexto);
    }

    // REMOVE REFERÊNCIAS A RECURSOS QUE JÁ NÃO EXISTEM NO SAVE.
    @Override protected void atualizarReferenciasSave() {
        b1 = b2 = b3 = null;
        pedra = null; caixa = null; balde = null; poco = null;
        for (Objeto objeto : objetos) {
            if (objeto instanceof Bambu b) {
                if (b1 == null) b1 = b; else if (b2 == null) b2 = b; else if (b3 == null) b3 = b;
            }
            if (objeto instanceof Pedra p) pedra = p;
            if (objeto instanceof Caixa c) caixa = c;
            if (objeto instanceof Balde b) balde = b;
            if (objeto instanceof Poco p) poco = p;
        }
    }

}
