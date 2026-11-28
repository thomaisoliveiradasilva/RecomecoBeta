package construcao;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import audios.Audio;

import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;

public final class MesaMarceneiro extends MoverConstrucao {

	public static final int RECEITA_CONSTRUTOR = 7;

	public static final int MATERIAL_NECESSARIO = 50;
	public static final int GOLPES_NECESSARIOS = 5;

	public static final TipoItem MATERIAL = TipoItem.MADEIRA_FINA;

	public static final int LARGURA = (int) (48 * Game.WORLD_SCALE);

	public static final int ALTURA = (int) (32 * Game.WORLD_SCALE);

	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");

	// Imagem transparente do projeto.
	private static final BufferedImage PROJETO = FOLHA.getSprite(416, 384, 48, 32);

	// Imagem da bancada construída.
	private static final BufferedImage PRONTA = FOLHA.getSprite(416, 416, 48, 32);


	private int materiaisRecebidos;
	private int golpesRecebidos;

	public static BufferedImage getPrevia() {
        return PRONTA;
    }

    public MesaMarceneiro(int x, int y) {
		super(x, y, LARGURA, ALTURA, PROJETO);

		configurarHitbox(0, 0, LARGURA, ALTURA);
	}

	public boolean estaPronta() {
		return golpesRecebidos == GOLPES_NECESSARIOS;
	}

	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
		if (tipo != MATERIAL) {
			return -1;
		}

		return Math.max(0, custoMaterial(MATERIAL, MATERIAL_NECESSARIO) - materiaisRecebidos);
	}

	public void receberMateriais(ColetorItens coletor) {
		int faltando = getQuantidadeFaltante(MATERIAL);

		if (faltando <= 0) {
			return;
		}

		int recebidos = coletor.entregarMateriais(getHitbox(), MATERIAL, faltando);

		if (recebidos <= 0) {
			return;
		}

		materiaisRecebidos += recebidos;

		Audio.tocarConfirmarMaterial();
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		return ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA
				&& materiaisRecebidos == custoMaterial(MATERIAL, MATERIAL_NECESSARIO) && !estaPronta();
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta)) {
			return false;
		}

		golpesRecebidos++;

		iniciarTremor();
		Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

		if (estaPronta()) {
			sprite = PRONTA;

			Audio.tocarConstrucaoConcluida();
		}

		return true;
	}

	@Override
	public void render(Graphics g) {
		g.drawImage(sprite, getX() + getDeslocamentoTremor(), getY(), LARGURA, ALTURA, null);
	}

	public void renderIndicador(Graphics g) {
		if (estaPronta()) {
			return;
		}

		boolean recebendo = materiaisRecebidos < custoMaterial(MATERIAL, MATERIAL_NECESSARIO);

		TipoItem icone = recebendo ? MATERIAL : TipoItem.MARRETA;

		String texto = recebendo ? materiaisRecebidos + "/" + custoMaterial(MATERIAL, MATERIAL_NECESSARIO)
				: golpesRecebidos + "/" + GOLPES_NECESSARIOS;

		int larguraIndicador = 72;

		int ix = getX() + (LARGURA - larguraIndicador) / 2;
		int iy = getY() - 38;

		Graphics desenho = g.create();

		try {
 
			desenho.drawImage(icone.getSprite(), ix + 4, iy + 5, 16, 16, null);

			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));

			int textoX = ix + 23 + (47 - desenho.getFontMetrics().stringWidth(texto)) / 2;

			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, textoX + 1, iy + 22);

			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, textoX, iy + 21);

		} finally {
			desenho.dispose();
		}
	}

	@Override
	public void salvarEstado(save.DadosSave dados, String chave) {
		super.salvarEstado(dados, chave);

		dados.inteiro(chave + ".materiaisRecebidos", materiaisRecebidos);

		dados.inteiro(chave + ".golpesRecebidos", golpesRecebidos);
	}

	@Override
	public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena, save.ContextoMundo contexto) {

		super.carregarEstado(dados, chave, cena, contexto);

		materiaisRecebidos = dados.intervalo(chave + ".materiaisRecebidos", 0, custoMaterial(MATERIAL, MATERIAL_NECESSARIO));

		golpesRecebidos = dados.intervalo(chave + ".golpesRecebidos", 0, GOLPES_NECESSARIOS);

		if (materiaisRecebidos < custoMaterial(MATERIAL, MATERIAL_NECESSARIO) && golpesRecebidos != 0) {

			throw new IllegalArgumentException("Progresso da bancada do marceneiro inconsistente.");
		}

		sprite = estaPronta() ? PRONTA : PROJETO;
	}
}
