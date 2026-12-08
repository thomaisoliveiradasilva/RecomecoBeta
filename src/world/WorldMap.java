package world;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;

public class WorldMap extends Scene {

	BufferedImage mapa; // ADICIONANDO O MAPA
	private final BufferedImage arteCompleta;
	private final int margemDaArte;
	private final java.awt.Shape aguaNoMapa;
	private final java.awt.Rectangle[] areasEntradas;
	private Player player; // ADICIONANDO O PLAYER
	private CameraTopDown camera; // ADICIONANDO A CÂMERA

	private static final boolean MOSTRAR_COLISOES = false;

	private static final int LARGURA_PES = 5;
	private static final int ALTURA_PES = 2;
	private static final int RECUO_PES = 0;
	private final veiculos.CaravanaMapa caravana;
	private String avisoViagem = "";

	private static final String[] NOMES_ENTRADAS = { "Píer", "Praia Pequena", "Praia Coqueiral", "Ponta de Pedra",
			"Floresta de Bambus", "Sob a Ponte", "Floresta" };

	private static final SceneType[] DESTINOS_ENTRADAS = { SceneType.PIER, SceneType.BEACHPEQUENA,
			SceneType.BEACHCOQUEIRAL, SceneType.PONTADEPEDRA, SceneType.FOREST_BAMBU, SceneType.SOB_A_PONTE,
			SceneType.FLORESTA };
	private static final PontoDesembarque[] CAIS = PontoDesembarque.values();
	private static final RegiaoMapa[] REGIOES = RegiaoMapa.values();
	private static final java.awt.Rectangle AREA_PONTE = new java.awt.Rectangle(168, 153, 12, 25);
	private static final java.awt.Rectangle AREA_FLORESTA = new java.awt.Rectangle(205, 170, 30, 20);
	private static final int DISTANCIA_SAIDA_FLORESTA = 5;

	private boolean voltouDoCenario = false;
	private int entradaEmAproximacao = -1;
	private boolean aproximacaoPelaDireita;

	// ULTIMA POSIÇÃO DO PLAYER NO MAPA TOPDOWN
	private double ultimaPosicaoX;
	private double ultimaPosicaoY;
	private volatile long numeroRetornos;

	// ENTRADA PARA O PIER INICIAL DO JOGO
	private int entradaPierX = 60;
	private int entradaPierY = 65;
	private int entradaPierWidth = 20;
	private int entradaPierHeight = 20;

	// ENTRADA PARA PRAIA PEQUENA
	private int entradaPraiaPequenaX = 30;
	private int entradaPraiaPequenaY = 80;
	private int entradaPraiaPequenaWidth = 20;
	private int entradaPraiaPequenaHeight = 30;

	// ENTRADA PARA PRAIA COQUERIAL
	private int entradaPraiaCoqueiralX = 90;
	private int entradaPraiaCoqueiralY = 80;
	private int entradaPraiaCoqueiralWidth = 20;
	private int entradaPraiaCoqueiralHeight = 60;

	// ENTRADA PARA PONTA DE PEDRA
	private int entradaPontaDePedraX = 35;
	private int entradaPontaDePedraY = 120;
	private int entradaPontaDePedraWidth = 25;
	private int entradaPontaDePedraHeight = 50;

	// ENTRADA PARA FLORESTA DOS BAMBUS
	private int entradaFlorestaX = 110;
	private int entradaFlorestaY = 130;
	private int entradaFlorestaWidth = 30;
	private int entradaFlorestaHeight = 25;

	// AREA DA COLISÇÃO COM A FLORESTA DE BAMBU
	private int florestaX = 110;
	private int florestaY = 140;
	private int florestaWidth = 15;
	private int florestaHeight = 5;

	// CONTRUTOR
	public WorldMap(Player player, Hotbar hotbar) {

		super(hotbar);
		this.player = player;
		caravana = new veiculos.CaravanaMapa(player);
		arteCompleta = new Spritsheet("/res/mapacontinentedefinitivo.png").spritsheet;
		// A nova arte ganhou mar no topo e na esquerda. As posições em terra continuam no referencial anterior.
		margemDaArte = Math.max(0, arteCompleta.getHeight() - 388);
		mapa = arteCompleta.getSubimage(margemDaArte, margemDaArte,
				arteCompleta.getWidth() - margemDaArte, arteCompleta.getHeight() - margemDaArte);
		aguaNoMapa = contornoDaAgua(mapa);
		areasEntradas = montarAreasEntradas();
		camera = new CameraTopDown(mapa.getWidth(), mapa.getHeight());

	}

	BufferedImage getArteCompleta() { return arteCompleta; }
	int getMargemDaArte() { return margemDaArte; }

	private java.awt.Rectangle getPesNoMapa() {
		int larguraSprite = player.mapaIdle[0].getWidth();
		int alturaSprite = player.mapaIdle[0].getHeight();

		int x = player.getX() + larguraSprite / 2 - LARGURA_PES / 2;
		int y = player.getY() + alturaSprite - RECUO_PES - ALTURA_PES;

		return new java.awt.Rectangle(x, y, LARGURA_PES, ALTURA_PES);
	}

	private java.awt.Rectangle[] getAreasEntradas() {
		return areasEntradas;
	}

	private java.awt.Rectangle[] montarAreasEntradas() {
		java.awt.Rectangle[] existentes = {
				new java.awt.Rectangle(entradaPierX, entradaPierY, entradaPierWidth, entradaPierHeight),

				new java.awt.Rectangle(entradaPraiaPequenaX, entradaPraiaPequenaY, entradaPraiaPequenaWidth,
						entradaPraiaPequenaHeight),

				new java.awt.Rectangle(entradaPraiaCoqueiralX, entradaPraiaCoqueiralY, entradaPraiaCoqueiralWidth,
						entradaPraiaCoqueiralHeight),

				new java.awt.Rectangle(entradaPontaDePedraX, entradaPontaDePedraY, entradaPontaDePedraWidth,
						entradaPontaDePedraHeight),

				new java.awt.Rectangle(entradaFlorestaX, entradaFlorestaY, entradaFlorestaWidth,
						entradaFlorestaHeight), AREA_PONTE, AREA_FLORESTA };
		var areas = java.util.Arrays.copyOf(existentes, existentes.length + REGIOES.length + CAIS.length);
		for (int i = 0; i < REGIOES.length; i++) areas[existentes.length + i] = REGIOES[i].entrada(margemDaArte);
		for (int i = 0; i < CAIS.length; i++)
			areas[existentes.length + REGIOES.length + i] = CAIS[i].entrada(margemDaArte);
		return areas;
	}

	private String nomeDaEntrada(int entrada) {
		if (entrada < NOMES_ENTRADAS.length) return NOMES_ENTRADAS[entrada];
		int nova = entrada - NOMES_ENTRADAS.length;
		return nova < REGIOES.length ? REGIOES[nova].nome : CAIS[nova - REGIOES.length].nomeCais();
	}

	private void ativarEntrada(int entrada) {
		int nova = entrada - DESTINOS_ENTRADAS.length;
		if (nova >= REGIOES.length) {
			if (temCarrocasViagem()) {
				avisarViagem("Deixe a caravana antes de entrar no píer.");
			} else {
				Game.sceneManager.getCais(CAIS[nova - REGIOES.length]).entrarDaTerra(player);
			}
			return;
		}
		ultimaPosicaoX = player.getXPreciso();
		ultimaPosicaoY = player.getYPreciso();
		SceneType destino = nova < 0 ? DESTINOS_ENTRADAS[entrada] : REGIOES[nova].tipo();
		Game.sceneManager.changeScene(destino, aproximacaoPelaDireita);
	}

	public boolean temCarrocasViagem() {
		return caravana.temCarrocas();
	}

	public java.util.List<veiculos.Carroca> getCarrocasViagem() {
		return caravana.getCarrocas();
	}

	public void receberCarrocasViagem(java.util.List<veiculos.Carroca> carrocas) {
		caravana.definirCarrocas(carrocas);
	}

	public void limparCarrocasViagem() {
		caravana.limpar();
	}

	public void avisarViagem(String mensagem) {
		avisoViagem = mensagem;
	}

	private int getEntradaEmContato() {
		java.awt.Rectangle pes = getPesNoMapa();
		java.awt.Rectangle[] entradas = getAreasEntradas();

		int escolhida = -1;
		double menorDistancia = Double.MAX_VALUE;

		for (int i = 0; i < entradas.length; i++) {
			if (!pes.intersects(entradas[i])) {
				continue;
			}

			double dx = pes.getCenterX() - entradas[i].getCenterX();
			double dy = pes.getCenterY() - entradas[i].getCenterY();
			double distancia = dx * dx + dy * dy;

			// Se houver sobreposição entre entradas, escolhe a mais próxima.
			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				escolhida = i;
			}
		}

		return escolhida;
	}

	public void voltarWorldMap() {

		player.restaurarPosicaoNoMapa(ultimaPosicaoX, ultimaPosicaoY);
		entradaEmAproximacao = -1;
		caravana.reiniciarCaminho();
		numeroRetornos++;

		voltouDoCenario = true;

		camera = new CameraTopDown(mapa.getWidth(), mapa.getHeight());
		camera.tick(player);

	}

	boolean sairDoCais(PontoDesembarque ponto) {
		if (!Game.sceneManager.changeScene(SceneType.WORLD_MAP)) return false;
		ultimaPosicaoX = ponto.terraX - margemDaArte - player.mapaIdle[0].getWidth() / 2;
		ultimaPosicaoY = ponto.terraY - margemDaArte - player.mapaIdle[0].getHeight() + ALTURA_PES / 2;
		return true;
	}

	void prepararRetornoDaFloresta(boolean direita) {
		int centroX = direita ? AREA_FLORESTA.x + AREA_FLORESTA.width + DISTANCIA_SAIDA_FLORESTA
				: AREA_FLORESTA.x - DISTANCIA_SAIDA_FLORESTA;
		int pesY = 184;
		ultimaPosicaoX = centroX - player.mapaIdle[0].getWidth() / 2;
		ultimaPosicaoY = pesY - player.mapaIdle[0].getHeight() + RECUO_PES;
	}

	public long getNumeroRetornos() {
		return numeroRetornos;
	}

	public boolean colideComPier() {
		return getPesNoMapa().intersects(getAreasEntradas()[0]);
	}

	public boolean colideComPraiaPequena() {
		return getPesNoMapa().intersects(getAreasEntradas()[1]);
	}

	public boolean colideComCoqueiral() {
		return getPesNoMapa().intersects(getAreasEntradas()[2]);
	}

	public boolean colideComPontaDePedra() {
		return getPesNoMapa().intersects(getAreasEntradas()[3]);
	}

	public boolean colideComFlorestaBambu() {
		java.awt.Rectangle bloqueio = new java.awt.Rectangle(florestaX, florestaY, florestaWidth, florestaHeight);

		return getPesNoMapa().intersects(bloqueio);
	}

	private boolean colideComAgua() {
		java.awt.Rectangle pes = getPesNoMapa();

		for (int y = pes.y; y < pes.y + pes.height; y++) {
			for (int x = pes.x; x < pes.x + pes.width; x++) {
				if (ehAgua(x, y)) {
					return true;
				}
			}
		}

		return false;
	}

	// VERIFICA SE UM PIXEL DO MAPA É ÁGUA
	private boolean ehAgua(int x, int y) {

		// EVITA CONSULTAR UMA POSIÇÃO FORA DA IMAGEM
		if (x < 0 || y < 0 || x >= mapa.getWidth() || y >= mapa.getHeight()) {
			return true;
		}

		// REMOVE A TRANSPARÊNCIA E MANTÉM SOMENTE A COR RGB
		int cor = mapa.getRGB(x, y) & 0xFFFFFF;

		return cor == 0xBB7547 || ehAzulDaAgua(cor);
	}

	static boolean ehAzulDaAgua(int cor) {
		return cor == 0x146CDA || cor == 0x285CC4 || cor == 0x1056AE;
	}

	static java.awt.Shape contornoDaAgua(BufferedImage imagem) {
		var agua = new java.awt.geom.Path2D.Double();
		for (int y = 0; y < imagem.getHeight(); y++) {
			int x = 0;
			while (x < imagem.getWidth()) {
				if (!ehAzulDaAgua(imagem.getRGB(x, y) & 0xFFFFFF)) {
					x++;
					continue;
				}
				int inicio = x++;
				while (x < imagem.getWidth() && ehAzulDaAgua(imagem.getRGB(x, y) & 0xFFFFFF)) x++;
				agua.append(new Rectangle(inicio, y, x - inicio, 1), false);
			}
		}
		return agua;
	}

	public boolean posicaoSaveValida(int x, int y) {
		return x >= 0 && y >= 0 && x + player.getWidth() <= mapa.getWidth()
				&& y + player.getHeight() <= mapa.getHeight();
	}

	public void restaurarPosicaoSave(int x, int y) {
		if (!posicaoSaveValida(x, y)) {
			throw new IllegalArgumentException("Posição inválida no save.");
		}

		player.iniciarIdleAoEntrar();
		player.setX(x);
		player.setY(y);

		ultimaPosicaoX = x;
		ultimaPosicaoY = y;
		voltouDoCenario = false;

		camera.tick(player);
	}

	@Override
	public void salvarEstadoMundo(save.DadosSave dados, String chave) {

		super.salvarEstadoMundo(dados, chave);

		save.ObjetosSave.salvarLista(dados, chave + ".caravana", caravana.getCarrocas());
	}

	@Override
	public Runnable prepararEstadoMundo(save.DadosSave dados, String chave, save.ContextoMundo contexto) {

		Runnable restaurarBase = super.prepararEstadoMundo(dados, chave, contexto);

		java.util.List<veiculos.Carroca> novas = dados.contem(chave + ".caravana.quantidade")
				? save.ObjetosSave.lerLista(dados, chave + ".caravana", veiculos.Carroca.class, this, contexto, 5)
				: java.util.List.of();

		contexto.depois(() -> {
			if (!novas.isEmpty() && !novas.equals(novas.get(0).listarFilaViagem())) {

				throw new IllegalArgumentException("Caravana incompleta no save.");
			}
		});

		return () -> {
			restaurarBase.run();
			caravana.definirCarrocas(novas);
		};
	}

	@Override
	public void tick() {

		// GUARDA A POSIÇÃO ANTES DO MOVIMENTO
		int antigaX = player.getX();
		int antigaY = player.getY();
		int framePassoAntes = player.mapaIndex;

		// MOVIMENTAÇÃO DO PLAYER
		player.tickTopDown();

		// LIMITE SUPERIOR DO MAPA
		if (player.getY() < 0) {
			player.setY(0);
		}

		// LIMITE INFERIOR DO MAPA
		if (player.getY() + player.getHeight() > mapa.getHeight()) {
			player.setY(mapa.getHeight() - player.getHeight());
		}

		// LIMITE ESQUERDO DO MAPA
		if (player.getX() < 0) {
			player.setX(0);
		}

		// LIMITE DIREITO DO MAPA
		if (player.getX() + player.getWidth() > mapa.getWidth()) {
			player.setX(mapa.getWidth() - player.getWidth());
		}

		// COLISÃO COM A FLORESTA OU COM A ÁGUA
		if (colideComFlorestaBambu() || colideComAgua()) {
			player.setX(antigaX);
			player.setY(antigaY);
			player.andandoTopDown = false;
			// TOCA A CONFIRMAÇÃO DA ENTRADA NO CENÁRIO.
		}

		// SOM SINCRONIZADO COM A CAMINHADA NO MAPA.
		boolean mudouFramePasso = player.mapaIndex != framePassoAntes;
		boolean frameDePisada = player.mapaIndex == 0 || player.mapaIndex == 2;

		// CONFERE SE HÁ ESPAÇO PARA CONTINUAR NA DIREÇÃO DO MOVIMENTO.
		boolean movimentoLivre = (player.right && !player.left && player.getX() + player.getWidth() < mapa.getWidth())
				|| (player.left && !player.right && player.getX() > 0)
				|| (player.up && !player.down && player.getY() > 0)
				|| (player.down && !player.up && player.getY() + player.getHeight() < mapa.getHeight());

		if (player.andandoTopDown && movimentoLivre && mudouFramePasso && frameDePisada) {
			audios.Audio.tocarPassoNaAreia();
		}

		caravana.atualizar();

		// CÂMERA
		camera.tick(player);

		// O nome e a confirmação consultam exatamente a mesma entrada.
		int entrada = getEntradaEmContato();
		if (entrada != entradaEmAproximacao) {
			entradaEmAproximacao = entrada;
			if (entrada >= 0) {
				double centroAnterior = getPesNoMapa().getCenterX() + antigaX - player.getX();
				aproximacaoPelaDireita = centroAnterior > getAreasEntradas()[entrada].getCenterX();
			}
		}

		if (entrada >= 0 && player.action) {
			audios.Audio.tocarConfirmar();
			ativarEntrada(entrada);
			return;
		}

	}

	@Override
	public java.awt.Point getCentroPlayerNaTela(Player player) {
		return new java.awt.Point((int)Math.round(Game.getJogadorVisualX(player) - camera.getRenderX(player) + player.mapaIdle[0].getWidth() / 2.0),
				(int)Math.round(Game.getJogadorVisualY(player) - camera.getRenderY(player) + player.mapaIdle[0].getHeight() / 2.0));
	}

	private void renderNomeEntrada(Graphics g) {
		int escolhida = getEntradaEmContato();

		if (escolhida < 0) {
			return;
		}

		Graphics desenho = g.create();

		try {
			String nome = nomeDaEntrada(escolhida);
			java.awt.Rectangle entrada = getAreasEntradas()[escolhida];

			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			java.awt.FontMetrics fonte = desenho.getFontMetrics();

			int largura = Math.max(64, fonte.stringWidth(nome) + 20);
			int altura = 32;

			int px = (int)Math.round(entrada.x + (entrada.width - largura) / 2.0 - camera.getRenderX(player));
			int py = (int)Math.round(entrada.y - altura - 4 - camera.getRenderY(player));

			px = Math.max(0, Math.min(px, Game.CANVASWIDTH - largura));
			py = Math.max(0, Math.min(py, Game.CANVASHEIGHT - altura));

			int textoX = px + (largura - fonte.stringWidth(nome)) / 2;
			int textoY = py + (altura - fonte.getHeight()) / 2 + fonte.getAscent();

			desenho.setColor(Color.BLACK);
			desenho.drawString(nome, textoX + 1, textoY + 1);

			desenho.setColor(Color.WHITE);
			desenho.drawString(nome, textoX, textoY);
		} finally {
			desenho.dispose();
		}
	}

	@Override
	public void render(Graphics g) {
		Graphics mundo = g.create();

		try {
			((java.awt.Graphics2D)mundo).translate(-camera.getRenderX(player), -camera.getRenderY(player));

			graficos.SpritePixel.desenhar(mundo, mapa, 0, 0, null);
			tiles.Mar.renderizarReflexosNoMapa(mundo, aguaNoMapa);
			desenharNovosPontos(mundo);
			caravana.render(mundo, false);
			player.renderTopDown(mundo);
			caravana.render(mundo, true);
		} finally {
			mundo.dispose();
		}

		Game.cicloDiaNoite.renderEscuridao(g, getCentroPlayerNaTela(player), this, player);

		renderColisoes(g);
		renderNomeEntrada(g);

		if (!avisoViagem.isEmpty()) {
			Graphics aviso = g.create();

			try {
				aviso.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));

				aviso.setColor(Color.BLACK);
				aviso.drawString(avisoViagem, 9, Game.CANVASHEIGHT - 11);

				aviso.setColor(Color.WHITE);
				aviso.drawString(avisoViagem, 8, Game.CANVASHEIGHT - 12);
			} finally {
				aviso.dispose();
			}
		}
	}

	private void desenharNovosPontos(Graphics g) {
		for (int i = DESTINOS_ENTRADAS.length; i < DESTINOS_ENTRADAS.length + REGIOES.length; i++) {
			var area = areasEntradas[i];
			int x = (int) area.getCenterX();
			int y = (int) area.getCenterY();
			g.setColor(new Color(0x282633));
			g.fillPolygon(new int[] {x, x + 3, x, x - 3}, new int[] {y - 3, y, y + 3, y}, 4);
			g.setColor(new Color(0xffdf96));
			g.fillRect(x - 1, y - 1, 3, 3);
		}
		for (var ponto : CAIS)
			PontoDesembarque.desenharMarcador(g, ponto.terraX - margemDaArte, ponto.terraY - margemDaArte);
	}

	private void renderColisoes(Graphics g) {
		if (!MOSTRAR_COLISOES) {
			return;
		}

		Graphics desenho = g.create();

		try {
			desenho.translate(-camera.x, -camera.y);

			java.awt.Rectangle[] entradas = getAreasEntradas();
			int ativa = getEntradaEmContato();

			for (int i = 0; i < entradas.length; i++) {
				java.awt.Rectangle area = entradas[i];

				desenho.setColor(i == ativa ? new Color(0, 255, 0, 70) : new Color(255, 255, 0, 45));

				desenho.fillRect(area.x, area.y, area.width, area.height);

				desenho.setColor(i == ativa ? Color.GREEN : Color.YELLOW);
				desenho.drawRect(area.x, area.y, area.width - 1, area.height - 1);
			}

			// Área que bloqueia o movimento na floresta.
			desenho.setColor(Color.RED);
			desenho.drawRect(florestaX, florestaY, florestaWidth - 1, florestaHeight - 1);

			java.awt.Rectangle pes = getPesNoMapa();

			desenho.setColor(new Color(0, 255, 255, 100));
			desenho.fillRect(pes.x, pes.y, pes.width, pes.height);

			desenho.setColor(Color.CYAN);
			desenho.drawRect(pes.x, pes.y, pes.width - 1, pes.height - 1);
		} finally {
			desenho.dispose();
		}
	}

}
