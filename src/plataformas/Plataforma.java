package plataformas;

import java.awt.Color;
import java.awt.Graphics;

// PLATAFORMA SOLIDA
public class Plataforma {

	// VARIAVEIS
	protected int x, y, width, height;
	
	// CONTRUTOR
	public Plataforma(int x, int y, int width, int height) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
	}

	public int alturaEm(int x) {
		return getY();
	}
	
	
	// RENDERIZA AS PLATAFORMA 
	public void render(Graphics g) {
		
		g.setColor(Color.GREEN);
		g.drawRect(x, y, width, height);
		
	}
	
	// METODOS ACESSORES GET AND SET
		public int getX() {
			return x;
		}
		
		public int getY() {
			return y;
		}
		
		public int getWidth() {
			return width;
		}
		
		public int getHeight() {
			return height;
		}
				
		public void setY(int y) {
			this.y = y;
		}
	
}
