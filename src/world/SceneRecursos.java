package world;

import java.util.ArrayList;
import java.util.List;
import entidades.Player;
import inventario.Hotbar;
import main.Game;
import objetos.Objeto;
import objetos.Amolador;
import objetos.Pedra;
import objetos.Balde;
import objetos.Bambu;
import objetos.Caixa;
import objetos.Barco;
import objetos.Ponte;
import objetos.EfeitoImpacto;
import objetos.arvores.ArvoreQuadrada;
import objetos.arvores.Toco;
import objetos.PecaMadeira;
import objetos.Lampiao;
import plataformas.Plataforma;
import veiculos.Carroca;
import java.awt.Point;
import java.awt.Rectangle;

// REGRAS DOS CENÁRIOS EXTERNOS: INTERAÇÃO, FÍSICA, COMBATE E CONSTRUÇÃO.
public abstract class SceneRecursos extends Scene {
	// Sustenta o jogador até ele atravessar completamente a saída à esquerda.
	protected static final int MARGEM_CHAO = (int) (32 * Game.WORLD_SCALE);

	@Override
	public boolean serroteEmContato(Player jogador) {
		if (!jogador.estaUsandoSerrote()) {
			return false;
		}
		for (Objeto objeto : objetos) {
			if (objeto instanceof Toco && !objeto.estaDestruido() && jogador.cabecaFerramentaAtinge(objeto.getAreaAtaque())) return true;
			if (objeto instanceof ArvoreQuadrada arvore && arvore.podeSerrar() && !jogador.transportaObjeto(arvore)
					&& jogador.cabecaFerramentaAtinge(arvore.getAreaAtaque(items.TipoItem.SERROTE))) {
				return true;
			}
		}
		return false;
	}

	public Player player;
	public List<Objeto> objetos = new ArrayList<>();
	public List<Plataforma> plataformas = new ArrayList<>();
	protected final List<EfeitoImpacto> efeitosImpacto = new ArrayList<>();
	private final java.util.concurrent.atomic.AtomicInteger slotAmolador = new java.util.concurrent.atomic.AtomicInteger(-1);

	public void solicitarColocacaoAmolador(int slot) { slotAmolador.set(slot); }

	public Amolador encontrarAmolador(Player jogador) {
		for (Objeto objeto : objetos)
			if (objeto instanceof Amolador amolador && amolador.aoAlcance(jogador)) return amolador;
		return null;
	}

	@Override
	protected void renderizarIndicadores(java.awt.Graphics g) {
		super.renderizarIndicadores(g);
		Amolador amolador = encontrarAmolador(player);
		if (amolador == null) return;
		int x = (int) Math.round((amolador.getX() + Amolador.LARGURA / 2.0 - getCameraRenderX()) * getZoom());
		int y = (int) Math.round((amolador.getY() - 6 - getCameraRenderY()) * getZoom());
		CenarioDoAbrigo.placa(g, "J  Amolador", x, y);
	}

	private void colocarAmoladorSolicitado() {
		int slot = slotAmolador.getAndSet(-1);
		if (slot < 0 || hotbar.getIndice() != slot) return;
		var pilha = hotbar.getItem(slot);
		if (pilha == null || pilha.getTipo() != items.TipoItem.AMOLADOR) return;
		Rectangle corpo = player.getHitbox();
		int x = player.direcaoAtual == player.direita ? corpo.x + corpo.width + 12
				: corpo.x - Amolador.LARGURA - 12;
		int y = (int) corpo.getMaxY() - Amolador.ALTURA;
		var amolador = new Amolador(x, y);
		if (!player.estaApoiadoNoChao() || !localLivreSobreSuperficie(amolador, player, amolador.getHitbox(), false)) {
			if (Game.inventoryMenuAtivo != null)
				Game.inventoryMenuAtivo.mostrarMensagemSave("Escolha um espaço livre e plano para o amolador.");
			return;
		}
		if (hotbar.retirarDoSlot(slot, items.TipoItem.AMOLADOR, 1) == 0) return;
		colocarConstrucaoNaFrente(amolador);
		objetos.add(amolador);
		audios.Audio.tocarColocarObjeto();
	}

	// Posição inicial da parte mais à esquerda da fila.
	protected int entradaCaravanaX = 16;

	protected SceneRecursos(Player player, Hotbar hotbar) {
		super(hotbar);
		this.player = player;
	}

	// INTERAGE COM A CAÇAMBA SEM BLOQUEAR A PUXADA PELO CABO.
	private boolean interagirCargaCarroca() {
		Carroca encontrada = null;

		for (Objeto obj : objetos) {
			if (!(obj instanceof Carroca carroca) || carroca.estaMarcadoParaDesmontar() || carroca.estaDestruido()
					|| carroca.estaQuebrando() || carroca.estaSendoPuxada()) {
				continue;
			}

			// COM O OMBRO VAZIO E OS PÉS NO CABO, DEIXA J INICIAR A PUXADA.
			boolean podePuxarPeloCabo = !player.segurando && !player.temTransporteTroncos()
					&& player.getHitbox().intersects(carroca.getAreaDoCabo());

			if (podePuxarPeloCabo) {
				continue;
			}

			// NA CAÇAMBA, MANTÉM O CICLO DE RETIRAR E GUARDAR TRONCOS.
			if (emContatoComDeposito(player, carroca.getAreaCarga())) {
				if (player.segurando && player.objetoSegurando instanceof Pedra && !carroca.temEspacoParaPedra())
					continue;
				encontrada = carroca;
				break;
			}
		}

		// TRANSFERE FORA DO FOR PARA NÃO MODIFICAR A LISTA DURANTE A LEITURA.
		if (encontrada == null)
			return false;
		if (player.segurando && player.objetoSegurando instanceof Pedra) {
			Pedra guardada = player.guardarPedraNaCarroca(encontrada);
			if (guardada == null)
				return false;
			Game.sceneManager.removerObjetoDosCenarios(guardada);
			encerrarCicloTroncos();
			return true;
		}
		if (!player.segurando && !player.temTransporteTroncos() && encontrada.getQuantidadeCargas() == 0) {
			Pedra retirada = encontrada.entregarPedra(player);
			if (retirada != null) {
				objetos.add(retirada);
				encerrarCicloTroncos();
				return true;
			}
		}
		return transferirTronco(player, encontrada);
	}

	public List<Carroca> getCarrocasParaViagem() {
		for (Objeto objeto : objetos) {
			if (objeto instanceof Carroca carroca && carroca.estaSendoConduzidaPor(player)
					&& carroca.podeViajar(player)) {

				List<Carroca> fila = carroca.listarFilaViagem();

				if (objetos.containsAll(fila)) {
					return fila;
				}
			}
		}

		return List.of();
	}

	public List<Carroca> retirarCarrocasParaViagem() {
		List<Carroca> fila = getCarrocasParaViagem();

		for (Carroca carroca : fila) {
			carroca.soltar();
		}

		objetos.removeAll(fila);
		encerrarCicloTroncos();

		return fila;
	}

    void posicionarNaBordaDireita() {
        Rectangle corpo = player.getCorpoParaParede();
        int deslocamento = limiteChegadaPelaDireita() - 10 - (int) corpo.getMaxX();
        int centro = (int) player.getHitbox().getCenterX() + deslocamento;
        int piso = plataformas.get(0).alturaEm(centro);
        CenarioDoAbrigo.posicionarNaEntrada(player, centro, piso);
        player.direcaoAtual = player.esquerda;
    }

    protected int limiteChegadaPelaDireita() { return getLarguraCenario(); }

    public Point[] planejarChegadaCarrocas(List<Carroca> fila) {
        return planejarChegadaCarrocas(fila, false);
    }

    Point[] planejarChegadaCarrocas(List<Carroca> fila, boolean pelaDireita) {
        if (fila.isEmpty()) {
            return new Point[0];
        }

        if (plataformas.isEmpty()) {
            return null;
        }

        // A carroça já está construída: chegar não usa regras de colocar projetos.
        Plataforma piso = plataformas.get(0);
        int referenciaX = fila.get(0).getX();
        int menorOffset = Integer.MAX_VALUE;

        for (Carroca carroca : fila) {
            menorOffset = Math.min(menorOffset, carroca.getX() - referenciaX);
        }

        int esquerda = Math.max(0, entradaCaravanaX);
        Point[] posicoes = new Point[fila.size()];
        int limiteFila = esquerda;

        for (int i = 0; i < fila.size(); i++) {
            Carroca carroca = fila.get(i);
            Rectangle corpo = carroca.getHitbox();
            int offsetY = corpo.y - carroca.getY();

            // Mantém as distâncias entre os engates.
            int x = esquerda - menorOffset + carroca.getX() - referenciaX;
            int y = piso.getY() - offsetY - corpo.height;
            posicoes[i] = new Point(x, y);
            limiteFila = Math.max(limiteFila, x + (int) corpo.getMaxX() - carroca.getX());
        }

        if (pelaDireita) {
            int deslocamento = limiteChegadaPelaDireita() - 48 - limiteFila;
            if (esquerda + deslocamento < 0) return null;
            for (Point posicao : posicoes) posicao.translate(deslocamento, 0);
        }

        return posicoes;
    }
	Point[] planejarCarrocasNaPorta(List<Carroca> fila, int x, int y) {
		if (fila.isEmpty()) return null;
		Rectangle jogador = player.getHitbox();
		int pes = y + jogador.y - player.getY() + jogador.height;
		int dx = x - player.getX();
		int esquerda = x + jogador.x - player.getX();
		int direita = esquerda + jogador.width;
		for (var carroca : fila) {
			Rectangle corpo = carroca.getHitbox();
			esquerda = Math.min(esquerda, corpo.x + dx);
			direita = Math.max(direita, corpo.x + dx + corpo.width);
		}
		int minimo = getParedeEsquerdaVeiculos() - esquerda;
		int maximo = getParedeDireitaVeiculos() - direita;
		if (minimo > maximo) return null;
		dx += Math.clamp(0, minimo, maximo);
		Point[] posicoes = new Point[fila.size()];
		for (int i = 0; i < fila.size(); i++) {
			var carroca = fila.get(i);
			Rectangle corpo = carroca.getHitbox();
			posicoes[i] = new Point(carroca.getX() + dx, pes - corpo.height - (corpo.y - carroca.getY()));
		}
		return posicoes;
	}

	public void receberCarrocasDaViagem(List<Carroca> fila, Point[] posicoes) {

		for (int i = 0; i < fila.size(); i++) {
			Carroca carroca = fila.get(i);

			carroca.setX(posicoes[i].x);
			carroca.setY(posicoes[i].y);
			carroca.vy = 0;

			objetos.add(carroca);
		}

		Carroca primeira = fila.get(0);

		Rectangle cabo = primeira.getAreaDoCabo();
		Rectangle corpo = player.getHitbox();

		int offsetCentroX = (int) Math.round(corpo.getCenterX() - player.getX());

		int offsetPes = corpo.y - player.getY() + corpo.height;

		player.setX((int) Math.round(cabo.getCenterX() + primeira.ajusteCabo()) - offsetCentroX);

		player.setY(primeira.getHitbox().y + primeira.getHitbox().height - offsetPes);

		player.vy = 0;
		player.confirmarApoioPulo();

		primeira.retomarPuxadaDepoisViagem(player);
	}

	// SOLTA A CARROÇA
	public void soltarCarrocas() {
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca) {
				carroca.soltar();
			}
		}
	}

	// INICIA A PUXADA QUANDO O JOGADOR ESTÁ NO CABO COM AS MÃOS LIVRES.
	public boolean interagirComCarroca() {
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca && !carroca.estaQuebrando() && !carroca.estaDestruido()
					&& carroca.iniciarPuxada(player)) {
				return true;
			}
		}

		return false;
	}

	// PROCESSA UMA MARTELADA NA CONEXÃO ENTRE DUAS CARROÇAS.
	private boolean processarEngateCarrocas(inventario.ItemStack ferramenta) {

		if (ferramenta.getTipo() != items.TipoItem.MARRETA) {
			return false;
		}

		Carroca escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		// ESCOLHE A TRASEIRA ATINGIDA MAIS PRÓXIMA DO JOGADOR.
		for (Objeto obj : objetos) {
			if (!(obj instanceof Carroca carroca) || carroca.estaMarcadoParaDesmontar() || carroca.estaDestruido()
					|| carroca.estaQuebrando() || carroca.estaSendoPuxada()
					|| !player.cabecaFerramentaAtinge(carroca.getAreaTraseira())) {
				continue;
			}

			double distancia = Math.abs(carroca.getAreaTraseira().getCenterX() - player.getHitbox().getCenterX());

			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				escolhida = carroca;
			}
		}

		if (escolhida == null) {
			return false;
		}

		Carroca candidata = null;

		for (Objeto obj : objetos) {
			if (obj instanceof Carroca outra && escolhida.podeEngatar(outra)) {
				candidata = outra;
				break;
			}
		}

		return escolhida.receberGolpeEngate(candidata);
	}

	// ARVORES A CADA 360 PIXELS E DUAS PEDRAS POR ARVORE, COM ENTRADA E SAIDA
	// LIVRES.
	protected void povoarRecursos(int chao) {
		for (int x = 80; x + 348 < getLarguraCenario(); x += 360) {
			objetos.add(new ArvoreQuadrada(x, chao - 224, 160, 112, null));
			objetos.add(new Pedra(x + 250, chao - 32, 16, 16, Game.sprite.getSprite(16, 448, 16, 16)));
			objetos.add(new Pedra(x + 310, chao - 32, 16, 16, Game.sprite.getSprite(16, 448, 16, 16)));
		}
	}

	@Override
	public boolean permiteConstrucao() {
		return true;
	}

	@Override
	public List<Objeto> getObjetosConstrucao() {
		return objetos;
	}

	@Override
	public List<Plataforma> getPlataformasConstrucao() {
		var pisos = new ArrayList<Plataforma>(plataformas);
        for (var bloco : getPlataformasTiles())
            if (!(bloco instanceof plataformaTiles.ForjaRustica) && !(bloco instanceof plataformaTiles.BombaDagua)
                    && !(bloco instanceof plataformaTiles.ProjetoJangada)
                    && bloco.estaPronta() && !bloco.estaDestruido())
                pisos.add(bloco.getColisao());
        return pisos;
	}

	@Override
	public int alturaSoloNatural(int x) {
		if (ambienteFechado()) return Integer.MAX_VALUE;
		int altura = Integer.MAX_VALUE;
		for (Plataforma piso : plataformas) {
			if (x >= piso.getX() && x < piso.getX() + piso.getWidth()) altura = Math.min(altura, piso.alturaEm(x));
		}
		return altura;
	}

	@Override
	public void tick() {
		// Converte também produtos de saves antigos e peças largadas do inventário.
		coletorItens.converterObjetosFisicos(this::receberObjetoFisico);

		// Move o barco e transporta quem estava apoiado nele.
		for (Objeto obj : objetos) {
			if (obj instanceof objetos.Barco barco && barco.getPontoAtracado() == null) {
				barco.atualizarFlutuacao(player);
			}
		}

		// GUARDA O CORPO ANTES DO MOVIMENTO PARA DETECTAR A TRAVESSIA DAS ABAS.
		java.awt.Rectangle corpoAntesDoMovimento = new java.awt.Rectangle(player.getHitbox());
		Rectangle corpoSubsoloAntes = this instanceof Subsolo ? player.getCorpoParaParede() : corpoAntesDoMovimento;
		double xAntesDoMovimento = player.getXPreciso();
		double yAntesDoMovimento = player.getYPreciso();


        prepararSaltoParede(player);
		atualizarMovimentoDoJogador();
        aplicarImpulsoParede(player);
		colocarLampiaoSolicitado(player);
		colocarAmoladorSolicitado();
		for (EfeitoImpacto efeito : efeitosImpacto)
			efeito.tick();
		efeitosImpacto.removeIf(EfeitoImpacto::terminou);
		processarImpacto();
		atualizarQuedaDasEscadas();
		verificarPegada();

		// ADICIONA OS TOCOS DEPOIS DO LOOP PARA NAO ALTERAR A LISTA DURANTE A ITERACAO.
		List<Objeto> novosTocos = new ArrayList<>();
        var corposAntesObjetos = new java.util.IdentityHashMap<Objeto, Rectangle>();
		for (Objeto obj : objetos) {
            corposAntesObjetos.put(obj, new Rectangle(obj.getHitbox()));
			obj.tick();
			if(obj instanceof objetos.Tocha tocha && !tocha.estaDestruido()) apoiarTochaNoChao(tocha);
			if (obj instanceof ArvoreQuadrada arvore) {
				Toco toco = arvore.consumirTocoPendente();
				if (toco != null)
					novosTocos.add(toco);
			}

			if (obj instanceof ArvoreQuadrada arvore && arvore.consumirMadeiraPendente()) {
                var copa = arvore.getAreaQuedaGravetos();
                int x = Math.clamp((int)copa.getCenterX() - arvore.getWidth()/2, 0, getLarguraCenario()-arvore.getWidth());
                novosTocos.add(ArvoreQuadrada.criarTroncoCarregavel(x, copa.y + copa.height));
				coletorItens.soltarRecursos(items.TipoItem.MADEIRA_FINA, 20, copa,
						plataformas, getLarguraCenario(), true);
            }
			if (recebeGravidade(obj)) {
				if (objetoNaAgua(obj.getHitbox())) Gravity.aplicarNaAgua(obj);
				else Gravity.apply(obj);
			}
		}

		objetos.addAll(novosTocos);

		// GUARDA A ALTURA DOS PÉS ANTES DA QUEDA.
		java.awt.Rectangle corpoAntes = player.getHitbox();
		double pesAntes = player.y + (corpoAntes.y - player.getY()) + corpoAntes.height;

		aplicarGravidadeAoJogador();
		colidirJogadorComTelhados(player, corpoAntesDoMovimento, yAntesDoMovimento);

		for (entidades.Entity entidade : getEntidadesConstrucao()) {
            Rectangle corpoEntidadeAntes = new Rectangle(entidade.getHitbox());
			entidade.tick();
			Gravity.apply(entidade);
			for (Plataforma plataforma : getPlataformasConstrucao()) {
				Collision.plataforma(entidade, plataforma, corpoEntidadeAntes);
			}
		}

		// COLISÃO COM AS PLATAFORMAS
		for (Plataforma plataforma : getPlataformasConstrucao()) {

			Rectangle corpoAntesDaColisao = plataforma instanceof plataformas.PlataformaAndar bloco && bloco.estaNoSubsolo()
					? corpoSubsoloAntes : corpoAntesDoMovimento;
			if (!plataformaEhTelhado(plataforma)) Collision.plataforma(player, plataforma, corpoAntesDaColisao);
			for (Objeto obj : objetos)
				if (recebeGravidade(obj))
					Collision.plataforma(obj, plataforma, corposAntesObjetos.get(obj));

		}

		for (Objeto obj : objetos) {
			if (recebeGravidade(obj)) Collision.corrigirPenetracaoNoSolo(obj, corposAntesObjetos.get(obj), plataformas);
		}

		// PERMITE FICAR SOBRE OS TRONCOS CARREGÁVEIS SOLTOS NO CENÁRIO.
		for (Objeto obj : objetos) {
			if (Player.aceitaCargaOmbro(obj) && !obj.estaQuebrando() && !player.transportaObjeto(obj)) {

				java.awt.Rectangle corpoTronco = obj.getHitbox();

				java.awt.Rectangle apoioTronco = new java.awt.Rectangle(corpoTronco.x, corpoTronco.y, corpoTronco.width,
						1);

				Collision.apoiarPorCima(player, apoioTronco, pesAntes);
			}
		}

		// PERMITE ATERRISSAR NAS DUAS TRAVESSAS DA LONGARINA.
		apoiarJogadorNasLongarinas(player, pesAntes);
		// PERMITE FICAR SOBRE O BAÚ E A MESA DA SERRA.
		apoiarJogadorNosBausESerras(player, pesAntes);
		apoiarJogadorNasEscadas(player, pesAntes);

		// BLOQUEIA AS ABAS E DEPOIS CONFIRMA O APOIO NA CAÇAMBA.
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca) {
				carroca.colidirAbas(player, corpoAntesDoMovimento);
				carroca.apoiarJogador(player, pesAntes);
			}
		}

		for (Objeto obj : objetos) {
			if (obj instanceof objetos.Barco barco && barco.getPontoAtracado() == null
					&& jogadorColideComBarco()) {
				barco.colidir(player, corpoAntesDoMovimento, pesAntes);

			}
		}

		// TODAS AS COLISÕES JÁ FORAM VERIFICADAS: SEM APOIO, ESTÁ CAINDO.
		player.atualizarQuedaSemPulo();

		for (Objeto obj : objetos) {
			if (obj instanceof Pedra pedra && obj.consumirDropAntecipado()) {
				int reserva=Rota.minerar(this,pedra);
                coletorItens.soltarRecursos(items.TipoItem.PEDRA, 5-(pedra.getMinerio()==null?reserva:0), obj.getHitbox(), plataformas, getLarguraCenario());
				if (pedra.getMinerio() != null)
					coletorItens.soltarRecursos(pedra.getMinerio(), 6-reserva, obj.getHitbox(), plataformas, getLarguraCenario());
			}
		}

		objetos.removeIf(obj -> {

			if (!obj.estaDestruido())
				return false;
			if (obj instanceof Lampiao) {
				var pisos = getPlataformasConstrucao();
				coletorItens.soltarRecursos(items.TipoItem.MADEIRA_FINA, Lampiao.GRAVETOS, obj.getHitbox(), pisos, getLarguraCenario());
				coletorItens.soltarRecursos(items.TipoItem.MINERIO_COBRE, Lampiao.MINERIOS_COBRE, obj.getHitbox(), pisos, getLarguraCenario());
				return true;
			}
			if (obj instanceof objetos.Tocha) {
				coletorItens.soltarRecursos(items.TipoItem.CARVAO,1,obj.getHitbox(),getPlataformasConstrucao(),getLarguraCenario());
				coletorItens.soltarRecursos(items.TipoItem.MADEIRA,1,obj.getHitbox(),getPlataformasConstrucao(),getLarguraCenario());
				return true;
			}

			if (obj instanceof Toco toco) {
				coletorItens.soltarRecursos(toco.recurso(), 1, obj.getHitbox(), plataformas,
						getLarguraCenario());
			}

			if (obj instanceof Bambu)
				coletorItens.soltarRecursos(items.TipoItem.BAMBU, 10, obj.getHitbox(), plataformas,
						getLarguraCenario());
			if (obj instanceof Caixa)
				coletorItens.soltarRecursos(items.TipoItem.MADEIRA_FINA, 5, obj.getHitbox(), plataformas,
						getLarguraCenario());
			return true;
		});
		verificarSaidaPelaBorda(xAntesDoMovimento);
		player.atualizarCargaAposTransicao();
        coletorItens.tick(player, hotbar, getPlataformasConstrucao(), this);
		tickConstrucoes();
	}

	protected boolean permiteSaidaPelasBordas() { return true; }

	protected void atualizarMovimentoDoJogador() { player.tick(); }

	protected void aplicarGravidadeAoJogador() { Gravity.apply(player); }

	protected boolean jogadorColideComBarco() { return true; }

	public final boolean sairComCarroca(boolean direita) { return solicitarSaidaPelaBorda(direita); }

    protected boolean solicitarSaidaPelaBorda(boolean direita) {
		return Game.sceneManager.changeScene(SceneType.WORLD_MAP);
	}

	private void verificarSaidaPelaBorda(double xAntes) {
		if (!permiteSaidaPelasBordas() || Game.sceneManager.estaEmTransicao()) return;
		Rectangle corpo = player.getCorpoParaParede();
		double deslocamento = player.getXPreciso() - xAntes;
		int largura = getLarguraCenario();
		boolean saiuEsquerda = deslocamento < 0 && corpo.x <= 0;
		boolean saiuDireita = deslocamento > 0 && corpo.getMaxX() >= largura;
		if (!(saiuEsquerda || saiuDireita)) return;

		if (solicitarSaidaPelaBorda(saiuDireita)) {
			if (saiuEsquerda) player.setX(player.getX() - corpo.x);
			if (saiuDireita) player.setX(player.getX() + largura - (int) corpo.getMaxX());
			player.vy = 0;
			player.movimentacao = 0;
		}
	}

	private boolean recebeGravidade(Objeto obj) {
		return !player.transportaObjeto(obj) && !obj.estaQuebrando() && !(obj instanceof Toco)
				&& !(obj instanceof objetos.Tocha)
				&& (!(obj instanceof Lampiao lampiao) || (lampiao.estaSolto() && !lampiao.estaDestruido()))
				&& !(obj instanceof Ponte) && !(obj instanceof Barco)
				&& (!(obj instanceof ArvoreQuadrada arvore) || arvore.podeCarregar() || arvore.estaInteiraCaida());
	}

	// PROCESA O IMPACTO NOS OBJETOS
	private void processarImpacto() {
		inventario.ItemStack ferramenta = player.consumirImpactoFerramenta();

		if (ferramenta == null) {
			return;
		}
		if (ferramenta.getTipo() != items.TipoItem.PEDERNEIRA) {
			for (Objeto objeto : objetos) {
				if (objeto instanceof Lampiao lampiao && lampiao.podeReceberGolpe(ferramenta)
						&& player.cabecaFerramentaAtinge(lampiao.getAreaAtaque()) && lampiao.receberGolpe(ferramenta)) {
					player.confirmarImpactoFerramenta();
					return;
				}
			}
		}
		if (processarImpactoEspecial(ferramenta, player)) {
			player.confirmarImpactoFerramenta(); return;
		}

		// O machado transforma o tronco cortado em madeira para fogo.
		if (coletorItens.cortarPequenoTronco(player, ferramenta)) {
			player.confirmarImpactoFerramenta();
			return;
		}

		// A MARTELADA NO ENGATE É PROCESSADA ANTES DOS DEMAIS ALVOS.
		if (processarEngateCarrocas(ferramenta)) {
			player.confirmarImpactoFerramenta();
			return;
		}

		if (processarImpactoConstrucao(ferramenta, player)) {
			player.confirmarImpactoFerramenta();
			return;
		}
		Objeto alvo = null;
		Rectangle areaAlvo = null;
		int melhorPrioridade = Integer.MAX_VALUE;
		double menorDistancia = Double.MAX_VALUE;

		for (Objeto obj : objetos) {
			if (player.transportaObjeto(obj) || obj.estaQuebrando() || obj.estaDestruido()
					|| (obj instanceof objetos.Tocha && !player.estaNoImpactoVertical())
					|| !obj.podeReceberGolpe(ferramenta)) {
				continue;
			}
			Rectangle areaAtaque = obj instanceof ArvoreQuadrada arvore
					? arvore.getAreaAtaque(ferramenta.getTipo()) : obj.getAreaAtaque();
			if (!player.cabecaFerramentaAtinge(areaAtaque)) {
				if (ferramenta.getTipo() != items.TipoItem.MACHADO || !(obj instanceof ArvoreQuadrada arvore)
						|| arvore.getEstado() != ArvoreQuadrada.Estado.NO_CHAO) continue;
				areaAtaque = arvore.getAreaAtaque(items.TipoItem.SERROTE);
				if (!player.cabecaFerramentaAtinge(areaAtaque)) continue;
			}

			// OS TRONCOS SOLTOS E OS DEMAIS OBJETOS TÊM PRIORIDADE MENOR.
			int prioridade = obj instanceof Toco && ferramenta.getTipo() == items.TipoItem.SERROTE ? -1 : 2;

			if (obj instanceof ArvoreQuadrada arvore) {
				// Prioriza separar a copa antes de cortar troncos soltos.
				if (arvore.getEstado() == ArvoreQuadrada.Estado.NO_CHAO) {
					prioridade = 0;

				} else if (arvore.getEstado() == ArvoreQuadrada.Estado.EM_PE) {
					// A ÁRVORE EM PÉ CONTINUA À FRENTE DOS TRONCOS SOLTOS.
					prioridade = 1;
				}
			}

			double distancia = Math.abs(obj.getHitbox().getCenterX() - player.getHitbox().getCenterX());

			if (prioridade < melhorPrioridade || (prioridade == melhorPrioridade && distancia < menorDistancia)) {
				alvo = obj;
				areaAlvo = areaAtaque;
				melhorPrioridade = prioridade;
				menorDistancia = distancia;
			}
		}

		// Sem alvo, usa o mesmo som de batida.
		if (alvo == null) {
			if (player.deveTocarImpactoNoChao())
				audios.Audio.tocarImpactoNoChao(ferramenta.getTipo());
			return;
		}

		if (alvo != null) {
			if (alvo instanceof ArvoreQuadrada arvore) {
				arvore.definirLadoDaQueda(player.getHitbox().getCenterX());
			}

			boolean serrando = ferramenta.getTipo() == items.TipoItem.SERROTE && (alvo instanceof ArvoreQuadrada || alvo instanceof Toco);
			boolean machadoNoTronco = ferramenta.getTipo() == items.TipoItem.MACHADO
					&& alvo instanceof ArvoreQuadrada arvore && arvore.getEstado() == ArvoreQuadrada.Estado.TRONCO;

			// Captura antes do dano, pois o tronco pode diminuir ou desaparecer.
			java.awt.Rectangle areaAntes = alvo instanceof ArvoreQuadrada ? areaAlvo : alvo.getHitbox();

			java.awt.Point contato = serrando || machadoNoTronco ? player.getContatoFerramenta(areaAlvo) : null;

			ArvoreQuadrada troncoAlvo = alvo instanceof ArvoreQuadrada arvore ? arvore : null;

			int extraidasAntes = troncoAlvo != null ? troncoAlvo.getMadeirasExtraidas() : 0;

			if(!Rota.podeGolpear(alvo,ferramenta.getTipo()))return;
            boolean emPe=troncoAlvo!=null && troncoAlvo.getEstado()==ArvoreQuadrada.Estado.EM_PE;
            boolean acertou = alvo.receberGolpe(ferramenta);
            if(acertou && emPe && ferramenta.getTipo()==items.TipoItem.MACHADO && Rota.ativa() && Rota.noRio()
                    && Game.inventoryMenuAtivo.getInventory().capitulo.golpeNaArvore(
                        troncoAlvo.getEstado()==ArvoreQuadrada.Estado.CAINDO,
                        (int)player.getHitbox().getCenterX()+18,(int)player.getHitbox().getMaxY())){
                player.confirmarImpactoFerramenta();
                Rota.quebrarCabo();
                return;
            }
            if(acertou && Rota.ativa())Game.inventoryMenuAtivo.getInventory().capitulo.impacto(ferramenta.getTipo());
			if (acertou) {
				efeitosImpacto.add(new EfeitoImpacto(alvo, (int) player.getHitbox().getCenterX(), contato));

				if (machadoNoTronco) return;
				player.confirmarImpactoFerramenta();

				if (troncoAlvo != null) {
					int quantidade = troncoAlvo.getMadeirasExtraidas() - extraidasAntes;

					if (quantidade > 0) {
						coletorItens.soltarRecursos(items.TipoItem.MADEIRA, quantidade, areaAntes, plataformas,
								getLarguraCenario());
					}
				}
			}
		}
	}

	private enum AcaoCarga { NENHUMA, PEGAR, SOLTAR }
	private AcaoCarga acaoCarga = AcaoCarga.NENHUMA;

	private boolean tentarPegarTroncoDoChao() {
		Objeto carga = encontrarCargaOmbroAoAlcance(player);
		if (carga == null || !player.iniciarPegarCargaOmbro(carga))
			return false;
		encerrarCicloTroncos();
		return true;
	}

	private void verificarPegada() {
		boolean novoPressionamento = player.apertouAction();
		if (novoPressionamento || !player.getAction()) {
			acaoCarga = AcaoCarga.NENHUMA;
			encerrarTransferenciaContinua();
		}

		if (player.estaEmPosturaBaixa()
				|| player.estaUsandoFerramenta() || player.pegandoItem || player.pegando
				|| player.colocando) {
			return;
		}

		if (!novoPressionamento) {
			if (continuarTransferenciaCarga(player)) {
				acaoCarga = AcaoCarga.NENHUMA;
				return;
			}
			if (acaoCarga == AcaoCarga.PEGAR && !player.ombroComCapacidadeMaxima()) tentarPegarTroncoDoChao();
			else if (acaoCarga == AcaoCarga.SOLTAR && !colocarTroncoNoChao()) acaoCarga = AcaoCarga.NENHUMA;
			return;
		}

		if (jogadorEstaNaAgua() && player.temCargaQueImpedeNado()) {
			if (player.estaPuxandoCarroca()) soltarCarrocas();
			else if (player.temTransporteTroncos()) iniciarColocacaoNoChao();
			else player.iniciarAnimacaoColocar();
			return;
		}

		// Na escada, direcionar e confirmar guarda antes de outras interações próximas.
		if (player.estaNaEscada() && player.temTransporteTroncos() && player.left != player.right
				&& interagirLongarina(player))
			return;

		// Soltar a carroça vem antes de qualquer outra interação.
		if (player.estaPuxandoCarroca()) {
			soltarCarrocas();
			encerrarCicloTroncos();
			return;
		}

		if (player.segurando && player.objetoSegurando instanceof Pedra && interagirCargaCarroca())
			return;

		Balde balde = encontrarBaldeAoAlcance(player);
		if (balde != null) {
			if (!balde.estaCheio()) {
				player.iniciarPegarObjetoSolto(balde);
				return;
			}
			var pilha = new inventario.ItemStack(items.TipoItem.BALDE_DAGUA, 1);
			if (hotbar.receberPilhaColetada(pilha) == 0) {
				if (Game.avisoColeta.mostrarInventarioCheio(pilha.getTipo())) audios.Audio.tocarColocarObjeto();
				return;
			}
			objetos.remove(balde);
			player.iniciarAnimacaoPegarItem();
			Game.avisoColeta.mostrar(pilha.getTipo());
			audios.Audio.tocarColeta();
			return;
		}

		Lampiao lampiao = encontrarLampiaoNoChao(player);
		if (lampiao != null) {
			if (hotbar.receberColeta(items.TipoItem.LAMPIAO)) {
				objetos.remove(lampiao);
				player.iniciarAnimacaoPegarItem();
				audios.Audio.tocarColeta();
			}
			return;
		}

		// No puxador, mover a carroça vem antes de materiais e depósitos.
		if (interagirComCarroca()) {
			encerrarCicloTroncos();
			return;
		}

        // Com uma carga nas mãos, confirmar diante da escada deve soltá-la,
        // mesmo quando houver outra carga no chão ao alcance.
        if (temEscadaEmContato(player) && player.segurando && !player.temTransporteTroncos()
                && !player.estaCarregandoEscada()) {
            encerrarCicloTroncos();
            player.iniciarAnimacaoColocar();
            return;
        }
        if (temEscadaEmContato(player) && player.temTransporteTroncos()) {
            if (interagirLongarina(player)) return;
            iniciarColocacaoNoChao();
            return;
        }
		if (guardarCargaAoTocarLongarina(player)) return;

        // A escada ao fundo não deve impedir recolher uma carga solta à frente.
        if (!player.estaCarregandoEscada() && temEscadaEmContato(player) && temCargaSoltaParaPegar(player)
                && (tentarPegarTroncoDoChao() || tentarPegarObjetoSolto())) {
			if (player.temTransporteTroncos()) acaoCarga = AcaoCarga.PEGAR;
            encerrarCicloTroncos();
            return;
        }

		// Mantém a interação própria da escada.
		if (interagirEscada(player)) {
			return;
		}


		// Fora do puxador, mantém a prioridade das cargas no chão.
		if (tentarPegarTroncoDoChao()) {
			acaoCarga = AcaoCarga.PEGAR;
			return;
		}


		// Objetos carregados que não são troncos:
		// coloca no chão sem interagir com os depósitos.
		if (player.segurando && !player.temTransporteTroncos()) {
			encerrarCicloTroncos();
			player.iniciarAnimacaoColocar();
			return;
		}

		if (tentarPegarObjetoSolto()) {
			encerrarCicloTroncos();
			return;
		}

		// Fora do cabo, mantém a transferência na caçamba.
		if (interagirCargaCarroca()) {
			return;
		}

		// A longarina recebe a ação depois da carroça.
		if (interagirLongarina(player)) {
			return;
		}

		iniciarColocacaoNoChao();
	}

	private void iniciarColocacaoNoChao() {
		encerrarCicloTroncos();
		if (colocarTroncoNoChao()) acaoCarga = AcaoCarga.SOLTAR;
	}

	private boolean colocarTroncoNoChao() {
		if (player.getCargaOmbroNoTopo() == null) return false;
		Rectangle destino = player.getDestinoTronco();
		if (destino.x < 0 || destino.getMaxX() > getLarguraCenario()) return false;
		player.iniciarColocarTronco();
		return true;
	}

	private boolean tentarPegarObjetoSolto() {
		if (player.segurando || player.temTransporteTroncos() || player.estaCarregandoEscada()) {
			return false;
		}

		for (Objeto obj : objetos) {
			if (obj.estaQuebrando() || obj.estaDestruido() || player.transportaObjeto(obj)) {
				continue;
			}

			if (!(obj instanceof Pedra) && !(obj instanceof Caixa)) {
				continue;
			}

			if (!player.podePegarObjeto(obj)) {
				continue;
			}

			if (player.iniciarPegarObjetoSolto(obj))
				return true;
		}

		var triturador = encontrarTrituradorAoAlcance(player);
		return triturador != null && player.iniciarPegarObjetoSolto(triturador);
	}

	// ADICIONA TRONCO NA CARROÇA
	private boolean tentarGuardarTroncoNaCarroca() {
		if (!player.temTransporteTroncos()) {
			return false;
		}

		Carroca destino = null;

		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca && !carroca.estaDestruido() && !carroca.estaQuebrando()
					&& !carroca.estaSendoPuxada() && player.getAreaPegar().intersects(carroca.getAreaCarga())) {

				destino = carroca;
				break;
			}
		}

		if (destino == null) {
			return false;
		}

		ArvoreQuadrada tronco = player.guardarTroncoNaCarroca(destino);

		if (tronco != null) {
			// AGROA A CARROCA GAURDA E DESNHA ESSE TRONCO
			objetos.remove(tronco);
		}

		// PERTO DA CAÇAMBA, J TENTA GAURDAR SE ESTIVERT CHEIA, NÃO SOLTA O TRONCO NO
		// CHAO
		return true;
	}

	// TENTA RETIRAR O TRONCO DA CARROÇA
	private boolean tentarRetirarTroncoDaCarroca() {
		if (player.segurando || player.temTransporteTroncos()) {
			return false;
		}

		ArvoreQuadrada retirado = null;

		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca && !carroca.estaDestruido() && !carroca.estaQuebrando()) {

				retirado = carroca.entregarTronco(player);

				if (retirado != null) {
					break;
				}
			}
		}

		if (retirado == null) {
			return false;
		}

		// ADICIONA DEPOIS DO FOR PARA NAO ALTERAR
		// A LISTA DURANTE SUA LEITURA.
		objetos.add(retirado);
		return true;
	}

	@Override
	protected void receberProdutoSerra(items.ItemColetavel produto) {
		if (!PecaMadeira.aceita(produto.getTipo())) {
			super.receberProdutoSerra(produto);
			return;
		}
		for (int i = 0; i < produto.getPilha().getQuantidade(); i++) {
			objetos.add(new PecaMadeira(produto.getX(), produto.getY(), produto.getTipo()));
		}
	}

	private void receberObjetoFisico(items.ItemColetavel item) {
		if (!Balde.ehBaldeVazio(item.getTipo())) {
			receberProdutoSerra(item);
			return;
		}
		for (int i = 0; i < item.getQuantidade(); i++) {
			Balde balde = new Balde(item.getX(), item.getY(), item.getTipo());
			posicionarBaldeSobBomba(balde, player);
			objetos.add(balde);
		}
	}

	private boolean objetoSoltoNaFrenteDoBau(Objeto obj) {
		return obj instanceof Pedra || obj instanceof Caixa || obj instanceof Balde
				|| obj instanceof Lampiao lampiao && lampiao.estaSolto();
	}

	protected void renderizarObjetos(java.awt.Graphics g) {
		// DESENHA OS OBJETOS E AS ARVORES PRIMEIRO.
		for (Objeto obj : objetos) {
			if (obj instanceof Toco || obj instanceof Carroca || obj instanceof PecaMadeira || obj instanceof Amolador || arvoreDeFundo(obj)
					|| objetoSoltoNaFrenteDoBau(obj) || Player.aceitaCargaOmbro(obj)
					|| player.transportaObjeto(obj)
					|| !renderizaNaCamadaDeObjetos(obj)) {
				continue;
			}

			obj.render(g);
		}

		// DESENHA OS TOCOS POR CIMA DAS ARVORES.
		for (Objeto obj : objetos) {
			if (obj instanceof Toco && !player.transportaObjeto(obj)) {
				obj.render(g);
			}
		}
		renderizarTrituradoresEBaus(g);
        for (Objeto obj : objetos) {
            if (obj instanceof Pedra && !player.transportaObjeto(obj) && renderizaNaCamadaDeObjetos(obj))
                obj.render(g);
        }
        renderizarMadeiras(g);
	}

	protected void renderizarMadeiras(java.awt.Graphics g) {
		for (Objeto obj : objetos) {
			if ((obj instanceof PecaMadeira || Player.aceitaCargaOmbro(obj)) && !player.transportaObjeto(obj)
					&& !arvoreDeFundo(obj) && renderizaNaCamadaDeObjetos(obj)) {
				obj.render(g);
			}
		}
		coletorItens.renderCamada(g, true);
	}

	protected void renderizarItensNoChao(java.awt.Graphics g) {
		for (Objeto obj : objetos) {
			if (!(obj instanceof Pedra) && objetoSoltoNaFrenteDoBau(obj) && !player.transportaObjeto(obj) && renderizaNaCamadaDeObjetos(obj))
				obj.render(g);
		}
		coletorItens.renderCamada(g, false);
	}

	// CENÁRIOS PODEM RESERVAR OBJETOS FIXOS PARA SUAS CAMADAS VISUAIS ORIGINAIS.
	protected boolean renderizaNaCamadaDeObjetos(Objeto objeto) {
		return true;
	}

	protected void renderizarPuxadoresCarrocasNaFrente(java.awt.Graphics g) {
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca)
				carroca.renderizarPuxadorNaFrente(g);
		}
	}

	protected void renderizarCarrocasNaFrente(java.awt.Graphics g) {
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca && !player.transportaObjeto(obj)
					&& carroca.deveFicarNaFrenteDoJogador()) {
				carroca.render(g);
			}
		}
	}

	protected void renderizarCarrocasAtras(java.awt.Graphics g) {
		for (Objeto obj : objetos) {
			if (obj instanceof Carroca carroca && !player.transportaObjeto(obj)
					&& !carroca.deveFicarNaFrenteDoJogador()) {
				carroca.render(g);
			}
		}
	}

//	protected void renderizarColisoes(java.awt.Graphics g) {
//		java.awt.Color corAnterior = g.getColor();
//
//		// VERMELHO: HITBOX DOS OBJETOS.
//		for (Objeto obj : objetos) {
//			if (obj.estaDestruido() || player.transportaObjeto(obj)) {
//				continue;
//			}
//
//			java.awt.Rectangle corpo = obj.getHitbox();
//
//			g.setColor(java.awt.Color.RED);
//			g.drawRect(corpo.x, corpo.y, corpo.width, corpo.height);
//
//			// ROSA: ALCANCE PARA ENGATAR A CARROCA.
//			if (obj instanceof Carroca carroca) {
//				java.awt.Rectangle cabo = carroca.getAreaDoCabo();
//
//				g.setColor(java.awt.Color.MAGENTA);
//				g.drawRect(cabo.x, cabo.y, cabo.width, cabo.height);
//			}
//		}
//
//		// VERDE: LIMITES DAS PLATAFORMAS.
//		g.setColor(java.awt.Color.GREEN);
//
//		for (Plataforma plataforma : getPlataformasConstrucao()) {
//			g.drawRect(plataforma.getX(), plataforma.getY(), plataforma.getWidth(), plataforma.getHeight());
//		}
//
//		//player.renderDebug(g);
//
//		g.setColor(corAnterior);
//	}

    int fundoLixo(int x){return 285;}

    private int cotaLixo(){
        if(this instanceof CaisDeDesembarque)return 4;
        if(this instanceof PontaDePedra)return 12;
        return this instanceof Pier || this instanceof PraiaPequena || this instanceof PraiaCoqueiral ? 36 : 0;
    }

    protected final void espalharLixo(){
        var pilhas=new ArrayList<items.ItemColetavel>();
        var sorteio=new java.util.Random();
        for(var tipo:inventario.JornadaLenhador.LIXO){
            int total=cotaLixo();
            int grupos=this instanceof Pier?8:this instanceof CaisDeDesembarque?3:this instanceof PontaDePedra?8:14;
            for(int i=grupos;i>0;i--){
                int n=i==1?total:Math.min(total-i+1,1+sorteio.nextInt(Math.max(1,total*2/i)));
                pilhas.add(new items.ItemColetavel(0,0,new inventario.ItemStack(tipo,n)));
                total-=n;
            }
        }
        distribuir(pilhas);
        pilhas.forEach(coletorItens::adicionar);
    }

    private void distribuir(List<items.ItemColetavel> pilhas){
        var rng=new java.util.Random();
        var ordem=new ArrayList<>(pilhas);
        java.util.Collections.shuffle(ordem,rng);
        var ocupados=new ArrayList<java.awt.Point>();
        int lata=rng.nextInt(6);
        for(int i=0;i<ordem.size();i++){
            var item=ordem.get(i);
            boolean mar=this instanceof CaisDeDesembarque || this instanceof Pier || this instanceof PontaDePedra;
            boolean agua=mar && i%3!=0;
            boolean boia=agua && i%3==1;
            int x=0,y=0,nivel=0;
            for(int tentativa=0;tentativa<100;tentativa++){
                x=rng.nextInt(45,getLarguraCenario()-45);
                y=285;
                nivel=0;
                if(this instanceof Pier){
                    x=agua?rng.nextInt(830,1470):rng.nextInt(40,735);
                    nivel=307;
                }else if(this instanceof PontaDePedra){
                    x=agua?rng.nextInt(65,1030):rng.nextInt(1330,3150);
                    y=295; nivel=328;
                }else if(this instanceof CaisDeDesembarque cais){
                    x=cais.margemLixo(agua?rng.nextInt(570,1035):rng.nextInt(35,355));
                    y=280; nivel=cais.superficieLixo();
                }
                if(agua)y=boia?nivel+item.getHeight()/2:fundoLixo(x)-2;
                else y+=rng.nextInt(-2,15);
                boolean livre=true;
                for(var p:ocupados)if(p.distance(x,y)<(tentativa<65?38:26)){livre=false;break;}
                if(livre)break;
            }
            ocupados.add(new java.awt.Point(x,y));
            item.setX(x-item.getWidth()/2);
            item.posicionarNaCosta(y,boia,item.getTipo()==items.TipoItem.LATINHA?lata++%6:0);
            if(agua && !boia)item.setY(nivel+10+rng.nextInt(28));
        }
    }

    @Override
    public void salvarEstadoMundo(save.DadosSave d, String c) {
		super.salvarEstadoMundo(d, c);
		if(cotaLixo()>0)d.logico(c+".costa",true);
		save.ObjetosSave.salvarLista(d, c + ".objetos", objetos);
	}

	@Override
	public Runnable prepararEstadoMundo(save.DadosSave d, String c, save.ContextoMundo contexto) {
		Runnable construcoes = super.prepararEstadoMundo(d, c, contexto);
		List<Objeto> novos = d.contem(c + ".objetos.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".objetos", Objeto.class, this, contexto, 100000)
				: new ArrayList<>();
		return () -> {
			construcoes.run();
			if(cotaLixo()>0 && !d.contem(c+".costa")){
                if(d.contem(c+".limpeza"))distribuir(coletorItens.lixoCosteiro());
                else espalharLixo();
            }
			// LIMPA INCLUSIVE QUANDO O SAVE REGISTRA UMA LISTA VAZIA.
			objetos.clear();
			objetos.addAll(novos);
			objetos.removeIf(objeto -> coletorItens.recuperarBarroteLegado(objeto, objeto.getX(), objeto.getY()));
			for (var objeto : objetos) {
				if (objeto instanceof Carroca carroca) carroca.devolverBarrotesLegados(coletorItens);
			}
			recuperarApoiosDosLampioes();
			efeitosImpacto.clear();
			atualizarReferenciasSave();
		};
	}

	// CENAS COM CAMPOS PRÓPRIOS ATUALIZAM AS REFERÊNCIAS APÓS A TROCA.
	protected void atualizarReferenciasSave() {
	}

}
