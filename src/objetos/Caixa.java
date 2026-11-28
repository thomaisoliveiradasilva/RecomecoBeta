package objetos;

import java.awt.image.BufferedImage;

// CAIXA
public class Caixa extends Objeto{

	public Caixa(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DE HITBOX
		configurarHitbox(0,0,30,32);
		configurarDestruicao(Material.MADEIRA, 15, 1, 48, 400);
	}

}
