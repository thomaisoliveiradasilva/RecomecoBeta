package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.AlphaComposite;
import java.awt.image.BufferedImage;
import java.util.SplittableRandom;
import java.util.concurrent.ThreadLocalRandom;

import inventario.Hotbar;
import main.Game;

public class CicloDiaNoite {
	private static final int RAIO_LUZ_JOGADOR = 48;
	private static final int RAIO_LAMPIAO = 260;
	private static final int RAIO_LAMPIAO_SUBSOLO = 375;
	private static final int DIAMETRO_LUZ_JOGADOR = RAIO_LUZ_JOGADOR * 2;
	private static final int OPACIDADE_NOTURNA_JOGADOR = 220;
	private static final int OPACIDADE_NOTURNA_AMBIENTE = 252;
	private static final Color COR_NOTURNA = new Color(2, 3, 8);
	private static final int TAMANHO_SOL = 34;
	private static final int TAMANHO_LUA = 30;
	private static final int TOTAL_PINGOS = 180;
	private static final Color PINGO_CLARO = new Color(192, 224, 247, 195);
	private static final Color PINGO_ESCURO = new Color(142, 185, 218, 135);
	private static final BufferedImage[] FASES_LUA = criarFasesLua();
	private final Point[] fasesSegundaSequencia = sortearSegundaSequencia();
	private final BufferedImage camadaEscura = new BufferedImage(Game.CANVASWIDTH, Game.CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);
	private final BufferedImage camadaChuva = new BufferedImage(Game.CANVASWIDTH, Game.CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);
	private final BufferedImage luzJogador = new BufferedImage(DIAMETRO_LUZ_JOGADOR, DIAMETRO_LUZ_JOGADOR,
			BufferedImage.TYPE_INT_ARGB);
	private int alfaCentroAnterior = -1;
	private int alfaForaAnterior = -1;

	public static final int TICKS_POR_DIA = 15 * 60 * engine.GameLoop.FREQUENCIA;
	public static final int SEGUNDOS_FIM_CHUVA = 8;
	private static final int TICKS_FIM_CHUVA = SEGUNDOS_FIM_CHUVA * engine.GameLoop.FREQUENCIA;
	public static final int MARGEM_RELOGIO = 6;
	private static final int LARGURA_RELOGIO = 100;
	private static final int ALTURA_RELOGIO = 20;
	private static final Font FONTE_RELOGIO = new Font(Font.SANS_SERIF, Font.BOLD, 11);
	private static final Color TEXTO_RELOGIO = new Color(54, 34, 23);
	private static final String[] DIAS = {"Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"};
	private static final int DIAS_DE_CHUVA_POR_SEMANA = 3;

	// COMEÇA ÀS 08:00.
	private long tempo = TICKS_POR_DIA / 3;
	private long faseChuva;
	private int dia;
	private int sementeChuva = ThreadLocalRandom.current().nextInt();
	private int diasDeChuva = sortearDiasDeChuva();

	private int sortearDiasDeChuva() {
		long semana = dia / DIAS.length;
		SplittableRandom sorteio = new SplittableRandom(((long) sementeChuva << 32) | semana);
		int diasSorteados = semana == 0 ? 1 : 0;
		while (Integer.bitCount(diasSorteados) < DIAS_DE_CHUVA_POR_SEMANA)
			diasSorteados |= 1 << sorteio.nextInt(DIAS.length);
		return diasSorteados;
	}

	private static Point[] sortearSegundaSequencia() {
		ThreadLocalRandom aleatorio = ThreadLocalRandom.current();
		Point[] fases = new Point[TOTAL_PINGOS / 2];
		for (int i = 0; i < fases.length; i++) {
			fases[i] = new Point(aleatorio.nextInt(Game.CANVASWIDTH + 16),
					aleatorio.nextInt(Game.CANVASHEIGHT + 18));
		}
		return fases;
	}

	public void tick() {
		if (++tempo == TICKS_POR_DIA) {
			tempo = 0;
			dia = dia == Integer.MAX_VALUE ? 0 : dia + 1;
			if (dia % DIAS.length == 0) diasDeChuva = sortearDiasDeChuva();
		}
	}

	public void atualizarAnimacaoChuva() {
		faseChuva++;
	}

	public boolean estaChovendo() {
		return intensidadeChuva() > 0f;
	}

	public float intensidadeChuva() {
		if ((diasDeChuva & (1 << (dia % DIAS.length))) == 0) return 0f;
		long horarioNormal = (14 - (dia / 2 % 3) * 2) * TICKS_POR_DIA / 24;
		long inicio = dia == 0 ? TICKS_POR_DIA / 3 : horarioNormal;
		if (tempo < inicio) return 0f;
		return intensidadeAte(horarioNormal + TICKS_POR_DIA / 6);
	}

	private float intensidadeAte(long fim) {
		return Math.max(0f, Math.min(1f, (fim - tempo) / (float) TICKS_FIM_CHUVA));
	}

	public void renderChuva(Graphics g, Scene cena) {
		float intensidade = intensidadeChuva();
		if (intensidade == 0f || cena.ambienteFechado()) return;
		Graphics2D chuva = (Graphics2D) g.create();
		try {
			desenharEscurecimentoDaChuva(chuva, cena, intensidade);
			java.awt.geom.Area exterior = new java.awt.geom.Area(
					new java.awt.Rectangle(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT));
			exterior.subtract(cena.recorteVisualDaChuva());
			chuva.clip(exterior);
			int gotas = (int) (TOTAL_PINGOS * intensidade);
			for (int i = 0; i < gotas; i++) {
				int faseX = i * 137;
				int faseY = i * 71;
				// Intercala os pingos originais com posições sorteadas uma vez por sequência.
				if (i % 2 != 0) {
					Point fase = fasesSegundaSequencia[i / 2];
					faseX = fase.x;
					faseY = fase.y;
				}
				int velocidade = 6 + i % 5;
				int x = Math.floorMod(faseX - faseChuva * 2, Game.CANVASWIDTH + 16);
				int y = Math.floorMod(faseY + faseChuva * velocidade, Game.CANVASHEIGHT + 18) - 18;
				chuva.setColor(i % 3 == 0 ? PINGO_CLARO : PINGO_ESCURO);
				chuva.drawLine(x, y, x - 4, y + 11 + i % 5);
			}
		} finally {
			chuva.dispose();
		}
	}

	private void desenharEscurecimentoDaChuva(Graphics2D g, Scene cena, float intensidade) {
		Color cor = new Color(21, 34, 54, Math.round(88 * intensidade));
		boolean lampiaoCarregado = Game.player != null && jogadorCarregaLampiao(cena);
		boolean lampiaoNoCenario = cena.getObjetosConstrucao().stream()
				.anyMatch(objeto -> objeto instanceof objetos.Lampiao && !objeto.estaDestruido());
		if (!lampiaoCarregado && !lampiaoNoCenario) {
			g.setColor(cor);
			g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
			return;
		}

		Graphics2D sombra = camadaChuva.createGraphics();
		try {
			sombra.setComposite(AlphaComposite.Src);
			sombra.setColor(cor);
			sombra.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
			sombra.setComposite(AlphaComposite.DstOut);
			if (lampiaoCarregado) {
				Point centro = cena.getCentroPlayerNaTela(Game.player);
				abrirLuz(sombra, centro.x, centro.y, (float) (RAIO_LAMPIAO * cena.getZoom()));
			}
			abrirLuzDosLampioes(sombra, cena, false);
		} finally {
			sombra.dispose();
		}
		g.drawImage(camadaChuva, 0, 0, null);
	}

	public double getHora() {
		return tempo * 24.0 / TICKS_POR_DIA;
	}

	// TRANSIÇÃO SUAVE ENTRE DOIS VALORES.
	private double suavizar(double valor) {
		valor = Math.max(0.0, Math.min(1.0, valor));
		return valor * valor * (3.0 - 2.0 * valor);
	}

	private double getIntensidadeNoite() {
		double hora = getHora();

		// AMANHECER: 05:00 ATÉ 07:00.
		if (hora >= 5 && hora < 7) {
			return 1.0 - suavizar((hora - 5) / 2.0);
		}

		// DIA.
		if (hora >= 7 && hora < 17) {
			return 0.0;
		}

		// ANOITECER: 17:00 ATÉ 19:00.
		if (hora >= 17 && hora < 19) {
			return suavizar((hora - 17) / 2.0);
		}

		return 1.0;
	}

	// RECEBE COORDENADAS DA TELA.
	public void renderAstros(Graphics g, int horizonteY) {
		Graphics2D desenho = (Graphics2D) g.create();

		try {
			// IMPEDE QUE OS ASTROS SEJAM DESENHADOS ABAIXO DO HORIZONTE.
			desenho.clipRect(0, 0, Game.CANVASWIDTH, horizonteY);

			double hora = getHora();

			if (hora >= 6 && hora < 18) {
				double progresso = (hora - 6) / 12.0;

				desenharAstro(desenho, progresso, horizonteY, false);
			} else {
				double horaNoturna = hora < 6 ? hora + 24 : hora;
				double progresso = (horaNoturna - 18) / 12.0;

				desenharAstro(desenho, progresso, horizonteY, true);
			}
		} finally {
			desenho.dispose();
		}
	}

	private void desenharAstro(Graphics2D g, double progresso, int horizonteY, boolean lua) {

		// NASCE À ESQUERDA E SE PÕE À DIREITA.
		int centroX = (int) (24 + progresso * (Game.CANVASWIDTH - 48));

		// SOBE ATÉ O MEIO DO CICLO E DEPOIS DESCE.
		int centroY = horizonteY - (int) (Math.sin(Math.PI * progresso) * Math.max(0, horizonteY - 30));

		int tamanho = lua ? TAMANHO_LUA : TAMANHO_SOL;
		int x = centroX - tamanho / 2;
		int y = centroY - tamanho / 2;

		if (lua) {
			int fase = (dia / DIAS.length + FASES_LUA.length / 2) % FASES_LUA.length;
			graficos.SpritePixel.desenhar(g, FASES_LUA[fase], x, y, null);
		} else {
			g.setColor(new Color(255, 206, 113, 65));
			g.fillOval(x - 4, y - 4, tamanho + 8, tamanho + 8);
			g.setColor(new Color(239, 166, 63));
			g.fillOval(x, y, tamanho, tamanho);
			g.setColor(new Color(255, 218, 105));
			g.fillOval(x + 2, y + 2, tamanho - 4, tamanho - 4);
			g.setColor(new Color(255, 235, 154));
			g.fillOval(x + 6, y + 4, tamanho - 12, tamanho - 10);
		}
	}

	private static BufferedImage[] criarFasesLua() {
		BufferedImage[] fases = new BufferedImage[8];
		double raio = TAMANHO_LUA / 2.0;
		for (int fase = 0; fase < fases.length; fase++) {
			BufferedImage imagem = new BufferedImage(TAMANHO_LUA, TAMANHO_LUA, BufferedImage.TYPE_INT_ARGB);
			double angulo = fase * 2 * Math.PI / fases.length;
			double luzX = Math.sin(angulo);
			double luzZ = -Math.cos(angulo);
			for (int y = 0; y < TAMANHO_LUA; y++) {
				for (int x = 0; x < TAMANHO_LUA; x++) {
					double nx = (x + 0.5 - raio) / raio;
					double ny = (y + 0.5 - raio) / raio;
					double profundidade = 1 - nx * nx - ny * ny;
					if (profundidade <= 0 || nx * luzX + Math.sqrt(profundidade) * luzZ <= 0) continue;
					int cor = profundidade < 0.15 ? 0xffa7b9d5 : 0xffe2ebf9;
					if (crateraLua(x, y, 9, 10, 4) || crateraLua(x, y, 18, 19, 5)
							|| crateraLua(x, y, 20, 8, 2) || crateraLua(x, y, 8, 21, 2)) {
						cor = 0xffb7c9e0;
					}
					imagem.setRGB(x, y, cor);
				}
			}
			fases[fase] = imagem;
		}
		return fases;
	}

	private static boolean crateraLua(int x, int y, int centroX, int centroY, int raio) {
		int dx = x - centroX;
		int dy = y - centroY;
		return dx * dx + dy * dy <= raio * raio;
	}

	// ESCURECE O MUNDO E DEIXA UMA LUZ FRACA AO REDOR DO JOGADOR.
	public void renderEscuridao(Graphics g, Point centroJogador) {
		double noite = getIntensidadeNoite();

		if (noite <= 0.0) {
			return;
		}

		Graphics2D desenho = camadaEscura.createGraphics();

		try {
			desenho.setComposite(AlphaComposite.Src);
			// MENOR OPACIDADE PERTO DO JOGADOR.
			int alfaCentro = (int) Math.round(OPACIDADE_NOTURNA_JOGADOR * noite);
			int alfaFora = (int) Math.round(OPACIDADE_NOTURNA_AMBIENTE * noite);

			Color fora = new Color(COR_NOTURNA.getRed(), COR_NOTURNA.getGreen(), COR_NOTURNA.getBlue(), alfaFora);

			desenho.setColor(fora);
			desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
			atualizarLuzJogador(alfaCentro, fora);
			desenho.drawImage(luzJogador, centroJogador.x - RAIO_LUZ_JOGADOR,
					centroJogador.y - RAIO_LUZ_JOGADOR, null);
			desenho.setComposite(AlphaComposite.DstOut);
			if (Game.sceneManager != null && Game.player != null)
				abrirLuzesLocais(desenho, centroJogador, Game.sceneManager.getCurrentScene(), Game.player, false);
		} finally {
			desenho.dispose();
		}
		g.drawImage(camadaEscura,0,0,null);
	}

	static void abrirLuzesLocais(Graphics2D g, Point centro, Scene cena, entidades.Player jogador, boolean subsolo) {
		double zoom = cena.getZoom();
		var tochaNaMao = jogador.getTochaNaMao();
		if (jogadorCarregaLampiao(cena)) {
			abrirLuz(g, centro.x, centro.y, (float) ((subsolo ? RAIO_LAMPIAO_SUBSOLO : RAIO_LAMPIAO) * zoom));
		} else if (tochaNaMao != null && !tochaNaMao.tochaApagada()) {
			abrirLuz(g, centro.x, centro.y, (float) ((subsolo ? 320 : 215) * zoom));
		} else if (subsolo) {
			abrirLuz(g, centro.x, centro.y, (float) (52 * zoom), 180);
		}

		for (var objeto : cena.getObjetosConstrucao()) {
			if (objeto instanceof objetos.Tocha tocha && tocha.estaAcesa()) {
				Point chama = tocha.getCentroChama();
				abrirLuz(g, (chama.x - cena.getCameraRenderX()) * zoom,
						(chama.y - cena.getCameraRenderY()) * zoom, (float) ((subsolo ? 285 : 185) * zoom));
			}
		}
		abrirLuzDosLampioes(g, cena, subsolo);
		if (cena instanceof Pier pier) {
			Point luz = pier.centroDaLuzDoFarol();
			abrirLuz(g, (luz.x - cena.getCameraRenderX()) * zoom,
					(luz.y - cena.getCameraRenderY()) * zoom, (float) (110 * zoom), 200);
		}
		for (var bloco : cena.getPlataformasTiles()) {
			if (bloco instanceof plataformaTiles.ForjaRustica forja && forja.estaPronta()
					&& !forja.estaDestruido() && !forja.estaQuebrando()) {
				Point fogo = forja.centroDoFogo();
				abrirLuz(g, (fogo.x - cena.getCameraRenderX()) * zoom,
						(fogo.y - cena.getCameraRenderY()) * zoom, (float) (100 * zoom), 160);
			}
		}
	}

	private static void abrirLuzDosLampioes(Graphics2D g, Scene cena, boolean subsolo) {
		double zoom = cena.getZoom();
		float raio = (float) ((subsolo ? RAIO_LAMPIAO_SUBSOLO : RAIO_LAMPIAO) * zoom);
		for (var objeto : cena.getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao && !objeto.estaDestruido()) {
				var area = objeto.getHitbox();
				abrirLuz(g, (area.getCenterX() - cena.getCameraRenderX()) * zoom,
						(area.getCenterY() - cena.getCameraRenderY()) * zoom, raio);
			}
		}
	}

	private static boolean jogadorCarregaLampiao(Scene cena) {
		var barra = cena.getHotbarSave();
		if (barra == null) return false;
		var menu = Game.inventoryMenuAtivo;
		return barra.temLampiao() || (menu != null && menu.getHotbar() == barra && menu.estaMovendoLampiao());
	}

	private void atualizarLuzJogador(int alfaCentro, Color fora) {
		if (alfaCentro == alfaCentroAnterior && fora.getAlpha() == alfaForaAnterior) return;

		Color centro = new Color(fora.getRed(), fora.getGreen(), fora.getBlue(), alfaCentro);
		Graphics2D desenho = luzJogador.createGraphics();
		try {
			desenho.setComposite(AlphaComposite.Src);
			desenho.setPaint(new RadialGradientPaint(RAIO_LUZ_JOGADOR, RAIO_LUZ_JOGADOR, RAIO_LUZ_JOGADOR,
					new float[] { 0f, 0.35f, 1f }, new Color[] { centro, centro, fora }));
			desenho.fillRect(0, 0, DIAMETRO_LUZ_JOGADOR, DIAMETRO_LUZ_JOGADOR);
		} finally {
			desenho.dispose();
		}
		alfaCentroAnterior = alfaCentro;
		alfaForaAnterior = fora.getAlpha();
	}

	static void abrirLuz(Graphics2D g, double x, double y, float raio) {
		abrirLuz(g, x, y, raio, 255);
	}

	private static void abrirLuz(Graphics2D g, double x, double y, float raio, int intensidade) {
		int esquerda = (int) (x - raio);
		int topo = (int) (y - raio);
		int diametro = (int) (raio * 2);
		if (!g.hitClip(esquerda, topo, diametro, diametro)) return;

		g.setPaint(new RadialGradientPaint(new java.awt.geom.Point2D.Double(x, y), raio,
				new float[] { 0, .6f, 1 },
				new Color[] { new Color(255, 255, 255, intensidade),
						new Color(255, 255, 255, intensidade * 225 / 255), new Color(255, 255, 255, 0) }));
		g.fillOval(esquerda, topo, diametro, diametro);
	}

	public void renderRelogio(Graphics g) {

		int horas = (int) getHora();

		String horario = DIAS[dia % DIAS.length] + String.format(" %02dh", horas)
				+ (estaChovendo() ? " Chuva" : "");

		Graphics2D desenho = (Graphics2D) g.create();

		try {
			int x = Game.CANVASWIDTH - LARGURA_RELOGIO - MARGEM_RELOGIO;
			desenho.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
					java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
			Hotbar.desenharFundoPainel(desenho, x, MARGEM_RELOGIO, LARGURA_RELOGIO, ALTURA_RELOGIO);
			desenho.setFont(FONTE_RELOGIO);
			while (desenho.getFontMetrics().stringWidth(horario) > LARGURA_RELOGIO - 10) {
				desenho.setFont(desenho.getFont().deriveFont(desenho.getFont().getSize2D() - 1));
			}
			var medidas = desenho.getFontMetrics();
			desenho.setColor(TEXTO_RELOGIO);
			desenho.drawString(horario, x + (LARGURA_RELOGIO - medidas.stringWidth(horario)) / 2,
					MARGEM_RELOGIO + (ALTURA_RELOGIO + medidas.getAscent() - medidas.getDescent()) / 2);
		} finally {
			desenho.dispose();
		}
	}

	public static int baseRelogio() {
		return MARGEM_RELOGIO + ALTURA_RELOGIO;
	}

	public int getTempoSalvo() {
		return (int) tempo;
	}

	public int getDiaSalvo() {
		return dia;
	}

	public int getSementeChuva() {
		return sementeChuva;
	}

	public boolean tempoSalvoValido(int valor) {
		return valor >= 0 && valor < TICKS_POR_DIA;
	}

	public void restaurarTempo(int valor) {
		restaurarCalendario(valor, 0, ThreadLocalRandom.current().nextInt());
	}

	public void restaurarCalendario(int valor, int dia) {
		restaurarCalendario(valor, dia, sementeChuva);
	}

	public void restaurarCalendario(int valor, int dia, int sementeChuva) {
		if (!tempoSalvoValido(valor)) {
			throw new IllegalArgumentException("Horário inválido no save.");
		}
		if (dia < 0) throw new IllegalArgumentException("Dia inválido no save.");
		tempo = valor;
		this.dia = dia;
		this.sementeChuva = sementeChuva;
		diasDeChuva = sortearDiasDeChuva();
	}
}
