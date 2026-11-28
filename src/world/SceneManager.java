package world;

import entidades.Player;
import inventario.Hotbar;

public class SceneManager {

	private Player player;
	private Scene currentScene;
	private WorldMap worldMap;
	private Pier pier;
	private PraiaPequena praiaPequena;
	private PraiaCoqueiral praiaCoqueiral;
	private PontaDePedra pontaDePedra;
	private ForestBambu forestBambu;
	private final Hotbar hotbar;
	private Runnable trocaEspecial;

	private enum Transicao {
		PARADA, VIRANDO_NA_PORTA, ESCURECENDO, CLAREANDO
	}

	private volatile Transicao transicao = Transicao.PARADA;
	private SceneType destino;
	private float opacidade;
	private long ultimoTempo;
	private static final int QUADROS_VIRADA_PORTA = 3;
	private static final int TICKS_POR_QUADRO_PORTA = 5;
	private int ticksViradaPorta;

	// TEMPO DE CADA ETAPA: 0,6 SEGUNDO.
	private static final double DURACAO_TRANSICAO = 0.7;

	public SceneManager(Player player, Hotbar hotbar) {
		this.player = player;
		player.setHotbar(hotbar);

		// CRIA OS CENARIOS
		worldMap = new WorldMap(player, hotbar);
		pier = new Pier(player, hotbar);
		forestBambu = new ForestBambu(player, hotbar);
		praiaPequena = new PraiaPequena(player, hotbar);
		praiaCoqueiral = new PraiaCoqueiral(player, hotbar);
		pontaDePedra = new PontaDePedra(player, hotbar);
		this.hotbar = hotbar;

		// CENÁRIO INICIAL
		currentScene = worldMap;
	}

	// USA NOMES FIXOS PARA IDENTIFICAR CADA CENÁRIO NO ARQUIVO.
	private java.util.Map<String, Scene> cenasParaSave() {
		java.util.Map<String, Scene> cenas = new java.util.LinkedHashMap<>();

		cenas.put("mapa", worldMap);
		cenas.put("pier", pier);
		cenas.put("praiaPequena", praiaPequena);
		cenas.put("praiaCoqueiral", praiaCoqueiral);
		cenas.put("pontaDePedra", pontaDePedra);
		cenas.put("forestBambu", forestBambu);

		return cenas;
	}

	private Scene resolverCena(SceneType tipo) {
		return switch (tipo) {
		case WORLD_MAP -> worldMap;
		case PIER -> pier;
		case BEACHPEQUENA -> praiaPequena;
		case BEACHCOQUEIRAL -> praiaCoqueiral;
		case PONTADEPEDRA -> pontaDePedra;
		case FOREST_BAMBU -> forestBambu;
		default -> null;
		};
	}

	// SALVA OS BAÚS INCLUSIVE DOS CENÁRIOS QUE NÃO ESTÃO ABERTOS.
	public void salvarBaus(save.DadosSave dados) {
		cenasParaSave().forEach((id, cena) -> cena.salvarBaus(dados, "cenas." + id + ".baus"));
	}

	// LÊ TODOS OS CENÁRIOS ANTES DE APLICAR QUALQUER ALTERAÇÃO.
	public Runnable prepararRestauracaoBaus(save.DadosSave dados) {
		java.util.Map<Scene, java.util.List<construcao.Bau>> preparados = new java.util.LinkedHashMap<>();

		cenasParaSave().forEach((id, cena) -> preparados.put(cena, Scene.lerBaus(dados, "cenas." + id + ".baus")));

		return () -> preparados.forEach((cena, lista) -> cena.restaurarBaus(lista));
	}

	// METODO TROCA DE CENA
	public void trocarCenaAgora(SceneType scene) {
		Scene origem = currentScene;
		Scene alvo = resolverCena(scene);

		if (alvo == null) {
			return;
		}

		java.util.List<veiculos.Carroca> chegando = java.util.List.of();

		java.awt.Point[] posicoesChegada = null;

		if (origem == worldMap && alvo instanceof SceneRecursos destinoRecursos && worldMap.temCarrocasViagem()) {

			chegando = worldMap.getCarrocasViagem();

			posicoesChegada = destinoRecursos.planejarChegadaCarrocas(chegando);

			if (posicoesChegada == null) {
				worldMap.avisarViagem("O cenário não possui chão para receber a carroça.");
				return;
			}
		}

		if (origem != null) {
			origem.setColetaContinua(false);
			origem.setDescarteContinuo(false);
		}

		if (origem instanceof SceneRecursos recursos) {
			if (alvo == worldMap) {
				if (worldMap.temCarrocasViagem()) {
					throw new IllegalStateException("Já existe uma caravana no mapa.");
				}

				java.util.List<veiculos.Carroca> saindo = recursos.retirarCarrocasParaViagem();

				worldMap.receberCarrocasViagem(saindo);
			}

			recursos.soltarCarrocas();
		}

		currentScene = alvo;

		switch (scene) {
		case WORLD_MAP -> worldMap.voltarWorldMap();
		case PIER -> pier.entradaNaPraia();
		case BEACHPEQUENA -> praiaPequena.entradaNaPraiaPequena();
		case BEACHCOQUEIRAL -> praiaCoqueiral.entradaNaPraiaCoqueiral();
		case PONTADEPEDRA -> pontaDePedra.entradaPontaDePedra();
		case FOREST_BAMBU -> forestBambu.entrarNaFlorestaBambu();
		default -> {
		}
		}

		if (!chegando.isEmpty() && alvo instanceof SceneRecursos recursos) {

			recursos.receberCarrocasDaViagem(chegando, posicoesChegada);

			worldMap.limparCarrocasViagem();
		}
		if (origem != alvo && alvo instanceof PontaDePedra ponta) ponta.renovarPedras();
        if (origem != alvo && alvo instanceof PraiaCoqueiral coqueiral) coqueiral.renovarArvores();
	}

	// INICIA A TRANSIÇÃO SEM TROCAR O CENÁRIO IMEDIATAMENTE.
	public boolean changeScene(SceneType scene) {
		if (scene == null || estaEmTransicao()) {
			return false;
		}

		Scene alvo = resolverCena(scene);

		if (alvo == null) {
			return false;
		}

		if (scene == SceneType.WORLD_MAP && currentScene instanceof SceneRecursos origem && player.estaPuxandoCarroca()
				&& origem.getCarrocasParaViagem().isEmpty()) {
			return false;
		}

		if (currentScene == worldMap && alvo instanceof SceneRecursos destinoRecursos && worldMap.temCarrocasViagem()) {

			if (destinoRecursos.planejarChegadaCarrocas(worldMap.getCarrocasViagem()) == null) {

				worldMap.avisarViagem("O cenário não possui chão para receber a carroça.");
				return false;
			}
		}

		worldMap.avisarViagem("");

		destino = scene;
		trocaEspecial = null;
		iniciarTransicao(false);
		return true;
	}

	public void atualizarMaquinasDoMundo() {
		java.util.Set<Scene> cenas = java.util.Collections
				.newSetFromMap(new java.util.IdentityHashMap<Scene, Boolean>());

		for (Scene cena : cenasParaSave().values()) {
			cena.reunirCenasComMaquinas(cenas);
		}

		if (currentScene != null) {
			currentScene.reunirCenasComMaquinas(cenas);
		}

		for (Scene cena : cenas) {
			cena.atualizarMaquinas(cena == currentScene);
		}
	}

	public boolean irPara(Scene cena, int x, int y) {
		return irPara(cena, x, y, false);
	}

	boolean atravessarPorta(Scene cena, int x, int y) {
		return irPara(cena, x, y, true);
	}

	private boolean irPara(Scene cena, int x, int y, boolean virarNaPorta) {
		if (cena == null || estaEmTransicao()) {
			return false;
		}

		destino = null;

		trocaEspecial = () -> {
			Scene origem = currentScene;
			if (origem instanceof SceneRecursos && cena instanceof SceneRecursos)
				origem.transferirCargaCarregada(player, cena);
			if (currentScene instanceof SceneRecursos recursos) {
				recursos.soltarCarrocas();
			}

			currentScene = cena;

			player.setX(x);
			player.setY(y);
			player.vy = 0;
			player.atualizarCargaAposTransicao();
			if (origem != cena && cena instanceof PontaDePedra ponta) ponta.renovarPedras();
            if (origem != cena && cena instanceof PraiaCoqueiral coqueiral) coqueiral.renovarArvores();
		};

		iniciarTransicao(virarNaPorta);
		return true;
	}

	public boolean entrarCasa(construcao.CasaDeMadeiraRustica casa) {
		if (casa == null || !casa.estaPronta() || estaEmTransicao()) {
			return false;
		}

		CasaInterior interior = casa.getInterior(player, hotbar, currentScene);

		interior.prepararRetorno(player.getX(), player.getY());

		return atravessarPorta(interior, interior.getEntradaX(), interior.getEntradaY());
	}

    public boolean entrarPortaInterior(construcao.PortaInterior porta) {
        if (porta == null || porta.ehSaida() || !porta.estaPronta() || porta.estaMarcadoParaDesmontar()
                || !currentScene.ambienteFechado() || estaEmTransicao()) return false;
        CasaInterior interior = porta.getInterior(player,hotbar,currentScene);
        interior.prepararRetorno(player.getX(),player.getY());
        return atravessarPorta(interior, interior.getEntradaX(), interior.getEntradaY());
    }

	private void iniciarTransicao(boolean virarNaPorta) {
		opacidade = 0.0f;
		ultimoTempo = System.nanoTime();

		player.setUp(false);
		player.setDown(false);
		player.setLeft(false);
		player.setRight(false);
		player.setAction(false);
		player.setCorridaPressionada(false);
		player.setUsoFerramentaContinuo(false);
		player.setPuloPressionado(false);

		currentScene.setColetaContinua(false);
		currentScene.setDescarteContinuo(false);

		if (virarNaPorta) {
			ticksViradaPorta = 0;
			player.definirQuadroViradaPorta(0);
			transicao = Transicao.VIRANDO_NA_PORTA;
		} else {
			transicao = Transicao.ESCURECENDO;
		}
	}

	public boolean estaEmTransicao() {
		return transicao != Transicao.PARADA;
	}

	public void tickTransicao() {

		if (!estaEmTransicao()) {
			return;
		}

		long agora = System.nanoTime();
		if (transicao == Transicao.VIRANDO_NA_PORTA) {
			int quadro = ++ticksViradaPorta / TICKS_POR_QUADRO_PORTA;
			if (quadro < QUADROS_VIRADA_PORTA) {
				player.definirQuadroViradaPorta(quadro);
			} else {
				audios.Audio.tocarAbrirPorta();
				ultimoTempo = agora;
				transicao = Transicao.ESCURECENDO;
			}
			return;
		}
		double segundos = (agora - ultimoTempo) / 1_000_000_000.0;
		ultimoTempo = agora;

		float passo = (float) (segundos / DURACAO_TRANSICAO);

		if (transicao == Transicao.ESCURECENDO) {
			opacidade = Math.min(1.0f, opacidade + passo);

			if (opacidade >= 1.0f) {
				// TROCA SOMENTE QUANDO A TELA ESTIVER PRETA.
				if (trocaEspecial != null) {
					trocaEspecial.run();
					trocaEspecial = null;
				} else {
					trocarCenaAgora(destino);
				}
				player.iniciarIdleAoEntrar();
				if (currentScene instanceof Subsolo subsolo) subsolo.iniciarEscaladaNaEntrada(player);

				// RESOLVE O APOIO ANTES DE MOSTRAR O NOVO CENÁRIO.
				if (!(currentScene instanceof WorldMap)) {
					for (plataformas.Plataforma plataforma : currentScene.getPlataformasConstrucao()) {

						if (!currentScene.plataformaEhTelhado(plataforma)) Collision.plataforma(player, plataforma);
					}
				}

				destino = null;
				transicao = Transicao.CLAREANDO;
			}
		} else if (transicao == Transicao.CLAREANDO) {
			opacidade = Math.max(0.0f, opacidade - passo);

			if (opacidade <= 0.0f) {
				transicao = Transicao.PARADA;
			}
		}
	}

	public void renderTransicao(java.awt.Graphics g) {
		if (!estaEmTransicao()) {
			return;
		}

		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();

		try {
			desenho.setComposite(java.awt.AlphaComposite.SrcOver.derive(opacidade));

			desenho.setColor(java.awt.Color.BLACK);
			desenho.fillRect(0, 0, main.Game.CANVASWIDTH, main.Game.CANVASHEIGHT);
		} finally {
			desenho.dispose();
		}
	}

	public void removerObjetoDosCenarios(objetos.Objeto objeto) {
		for (Scene cena : reunirCenasDoMundo()) {
			java.util.List<objetos.Objeto> lista = cena.getObjetosConstrucao();
			if (lista.contains(objeto)) lista.remove(objeto);
		}
	}

	public boolean temItemGuardadoOuSolto(items.TipoItem tipo) {
		return reunirCenasDoMundo().stream().anyMatch(cena -> cena.temItemGuardadoOuSolto(tipo));
	}

	private java.util.Set<Scene> reunirCenasDoMundo() {
		java.util.Set<Scene> cenas = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		for (Scene raiz : cenasParaSave().values()) raiz.reunirCenasComMaquinas(cenas);
		if (currentScene != null) currentScene.reunirCenasComMaquinas(cenas);
		return cenas;
	}

	// ACESSO DO WORLDMAP
	public WorldMap getWorldMap() {

		return worldMap;
	}

	// ACESSO Á PRAIA
	public Pier getBeach() {

		return pier;
	}

	// ACESSO A FLORESTA DOS BAMBUS
	public ForestBambu getForestBambu() {

		return forestBambu;
	}

	// ACESSO A PRAIA PEGUENA
	public PraiaPequena getPraiaPequena() {

		return praiaPequena;
	}

	// RETORNA A CENA ATUAL
	public Scene getCurrentScene() {

		return currentScene;

	}

	// SALVA TODOS OS CENÁRIOS, MESMO OS QUE NÃO ESTÃO ABERTOS.
	public void salvarMundo(save.DadosSave dados) {
		cenasParaSave().forEach((id, cena) -> cena.salvarEstadoMundo(dados, "mundo.cenas." + id));
	}

	// RESTAURA UM MUNDO COMPLETO SOMENTE APÓS VALIDAR TODAS AS REFERÊNCIAS.
	public Runnable prepararRestauracaoMundo(save.DadosSave dados) {
		save.ContextoMundo contexto = new save.ContextoMundo();
		java.util.List<Runnable> acoes = new java.util.ArrayList<>();
		cenasParaSave()
				.forEach((id, cena) -> acoes.add(cena.prepararEstadoMundo(dados, "mundo.cenas." + id, contexto)));
		contexto.resolver();
		return () -> acoes.forEach(Runnable::run);
	}

}
