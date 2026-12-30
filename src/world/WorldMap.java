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

	private boolean passagemPeloLeste;
	private boolean naJangada;
	private int tempoRemada;
	private int rumoRioX;
	private int rumoRioY;
	private int impulsoRio;
	private static final int[] DESVIOS_DO_RIO = {0, -1, 1, -2, 2};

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
				new java.awt.Rectangle(PontoDesembarque.PIER_PRINCIPAL_TERRA_X - margemDaArte - 7,
						PontoDesembarque.PIER_PRINCIPAL_TERRA_Y - margemDaArte - 5, 15, 12),

				new java.awt.Rectangle(entradaPraiaPequenaX, entradaPraiaPequenaY, entradaPraiaPequenaWidth,
						entradaPraiaPequenaHeight),

				new java.awt.Rectangle(entradaPraiaCoqueiralX, entradaPraiaCoqueiralY, entradaPraiaCoqueiralWidth,
						entradaPraiaCoqueiralHeight),

				new java.awt.Rectangle(entradaPontaDePedraX, entradaPontaDePedraY, entradaPontaDePedraWidth,
						entradaPontaDePedraHeight),

				new java.awt.Rectangle(entradaFlorestaX, entradaFlorestaY, entradaFlorestaWidth,
						entradaFlorestaHeight), AREA_PONTE, AREA_FLORESTA };
		var areas = java.util.Arrays.copyOf(existentes, existentes.length + REGIOES.length + CAIS.length);
        for(int i=0;i<existentes.length;i++){
            areas[i]=new java.awt.Rectangle(existentes[i]);
            areas[i].grow(4,4);
        }
        areas[0].translate(2,-6);
		for (int i = 0; i < REGIOES.length; i++) {
			areas[existentes.length + i] = REGIOES[i] == RegiaoMapa.LAGOA_DO_RIO
					? new java.awt.Rectangle(279 - margemDaArte, 208 - margemDaArte, 68, 14)
					: REGIOES[i].entrada(margemDaArte);
		}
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
			if (!pes.intersects(entradas[i]) || !podeAcionarEntrada(i, pes)) {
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

	private boolean podeAcionarEntrada(int indice, java.awt.Rectangle pes) {
		int nova = indice - DESTINOS_ENTRADAS.length;
		if (nova < 0 || nova >= REGIOES.length) return true;
		RegiaoMapa regiao = REGIOES[nova];
		if (regiao == RegiaoMapa.FLORESTA_DA_MONTANHA || regiao.exigeJangada()) return false;
		if (regiao == RegiaoMapa.LAGOA_DO_RIO)
			return pes.getCenterX() + margemDaArte <= 295 || pes.getCenterX() + margemDaArte >= 331;
		if (!regiao.entradaNaCaverna()) return true;
		if (!PassagemDaMontanha.nasMontanhas(pes, margemDaArte)) return false;
		var contato = areasEntradas[indice].intersection(pes);
		for (int y = contato.y; y < contato.y + contato.height; y++) {
			for (int x = contato.x; x < contato.x + contato.width; x++) {
				if ((mapa.getRGB(x, y) & 0xffffff) == 0x060608) return true;
			}
		}
		return false;
	}

	private boolean contatoConiferas;
    private boolean ladoMontanha;

    private void atualizarConiferas(java.awt.Rectangle antes,int x,int y) {
        var agora=getPesNoMapa();
        if(antes.equals(agora))return;
        ladoMontanha=PassagemDaMontanha.nasMontanhas(antes,margemDaArte);
        contatoConiferas=ladoMontanha!=PassagemDaMontanha.nasMontanhas(agora,margemDaArte)
                || (!ladoMontanha && PassagemDaMontanha.tocouConiferas(agora,margemDaArte)
                    && !PassagemDaMontanha.tocouConiferas(antes,margemDaArte));
        if(contatoConiferas) {
            passagemPeloLeste=agora.getCenterX()+margemDaArte>=343;
            player.setX(x);
            player.setY(y);
        }
    }

    void prepararRetornoDaFlorestaDaMontanha(boolean ladoMontanhas) {
		int x = ladoMontanhas ? PassagemDaMontanha.SAIDA_MONTANHAS_X : PassagemDaMontanha.SAIDA_VALE_X;
		int y = ladoMontanhas ? PassagemDaMontanha.SAIDA_MONTANHAS_Y : PassagemDaMontanha.SAIDA_VALE_Y;
		if (passagemPeloLeste) {
			x = ladoMontanhas ? 380 : 377;
			y = ladoMontanhas ? 137 : 179;
		}
		ultimaPosicaoX = x - margemDaArte - player.mapaIdle[0].getWidth() / 2;
		ultimaPosicaoY = y - margemDaArte - player.mapaIdle[0].getHeight() + ALTURA_PES / 2;
	}

	boolean estaNaJangada() { return naJangada; }

	private void prepararPosicaoPorPes(int x, int y) {
		ultimaPosicaoX = x - margemDaArte - player.mapaIdle[0].getWidth() / 2;
		ultimaPosicaoY = y - margemDaArte - player.mapaIdle[0].getHeight() + ALTURA_PES / 2;
	}

	void prepararRetornoDeMargem(RegiaoMapa regiao, boolean direita) {
		naJangada = false;
		if (regiao == RegiaoMapa.LAGOA_DO_RIO) prepararPosicaoPorPes(direita ? 338 : 287, 214);
		else prepararPosicaoPorPes(direita ? 352 : 314, 195);
	}

	boolean sairDeJangada(boolean ponte) {
		if (!Game.sceneManager.changeScene(SceneType.WORLD_MAP)) return false;
		naJangada = true;
		impulsoRio = 0;
		rumoRioX = 0;
		rumoRioY = -1;
		prepararPosicaoPorPes(ponte ? 329 : 308, ponte ? 202 : 214);
		return true;
	}

	private boolean navegavelNoRio(int x, int y) {
		if (x < 236 || x > 345 || y < 124 || y > 238) return false;
		// O leito continua sob o desenho da ponte no mapa.
		if (y >= 189 && y <= 201 && Math.abs(x - (335 - (y - 189) / 2)) <= 2) return true;
		if (y < 188 && x < 325) return false;
		return ehAzulDaAgua(mapa.getRGB(x - margemDaArte, y - margemDaArte) & 0xffffff);
	}

	private RegiaoMapa entradaPeloRio(int x, int y) {
		if (y <= 130 && x >= 335) return RegiaoMapa.MONTANHA_DO_RIO;
		if (y >= 190 && y <= 205 && x >= 326) return RegiaoMapa.PONTE_DO_VILAREJO;
		if (y >= 205 && y <= 226 && x >= 295 && x <= 316) return RegiaoMapa.LAGOA_DO_RIO;
		if (y >= 231 && x >= 248 && x <= 271) return RegiaoMapa.ILHOTA_DO_RIO;
		return null;
	}

	private java.awt.Point centroDosPesNaArte() {
		var pes = getPesNoMapa();
		return new java.awt.Point((int) pes.getCenterX() + margemDaArte, (int) pes.getCenterY() + margemDaArte);
	}

	@Override public boolean comandoJangada(boolean sair) {
		if (!naJangada) return false;
		var ponto = centroDosPesNaArte();
		if (sair) {
			for (int distancia = 2; distancia <= 8; distancia++) {
				for (int dy = -distancia; dy <= distancia; dy++) {
					for (int dx = -distancia; dx <= distancia; dx++) {
						if (Math.abs(dx) + Math.abs(dy) != distancia) continue;
						var candidato = new java.awt.Rectangle(ponto.x + dx - margemDaArte - LARGURA_PES / 2,
								ponto.y + dy - margemDaArte - ALTURA_PES / 2, LARGURA_PES, ALTURA_PES);
						if (areaConiferasOuMontanha(candidato) || aguaNosPes(candidato)) continue;
						player.setX(player.getX() + dx);
						player.setY(player.getY() + dy);
						naJangada = false;
						impulsoRio = 0;
						return true;
					}
				}
			}
			avisarViagem("Encoste em uma margem para sair da jangada.");
			return true;
		}

		RegiaoMapa entrada = entradaPeloRio(ponto.x, ponto.y);
		if (entrada != null && !player.up && !player.down && !player.left && !player.right) {
			ultimaPosicaoX = player.getXPreciso();
			ultimaPosicaoY = player.getYPreciso();
			Game.sceneManager.changeScene(entrada.tipo());
		} else {
			impulsoRio = 18;
		}
		return true;
	}

	private boolean areaConiferasOuMontanha(java.awt.Rectangle area) {
		return PassagemDaMontanha.nasMontanhas(area, margemDaArte)
				|| PassagemDaMontanha.tocouConiferas(area, margemDaArte);
	}

	private void moverJangadaNoMapa() {
		int dx = (player.right ? 1 : 0) - (player.left ? 1 : 0);
		int dy = (player.down ? 1 : 0) - (player.up ? 1 : 0);
		if (dx != 0 || dy != 0) {
			rumoRioX = dx;
			rumoRioY = dy;
		} else if (impulsoRio > 0) {
			dx = rumoRioX;
			dy = rumoRioY;
		}
		if (impulsoRio > 0) impulsoRio--;
		if (++tempoRemada % 4 != 0 || dx == 0 && dy == 0) return;
		var centro = centroDosPesNaArte();
		int novoX = centro.x;
		int novoY = centro.y;
		if (dx != 0 && navegavelNoRio(novoX + dx, novoY)) novoX += dx;
		if (dy != 0) {
			for (int desvio : DESVIOS_DO_RIO) {
				if (navegavelNoRio(novoX + desvio, novoY + dy)) {
					novoX += desvio;
					novoY += dy;
					break;
				}
			}
		}
		player.setX(player.getX() + novoX - centro.x);
		player.setY(player.getY() + novoY - centro.y);
		avisoViagem = "";
		camera.tick(player);
	}

	private boolean retornoLivre(int x,int y){
        Rectangle pes=new Rectangle(x-3,y-2,7,5);
        return !aguaNosPes(pes) && !pes.intersects(florestaX,florestaY,florestaWidth,florestaHeight)
                && !PassagemDaMontanha.tocouConiferas(pes,margemDaArte);
    }

    void prepararDestinoDireto(SceneType tipo){
        if(tipo==SceneType.FLORESTA_DA_MONTANHA){prepararRetornoDaFlorestaDaMontanha(false);return;}
        int x,y;
        if(tipo==SceneType.PIER){x=PontoDesembarque.PIER_PRINCIPAL_TERRA_X;y=PontoDesembarque.PIER_PRINCIPAL_TERRA_Y;}
        else if(tipo==SceneType.SOB_A_PONTE){
            x=(int)AREA_PONTE.getCenterX()+margemDaArte;
            y=(int)AREA_PONTE.getCenterY()+margemDaArte;
        }
        else if(tipo==SceneType.VILAREJO || tipo==SceneType.FLORESTA_DO_RIO){
            var regiao=RegiaoMapa.valueOf(tipo.name());
            x=regiao.xNaArte;y=regiao.yNaArte;
        }else return;
        naJangada=false;
        for(int r=0;r<=36;r++)for(int dy=-r;dy<=r;dy++)for(int dx=-r;dx<=r;dx++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=r)continue;
            if(retornoLivre(x+dx-margemDaArte,y+dy-margemDaArte)){
                prepararPosicaoPorPes(x+dx,y+dy);return;
            }
        }
        prepararPosicaoPorPes(351,254);
    }

    private void corrigirRetorno(){
        if(naJangada || !Rota.ativa())return;
        if((player.getX()==0 && player.getY()==0) || colideComAgua() || colideComFlorestaBambu()){
            prepararDestinoDireto(SceneType.VILAREJO);
            player.restaurarPosicaoNoMapa(ultimaPosicaoX,ultimaPosicaoY);
        }
    }

    public void voltarWorldMap() {
        contatoConiferas=false;

		player.restaurarPosicaoNoMapa(ultimaPosicaoX, ultimaPosicaoY);
		corrigirRetorno();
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

	private boolean colideComAgua() { return aguaNosPes(getPesNoMapa()); }

	private boolean aguaNosPes(java.awt.Rectangle pes) {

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
		var ponto = centroDosPesNaArte();
		naJangada = naJangada && navegavelNoRio(ponto.x, ponto.y);
        corrigirRetorno();

		camera.tick(player);
	}

	@Override
	public void salvarEstadoMundo(save.DadosSave dados, String chave) {

		super.salvarEstadoMundo(dados, chave);

		save.ObjetosSave.salvarLista(dados, chave + ".caravana", caravana.getCarrocas());
		dados.logico(chave + ".jangadaFluvial", naJangada);
		dados.decimal(chave + ".retornoX", ultimaPosicaoX);
		dados.decimal(chave + ".retornoY", ultimaPosicaoY);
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
			if (dados.contem(chave + ".retornoX")) {
				ultimaPosicaoX = dados.decimal(chave + ".retornoX");
				ultimaPosicaoY = dados.decimal(chave + ".retornoY");
			}
			naJangada = dados.contem(chave + ".jangadaFluvial") && dados.logico(chave + ".jangadaFluvial");
		};
	}

	@Override
	public void tick() {
		if (naJangada) {
			moverJangadaNoMapa();
			return;
		}

		// GUARDA A POSIÇÃO ANTES DO MOVIMENTO
		int antigaX = player.getX();
		int antigaY = player.getY();
		int framePassoAntes = player.mapaIndex;
		var pesAntes = getPesNoMapa();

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

		atualizarConiferas(pesAntes,antigaX,antigaY);
        if(contatoConiferas && player.action) {
            if(Game.sceneManager.changeScene(SceneType.FLORESTA_DA_MONTANHA,ladoMontanha)){
                audios.Audio.tocarConfirmar();
                prepararRetornoDaFlorestaDaMontanha(ladoMontanha);
                contatoConiferas=false;
            }
            return;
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
        if (!contatoConiferas && escolhida < 0) {
			return;
		}

		Graphics desenho = g.create();

		try {
			String nome = contatoConiferas ? RegiaoMapa.FLORESTA_DA_MONTANHA.nome : nomeDaEntrada(escolhida);
			java.awt.Rectangle entrada = contatoConiferas ? getPesNoMapa() : getAreasEntradas()[escolhida];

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
			desenharNovosPontos(mundo);
			caravana.render(mundo, false);
			if (naJangada) {
				var pes = getPesNoMapa();
				graficos.SpritePixel.desenhar(mundo, graficos.ArteJangada.icone(),
						(int) pes.getCenterX() - 8, pes.y - 2, 16, 7, null);
			}
			player.renderTopDown(mundo);
			caravana.render(mundo, true);
		} finally {
			mundo.dispose();
		}

		Game.cicloDiaNoite.renderEscuridao(g, getCentroPlayerNaTela(player), this, player);

		renderColisoes(g);
		if (naJangada) {
			var ponto = centroDosPesNaArte();
			RegiaoMapa entrada = entradaPeloRio(ponto.x, ponto.y);
			CenarioDoAbrigo.placa(g, entrada == null ? "Setas  Remar  ·  K desembarcar" : "J  " + entrada.nome,
					Game.CANVASWIDTH / 2, Game.CANVASHEIGHT - 24);
		} else renderNomeEntrada(g);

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

	void mapaDosSelos(Graphics g){
        int x=285-margemDaArte,y=108-margemDaArte;
        g.drawImage(mapa,195,104,445,209,x,y,x+125,y+105,null);
    }
    private void desenharNovosPontos(Graphics g) {
        for(int i=0;i<areasEntradas.length;i++){
            if(i!=0 && i<DESTINOS_ENTRADAS.length+REGIOES.length)continue;
            var a=areasEntradas[i];
            PontoDesembarque.desenharMarcador(g,(int)a.getCenterX(),(int)a.getCenterY());
        }
        if(Game.inventoryMenuAtivo==null)return;
        var j=Game.inventoryMenuAtivo.getInventory().jornada();
        if(Rota.ativa()){
            var c=Game.inventoryMenuAtivo.getInventory().capitulo;
            for(var reg:new RegiaoMapa[]{RegiaoMapa.FLORESTA_DO_RIO,RegiaoMapa.FLORESTA_DA_MONTANHA}){
                boolean rio=reg==RegiaoMapa.FLORESTA_DO_RIO;
                if(!c.tem(rio?inventario.Capitulo.Marco.ARVORES:inventario.Capitulo.Marco.ROCHAS))continue;
                int x=reg.xNaArte-margemDaArte,y=reg.yNaArte-margemDaArte;
                g.setColor(new java.awt.Color(40,25,40));g.fillOval(x-5,y-5,11,11);
                g.setColor(c.etapa()>(rio?8:12)?java.awt.Color.CYAN:java.awt.Color.ORANGE);g.fillOval(x-3,y-3,7,7);
            }
        }
        if(j.aulaDisponivel()){
            var floresta=RegiaoMapa.FLORESTA_DA_MONTANHA;
            inventario.DialogoLenhador.marcador(g,floresta.xNaArte-margemDaArte,
                    floresta.yNaArte-margemDaArte,player.mapaIdle[0].getHeight());
        }
        if(!j.fogoAtivo())return;
        boolean vila=j.lareira()==1;
        int x=(vila?RegiaoMapa.VILAREJO.xNaArte:PontoDesembarque.PIER_PRINCIPAL_TERRA_X)-margemDaArte;
        int y=(vila?RegiaoMapa.VILAREJO.yNaArte:PontoDesembarque.PIER_PRINCIPAL_TERRA_Y)-margemDaArte;
        CenarioDoAbrigo.placa(g,vila?"▼ Casa do lenhador":"▼ Farol da vovó",x,y-17);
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
