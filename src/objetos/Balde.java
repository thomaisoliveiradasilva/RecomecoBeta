package objetos;

import java.awt.image.BufferedImage;

// BALDE
public class Balde extends Objeto{

	// CONTRUTOR
	public Balde(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DA HITBOX	
		configurarHitbox(2, 0, 28, 32);
		
		
	}

}
