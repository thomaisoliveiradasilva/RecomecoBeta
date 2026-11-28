package objetos;

import java.awt.image.BufferedImage;

public class Poco extends Objeto{

	public Poco(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DE HITBOX
				configurarHitbox(0,5,24,32);
		
	}

}
