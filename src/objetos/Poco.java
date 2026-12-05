package objetos;

import java.awt.image.BufferedImage;

public class Poco extends Objeto{
	private static final int TOPO_HITBOX = 5;
	private static final int LARGURA_HITBOX = 24;

	public Poco(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		alinharHitboxAoSprite();
	}

	private int alturaVisual() {
		return (int) (sprite.getHeight() * main.Game.WORLD_SCALE);
	}

	private void alinharHitboxAoSprite() {
		configurarHitbox(0, TOPO_HITBOX, LARGURA_HITBOX, alturaVisual() - TOPO_HITBOX);
	}

	@Override
	public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena, save.ContextoMundo contexto) {
		super.carregarEstado(dados, chave, cena, contexto);
		y += hitboxOffsetY + hitboxHeight - alturaVisual();
		alinharHitboxAoSprite();
	}
}
