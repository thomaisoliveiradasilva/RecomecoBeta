package world;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import entidades.Entity;
import entidades.Player;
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
import tiles.GroundTile;
import tiles.Rio;
import tiles.Tile;

public class ForestBambu extends SceneRecursos {

	// POSIÇÃO DO PLAYER NA FLORESTA DOS BAMBUS
	public final int PLAYER_ENTRADA_X = 10;
	public final int PLAYER_ENTRADA_Y = 235;
	
	public List<Entity> entidades; // LISTA DE ENTIDADES
	public List<Tile> tiles; // LISTA DE TILES
	public List<Rio> rios; // LISTA DE TILES DO RIO
	
	public static Spritsheet sprite; // SPRITES DO JOGO
	public static BufferedImage background; // BACKGROUND
	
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
        tiles = new ArrayList<>();
        rios = new ArrayList<>();
        plataformas = new ArrayList<>();
        
        sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        background = new Spritsheet("/res/backgroundBambu1.0.png").getSprite(0,0,160, 128);
        
        // ADICIONANDO AS PLATAFORMAS
        plataformas.add(new Plataforma(-MARGEM_CHAO, 295, getLarguraCenario() + MARGEM_CHAO, 16));
        
        // ADICIONANDO TILE   
        int TILE_WORLD_SIZE = (int) (Game.TILE_SIZE * Game.WORLD_SCALE);
        
        for(int i = 0; i < getLarguraCenario() / TILE_WORLD_SIZE + 1; i++) {
        	
        	tiles.add(new GroundTile(i * TILE_WORLD_SIZE, 276, sprite.getSprite(64, 160, 16, 32)));// TILE CHAO
        	rios.add(new Rio(i * TILE_WORLD_SIZE, 307, sprite.getSprite(80, 192, 16, 16))); // TILE RIO
        	
        }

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

     // A PLATAFORMA ESTÁ EM Y 295.
     // OS ÍCONES TÊM 32 PIXELS DE ALTURA COM A ESCALA ATUAL.
     // PORTANTO, 295 MENOS 32 POSICIONA OS ITENS SOBRE O CHÃO.
     int itemY = 295 - (int) (16 * Game.WORLD_SCALE);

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
	public void render(Graphics g) {
		iniciarCamera2D(g, player);
		
		// BACKGROUND DO CENARIO BAMBU
        renderizarFundo(g,background);
        renderizarAstros(g, 130);

        // DESENHA TODOS OS TILES 
        for(Tile tile : tiles) {
        	tile.render(g);
        }
        
        renderizarConstrucoes(g);
         
        // RIO
        for(Rio rio : rios) {
        	rio.render(g);
        }
         
        // PLATAFORMA 
//        for(Plataforma plataforma : plataformas) {
//        	plataforma.render(g);
//        }
        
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
