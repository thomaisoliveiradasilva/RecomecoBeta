package items;

import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import inventario.ItemStack;
import main.Game;
import plataformas.Plataforma;

import entidades.Player;
import inventario.Hotbar;
import audios.Audio;

public class ColetorItens {

	// VARIAVEIS
	private final List<ItemColetavel> itens = new ArrayList<>();

	// O TECLADO ENVIA O PEDDIO E O LOP DO JOGO PORCESSA DA COLETA.
	private final AtomicBoolean coletaSolicitada = new AtomicBoolean(false);
	private final AtomicBoolean coletaContinua = new AtomicBoolean(false);
	private final AtomicInteger itensColetadosContinuamente = new AtomicInteger();
	private final List<ItemColetavel> coletasRapidas = new ArrayList<>();
	private final AtomicInteger tempoDescarteContinuo = new AtomicInteger();
	private final AtomicInteger itensDescartadosContinuamente = new AtomicInteger();
	private int slotDescarteContinuo = -1;

	public void setColetaContinua(boolean ativa) {
		if (!ativa)
			itensColetadosContinuamente.set(0);
		coletaContinua.set(ativa);
	}

	// VERIFICA SE EXISTE ITEM AO ALCANCE QUE NÃO ESTÁ SENDO LANÇADO.
	public boolean temItemColetavel(Player player) {
		return encontrarMaisProximo(player) != null;
	}

	private ItemColetavel itemEmColeta;
	private final AtomicInteger slotParaDescartar = new AtomicInteger(-1);
	private final AtomicBoolean descarteContinuo = new AtomicBoolean(false);
	// 12 ATUALIZAÇÕES A 60 FPS = UMA UNIDADE A CADA 0,2 SEGUNDO.
	private static final int INTERVALO_DESCARTE_TICKS = 12;
	private static final int MAXIMO_ITENS_POR_TICK = 8;
	private int esperaDescarte;
	private boolean avancarLancamentosNaAgua;

	private int intervaloDescarte() {
		return switch (Math.min(3, itensDescartadosContinuamente.get() / 5)) {
			case 0 -> INTERVALO_DESCARTE_TICKS;
			case 1 -> 6;
			case 2 -> 3;
			default -> 1;
		};
	}

	private int descartesPorTick() {
		return unidadesPorAtualizacao(itensDescartadosContinuamente.get());
	}

	private static int unidadesPorAtualizacao(int quantidade) {
		return Math.min(MAXIMO_ITENS_POR_TICK, Math.max(1, quantidade / 5 - 2));
	}

	public void setDescarteContinuo(boolean ativo) {
		if (!ativo) {
			tempoDescarteContinuo.set(0);
			itensDescartadosContinuamente.set(0);
		}
		descarteContinuo.set(ativo);
	}

	public void solicitarDescarte(int slot) {
		if (slot > 0 && slot < Hotbar.TOTAL_SLOTS) {
			slotParaDescartar.compareAndSet(-1, slot);
		}
	}

	// ALTERA A LISTA NO LOOP DO JOGO, SEM CONCORRER COM O TECLADO.
	public void tick(Player player, Hotbar hotbar, List<Plataforma> plataformas) {
		tick(player, hotbar, plataformas, null);
	}

	public void tick(Player player, Hotbar hotbar, List<Plataforma> plataformas, world.Scene cena) {
		int slot = slotParaDescartar.getAndSet(-1);
		int tempoDescarte = descarteContinuo.get() ? tempoDescarteContinuo.updateAndGet(t -> Math.min(60, t + 1)) : 0;
		if (descarteContinuo.get() && (tempoDescarte == 1 || slotDescarteContinuo != hotbar.getIndice())) {
			slotDescarteContinuo = hotbar.getIndice();
			itensDescartadosContinuamente.set(0);
			tempoDescarteContinuo.set(1);
			tempoDescarte = 1;
			esperaDescarte = 0;
		}

		if (!descarteContinuo.get()) {
			esperaDescarte = 0;
		} else if (esperaDescarte > 0) {
			esperaDescarte--;
		} else {
			slot = hotbar.getIndice();
		}

		if (slot != -1 && itemEmColeta == null && !player.pegandoItem && !player.pegando && !player.colocando
				&& !player.estaNaEscada()) {
			int quantidade = descarteContinuo.get() ? descartesPorTick() : 1;
			ItemStack selecionado = hotbar.getItem(slot);
			boolean colocandoObjeto = selecionado != null
					&& (selecionado.getTipo() == TipoItem.TOCHA || selecionado.getTipo() == TipoItem.ESCADA);
			boolean lancou = false;
			for (int i = 0; i < quantidade; i++) {
				if (i > 0 && !descarteContinuo.get()) break;
				if (!descartar(player, hotbar, plataformas, slot)) break;
				lancou = true;
			}
			if (lancou && !colocandoObjeto) Audio.tocarDescartar();
			if (descarteContinuo.get()) esperaDescarte = intervaloDescarte() - 1;
		}

        var anteriores = new java.util.IdentityHashMap<ItemColetavel, Rectangle>();
        for (ItemColetavel item : itens) anteriores.put(item, item.getCorpoParaApoio());
		atualizarItens(player, hotbar, cena);
        for (ItemColetavel item : itens) {
            if (item == itemEmColeta || coletasRapidas.contains(item)) continue;
            if(item.atualizarCosta())continue;
            Rectangle antes = anteriores.get(item);
            if (!item.estaEmLancamento()) {
                if (cena != null && cena.objetoNaAgua(item.getHitbox())) world.Gravity.aplicarNaAgua(item);
                else world.Gravity.apply(item);
            }
            for (Plataforma plataforma : plataformas) {
                if (plataforma instanceof plataformas.PlataformaAndar bloco) item.colidirComBloco(bloco, antes);
                else if (!item.estaEmLancamento()) world.Collision.plataforma(item, plataforma, antes);
            }
            item.corrigirPenetracaoNoSolo(world.Collision.limiteDoSolo(antes, item.getCorpoParaApoio(), plataformas));
        }
	}

	public void recolherFlutuante(ItemColetavel item,Hotbar barra){
        if(!itens.contains(item) || !item.flutuando())return;
        if(!barra.podeReceberColeta(item.getPilha())){avisarInventarioCheio(item);return;}
        concluirColeta(item,barra);
    }

    public int lixoRestante(){
        int n=0;
        for(var item:itens)if(inventario.JornadaLenhador.LIXO.contains(item.getTipo()))n+=item.getQuantidade();
        return n;
    }

    public java.util.List<ItemColetavel> lixoCosteiro(){
        return itens.stream().filter(i->!i.foiDescartadoPeloJogador() && inventario.JornadaLenhador.LIXO.contains(i.getTipo())).toList();
    }

    public void retirarLixoNatural(){itens.removeAll(lixoCosteiro());}

    public void retirarPremioAntigo(){
        // O machado de saves antigos foi substituído pelo pagamento do Nico.
        itens.removeIf(i->i.premio() && i.getTipo()==TipoItem.MACHADO);
    }

    public boolean temPremio(){
        for(var i:itens)if(i.premio())return true;
        return false;
    }
    private boolean ferramentaNova(ItemColetavel item) {
        return !item.foiDescartadoPeloJogador() && item.getQuantidade()==1 && item.getTipo().podeEquiparNaLateral();
    }
    private boolean cabeNaColeta(Hotbar barra,ItemColetavel item){
        return (item.premio() || ferramentaNova(item))?barra.cabePremio(item.getPilha()):barra.podeReceberColeta(item.getPilha());
    }

    public boolean temItensSoltos() {
		return !itens.isEmpty();
	}

	public boolean cortarPequenoTronco(Player jogador, ItemStack ferramenta) {

		if (ferramenta == null || ferramenta.getTipo() != TipoItem.MACHADO || !jogador.estaNoImpactoVertical()) {
			return false;
		}

		ItemColetavel escolhido = null;
		double menorDistancia = Double.MAX_VALUE;

		for (ItemColetavel item : itens) {
			if (item == itemEmColeta || item.getTipo() != TipoItem.MADEIRA || item.estaEmLancamento()
					|| !jogador.cabecaFerramentaAtinge(item.getHitbox())) {
				continue;
			}

			double distancia = java.awt.geom.Point2D.distanceSq(jogador.getHitbox().getCenterX(),
					jogador.getHitbox().getCenterY(), item.getHitbox().getCenterX(), item.getHitbox().getCenterY());

			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				escolhido = item;
			}
		}

		if (escolhido == null) {
			return false;
		}

		int x = escolhido.getX();
		int y = escolhido.getY();

		// Corta somente uma unidade, mesmo se houver uma pilha.
		boolean esvaziou = escolhido.retirarQuantidade(1);

		if (esvaziou) {
			itens.remove(escolhido);
		}

		// A alteração da lista ocorre depois da busca.
		itens.add(new LenhaAnimada(x, y));

		Audio.tocarCorteLenha();

		return true;
	}

	private boolean descartar(Player player, Hotbar hotbar, List<Plataforma> plataformas, int slot) {

		// O EQUIPAMENTO DO SLOT 0 NÃO PODE SER LANÇADO, INCLUSIVE NO DESCARTE CONTÍNUO.
		if (slot <= 0 || slot >= Hotbar.TOTAL_SLOTS)
			return false;

		ItemStack pilha = hotbar.getItem(slot);
		if (pilha == null) {
			return false;
		}

		world.Scene cenaAtual = Game.sceneManager.getCurrentScene();
		var funil = cenaAtual.destinoItemNoTriturador(player, pilha);
		if (funil == null && pilha.getTipo() == TipoItem.TOCHA) {
			if (!cenaAtual.colocarTocha(player)) return false;
			hotbar.removerUmaUnidade(slot);
			if (hotbar.getItem(slot) != null) hotbar.getItem(slot).definirTochaApagada(false);
			return true;
		}
		if (funil == null && pilha.getTipo() == TipoItem.ESCADA) {
			if (!cenaAtual.colocarEscadaDaHotbar(player)) return false;
			hotbar.removerUmaUnidade(slot);
			return true;
		}

		ItemColetavel item = new ItemColetavel(0, 0, pilha.copiar(1));

		// O SPRITE DO PLAYER TEM 16 PIXELS E É DESENHADO COM WORLD_SCALE.
		int larguraVisualPlayer = (int) (16 * Game.WORLD_SCALE);
		boolean paraDireita = player.direcaoAtual == player.direita;
		int limiteDireito = Game.CANVASWIDTH;
		for (Plataforma plataforma : plataformas) {
			limiteDireito = Math.max(limiteDireito, plataforma.getX() + plataforma.getWidth());
		}
		int distanciaExtra = (int) (8 * Game.WORLD_SCALE);
		int x = paraDireita ? player.getX() + larguraVisualPlayer + distanciaExtra
				: player.getX() - item.getWidth() - distanciaExtra;
		x = Math.max(0, Math.min(x, limiteDireito - item.getWidth()));
		int pes = player.getHitbox().y + player.getHitbox().height;

		int alturaApoio = Integer.MAX_VALUE;

		for (Plataforma plataforma : plataformas) {
			int altura = plataforma.alturaEm(x + item.getWidth() / 2);
			if (x < plataforma.getX() + plataforma.getWidth() && x + item.getWidth() > plataforma.getX()
					&& (altura >= pes - 1 || plataforma instanceof plataformas.PlataformaInclinada)) {
				alturaApoio = Math.min(alturaApoio, altura);
			}
		}

		if (funil != null) x = funil.x;
		Integer alturaProjeto;
		if (funil != null) {
			alturaProjeto = funil.y;
		} else {
			alturaProjeto = cenaAtual.encontrarAlturaEntregaBau(pilha.getTipo(), x, item.getWidth(), pes);
		}

		// Mantém a entrega às longarinas.
		if (alturaProjeto == null) {
			alturaProjeto = cenaAtual.encontrarAlturaEntregaLongarina(pilha.getTipo(), x, item.getWidth(), pes);
		}

		// Mantém a entrega às escadas.
		if (alturaProjeto == null) {
			alturaProjeto = cenaAtual.encontrarAlturaEntregaEscada(pilha.getTipo(), x, item.getWidth(), pes);
		}

		if (alturaProjeto == null) {
			alturaProjeto = cenaAtual.encontrarAlturaEntregaMesaEstudos(pilha.getTipo(), x, item.getWidth(), pes);
		}

		if (alturaProjeto == null) {
			alturaProjeto = cenaAtual.encontrarAlturaEntregaBancadaMarceneiro(pilha.getTipo(), x, item.getWidth(), pes);
		}

        if (alturaProjeto == null) {
            alturaProjeto = cenaAtual.encontrarAlturaEntregaPlataformaTile(pilha.getTipo(), x, item.getWidth(), pes);
        }
		// SEM PROJETO OU CHÃO VÁLIDO, MANTÉM O ITEM NA HOTBAR.
		if (alturaProjeto == null && alturaApoio == Integer.MAX_VALUE) {
			return false;
		}

		int alturaDestino = alturaProjeto != null ? alturaProjeto : alturaApoio;
		// VERIFICA O DESTINO REAL ANTES DE RETIRAR O ITEM DA HOTBAR.
		Rectangle destinoLancamento = new Rectangle(x, alturaDestino - item.getHeight(), item.getWidth(),
				item.getHeight());

		// BLOQUEIA SOMENTE A ENTREGA A UM PROJETO EM CONTATO.
		// DESCARTAR PARA FORA DO PROJETO CONTINUA PERMITIDO.
		if (funil == null && cenaAtual.deveBloquearDescarteConstrucao(player, pilha.getTipo(),
				destinoLancamento)) {
			return false;
		}
		int inicioX = player.getX() + larguraVisualPlayer / 2 - item.getWidth() / 2 + (paraDireita ? 11 : -11);
		inicioX = Math.max(0, Math.min(inicioX, limiteDireito - item.getWidth()));
		int inicioY = pes - item.getHeight() - 24;
		// TERMINA O LANÇAMENTO DENTRO DO PROJETO OU SOBRE O CHÃO.
		item.iniciarDescarte(inicioX, inicioY, x, alturaDestino - item.getHeight());
		adicionar(item);
		hotbar.removerUmaUnidade(slot);
		if (descarteContinuo.get()) itensDescartadosContinuamente.incrementAndGet();
		return true;

	}

	// METODO ADICIONAR
	public void soltarRecursos(TipoItem tipo, int quantidade, Rectangle origem, List<Plataforma> plataformas,
			int larguraCenario) {
		soltarRecursos(tipo, quantidade, origem, plataformas, larguraCenario, false);
	}

	public void soltarRecursos(TipoItem tipo, int quantidade, Rectangle origem, List<Plataforma> plataformas,
			int larguraCenario, boolean manterNaOrigem) {
		for (int i = 0; i < quantidade; i++) {

			ItemColetavel item = new ItemColetavel(0, 0, tipo);
			int centroX = (int) origem.getCenterX() - item.getWidth() / 2;
			java.util.concurrent.ThreadLocalRandom sorteio = java.util.concurrent.ThreadLocalRandom.current();

			// ESPALHA EM UMA ÁREA MENOR, COM DISTÂNCIAS DIFERENTES.
			int lado = sorteio.nextBoolean() ? -1 : 1;
			int distancia = sorteio.nextInt(12, 71);

			// ARCOS MAIS ALTOS TAMBÉM DURAM MAIS.
			double altura = sorteio.nextDouble(28.0, 55.0);
			int duracao = (int) Math.round(Math.sqrt(8.0 * altura / 0.35));
			int destinoX = Math.max(0, Math.min(centroX + lado * distancia, larguraCenario - item.getWidth()));
			if (manterNaOrigem) {
				int limiteCenario = Math.max(0, larguraCenario - item.getWidth());
				int inicio = Math.max(0, Math.min(origem.x, limiteCenario));
				int fim = Math.max(inicio, Math.min(limiteCenario, origem.x + origem.width - item.getWidth()));
				destinoX = sorteio.nextInt(inicio, fim + 1);
				centroX = Math.max(inicio, Math.min(centroX, fim));
			}
			int pes = origem.y + origem.height;
			int alturaApoio = Integer.MAX_VALUE;
			for (Plataforma plataforma : plataformas) {
				int alturaNoDestino = plataforma.alturaEm(destinoX + item.getWidth() / 2);
				if (destinoX < plataforma.getX() + plataforma.getWidth()
						&& destinoX + item.getWidth() > plataforma.getX() && alturaNoDestino >= pes - 1)
					alturaApoio = Math.min(alturaApoio, alturaNoDestino);
			}
			int destinoY = (alturaApoio == Integer.MAX_VALUE ? pes : alturaApoio) - item.getHeight();
			item.iniciarLancamento(centroX, pes - item.getHeight() - 12, destinoX, destinoY, duracao, altura);
			adicionar(item);
		}
	}

	public boolean temItemNaArea(Rectangle area) {
		for (ItemColetavel item : itens) {
			if (area.intersects(item.getHitbox()))
				return true;
		}
		return false;
	}

	public ItemColetavel prepararQueda(ItemStack conteudo, Rectangle origem, List<Plataforma> plataformas,
			int larguraCenario) {

		return prepararQueda(conteudo, origem, plataformas, larguraCenario, conteudo.getQuantidade());
	}

	public ItemColetavel prepararQueda(ItemStack conteudo, Rectangle origem, List<Plataforma> plataformas,
			int larguraCenario, int totalUnidades) {

		ItemColetavel item = new ItemColetavel(0, 0, conteudo);

		java.util.concurrent.ThreadLocalRandom sorteio = java.util.concurrent.ThreadLocalRandom.current();

		int centroX = (int) origem.getCenterX() - item.getWidth() / 2;

		int pes = origem.y + origem.height;

		int raio = Math.min(150, 40 + (int) (Math.sqrt(totalUnidades) * 4));

		int xDesejado = centroX + sorteio.nextInt(-raio, raio + 1);

		int alturaApoio = Integer.MAX_VALUE;
		int destinoX = 0;
		double melhorDistancia = Double.MAX_VALUE;

		for (Plataforma plataforma : plataformas) {
			if (plataforma.getWidth() < item.getWidth()) {
				continue;
			}

			int minimoX = Math.max(0, plataforma.getX());

			int maximoX = Math.min(larguraCenario - item.getWidth(),
					plataforma.getX() + plataforma.getWidth() - item.getWidth());

			if (minimoX > maximoX) {
				continue;
			}

			int candidatoX = Math.max(minimoX, Math.min(xDesejado, maximoX));
			int alturaNoDestino = plataforma.alturaEm(candidatoX + item.getWidth() / 2);
			if (alturaNoDestino < pes - 1) continue;

			double distancia = Math.abs(candidatoX - xDesejado) + Math.abs(alturaNoDestino - pes);

			if (distancia < melhorDistancia) {
				melhorDistancia = distancia;
				alturaApoio = alturaNoDestino;
				destinoX = candidatoX;
			}
		}

		if (alturaApoio == Integer.MAX_VALUE) {
			return null;
		}

		double alturaBase = 30.0 + Math.min(100.0, Math.sqrt(totalUnidades) * 5.0);

		double altura = alturaBase * sorteio.nextDouble(0.75, 1.25);

		int duracao = Math.max(28, (int) Math.round(Math.sqrt(8.0 * altura / 0.40)));

		int inicioY = (int) origem.getCenterY() - item.getHeight() / 2;

		item.iniciarLancamento(centroX, inicioY, destinoX, alturaApoio - item.getHeight(), duracao, altura);

		item.configurarQuiques(2, altura * 0.16);

		item.bloquearEntregaAutomatica();

		return item;
	}

	// A entrega tem prioridade sobre obstáculos no último pequeno trecho até o projeto.
	public void aproximarMateriaisDeProjetos(List<objetos.Objeto> projetos) {
		final double alcance = 12 * Game.WORLD_SCALE;
		for (ItemColetavel item : itens) {
			if (item == itemEmColeta || coletasRapidas.contains(item)
					|| !item.permiteEntregaAutomatica() || item.estaEmLancamento()) continue;
			Rectangle corpo = item.getHitbox();
			Rectangle destino = null;
			double menor = alcance * alcance + 1;
			for (objetos.Objeto projeto : projetos) {
				if (projeto.estaDestruido() || projeto.estaQuebrando()
						|| projeto.getQuantidadeFaltante(item.getTipo()) <= 0) continue;
				Rectangle area = projeto.getHitbox();
				double dx = Math.max(0, Math.max(area.x - corpo.getMaxX(), corpo.x - area.getMaxX()));
				double dy = Math.max(0, Math.max(area.y - corpo.getMaxY(), corpo.y - area.getMaxY()));
				double distancia = dx * dx + dy * dy;
				if (distancia <= alcance * alcance && distancia < menor) {
					menor = distancia;
					destino = area;
				}
			}
			if (destino == null || destino.intersects(corpo)) continue;
			// Encaixa apenas o necessário para estabelecer contato, antes de consumir.
			int dx = corpo.x >= destino.getMaxX() ? (int) destino.getMaxX() - corpo.x - 1
					: corpo.getMaxX() <= destino.x ? destino.x - (int) corpo.getMaxX() + 1 : 0;
			int dy = corpo.y >= destino.getMaxY() ? (int) destino.getMaxY() - corpo.y - 1
					: corpo.getMaxY() <= destino.y ? destino.y - (int) corpo.getMaxY() + 1 : 0;
			item.setX(item.getX() + dx);
			item.setY(item.getY() + dy);
		}
	}

	// ENTREGA O MATERIAL SOMENTE DEPOIS QUE ELE POUSAR NO CHÃO.
	public int entregarMateriais(Rectangle area, TipoItem tipo, int limite) {
		int entregues = 0;

		java.util.Iterator<ItemColetavel> iterator = itens.iterator();

		while (iterator.hasNext() && entregues < limite) {
			ItemColetavel item = iterator.next();

			if (item != itemEmColeta && item.permiteEntregaAutomatica() && !item.estaEmLancamento()
					&& item.getTipo() == tipo && area.intersects(item.getHitbox())) {

				// REMOVE O TRONCO APÓS POUSAR DENTRO DA LONGARINA.
				int quantidade = Math.min(limite - entregues, item.getQuantidade());

				if (item.retirarQuantidade(quantidade)) {
					iterator.remove();
				}

				entregues += quantidade;
			}
		}

		return entregues;
	}

	public boolean receberNaForja(Rectangle area, TipoItem tipo) {
		return receberNaForja(area, tipo, 1) > 0;
	}

	public int receberNaForja(Rectangle area, TipoItem tipo, int limite) {
		int total = 0;
		var iterator = itens.iterator();
		while (iterator.hasNext() && total < limite) {
			ItemColetavel item = iterator.next();
			if (item == itemEmColeta || !item.foiDescartadoPeloJogador() || !item.permiteEntregaAutomatica()
					|| item.getTipo() != tipo || item.getVy() < 0 || !area.intersects(item.getHitbox())) continue;
			int retirar = Math.min(limite - total, item.getQuantidade());
			if (item.retirarQuantidade(retirar)) iterator.remove();
			total += retirar;
		}
		return total;
	}

	public void adicionar(ItemColetavel item) {
		itens.add(item);
	}

	public void triturarDescarte(construcao.Triturador triturador) {
		var iterator = itens.iterator();
		while (iterator.hasNext()) {
			ItemColetavel item = iterator.next();
			if (item == itemEmColeta || coletasRapidas.contains(item) || !item.foiDescartadoPeloJogador()
					|| item.estaEmLancamento() || !triturador.naEntrada(item.getHitbox())) continue;
			if (triturador.triturar(item.getTipo(), item.getQuantidade()) == null) continue;
			iterator.remove();
			return;
		}
	}

	public boolean recuperarBarroteLegado(objetos.Objeto objeto, int x, int y) {
		if (!(objeto instanceof objetos.PecaMadeira peca) || peca.getTipo() != TipoItem.BARROTE_GRANDE) return false;
		adicionar(new ItemColetavel(x, y, TipoItem.BARROTE_GRANDE));
		return true;
	}

	public boolean temNaFaixa(TipoItem t,int min,int max){
        return itens.stream().anyMatch(i->i.getTipo()==t && i.getX()>=min && i.getX()<max);
    }

    public boolean temItemSolto(TipoItem tipo) {
		return itens.stream().anyMatch(item -> item.getTipo() == tipo);
	}

	public void converterObjetosFisicos(java.util.function.Consumer<ItemColetavel> destino) {
		java.util.Iterator<ItemColetavel> iterador = itens.iterator();
		while (iterador.hasNext()) {
			ItemColetavel item = iterador.next();
			if (item != itemEmColeta && !item.estaEmLancamento()
					&& (objetos.PecaMadeira.aceita(item.getTipo()) || objetos.Balde.ehBaldeVazio(item.getTipo()))) {
				destino.accept(item);
				iterador.remove();
			}
		}
	}

	// METODO SOLICITA COLETA DOS ITENS
	public void solicitarColeta() {
		coletaSolicitada.set(true);
	}

	// METODO QUE ATULIZA TODO A CLASSE ATUAL
	public void tick(Player player, Hotbar hotbar) {
		atualizarItens(player, hotbar, null);
	}

	private int esperaGraveto;

    private void atualizarItens(Player player, Hotbar hotbar, world.Scene cena) {
		avancarLancamentosNaAgua = !avancarLancamentosNaAgua;
		if (itemEmColeta != null) {
			itemEmColeta.atualizarDestinoColeta(maoX(player, itemEmColeta), maoY(player, itemEmColeta));
		}
		for (ItemColetavel item : coletasRapidas)
			item.atualizarDestinoColeta(maoX(player, item), maoY(player, item));

		List<ItemColetavel> novasLenhas = new ArrayList<>();

		java.util.Iterator<ItemColetavel> iterator = itens.iterator();

		while (iterator.hasNext()) {
			ItemColetavel item = iterator.next();
			if (!avancarLancamentosNaAgua && cena != null && item.estaEmLancamento()
					&& item != itemEmColeta && !coletasRapidas.contains(item)
					&& cena.objetoNaAgua(item.getHitbox())) continue;
			item.tick();

			if (item instanceof LenhaAnimada animacao && animacao.terminouCorte()) {

				// O fim do salto coincide com as metades tocando o chão.
				Audio.tocarColocarObjeto();
				novasLenhas.addAll(animacao.criarMetades());
				iterator.remove();
			}
		}

		// Adiciona depois da iteração para não modificar a lista durante a leitura.
		itens.addAll(novasLenhas);
		coletasRapidas.removeIf(item -> {
			if (item.estaEmLancamento()) return false;
			concluirColeta(item, hotbar);
			return true;
		});

		// Escalone as chegadas para cada graveto ter seu próprio som.
        if (esperaGraveto > 0) esperaGraveto--;
        else {
            Rectangle alcance = new Rectangle(player.getHitbox());
            alcance.grow((int)(80*Game.WORLD_SCALE), (int)(40*Game.WORLD_SCALE));
            for (var graveto : itens) {
                if (graveto.getTipo()!=TipoItem.MADEIRA_FINA || graveto==itemEmColeta
                        || graveto.estaEmLancamento() || coletasRapidas.contains(graveto)
                        || !alcance.intersects(graveto.getHitbox()) || !cabeNaColeta(hotbar,graveto)) continue;
                graveto.iniciarColeta(maoX(player,graveto),maoY(player,graveto),16);
                coletasRapidas.add(graveto);
                esperaGraveto=6;
                break;
            }
        }

        // CONSOME O PEDIDO UMA ÚNICA VEZ.
		boolean solicitou = coletaSolicitada.getAndSet(false);

		if (itemEmColeta != null) {

			// ESPERA A ANIMAÇÃO TERMINAR ANTES DE ENTRAGAR O ITEM.
			if (!player.pegandoItem && !itemEmColeta.estaEmLancamento()) {

				concluirColeta(itemEmColeta, hotbar);

				itemEmColeta = null;

			}

			// NÃO INICIA OUTRA COLETA ENQUANTO FINALIZA A ATUAL.
			return;

		}

		if (!solicitou && !coletaContinua.get()) {
			return;
		}

		// EVITA CONFLITO COM AS OUTRAS AÇÕES DO PERSONAGEM
		if (player.estaUsandoFerramenta() || player.pegando || player.colocando
				|| player.segurando) {
			return;
		}

		if(cena!=null && cena.jogadorEstaNaAgua()){
            var alvo=encontrarMaisProximo(player);
            if(alvo!=null && alvo.naCosta()){
                if(!hotbar.podeReceberColeta(alvo.getPilha())){avisarInventarioCheio(alvo);return;}
                alvo.iniciarColeta(maoX(player,alvo),maoY(player,alvo),6);
                coletasRapidas.add(alvo);
                return;
            }
        }
        if (coletaContinua.get() && itensColetadosContinuamente.get() >= 15) {
			int quantidade = unidadesPorAtualizacao(itensColetadosContinuamente.get());
			boolean iniciou = false;
			for (int i = 0; i < quantidade && coletaContinua.get(); i++) {
				ItemColetavel item = encontrarMaisProximo(player);
				if (item == null) break;
				if (!cabeNaColeta(hotbar,item)) {
					avisarInventarioCheio(item);
					break;
				}
				item.iniciarColeta(maoX(player, item), maoY(player, item), 1);
				coletasRapidas.add(item);
				iniciou = true;
			}
			if (iniciou) {
				player.iniciarAnimacaoPegarItem(1);
			}
			return;
		}
		if (player.pegandoItem) return;

		ItemColetavel candidato = encontrarMaisProximo(player);

		if (candidato == null) {
			return;
		}

		// INICIA A COLETA SE HOUVER ESPAÇO NA HOTBAR OU NA MOCHILA.
		if (!cabeNaColeta(hotbar,candidato)) {
			avisarInventarioCheio(candidato);
			return;
		}

		// Cada cinco unidades realmente recebidas aumenta o ritmo da coleta.
		int nivel = Math.min(2, itensColetadosContinuamente.get() / 5);
		int framesPorSprite = Math.max(1, player.pegarItemMaxFrames / (1 << nivel));
		player.iniciarAnimacaoPegarItem(framesPorSprite);

		// GUARDA O ALVO SOMENTE SE A ANIMAÇAÕ REALMENTE COMEÇOU
		if (player.pegandoItem) {
			itemEmColeta = candidato;
			int duracao = framesPorSprite * player.pegarItemRight.length;
			candidato.iniciarColeta(maoX(player, candidato), maoY(player, candidato), duracao);
		}
	}

	private void avisarInventarioCheio(ItemColetavel item) {
		if (Game.avisoColeta != null && Game.avisoColeta.mostrarInventarioCheio(item.getTipo())) {
			audios.Audio.tocarColocarObjeto();
		}
	}

	private void concluirColeta(ItemColetavel item, Hotbar hotbar) {
		if(item.premio()){
            var jornada=Game.inventoryMenuAtivo.getInventory().jornada();
            if(!jornada.premioPendente() || !hotbar.receberPremio(jornada.premio())){
                item.devolverAoChao();
                return;
            }
            itens.remove(item);
            setColetaContinua(false);
            Audio.tocarColeta();
            Game.player.celebrarPremio(item.getPilha().getIcone(),jornada.nomePremio());
            jornada.recolherPremio();
            Game.inventoryMenuAtivo.avisarPresente();
            return;
        }
        int recebidos = ferramentaNova(item) ? (hotbar.receberPremio(item.getPilha()) ? 1 : 0)
                : hotbar.receberPilhaColetada(item.getPilha());
		if (recebidos > 0) {
            Audio.tocarColeta();
			Game.avisoColeta.mostrar(item.getTipo(), recebidos);
			if (coletaContinua.get()) itensColetadosContinuamente.addAndGet(recebidos);
			if (item.retirarQuantidade(recebidos)) {
				itens.remove(item);
				return;
			}
		}
		// Inventário cheio ou recebimento parcial: mantém o restante no chão.
		if (recebidos == 0) avisarInventarioCheio(item);
		item.devolverAoChao();
	}

	private int maoX(Player player, ItemColetavel item) {
		int larguraVisual = (int) (16 * Game.WORLD_SCALE);
		return player.getX() + larguraVisual / 2 - item.getWidth() / 2
				+ (player.direcaoAtual == player.direita ? 11 : -11);
	}

	private int maoY(Player player, ItemColetavel item) {
		return player.getHitbox().y + player.getHitbox().height - item.getHeight() - 24;
	}

	// CONTA MATERIAIS NO PROJETO E MATERIAIS A CAMINHO DELE.
	// EXCLUI O ITEM QUE ESTÁ SENDO RECOLHIDO PELO JOGADOR.
	public int contarMateriaisPendentes(Rectangle area, TipoItem tipo) {
		int quantidade = 0;

		for (ItemColetavel item : itens) {
			if (item != itemEmColeta && item.permiteEntregaAutomatica() && item.getTipo() == tipo
					&& area.intersects(item.getAreaDestino())) {

				quantidade += item.getQuantidade();
			}
		}

		return quantidade;
	}

	private ItemColetavel encontrarMaisProximo(Player player) {
		if (player.estaEmPosturaBaixa()) return null;
		Rectangle corpo = player.getHitbox();
		var alcanceCosta=new Rectangle(corpo);
        alcanceCosta.grow(16,18);
        int pes = corpo.y + corpo.height;
		int alcance = (int) Math.ceil(8 * Game.WORLD_SCALE);
		Rectangle alcanceColeta = new Rectangle(corpo.x - alcance, pes - 2 * alcance,
				corpo.width + 2 * alcance, 2 * alcance + 4);

		ItemColetavel maisProximo = null;
		double menorDistancia = Double.MAX_VALUE;

		for (ItemColetavel item : itens) {

			if (item.estaEmLancamento() || (!alcanceColeta.intersects(item.getHitbox())
                    && !(item.naCosta() && alcanceCosta.intersects(item.getHitbox())))) {
				continue;
			}

			double distancia = Math.abs(item.getHitbox().getCenterX() - corpo.getCenterX());

			// QUANDO HÁ MAIS DE UM ITEM AO ALCANCE ESCOLHE O MAIS PRÓXIMO.
			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				maisProximo = item;
			}
		}

		return maisProximo;

	}

	public void renderCamada(Graphics g, boolean atrasDoJogador) {
		for (ItemColetavel item : itens) {
			boolean madeiraNoChao = item instanceof LenhaAnimada || !item.estaEmLancamento() && switch (item.getTipo()) {
				case MADEIRA, MADEIRA_FINA, LENHA, BAMBU, BARROTE_PEQUENO, BARROTE, BARROTE_GRANDE,
						TABUA, LINHA, COLUNA -> true;
				default -> false;
			};
			if (madeiraNoChao == atrasDoJogador) item.render(g);
		}
	}

	public void render(Graphics g) {

		// O ITEM CONTINUA VISíVEL DURANTE A ANIMAÇÃO.
		for (ItemColetavel item : itens) {
			item.render(g);
		}
	}

	public void apoiarNoPisoDaMina(int piso) {
		for (var item : itens) {
			int x = item.getX();
			item.devolverAoChao();
			item.setX(x);
			item.setY(item.getY() + piso - (int) item.getCorpoParaApoio().getMaxY());
		}
	}

	public void salvarEstado(save.DadosSave d, String c) {
		List<ItemColetavel> itensParaSalvar = new ArrayList<>();

		for (ItemColetavel item : itens) {
			if (item instanceof LenhaAnimada animacao) {
				// No save, o corte já fica concluído em duas peças.
				itensParaSalvar.addAll(animacao.criarMetades());
			} else {
				itensParaSalvar.add(item);
			}
		}

		d.inteiro(c + ".quantidade", itensParaSalvar.size());

		for (int i = 0; i < itensParaSalvar.size(); i++) {
			ItemColetavel item = itensParaSalvar.get(i);

			item.salvarEstado(d, c + "." + i, item == itemEmColeta || coletasRapidas.contains(item));
		}
	}

	public Runnable prepararEstado(save.DadosSave d, String c) {
		int total = d.intervalo(c + ".quantidade", 0, 100000);
		List<ItemColetavel> novos = new ArrayList<>();
		for (int i = 0; i < total; i++) {
			ItemColetavel item = ItemColetavel.carregarEstado(d, c + "." + i);
			if (item != null) novos.add(item);
		}
		return () -> {
			itens.clear();
			itens.addAll(novos);
			itemEmColeta = null;
			coletasRapidas.clear();
			coletaSolicitada.set(false);
			setColetaContinua(false);
			setDescarteContinuo(false);
			slotParaDescartar.set(-1);
			esperaDescarte = 0;
		};
	}

}
