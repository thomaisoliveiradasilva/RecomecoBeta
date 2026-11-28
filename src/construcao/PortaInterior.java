package construcao;

import java.awt.*;
import java.awt.image.BufferedImage;
import graficos.Spritsheet;
import inventario.ItemStack;
import inventario.Hotbar;
import items.ColetorItens;
import items.TipoItem;
import entidades.Player;
import world.CasaInterior;
import world.Scene;
import main.Game;

/**
 * Porta de ligação entre cômodos; a saída existente pode ser movida, mas não
 * removida.
 */
public class PortaInterior extends MoverConstrucao {
	public static final int RECEITA_CONSTRUTOR = 11;
	public static final int MATERIAL_NECESSARIO = 300;
	public static final int GOLPES_NECESSARIOS = 5;
	public static final int TAMANHO = (int) (48 * Game.WORLD_SCALE);
	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	private static final Spritsheet FOLHA2 = new Spritsheet("/res/icones/todos os icones do menu .png");
	private static final BufferedImage ICONE = FOLHA2.getSprite(80, 16, 16, 16);
	private static final BufferedImage PROJETO = FOLHA.getSprite(0, 448, 48, 48);
	private static final BufferedImage PRONTA = FOLHA.getSprite(0, 496, 48, 48);
	private int troncosRecebidos, golpesRecebidos;
	private boolean saida;
	private CasaInterior interior;

	public PortaInterior(int x, int y) {
		super(x, y, TAMANHO, TAMANHO, PROJETO);
		ajustarColisao();
	}

	protected void ajustarColisao() {
		// Somente a folha da porta: exclui as margens e a divisória superior.
		configurarHitbox((int) (7 * Game.WORLD_SCALE), (int) (4 * Game.WORLD_SCALE), (int) (32 * Game.WORLD_SCALE),
				(int) (44 * Game.WORLD_SCALE));
	}

	public static BufferedImage getIcone() {
		return ICONE;
	}

	public static BufferedImage getPrevia() {
		return PRONTA;
	}

	public static PortaInterior criarSaida(int x, int y) {
		var porta = new PortaInterior(x, y);
		porta.saida = true;
		porta.troncosRecebidos = MATERIAL_NECESSARIO;
		porta.golpesRecebidos = GOLPES_NECESSARIOS;
		porta.sprite = PRONTA;
		return porta;
	}

	public boolean ehSaida() {
		return saida;
	}

	public boolean estaPronta() {
		return golpesRecebidos == GOLPES_NECESSARIOS;
	}

	public int getTroncosRecebidos() {
		return saida ? 0 : troncosRecebidos;
	}

	public CasaInterior getInteriorExistente() {
		return interior;
	}

	public CasaInterior getInterior(Player jogador, Hotbar barra, Scene origem) {
		if (saida || !estaPronta())
			throw new IllegalStateException("Porta sem cômodo disponível.");
		if (interior == null)
			interior = criarInterior(jogador, barra, origem);
		return interior;
	}
	protected CasaInterior criarInterior(Player jogador, Hotbar barra, Scene origem) {
		return new CasaInterior(jogador, barra, origem, this);
	}
	protected int larguraPorta() { return TAMANHO; }
	protected int alturaPorta() { return TAMANHO; }

	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
		return tipo == TipoItem.MADEIRA ? custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) - troncosRecebidos : -1;
	}

	public void receberMateriais(ColetorItens coletor) {
		if (saida || troncosRecebidos == custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO))
			return;
		int recebidos = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA,
				custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) - troncosRecebidos);
		if (recebidos > 0) {
			troncosRecebidos += recebidos;
			audios.Audio.tocarConfirmarMaterial();
		}
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		return !saida && !estaPronta() && troncosRecebidos == custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) && ferramenta != null
				&& ferramenta.getTipo() == TipoItem.MARRETA;
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta))
			return false;
		golpesRecebidos++;
		iniciarTremor();
		audios.Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
		if (estaPronta()) {
			sprite = PRONTA;
			audios.Audio.tocarConstrucaoConcluida();
		}
		return true;
	}

	@Override
	public void render(Graphics g) {
		g.drawImage(sprite, getX() + getDeslocamentoTremor(), getY(), TAMANHO, TAMANHO, null);
	}

	public void renderIndicador(Graphics g) {
		if (estaPronta())
			return;
		boolean materiais = troncosRecebidos < custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO);
		TipoItem icone = materiais ? TipoItem.MADEIRA : TipoItem.MARRETA;
		String texto = materiais ? troncosRecebidos + "/" + custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO)
				: golpesRecebidos + "/" + GOLPES_NECESSARIOS;
		renderIndicador(g, icone.getSprite(), texto);
	}

	protected void renderIndicador(Graphics g, BufferedImage icone, String texto) {
		int px = getX() + (TAMANHO - 80) / 2, py = getY() - 32;
		Graphics desenho = g.create();
		try {
			desenho.drawImage(icone, px, py, 16, 16, null);
			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, px + 21, py + 13);
			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, px + 20, py + 12);
		} finally {
			desenho.dispose();
		}
	}

	@Override
	public void salvarEstado(save.DadosSave d, String c) {
		super.salvarEstado(d, c);
		d.logico(c + ".saida", saida);
		d.inteiro(c + ".troncosRecebidos", troncosRecebidos);
		d.inteiro(c + ".golpesRecebidos", golpesRecebidos);
		d.logico(c + ".temInterior", interior != null);
		if (interior != null)
			interior.salvarEstadoMundo(d, c + ".interior");
	}

	@Override
	public void carregarEstado(save.DadosSave d, String c, Scene cena, save.ContextoMundo contexto) {
		super.carregarEstado(d, c, cena, contexto);
		if (!cena.ambienteFechado())
			throw new IllegalArgumentException("Porta fora de um interior.");
		if (getWidth() != larguraPorta() || getHeight() != alturaPorta())
			throw new IllegalArgumentException("Dimensões de porta inválidas.");
		ajustarColisao(); // Migra também os saves que usavam o quadro inteiro como colisão.
		saida = d.logico(c + ".saida");
		troncosRecebidos = d.intervalo(c + ".troncosRecebidos", 0, custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO));
		golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, GOLPES_NECESSARIOS);
		if (golpesRecebidos > 0 && troncosRecebidos != custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) || saida && !estaPronta())
			throw new IllegalArgumentException("Progresso de porta inválido.");
		sprite = estaPronta() ? PRONTA : PROJETO;
		if (d.logico(c + ".temInterior")) {
			if (saida || !estaPronta())
				throw new IllegalArgumentException("Cômodo em porta incompleta.");
			interior = criarInterior(Game.player, cena.getHotbarSave(), cena);
			interior.prepararEstadoMundo(d, c + ".interior", contexto).run();
		}
	}
}
