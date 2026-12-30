package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import items.TipoItem;
import main.Game;

public final class Experiencia {

	private static final String CHAVE_SAVE = "jogador.xp";
	static final int REFERENCIA_RESERVA_XP=100_000; //= 999_999;
	private static final BufferedImage PREENCHIMENTO_XP =
			new graficos.Spritsheet("/res/menus/hotbar.png").getSprite(320, 51, 1, 10);
	static final int NIVEIS_MARCENARIA = 5;
	private static final int MASCARA_VOLUMES = (1 << (NIVEIS_MARCENARIA + 1)) - 1;
	private static final int XP_POR_ETAPA_MARCENARIA = 1000;
	private static final String CHAVE_MARCENARIA = "estudo.MARCENARIA.xp";
	private static final String CHAVE_ETAPAS_MARCENARIA = "estudo.MARCENARIA.etapas";
	private static final String CHAVE_REVELACAO_MARCENARIA = "estudo.MARCENARIA.nivelRevelado";
	private static final String CHAVE_REVELACAO_BANCADA = "estudo.MARCENARIA.bancadaRevelada";
	private static final boolean TESTE_XP_INFINITO = Boolean.parseBoolean(
			System.getProperty("jogo.xpInfinito", "false"));
	private static final int XP_POR_BARRA = 100;
	private static final Font FONTE_NIVEL_LIVRO = new Font(Font.SANS_SERIF, Font.BOLD, 7);
	private volatile long total;
	private final java.util.EnumSet<items.TipoItem> itensEstudados = java.util.EnumSet.noneOf(items.TipoItem.class);
	private final java.util.EnumMap<TipoItem, Integer> progressoItens = new java.util.EnumMap<>(TipoItem.class);
	private final int[] livros = new int[LivroEstudo.values().length];
	private int xpMarcenaria;
	private int etapasMarcenaria;
	private int volumesConcluidos;
	private int nivelMarcenariaRevelado = 1;
	private boolean bancadaMarceneiroRevelada;

	public long getTotal() {
		return xpParaEstudo();
	}

	synchronized int estado(LivroEstudo livro) {
		return livros[livro.ordinal()];
	}

	synchronized int xpMarcenaria() {
		ItemStack livro = livroAtual();
		return livro == null ? 0 : livro.getXpEstudo();
	}

	private ItemStack livroAtual() {
		return Game.inventoryMenuAtivo == null ? null : Game.inventoryMenuAtivo.getInventory().getLivroEstudo();
	}

	synchronized void migrarProgressoLivros(java.util.List<ItemStack> volumes) {
		boolean parcialMigrado = false;
		for (ItemStack livro : volumes) {
			int nivel = livro.getTipo().getNivelLivroMarceneiro();
			if (nivel == 0) continue;
			if (volumeConcluido(nivel)) livro.restaurarEstudo(livro.getMetaEstudo(), true);
			else if (!parcialMigrado && nivel == etapasMarcenaria + 1) {
				livro.restaurarEstudo(xpMarcenaria, false);
				parcialMigrado = true;
			}
		}
		xpMarcenaria = 0;
	}

	synchronized int etapasMarcenaria() {
		return etapasMarcenaria;
	}

	synchronized boolean livroSecretoDesbloqueado() {
		return etapasMarcenaria == NIVEIS_MARCENARIA;
	}

	synchronized boolean podeLerLivro(TipoItem tipo) {
		return !tipo.ehLivroSecretoMarceneiro() || livroSecretoDesbloqueado();
	}

	synchronized boolean volumeConcluido(int nivel) {
		return (volumesConcluidos & (1 << (nivel - 1))) != 0;
	}

	synchronized int nivelMarcenariaRevelado() {
		return nivelMarcenariaRevelado;
	}

	synchronized void marcarReceitasMarcenariaReveladas(int nivel) {
		nivelMarcenariaRevelado = Math.max(nivelMarcenariaRevelado, Math.min(nivel, etapasMarcenaria));
	}

	synchronized boolean bancadaMarceneiroRevelada() {
		return bancadaMarceneiroRevelada;
	}

	synchronized void marcarBancadaMarceneiroRevelada() {
		bancadaMarceneiroRevelada = true;
	}

	synchronized int metaMarcenaria() {
		ItemStack livro = livroAtual();
		return livro == null ? 0 : livro.getMetaEstudo();
	}

	synchronized boolean enigmaMarcenariaDisponivel() {
		ItemStack livro = livroAtual();
		return livro != null && podeLerLivro(livro.getTipo())
				&& !livro.isEstudoConcluido() && livro.getXpEstudo() == livro.getMetaEstudo();
	}

	synchronized long xpParaEstudo() {
		int xpInvestido = xpMarcenaria + XP_POR_ETAPA_MARCENARIA * etapasMarcenaria * (etapasMarcenaria + 1) / 2;
		return TESTE_XP_INFINITO ? Math.max(total, REFERENCIA_RESERVA_XP - xpInvestido) : total;
	}

	synchronized boolean transferirXpMarcenaria(int quantidade) {
		ItemStack livro = livroAtual();
		if (livro == null || livro.getMetaEstudo() == 0 || !podeLerLivro(livro.getTipo()) || livro.isEstudoConcluido()
				|| livro.getXpEstudo() >= livro.getMetaEstudo() || xpParaEstudo() == 0 || quantidade <= 0) return false;
		int transferido = (int) Math.min(quantidade, Math.min(xpParaEstudo(), livro.getMetaEstudo() - livro.getXpEstudo()));
		total -= Math.min(total, transferido);
		livro.restaurarEstudo(livro.getXpEstudo() + transferido, false);
		return true;
	}

	synchronized void concluirMarcenaria() {
		if (!enigmaMarcenariaDisponivel()) return;
		ItemStack livro = livroAtual();
		volumesConcluidos |= 1 << (livro.getTipo().getNivelLivroMarceneiro() - 1);
		etapasMarcenaria = Math.min(NIVEIS_MARCENARIA, Integer.numberOfTrailingZeros(~volumesConcluidos));
		livro.restaurarEstudo(livro.getMetaEstudo(), true);
		livros[LivroEstudo.MARCENARIA.ordinal()] = 2;
	}

	static int metaEstudoItem(TipoItem tipo) {
		if (tipo.podeEquiparNaLateral()) return 500;
		return switch (tipo) {
			case MADEIRA, LENHA, BARROTE_PEQUENO, BARROTE, BARROTE_GRANDE, TABUA, LINHA, COLUNA,
					BARRA_FERRO, BARRA_COBRE, TOCHA, ESCADA, PERGAMINHO -> 250;
			default -> 100;
		};
	}

	synchronized int progressoEstudoItem(TipoItem tipo) {
		return estudoItemConcluido(tipo) ? metaEstudoItem(tipo) : progressoItens.getOrDefault(tipo, 0);
	}

	synchronized void registrarProjetoLido() {
        itensEstudados.add(TipoItem.PROJETO_LENHADOR);
    }

    synchronized boolean estudoItemConcluido(TipoItem tipo) {
		return itensEstudados.contains(tipo);
	}

	synchronized boolean transferirXpItem(TipoItem tipo) {
		if (estudoItemConcluido(tipo)) return false;
		int progresso = progressoEstudoItem(tipo) + 1;
		acumular(1);
		if (progresso < metaEstudoItem(tipo)) {
			progressoItens.put(tipo, progresso);
			return false;
		}
		progressoItens.remove(tipo);
		itensEstudados.add(tipo);
		return true;
	}

	synchronized boolean itemEstudado(items.TipoItem tipo) {
		int volume = tipo.getNivelLivroMarceneiro();
		return volume == 0 ? itensEstudados.contains(tipo) : volumeConcluido(volume);
	}

	synchronized int custoProjeto(items.TipoItem tipo, int base) {
		return itensEstudados.contains(tipo) ? objetos.Objeto.custoComDominio(base) : base;
	}

	public static void aplicarDominioAtual(objetos.Objeto projeto) {
		InventoryMenu menu = Game.inventoryMenuAtivo;
		if (menu == null) return;
		Experiencia xp = menu.getInventory().getExperiencia();
		synchronized (xp) {
			projeto.definirMateriaisEstudados(xp.itensEstudados);
		}
	}

	public static void conceder(int quantidade) {
		InventoryMenu menu = Game.inventoryMenuAtivo;
		if (menu != null) {
			menu.getInventory().getExperiencia().acumular(quantidade);
		}
	}

	synchronized boolean investir(){if(total<=0)return false;total--;return true;}
    synchronized void acumular(int quantidade) {
		if (quantidade > 0) total += Math.min(quantidade, Long.MAX_VALUE - total);
	}

	synchronized void salvar(save.DadosSave dados) {
		dados.texto(CHAVE_SAVE, Long.toString(total));
		for (items.TipoItem tipo : itensEstudados) dados.logico("estudo.item." + tipo.name(), true);
		progressoItens.forEach((tipo, xp) -> dados.inteiro("estudo.progressoItem." + tipo.name(), xp));
		dados.inteiro(CHAVE_MARCENARIA, xpMarcenaria);
		dados.inteiro(CHAVE_ETAPAS_MARCENARIA, etapasMarcenaria);
		dados.inteiro("estudo.MARCENARIA.volumesConcluidos", volumesConcluidos);
		dados.inteiro(CHAVE_REVELACAO_MARCENARIA, nivelMarcenariaRevelado);
		dados.logico(CHAVE_REVELACAO_BANCADA, bancadaMarceneiroRevelada);
		for (LivroEstudo livro : LivroEstudo.values())
			dados.inteiro("estudo." + livro.name(), estado(livro));
	}

	synchronized void carregar(save.DadosSave dados) {
		long salvo = dados.contem(CHAVE_SAVE) ? Long.parseLong(dados.texto(CHAVE_SAVE)) : 0;
		if (salvo < 0) {
			throw new IllegalArgumentException("XP inválido no save.");
		}
		total = salvo;
		itensEstudados.clear();
		progressoItens.clear();
		for (items.TipoItem tipo : items.TipoItem.values()) {
			String chave = "estudo.item." + tipo.name();
			String progresso = "estudo.progressoItem." + tipo.name();
			if (dados.contem(chave) && dados.logico(chave)) itensEstudados.add(tipo);
			else if (dados.contem(progresso))
				progressoItens.put(tipo, dados.intervalo(progresso, 1, metaEstudoItem(tipo) - 1));
		}
		for (LivroEstudo livro : LivroEstudo.values()) {
			String chave = "estudo." + livro.name();
			livros[livro.ordinal()] = dados.contem(chave) ? dados.intervalo(chave, 0, 2) : 0;
		}
		boolean temEtapas = dados.contem(CHAVE_ETAPAS_MARCENARIA);
		boolean aprendeuNaVersaoAnterior = !temEtapas && estado(LivroEstudo.MARCENARIA) == 2;
		// A sexta posição dos saves anteriores preserva o progresso do livro secreto.
		int etapasSalvas = temEtapas ? Math.min(NIVEIS_MARCENARIA + 1, dados.intervalo(CHAVE_ETAPAS_MARCENARIA, 0, 7))
				: aprendeuNaVersaoAnterior ? 1 : 0;
		String chaveVolumes = "estudo.MARCENARIA.volumesConcluidos";
		volumesConcluidos = dados.contem(chaveVolumes)
				? dados.intervalo(chaveVolumes, 0, MASCARA_VOLUMES)
				: (1 << etapasSalvas) - 1;
		etapasMarcenaria = Math.min(NIVEIS_MARCENARIA, Integer.numberOfTrailingZeros(~volumesConcluidos));
		nivelMarcenariaRevelado = dados.contem(CHAVE_REVELACAO_MARCENARIA)
				? dados.intervalo(CHAVE_REVELACAO_MARCENARIA, 1, Math.max(1, Math.min(3, etapasMarcenaria))) : 1;
		bancadaMarceneiroRevelada = dados.contem(CHAVE_REVELACAO_BANCADA) && dados.logico(CHAVE_REVELACAO_BANCADA);
		xpMarcenaria = !volumeConcluido(NIVEIS_MARCENARIA + 1)
				&& dados.contem(CHAVE_MARCENARIA) && !aprendeuNaVersaoAnterior
				? dados.intervalo(CHAVE_MARCENARIA, 0, (etapasMarcenaria + 1) * XP_POR_ETAPA_MARCENARIA) : 0;
	}

	static void desenharPreenchimento(Graphics g, int x, int y, int largura, int altura, long xp, long meta) {
		int preenchimento = (int) Math.round(largura * (Math.min(xp, meta) / (double) meta));
		if (preenchimento > 0) g.drawImage(PREENCHIMENTO_XP, x, y, preenchimento, altura, null);
	}

	static void desenharProgressoLivro(Graphics g, ItemStack livro, int x, int y, int largura) {
		int meta = livro.getMetaEstudo();
		if (meta == 0) return;
		Graphics desenho = g.create();
		try {
			int larguraBarra = largura;
			if (!livro.getTipo().ehLivroSecretoMarceneiro()) {
				String nivel = "LV" + livro.getTipo().getNivelLivroMarceneiro();
				desenho.setFont(FONTE_NIVEL_LIVRO);
				int larguraNivel = desenho.getFontMetrics().stringWidth(nivel);
				larguraBarra -= larguraNivel + 2;
				desenho.setColor(new Color(0xfff2da));
				desenho.drawString(nivel, x + larguraBarra + 2, y + 3);
			}
			desenho.setColor(new Color(0x30213e));
			desenho.fillRect(x, y, larguraBarra, 3);
			int xp = livro.getXpEstudo();
			int preenchimento = xp == 0 ? 0 : Math.max(1, xp * larguraBarra / meta);
			desenho.setColor(new Color(0xb56aef));
			desenho.fillRect(x, y, preenchimento, 2);
		} finally {
			desenho.dispose();
		}
	}

	void renderHud(Graphics g, BufferedImage moldura, int x, int y, int largura) {
		Graphics desenho = g.create();
		try {
			int extra = largura - moldura.getWidth();
			int h = moldura.getHeight();
			// Alonga só o miolo da barra para preservar a borda e o contador.
			desenho.drawImage(moldura, x, y, x + 3, y + h, 0, 0, 3, h, null);
			desenho.drawImage(moldura, x + 3, y, x + 51 + extra, y + h, 3, 0, 51, h, null);
			desenho.drawImage(moldura, x + 51 + extra, y, x + largura, y + h, 51, 0, moldura.getWidth(), h, null);
			desenharReserva(desenho, getTotal(), x + 3, y + 3, 48 + extra, 7, x + 54 + extra, y + 3, 16);
		} finally {
			desenho.dispose();
		}
	}

	void renderInventario(Graphics g, BufferedImage moldura, int x, int y) {
		Graphics desenho = g.create();
		try {
			int topo = y;
            graficos.SpritePixel.desenhar(desenho, moldura, x, topo, 73, 14, null);
			desenharReserva(desenho, getTotal(), x + 16, topo + 2, 38, 9, x + 55, topo + 2, 15, 9);
		} finally {
			desenho.dispose();
		}
	}

	static void desenharReserva(Graphics g, long xp, int barraX, int barraY, int largura, int altura,
			int contadorX, int contadorY, int larguraContador) {
		desenharReserva(g, xp, barraX, barraY, largura, altura, contadorX, contadorY, larguraContador, 9);
	}

	private static void desenharReserva(Graphics g, long xp, int barraX, int barraY, int largura, int altura,
			int contadorX, int contadorY, int larguraContador, int tamanhoFonte) {
		int progresso = (int) (xp % XP_POR_BARRA);
		g.setColor(new Color(0x422433));
		g.fillRect(barraX, barraY, largura, altura);
		if (progresso > 0) {
			int preenchido = Math.max(1, (int) Math.round(largura * progresso / (double) XP_POR_BARRA));
			g.setColor(new Color(0xb279df));
			g.fillRect(barraX, barraY, preenchido, altura);
		}
		g.setColor(new Color(0x30213e));
		g.fillRect(contadorX, contadorY, larguraContador, altura);
		desenharTextoHud(g, Long.toString(xp), barraX, barraY, largura, altura, tamanhoFonte);
		desenharTextoHud(g, Long.toString(xp / XP_POR_BARRA), contadorX, contadorY, larguraContador, altura, tamanhoFonte);
	}


	private static void desenharTextoHud(Graphics g, String texto, int x, int y, int largura, int altura, int tamanhoFonte) {
		Font fonte = new Font(Font.SANS_SERIF, Font.BOLD, Math.min(tamanhoFonte, altura));
		g.setFont(fonte);
		int medida = g.getFontMetrics().stringWidth(texto);
		if (medida > largura) {
			g.setFont(fonte.deriveFont(java.awt.geom.AffineTransform.getScaleInstance(largura / (double) medida, 1)));
			medida = g.getFontMetrics().stringWidth(texto);
		}
		int inicio = x + (largura - medida) / 2;
		var metricas = g.getFontMetrics();
		int base = y + (altura + metricas.getAscent() - metricas.getDescent()) / 2;
		g.setColor(new Color(0x30213e));
		g.drawString(texto, inicio + 1, base);
		g.setColor(new Color(0xfff2da));
		g.drawString(texto, inicio, base);
	}
}
