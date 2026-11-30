package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;

import graficos.Spritsheet;
import items.TipoItem;
import main.Game;

public class AvisoColeta {

	// RECORTA O FUNDO DA MENSAGEM.
	private final BufferedImage fundo = new Spritsheet("/res/menus/hotbar.png").getSprite(192, 0, 96, 32);

	private static final long DURACAO_VISIVEL = 2_000_000_000L;
	private static final int LARGURA_ICONE_INVENTARIO = 20;
	private static final int LARGURA_ICONE_CARGA = 48;
	private String nomeItem;
	private BufferedImage iconeItem;
	private int limiteLarguraIcone = LARGURA_ICONE_INVENTARIO;
	private String avisoSemEspaco;
	private int quantidade;
	private long inicio;
	private long ultimaColeta;

	public void mostrar(TipoItem novoItem) {
		mostrar(novoItem, 1);
	}

	public void mostrar(TipoItem novoItem, int coletados) {
		mostrar(novoItem.getNome(), novoItem.getSprite(), coletados, LARGURA_ICONE_INVENTARIO);
	}

	public void mostrarCarga(String nome, BufferedImage icone) {
		mostrar(nome, icone, 1, LARGURA_ICONE_CARGA);
	}

	private void mostrar(String nome, BufferedImage icone, int coletados, int larguraMaxima) {
		if (coletados <= 0) {
			return;
		}

		long agora = System.nanoTime();

		if (avisoSemEspaco == null && nome.equals(nomeItem) && icone == iconeItem
				&& limiteLarguraIcone == larguraMaxima
				&& agora - ultimaColeta < DURACAO_VISIVEL) {

			quantidade += coletados;

		} else {
			nomeItem = nome;
			iconeItem = icone;
			limiteLarguraIcone = larguraMaxima;
			quantidade = coletados;
			inicio = agora;
		}

		avisoSemEspaco = null;
		ultimaColeta = agora;
	}

	public boolean mostrarInventarioCheio(TipoItem bloqueado) {
		return mostrarSemEspaco("Inventário cheio", bloqueado);
	}

	public boolean mostrarLongarinaCheia() {
		return mostrarSemEspaco("Longarina cheia", TipoItem.MADEIRA);
	}

	private boolean mostrarSemEspaco(String aviso, TipoItem icone) {
		long agora = System.nanoTime();
		if (aviso.equals(avisoSemEspaco) && agora - ultimaColeta < DURACAO_VISIVEL) return false;
		avisoSemEspaco = aviso;
		iconeItem = icone.getSprite();
		limiteLarguraIcone = LARGURA_ICONE_INVENTARIO;
		inicio = ultimaColeta = agora;
		return true;
	}

	public void render(Graphics graphics) {
		if (iconeItem == null)
			return;

		long agora = System.nanoTime();

		final long duracaoAnimacao = 250_000_000L;

		long tempoSemColeta = agora - ultimaColeta;

		if (tempoSemColeta >= DURACAO_VISIVEL) {
			return;
		}

		// Entrada: progresso de 0 até 1 em 250 ms.
		double entrada = Math.min(1.0, Math.max(0.0, (agora - inicio) / (double) duracaoAnimacao));

		// Saída: progresso de 1 até 0 nos últimos 250 ms.
		double saida = Math.min(1.0, Math.max(0.0, (DURACAO_VISIVEL - tempoSemColeta) / (double) duracaoAnimacao));

		double progresso = Math.min(entrada, saida);

		// Usa a mesma curva nos dois sentidos.
		double escala = 1.0 - Math.pow(1.0 - progresso, 3);

		if (escala <= 0)
			return;

		Graphics2D g = (Graphics2D) graphics.create();

		try {

			// PRESERVA AS BORDAS DOS PIXELS DURANTE A ANIMAÇÃO.
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

			// ENTRA PELA ESQUERDA E POR BAIXO ATÉ CHEGAR AO CANTO.
			double x = 8 - 12 * (1 - escala);
			double baseY = Game.CANVASHEIGHT - 2 * (1 - escala);

			// CRESCE A PARTIR DO CANTO INFERIOR ESQUERDO.
			g.translate(x, baseY);
			g.scale(escala, escala);
			g.translate(0, -32);

			// CALCULA A LARGURA NECESSÁRIA PARA O ÍCONE E O NOME.
			Font fonte = new Font(Font.SANS_SERIF, Font.PLAIN, 9);
			g.setFont(fonte);

			String titulo = avisoSemEspaco == null ? nomeItem : avisoSemEspaco;
			BufferedImage icone = iconeItem;
			double proporcao = Math.min(1.0,
					Math.min((double) limiteLarguraIcone / icone.getWidth(), 20.0 / icone.getHeight()));
			int largura = Math.max(1, (int) Math.round(icone.getWidth() * proporcao));
			int altura = Math.max(1, (int) Math.round(icone.getHeight() * proporcao));
			int espacoIcone = Math.max(LARGURA_ICONE_INVENTARIO, largura);
			int textoX = 7 + espacoIcone;
			int larguraNome = g.getFontMetrics().stringWidth(titulo);
			int larguraFundo = Math.max(96, textoX + larguraNome + 8);

			// PRESERVA AS BORDAS E AMPLIA SOMENTE O CENTRO DO FUNDO.
			int borda = 3;

			g.drawImage(fundo, 0, 0, borda, 32, 0, 0, borda, 32, null);

			g.drawImage(fundo, borda, 0, larguraFundo - borda, 32, borda, 0, 96 - borda, 32, null);

			g.drawImage(fundo, larguraFundo - borda, 0, larguraFundo, 32, 96 - borda, 0, 96, 32, null);

			g.drawImage(icone, 4 + (espacoIcone - largura) / 2, (32 - altura) / 2, largura, altura, null);

			g.setColor(Color.BLACK);
			g.drawString(titulo, textoX, 14);
			if (avisoSemEspaco != null) {
				g.drawString("Sem espaço", textoX, 26);
				return;
			}

			// MOSTRA A QUANTIDADE COLETADA.
			g.setFont(fonte);
			graficos.NumerosPixel.desenharTexto(g, "+" + quantidade, textoX, 26);
		} finally {
			g.dispose();
		}
	}
}
