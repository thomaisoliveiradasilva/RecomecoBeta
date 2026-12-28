package objetos;

import java.awt.image.BufferedImage;

// PEDRA
public class Pedra extends Objeto{
	public enum Veio {
		COMUM(448, 432, null),
		FERRO(480, 464, items.TipoItem.MINERIO_FERRO),
		COBRE(512, 496, items.TipoItem.MINERIO_COBRE),
		SAL_GEMA(544, 528, items.TipoItem.SAL_GEMA),
		RUBI(items.TipoItem.RUBI),
		CARVAO(items.TipoItem.CARVAO),
		BRONZE(items.TipoItem.MINERIO_BRONZE),
		OURO(items.TipoItem.PEPITA_OURO),
		VENENITA(items.TipoItem.MINERIO_VENENITA),
		DIAMANTITA(items.TipoItem.MINERIO_DIAMANTITA),
		DRAGONICO(items.TipoItem.MINERIO_DRAGONICO);
		final int spriteY, animacaoY;
		final items.TipoItem minerio;
		Veio(items.TipoItem minerio) { this(448, 432, minerio); }
		Veio(int spriteY, int animacaoY, items.TipoItem minerio) {
			this.spriteY = spriteY; this.animacaoY = animacaoY; this.minerio = minerio;
		}
	}
	private static final graficos.Spritsheet FOLHA = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
	private final Veio veio;

	public Pedra(int x, int y, Veio veio) {
		this(x, y, 16, 16, imagens.computeIfAbsent(veio, Pedra::criarImagem), veio);
	}

	private static final java.util.Map<Veio, BufferedImage> imagens = new java.util.EnumMap<>(Veio.class);

	private static BufferedImage criarImagem(Veio veio) {
		var base = FOLHA.getSprite(16, veio.spriteY, 16, 16);
		if (veio.spriteY != Veio.COMUM.spriteY || veio.minerio == null) return base;
		var imagem = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		var g = imagem.createGraphics();
		try {
			g.drawImage(base, 0, 0, null);
			var mineral = veio.minerio.getSprite();
			g.drawImage(mineral, 3, 2, 13, 13, null);
			g.drawImage(mineral, 0, 8, 8, 8, null);
		} finally { g.dispose(); }
		return imagem;
	}

	public Pedra(int x, int y, int width, int height, BufferedImage sprite) {
		this(x, y, width, height, sprite, Veio.COMUM);
	}

	private Pedra(int x, int y, int width, int height, BufferedImage sprite, Veio veio) {
		super(x, y, width, height, sprite);
		this.veio = veio;
		
		this.animation();
		
		// CONFIGURAÇÃO DE HITBOX
		configurarHitbox(0,0,30,32);
		configurarDestruicao(Material.PEDRA, 15, 1, 64, veio.animacaoY);
		
	}

	public Veio getVeio() { return veio; }
	public items.TipoItem getMinerio() { return veio.minerio; }

	@Override
	protected double escalaVisual() {
		return veio.spriteY == Veio.COMUM.spriteY ? 1.0 : 0.875;
	}

	@Override
	public void salvarEstado(save.DadosSave dados, String chave) {
		super.salvarEstado(dados, chave);
		dados.texto(chave + ".veio", veio.name());
	}
	
	public void animation() {
		
		
		
	}

}
