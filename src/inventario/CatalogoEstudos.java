package inventario;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import graficos.SpritePixel;
import items.TipoItem;

final class CatalogoEstudos {
	private static final TipoItem[] ITENS = TipoItem.values();
	private static final int COLUNAS = 10, SLOTS_POR_PAGINA = 60;
	private static final int COLUNAS_POR_PAGINA_DO_LIVRO = 5;
	private static final int PASSO = 27, TAMANHO_ICONE = 20;
	private static final Map<TipoItem, BufferedImage> ICONES = prepararIcones();
	private static final Map<TipoItem, BufferedImage> SILHUETAS = prepararSilhuetas();
	private TipoItem[] itens = ITENS;

	private int indice;

	void atualizarFiltro(Experiencia experiencia, boolean somenteEstudados) {

		TipoItem selecionado = itens.length == 0 ? null : itens[indice];
		itens = somenteEstudados ? Arrays.stream(ITENS).filter(experiencia::estudoItemConcluido).toArray(TipoItem[]::new) : ITENS;
		indice = 0;
		for (int i = 0; i < itens.length; i++) {
			if (itens[i] != selecionado) continue;
			indice = i;
			break;
		}
	}

	boolean clicar(int x, int y) {
		for (int i = inicioPagina(); i < Math.min(itens.length, inicioPagina() + SLOTS_POR_PAGINA); i++) {
			if (retangulo(i).contains(x, y)) {
				indice = i;
				return true;
			}
		}
		return false;
	}
	int linhas() {
		return (Math.min(SLOTS_POR_PAGINA, itens.length - inicioPagina()) + COLUNAS - 1) / COLUNAS;
	}

	int pagina() {
		return indice / SLOTS_POR_PAGINA;
	}

	int paginas() {
		return (itens.length + SLOTS_POR_PAGINA - 1) / SLOTS_POR_PAGINA;
	}

	boolean mudarPagina(int direcao) {
		int destino = pagina() + direcao;
		if (destino < 0 || destino >= paginas()) return false;
		indice = destino * SLOTS_POR_PAGINA;
		return true;
	}

	private int inicioPagina() {
		return pagina() * SLOTS_POR_PAGINA;
	}

	int coluna() {
		return indice % COLUNAS;
	}

	int linha() {
		return (indice - inicioPagina()) / COLUNAS;
	}

	void selecionar(int coluna, int linha) {
		int destino = inicioPagina() + linha * COLUNAS + coluna;
		if (destino >= inicioPagina() && destino < itens.length) indice = destino;
	}

	int ultimaColuna(int linha) {
		return Math.min(COLUNAS - 1, itens.length - 1 - inicioPagina() - linha * COLUNAS);
	}

	Rectangle retanguloSelecionado() {
		return itens.length == 0 ? new Rectangle() : retangulo(indice);
	}

	private Rectangle retangulo(int indice) {
		int local = indice % SLOTS_POR_PAGINA;
		int coluna = local % COLUNAS;
		int inicioX = coluna < COLUNAS_POR_PAGINA_DO_LIVRO ? 35 : 204;
		return new Rectangle(inicioX + coluna % COLUNAS_POR_PAGINA_DO_LIVRO * PASSO,
				39 + (local / COLUNAS) * PASSO, PASSO, PASSO);
	}

	private static Map<TipoItem, BufferedImage> prepararIcones() {
		Map<TipoItem, BufferedImage> icones = new EnumMap<>(TipoItem.class);
		for (TipoItem tipo : ITENS) {
			BufferedImage sprite = tipo.getSprite();
			Rectangle visivel = new Rectangle();
			for (int y = 0; y < sprite.getHeight(); y++) {
				for (int x = 0; x < sprite.getWidth(); x++) {
					if ((sprite.getRGB(x, y) >>> 24) == 0) continue;
					if (visivel.isEmpty()) visivel.setBounds(x, y, 1, 1);
					else visivel.add(new Rectangle(x, y, 1, 1));
				}
			}
			icones.put(tipo, visivel.isEmpty() ? sprite
					: sprite.getSubimage(visivel.x, visivel.y, visivel.width, visivel.height));
		}
		return icones;
	}

	private static Map<TipoItem, BufferedImage> prepararSilhuetas() {
		Map<TipoItem, BufferedImage> silhuetas = new EnumMap<>(TipoItem.class);
		ICONES.forEach((tipo, icone) -> silhuetas.put(tipo, ConstructionGrid.silhueta(icone)));
		return silhuetas;
	}

	void renderGrade(Graphics g, Experiencia experiencia) {
		int fim = Math.min(itens.length, inicioPagina() + SLOTS_POR_PAGINA);
		for (int i = inicioPagina(); i < fim; i++) {
			TipoItem tipo = itens[i];
			Rectangle slot = retangulo(i);
			BufferedImage imagem = (experiencia.estudoItemConcluido(tipo) ? ICONES : SILHUETAS).get(tipo);
			double escala = Math.min(1.0, TAMANHO_ICONE / (double) Math.max(imagem.getWidth(), imagem.getHeight()));
			int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
			int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
			SpritePixel.desenhar(g, imagem, slot.x + (slot.width - largura) / 2,
					slot.y + (slot.height - altura) / 2, largura, altura, null);
		}
	}

	void renderDetalhes(Graphics g, int x, int y, int largura) {
		if (itens.length == 0) return;
		TipoItem tipo = itens[indice];
		InventoryMenu.desenharDescricaoItem(g, tipo, InventoryMenu.descricaoConhecida(tipo), x, y, largura);
		if (!main.Game.inventoryMenuAtivo.getInventory().getExperiencia().estudoItemConcluido(tipo)) return;
        LigaForja liga = LigaForja.paraProduto(tipo);
		if (liga == null || liga.naFornalhaComum()) return;
		Graphics receita = g.create(397, 69, 220, 215);
		try {
			receita.setColor(InventoryMenu.TINTA_DETALHES_ITEM);
			receita.setFont(InventoryMenu.FONTE_TITULO);
			receita.drawString("Forja rústica", 0, 13);
			receita.drawLine(0, 17, 199, 17);
			receita.setFont(InventoryMenu.FONTE_DETALHES_ITEM);
			receita.drawString("1. Jogue na fornalha e espere 2 s.", 0, 33);
			receita.drawString("1 × " + nomeMaterial(liga.base()), 8, 46);
			receita.drawString(input.Dicas.texto("2. Dê 5 marteladas na bigorna (U)."), 0, 63);
			if (liga.quantidadeDeAditivos() == 0) return;
			receita.drawString("3. Jogue os aditivos na ordem abaixo.", 0, 79);
			int ultimoY = 93;
			for (int i = 0; i < liga.quantidadeDeAditivos(); i++) {
				ItemStack aditivo = liga.aditivo(i);
				ultimoY = Math.max(ultimoY, 93 + i % 6 * 13);
				receita.drawString(aditivo.getQuantidade() + " × " + nomeMaterial(aditivo.getTipo()),
						8 + i / 6 * 104, 93 + i % 6 * 13);
			}
			receita.drawString(input.Dicas.texto("4. Dê mais 5 marteladas (U)."), 0, ultimoY + 17);
		} finally {
			receita.dispose();
		}
	}

	private static String nomeMaterial(TipoItem tipo) {
		String nome = tipo.getNome().replaceFirst("^LINGOTE (DE )?", "");
		return nome.substring(0, 1) + nome.substring(1).toLowerCase(java.util.Locale.ROOT);
	}
}


