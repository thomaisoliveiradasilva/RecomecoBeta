package tiles;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import main.Game;

// TILES DO JOGO
public class Tile {

	// VARIAVEIS
	protected int x, y;
	protected int width, height;
	protected BufferedImage sprite;
	
	// CONSTRUTOR
	public Tile (int x, int y, BufferedImage sprite) {
		
		this.x = x;
		this.y = y;
		this.sprite = sprite;
		
		if(sprite != null) {
			this.width = sprite.getWidth();
			this.height = sprite.getHeight();
		}
		
	}
	
	// RENDERIZA OS TILES 
	public void render(Graphics g) {
		
		if(sprite == null) {
			return;
		}
		
		int largura = (int) (sprite.getWidth() * Game.WORLD_SCALE);
		int altura = (int) (sprite.getHeight() * Game.WORLD_SCALE);
		
		if (g.hitClip(x, y, largura, altura)) {
			g.drawImage(sprite, x, y, largura, altura, null);
		}
		
	}
	
}
