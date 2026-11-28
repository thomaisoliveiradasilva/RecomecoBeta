package objetos;

import java.awt.image.BufferedImage;

// BAMBU
public class Bambu extends Objeto{

	public Bambu(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DE HITBOX
		configurarHitbox(7, 320, 17, 32*3);
		configurarDestruicao(Material.MADEIRA, 15, 1, -1, -1);
		
	}

}
