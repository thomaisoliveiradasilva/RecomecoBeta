package construcao;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import objetos.Objeto;

public abstract class MoverConstrucao extends Objeto {

	protected MoverConstrucao(int x, int y, int width, int height, BufferedImage sprite) {

		super(x, y, width, height, sprite);
	}

	public static final int GOLPES_DESMONTAGEM = 5;

	private boolean marcadoParaDesmontar;
	private int golpesDesmontagem;
	private int ordemNaCamada;

	public int getOrdemNaCamada() { return ordemNaCamada; }

	public void definirOrdemNaCamada(int ordem) { ordemNaCamada = ordem; }

	public void marcarParaDesmontar() {
		if (marcadoParaDesmontar) {
			return;
		}

		marcadoParaDesmontar = true;
		golpesDesmontagem = 0;
	}

	public void cancelarDesmontagem() {
		marcadoParaDesmontar = false;
		golpesDesmontagem = 0;
	}

	public boolean estaMarcadoParaDesmontar() {
		return marcadoParaDesmontar;
	}

	public int getGolpesDesmontagem() {
		return golpesDesmontagem;
	}

    public items.TipoItem getFerramentaDesmontagem() { return items.TipoItem.MARRETA; }
    public int getTotalGolpesDesmontagem() { return GOLPES_DESMONTAGEM; }

	public boolean terminouDesmontagem() {
		return marcadoParaDesmontar && golpesDesmontagem >= getTotalGolpesDesmontagem();
	}

	/**
     * Usa o desenho inteiro, independentemente da hitbox física ou do tamanho
     * lógico do objeto. Inclui o tremor sem deixar as bordas intermitentes.
     */
    public final Rectangle getAreaDesmontagem() {
        Rectangle area = getAreaVisualDesmontagem();
        Rectangle tremendo = new Rectangle(area);
        tremendo.translate(getDeslocamentoTremor(), 0);
        return area.union(tremendo);
    }

    protected Rectangle getAreaVisualDesmontagem() {
        int larguraVisual = sprite == null ? getWidth()
                : (int) (sprite.getWidth() * main.Game.WORLD_SCALE);
        int alturaVisual = sprite == null ? getHeight()
                : (int) (sprite.getHeight() * main.Game.WORLD_SCALE);
        return new Rectangle(getX(), getY(), larguraVisual, alturaVisual);
    }

	public boolean receberGolpeDesmontagem(inventario.ItemStack ferramenta) {

		if (!marcadoParaDesmontar || terminouDesmontagem() || ferramenta == null
				|| ferramenta.getTipo() != getFerramentaDesmontagem()) {

			return false;
		}

		golpesDesmontagem++;

		iniciarTremor();
		audios.Audio.tocarImpactoFerramenta(getFerramentaDesmontagem());

		return true;
	}

	public void registrarFalhaDesmontagem(String mensagem) {
		golpesDesmontagem = getTotalGolpesDesmontagem() - 1;
	}

	public void renderIndicadorDesmontagem(java.awt.Graphics g) {
		if (!estaMarcadoParaDesmontar()) {
			return;
		}

		int largura = 80;
		int altura = 32;

		int ix = getX() + (getWidth() - largura) / 2;
		int iy = getY() - altura - 6;

		int restantes = Math.max(0, getTotalGolpesDesmontagem() - getGolpesDesmontagem());

		java.awt.Graphics desenho = g.create();

		try {

			desenho.drawImage(getFerramentaDesmontagem().getSprite(), ix + 5, iy + 7, 16, 16, null);

			desenho.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 10));

			desenho.setColor(java.awt.Color.BLACK);
			desenho.drawString(restantes + "/" + getTotalGolpesDesmontagem(), ix + 27, iy + 21);

			desenho.setColor(java.awt.Color.WHITE);
			desenho.drawString(restantes + "/" + getTotalGolpesDesmontagem(), ix + 26, iy + 20);
			// Símbolo de desmontar à direita da quantidade.
			desenho.drawImage(EditorBau.SELETOR_DESMONTAR, ix + largura - 22, iy + (altura - 16) / 2, 16, 16, null);

		} finally {
			desenho.dispose();
		}
	}

	@Override
	public void salvarEstado(save.DadosSave dados, String chave) {
		super.salvarEstado(dados, chave);

		dados.logico(chave + ".desmontagemMarcada", marcadoParaDesmontar);

		dados.inteiro(chave + ".desmontagemGolpes", golpesDesmontagem);
		if (ordemNaCamada > 0) dados.inteiro(chave + ".ordemNaCamada", ordemNaCamada);
	}

	@Override
	public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena, save.ContextoMundo contexto) {

		super.carregarEstado(dados, chave, cena, contexto);
		ordemNaCamada = dados.contem(chave + ".ordemNaCamada")
				? dados.intervalo(chave + ".ordemNaCamada", 1, Integer.MAX_VALUE) : 0;

		if (!dados.contem(chave + ".desmontagemMarcada")) {
			marcadoParaDesmontar = false;
			golpesDesmontagem = 0;
			return;
		}

		marcadoParaDesmontar = dados.logico(chave + ".desmontagemMarcada");

		golpesDesmontagem = dados.intervalo(chave + ".desmontagemGolpes", 0, GOLPES_DESMONTAGEM);
        if (marcadoParaDesmontar && getTotalGolpesDesmontagem() < GOLPES_DESMONTAGEM)
            golpesDesmontagem = Math.min(golpesDesmontagem, getTotalGolpesDesmontagem() - 1);

		if (!marcadoParaDesmontar && golpesDesmontagem != 0) {
			throw new IllegalArgumentException("Estado de desmontagem inconsistente.");
		}
	}

	// Permite que cada construção informe suas restrições.
	public String impedimentoMovimento() {
		if (estaDestruido() || estaQuebrando()) {
			return "Esse objeto não pode ser movido agora.";
		}

		return "";
	}

	// O destino corresponde à área de colisão.
	public final void moverPara(Rectangle destino) {
		Rectangle anterior = getHitbox();

		int dx = destino.x - anterior.x;
		int dy = destino.y - anterior.y;

		setX(getX() + dx);
		setY(getY() + dy);

		vy = 0;

		aposMover(dx, dy);
	}

	// Construções com cargas podem atualizar essas posições.
	protected void aposMover(int dx, int dy) {
	}
}
