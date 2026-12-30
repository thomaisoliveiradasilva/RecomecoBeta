package world;

import entidades.Player;
import inventario.Hotbar;

public class SceneManager {

	private Player player;
	private Scene currentScene;
	private WorldMap worldMap;
	private Pier pier;
	private final java.util.EnumMap<PontoDesembarque, CaisDeDesembarque> cais =
			new java.util.EnumMap<>(PontoDesembarque.class);
	private final CasaFarol casaFarol;
    private final CasaInterior casaLenhador;
    private final FerroVelho ferroVelho;
	private final Floresta floresta;
	private final SobAPonte sobAPonte;
	private final java.util.EnumMap<SceneType, RegiaoExploravel> regioes = new java.util.EnumMap<>(SceneType.class);
	private final BarracaInterior barraca;
	private PraiaPequena praiaPequena;
	private PraiaCoqueiral praiaCoqueiral;
	private PontaDePedra pontaDePedra;
	private final PassagemEntreIlhas passagemEntreIlhas;
	private final IlhaDaTravessia ilhaDaTravessia;
	private ForestBambu forestBambu;
	private final BambuzalProfundo bambuzalProfundo;
	private final Hotbar hotbar;
	private Runnable trocaEspecial;

	private enum Transicao {
		PARADA, ANIMANDO_ENTRADA, ESCURECENDO, CLAREANDO
	}

	private enum ModoEntrada {
		DIRETA, PORTA, CHAO
	}

	private volatile Transicao transicao = Transicao.PARADA;
	private SceneType destino;
	private boolean destinoPelaDireita;
	private float opacidade;
	private long ultimoTempo;
	private static final int QUADROS_VIRADA_PORTA = 3;
	private static final int TICKS_POR_QUADRO_PORTA = 5;
	private static final int TICKS_ENTRADA_AJOELHADA = 16;
	private int ticksAnimacaoEntrada;
	private ModoEntrada modoEntrada = ModoEntrada.DIRETA;

	// TEMPO DE CADA ETAPA: 0,6 SEGUNDO.
	private static final double DURACAO_TRANSICAO = 0.7;

	public SceneManager(Player player, Hotbar hotbar) {
		this.player = player;
		player.setHotbar(hotbar);

		// CRIA OS CENARIOS
		worldMap = new WorldMap(player, hotbar);
		pier = new Pier(player, hotbar);
		for (var ponto : PontoDesembarque.values())
			cais.put(ponto, new CaisDeDesembarque(player, hotbar, ponto, pier));
		casaFarol = new CasaFarol(player, hotbar, pier);
		floresta = new Floresta(player, hotbar);
		sobAPonte = new SobAPonte(player, hotbar);
		barraca = new BarracaInterior(player, hotbar);
		forestBambu = new ForestBambu(player, hotbar);
		bambuzalProfundo = new BambuzalProfundo(player, hotbar);
		praiaPequena = new PraiaPequena(player, hotbar);
		praiaCoqueiral = new PraiaCoqueiral(player, hotbar);
		pontaDePedra = new PontaDePedra(player, hotbar);
		passagemEntreIlhas = new PassagemEntreIlhas(player, hotbar);
		ilhaDaTravessia = new IlhaDaTravessia(player, hotbar);
		for (RegiaoMapa regiao : RegiaoMapa.values())
			regioes.put(regiao.tipo(), new RegiaoExploravel(player, hotbar, regiao));
		ferroVelho = new FerroVelho(player, hotbar, regioes.get(SceneType.VILAREJO));
        casaLenhador = new CasaLenhador(player, hotbar, regioes.get(SceneType.VILAREJO));
        this.hotbar = hotbar;

		// CENÁRIO INICIAL
		currentScene = worldMap;
	}

	// USA NOMES FIXOS PARA IDENTIFICAR CADA CENÁRIO NO ARQUIVO.
	private java.util.Map<String, Scene> cenasParaSave() {
		java.util.Map<String, Scene> cenas = new java.util.LinkedHashMap<>();

		cenas.put("mapa", worldMap);
		cenas.put("pier", pier);
		cais.forEach((ponto, cena) -> cenas.put("cais_" + ponto.name(), cena));
		cenas.put("casaFarol", casaFarol);
        cenas.put("ferroVelho", ferroVelho);
        cenas.put("casaLenhador", casaLenhador);
		cenas.put("subidaFarol", casaFarol.getSubida());
		cenas.put("topoFarol", casaFarol.getSubida().getTopo());
		cenas.put("floresta", floresta);
		cenas.put("sobAPonte", sobAPonte);
		cenas.put("barraca", barraca);
		cenas.put("praiaPequena", praiaPequena);
		cenas.put("praiaCoqueiral", praiaCoqueiral);
		cenas.put("pontaDePedra", pontaDePedra);
		cenas.put("passagemEntreIlhas", passagemEntreIlhas);
		cenas.put("ilhaDaTravessia", ilhaDaTravessia);
		cenas.put("forestBambu", forestBambu);
		cenas.put("bambuzalProfundo", bambuzalProfundo);
		for (RegiaoMapa regiao : RegiaoMapa.values())
			cenas.put("regiao_" + regiao.name(), regioes.get(regiao.tipo()));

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
		case SOB_A_PONTE -> sobAPonte;
		case FLORESTA -> floresta;
		default -> regioes.get(tipo);
		};
	}

	// SALVA OS BAÚS INCLUSIVE DOS CENÁRIOS QUE NÃO ESTÃO ABERTOS.
	public void salvarBaus(save.DadosSave dados) {
		cenasParaSave().forEach((id, cena) -> cena.salvarBaus(dados, "cenas." + id + ".baus"));
	}

	// LÊ TODOS OS CENÁRIOS ANTES DE APLICAR QUALQUER ALTERAÇÃO.
	public Runnable prepararRestauracaoBaus(save.DadosSave dados) {
		java.util.Map<Scene, java.util.List<construcao.Bau>> preparados = new java.util.LinkedHashMap<>();

		cenasParaSave().forEach((id, cena) -> {
			String chave = "cenas." + id + ".baus";
			preparados.put(cena, cena instanceof CenarioDoAbrigo && !dados.contem(chave + ".quantidade")
					? java.util.List.of() : Scene.lerBaus(dados, chave));
		});

		return () -> preparados.forEach((cena, lista) -> cena.restaurarBaus(lista));
	}

	// METODO TROCA DE CENA
	public void trocarCenaAgora(SceneType scene) {
		trocarCenaAgora(scene, false);
	}

	private void trocarCenaAgora(SceneType scene, boolean pelaDireita) {
		Scene origem = currentScene;
		Scene alvo = resolverCena(scene);

		if (alvo == null) {
			return;
		}

		java.util.List<veiculos.Carroca> chegando = java.util.List.of();

		java.awt.Point[] posicoesChegada = null;

		if (origem == worldMap && alvo instanceof SceneRecursos destinoRecursos && worldMap.temCarrocasViagem()) {

			chegando = worldMap.getCarrocasViagem();

			posicoesChegada = destinoRecursos.planejarChegadaCarrocas(chegando, pelaDireita);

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

		if (origem != null && (origem instanceof WorldMap || origem instanceof SceneRecursos)
				&& (alvo instanceof WorldMap || alvo instanceof SceneRecursos)) {
			origem.transferirCargaCarregada(player, alvo);
		}
		if(Rota.ativa() && (origem!=worldMap || scene==SceneType.VILAREJO && !main.Game.inventoryMenuAtivo.getInventory().capitulo.tem(inventario.Capitulo.Marco.ABERTURA)))
            worldMap.prepararDestinoDireto(scene);
        currentScene = alvo;

        switch (scene) {
		case WORLD_MAP -> worldMap.voltarWorldMap();
		case PIER -> pier.entradaNaPraia();
		case BEACHPEQUENA -> praiaPequena.entradaNaPraiaPequena();
		case BEACHCOQUEIRAL -> praiaCoqueiral.entradaNaPraiaCoqueiral();
		case PONTADEPEDRA -> pontaDePedra.entradaPontaDePedra();
		case FOREST_BAMBU -> forestBambu.entrarNaFlorestaBambu();
		case SOB_A_PONTE -> sobAPonte.entrarPeloMapa(player);
		case FLORESTA -> floresta.entrarPeloMapa(player);
		default -> {
			if (alvo instanceof RegiaoExploravel regiao) {
                regiao.entrarPeloMapa(player);
                if(Rota.ativa() && scene==SceneType.VILAREJO && main.Game.inventoryMenuAtivo.getInventory().capitulo.tem(inventario.Capitulo.Marco.ABERTURA)){
                    if(origem==pier)CenarioDoAbrigo.posicionarNaEntrada(player,303,300);
                    if(origem==regioes.get(SceneType.FLORESTA_DO_RIO))CenarioDoAbrigo.posicionarNaEntrada(player,1370,300);
                    if(origem==regioes.get(SceneType.FLORESTA_DA_MONTANHA))CenarioDoAbrigo.posicionarNaEntrada(player,4700,ArteVilarejo.ALTO);
                }
            }
		}
		}

		if (pelaDireita && scene != SceneType.VILAREJO && alvo instanceof SceneRecursos recursos) {
			recursos.posicionarNaBordaDireita();
		}

		if (!chegando.isEmpty() && alvo instanceof SceneRecursos recursos) {

			recursos.receberCarrocasDaViagem(chegando, posicoesChegada);
            if(scene==SceneType.VILAREJO && main.Game.inventoryMenuAtivo!=null &&
                    chegando.stream().anyMatch(c->!c.alugada() && c.getQuantidadeCargas()>0 && !c.temEspacoParaTronco()))
                main.Game.inventoryMenuAtivo.getInventory().jornada().chegadaComMadeira();

			worldMap.limparCarrocasViagem();
		}
		if (alvo instanceof SceneRecursos) player.atualizarCargaAposTransicao();
		if (origem != alvo && alvo instanceof PontaDePedra ponta) ponta.renovarPedras();
        if (origem != alvo && alvo instanceof PraiaCoqueiral coqueiral) coqueiral.renovarArvores();
	}

	// INICIA A TRANSIÇÃO SEM TROCAR O CENÁRIO IMEDIATAMENTE.
	public boolean changeScene(SceneType scene) {
		return changeScene(scene, false);
	}

	boolean changeScene(SceneType scene, boolean pelaDireita) {
        if(!Rota.permite(scene))return false;
		if (scene == null || estaEmTransicao()) {
			return false;
		}

		Scene alvo = resolverCena(scene);

		if (alvo == null) {
			return false;
		}
		pelaDireita = pelaDireita && scene != SceneType.VILAREJO
                && (scene.temAcessoPelaDireita() || alvo instanceof RegiaoExploravel);

		if (scene == SceneType.WORLD_MAP && currentScene instanceof SceneRecursos origem && player.estaPuxandoCarroca()
				&& origem.getCarrocasParaViagem().isEmpty()) {
			return false;
		}

		if (currentScene == worldMap && alvo instanceof SceneRecursos destinoRecursos && worldMap.temCarrocasViagem()) {

			if (destinoRecursos.planejarChegadaCarrocas(worldMap.getCarrocasViagem(), pelaDireita) == null) {

				worldMap.avisarViagem("O cenário não possui chão para receber a carroça.");
				return false;
			}
		}

		worldMap.avisarViagem("");

		destino = scene;
		destinoPelaDireita = pelaDireita;
		trocaEspecial = null;
		iniciarTransicao(ModoEntrada.DIRETA);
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
		return irPara(cena, x, y, ModoEntrada.DIRETA);
	}

	void mostrarNavegacao(Scene cena) {
		player.iniciarIdleAoEntrar();
		player.vy = 0;
		currentScene = cena;
	}

	boolean atravessarPorta(Scene cena, int x, int y) {
		return irPara(cena, x, y, ModoEntrada.PORTA);
	}

	boolean entrarPeloChao(Scene cena, int x, int y, int centroDaEntrada) {
		if (!irPara(cena, x, y, ModoEntrada.CHAO)) return false;
		player.setX(player.getX() + centroDaEntrada - (int) player.getHitbox().getCenterX());
		return true;
	}

	private boolean irPara(Scene cena, int x, int y, ModoEntrada modo) {
		if (cena == null || estaEmTransicao()) {
			return false;
		}

		boolean levarCarroca = modo == ModoEntrada.PORTA && player.estaPuxandoCarroca()
				&& (currentScene instanceof GalpaoInterior || cena instanceof GalpaoInterior);
		java.awt.Point[] chegada = levarCarroca && currentScene instanceof SceneRecursos origemRecursos
				&& cena instanceof SceneRecursos alvo
				? alvo.planejarCarrocasNaPorta(origemRecursos.getCarrocasParaViagem(), x, y) : null;
		if (levarCarroca && chegada == null) return false;
		destino = null;

		trocaEspecial = () -> {
			Scene origem = currentScene;
			if (origem instanceof SceneRecursos && cena instanceof SceneRecursos)
				origem.transferirCargaCarregada(player, cena);
			if (currentScene instanceof SceneRecursos recursos && !levarCarroca) {
				recursos.soltarCarrocas();
			}

			currentScene = cena;

			player.setX(x);
			player.setY(y);
			player.vy = 0;
			if (levarCarroca) {
				var fila = ((SceneRecursos) origem).retirarCarrocasParaViagem();
				if (!fila.isEmpty()) ((SceneRecursos) cena).receberCarrocasDaViagem(fila, chegada);
			}
			player.atualizarCargaAposTransicao();
			if (origem != cena && cena instanceof PontaDePedra ponta) ponta.renovarPedras();
            if (origem != cena && cena instanceof PraiaCoqueiral coqueiral) coqueiral.renovarArvores();
		};

		iniciarTransicao(modo);
		return true;
	}

	boolean entrarFerroVelho() {
        if(currentScene!=regioes.get(SceneType.VILAREJO) || estaEmTransicao()) return false;
        ferroVelho.prepararRetorno(player.getX(),player.getY());
        return atravessarPorta(ferroVelho,ferroVelho.getEntradaX(),ferroVelho.getEntradaY());
    }

    void conversarComNico(){ferroVelho.conversar(main.Game.inventoryMenuAtivo);}

    public boolean temAluguel() {
        return worldMap.getCarrocasViagem().stream().anyMatch(veiculos.Carroca::alugada)
                || locaisParaSave().values().stream().flatMap(l->l.getObjetosConstrucao().stream())
                .anyMatch(o->o instanceof veiculos.Carroca c && c.alugada() && !c.estaDestruido());
    }

    public String negociarCarroca(boolean temSaldo) {
        if(currentScene!=regioes.get(SceneType.VILAREJO)) return "Visite o ferro-velho.";
        var vila=regioes.get(SceneType.VILAREJO);
        for(var local:locaisParaSave().values()){
            for(var objeto:local.getObjetosConstrucao()){
                if(!(objeto instanceof veiculos.Carroca c) || !c.alugada() || c.estaDestruido()) continue;
                if(local!=vila || (c.getHitbox().getCenterX()<RegiaoExploravel.CARROCA_NICO-20 || c.getHitbox().getCenterX()>FerroVelho.PORTA+420))
                    return "Já alugada. Traga a carroça até o ferro-velho para devolver.";
                if(c.temCargaParaDesmontagem() || c.listarFilaViagem().size()!=1 || c.estaSendoPuxada())
                    return "Esvazie, desengate e solte a carroça para devolver.";
                vila.objetos.remove(c);
                vila.atualizarAluguel(false);
                return "Carroça devolvida.";
            }
        }
        if(!temSaldo) return "Moedas insuficientes.";
        for(int x:new int[]{RegiaoExploravel.CARROCA_NICO,FerroVelho.PORTA+185,FerroVelho.PORTA+300}){
            var c=new veiculos.Carroca(x,300+12-(int)(32*main.Game.WORLD_SCALE));
            if(vila.objetos.stream().anyMatch(o->o.getHitbox().intersects(c.getHitbox()))) continue;
            c.marcarAlugada();
            vila.objetos.add(c);
            vila.atualizarAluguel(true);
            return "Carroça alugada. Está à "+(x>FerroVelho.PORTA?"direita":"esquerda")+" do ferro-velho.";
        }
        return "Libere espaço ao lado do ferro-velho.";
    }

    boolean entrarCasaLenhador() {
        if (currentScene != regioes.get(SceneType.VILAREJO) || estaEmTransicao()) return false;
        casaLenhador.prepararRetorno(player.getX(), player.getY());
        return atravessarPorta(casaLenhador, casaLenhador.getEntradaX(), casaLenhador.getEntradaY());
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
        if (porta instanceof construcao.Alcapao)
            return entrarPeloChao(interior, interior.getEntradaX(), interior.getEntradaY(),
                    (int) porta.getHitbox().getCenterX());
        return atravessarPorta(interior, interior.getEntradaX(), interior.getEntradaY());
    }

	private void iniciarTransicao(ModoEntrada modo) {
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

		modoEntrada = modo;
		if (modo != ModoEntrada.DIRETA) {
			ticksAnimacaoEntrada = 0;
			if (modo == ModoEntrada.CHAO) player.definirEntradaAjoelhada(true);
			else player.definirQuadroViradaPorta(0);
			transicao = Transicao.ANIMANDO_ENTRADA;
		} else {
			transicao = Transicao.ESCURECENDO;
		}
	}

	public void clarearPartida(){
        opacidade=1f;
        ultimoTempo=System.nanoTime();
        transicao=Transicao.CLAREANDO;
    }

    public boolean estaEmTransicao() {
		return transicao != Transicao.PARADA;
	}

	public void tickTransicao() {

		if (!estaEmTransicao()) {
			return;
		}

		long agora = System.nanoTime();
		if (transicao == Transicao.ANIMANDO_ENTRADA) {
			boolean entradaNoChao = modoEntrada == ModoEntrada.CHAO;
			int quadro = ++ticksAnimacaoEntrada / TICKS_POR_QUADRO_PORTA;
			boolean animando = entradaNoChao ? ticksAnimacaoEntrada < TICKS_ENTRADA_AJOELHADA
					: quadro < QUADROS_VIRADA_PORTA;
			if (animando) {
				if (!entradaNoChao) player.definirQuadroViradaPorta(quadro);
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
					trocarCenaAgora(destino, destinoPelaDireita);
				}
				player.iniciarIdleAoEntrar();
				if (modoEntrada == ModoEntrada.CHAO && currentScene instanceof PoraoDoBarco porao)
					porao.iniciarEscaladaNaEntrada(player);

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
	CaisDeDesembarque getCais(PontoDesembarque ponto) { return cais.get(ponto); }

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
	public Floresta getFloresta() { return floresta; }
	CasaFarol getCasaFarol() { return casaFarol; }

	public boolean abrirLojaDaVovo(inventario.InventoryMenu menu) {
		if(currentScene instanceof RegiaoExploravel regiao)return regiao.interagirFeirante(player,menu);
        return currentScene == casaFarol && casaFarol.interagirVovo(player, menu);
	}
	BambuzalProfundo getBambuzalProfundo() { return bambuzalProfundo; }
	PontaDePedra getPontaDePedra() { return pontaDePedra; }
	PassagemEntreIlhas getPassagemEntreIlhas() { return passagemEntreIlhas; }
	IlhaDaTravessia getIlhaDaTravessia() { return ilhaDaTravessia; }
	public void iniciarNoAbrigo(){
        worldMap.prepararDestinoDireto(SceneType.SOB_A_PONTE);
        sobAPonte.entrarPeloMapa(player);
        currentScene=barraca;
        CenarioDoAbrigo.posicionarNaEntrada(player,BarracaInterior.ENTRADA,BarracaInterior.PISO);
        player.iniciarIdleAoEntrar();
    }

    public SobAPonte getSobAPonte() { return sobAPonte; }
	public BarracaInterior getBarraca() { return barraca; }

	public String proximaLimpeza(){
        for(var local: java.util.List.of(praiaCoqueiral,praiaPequena,pier,pontaDePedra)){
            int n=local.coletorItens.lixoRestante();
            if(n>0){
                String nome=local==praiaCoqueiral?"Praia Coqueiral":local==praiaPequena?"Praia Pequena":
                    local==pier?"Píer":"Ponta de Pedra";
                return nome+" • "+n+" para recolher";
            }
        }
        for(var e:cais.entrySet()){
            int n=e.getValue().coletorItens.lixoRestante();
            if(n>0)return e.getKey().nomeCais()+" • "+n+" para recolher";
        }
        return "Confira a mochila e venda os recicláveis ao Nico.";
    }

    public Scene getCurrentScene() {

		return currentScene;

	}

	private java.util.Map<String, Scene> locaisParaSave() {
		var locais = cenasParaSave();
		for (var entrada : java.util.List.copyOf(locais.entrySet()))
			entrada.getValue().registrarInterioresSave(entrada.getKey(), locais);
		if (pier.barco != null && pier.barco.interiorExistente() != null)
			pier.barco.interiorExistente().registrarCenasSave(locais);
		return locais;
	}

	public void salvarLocal(save.DadosSave dados) {
		String id = locaisParaSave().entrySet().stream()
				.filter(entrada -> entrada.getValue() == currentScene)
				.map(java.util.Map.Entry::getKey).findFirst()
				.orElseThrow(() -> new IllegalStateException("Cenário atual indisponível para salvar."));
		dados.texto("jogador.cena", id);
		dados.inteiro("jogador.direcaoLateral", player.direcaoAtual);
		if (pier.barco != null && pier.barco.interiorExistente() != null)
			pier.barco.interiorExistente().salvarNavegacao(dados);
		currentScene.salvarEstadoLocal(dados);
	}

	public void validarLocal(save.DadosSave dados) {
		String id = dados.contem("jogador.cena") ? dados.texto("jogador.cena") : "mapa";
		int x = dados.inteiro("jogador.x"), y = dados.inteiro("jogador.y");
		if (id.equals("mapa")) {
			if (!worldMap.posicaoSaveValida(x, y)) throw new IllegalArgumentException("Posição fora do mapa.");
			return;
		}
		Scene fixa = cenasParaSave().get(id);
		if (fixa != null && (x < -32 || x > fixa.getLarguraCenario() + 32))
			throw new IllegalArgumentException("Posição fora do cenário.");
		if (fixa == null && !cenaDinamicaValida(dados, id))
			throw new IllegalArgumentException("Cenário de save inválido.");
		dados.intervalo("jogador.x", -128, 20000);
		dados.intervalo("jogador.y", -2048, 6000);
		dados.intervalo("jogador.direcaoLateral", player.esquerda, player.direita);
		if (dados.contem("barco.mar.x")) NavegacaoBarco.validarPosicaoDoBarco(dados);
		if (dados.contem("jogador.profundidade")) dados.decimal("jogador.profundidade");
	}

	private boolean cenaDinamicaValida(save.DadosSave dados, String id) {
		return switch (id) {
		case "barco.cabine", "barco.porao", "barco.maquinas", "barco.salaSubmarino", "barco.convesCosteiro" -> true;
		case "barco.navegacao", "barco.conves" -> dados.contem("barco.mar.x");
		default -> id.matches("[a-zA-Z0-9_]+(?:\\.(?:casas|portasInteriores)\\.[0-9]+\\.interior)+")
				&& dados.contem("mundo.cenas." + id + ".baus.quantidade");
		};
	}

	public void restaurarLocal(save.DadosSave dados) {
		String id = dados.contem("jogador.cena") ? dados.texto("jogador.cena") : "mapa";
		int x = dados.inteiro("jogador.x"), y = dados.inteiro("jogador.y");
		if (id.equals("mapa")) {
			currentScene = worldMap;
			worldMap.restaurarPosicaoSave(x, y);
			return;
		}
		if (id.startsWith("barco.")) {
			if (pier.barco == null) throw new IllegalArgumentException("Barco ausente do save.");
			pier.barco.getInterior(player, hotbar, pier).prepararCenasSave(dados, id, worldMap);
		}
		Scene cena = locaisParaSave().get(id);
		if (cena == null) throw new IllegalArgumentException("Não foi possível restaurar o cenário " + id);
		player.iniciarIdleAoEntrar();
		player.setX(x);
		player.setY(y);
		player.vy = 0;
		player.direcaoAtual = dados.inteiro("jogador.direcaoLateral");
		cena.restaurarEstadoLocal(dados);
		currentScene = cena;
	}

	// SALVA TODOS OS CENÁRIOS, MESMO OS QUE NÃO ESTÃO ABERTOS.
	public void salvarMundo(save.DadosSave dados) {
		cenasParaSave().forEach((id, cena) -> cena.salvarEstadoMundo(dados, "mundo.cenas." + id));
	}

	// RESTAURA UM MUNDO COMPLETO SOMENTE APÓS VALIDAR TODAS AS REFERÊNCIAS.
	public Runnable prepararRestauracaoMundo(save.DadosSave dados) {
		save.ContextoMundo contexto = new save.ContextoMundo();
		java.util.List<Runnable> acoes = new java.util.ArrayList<>();
		cenasParaSave().forEach((id, cena) -> {
			String chave = "mundo.cenas." + id;
			if (cena instanceof CaisDeDesembarque && !dados.contem(chave + ".baus.quantidade")) return;
			// Inicializa cenas que ainda não existiam no save.
			if ((cena instanceof CenarioDoAbrigo || cena == casaLenhador || cena == ferroVelho) && !dados.contem(chave + ".baus.quantidade")) {
				save.DadosSave vazio = new save.DadosSave();
				Scene modelo = switch (id) {
					case "floresta" -> new Floresta(player, hotbar);
					case "sobAPonte" -> new SobAPonte(player, hotbar);
					case "barraca" -> new BarracaInterior(player, hotbar);
					case "ferroVelho" -> new FerroVelho(player,hotbar,regioes.get(SceneType.VILAREJO));
                    case "casaLenhador" -> new CasaLenhador(player, hotbar, regioes.get(SceneType.VILAREJO));
                    case "casaFarol" -> new CasaFarol(player, hotbar, pier);
					case "subidaFarol" -> new SubidaFarol(player, hotbar, casaFarol);
					case "topoFarol" -> new TopoFarol(player, hotbar, casaFarol.getSubida());
					case "bambuzalProfundo" -> new BambuzalProfundo(player, hotbar);
					case "passagemEntreIlhas" -> new PassagemEntreIlhas(player, hotbar);
					case "ilhaDaTravessia" -> new IlhaDaTravessia(player, hotbar);
					default -> {
						if (cena instanceof RegiaoExploravel regiao) yield regiao.criarModeloInicial();
						throw new IllegalStateException("Cenário do abrigo desconhecido: " + id);
					}
				};
				modelo.salvarEstadoMundo(vazio, chave);
				acoes.add(cena.prepararEstadoMundo(vazio, chave, contexto));
			} else {
				acoes.add(cena.prepararEstadoMundo(dados, chave, contexto));
			}
		});
		contexto.resolver();
		return () -> acoes.forEach(Runnable::run);
	}

}
