package world;

import java.awt.Graphics;

import entidades.Player;
import construcao.MesaMarceneiro;
import inventario.Hotbar;
import items.ColetorItens;
import main.Game;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import construcao.MoverConstrucao;
import construcao.Longarina;
import entidades.Entity;
import plataformaTiles.CoberturaMaquinas;
import plataformaTiles.BombaDagua;
import plataformaTiles.ForjaRustica;

public abstract class Scene {
	// Cenas sem troncos não mantêm o áudio de serragem ativo.
	public boolean serroteEmContato(Player jogador) {
		return false;
	}

	private final java.util.List<construcao.MesaEstudos> mesasEstudos = new java.util.ArrayList<>();
	private final java.util.List<construcao.MesaMarceneiro> bancadasMarceneiro = new java.util.ArrayList<>();
	private volatile java.awt.Point alvoCameraEditor;
	private final java.util.concurrent.atomic.AtomicInteger slotLampiao = new java.util.concurrent.atomic.AtomicInteger(-1);
	private final List<construcao.MesaFerreiro> mesasFerreiro = new ArrayList<>();

	private final List<construcao.Fornalha> fornalhas = new ArrayList<>();
	private final List<construcao.Triturador> trituradores = new ArrayList<>();

	public void adicionarTriturador(construcao.Triturador triturador) {
		trituradores.add(triturador);
	}

	public construcao.Triturador encontrarTrituradorAoAlcance(Player jogador) {
		for (var triturador : trituradores) {
			if (triturador.podeCarregar() && !jogador.transportaObjeto(triturador) && jogador.podePegarObjeto(triturador))
				return triturador;
		}
		return null;
	}

	public Integer alturaEntradaTriturador(Rectangle carga, int pes, objetos.Objeto objeto) {
		var triturador = encontrarTrituradorParaCarga(carga, pes, objeto);
		return triturador == null ? null : triturador.getY();
	}

	public java.awt.Point destinoEntradaTriturador(Rectangle carga, int pes, boolean paraDireita, objetos.Objeto objeto) {
		var triturador = encontrarTrituradorParaCarga(carga, pes, objeto);
		if (triturador == null) {
			int alcance = (int) (16 * Game.WORLD_SCALE);
			Rectangle faixa = new Rectangle(carga);
			if (!paraDireita) faixa.x -= alcance;
			faixa.width += alcance;
			triturador = encontrarTrituradorParaCarga(faixa, pes, objeto);
		}
		return triturador == null ? null : new java.awt.Point(
				triturador.getX() + (triturador.getWidth() - carga.width) / 2, triturador.getY());
	}

	public java.awt.Point destinoItemNoTriturador(Player jogador, inventario.ItemStack item) {
		if (!construcao.Triturador.aceitaItem(item.getTipo())) return null;
		var sprite = item.getSpriteColetavel();
		int largura = graficos.ArteForja.larguraItemNoCenario(item.getTipo(), sprite);
		int altura = graficos.ArteForja.alturaItemNoCenario(item.getTipo(), sprite);
		boolean direita = jogador.direcaoAtual == jogador.direita;
		int x = jogador.getX() + (direita ? (int) (16 * Game.WORLD_SCALE) + 8 : -largura - 8);
		return destinoEntradaTriturador(new Rectangle(x, 0, largura, altura),
				(int) jogador.getHitbox().getMaxY(), direita, null);
	}

	private construcao.Triturador encontrarTrituradorParaCarga(Rectangle carga, int pes, objetos.Objeto objeto) {
		construcao.Triturador melhor = null;
		double distancia = Double.POSITIVE_INFINITY;
		for (var triturador : trituradores) {
			if ((objeto != null && !triturador.aceitaObjeto(objeto)) || !triturador.alcancaEntrada(carga, pes)) continue;
			double atual = Math.abs(carga.getCenterX() - triturador.getHitbox().getCenterX());
			if (atual < distancia) {
				melhor = triturador;
				distancia = atual;
			}
		}
		return melhor;
	}

	public boolean abrirFornalhaEmContato(Player jogador, inventario.InventoryMenu menu) {

		if (!jogador.podeSentarParaEstudar()) {
			return false;
		}

		Rectangle contato = new Rectangle(jogador.getHitbox());
		contato.grow(2, 1);

		construcao.Fornalha escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.Fornalha fornalha : fornalhas) {
			if (!fornalha.estaPronta() || fornalha.estaDestruido() || fornalha.estaQuebrando()
					|| fornalha.estaMarcadoParaDesmontar()) {
				continue;
			}

			Rectangle area = fornalha.getHitbox();

			if (!contato.intersects(area)) {
				continue;
			}

			double distancia = Math.abs(contato.getCenterX() - area.getCenterX());

			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				escolhida = fornalha;
			}
		}

		return escolhida != null && menu.abrirFornalha(this, escolhida);
	}

	public void atualizarMaquinas(boolean cenaAtual) {
		if (Game.cicloDiaNoite.estaChovendo() && !ambienteFechado()) {
			for (var objeto : getObjetosConstrucao()) {
				if (objeto instanceof objetos.Tocha tocha && tocha.estaAcesa() && estaNaChuva(tocha.getAreaChama())) {
					tocha.apagar();
				}
			}
		}
		for (construcao.Fornalha fornalha : fornalhas) {
			fornalha.atualizarUmidade(estaNaChuva(fornalha.getHitbox()));
			fornalha.tick();
		}

		for (construcao.SerraCircular serra : serras) {
			serra.atualizarExposicaoChuva(estaNaChuva(serra.getHitbox()));
			serra.tick();
			serra.atualizarProducao(coletorItens, getLarguraCenario(), cenaAtual, this::receberProdutoSerra);
		}
	}

	List<Rectangle> telhadosDasCasas(){
        List<Rectangle> tetos=new ArrayList<>();
        for(var casa:casas)if(casa.estaPronta() && !casa.estaDestruido())
            casa.perfilTelhado().cobrir(tetos,casa.getX(),casa.getY());
        return tetos;
    }

    List<Rectangle> coberturasDaChuva() {
		List<Rectangle> coberturas = telhadosDasCasas();
		for (var bloco : getPlataformasTiles()) {
			if (bloco.estaPronta() && !bloco.estaDestruido()) {
				coberturas.add(bloco instanceof CoberturaMaquinas cobertura ? cobertura.areaTelhado()
						: bloco instanceof ForjaRustica forja ? forja.areaCoberta() : bloco.getHitbox());
			}
		}
		return coberturas;
	}

	protected void colidirJogadorComTelhados(Player jogador, Rectangle pesAnteriores, double yAnterior) {
		for (var bloco : plataformasTiles) {
			// A coberta permite subir por baixo e sustenta o jogador na descida.
			if (jogador.getVy() >= 0 && bloco instanceof CoberturaMaquinas cobertura
					&& cobertura.estaPronta() && !cobertura.estaDestruido()) {
				CoberturaMaquinas.COLISAO_TELHADO.colidir(jogador, pesAnteriores, yAnterior, cobertura.getX(), cobertura.getY());
			}
		}
		for (var casa : casas) {
			if (casa.estaPronta() && !casa.estaDestruido()) {
				casa.perfilTelhado().colidir(jogador, pesAnteriores, yAnterior, casa.getX(), casa.getY());
			}
		}
	}

	protected boolean plataformaEhTelhado(plataformas.Plataforma plataforma) {
		if (!(plataforma instanceof plataformas.PlataformaAndar)) return false;
		for (var bloco : plataformasTiles) {
			if (bloco instanceof CoberturaMaquinas && bloco.getColisao() == plataforma) return true;
		}
		return false;
	}

	java.awt.geom.Area recorteVisualDaChuva() {
		double zoom = getZoom();
		double fundo = getCameraRenderY() + Game.CANVASHEIGHT / zoom;
		double esquerda = getCameraRenderX();
		double direita = esquerda + Game.CANVASWIDTH / zoom;
		var sombra = new java.awt.geom.Path2D.Double();
        for(var teto:telhadosDasCasas()){
            if(teto.getMaxX()>esquerda && teto.x<direita && teto.y<fundo)
                sombra.append(new java.awt.geom.Rectangle2D.Double(teto.x,teto.y,teto.width,fundo-teto.y),false);
        }
		for (var bloco : getPlataformasTiles()) {
			if (!bloco.estaPronta() || bloco.estaDestruido()) continue;
			Rectangle area = bloco.getHitbox();
			if (area.getMaxX() <= esquerda || area.x >= direita) continue;
			if (bloco instanceof CoberturaMaquinas cobertura) {
				cobertura.adicionarSombraDaChuva(sombra, fundo);
			} else if (bloco instanceof ForjaRustica forja) {
				Rectangle teto = forja.areaCoberta();
				if (teto.y < fundo) sombra.append(new java.awt.geom.Rectangle2D.Double(teto.x, teto.y,
						teto.width, fundo - teto.y), false);
			} else if (area.getMaxY() < fundo) {
				sombra.append(new java.awt.geom.Rectangle2D.Double(area.x, area.getMaxY(),
						area.width, fundo - area.getMaxY()), false);
			}
		}
		var camera = java.awt.geom.AffineTransform.getScaleInstance(zoom, zoom);
		camera.translate(-esquerda, -getCameraRenderY());
		return new java.awt.geom.Area(camera.createTransformedShape(sombra));
	}

	public boolean estaNaChuva(Rectangle area) {
		if (ambienteFechado() || !main.Game.cicloDiaNoite.estaChovendo()) return false;
		List<Rectangle> coberturas = coberturasDaChuva();
		coberturas.sort(java.util.Comparator.comparingInt(cobertura -> cobertura.x));
		int cobertoAte = area.x;
		for (Rectangle cobertura : coberturas) {
			if (cobertura.getMaxY() > area.y || cobertura.getMaxX() <= cobertoAte) continue;
			if (cobertura.x > cobertoAte) return true;
			cobertoAte = cobertura.x + cobertura.width;
			if (cobertoAte >= area.getMaxX()) return false;
		}
		return true;
	}

	protected void receberProdutoSerra(items.ItemColetavel produto) {
		coletorItens.adicionar(produto);
	}

	public void adicionarMesaFerreiro(construcao.MesaFerreiro mesa) {
		mesasFerreiro.add(mesa);
	}

	public void adicionarFornalha(construcao.Fornalha fornalha) {
		fornalhas.add(fornalha);
	}

	public void adicionarBancadaMarceneiro(construcao.MesaMarceneiro bancada) {

		bancadasMarceneiro.add(bancada);
	}

	public boolean temInteracaoCarrocaPrioritaria(Player jogador) {
		// Soltar a carroça também tem prioridade sobre menus.
		if (jogador.estaPuxandoCarroca()) {
			return true;
		}

		for (objetos.Objeto objeto : getObjetosConstrucao()) {
			if (objeto instanceof veiculos.Carroca carroca && carroca.podeIniciarPuxada(jogador)) {
				return true;
			}
		}

		return false;
	}

	public void definirAlvoCameraEditor(java.awt.Point ponto) {
		alvoCameraEditor = ponto == null ? null : new java.awt.Point(ponto);
	}

	public boolean abrirFerreiroEmContato(Player jogador, inventario.InventoryMenu menu) {

		if (!jogador.podeSentarParaEstudar()) {
			return false;
		}

		Rectangle contato = new Rectangle(jogador.getHitbox());
		contato.grow(2, 1);

		construcao.MesaFerreiro escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.MesaFerreiro mesa : mesasFerreiro) {
			if (!mesa.estaPronta() || mesa.estaDestruido() || mesa.estaQuebrando() || mesa.estaMarcadoParaDesmontar()) {
				continue;
			}

			Rectangle area = mesa.getHitbox();

			if (!contato.intersects(area)) {
				continue;
			}

			double distancia = Math.abs(contato.getCenterX() - area.getCenterX());

			if (distancia < menorDistancia) {
				escolhida = mesa;
				menorDistancia = distancia;
			}
		}

		return escolhida != null && menu.abrirFerreiro(this, escolhida);
	}

	public boolean abrirMarceneiroEmContato(Player jogador, inventario.InventoryMenu menu) {

		if (!jogador.podeSentarParaEstudar()) {
			return false;
		}

		Rectangle contato = new Rectangle(jogador.getHitbox());
		contato.grow(2, 1);

		construcao.MesaMarceneiro escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.MesaMarceneiro bancada : bancadasMarceneiro) {
			if (!bancada.estaPronta() || bancada.estaDestruido()) {
				continue;
			}

			Rectangle area = bancada.getHitbox();

			if (!contato.intersects(area)) {
				continue;
			}

			double distancia = Math.abs(contato.getCenterX() - area.getCenterX());

			if (distancia < menorDistancia) {
				escolhida = bancada;
				menorDistancia = distancia;
			}
		}

		return escolhida != null && menu.abrirMarceneiro(this, escolhida);
	}

	public Integer encontrarAlturaEntregaBancadaMarceneiro(items.TipoItem tipo, int destinoX, int larguraItem,
			int pesJogador) {

		Integer altura = null;
		int menorDistancia = Integer.MAX_VALUE;

		for (MesaMarceneiro bancada : bancadasMarceneiro) {
			if (bancada.getQuantidadeFaltante(tipo) <= 0) {
				continue;
			}

			Rectangle area = bancada.getHitbox();

			int destinoY = area.y + area.height - 1;
			int distancia = Math.abs(destinoY - pesJogador);

			if (destinoX < area.getMaxX() && destinoX + larguraItem > area.x
					&& distancia <= (int) (32 * Game.WORLD_SCALE) && distancia < menorDistancia) {

				altura = destinoY;
				menorDistancia = distancia;
			}
		}

		return altura;
	}

	public void adicionarMesaEstudos(construcao.MesaEstudos mesa) {
		mesasEstudos.add(mesa);
	}

	public construcao.MesaEstudos encontrarMesaEstudosEmContato(Player jogador) {

		if (!jogador.podeSentarParaEstudar()) {
			return null;
		}

		Rectangle contato = new Rectangle(jogador.getHitbox());
		contato.grow(2, 1);

		construcao.MesaEstudos escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.MesaEstudos mesa : mesasEstudos) {
			if (!mesa.estaPronta() || mesa.estaDestruido()) {
				continue;
			}

			if (!contato.intersects(mesa.getHitbox())) {
				continue;
			}

			double distancia = Math.abs(contato.getCenterX() - mesa.getHitbox().getCenterX());

			if (distancia < menorDistancia) {
				escolhida = mesa;
				menorDistancia = distancia;
			}
		}

		return escolhida;
	}

	public Integer encontrarAlturaEntregaMesaEstudos(items.TipoItem tipo, int destinoX, int larguraItem,
			int pesJogador) {
		Integer altura = null;
		int menorDistancia = Integer.MAX_VALUE;
		for (construcao.MesaEstudos mesa : mesasEstudos) {
			if (mesa.getQuantidadeFaltante(tipo) <= 0)
				continue;
			Rectangle area = mesa.getHitbox();
			int destinoY = area.y + area.height - 1;
			int distancia = Math.abs(destinoY - pesJogador);
			if (destinoX < area.getMaxX() && destinoX + larguraItem > area.x
					&& distancia <= (int) (32 * Game.WORLD_SCALE) && distancia < menorDistancia) {
				altura = destinoY;
				menorDistancia = distancia;
			}
		}
		return altura;
	}

	private final List<construcao.PortaInterior> portasInteriores = new ArrayList<>();
    public void adicionarPortaInterior(construcao.PortaInterior porta) {
        if (!ambienteFechado()) throw new IllegalStateException("Portas de cômodos exigem um interior.");
        portasInteriores.add(porta);
    }
    protected List<construcao.PortaInterior> getPortasInteriores() { return portasInteriores; }

    private final java.util.List<plataformaTiles.PlataformaTiles> plataformasTiles = new ArrayList<>();
    public void adicionarPlataformaTile(plataformaTiles.PlataformaTiles bloco) {
        if (!permiteConstrucao()) throw new IllegalStateException("Este cenário não permite construção.");
        plataformasTiles.add(bloco);
    }
    protected List<plataformaTiles.PlataformaTiles> getPlataformasTiles() { return plataformasTiles; }

	public boolean acionarBombaDagua(Player jogador) {
		if (!jogador.podeSentarParaEstudar()) return false;
		for (var bloco : plataformasTiles) {
			if (bloco instanceof BombaDagua bomba && bombaApoiadaNaTerra(bomba.getHitbox())
					&& bomba.acionar(jogador)) return true;
		}
		return false;
	}

	public boolean abrirForjaEmContato(Player jogador, inventario.InventoryMenu menu) {
		if (!jogador.podeSentarParaEstudar()) return false;
		if (getHotbarSave().getIndice() != 0 && getHotbarSave().getItemSelecionado() != null) return false;
		for (var bloco : plataformasTiles) {
			if (bloco instanceof ForjaRustica forja && forja.recolherLingoteFrio(this, jogador)) return true;
			if (bloco instanceof ForjaRustica forja && forja.areaDeTrabalho().intersects(jogador.getHitbox())
					&& menu.abrirForja(forja)) return true;
		}
		return false;
	}

	public objetos.Balde encontrarBaldeAoAlcance(Player jogador) {
		if (!jogador.podeSentarParaEstudar()) return null;
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Balde balde && !balde.estaDestruido() && !balde.estaQuebrando()
					&& jogador.podePegarObjeto(balde)) return balde;
		}
		return null;
	}

	public boolean posicionarBaldeSobBomba(objetos.Balde balde, Player jogador) {
		Rectangle corpo = balde.getHitbox();
		for (var bloco : plataformasTiles) {
			if (!(bloco instanceof BombaDagua bomba) || !bomba.estaPronta() || bomba.estaDestruido()
					|| bomba.estaQuebrando() || bomba.estaMarcadoParaDesmontar()
					|| !bombaApoiadaNaTerra(bomba.getHitbox())) continue;
			int piso = bomba.getY() + bomba.getHeight();
			int bocal = bomba.getBocalX();
			if (Math.abs(corpo.getCenterX() - bocal) > 12 * Game.WORLD_SCALE
					|| Math.abs(jogador.getHitbox().getMaxY() - piso) > 4 * Game.WORLD_SCALE) continue;
			balde.setX(balde.getX() + bocal - (int) corpo.getCenterX());
			balde.setY(balde.getY() + piso - (int) corpo.getMaxY());
			return true;
		}
		return false;
	}

	public int alturaSoloNatural(int x) {
		return Integer.MAX_VALUE;
	}

	private boolean bombaApoiadaNaTerra(Rectangle area) {
		return alturaSoloNatural(BombaDagua.xDaCaptacao(area.x)) == area.y + area.height;
	}

    private final java.util.List<construcao.Escada> escadas = new java.util.ArrayList<>();

	public void adicionarEscada(construcao.Escada escada) {
		escadas.add(escada);
	}

	public Integer encontrarAlturaEntregaEscada(items.TipoItem tipo, int destinoX, int larguraItem, int pesJogador) {
		Integer melhor = null;
		int distanciaMenor = Integer.MAX_VALUE;
		for (construcao.Escada escada : escadas) {
			if (escada.estaPronta() || escada.getQuantidadeFaltante(tipo) <= 0)
				continue;
			java.awt.Rectangle area = escada.getHitbox();
			int altura = area.y + area.height - 1;
			int distancia = Math.abs(altura - pesJogador);
			if (destinoX < area.getMaxX() && destinoX + larguraItem > area.x && distancia <= construcao.Escada.ALTURA
					&& distancia < distanciaMenor) {
				melhor = altura;
				distanciaMenor = distancia;
			}
		}
		return melhor;
	}

    public Integer encontrarAlturaEntregaPlataformaTile(items.TipoItem tipo, int destinoX,
            int larguraItem, int pesJogador) {
        Integer melhor = null;
        int distanciaMenor = Integer.MAX_VALUE;
        for (var bloco : plataformasTiles) {
            if (bloco instanceof ForjaRustica forja) {
                Integer alturaForja = forja.alturaDeEntrega(tipo, destinoX, larguraItem, pesJogador);
                if (alturaForja != null) return alturaForja;
            }
            if (bloco.estaPronta() || bloco.getQuantidadeFaltante(tipo) <= 0) continue;
            Rectangle area = bloco.getHitbox();
            int altura = (int)area.getMaxY() - 1;
            int distancia = Math.abs(altura - pesJogador);
            if (destinoX < area.getMaxX() && destinoX + larguraItem > area.x
                    && distancia <= 64 && distancia < distanciaMenor) {
                melhor = altura;
                distanciaMenor = distancia;
            }
        }
        return melhor;
    }

	public boolean colideComEscada(java.awt.Rectangle area) {
		for (construcao.Escada escada : escadas)
			if (area.intersects(escada.getHitbox()))
				return true;
		return false;
	}

	public boolean temApoioDeEscada(java.awt.Rectangle area) {
		for (construcao.Escada escada : escadas) {
			if (escadaUtilizavel(escada) && area.x == escada.getX() && area.width == escada.getWidth()
					&& area.getMaxY() == escada.getY())
				return true;
		}
		return false;
	}

	private construcao.Escada encontrarEscadaEmContato(Player jogador) {
		java.awt.Rectangle contato = new java.awt.Rectangle(jogador.getHitbox());

		// Inclui o contato dos pés com o topo da escada.
		contato.grow(1, 1);

		for (construcao.Escada escada : escadas) {
			if (escada.estaPronta() && !escada.estaDestruido() && !escada.estaQuebrando()
                    && contato.intersects(escada.getHitbox())) {
				return escada;
			}
		}

		return null;
	}

	private boolean projetoInacabado(objetos.Objeto objeto) {
		if (objeto instanceof construcao.Triturador triturador) return !triturador.estaPronta();
        if (objeto instanceof construcao.PortaInterior porta) return !porta.estaPronta();
        if (objeto instanceof plataformaTiles.PlataformaTiles bloco) return !bloco.estaPronta();

		if (objeto instanceof construcao.MesaFerreiro mesa) {
			return !mesa.estaPronta();
		}

		if (objeto instanceof construcao.Fornalha fornalha) {
			return !fornalha.estaPronta();
		}

		if (objeto instanceof MesaMarceneiro bancada) {
			return !bancada.estaPronta();
		}

		if (objeto instanceof construcao.MesaEstudos mesa)
			return !mesa.estaPronta();
		if (objeto.estaDestruido()) {
			return false;
		}

		if (objeto instanceof construcao.Bau projeto) {
			return !projeto.estaPronta();
		}

		if (objeto instanceof construcao.Longarina projeto) {
			return !projeto.estaPronta();
		}

		if (objeto instanceof construcao.SerraCircular projeto) {
			return !projeto.estaPronta();
		}

		if (objeto instanceof construcao.ProjetoCarroca projeto) {
			return !projeto.estaPronta();
		}

		if (objeto instanceof construcao.CasaDeMadeiraRustica projeto) {
			return !projeto.estaPronta();
		}

		if (objeto instanceof construcao.Escada projeto) {
			return !projeto.estaPronta();
		}

		return false;
	}

	public boolean temProjetosInacabados() {
		for (Entity entidade : ocupantesEdicao()) {
			if (entidade instanceof objetos.Objeto objeto && projetoInacabado(objeto)) {
				return true;
			}
		}

		return false;
	}

	public objetos.Objeto encontrarProjetoInacabado(Rectangle seletor) {

		objetos.Objeto escolhido = null;
		double menorDistancia = Double.MAX_VALUE;

		for (Entity entidade : ocupantesEdicao()) {
			if (!(entidade instanceof objetos.Objeto objeto) || !projetoInacabado(objeto)) {
				continue;
			}

			Rectangle area = objeto.getHitbox();

			if (!seletor.intersects(area)) {
				continue;
			}

			double distancia = java.awt.geom.Point2D.distanceSq(seletor.getCenterX(), seletor.getCenterY(),
					area.getCenterX(), area.getCenterY());

			if (distancia < menorDistancia) {
				escolhido = objeto;
				menorDistancia = distancia;
			}
		}

		return escolhido;
	}

	private void adicionarMaterialInvestido(List<inventario.ItemStack> materiais, objetos.Objeto projeto,
			items.TipoItem tipo, int necessario) {

		int faltando = projeto.getQuantidadeFaltante(tipo);

		if (faltando < 0) {
			return;
		}

		int custo = projeto.custoMaterial(tipo, necessario);
		int recebido = Math.max(0, custo - faltando);

		if (recebido > 0) {
			materiais.add(new inventario.ItemStack(tipo, recebido));
		}
	}

	private List<inventario.ItemStack> materiaisDoProjeto(objetos.Objeto projeto) {

		List<inventario.ItemStack> materiais = new ArrayList<>();
		if (projeto instanceof objetos.Amolador amolador) {
			java.util.Collections.addAll(materiais, amolador.materiaisInvestidos());
			return materiais;
		}
		if (projeto instanceof construcao.Triturador triturador) {
			for (var material : construcao.Triturador.materiais(triturador.ehGrande())) {
				int recebido = material.quantidade() - triturador.getQuantidadeFaltante(material.tipo());
				if (material.tipo() == items.TipoItem.BARRA_FERRO_REFORCADO)
					recebido -= triturador.getFerroComumInvestido();
				if (material.tipo() == items.TipoItem.BARRA_FERRO
						&& triturador.getFerroComumLegado() + triturador.getFerroReforcadoLegado() > 0)
					recebido = triturador.getFerroComumLegado();
				if (recebido > 0) materiais.add(new inventario.ItemStack(material.tipo(), recebido));
			}
			if (triturador.getGravetosLegados() > 0)
				materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA_FINA, triturador.getGravetosLegados()));
			if (triturador.getFerroReforcadoLegado() > 0)
				materiais.add(new inventario.ItemStack(items.TipoItem.BARRA_FERRO_REFORCADO, triturador.getFerroReforcadoLegado()));
			if (triturador.getFerroComumInvestido() > 0)
				materiais.add(new inventario.ItemStack(items.TipoItem.BARRA_FERRO, triturador.getFerroComumInvestido()));
			return materiais;
		}
        if (projeto instanceof construcao.PortaInterior porta) {
            if (porta.getTroncosRecebidos() > 0) materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA,porta.getTroncosRecebidos()));
            if (porta instanceof construcao.Alcapao alcapao && alcapao.getGravetosNasEscadas() > 0)
                materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA_FINA, alcapao.getGravetosNasEscadas()));
            return materiais;
        }
        if (projeto instanceof plataformaTiles.PlataformaTiles bloco) {
            int ferroComum = bloco instanceof BombaDagua bomba ? bomba.getFerroComumInvestido() : 0;
            int materialAtual = bloco.getMateriaisInvestidos() - ferroComum;
            if (materialAtual > 0) materiais.add(new inventario.ItemStack(bloco.getMaterial(), materialAtual));
            if (ferroComum > 0) materiais.add(new inventario.ItemStack(items.TipoItem.BARRA_FERRO, ferroComum));
            if (bloco instanceof plataformaTiles.ProjetoJangada jangada) {
                int gravetos = plataformaTiles.ProjetoJangada.GRAVETOS - jangada.getQuantidadeFaltante(items.TipoItem.MADEIRA_FINA);
                if (gravetos > 0) materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA_FINA, gravetos));
            }
            if (bloco instanceof ForjaRustica forja) {
                if (forja.getPedrasRecebidas() > 0)
                    materiais.add(new inventario.ItemStack(items.TipoItem.PEDRA, forja.getPedrasRecebidas()));
                if (forja.getCarvoesRecebidos() > 0)
                    materiais.add(new inventario.ItemStack(items.TipoItem.CARVAO, forja.getCarvoesRecebidos()));
                if (forja.getFerroAntigo() > 0)
                    materiais.add(new inventario.ItemStack(items.TipoItem.BARRA_FERRO, forja.getFerroAntigo()));
            }
            if (bloco instanceof CoberturaMaquinas cobertura) {
                if (cobertura.getTabuasAntigas() > 0)
                    materiais.add(new inventario.ItemStack(items.TipoItem.TABUA, cobertura.getTabuasAntigas()));
            }
            return materiais;
        }

		if (projeto instanceof construcao.MesaFerreiro) {
			adicionarMaterialInvestido(materiais, projeto, construcao.MesaFerreiro.MATERIAL,
					construcao.MesaFerreiro.MATERIAL_NECESSARIO);

		} else if (projeto instanceof construcao.Fornalha) {
			adicionarMaterialInvestido(materiais, projeto, construcao.Fornalha.MATERIAL,
					construcao.Fornalha.MATERIAL_NECESSARIO);

		} else if (projeto instanceof MesaMarceneiro) {
				adicionarMaterialInvestido(materiais, projeto, MesaMarceneiro.MATERIAL,
						MesaMarceneiro.MATERIAL_NECESSARIO);

			} else if (projeto instanceof construcao.MesaEstudos) {
				adicionarMaterialInvestido(materiais, projeto, construcao.MesaEstudos.MATERIAL,
						construcao.MesaEstudos.MATERIAL_NECESSARIO);
			} else if (projeto instanceof construcao.Bau bau) {
				if (bau.getMateriaisInvestidos() > 0)
					materiais.add(new inventario.ItemStack(bau.getMaterial(), bau.getMateriaisInvestidos()));

			} else if (projeto instanceof Longarina longarina) {
				int linhas = Longarina.LINHAS_NECESSARIAS - longarina.getQuantidadeFaltante(items.TipoItem.LINHA);
				int tabuas = Longarina.TABUAS_NECESSARIAS - longarina.getQuantidadeFaltante(items.TipoItem.TABUA);
				if (linhas > 0) materiais.add(new inventario.ItemStack(items.TipoItem.LINHA, linhas));
				if (tabuas > 0) materiais.add(new inventario.ItemStack(items.TipoItem.TABUA, tabuas));
				if (longarina.getTroncosDaReceitaAnterior() > 0)
					materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA, longarina.getTroncosDaReceitaAnterior()));

			} else if (projeto instanceof construcao.SerraCircular) {
				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA,
						construcao.SerraCircular.MATERIAL_NECESSARIO);

				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA_FINA,
						construcao.SerraCircular.MATERIAL_NECESSARIO);

			} else if (projeto instanceof construcao.ProjetoCarroca carroca) {
				if (carroca.getTroncosDaReceitaAntiga() > 0) {
					materiais.add(new inventario.ItemStack(items.TipoItem.MADEIRA, carroca.getTroncosDaReceitaAntiga()));
				}

				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA_FINA,
						construcao.ProjetoCarroca.MADEIRAS_NECESSARIAS);

			} else if (projeto instanceof construcao.Galpao) {
				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.LINHA, construcao.Galpao.LINHAS);
			} else if (projeto instanceof construcao.CasaDeMadeiraRustica) {
				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA,
						construcao.CasaDeMadeiraRustica.TRONCOS_NECESSARIOS);

				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA_FINA,
						construcao.CasaDeMadeiraRustica.MADEIRAS_NECESSARIAS);

				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.PEDRA,
						construcao.CasaDeMadeiraRustica.PEDRAS_NECESSARIAS);

			} else if (projeto instanceof construcao.Escada escada) {
				adicionarMaterialInvestido(materiais, projeto, items.TipoItem.MADEIRA_FINA,
						construcao.Escada.MATERIAL_NECESSARIO);
				if (escada.getLingotesRecebidos() > 0)
					materiais.add(new inventario.ItemStack(items.TipoItem.BARRA_FERRO_REFORCADO, escada.getLingotesRecebidos()));
			}

		return materiais;
	}

	public String removerProjetoInacabado(objetos.Objeto projeto) {

		if (!ocupantesEdicao().contains(projeto) || !projetoInacabado(projeto)) {

			return "Esse projeto não está mais disponível.";
		}

		if (temConstrucaoApoiadaSobre(projeto)) {
			return "Retire a construção apoiada nesse projeto.";
		}

		List<inventario.ItemStack> materiais = materiaisDoProjeto(projeto);

		List<items.ItemColetavel> quedas = new ArrayList<>();

		int totalUnidades = 0;

		for (inventario.ItemStack pilha : materiais) {
			totalUnidades += pilha.getQuantidade();
		}

		// Prepara toda a devolução antes de remover o projeto.
		for (inventario.ItemStack pilha : materiais) {
			int grupos = Math.min(12, pilha.getQuantidade());

			int porGrupo = pilha.getQuantidade() / grupos;
			int excedentes = pilha.getQuantidade() % grupos;

			for (int i = 0; i < grupos; i++) {
				int quantidade = porGrupo + (i < excedentes ? 1 : 0);

				items.ItemColetavel queda = coletorItens.prepararQueda(pilha.copiar(quantidade), projeto.getHitbox(),
						getPlataformasConstrucao(), getLarguraCenario(), totalUnidades);

				if (queda == null) {
					return "Não há chão válido para devolver os materiais.";
				}

				quedas.add(queda);
			}
		}

		boolean removido = portasInteriores.remove(projeto) || plataformasTiles.remove(projeto) || baus.remove(projeto) || longarinas.remove(projeto) || serras.remove(projeto)
				|| projetosCarroca.remove(projeto) || casas.remove(projeto) || escadas.remove(projeto)
				|| mesasEstudos.remove(projeto) || bancadasMarceneiro.remove(projeto) || mesasFerreiro.remove(projeto)
				|| fornalhas.remove(projeto) || trituradores.remove(projeto);

		if (!removido) {
			return "Não foi possível remover esse projeto.";
		}

		for (items.ItemColetavel queda : quedas) {
			coletorItens.adicionar(queda);
		}

		audios.Audio.tocarMadeiraQuebrando();

		return "";
	}

	public boolean maquinaSobreMaquina(objetos.Objeto objeto, Rectangle destino) {

		if (!(objeto instanceof construcao.SerraCircular)) {
			return false;
		}

		for (construcao.SerraCircular serra : serras) {
			if (serra == objeto || serra.estaDestruido()) {
				continue;
			}

			Rectangle corpo = serra.getHitbox();

			boolean sobrepoeHorizontal = destino.x < corpo.getMaxX() && destino.getMaxX() > corpo.x;

			if (!sobrepoeHorizontal) {
				continue;
			}

			int alturaMesa = serra.getY() + (int) (8 * Game.WORLD_SCALE);

			boolean sobreTopo = destino.getMaxY() == corpo.y;

			boolean sobreMesa = destino.getMaxY() == alturaMesa;

			if (sobreTopo || sobreMesa) {
				return true;
			}
		}

		return false;
	}

    public boolean temEscadaEmContato(Player jogador) {
        return encontrarEscadaEmContato(jogador) != null;
    }

	public boolean temInteracaoEscada(Player jogador) {
		if (jogador.pegando || jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()) {

			return false;
		}

		// Se já carrega a escada, a ação serve para colocá-la.
		if (jogador.estaCarregandoEscada()) {
			return true;
		}

		// Precisa liberar o objeto carregado antes de pegar a escada.
		if (jogador.segurando || jogador.temTransporteTroncos() || jogador.estaPuxandoCarroca()) {

			return false;
		}

		// Escada em contato tem prioridade sobre itens e máquinas.
		return encontrarEscadaEmContato(jogador) != null;
	}

	protected boolean interagirEscada(Player jogador) {
		if (!temInteracaoEscada(jogador))
			return false;

		if (jogador.estaCarregandoEscada()) {
			construcao.Escada carga = jogador.getEscadaNoOmbro();
			Rectangle destino = destinoEscadaPronta(jogador);

			// SE O LOCAL FOR INVÁLIDO, CONSERVA A ESCADA NO OMBRO.
			if (podeColocarEscadaPronta(carga, jogador, destino)) {
				carga.setX(destino.x);
				carga.setY(destino.y);
				adicionarEscadaPronta(carga, jogador);
				jogador.soltarEscada();
				audios.Audio.tocarColocarObjeto();
			}
			return true;
		}

		construcao.Escada escolhida = encontrarEscadaEmContato(jogador);
		// RETIRA DE CIMA PARA BAIXO PARA NÃO DEIXAR LANCES FLUTUANDO.
		for (construcao.Escada outra : escadas) {
			if (outra != escolhida && outra.getX() == escolhida.getX()
					&& outra.getY() + outra.getHeight() == escolhida.getY())
				return true;
		}

		if (temConstrucaoApoiadaSobre(escolhida)) {
			return true;
		}

		escadas.remove(escolhida);
		jogador.pegarEscada(escolhida);
		audios.Audio.tocarPegarBloco();
		return true;
	}

	private Rectangle destinoEscadaPronta(Player jogador) {
		Rectangle corpo = jogador.getHitbox();
		int pes = (int) corpo.getMaxY();
		int largura = construcao.Escada.LARGURA, altura = construcao.Escada.ALTURA;
		int x = jogador.direcaoAtual == jogador.direita ? corpo.x + corpo.width + 8 : corpo.x - largura - 8;
		int y = pes - altura;
		Rectangle livre = new Rectangle(limitarXConstrucao(x, largura), y, largura, altura);
		Rectangle alcance = corpo.union(livre);
		alcance.grow(12, 0);
		int melhorDistancia = 25;
		for (construcao.Escada base : escadas) {
			if (!escadaUtilizavel(base) || alcance.x >= base.getX() + base.getWidth()
					|| alcance.getMaxX() <= base.getX()) continue;
			int distancia = Math.abs(pes - base.getY());
			if (jogador.estaNaEscada()) distancia = Math.min(distancia, Math.abs(jogador.getY() - base.getY()));
			if (distancia >= melhorDistancia) continue;
			Rectangle encaixe = new Rectangle(base.getX(), base.getY() - altura, largura, altura);
			if (encaixe.y < getLimiteSuperiorConstrucao() || colideComEscada(encaixe)) continue;
			melhorDistancia = distancia;
			livre = encaixe;
		}
		return livre;
	}

	public boolean colocarEscadaDaHotbar(Player jogador) {
		if (!permiteConstrucao()) return false;
		Rectangle destino = destinoEscadaPronta(jogador);
		var escada = construcao.Escada.criarPronta(destino.x, destino.y);
		if (!podeColocarEscadaPronta(escada, jogador, destino)) return false;
		adicionarEscadaPronta(escada, jogador);
		audios.Audio.tocarColocarObjeto();
		return true;
	}

	private void adicionarEscadaPronta(construcao.Escada escada, Player jogador) {
		Rectangle corpo = jogador.getHitbox();
		int pes = (int) corpo.getMaxY();
		boolean estavaNoTopo = temApoioDeEscada(escada.getHitbox())
				&& corpo.x < escada.getX() + escada.getWidth() + 10
				&& corpo.getMaxX() > escada.getX() - 10
				&& Math.abs(pes - (escada.getY() + escada.getHeight())) <= 4;
		colocarConstrucaoNaFrente(escada);
		adicionarEscada(escada);
		if (estavaNoTopo) jogador.iniciarNaEscada();
	}

	private boolean escadaUtilizavel(construcao.Escada escada) {
		return escada.estaPronta() && !escada.estaDestruido() && !escada.estaQuebrando() && escada.getVy() == 0;
	}

	protected void atualizarQuedaDasEscadas() {
		if (escadas.isEmpty()) return;
		var lances = new ArrayList<>(escadas);
		lances.removeIf(escada -> escada.estaDestruido() || escada.estaQuebrando());
		lances.sort(java.util.Comparator.comparingInt(construcao.Escada::getY).reversed());
		var posicoesAntes = new java.util.IdentityHashMap<construcao.Escada, Rectangle>();
		for (var escada : lances) posicoesAntes.put(escada, escada.getHitbox());
		var pisos = getPlataformasConstrucao();
		var apoios = listarApoiosConstrucao(null).stream()
				.filter(apoio -> !(apoio.dono() instanceof plataformas.Plataforma
						|| apoio.dono() instanceof plataformaTiles.PlataformaTiles
						|| apoio.dono() instanceof construcao.Escada)).toList();
		for (int i = 0; i < lances.size(); i++) {
			var escada = lances.get(i);
			Rectangle antes = posicoesAntes.get(escada);
			construcao.Escada base = null;
			for (int j = 0; j < i; j++) {
				var outra = lances.get(j);
				Rectangle corpoBase = posicoesAntes.get(outra);
				if (antes.x == corpoBase.x && antes.getMaxY() == corpoBase.y) {
					base = outra;
					break;
				}
			}
			if (base != null) {
				escada.y = base.getYPreciso() - antes.height - (antes.y - escada.getY());
				escada.vy = base.getVy();
				continue;
			}
			if (objetoNaAgua(antes)) Gravity.aplicarNaAgua(escada);
			else Gravity.apply(escada);
			for (var piso : pisos) Collision.plataforma(escada, piso, antes);
			for (var apoio : apoios) {
				Rectangle area = apoio.area();
				Collision.plataforma(escada, new plataformas.Plataforma(area.x, area.y, area.width, 1), antes);
			}
			for (int j = 0; j < i; j++) {
				var outra = lances.get(j);
				if (outra.getVy() == 0) {
					Rectangle topo = outra.getApoio();
					Collision.plataforma(escada, new plataformas.Plataforma(topo.x, topo.y, topo.width, 1), antes);
				}
			}
		}
	}

// UNE APENAS LANCES PRONTOS, ALINHADOS E SEM ESPAÇOS ENTRE ELES.
	public int getCentroEscalada(Rectangle faixa) { return (int) faixa.getCenterX() - 8; }

	public java.awt.Rectangle encontrarFaixaEscada(Player jogador) {
		java.awt.Rectangle corpo = jogador.getHitbox();
		double pes = jogador.y + corpo.y - jogador.getY() + corpo.height;
		int margem = jogador.estaNaEscada() ? 10 : 6;
		construcao.Escada inicial = null;
		for (construcao.Escada escada : escadas) {
			if (escadaUtilizavel(escada) && corpo.x < escada.getX() + escada.getWidth() + margem
					&& corpo.getMaxX() > escada.getX() - margem && pes >= escada.getY() - 4
					&& pes <= escada.getY() + escada.getHeight() + 4) {
				inicial = escada;
				break;
			}
		}
		if (inicial == null)
			return null;
		int topo = inicial.getY();
		int base = inicial.getY() + inicial.getHeight();
		boolean mudou;
		do {
			mudou = false;
			for (construcao.Escada escada : escadas) {
				if (!escadaUtilizavel(escada) || escada.getX() != inicial.getX())
					continue;
				if (escada.getY() + escada.getHeight() == topo) {
					topo = escada.getY();
					mudou = true;
				}
				if (escada.getY() == base) {
					base = escada.getY() + escada.getHeight();
					mudou = true;
				}
			}
		} while (mudou);
		return new java.awt.Rectangle(inicial.getX(), topo, inicial.getWidth(), base - topo);
	}

	protected void apoiarJogadorNasEscadas(Player jogador, double pesAntes) {
		for (construcao.Escada escada : escadas) {
			if (!escadaUtilizavel(escada)) continue;
			boolean temLanceAcima = false;
			for (construcao.Escada acima : escadas) {
				if (acima != escada && acima.estaPronta() && !acima.estaDestruido() && !acima.estaQuebrando()
						&& acima.getX() == escada.getX() && acima.getWidth() == escada.getWidth()
						&& acima.getY() + acima.getHeight() == escada.getY()) {
					temLanceAcima = true;
					break;
				}
			}
			// As emendas não são pisos: só o topo da sequência sustenta o jogador.
			if (!temLanceAcima) Collision.apoiarPorCima(jogador, escada.getApoio(), pesAntes);
		}
	}

	// HOTBAR COMPARTILHADA POR TODOS OS CENARIO
	protected Hotbar hotbar;
	protected final ColetorItens coletorItens = new ColetorItens();
	private int larguraCenario = main.Game.CANVASWIDTH;
	private int cameraX;
	protected double cameraRenderX;
	protected double cameraRenderY;
	private final engine.PixelCamera acompanhamentoCamera = new engine.PixelCamera();
	private long ultimoPassoCamera = -1;
	private boolean cameraEmConstrucao;
	// APROXIMA O MUNDO: CADA PIXEL DO SPRITE OCUPA 2 PIXELS LÓGICOS EXATOS.
	// EVITA ZOOMS COMO 0.8, QUE DEFORMAM O SPRITE ANTES DA APRESENTAÇÃO.
	private static final double ZOOM_CENARIO = 0.70;
	private int cameraY;
	private Integer centroCameraConstrucao;
	private objetos.Objeto depositoTroncosAtual; // GUARDA O DEPÓSITO DO CICLO ATUAL.
	private boolean guardandoTroncos; // FALSE = RETIRAR; TRUE = GUARDAR.
	private static final int INTERVALO_TRANSFERENCIA_CARGA = 12;
	private objetos.Objeto depositoEmTransferencia;
	private boolean guardarDurantePressionamento;
	private int esperaTransferenciaCarga;

	private final java.util.List<construcao.Longarina> longarinas = new java.util.ArrayList<>();
	private final java.util.List<construcao.Bau> baus = new java.util.ArrayList<>();
	private final java.util.List<construcao.SerraCircular> serras = new java.util.ArrayList<>();
	private final java.util.concurrent.ConcurrentLinkedQueue<Runnable> pedidosSerra = new java.util.concurrent.ConcurrentLinkedQueue<>();
	private final java.util.List<construcao.ProjetoCarroca> projetosCarroca = new java.util.ArrayList<>();
	private final java.util.List<construcao.CasaDeMadeiraRustica> casas = new java.util.ArrayList<>();

	public void adicionarCasa(construcao.CasaDeMadeiraRustica casa) {
		casas.add(casa);
	}

	public boolean temObjetoAtrasDaInterface(Rectangle tela, Player jogador) {
		double zoom = getZoom();
		java.awt.Point centro = getCentroPlayerNaTela(jogador);
		Rectangle corpo = jogador.getCorpoParaParede();
		double largura = corpo.width * zoom;
		double altura = corpo.height * zoom;
		if (tela.intersects(centro.x - largura / 2, centro.y - altura / 2, largura, altura)) return true;

		var areaMundo = new java.awt.geom.Rectangle2D.Double(getCameraRenderX() + tela.x / zoom,
				getCameraRenderY() + tela.y / zoom, tela.width / zoom, tela.height / zoom);
		for (Entity entidade : ocupantesEdicao()) {
			if (entidade instanceof objetos.Objeto objeto) {
				if (!objeto.estaDestruido() && !(objeto instanceof objetos.Barco barco && barco.getPontoAtracado() != null)
						&& areaMundo.intersects(objeto.getAreaVisual())) return true;
			} else if (areaMundo.intersects(entidade.getHitbox())) return true;
		}
		return sobrepoeObjetoDoCenario(areaMundo);
	}

	protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) { return false; }

	protected List<Entity> ocupantesEdicao() {
		List<Entity> lista = new ArrayList<>();

		lista.addAll(getEntidadesConstrucao());
		lista.addAll(getObjetosConstrucao());

		lista.addAll(portasInteriores);
        lista.addAll(plataformasTiles);
        lista.addAll(baus);
		lista.addAll(longarinas);
		lista.addAll(serras);
		lista.addAll(projetosCarroca);
		lista.addAll(casas);
		lista.addAll(escadas);
		lista.addAll(mesasEstudos);
		lista.addAll(bancadasMarceneiro);
		lista.addAll(mesasFerreiro);
		lista.addAll(fornalhas);
		lista.addAll(trituradores);

		return lista;
	}

	private List<MoverConstrucao> construcoesEdicao() {
		List<MoverConstrucao> lista = new ArrayList<>();

		for (Entity entidade : ocupantesEdicao()) {
			if (entidade instanceof MoverConstrucao objeto && !objeto.estaDestruido() && !lista.contains(objeto)) {

				lista.add(objeto);
			}
		}

		return lista;
	}

	public void colocarConstrucaoNaFrente(MoverConstrucao projeto) {
		int ordem = 0;
		for (var objeto : construcoesEdicao()) ordem = Math.max(ordem, objeto.getOrdemNaCamada());
		projeto.definirOrdemNaCamada(ordem + 1);
	}

	public MoverConstrucao encontrarConstrucaoEdicao(Rectangle seletor) {

		MoverConstrucao escolhida = null;
		int melhorPrioridade = Integer.MAX_VALUE;
		double menorDistancia = Double.MAX_VALUE;
		double x = seletor.getCenterX();
		double y = seletor.getCenterY();

		for (MoverConstrucao objeto : construcoesEdicao()) {
			Rectangle area = areaSelecaoConstrucao(objeto);
			if (!seletor.intersects(area)) continue;

			Rectangle corpo = objeto instanceof CoberturaMaquinas cobertura ? cobertura.areaTelhado() : objeto.getHitbox();
			int prioridade = corpo.contains(x, y) ? 0 : area.contains(x, y) ? 1 : 2;
			double distancia = java.awt.geom.Point2D.distanceSq(x, y, area.getCenterX(), area.getCenterY());

			boolean adiante = escolhida != null && prioridade == 0
					&& objeto.getOrdemNaCamada() != escolhida.getOrdemNaCamada()
					? objeto.getOrdemNaCamada() > escolhida.getOrdemNaCamada() : distancia < menorDistancia;
			if (prioridade < melhorPrioridade || (prioridade == melhorPrioridade && adiante)) {
				escolhida = objeto;
				melhorPrioridade = prioridade;
				menorDistancia = distancia;
			}
		}

		return escolhida;
	}

	public Rectangle areaSelecaoConstrucao(MoverConstrucao objeto) {
		Rectangle visual = new Rectangle(objeto.getX(), objeto.getY(), objeto.getWidth(), objeto.getHeight());
		return visual.union(objeto.getHitbox());
	}

	private Rectangle encaixarLongarina(objetos.Objeto selecionada, Rectangle livre) {

		if (selecionada instanceof CoberturaMaquinas || selecionada instanceof BombaDagua || selecionada instanceof ForjaRustica) return livre;
        boolean bloco = selecionada instanceof plataformaTiles.PlataformaTiles;
		if (!bloco && !(selecionada instanceof construcao.Longarina) && !(selecionada instanceof construcao.Escada)) {
			return livre;
		}

		final int toleranciaX = 14;
		final int toleranciaY = 14;

		Rectangle melhor = livre;
		double menorDistancia = Double.MAX_VALUE;

		for (MoverConstrucao outra : construcoesEdicao()) {
            boolean mesmoTipo = bloco ? outra instanceof plataformaTiles.PlataformaTiles
					&& !(outra instanceof CoberturaMaquinas) && !(outra instanceof BombaDagua)
					&& !(outra instanceof ForjaRustica)
                    : selecionada instanceof construcao.Escada ? outra instanceof construcao.Escada
                    : outra instanceof construcao.Longarina;
			if (outra == selecionada || !mesmoTipo || outra.estaDestruido()
					|| outra.estaQuebrando()) {
				continue;
			}

			Rectangle alvo = outra.getHitbox();

			java.util.List<Rectangle> candidatos = new ArrayList<>(java.util.List.of(
					// Em cima: a base da selecionada toca o topo da outra.
					new Rectangle(alvo.x, alvo.y - livre.height, livre.width, livre.height),

					// À esquerda.
					new Rectangle(alvo.x - livre.width, alvo.y, livre.width, livre.height),

					// À direita.
					new Rectangle(alvo.x + alvo.width, alvo.y, livre.width, livre.height)));
            if (bloco) candidatos.add(new Rectangle(alvo.x, alvo.y + alvo.height, livre.width, livre.height));

			for (Rectangle candidato : candidatos) {
				int diferencaX = Math.abs(candidato.x - livre.x);
				int diferencaY = Math.abs(candidato.y - livre.y);

				if (diferencaX > toleranciaX || diferencaY > toleranciaY) {
					continue;
				}

				double distancia = Math.hypot(diferencaX, diferencaY);

				if (distancia >= menorDistancia) {
					continue;
				}

				if (maquinaSobreMaquina(selecionada, candidato)) {
					continue;
				}

				if (!localLivreSobreSuperficie(selecionada, Game.player, candidato, false)) {
					continue;
				}

				melhor = candidato;
				menorDistancia = distancia;
			}
		}

		return melhor;
	}

	private Rectangle apoiarAlcapao(construcao.Alcapao alcapao, Rectangle desejado) {
		Rectangle melhor = desejado;
		int distancia = Integer.MAX_VALUE;
		for (Rectangle apoio : apoiosEdicao(alcapao)) {
			Rectangle candidato = new Rectangle(desejado.x, apoio.y - desejado.height, desejado.width, desejado.height);
			if (candidato.y < getLimiteSuperiorConstrucao() || !temApoioSolido(candidato, alcapao)) continue;
			int atual = Math.abs(candidato.y - desejado.y);
			if (atual < distancia) { melhor = candidato; distancia = atual; }
		}
		return melhor;
	}

	public Rectangle destinoConstrucaoEdicao(objetos.Objeto selecionada, int mouseX, int mouseY) {

		Rectangle corpo = selecionada.getHitbox();


		int largura = corpo.width;
		int altura = corpo.height;

		int px = limitarXConstrucao(mouseX - largura / 2, largura);
		if (selecionada instanceof BombaDagua) {
			int solo = alturaSoloNatural(BombaDagua.xDaCaptacao(px));
			if (solo != Integer.MAX_VALUE) return new Rectangle(px, solo - altura, largura, altura);
		}
		if (selecionada instanceof construcao.Alcapao alcapao)
			return apoiarAlcapao(alcapao, new Rectangle(px, mouseY - altura / 2, largura, altura));

        if (selecionada instanceof construcao.PortaInterior) {
            int py = Math.max(getLimiteSuperiorConstrucao(), Math.min(mouseY - altura / 2,
                    getLimiteInferiorConstrucao() - altura));
            return new Rectangle(px, py, largura, altura);
        }

		int limiteInferior = getLimiteInferiorConstrucao() - altura;

		for (plataformas.Plataforma plataforma : getPlataformasConstrucao()) {

			boolean sobrepoeHorizontal = px < plataforma.getX() + plataforma.getWidth()
					&& px + largura > plataforma.getX();

			if (sobrepoeHorizontal && !(plataforma instanceof plataformas.PlataformaAndar)) {
				limiteInferior = Math.min(limiteInferior, plataforma.getY() - altura);
			}
		}

		int py = Math.max(getLimiteSuperiorConstrucao(), Math.min(mouseY - altura / 2, limiteInferior));

		int yDesejado = py;
		int menorDistancia = 9;

		for (Rectangle apoio : apoiosEdicao(selecionada)) {
			Rectangle candidato = new Rectangle(px, apoio.y - altura, largura, altura);

			if (!temApoioSolido(candidato, selecionada)) {
				continue;
			}

			int candidatoY = apoio.y - altura;

			if (candidatoY < getLimiteSuperiorConstrucao() || candidatoY > limiteInferior) {
				continue;
			}

			int distancia = Math.abs(candidatoY - yDesejado);

			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				py = candidatoY;
			}
		}

		Rectangle livre = new Rectangle(px, py, largura, altura);
		return encaixarLongarina(selecionada, livre);
	}

	public boolean localLivreConstrucaoEdicao(MoverConstrucao selecionada, Player jogador, Rectangle area) {

		if (maquinaSobreMaquina(selecionada, area)) {
			return false;
		}

		return localLivreSobreSuperficie(selecionada, jogador, area, selecionada instanceof construcao.PortaInterior,
				selecionada instanceof construcao.Alcapao);
	}

	public Rectangle destinoMovimentoConstrucao(MoverConstrucao selecionada, int mouseX, int mouseY) {
		if (selecionada instanceof construcao.Alcapao || selecionada instanceof BombaDagua)
			return destinoConstrucaoEdicao(selecionada, mouseX, mouseY);
		Rectangle corpo = selecionada.getHitbox();
		int x = limitarXConstrucao(mouseX - corpo.width / 2, corpo.width);
		int y = Math.max(getLimiteSuperiorConstrucao(),
				Math.min(mouseY - corpo.height / 2, getLimiteInferiorConstrucao() - corpo.height));
		return new Rectangle(x, y, corpo.width, corpo.height);
	}

	public void moverConstrucaoComAcessorios(MoverConstrucao estrutura, Rectangle destino) {
		Rectangle anterior = estrutura.getHitbox();
		int dx = destino.x - anterior.x;
		int dy = destino.y - anterior.y;
		estrutura.moverPara(destino);
		colocarConstrucaoNaFrente(estrutura);
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao lampiao && lampiao.estaPresoEm(estrutura)) {
				lampiao.setX(lampiao.getX() + dx);
				lampiao.setY(lampiao.getY() + dy);
			}
		}
	}

	public void renderizarAcessoriosDaConstrucao(Graphics g, MoverConstrucao estrutura) {
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao lampiao && lampiao.estaPresoEm(estrutura)) lampiao.render(g);
		}
	}

	private List<Rectangle> apoiosEdicao(objetos.Objeto selecionada) {

		return getSuperficiesConstrucao(selecionada);
	}

	public String impedimentoEdicaoConstrucao(MoverConstrucao selecionada, Player jogador) {
		return impedimentoEdicaoConstrucao(selecionada, jogador, false);
	}

	public String impedimentoAoMoverConstrucao(MoverConstrucao selecionada, Player jogador) {
		return impedimentoEdicaoConstrucao(selecionada, jogador, true);
	}

	private String impedimentoEdicaoConstrucao(MoverConstrucao selecionada, Player jogador,
			boolean permitirContatoJogador) {

		if (!construcoesEdicao().contains(selecionada)) {
			return "Esse objeto não está mais no cenário.";
		}

		String aviso = selecionada.impedimentoMovimento();
        if (selecionada instanceof construcao.PortaInterior) return aviso;

		if (!aviso.isEmpty()) {
			return aviso;
		}

		Rectangle base = selecionada instanceof CoberturaMaquinas cobertura
				? cobertura.areaTelhado() : selecionada.getHitbox();

		List<Rectangle> superficies = new ArrayList<>();
		superficies.add(base);

		if (selecionada instanceof Longarina longarina) {
			for (Rectangle apoio : longarina.getApoiosJogador()) {
				superficies.add(apoio);
			}
		}

		List<Entity> ocupantes = ocupantesEdicao();
		ocupantes.add(jogador);

		for (Entity outro : ocupantes) {
			if (outro == selecionada || (outro instanceof objetos.Lampiao lampiao && lampiao.estaPresoEm(selecionada))) {
				continue;
			}

			if (outro instanceof objetos.Objeto objeto && objeto.estaDestruido()) {
				continue;
			}

			Rectangle area = outro.getHitbox();

			if (outro == jogador && !permitirContatoJogador && area.intersects(base)) {
				return "Afaste o jogador do objeto antes de mover.";
			}

			for (Rectangle superficie : superficies) {
				boolean sobrepoeHorizontal = area.x < superficie.getMaxX() && area.getMaxX() > superficie.x;

				boolean apoiado = Math.abs(area.getMaxY() - superficie.y) <= 2;

				if (sobrepoeHorizontal && apoiado) {
					return "Retire o que está apoiado nesse objeto.";
				}
			}
		}

		Rectangle faixaSuperior = new Rectangle(base.x, base.y - 32, base.width, 32);

		if (temConstrucaoApoiadaSobre(selecionada)) {
			return "Retire a construção apoiada nesse objeto.";
		}

		if (temItemNaArea(faixaSuperior)) {
			return "Retire os itens soltos sobre o objeto.";
		}

		return "";
	}

	private record ApoioConstrucao(Object dono, Rectangle area) {
	}

	private List<ApoioConstrucao> listarApoiosConstrucao(objetos.Objeto ignorado) {

		List<ApoioConstrucao> apoios = new ArrayList<>();

		// Pisos e plataformas.
		for (plataformas.Plataforma plataforma : getPlataformasConstrucao()) {

			Object dono = plataforma;
            for (var bloco : plataformasTiles) {
                if (bloco.estaPronta() && plataforma == bloco.getColisao()) { dono = bloco; break; }
            }
            if (dono == ignorado) continue;
            apoios.add(new ApoioConstrucao(dono,
                    new Rectangle(plataforma.getX(), plataforma.getY(), plataforma.getWidth(), 1)));
		}

		// Topo dos baús concluídos.
		for (construcao.Bau bau : baus) {
			if (bau == ignorado || !bau.estaPronta() || bau.estaDestruido()) {
				continue;
			}

			Rectangle corpo = bau.getHitbox();

			apoios.add(new ApoioConstrucao(bau, new Rectangle(corpo.x, corpo.y, corpo.width, 1)));
		}

		// Mesa da serra: mesma altura usada pelo jogador.
		for (construcao.SerraCircular serra : serras) {
			if (serra == ignorado || !serra.estaPronta() || serra.estaDestruido()) {
				continue;
			}

			int alturaMesa = serra.getY() + (int) (8 * Game.WORLD_SCALE);

			apoios.add(new ApoioConstrucao(serra,
					new Rectangle(serra.getX(), alturaMesa, construcao.SerraCircular.LARGURA, 1)));
		}

		// Superfícies que podem sustentar construções.
		for (Longarina longarina : longarinas) {
			if (longarina == ignorado || longarina.estaDestruido() || longarina.estaQuebrando()) {
				continue;
			}

			Rectangle corpo = longarina.getHitbox();

			// Topo contínuo: permite empilhar construções.
			// Vale para a longarina pronta e para o projeto.
			apoios.add(new ApoioConstrucao(longarina, new Rectangle(corpo.x, corpo.y, corpo.width, 1)));

			// Preserva os apoios internos da longarina pronta.
			if (longarina.estaPronta()) {
				for (Rectangle apoio : longarina.getApoiosJogador()) {
					apoios.add(new ApoioConstrucao(longarina, new Rectangle(apoio)));
				}
			}
		}

		// Topo das escadas concluídas.
		for (construcao.Escada escada : escadas) {
			if (escada == ignorado || escada.estaDestruido() || escada.estaQuebrando()) {
				continue;
			}

			apoios.add(new ApoioConstrucao(escada, new Rectangle(escada.getApoio())));
		}

		return apoios;
	}

	public List<Rectangle> getSuperficiesConstrucao(objetos.Objeto ignorado) {

		List<Rectangle> superficies = new ArrayList<>();

		for (ApoioConstrucao apoio : listarApoiosConstrucao(ignorado)) {

			superficies.add(new Rectangle(apoio.area()));
		}

		return superficies;
	}

	private List<MoverConstrucao> construcoesDesmontagem() {
		List<MoverConstrucao> lista = new ArrayList<>();

		for (MoverConstrucao objeto : construcoesEdicao()) {
			if (objeto instanceof construcao.Bau || objeto instanceof construcao.Longarina
					|| objeto instanceof construcao.SerraCircular || objeto instanceof construcao.ProjetoCarroca
					|| objeto instanceof construcao.CasaDeMadeiraRustica || objeto instanceof construcao.Escada
					|| objeto instanceof construcao.MesaEstudos || objeto instanceof construcao.MesaMarceneiro
					|| objeto instanceof veiculos.Carroca || objeto instanceof construcao.MesaFerreiro
					|| objeto instanceof construcao.Fornalha || objeto instanceof plataformaTiles.PlataformaTiles
                    || objeto instanceof construcao.PortaInterior || objeto instanceof construcao.Triturador
                    || objeto instanceof objetos.Amolador) {

				lista.add(objeto);
			}
		}

		return lista;
	}

	public MoverConstrucao encontrarObjetoDesmontagem(Rectangle seletor) {

		MoverConstrucao escolhido = null;
		double menorDistancia = Double.MAX_VALUE;

		for (MoverConstrucao objeto : construcoesDesmontagem()) {
			Rectangle area = objeto.getHitbox();

			if (!seletor.intersects(area)) {
				continue;
			}

			double distancia = java.awt.geom.Point2D.distanceSq(seletor.getCenterX(), seletor.getCenterY(),
					area.getCenterX(), area.getCenterY());

			if (distancia < menorDistancia) {
				escolhido = objeto;
				menorDistancia = distancia;
			}
		}

		return escolhido;
	}

	public boolean temConteudoParaDesmontagem() {
		return ocupantesEdicao().stream().anyMatch(objeto -> !(objeto instanceof construcao.PortaInterior porta && porta.ehSaida()))
                || coletorItens.temItensSoltos();
	}

	public String impedimentoDesmontagem(MoverConstrucao objeto, Player jogador) {
		if (objeto instanceof construcao.Triturador triturador && triturador.temProdutoTriturando())
			return "Espere o triturador terminar.";
		if (objeto instanceof ForjaRustica forja && forja.lingoteNaForja())
			return "Recolha ou termine o lingote antes de desmontar a forja.";
		if (objeto instanceof ForjaRustica forja && forja.temPecasForjadas())
			return "Termine as ferramentas pendentes antes de desmontar a forja.";
        if (objeto instanceof construcao.PortaInterior porta) {
            if (porta.ehSaida()) return "A saída pode ser movida, mas não removida.";
            if (porta.getInteriorExistente() != null && porta.getInteriorExistente().temConteudoParaDesmontagem())
                return "Retire os objetos do cômodo antes de desmontar a porta.";
        }

		String impedimento = impedimentoEdicaoConstrucao(objeto, jogador, true);

		if (objeto instanceof construcao.Fornalha fornalha && fornalha.temEstoque()) {
			return "Recolha os materiais e produtos da fornalha.";
		}

		if (!impedimento.isEmpty()) {
			return impedimento;
		}

		if (objeto instanceof construcao.Longarina longarina && longarina.getQuantidadeCargas() > 0) {

			return "Retire os troncos da longarina.";
		}

		if (objeto instanceof veiculos.Carroca c && c.alugada()) return "Devolva a carroça ao ferro-velho.";
        if (objeto instanceof veiculos.Carroca carroca && carroca.temCargaParaDesmontagem()) {

			return "Retire a carga da carroça.";
		}

		if (objeto instanceof construcao.CasaDeMadeiraRustica casa
				&& casa.getInterior(jogador, hotbar, this).temConteudoParaDesmontagem()) {

			return "Retire os objetos e itens de dentro da casa.";
		}

		return "";
	}

	private String concluirDesmontagem(MoverConstrucao objeto, Player jogador) {

		String impedimento = impedimentoDesmontagem(objeto, jogador);

		if (!impedimento.isEmpty()) {
			return impedimento;
		}

		List<inventario.ItemStack> devolucao = new ArrayList<>(materiaisDoProjeto(objeto));

		if (objeto instanceof construcao.Bau bau) {
			devolucao.addAll(bau.getInventarioBau().copiarConteudo());
		}
		if (objeto instanceof objetos.Amolador amolador && amolador.getFerramenta() != null) {
			devolucao.add(amolador.getFerramenta());
		}

		// O projeto da carroça é substituído por uma Carroca pronta.
		if (objeto instanceof veiculos.Carroca) {
			devolucao.add(new inventario.ItemStack(items.TipoItem.MADEIRA_FINA,
					construcao.ProjetoCarroca.MADEIRAS_NECESSARIAS));
		}

		int totalUnidades = 0;

		for (inventario.ItemStack pilha : devolucao) {
			totalUnidades += pilha.getQuantidade();
		}

		List<items.ItemColetavel> quedas = new ArrayList<>();

		// Prepara toda a devolução antes de remover o objeto.
		for (inventario.ItemStack pilha : devolucao) {
			if (pilha.getQuantidade() <= 0) {
				continue;
			}

			int grupos = Math.min(12, pilha.getQuantidade());
			int quantidadePorGrupo = pilha.getQuantidade() / grupos;
			int excedentes = pilha.getQuantidade() % grupos;

			for (int i = 0; i < grupos; i++) {
				int quantidade = quantidadePorGrupo + (i < excedentes ? 1 : 0);

				items.ItemColetavel queda = coletorItens.prepararQueda(pilha.copiar(quantidade), objeto.getHitbox(),
						getPlataformasConstrucao(), getLarguraCenario(), totalUnidades);

				if (queda == null) {
					return "Não há chão válido para devolver os materiais.";
				}

				quedas.add(queda);
			}
		}

		boolean removido = portasInteriores.remove(objeto) || plataformasTiles.remove(objeto) || baus.remove(objeto) || longarinas.remove(objeto) || serras.remove(objeto)
				|| projetosCarroca.remove(objeto) || casas.remove(objeto) || escadas.remove(objeto)
				|| mesasEstudos.remove(objeto) || bancadasMarceneiro.remove(objeto)
				|| getObjetosConstrucao().remove(objeto) || getEntidadesConstrucao().remove(objeto)
				|| mesasFerreiro.remove(objeto) || fornalhas.remove(objeto) || trituradores.remove(objeto);

		if (!removido) {
			return "Esse objeto não está mais no cenário.";
		}

		for (items.ItemColetavel queda : quedas) {
			coletorItens.adicionar(queda);
		}

		if (objeto instanceof construcao.Bau bau) {
			bau.getInventarioBau().limparConteudo();
		}

		audios.Audio.tocarMadeiraQuebrando();

		return "";
	}

	public String desmontarBauEdicao(construcao.Bau bau, Player jogador) {

		if (!bau.terminouDesmontagem()) {
			return "Faltam marteladas para desmontar.";
		}

		String impedimento = impedimentoEdicaoConstrucao(bau, jogador);

		if (!impedimento.isEmpty()) {
			return impedimento;
		}

		java.util.List<inventario.ItemStack> conteudo = bau.getInventarioBau().copiarConteudo();

		if (bau.getMateriaisInvestidos() > 0) {
			conteudo.add(new inventario.ItemStack(bau.getMaterial(), bau.getMateriaisInvestidos()));
		}

		int totalUnidades = 0;

		for (inventario.ItemStack pilha : conteudo) {
			totalUnidades += pilha.getQuantidade();
		}

		java.util.List<items.ItemColetavel> quedas = new java.util.ArrayList<>();

		for (inventario.ItemStack pilha : conteudo) {
			int grupos = Math.min(12, pilha.getQuantidade());

			int quantidadePorGrupo = pilha.getQuantidade() / grupos;

			int excedentes = pilha.getQuantidade() % grupos;

			for (int i = 0; i < grupos; i++) {
				int quantidade = quantidadePorGrupo + (i < excedentes ? 1 : 0);

				inventario.ItemStack parte = pilha.copiar(quantidade);

				items.ItemColetavel queda = coletorItens.prepararQueda(parte, bau.getHitbox(),
						getPlataformasConstrucao(), getLarguraCenario(), totalUnidades);

				if (queda == null) {
					return "Não há chão válido para devolver os itens.";
				}

				quedas.add(queda);
			}
		}

		// Aplica a remoção somente após preparar toda a devolução.
		if (!baus.remove(bau)) {
			return "O baú já foi removido.";
		}

		for (items.ItemColetavel queda : quedas) {
			coletorItens.adicionar(queda);
		}

		// LIMPA SOMENTE APÓS COLOCAR TODOS OS QUEDAS NO CENÁRIO
		bau.getInventarioBau().limparConteudo();

		audios.Audio.tocarMadeiraQuebrando();

		return "";
	}

	public boolean temApoioSolido(Rectangle area, objetos.Objeto ignorado) {

		List<Rectangle> superficies = getSuperficiesConstrucao(ignorado);

		superficies.sort(java.util.Comparator.comparingInt(superficie -> superficie.x));

		int cobertoAte = area.x;

		for (Rectangle superficie : superficies) {
			if (area.getMaxY() != superficie.y) {
				continue;
			}

			int fim = superficie.x + superficie.width;

			if (fim <= cobertoAte) {
				continue;
			}

			// Ainda existe um espaço sem apoio.
			if (superficie.x > cobertoAte) {
				return false;
			}

			cobertoAte = fim;

			if (cobertoAte >= area.getMaxX()) {
				return true;
			}
		}

		return false;
	}

	public boolean localLivreSobreSuperficie(objetos.Objeto ignorado, Player jogador, Rectangle area,
			boolean permitirSobreporJogador) {
		return localLivreSobreSuperficie(ignorado, jogador, area, permitirSobreporJogador, true);
	}

	private boolean localLivreSobreSuperficie(objetos.Objeto ignorado, Player jogador, Rectangle area,
			boolean permitirSobreporJogador, boolean exigirApoio) {
		if ((ignorado instanceof construcao.MesaEstudos || ignorado instanceof construcao.PortaInterior) && !ambienteFechado()) return false;
		if (ambienteFechado() && ignorado instanceof construcao.Galpao) return false;
		if (ambienteFechado() && !(this instanceof GalpaoInterior) && (ignorado instanceof construcao.Fornalha || ignorado instanceof construcao.SerraCircular)) return false;

		if (!permiteConstrucao() || area.width <= 0 || area.height <= 0 || area.x < 0
				|| area.y < getLimiteSuperiorConstrucao() || area.getMaxX() > getLarguraCenario()
				|| area.getMaxY() > getLimiteInferiorConstrucao()) {

			return false;
		}

		if (ignorado instanceof CoberturaMaquinas cobertura) area = cobertura.areaTelhado(area.x, area.y);
		if (ignorado instanceof ForjaRustica && ((ambienteFechado() && !(this instanceof GalpaoInterior)) || !temApoioSolido(area, ignorado))) return false;
		if (ignorado instanceof BombaDagua bomba) {
			if (!bombaApoiadaNaTerra(area)) return false;
			area = bomba.areaDoCorpo(area.x, area.y);
		}

		if (area.getMaxY() > Collision.limiteDoSolo(null, area, getPlataformasConstrucao())) return false;

		if (!permitirSobreporJogador && area.intersects(jogador.getHitbox())) {

			return false;
		}

		if (exigirApoio && !(ignorado instanceof plataformaTiles.PlataformaTiles)
                && (!(ignorado instanceof construcao.PortaInterior) || ignorado instanceof construcao.Alcapao)
                && !temApoioSolido(area, ignorado)) {
			return false;
		}

		// Conserva a trava que impede atravessar o piso.
		for (plataformas.Plataforma plataforma : getPlataformasConstrucao()) {

			Rectangle piso = new Rectangle(plataforma.getX(), plataforma.getY(), plataforma.getWidth(),
					plataforma.getHeight());

			if (ignorado instanceof plataformaTiles.PlataformaTiles bloco && plataforma == bloco.getColisao()) continue;
			if (ignorado instanceof MoverConstrucao && !(ignorado instanceof plataformaTiles.PlataformaTiles)
					&& plataforma instanceof plataformas.PlataformaAndar
					&& plataformasTiles.stream().anyMatch(bloco -> bloco.getColisao() == plataforma)) continue;
            if (area.intersects(piso) && !(ignorado instanceof construcao.Escada
                    && plataforma instanceof plataformas.PlataformaAndar andar && !andar.estaNoSubsolo())) {
				return false;
			}
		}

		// O projeto da carroça pode ficar na frente de objetos e construções.
		if (ignorado instanceof construcao.ProjetoCarroca) return true;

		if (ignorado instanceof construcao.Fornalha) return true;

        if (ignorado instanceof construcao.Escada) {
            // Escadas pertencem à camada da frente; somente outra escada ocupa essa camada.
            for (var outra : escadas)
                if (outra != ignorado && !outra.estaDestruido() && area.intersects(outra.getHitbox()))
                    return false;
            return true;
        }

		List<ApoioConstrucao> apoios = listarApoiosConstrucao(ignorado);

		for (Entity outro : ocupantesEdicao()) {
			if (outro == ignorado) {
				continue;
			}
			if (ignorado instanceof MoverConstrucao estrutura && outro instanceof objetos.Lampiao lampiao
					&& lampiao.estaPresoEm(estrutura)) continue;
			if (ignorado instanceof MoverConstrucao && outro instanceof MoverConstrucao
					&& !(ignorado instanceof construcao.PortaInterior && outro instanceof construcao.PortaInterior)) continue;
			if (arvoreDeFundo(outro) != arvoreDeFundo(ignorado)) continue;
			if (outro instanceof construcao.CasaDeMadeiraRustica
					&& !(ignorado instanceof construcao.CasaDeMadeiraRustica)) continue;
			if (ignorado instanceof construcao.CasaDeMadeiraRustica
					&& !(outro instanceof construcao.CasaDeMadeiraRustica)) continue;

			if (outro instanceof objetos.Objeto objeto) {
				if (objeto.estaDestruido() || jogador.transportaObjeto(objeto)) {
					continue;
				}
			}

			Rectangle areaOcupada = outro instanceof CoberturaMaquinas abrigo ? abrigo.areaTelhado() : outro.getHitbox();
			if (outro instanceof BombaDagua bomba) areaOcupada = bomba.areaDoCorpo(bomba.getX(), bomba.getY());
			if (!area.intersects(areaOcupada)) {
				continue;
			}

			boolean serveDeApoio = false;

			for (ApoioConstrucao apoio : apoios) {
				if (apoio.dono() == outro && encostaNoApoio(area, apoio)) {

					serveDeApoio = true;
					break;
				}
			}

			if (!serveDeApoio) {
				return false;
			}
		}

		return ignorado instanceof construcao.CasaDeMadeiraRustica || arvoreDeFundo(ignorado) || !temItemNaArea(area);
	}

	protected static boolean arvoreDeFundo(Entity objeto) {
		return objeto instanceof objetos.Bambu || objeto instanceof objetos.arvores.ArvoreQuadrada arvore
				&& arvore.getEstado() == objetos.arvores.ArvoreQuadrada.Estado.EM_PE;
	}

	private boolean encostaNoApoio(Rectangle area, ApoioConstrucao apoio) {

		Rectangle superficie = apoio.area();

		return area.getMaxY() == superficie.y && area.x < superficie.getMaxX() && area.getMaxX() > superficie.x;
	}

	// SALVA TODOS OS BAÚS DESTE CENÁRIO.
	public void salvarBaus(save.DadosSave dados, String chave) {
		dados.inteiro(chave + ".quantidade", baus.size());

		for (int i = 0; i < baus.size(); i++) {
			baus.get(i).salvarDados(dados, chave + "." + i);
		}
	}

	// PREPARA UMA NOVA LISTA SEM MODIFICAR O CENÁRIO ATUAL.
	public static java.util.List<construcao.Bau> lerBaus(save.DadosSave dados, String chave) {

		int quantidade = dados.inteiro(chave + ".quantidade");

		// LIMITE DE PROTEÇÃO; AJUSTE CONFORME AS REGRAS DO JOGO.
		if (quantidade < 0 || quantidade > 10000) {
			throw new IllegalArgumentException("Quantidade de baús inválida.");
		}

		java.util.List<construcao.Bau> carregados = new java.util.ArrayList<>();

		for (int i = 0; i < quantidade; i++) {
			carregados.add(construcao.Bau.carregarDados(dados, chave + "." + i));
		}

		return carregados;
	}

	// SUBSTITUI OS BAÚS INICIAIS PARA NÃO DUPLICÁ-LOS AO CARREGAR.
	public void restaurarBaus(java.util.List<construcao.Bau> carregados) {
		baus.clear();
		baus.addAll(carregados);
	}

	public double getZoom() {
		return engine.EscalaPixel.zoomCompativel(ZOOM_CENARIO, main.Game.WORLD_SCALE,
				main.Game.getEscalaApresentacao());
	}

	public double getCameraRenderX() {
		return cameraRenderX;
	}

	public double getCameraRenderY() {
		return cameraRenderY;
	}

	public int getCameraY() {
		return cameraY;
	}

	public int getLimiteSuperiorVisivel() {
		return Math.min(-16, (int) Math.floor(main.Game.CANVASHEIGHT - main.Game.CANVASHEIGHT / getZoom()));
	}

	protected int getLimiteInferiorVisivel() { return Game.CANVASHEIGHT; }

	protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
		return getLimiteSuperiorVisivel();
	}

	public int getLimiteSuperiorConstrucao() { return getLimiteSuperiorVisivel(); }
	public int getLimiteInferiorConstrucao() { return Game.CANVASHEIGHT; }

	protected void definirCameraRender(double x, double y) {
		cameraRenderX = x; cameraRenderY = y;
		cameraX = (int)Math.floor(x); cameraY = (int)Math.floor(y);
	}

	public boolean colideComCasa(java.awt.Rectangle area) {
		for (construcao.CasaDeMadeiraRustica casa : casas) {
			if (area.intersects(casa.getHitbox())) {
				return true;
			}
		}

		return false;
	}

	private boolean podeColocarEscadaPronta(construcao.Escada escada, Player jogador, Rectangle destino) {
		if (escada == null || !escada.estaPronta()) {
			return false;
		}

        return localLivreSobreSuperficie(escada, jogador, destino, true);

	}

	public boolean temConstrucaoApoiadaSobre(objetos.Objeto base) {

		List<ApoioConstrucao> apoios = listarApoiosConstrucao(null);

		for (Entity entidade : ocupantesEdicao()) {
			if (entidade == base) {
				continue;
			}

			boolean construcao = entidade instanceof MoverConstrucao || entidade instanceof construcao.Escada;

			if (!construcao) {
				continue;
			}

			objetos.Objeto objeto = (objetos.Objeto) entidade;

			if (objeto.estaDestruido()) {
				continue;
			}

			Rectangle area = objeto.getHitbox();

			for (ApoioConstrucao apoio : apoios) {
				if (apoio.dono() == base && encostaNoApoio(area, apoio)) {

					return true;
				}
			}
		}

		return false;
	}

	// J NA PORTA DA CASA PRONTA.
	public boolean temPortaEmContato(Player jogador) {
        for (var porta : portasInteriores)
            if (porta.estaPronta() && !porta.estaMarcadoParaDesmontar() && portaEmContato(porta, jogador)) return true;
		for (construcao.CasaDeMadeiraRustica casa : casas)
			if (casa.estaPronta() && jogador.getHitbox().intersects(casa.getPorta())) return true;
		return false;
	}

	protected boolean portaEmContato(construcao.PortaInterior porta, Player jogador) {
		if (porta instanceof construcao.Alcapao) {
			Rectangle abertura = porta.getHitbox();
			Rectangle corpo = jogador.getHitbox();
			return corpo.getMaxX() > abertura.x && corpo.x < abertura.getMaxX()
					&& Math.abs(corpo.getMaxY() - abertura.getMaxY()) <= 4;
		}
		return jogador.getHitbox().intersects(porta.getHitbox());
	}

    public boolean temObjetoSoltoParaPegar(Player jogador) {
        return temCargaSoltaParaPegar(jogador) || temInteracaoEscada(jogador);
    }

    public boolean temCargaSoltaParaPegar(Player jogador) {
		if (encontrarCargaOmbroAoAlcance(jogador) != null) return true;
		if (jogador.segurando || jogador.temTransporteTroncos() || jogador.estaCarregandoEscada()
				|| jogador.estaPuxandoCarroca() || jogador.pegando || jogador.colocando
				|| jogador.pegandoItem || jogador.estaUsandoFerramenta()) return false;
		if (encontrarLampiaoNoChao(jogador) != null) return true;
		if (encontrarTrituradorAoAlcance(jogador) != null) return true;
		for (objetos.Objeto objeto : getObjetosConstrucao()) {
			if (objeto.estaDestruido() || objeto.estaQuebrando()) continue;
			if ((objeto instanceof objetos.Pedra || objeto instanceof objetos.Caixa || objeto instanceof objetos.Balde)
					&& jogador.podePegarObjeto(objeto)) return true;
		}
		return false;
	}

	public objetos.Lampiao encontrarLampiaoNoChao(Player jogador) {
		if (jogador.estaEmPosturaBaixa() || jogador.segurando || jogador.temTransporteTroncos()
				|| jogador.estaPuxandoCarroca() || jogador.estaUsandoFerramenta()
				|| jogador.pegandoItem || jogador.pegando || jogador.colocando) return null;
		Rectangle alcance = jogador.getHitbox();
		alcance.grow(12, 4);
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao lampiao && lampiao.estaNoChao()
					&& alcance.intersects(lampiao.getHitbox())) return lampiao;
		}
		return null;
	}

	public boolean falarComLenhador(Player jogador) { return false; }

	public boolean interagirPorta(Player jogador) {
		if (jogador.estaPuxandoCarroca()) {
			for (var casa : casas)
				if (casa instanceof construcao.Galpao && casa.estaPronta() && jogador.getHitbox().intersects(casa.getPorta()))
					return Game.sceneManager.entrarCasa(casa);
			return false;
		}
		if (temInteracaoCarrocaPrioritaria(jogador)) return false;
		if (jogador.estaUsandoFerramenta() || jogador.pegando || jogador.colocando || jogador.pegandoItem
				|| jogador.estaPuxandoCarroca()) {
			return false;
		}

		for (var porta : portasInteriores)
            if (!porta.ehSaida() && porta.estaPronta() && !porta.estaMarcadoParaDesmontar()
                    && portaEmContato(porta, jogador)) return Game.sceneManager.entrarPortaInterior(porta);

        for (construcao.CasaDeMadeiraRustica casa : casas) {
			if (casa.estaPronta() && jogador.getHitbox().intersects(casa.getPorta())) {

				return main.Game.sceneManager.entrarCasa(casa);
			}
		}

		return false;
	}

	public void transferirCargaCarregada(Player jogador, Scene destino) {
		if (destino == this) return;
		for (objetos.Objeto carga : jogador.getObjetosTransportados()) {
			getObjetosConstrucao().remove(carga);
			escadas.remove(carga);
			// Durante a viagem, a carga pertence ao jogador e não ocupa o mapa.
			if (destino instanceof WorldMap) continue;
			if (carga instanceof construcao.Escada escada) {
				if (!destino.escadas.contains(escada)) destino.escadas.add(escada);
			} else if (!destino.getObjetosConstrucao().contains(carga)) {
				destino.getObjetosConstrucao().add(carga);
			}
		}
		encerrarCicloTroncos();
		destino.encerrarCicloTroncos();
	}

	// CONSULTA OS ITENS DO CHÃO QUE O JOGADOR PODE ALCANÇAR.
	public boolean temItemColetavel(Player jogador) {
		return coletorItens.temItemColetavel(jogador);
	}

	// Consulta compartilhada entre o teclado e o tick: a carga do chão vem primeiro.
	public objetos.Objeto encontrarCargaOmbroAoAlcance(Player jogador) {
		if (jogador.pegando || jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()
				|| jogador.estaPuxandoCarroca() || jogador.estaCarregandoEscada()
				|| (jogador.segurando && !jogador.temTransporteTroncos())) return null;
		objetos.Objeto proximo = null;
		double menorDistancia = Double.MAX_VALUE;
		for (objetos.Objeto carga : getObjetosConstrucao()) {
			if (!jogador.cabeCargaOmbro(carga) || jogador.transportaObjeto(carga)) continue;
			if (!jogador.podePegarObjeto(carga)) continue;
			double distancia = Math.abs(carga.getHitbox().getCenterX() - jogador.getHitbox().getCenterX());
			if (distancia < menorDistancia) { proximo = carga; menorDistancia = distancia; }
		}
		return proximo;
	}

	public boolean permiteConstrucao() {
		return false;
	}

	public boolean ambienteFechado() { return false; }

	public boolean sobrePisoDeMadeira(Player jogador) {
        var pes=jogador.getHitbox();
        for(var bloco:plataformasTiles) {
            if(!(bloco instanceof plataformaTiles.BlocoMadeira) || !bloco.estaPronta()) continue;
            var piso=bloco.getColisao();
            if(Math.abs(pes.getMaxY()-piso.getY())<=2 && pes.getMaxX()>piso.getX()
                    && pes.x<piso.getX()+piso.getWidth())return true;
        }
        return usaSomDePassoNaMadeira();
    }
	public boolean usaSomDePassoNaMadeira() { return false; }
	public boolean jogadorEstaNaAgua() { return false; }

	public boolean objetoNaAgua(Rectangle corpo) { return false; }

	protected static boolean tocaColunaDeAgua(Rectangle corpo, int superficie, int fundo) {
		return fundo > superficie && corpo.getMaxY() > superficie && corpo.y < fundo;
	}

	public void renderizarProfundidade(Graphics g) {}

	public boolean comandoJangada(boolean sair) { return false; }

	protected boolean recebeLuzDaLua() { return !ambienteFechado(); }
    private int direcaoSaltoParede;
    private int impulsoSaltoParede;

    protected boolean temLimitesLateraisParaWallJump() { return false; }

    protected Rectangle corpoParaLimitesLaterais(Player jogador) {
        return jogador.getCorpoParaParede();
    }

    private boolean podeMoverNaParede(Player jogador) {
        return !jogador.estaNoChao() && !jogador.estaNaEscada() && !jogadorEstaNaAgua()
                && !jogador.down && !jogador.estaEmPosturaBaixa() && !jogador.temCargaQueImpedeNado()
                && !jogador.estaCarregandoEscada() && !jogador.estaPuxandoCarroca()
                && !jogador.estaUsandoFerramenta() && !jogador.pegando && !jogador.colocando && !jogador.pegandoItem;
    }

    protected final void prepararSaltoParede(Player jogador) {
        if (jogador.estaNoChao() || jogador.estaNaEscada() || jogadorEstaNaAgua()) impulsoSaltoParede = 0;
        if (impulsoSaltoParede != 0 || !podeMoverNaParede(jogador)) return;
        var pisos = getPlataformasConstrucao();
        int lado = jogador.right != jogador.left ? (jogador.right ? 1 : -1)
                : (jogador.direcaoAtual == jogador.direita ? 1 : -1);
        int parede = faceEmContato(jogador, lado, pisos) != null ? lado
                : faceEmContato(jogador, -lado, pisos) != null ? -lado : 0;
        if (parede == 0 || !jogador.consumirPedidoPulo()) return;
        direcaoSaltoParede = -parede;
        impulsoSaltoParede = 7;
        jogador.saltarDaParede(direcaoSaltoParede);
    }

    protected final void aplicarImpulsoParede(Player jogador) {
        if (impulsoSaltoParede <= 0) return;
        jogador.setX(jogador.getX() + direcaoSaltoParede * 4);
        impulsoSaltoParede--;
    }


    private Integer faceEmContato(Player jogador, int lado, List<plataformas.Plataforma> pisos) {
        if (temLimitesLateraisParaWallJump()) {
            Rectangle corpo = corpoParaLimitesLaterais(jogador);
            int face = lado > 0 ? getParedeDireitaVeiculos() : getParedeEsquerdaVeiculos();
            double distancia = lado > 0 ? face - corpo.getMaxX() : corpo.x - face;
            if (distancia <= 2) return face;
        }
        Rectangle corpo = this instanceof Subsolo ? jogador.getCorpoParaParede() : jogador.getHitbox();
        Integer parede = null;
        double menorDistancia = Double.POSITIVE_INFINITY;
        for (var piso : pisos) {
            if (!(piso instanceof plataformas.PlataformaAndar) || plataformaEhTelhado(piso)) continue;
            int face = lado > 0 ? piso.getX() : piso.getX() + piso.getWidth();
            double distancia = lado > 0 ? face - corpo.getMaxX() : corpo.x - face;
            double contatoVertical = Math.min(corpo.getMaxY(), piso.getY() + piso.getHeight())
                    - Math.max(corpo.y, piso.getY());
            if (distancia >= -4 && distancia <= 2 && contatoVertical >= 4
                    && Math.abs(distancia) < menorDistancia) {
                parede = face;
                menorDistancia = Math.abs(distancia);
            }
        }
        return parede;
    }

	public int getParedeEsquerdaVeiculos() { return 0; }
	public int getParedeDireitaVeiculos() { return getLarguraCenario(); }

	public int limitarXConstrucao(int x, int largura) {
		return Math.max(getParedeEsquerdaVeiculos(), Math.min(x, getParedeDireitaVeiculos() - largura));
	}

	public boolean sairDaEscadaParaPiso(Player jogador) { return false; }

	public boolean permiteReceitaConstrucao(int receita) {
		if (receita == plataformaTiles.ProjetoJangada.RECEITA_CONSTRUTOR) return false;
		if (bloqueadaEmInterior(receita)) return false;
		return permiteConstrucao() && ((receita != construcao.MesaEstudos.RECEITA_CONSTRUTOR
                && receita != construcao.PortaInterior.RECEITA_CONSTRUTOR
                && receita != construcao.Alcapao.RECEITA_CONSTRUTOR) || ambienteFechado());
	}
	public boolean bloqueadaEmInterior(int receita) {
		return ambienteFechado() && receitaExigeAreaAberta(receita)
				&& (!(this instanceof GalpaoInterior) || receita == BombaDagua.RECEITA_CONSTRUTOR
						|| receita == construcao.Galpao.RECEITA_CONSTRUTOR);
	}
	public static boolean receitaExigeAreaAberta(int receita) {
		if (receita == construcao.Galpao.RECEITA_CONSTRUTOR) return true;
		return receita == construcao.Fornalha.RECEITA_CONSTRUTOR || receita == construcao.SerraCircular.RECEITA_CONSTRUTOR
				|| receita == BombaDagua.RECEITA_CONSTRUTOR || receita == ForjaRustica.RECEITA_CONSTRUTOR;
	}
	protected boolean processarImpactoEspecial(inventario.ItemStack ferramenta, Player jogador) { return false; }
	public boolean apoiarTochaNoChao(objetos.Tocha tocha) {
		Rectangle corpo=tocha.getHitbox();
		int piso=Integer.MAX_VALUE;
		for(var plataforma:getPlataformasConstrucao()) {
			if(corpo.x<plataforma.getX()+plataforma.getWidth() && corpo.getMaxX()>plataforma.getX()
					&& plataforma.alturaEm((int)corpo.getCenterX())>=corpo.getMaxY()-1)
				piso=Math.min(piso,plataforma.alturaEm((int)corpo.getCenterX()));
		}
		piso = Math.min(piso, Collision.limiteDoSolo(null, corpo, getPlataformasConstrucao()));
		if(piso==Integer.MAX_VALUE)return false;
		tocha.setY(tocha.getY()+piso-(int)corpo.getMaxY());
		return true;
	}
	public boolean colocarTocha(Player jogador) {
		int tamanho=(int)(16*Game.WORLD_SCALE);
		int x=jogador.getX()+(jogador.direcaoAtual==jogador.direita?32:-tamanho);
		int y=(int)jogador.getHitbox().getMaxY()-tamanho;
		if (!permiteConstrucao() || x<getParedeEsquerdaVeiculos() || x+tamanho>getParedeDireitaVeiculos()
				|| y<getLimiteSuperiorConstrucao() || y+tamanho>getLimiteInferiorConstrucao()) return false;
		var tocha=new objetos.Tocha(x,y);
		if(!apoiarTochaNoChao(tocha))return false;
		Rectangle area=tocha.getHitbox();
		for(var objeto:getObjetosConstrucao()) if(objeto instanceof objetos.Tocha && area.intersects(objeto.getHitbox())) return false;
		var tochaNaMao = jogador.getTochaNaMao();
		if ((tochaNaMao != null && tochaNaMao.tochaApagada()) || estaNaChuva(tocha.getAreaChama())) tocha.apagar();
		getObjetosConstrucao().add(tocha);
		audios.Audio.tocarColocarObjeto();
		return true;
	}

	public void solicitarColocacaoLampiao(int slot) {
		slotLampiao.set(slot);
	}

	protected void colocarLampiaoSolicitado(Player jogador) {
		int slot = slotLampiao.getAndSet(-1);
		if (slot < 0 || slot >= Hotbar.TOTAL_SLOTS || hotbar.getIndice() != slot) return;
		var pilha = hotbar.getItem(slot);
		if (pilha == null || pilha.getTipo() != items.TipoItem.LAMPIAO || !permiteConstrucao()
				|| jogador.segurando || jogador.temTransporteTroncos()) return;

		int tamanho = objetos.Lampiao.TAMANHO;
		int x = jogador.getX() + (jogador.direcaoAtual == jogador.direita ? 32 : -tamanho);
		int y = jogador.getY() + (int) (5 * Game.WORLD_SCALE) - tamanho / 2;
		Rectangle destino = new Rectangle(x, y, tamanho, tamanho);
		MoverConstrucao estrutura = encaixarLampiaoNaEstrutura(destino);
		if (estrutura == null && (!(this instanceof CasaInterior) || this instanceof Subsolo)) {
			mostrarAvisoLampiao("Aproxime o lampião de uma parede ou coluna.");
			return;
		}
		if (destino.x < getParedeEsquerdaVeiculos() || destino.getMaxX() > getParedeDireitaVeiculos()
				|| destino.y < getLimiteSuperiorConstrucao() || destino.getMaxY() > getLimiteInferiorConstrucao()) return;
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao && destino.intersects(objeto.getHitbox())) return;
		}
		var lampiao = new objetos.Lampiao(destino.x, destino.y);
		lampiao.pendurarEm(estrutura);
		getObjetosConstrucao().add(lampiao);
		hotbar.retirarDoSlot(slot, items.TipoItem.LAMPIAO, 1);
		audios.Audio.tocarColocarObjeto();
	}

	private MoverConstrucao encaixarLampiaoNaEstrutura(Rectangle destino) {
		Rectangle alcance = new Rectangle(destino);
		alcance.grow(10, 0);
		for (var bloco : plataformasTiles) {
			if (!(bloco instanceof CoberturaMaquinas cobertura) || !cobertura.estaPronta() || cobertura.estaDestruido()) continue;
			Rectangle coluna = cobertura.colunaParaLampiao(alcance);
			if (coluna != null && destino.getCenterY() >= coluna.y && destino.getCenterY() < coluna.getMaxY()) {
				destino.x = (int) coluna.getCenterX() - destino.width / 2;
				return cobertura;
			}
		}
		for (MoverConstrucao objeto : construcoesEdicao()) {
			if (objeto instanceof CoberturaMaquinas || projetoInacabado(objeto) || objeto.estaQuebrando()) continue;
			if (!alcance.intersects(objeto.getHitbox())) continue;
			if (objeto instanceof construcao.CasaDeMadeiraRustica casa && alcance.intersects(casa.getPorta())) continue;
			return objeto;
		}
		return null;
	}

	protected void recuperarApoiosDosLampioes() {
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Lampiao lampiao && lampiao.precisaRecuperarApoio()) {
				lampiao.pendurarEm(encaixarLampiaoNaEstrutura(lampiao.getHitbox()));
			}
		}
	}

	private void mostrarAvisoLampiao(String aviso) {
		if (Game.inventoryMenuAtivo != null) Game.inventoryMenuAtivo.mostrarMensagemSave(aviso);
	}

	public void atualizarTochaNaMao(Player jogador) {
		var tocha = jogador.getTochaNaMao();
		if (tocha != null && !tocha.tochaApagada() && estaNaChuva(jogador.getAreaChamaNaMao())) {
			tocha.definirTochaApagada(true);
		}
	}

	public java.util.List<objetos.Objeto> getObjetosConstrucao() {
		return java.util.Collections.emptyList();
	}

	public java.util.List<plataformas.Plataforma> getPlataformasConstrucao() {
		return java.util.Collections.emptyList();
	}

	public java.util.List<entidades.Entity> getEntidadesConstrucao() {
		return java.util.Collections.emptyList();
	}

	public void definirCentroCameraConstrucao(Integer centro) {
		centroCameraConstrucao = centro;
	}

	public boolean temItemNaArea(java.awt.Rectangle area) {
		return coletorItens.temItemNaArea(area);
	}

	// VERIFICA O CONTATO COM A CARGA, INDEPENDENTEMENTE DA DIREÇÃO.
	protected boolean emContatoComDeposito(Player jogador, java.awt.Rectangle area) {

		java.awt.Rectangle contato = new java.awt.Rectangle(jogador.getX(), jogador.getY(),
				(int) (16 * main.Game.WORLD_SCALE), (int) (32 * main.Game.WORLD_SCALE));
		contato.grow(1, 1);
		return contato.intersects(area);
	}

	// PRIORIZA OS OBJETOS DO CENÁRIO ANTES DE ABRIR BAÚS OU SERRAS.
	public boolean temInteracaoObjetoPrioritaria(Player jogador) {
		if (jogador.pegando || jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
			return false;
		}

		// PERMITE SOLTAR A CARROÇA OU COLOCAR O OBJETO DO OMBRO.
		if (jogador.estaPuxandoCarroca() || jogador.segurando || jogador.temTransporteTroncos()) {
			return true;
		}

		for (objetos.Objeto obj : getObjetosConstrucao()) {
			if (obj.estaDestruido() || obj.estaQuebrando() || jogador.transportaObjeto(obj)) {
				continue;
			}

			if (obj instanceof veiculos.Carroca carroca) {
				// NO CABO, PRIORIZA PUXAR A CARROÇA PARA LIBERAR O ACESSO.
				if (!carroca.estaSendoPuxada() && jogador.getHitbox().intersects(carroca.getAreaDoCabo())) {
					return true;
				}

				// NA CAÇAMBA, PRIORIZA A TRANSFERÊNCIA DOS TRONCOS.
				if (!carroca.estaSendoPuxada() && emContatoComDeposito(jogador, carroca.getAreaCarga())) {
					return true;
				}
			}

			if (Player.aceitaCargaOmbro(obj) && jogador.podePegarObjeto(obj)) return true;

			// PRIORIZA PEGAR PEDRAS QUE ESTEJAM BLOQUEANDO O ACESSO.
			if ((obj instanceof objetos.Pedra || obj instanceof objetos.Balde || obj instanceof objetos.Caixa)
					&& jogador.podePegarObjeto(obj)) {

				return true;
			}
		}

		return false;
	}

	public Integer encontrarAlturaEntregaBau(items.TipoItem tipo, int destinoX, int larguraItem, int pesJogador) {

		Integer alturaEscolhida = null;
		int menorDistancia = Integer.MAX_VALUE;

		int alcanceVertical = (int) (32 * Game.WORLD_SCALE);

		for (construcao.Bau bau : baus) {
			if (bau.estaPronta() || bau.estaMarcadoParaDesmontar() || bau.getQuantidadeFaltante(tipo) <= 0) {
				continue;
			}

			Rectangle area = bau.getHitbox();

			boolean destinoDentro = destinoX < area.getMaxX() && destinoX + larguraItem > area.x;

			if (!destinoDentro) {
				continue;
			}

			// Termina um pixel dentro do projeto.
			int alturaEntrega = area.y + area.height - 1;

			int distancia = Math.abs(alturaEntrega - pesJogador);

			if (distancia <= alcanceVertical && distancia < menorDistancia) {

				menorDistancia = distancia;
				alturaEscolhida = alturaEntrega;
			}
		}

		return alturaEscolhida;
	}

	// ENCERRA O CICLO QUANDO J FOR USADO FORA DOS DEPÓSITOS.
	protected void encerrarCicloTroncos() {
		depositoTroncosAtual = null;
		guardandoTroncos = false;
	}

	// APOIOS DO BAÚ E DA MESA DA SERRA CONCLUÍDOS.
	protected void apoiarJogadorNosBausESerras(entidades.Player jogador, double pesAntes) {

		for (construcao.Bau bau : baus) {
			if (!bau.estaPronta()) {
				continue;
			}

			java.awt.Rectangle corpo = bau.getHitbox();

			Collision.apoiarPorCima(jogador, new java.awt.Rectangle(corpo.x, corpo.y, corpo.width, 1), pesAntes);
		}

		for (construcao.SerraCircular serra : serras) {
			if (!serra.estaPronta()) {
				continue;
			}

			// A MESA FICA ABAIXO DA PARTE SUPERIOR DO DISCO.
			int alturaMesa = serra.getY() + (int) (8 * main.Game.WORLD_SCALE);

			Collision.apoiarPorCima(jogador,
					new java.awt.Rectangle(serra.getX(), alturaMesa, construcao.SerraCircular.LARGURA, 1), pesAntes);
		}
	}

	// TRANSFERE UM TRONCO POR PRESSÃO DE J.
	protected boolean transferirTronco(Player jogador, objetos.Objeto deposito) {

		if (deposito instanceof Longarina l && l.doLenhador() || jogador.getAlturaCargaOmbro() >= 48 * Game.WORLD_SCALE) {
			guardandoTroncos = true;
		}

		if (jogador.pegando || jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
			return true;
		}

		// NÃO MISTURA TRONCOS COM OUTROS OBJETOS NO OMBRO.
		if (jogador.segurando && !jogador.temTransporteTroncos()) {
			return true;
		}

		// AO CHEGAR A OUTRO DEPÓSITO, GUARDA O QUE JÁ ESTIVER CARREGANDO.
		if (depositoTroncosAtual != deposito) {
			depositoTroncosAtual = deposito;
			guardandoTroncos = jogador.temTransporteTroncos();
		}

		// OMBRO VAZIO COMEÇA UM NOVO CICLO DE RETIRADA.
		if (!jogador.temTransporteTroncos()) {
			guardandoTroncos = false;
		}

		// OMBRO CHEIO INVERTE O SENTIDO PARA GUARDAR.
		if (jogador.getAlturaCargaOmbro() >= 48 * Game.WORLD_SCALE) {
			guardandoTroncos = true;
		}

		// PRESERVA A COLOCAÇÃO NO CHÃO AO COMEÇAR DIANTE DE UMA CARROÇA CHEIA.
		boolean depositoCheio = false;

		if (deposito instanceof veiculos.Carroca carroca) {
			depositoCheio = guardandoTroncos && jogador.getCargaOmbroNoTopo() != null
					&& !carroca.cabeCarga(jogador.getCargaOmbroNoTopo());

		}

		// COM O DEPÓSITO CHEIO, PERMITE COLOCAR UM TRONCO NO CHÃO.
		if (depositoCheio && jogador.temTransporteTroncos()) {
			java.awt.Rectangle destino = jogador.getDestinoTronco();

			// IMPEDE COLOCAR O TRONCO FORA DOS LIMITES DO CENÁRIO.
			if (destino.x < 0 || destino.getMaxX() > getLarguraCenario()) {
				return true;
			}

			// REUTILIZA A ANIMAÇÃO DE COLOCAR UM TRONCO DO OMBRO NO CHÃO.
			jogador.iniciarColocarTronco();

			// ENCERRA O CICLO DE TRANSFERÊNCIA DO DEPÓSITO.
			encerrarCicloTroncos();
			return true;
		}

		int quantidadeDisponivel;

		if (deposito instanceof veiculos.Carroca carroca) {
			quantidadeDisponivel = carroca.getQuantidadeCargas();
		} else if (deposito instanceof construcao.Longarina longarina) {
			quantidadeDisponivel = longarina.getQuantidadeCargas();
		} else {
			return false;
		}

		// SE A CARGA ACABOU ANTES DE TRÊS, COMEÇA A DEVOLVER.
		if (!guardandoTroncos && quantidadeDisponivel == 0 && jogador.temTransporteTroncos()) {
			guardandoTroncos = true;
		}

		boolean guardar = guardandoTroncos;
		objetos.Objeto tronco = moverCargaDoDeposito(jogador, deposito, guardar);
		if (tronco != null) {
			iniciarTransferenciaContinua(deposito, guardar);
			if (guardar && !jogador.temTransporteTroncos()) guardandoTroncos = false;
			if (!guardar && (jogador.getAlturaCargaOmbro() + tronco.getHeight() >= 48 * Game.WORLD_SCALE
					|| quantidadeDisponivel == 1)) {
				guardandoTroncos = true;
			}
		}

		if (!guardar && tronco == null && quantidadeDisponivel > 0 && jogador.temTransporteTroncos()) guardandoTroncos = true;

		// CONSOME J MESMO QUANDO O DEPÓSITO ESTÁ VAZIO.
		return true;
	}

	private objetos.Objeto moverCargaDoDeposito(Player jogador, objetos.Objeto deposito, boolean guardar) {
		if (guardar && jogador.getCargaOmbroNoTopo() == null) return null;
		if (deposito instanceof veiculos.Carroca carroca) {
			objetos.Objeto carga = guardar ? jogador.guardarCargaNaCarroca(carroca) : carroca.entregarCarga(jogador);
			if (carga != null) {
				if (guardar) Game.sceneManager.removerObjetoDosCenarios(carga);
				else getObjetosConstrucao().add(carga);
			}
			return carga;
		}

		Longarina longarina = (Longarina) deposito;
		if (!guardar) {
			objetos.Objeto carga = longarina.entregarCarga(jogador);
			if (carga != null) getObjetosConstrucao().add(carga);
			return carga;
		}

		if(longarina.doLenhador() && !longarina.cabeCarga(jogador.getCargaOmbroNoTopo()))return null;
        Longarina destino = encontrarLongarinaComEspaco(longarina, jogador.getCargaOmbroNoTopo());
		if (destino == null) {
			avisarLongarinaCheia();
			return null;
		}
		objetos.Objeto carga = jogador.guardarCargaNaLongarina(destino);
		if (carga != null) concluirDepositoNaLongarina(destino, carga);
		return carga;
	}

	private void iniciarTransferenciaContinua(objetos.Objeto deposito, boolean guardar) {
		depositoEmTransferencia = deposito;
		guardarDurantePressionamento = guardar;
		esperaTransferenciaCarga = guardar ? INTERVALO_TRANSFERENCIA_CARGA : 0;
	}

	protected void encerrarTransferenciaContinua() {
		depositoEmTransferencia = null;
	}

	protected boolean continuarTransferenciaCarga(Player jogador) {
		var deposito = depositoEmTransferencia;
		if (deposito == null) return false;
		if (!depositoAoAlcance(jogador, deposito)) {
			encerrarTransferenciaContinua();
			return true;
		}
		if (esperaTransferenciaCarga > 0 && --esperaTransferenciaCarga > 0) return true;

		var carga = moverCargaDoDeposito(jogador, deposito, guardarDurantePressionamento);
		if (carga == null) {
			guardandoTroncos = jogador.temTransporteTroncos();
			encerrarTransferenciaContinua();
		} else if (guardarDurantePressionamento) {
			guardandoTroncos = jogador.temTransporteTroncos();
			esperaTransferenciaCarga = INTERVALO_TRANSFERENCIA_CARGA;
		}
		return true;
	}

	private boolean depositoAoAlcance(Player jogador, objetos.Objeto deposito) {
		if (deposito.estaDestruido() || deposito.estaQuebrando()) return false;
		if (deposito instanceof veiculos.Carroca carroca) {
			return getObjetosConstrucao().contains(carroca) && !carroca.estaSendoPuxada()
					&& !carroca.estaMarcadoParaDesmontar()
					&& emContatoComDeposito(jogador, carroca.getAreaCarga());
		}
		Longarina longarina = (Longarina) deposito;
		if (!longarinas.contains(longarina) || !longarina.estaPronta() || longarina.estaMarcadoParaDesmontar()) return false;
		Rectangle contato = contatoCargaLongarina(jogador);
		if (contato != null && jogador.estaNaEscada() && jogador.left != jogador.right) {
			int centro = (int) Math.round(jogador.getHitbox().getCenterX());
			Rectangle area = longarina.getHitbox();
			return alcanceLateralCarga(jogador, contato, centro).intersects(area)
					&& (jogador.left ? area.getCenterX() < centro : area.getCenterX() > centro);
		}
		return emContatoComDeposito(jogador, longarina.getAreaInteracao())
				|| (contato != null && contato.intersects(longarina.getHitbox()));
	}

	public boolean colideComLongarina(java.awt.Rectangle area) {
		for (construcao.Longarina longarina : longarinas) {
			if (area.intersects(longarina.getHitbox()))
				return true;
		}
		return false;
	}

	public void adicionarProjetoCarroca(construcao.ProjetoCarroca projeto) {
		projetosCarroca.add(projeto);
	}

	public boolean colideComProjetoCarroca(java.awt.Rectangle area) {
		for (construcao.ProjetoCarroca projeto : projetosCarroca) {
			if (area.intersects(projeto.getHitbox())) {
				return true;
			}
		}

		return false;
	}

	public void adicionarSerraCircular(construcao.SerraCircular serra) {
		serras.add(serra);
	}

	public boolean colideComSerraCircular(java.awt.Rectangle area) {
		for (construcao.SerraCircular serra : serras) {
			if (area.intersects(serra.getHitbox())) {
				return true;
			}
		}
		return false;
	}

	// ESCOLHE A LONGARINA PRONTA MAIS PRÓXIMA DA SERRA.
    public int getTroncosDisponiveisLongarinas() {
        int total = 0;
        for (construcao.Longarina deposito : longarinas) {
            if (!deposito.doLenhador() && deposito.estaPronta() && !deposito.estaDestruido() && !deposito.estaQuebrando()
                    && !deposito.estaMarcadoParaDesmontar()) total += deposito.getQuantidadeTroncos();
        }
        return total;
    }
	private construcao.Longarina procurarLongarina(construcao.SerraCircular serra) {

		construcao.Longarina escolhida = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.Longarina longarina : longarinas) {
			if (longarina.doLenhador() || !longarina.estaPronta()) {
				continue;
			}

			double dx = longarina.getX() - serra.getX();
			double dy = longarina.getY() - serra.getY();
			double distancia = dx * dx + dy * dy;

			if (distancia < menorDistancia) {
				menorDistancia = distancia;
				escolhida = longarina;
			}
		}

		return escolhida;
	}

	// SEGUE A MESMA VERIFICAÇÃO DE CONTATO USADA PARA ABRIR O BAÚ.
	public boolean abrirSerraEmContato(Player jogador, inventario.InventoryMenu menu) {
		return abrirSerraEmContato(jogador, menu, false, false);
	}

	public boolean abrirSerraParaManutencao(Player jogador, inventario.InventoryMenu menu) {
		return abrirSerraEmContato(jogador, menu, true, false);
	}

	public boolean abrirSerraSobCoberturaEmContato(Player jogador, inventario.InventoryMenu menu) {
		return abrirSerraEmContato(jogador, menu, false, true);
	}

	public boolean temSerraSobCoberturaEmContato(Player jogador) {
		return encontrarSerraEmContato(jogador, false, true) != null;
	}

	private boolean abrirSerraEmContato(Player jogador, inventario.InventoryMenu menu, boolean manutencao,
			boolean sobCobertura) {
		var serra = encontrarSerraEmContato(jogador, manutencao, sobCobertura);
		return serra != null && menu.abrirSerra(this, serra, procurarLongarina(serra));
	}

	private construcao.SerraCircular encontrarSerraEmContato(Player jogador, boolean manutencao, boolean sobCobertura) {
		if (jogador.estaUsandoFerramenta()
		        || jogador.pegando || jogador.colocando
		        || jogador.pegandoItem
		        || (jogador.segurando && !jogador.temTransporteTroncos())
		        || jogador.estaPuxandoCarroca()) {
		    return null;
		}

		// USA O TAMANHO VISUAL DO JOGADOR PARA A INTERAÇÃO.
		// A HITBOX DOS PÉS CONTINUA SENDO USADA NO MOVIMENTO.
		java.awt.Rectangle contato = new java.awt.Rectangle(jogador.getX(), jogador.getY(),
				(int) (16 * main.Game.WORLD_SCALE), (int) (32 * main.Game.WORLD_SCALE));
		contato.add(jogador.getHitbox());

		contato.grow(2, 2);
		for (construcao.SerraCircular serra : serras) {
			if (!serra.estaPronta() || serra.estaDestruido() || serra.estaQuebrando()
					|| serra.estaMarcadoParaDesmontar()) {
				continue;
			}
			if (manutencao && serra.motorOperacional()) continue;

			// A HITBOX DA SERRA JÁ CORRESPONDE AO SEU TAMANHO COMPLETO.
			java.awt.Rectangle areaSerra = serra.getHitbox();

			// ACEITA CONTATO EXATO COM AS BORDAS ESQUERDA E DIREITA.
			boolean contatoHorizontal = contato.getMaxX() >= areaSerra.getMinX()
					&& contato.getMinX() <= areaSerra.getMaxX();

			// EXIGE QUE O JOGADOR ESTEJA NA MESMA FAIXA VERTICAL.
			boolean contatoVertical = contato.getMaxY() > areaSerra.getMinY()
					&& contato.getMinY() < areaSerra.getMaxY();

			if (contatoHorizontal && contatoVertical && (!sobCobertura || compartilhaCobertura(contato, areaSerra)))
				return serra;
		}

		return null;
	}

	private boolean compartilhaCobertura(Rectangle jogador, Rectangle serra) {
		for (var bloco : plataformasTiles) {
			if (bloco instanceof CoberturaMaquinas cobertura && bloco.estaPronta() && !bloco.estaDestruido()) {
				Rectangle telhado = cobertura.areaTelhado();
				double esquerda = Math.max(jogador.getMinX(), serra.getMinX());
				double direita = Math.min(jogador.getMaxX(), serra.getMaxX());
				if (telhado.getMinY() < serra.getMaxY() && telhado.getMinY() < jogador.getMaxY()
						&& telhado.getMaxX() >= esquerda && telhado.getMinX() <= direita) return true;
			}
		}
		return false;
	}

	// RECEBE O PEDIDO DO MENU SEM ALTERAR O CENÁRIO NO TECLADO.
	public void solicitarCortesSerra(construcao.SerraCircular serra, construcao.Longarina longarina,
			inventario.BackpackGrid mochila, int tipo, int[] quantidades) {

		int[] pedido = quantidades.clone();

		pedidosSerra.add(() -> executarCortesSerra(serra, longarina, mochila, tipo, pedido));
	}

	private void executarCortesSerra(construcao.SerraCircular serra, construcao.Longarina longarina,
			inventario.BackpackGrid mochila, int tipo, int[] quantidades) {

		if (!serras.contains(serra) || !serra.estaPronta() || !serra.motorOperacional()
				|| estaNaChuva(serra.getHitbox()) || quantidades.length < 6 || quantidades.length > 8 || tipo < 0 || tipo > 1) {

			return;
		}

		int total = 0;

		// VALIDA TODAS AS RECEITAS ANTES DE CONSUMIR A ENTRADA.
		for (int i = 0; i < quantidades.length; i++) {
			if (quantidades[i] < 0) {
				return;
			}

			// VALIDA OS PRODUTOS PERMITIDOS PARA CADA TIPO DE TRONCO.
			boolean permitido = tipo == 0 ? (i == 3 || i == 4 || i == 5) : (i == 1 || i == 2 || i == 6);

			// REJEITA O PEDIDO ANTES DE CONSUMIR QUALQUER TRONCO.
			if (quantidades[i] > 0 && !permitido) {
				return;
			}

			total += quantidades[i];
		}

		if (total == 0) {
			return;
		}

		if (tipo == 0) {
			entidades.Player jogador = Game.player;

			if (Game.sceneManager.getCurrentScene() != this || jogador.pegando || jogador.colocando
					|| jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
				return;
			}

			int naMao = jogador.getQuantidadeTroncos();

			// Considera todos os depósitos válidos do cenário.

			int noDeposito = getTroncosDisponiveisLongarinas();

			if (naMao + noDeposito < total) {
				return;
			}

			int consumirDaMao = Math.min(total, naMao);

			if (consumirDaMao > 0) {
				java.util.List<objetos.arvores.ArvoreQuadrada> retirados = jogador
						.retirarTroncosParaSerra(consumirDaMao);

				if (retirados.size() != consumirDaMao) {
					return;
				}

				getObjetosConstrucao().removeAll(retirados);
			}

			int consumirDoDeposito = total - consumirDaMao;

			for (construcao.Longarina deposito : longarinas) {
                if (deposito.doLenhador() || !deposito.estaPronta() || deposito.estaDestruido() || deposito.estaQuebrando()
                        || deposito.estaMarcadoParaDesmontar()) continue;
                while (consumirDoDeposito > 0 && deposito.getQuantidadeTroncos() > 0) {
                    deposito.consumirTroncoParaCorte();
                    consumirDoDeposito--;
                }
                if (consumirDoDeposito == 0) break;
            }

		} else {
			int disponivel = 0;
			int slots = inventario.BackpackGrid.COLUNAS * inventario.BackpackGrid.LINHAS;

			for (int i = 0; i < slots; i++) {
				inventario.ItemStack pilha = mochila.getItem(i);

				if (pilha != null && pilha.getTipo() == items.TipoItem.MADEIRA) {

					disponivel += pilha.getQuantidade();
				}
			}

			if (disponivel < total) {
				return;
			}

			int restante = total;

			// RETIRA SOMENTE OS PEQUENOS TRONCOS DA MOCHILA.
			for (int i = 0; i < slots && restante > 0; i++) {
				inventario.ItemStack pilha = mochila.getItem(i);

				if (pilha == null || pilha.getTipo() != items.TipoItem.MADEIRA) {

					continue;
				}

				int retirar = Math.min(restante, pilha.getQuantidade());

				int sobra = pilha.getQuantidade() - retirar;

				if (sobra == 0) {
					// PILHAS VAZIAS SÃO REPRESENTADAS POR NULL.
					mochila.setItem(i, null);
				} else {
					pilha.setQuantidade(sobra);
				}

				restante -= retirar;
			}
		}

		items.TipoItem[] produtos = { items.TipoItem.MADEIRA, items.TipoItem.BARROTE_PEQUENO, items.TipoItem.BARROTE,
				items.TipoItem.TABUA, items.TipoItem.LINHA, items.TipoItem.COLUNA, items.TipoItem.BARROTE_GRANDE, items.TipoItem.LENHA };

		int[] rendimentos = { 10, 6, 4, 4, 4, 2, 2, 2 };

		// COLOCA A PRODUÇÃO NA FILA EM VEZ DE SOLTAR TUDO JUNTO.
		for (int i = 0; i < quantidades.length; i++) {
			int quantidadeProduzida = quantidades[i] * rendimentos[i];

			serra.enfileirarProduto(produtos[i], quantidadeProduzida);
		}

		audios.Audio.tocarConfirmarMaterial();

	}

	// VERIFICA SE A NOVA CONSTRUÇÃO ESTÁ APOIADA SOBRE UMA LONGARINA PRONTA.
	public boolean temApoioDeLongarina(java.awt.Rectangle area) {
		for (construcao.Longarina longarina : longarinas) {

			// SOMENTE UMA LONGARINA CONCLUÍDA PODE SERVIR DE APOIO.
			if (!longarina.estaPronta()) {
				continue;
			}

			java.awt.Rectangle base = longarina.getHitbox();

			// A BASE DA NOVA CONSTRUÇÃO DEVE ENCOSTAR NO TOPO DA EXISTENTE.
			boolean encostouNoTopo = area.getMaxY() == base.y;

			// TODA A LARGURA DA NOVA CONSTRUÇÃO PRECISA ESTAR APOIADA.
			boolean larguraApoiada = area.x >= base.x && area.getMaxX() <= base.getMaxX();

			if (encostouNoTopo && larguraApoiada) {
				return true;
			}
		}

		return false;
	}

	// PROCURA ESPAÇO NA LONGARINA ATUAL E NAS CONECTADAS ACIMA.
	private construcao.Longarina encontrarLongarinaComEspaco(construcao.Longarina inicial, objetos.Objeto carga) {

		construcao.Longarina atual = inicial;

		while (atual != null) {
			if (atual.estaPronta() && (carga == null ? atual.temEspacoParaCarga() : atual.cabeCarga(carga))) {
				return atual;
			}

			java.awt.Rectangle base = atual.getHitbox();
			construcao.Longarina acima = null;

			for (construcao.Longarina candidata : longarinas) {
				if (candidata == atual || candidata.doLenhador() || atual.doLenhador() || !candidata.estaPronta()) {
					continue;
				}

				java.awt.Rectangle area = candidata.getHitbox();

				// USA A MESMA REGRA DE CONEXÃO DA CONSTRUÇÃO EMPILHADA.
				boolean conectada = area.y + area.height == base.y && area.x >= base.x
						&& area.x + area.width <= base.x + base.width;

				if (conectada) {
					acima = candidata;
					break;
				}
			}

			atual = acima;
		}

		// TODAS AS LONGARINAS CONECTADAS ESTÃO CHEIAS.
		return null;
	}

	protected void garantirLongarinaLenhador(int x, int piso) {
        for (var longarina : longarinas) {
            if (!longarina.doLenhador()) continue;
            var destino=longarina.getHitbox();
            destino.translate(x-longarina.getX(),piso-Longarina.ALTURA-longarina.getY());
            longarina.moverPara(destino);
            return;
        }
        adicionarLongarina(Longarina.criarDoLenhador(x,piso-Longarina.ALTURA));
    }

    public void adicionarLongarina(construcao.Longarina longarina) {
		longarinas.add(longarina);
	}

	// LOCALIZA A BASE DO PROJETO PRÓXIMO QUE PRECISA RECEBER MADEIRA.
	public Integer encontrarAlturaEntregaLongarina(items.TipoItem tipo, int destinoX, int larguraItem, int pesJogador) {

		if (tipo != items.TipoItem.MADEIRA) {
			return null;
		}

		Integer alturaEscolhida = null;
		int menorDistancia = Integer.MAX_VALUE;

		// PERMITE ENTREGAR AO PROJETO LOGO ACIMA DO APOIO DO JOGADOR.
		int alcanceVertical = (int) (32 * main.Game.WORLD_SCALE);

		for (construcao.Longarina longarina : longarinas) {
			if (longarina.getEstado() != construcao.Longarina.Estado.RECEBENDO_MATERIAL) {
				continue;
			}

			java.awt.Rectangle area = longarina.getHitbox();

			boolean destinoDentro = destinoX < area.x + area.width && destinoX + larguraItem > area.x;

			if (!destinoDentro) {
				continue;
			}

			// DEIXA O ITEM UM PIXEL DENTRO DA ÁREA DO PROJETO.
			int alturaEntrega = area.y + area.height - 1;
			int distancia = Math.abs(alturaEntrega - pesJogador);

			if (distancia <= alcanceVertical && distancia < menorDistancia) {
				menorDistancia = distancia;
				alturaEscolhida = alturaEntrega;
			}
		}

		return alturaEscolhida;
	}

	// VERIFICA AS DUAS TRAVESSAS DE CADA LONGARINA.
	protected void apoiarJogadorNasLongarinas(entidades.Player jogador, double pesAntes) {

		for (construcao.Longarina longarina : longarinas) {
			for (java.awt.Rectangle apoio : longarina.getApoiosJogador()) {
				Collision.apoiarPorCima(jogador, apoio, pesAntes);
			}
		}
	}

	public void adicionarBau(construcao.Bau bau) {
		baus.add(bau);
	}

	public boolean colideComBau(java.awt.Rectangle area) {
		for (construcao.Bau bau : baus) {
			if (area.intersects(bau.getHitbox())) {
				return true;
			}
		}

		return false;
	}

	protected Lareira lareira;
    private final java.util.List<objetos.Fagulha> fagulhas = new java.util.ArrayList<>();

	protected void tickConstrucoes() {
		List<objetos.Objeto> projetosEntrega = new ArrayList<>();
		projetosEntrega.addAll(portasInteriores);
		projetosEntrega.addAll(plataformasTiles);
		projetosEntrega.addAll(mesasFerreiro);
		projetosEntrega.addAll(fornalhas);
		projetosEntrega.addAll(trituradores);
		projetosEntrega.addAll(bancadasMarceneiro);
		projetosEntrega.addAll(mesasEstudos);
		projetosEntrega.addAll(escadas);
		projetosEntrega.addAll(longarinas);
		projetosEntrega.addAll(baus);
		projetosEntrega.addAll(serras);
		projetosEntrega.addAll(casas);
		projetosEntrega.addAll(projetosCarroca);
		coletorItens.aproximarMateriaisDeProjetos(projetosEntrega);
		atualizarTrituradores();
		entregarPecasAosProjetosDeMadeira();
        for (var porta : portasInteriores) {
            if (porta instanceof construcao.Alcapao alcapao) {
                alcapao.moverPara(apoiarAlcapao(alcapao, alcapao.getHitbox()));
                entregarEscadasApoiadas(alcapao);
            }
            porta.tick(); porta.receberMateriais(coletorItens);
        }
        for (var bloco : plataformasTiles) {
            bloco.tick();
            bloco.receberMateriais(coletorItens);
			if (bloco instanceof BombaDagua bomba && Game.player != null) bomba.atualizarAgua(this, Game.player);
        }

		for (objetos.Fagulha fagulha : fagulhas) {
			if (fagulha.terminou()) continue;
			fagulha.tick();
            if(lareira!=null && lareira.receber(fagulha)){fagulha.extinguir();continue;}
			for (construcao.Fornalha forno : fornalhas) {
				// Testa também o último trecho do voo; fornos acesos não consomem a fagulha.
				if (!forno.estaAcesa() && fagulha.getAreaContato().intersects(forno.getAreaIgnicao())
						&& !estaNaChuva(forno.getHitbox())
						&& forno.acender()) {
					fagulha.extinguir();
					break;
				}
			}
			if (!fagulha.terminou()) {
				for (var objeto : getObjetosConstrucao()) {
					if (objeto instanceof objetos.Lampiao lampiao && !lampiao.estaSolto()
							&& fagulha.getAreaContato().intersects(lampiao.getAreaAtaque())) {
						lampiao.receberGolpe(new inventario.ItemStack(items.TipoItem.PEDERNEIRA, 1));
						fagulha.extinguir();
						break;
					}
					if (objeto instanceof objetos.Tocha tocha && !tocha.estaDestruido() && !tocha.estaAcesa()
							&& fagulha.getAreaContato().intersects(tocha.getAreaChama())
							&& !estaNaChuva(tocha.getAreaChama())) {
						tocha.acender();
						fagulha.extinguir();
						break;
					}
				}
			}
		}
		fagulhas.removeIf(objetos.Fagulha::terminou);

		for (construcao.MesaFerreiro mesa : mesasFerreiro) {
			mesa.receberMateriais(coletorItens);
			mesa.tick();
		}

		for (construcao.Fornalha fornalha : fornalhas) {
			fornalha.receberMateriais(coletorItens, estaNaChuva(fornalha.getHitbox()));
		}

		for (MesaMarceneiro bancada : bancadasMarceneiro) {
			bancada.tick();
			bancada.receberMateriais(coletorItens);
		}

		for (construcao.MesaEstudos mesa : mesasEstudos) {
			mesa.tick();
			mesa.receberMateriais(coletorItens);
		}
		for (construcao.Escada escada : escadas) {
			escada.tick();
			escada.receberMateriais(coletorItens);
		}

		// EXECUTA OS PEDIDOS QUANDO O MENU FECHA E O JOGO VOLTA A ATUALIZAR.
		Runnable pedido;

		while ((pedido = pedidosSerra.poll()) != null) {
			pedido.run();
		}

		for (construcao.Longarina longarina : longarinas) {
			longarina.tick();
			longarina.receberMateriais(coletorItens);
		}

		for (construcao.Bau bau : baus) {
			bau.tick();
			bau.receberMateriais(coletorItens);
		}

		for (construcao.SerraCircular serra : serras) {
			serra.receberMateriais(coletorItens);
		}

		for (construcao.CasaDeMadeiraRustica casa : casas) {
			casa.tick();
			casa.receberMateriais(coletorItens);
		}

		// ATUALIZA OS PROJETOS E RECEBE OS MATERIAIS DESCARTADOS.
		java.util.Iterator<construcao.ProjetoCarroca> projetos = projetosCarroca.iterator();

		while (projetos.hasNext()) {
			construcao.ProjetoCarroca projeto = projetos.next();

			projeto.tick();
			projeto.receberMateriais(coletorItens);

			if (projeto.estaPronta()) {
				// TROCA O PROJETO PELA CARROÇA COM MOVIMENTO E ARMAZENAMENTO.
				getObjetosConstrucao().add(projeto.criarCarroca());
				projetos.remove();
			}
		}

	}

	public void atualizarSomTrituradores(Player jogador) {
		float volume = 0;
		boolean ativo = false;
		Rectangle tela = areaVisivelParaSom();
		for (var triturador : trituradores) {
			if (triturador.estaDestruido() || triturador.estaQuebrando() || !triturador.temProdutoTriturando())
				continue;
			ativo = true;
			volume = Math.max(volume, volumeMaquina(jogador, triturador, tela));
		}
		audios.Audio.atualizarSomTriturador(ativo, volume * 1.25f);
	}

	private void atualizarTrituradores() {
		for (var triturador : trituradores) {
			if (Game.player != null && Game.player.transportaObjeto(triturador)) continue;
			triturador.tick();
			if (!triturador.estaPronta()) {
				triturador.receberMateriais(coletorItens);
				continue;
			}
			if (triturador.estaCaindo()) {
				Rectangle antes = triturador.getHitbox();
				if (objetoNaAgua(antes)) Gravity.aplicarNaAgua(triturador);
				else Gravity.apply(triturador);
				for (var piso : getPlataformasConstrucao()) Collision.plataforma(triturador, piso, antes);
				for (var apoio : listarApoiosConstrucao(triturador)) {
					if (apoio.dono() instanceof plataformas.Plataforma
							|| apoio.dono() instanceof plataformaTiles.PlataformaTiles) continue;
					Rectangle topo = apoio.area();
					if (antes.getMaxY() <= topo.y)
						Collision.plataforma(triturador, new plataformas.Plataforma(topo.x, topo.y, topo.width, 1), antes);
				}
				if (triturador.estaCaindo()) continue;
			}
			var pronto = triturador.retirarProdutoTriturado();
			if (pronto != null) soltarProdutoTriturado(triturador, pronto);
			coletorItens.triturarDescarte(triturador);
			var objetos = getObjetosConstrucao().iterator();
			while (objetos.hasNext()) {
				var objeto = objetos.next();
				if (objeto.estaDestruido() || objeto.estaQuebrando() || Game.player != null && Game.player.transportaObjeto(objeto)
						|| !triturador.aceitaObjeto(objeto) || !triturador.naEntrada(objeto.getHitbox())) continue;
				triturador.triturar(objeto);
				objetos.remove();
				break;
			}
		}
	}

	private void soltarProdutoTriturado(construcao.Triturador triturador, inventario.ItemStack produto) {
		audios.Audio.tocarDescartar();
		var item = new items.ItemColetavel(triturador.getX(), triturador.getY(), produto);
		var boca = triturador.bocaDeSaida();
		int x = limitarXConstrucao(triturador.getX() + triturador.getWidth() + 6, item.getWidth());
		int base = (int) triturador.getHitbox().getMaxY();
		int y = getPlataformasConstrucao().stream()
				.filter(piso -> x < piso.getX() + piso.getWidth() && x + item.getWidth() > piso.getX() && piso.getY() >= boca.y)
				.mapToInt(plataformas.Plataforma::getY).min().orElse(base);
		item.iniciarLancamento(boca.x - item.getWidth() / 2, boca.y - item.getHeight() / 2,
				x, y - item.getHeight(), 18, 8);
		coletorItens.adicionar(item);
	}

	private void entregarPecasAosProjetosDeMadeira() {
		if (plataformasTiles.isEmpty() && trituradores.isEmpty() && casas.isEmpty() && longarinas.isEmpty()) return;
		Player jogador = Game.player;
		var objetos = getObjetosConstrucao().iterator();
		while (objetos.hasNext()) {
			if (!(objetos.next() instanceof objetos.PecaMadeira peca) || peca.estaDestruido() || peca.estaQuebrando()
					|| (jogador != null && jogador.transportaObjeto(peca))) continue;
			if (entregarPecaAoProjeto(peca)) objetos.remove();
		}
	}

	private boolean entregarPecaAoProjeto(objetos.PecaMadeira peca) {
		for (var casa : casas)
			if (casa instanceof construcao.Galpao galpao && galpao.receberPeca(peca)) return true;
		for (var bloco : plataformasTiles) {
			if (bloco instanceof CoberturaMaquinas && bloco.receberPecaMadeira(peca)) return true;
		}
		for (var triturador : trituradores) {
			if (triturador.receberPeca(peca)) return true;
		}
		for (var longarina : longarinas) {
			if (longarina.receberPecaMadeira(peca)) return true;
		}
		for (var bloco : plataformasTiles) {
			if (!(bloco instanceof CoberturaMaquinas) && bloco.receberPecaMadeira(peca)) return true;
		}
		return false;
	}

	private void entregarEscadasApoiadas(construcao.Alcapao alcapao) {
		if (!alcapao.precisaDeEscada()) return;
		var escadasApoiadas = escadas.iterator();
		while (alcapao.precisaDeEscada() && escadasApoiadas.hasNext()) {
			var escada = escadasApoiadas.next();
			Rectangle area = escada.getHitbox();
			if (!escadaUtilizavel(escada) || escada.estaMarcadoParaDesmontar() || !area.intersects(alcapao.getHitbox())
					|| !temApoioSolido(area, escada) || temConstrucaoApoiadaSobre(escada)) continue;
			if (alcapao.receberEscada(escada)) escadasApoiadas.remove();
		}
	}

	boolean temItemGuardadoOuSolto(items.TipoItem tipo) {
		if (coletorItens.temItemSolto(tipo)) return true;
		for (var bau : baus) {
			if (bau.estaDestruido()) continue;
			for (int i = 0; i < bau.getInventarioBau().capacidade(); i++) {
				var item = bau.getInventarioBau().getItem(i);
				if (item != null && item.getTipo() == tipo) return true;
			}
		}
		return false;
	}

	public void reunirCenasComMaquinas(java.util.Set<Scene> cenas) {

		if (!cenas.add(this)) {
			return;
		}

		for (var porta : portasInteriores)
            if (porta.getInteriorExistente() != null) porta.getInteriorExistente().reunirCenasComMaquinas(cenas);

        for (construcao.CasaDeMadeiraRustica casa : casas) {
			CasaInterior interior = casa.getInteriorExistente();

			if (interior != null) {
				interior.reunirCenasComMaquinas(cenas);
			}
		}
	}

	protected boolean processarImpactoConstrucao(inventario.ItemStack ferramenta, Player jogador) {

		if (ferramenta == null) {
			return false;
		}

		if (ferramenta.getTipo() == items.TipoItem.PEDERNEIRA) {
			java.awt.Point origem = jogador.getOrigemFagulha();
			fagulhas.add(new objetos.Fagulha(origem.x, origem.y, jogador.getDirecaoFagulha()));
			return true;
		}
		if (ferramenta.getTipo() == items.TipoItem.MARRETA) {
			for (var bloco : plataformasTiles)
				if (bloco instanceof ForjaRustica forja && forja.martelarBigorna(jogador)) return true;
		}
		List<MoverConstrucao> construcoes = construcoesDesmontagem();

		// A desmontagem tem prioridade sobre a construção normal.
		for (MoverConstrucao objeto : construcoes) {
			if (!jogador.estaNoImpactoVertical() || !objeto.estaMarcadoParaDesmontar()
					|| ferramenta.getTipo() != objeto.getFerramentaDesmontagem()
					|| !jogador.cabecaFerramentaAtinge(objeto.getAreaDesmontagem())) {

				continue;
			}

			String impedimento = impedimentoDesmontagem(objeto, jogador);

			if (!impedimento.isEmpty()) {
				return true;
			}

			if (objeto.receberGolpeDesmontagem(ferramenta)) {
				
				if (objeto.terminouDesmontagem()) {
					String erro = concluirDesmontagem(objeto, jogador);
					if (!erro.isEmpty()) {
						objeto.registrarFalhaDesmontagem(erro);
					}
				}
			}

			return true;
		}

		// Mantém a construção normal dos projetos.
		for (MoverConstrucao objeto : construcoes) {
			if (objeto instanceof construcao.Alcapao && !jogador.estaNoImpactoVertical()) continue;
			if (!objeto.estaMarcadoParaDesmontar() && objeto.podeReceberGolpe(ferramenta)
					&& jogador.cabecaFerramentaAtinge(objeto.getHitbox())) {

				boolean inacabado = projetoInacabado(objeto);
				if (!objeto.receberGolpe(ferramenta)) return false;
				if(inacabado) inventario.Experiencia.conceder(1);
				if (inacabado && !objeto.estaDestruido() && !projetoInacabado(objeto)) {
					inventario.Experiencia.conceder(20);
				}
				return true;
			}
		}

		return false;
	}

	public boolean abrirBauEmContato(Player jogador, inventario.InventoryMenu menu) {

		if (jogador.estaUsandoFerramenta() || jogador.pegando || jogador.colocando || jogador.pegandoItem
				|| jogador.segurando || jogador.temTransporteTroncos() || jogador.estaCarregandoEscada() || jogador.estaPuxandoCarroca()) {

			return false;
		}

		Rectangle corpo = jogador.getHitbox();

		// Contato lateral pelo corpo e contato pela tampa quando o jogador está apoiado nela.
		Rectangle alcance = new Rectangle(corpo);
		alcance.grow(8, 2);

		construcao.Bau escolhido = null;
		double menorDistancia = Double.MAX_VALUE;

		for (construcao.Bau bau : baus) {
			if (!bau.estaPronta() || bau.estaDestruido() || bau.estaQuebrando()
					|| bau.estaMarcadoParaDesmontar()) {
				continue;
			}

			Rectangle area = bau.getHitbox();

			if (!alcance.intersects(area)) {
				continue;
			}

			double distancia = Math.abs(corpo.getCenterX() - area.getCenterX());

			if (distancia < menorDistancia) {
				escolhido = bau;
				menorDistancia = distancia;
			}
		}

		return escolhido != null && menu.solicitarAberturaBau(this, escolhido);
	}

	private void avisarLongarinaCheia() {
		if (Game.avisoColeta.mostrarLongarinaCheia()) audios.Audio.tocarJump();
	}

	private void concluirDepositoNaLongarina(Longarina longarina, objetos.Objeto carga) {
        if(longarina.doLenhador()){
            Game.sceneManager.removerObjetoDosCenarios(carga);
            Game.inventoryMenuAtivo.getInventory().jornada().depositouTronco();
            return;
        }
		Game.sceneManager.removerObjetoDosCenarios(carga);
		if (encontrarLongarinaComEspaco(longarina, carga) == null) avisarLongarinaCheia();
	}

	public Longarina encontrarLongarinaTocada(Rectangle contato) {
		Longarina escolhida = null;
		double menorDistancia = Double.MAX_VALUE;
		for (Longarina candidata : longarinas) {
			Rectangle area = candidata.getHitbox();
			if (candidata.doLenhador() && (Game.inventoryMenuAtivo==null || !Game.inventoryMenuAtivo.getInventory().jornada().pedeTronco())) continue;
            if (!contato.intersects(area) || !candidata.estaPronta() || candidata.estaDestruido()
					|| candidata.estaQuebrando() || candidata.estaMarcadoParaDesmontar()) continue;
			double distancia = Math.abs(contato.getCenterY() - area.getCenterY());
			if (distancia < menorDistancia) {
				escolhida = candidata;
				menorDistancia = distancia;
			}
		}
		return escolhida;
	}

	public boolean guardarCargaEmColocacao(Longarina longarina, objetos.Objeto carga) {
		Longarina destino = encontrarLongarinaComEspaco(longarina, carga);
		if (destino == null || !destino.guardarCarga(carga)) {
			avisarLongarinaCheia();
			return false;
		}
		concluirDepositoNaLongarina(destino, carga);
		audios.Audio.tocarColocarObjeto();
		encerrarCicloTroncos();
		iniciarTransferenciaContinua(longarina, true);
		return true;
	}

	private Rectangle contatoCargaLongarina(Player jogador) {
		objetos.Objeto carga = jogador.getCargaOmbroNoTopo();
		if (carga == null) return null;
		Rectangle contato = new Rectangle(carga.getHitbox());
		contato.grow(2, 2);
		return contato;
	}

	private Rectangle alcanceLateralCarga(Player jogador, Rectangle contato, int centro) {
		int alcance = Math.max(1, Math.max(centro - contato.x, contato.x + contato.width - centro));
		return new Rectangle(jogador.left ? centro - alcance : centro, contato.y, alcance, contato.height);
	}

	protected boolean guardarCargaAoTocarLongarina(Player jogador) {
		if (!objetos.PilhaMadeira.aceita(jogador.getCargaOmbroNoTopo())) return false;
		Rectangle contato = contatoCargaLongarina(jogador);
		if (contato == null) return false;
		Longarina destino = encontrarLongarinaTocada(contato);
		if (destino == null) return false;
		if (!destino.doLenhador() && depositoTroncosAtual == destino && !guardandoTroncos && !jogador.ombroComCapacidadeMaxima()) {
			return transferirTronco(jogador, destino);
		}
		depositoTroncosAtual = destino;
		guardandoTroncos = true;
		return transferirTronco(jogador, destino);
	}

	protected boolean interagirLongarina(Player jogador) {
		if (jogador.estaUsandoFerramenta() || jogador.pegando || jogador.colocando || jogador.pegandoItem) {
			return false;
		}
		if (jogador.temTransporteTroncos() && !objetos.PilhaMadeira.aceita(jogador.getCargaOmbroNoTopo())) return false;

		if (jogador.estaNaEscada() && jogador.getCargaOmbroNoTopo() != null && jogador.left != jogador.right) {
			Rectangle contato = contatoCargaLongarina(jogador);
			int centro = (int) Math.round(jogador.getHitbox().getCenterX());
			// Espelha o alcance do ombro: o lado escolhido independe da orientação anterior.
			Rectangle lado = alcanceLateralCarga(jogador, contato, centro);
			construcao.Longarina destino = null;
			double menorDistanciaLado = Double.MAX_VALUE;
			for (construcao.Longarina candidata : longarinas) {
				if (!candidata.estaPronta() || candidata.estaDestruido() || candidata.estaQuebrando()
						|| candidata.estaMarcadoParaDesmontar()) continue;
				Rectangle area = candidata.getHitbox();
				if (!lado.intersects(area) || (jogador.left ? area.getCenterX() >= centro : area.getCenterX() <= centro)) continue;
				double dx = Math.max(0, Math.max(area.x - centro, centro - area.getMaxX()));
				double dy = Math.abs(contato.getCenterY() - area.getCenterY());
				double distancia = dx * dx + dy * dy;
				if (distancia < menorDistanciaLado) { destino = candidata; menorDistanciaLado = distancia; }
			}
			if (destino != null) {
				if (moverCargaDoDeposito(jogador, destino, true) != null) {
					encerrarCicloTroncos();
					iniciarTransferenciaContinua(destino, true);
				}
			}
			// Sem espaço ou sem depósito nesse lado, mantém a carga no ombro.
			return true;
		}

        if (guardarCargaAoTocarLongarina(jogador)) return true;
        for (construcao.Longarina longarina : longarinas) {
            if (!longarina.doLenhador() && longarina.estaPronta() && !longarina.estaDestruido() && !longarina.estaQuebrando()
                    && !longarina.estaMarcadoParaDesmontar()
                    && emContatoComDeposito(jogador, longarina.getAreaInteracao()))
                return transferirTronco(jogador, longarina);
        }
		return false;
	}

	// DESENHA AS CONSTRUÇÕES NA CAMADA DO CENÁRIO.
	protected void renderizarTrituradoresEBaus(Graphics g) {
		for (var bau : baus) bau.render(g);
		for (var triturador : trituradores) {
			if (Game.player == null || !Game.player.transportaObjeto(triturador)) triturador.render(g);
		}
	}

	protected void renderizarConstrucoes(Graphics g) {
		for (var objeto : getObjetosConstrucao()) {
			if (arvoreDeFundo(objeto)) objeto.render(g);
		}
		List<MoverConstrucao> camada = new ArrayList<>();
		camada.addAll(casas);
		for (var porta : portasInteriores) {
			if (!(this instanceof Subsolo || this instanceof GalpaoInterior) || !porta.ehSaida()) camada.add(porta);
		}
		camada.addAll(longarinas);
		camada.addAll(plataformasTiles);
		camada.addAll(mesasFerreiro);
		camada.addAll(fornalhas);
		camada.addAll(bancadasMarceneiro);
		camada.addAll(mesasEstudos);
		camada.addAll(serras);
		camada.addAll(projetosCarroca);
		for (var escada : escadas) {
			if (!escada.estaDestruido() && (Game.player == null || Game.player.getEscadaNoOmbro() != escada))
				camada.add(escada);
		}
		for (var objeto : getObjetosConstrucao()) {
			if (objeto instanceof objetos.Amolador amolador) camada.add(amolador);
		}
		// A longarina e a madeira armazenada ficam à frente das construções cobertas.
		camada.sort(java.util.Comparator.comparingInt((MoverConstrucao objeto) ->
				objeto instanceof construcao.Longarina ? 1 : 0)
				.thenComparingInt(MoverConstrucao::getOrdemNaCamada));
		for (var objeto : camada) objeto.render(g);

		if (ambienteFechado()) renderFagulhas(g);
	}

	public void renderFagulhasNoExterior(java.awt.Graphics2D g) {
		if (fagulhas.isEmpty() || ambienteFechado()) return;
		double zoom = getZoom();
		g.scale(zoom, zoom);
		g.translate(-getCameraRenderX(), -getCameraRenderY());
		renderFagulhas(g);
	}

	private void renderFagulhas(Graphics g) {
		for (objetos.Fagulha fagulha : fagulhas) fagulha.render(g);
	}

	protected void configurarLarguraCenario(int largura) {
		configurarLarguraCenario(largura, true);
	}

	protected void configurarLarguraCenario(int largura, boolean manterLarguraMinimaDaTela) {
		larguraCenario = manterLarguraMinimaDaTela ? Math.max(main.Game.CANVASWIDTH, largura) : largura;
	}

	public int getLarguraCenario() {
		return larguraCenario;
	}

	public int getCameraX() {
		return cameraX;
	}

	protected boolean centralizarCenarioEstreito() { return false; }

	protected void preencherFundoDaCamera(Graphics g, java.awt.Color cor) {
		Graphics fundo = g.create();
		try {
			double zoom = getZoom();
			int x = (int) Math.floor(getCameraRenderX());
			int y = (int) Math.floor(getCameraRenderY());
			int direita = (int) Math.ceil(getCameraRenderX() + Game.CANVASWIDTH / zoom);
			int base = (int) Math.ceil(getCameraRenderY() + Game.CANVASHEIGHT / zoom);
			fundo.setColor(cor);
			fundo.fillRect(x, y, direita - x, base - y);
		} finally {
			fundo.dispose();
		}
	}

	protected void iniciarCamera2D(Graphics g, Player player) {
		double zoom = getZoom();
		double larguraVisivel = main.Game.CANVASWIDTH / zoom;
		int limite = Math.max(0, (int) Math.floor(larguraCenario - larguraVisivel));
		long passo = main.Game.getPassosMundo();
		long passos = ultimoPassoCamera < 0 ? 0 : passo - ultimoPassoCamera;
		java.awt.Point alvoEditor = alvoCameraEditor;

		boolean construindo = alvoEditor != null || centroCameraConstrucao != null;
		double cameraDesejada;

		if (alvoEditor != null) {
			// A edição funciona com o mundo pausado.
			// Por isso, não depende de getPassosMundo().
			cameraDesejada = alvoEditor.x - larguraVisivel / 2.0;

		} else if (centroCameraConstrucao != null) {
			boolean reposicionar = ultimoPassoCamera < 0 || passos > 15 || !cameraEmConstrucao;

			cameraDesejada = acompanhamentoCamera.atualizar(centroCameraConstrucao - larguraVisivel / 2.0, limite,
					passos / (double) engine.GameLoop.FREQUENCIA, reposicionar);

		} else {
			// Arredonda a origem do jogador antes de calcular a câmera. Arredondar
			// as duas origens separadamente fazia a âncora alternar um pixel nos meios-pixels.
			double jogadorAlinhado = engine.EscalaPixel.alinhar(main.Game.getJogadorVisualX(player),
					zoom * main.Game.getEscalaApresentacao());
			cameraDesejada = jogadorAlinhado + 8 * main.Game.WORLD_SCALE - larguraVisivel / 2.0;
		}

		double pixelsPorUnidade = zoom * main.Game.getEscalaApresentacao();
		double limiteAlinhado = Math.floor(limite * pixelsPorUnidade) / pixelsPorUnidade;

		cameraRenderX = Math.max(0,
				Math.min(limiteAlinhado, engine.EscalaPixel.alinhar(cameraDesejada, pixelsPorUnidade)));
		if (centralizarCenarioEstreito() && larguraCenario < larguraVisivel) {
			cameraRenderX = engine.EscalaPixel.alinhar((larguraCenario - larguraVisivel) / 2.0, pixelsPorUnidade);
		}
		double topo = getLimiteSuperiorVisivel();
		double alturaVisivel = main.Game.CANVASHEIGHT / zoom;

		double ultimoTopo = Math.max(topo, getLimiteInferiorVisivel() - alturaVisivel);

		double desejadaY = alvoEditor == null ? getTopoCameraDesejado(player, alturaVisivel)
				: alvoEditor.y - alturaVisivel / 2.0;

		double limitadaY = Math.max(topo, Math.min(desejadaY, ultimoTopo));

		cameraRenderY = Math.max(topo, Math.min(ultimoTopo, engine.EscalaPixel.alinhar(limitadaY, pixelsPorUnidade)));

		cameraY = (int) Math.floor(cameraRenderY);
		cameraX = (int) Math.floor(cameraRenderX);
		ultimoPassoCamera = passo;
		cameraEmConstrucao = construindo;

		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g;
		desenho.scale(zoom, zoom);
		desenho.translate(-cameraRenderX, -cameraRenderY);
	}

	public boolean deveBloquearDescarteConstrucao(Player jogador, items.TipoItem tipo,
			java.awt.Rectangle destinoLancamento) {

		java.awt.Rectangle contato = new java.awt.Rectangle(jogador.getHitbox());

		// INCLUI O CONTATO ENTRE AS BORDAS DAS HITBOXES.
		contato.grow(1, 1);

		java.util.List<objetos.Objeto> projetos = new java.util.ArrayList<>();
        projetos.addAll(bancadasMarceneiro);
        projetos.addAll(mesasEstudos);
        projetos.addAll(longarinas);
        projetos.addAll(baus);
        projetos.addAll(serras);
        projetos.addAll(casas);
        projetos.addAll(projetosCarroca);
        projetos.addAll(escadas);
        projetos.addAll(fornalhas);
        projetos.addAll(mesasFerreiro);
        projetos.addAll(portasInteriores);
        projetos.addAll(plataformasTiles);
        boolean entregaBloqueada = false;

		for (objetos.Objeto projeto : projetos) {
			if (projeto.estaDestruido() || projeto.estaQuebrando()) continue;
			java.awt.Rectangle areaProjeto = projeto.getHitbox();

			// PRECISA ESTAR ENCOSTADO E LANÇANDO PARA DENTRO DO PROJETO.
			if (!contato.intersects(areaProjeto) || !destinoLancamento.intersects(areaProjeto)) {
				continue;
			}

			int faltando = projeto.getQuantidadeFaltante(tipo);

			// ITENS QUE NÃO SÃO MATERIAIS DESTE PROJETO PODEM SER DESCARTADOS.
			if (faltando < 0) {
				continue;
			}

			int pendentes = coletorItens.contarMateriaisPendentes(areaProjeto, tipo);

			// AINDA EXISTE ESPAÇO PARA RECEBER ESTE MATERIAL.
			if (faltando > pendentes) {
				return false;
			}

			entregaBloqueada = true;
		}

		return entregaBloqueada;
	}

	protected void renderizarFundo(Graphics g, java.awt.image.BufferedImage imagem) {
		if (imagem == null)
			return;
		int topo = (int) Math.floor(cameraRenderY);
		int base = (int) Math.ceil(cameraRenderY + main.Game.CANVASHEIGHT / getZoom());
		int largura = (int) (imagem.getWidth() * main.Game.WORLD_SCALE);
		int altura = (int) (imagem.getHeight() * main.Game.WORLD_SCALE);
		Graphics desenho = g.create();
		try {
			desenho.setColor(new java.awt.Color(imagem.getRGB(0, 0), true));
			desenho.fillRect(0, topo, getLarguraCenario(), base - topo);
			int primeiro = Math.max(0, (int) Math.floor(cameraRenderX / largura) * largura);
			int fim = Math.min(getLarguraCenario(),
					(int) Math.ceil(cameraRenderX + main.Game.CANVASWIDTH / getZoom()) + largura);
			for (int x = primeiro; x < fim; x += largura) {
				graficos.SpritePixel.desenhar(desenho, imagem, x, 0, largura, altura, null);
			}
			if (altura < base) {
				desenho.setColor(new java.awt.Color(imagem.getRGB(0, imagem.getHeight() - 1), true));
				desenho.fillRect(0, altura, getLarguraCenario(), base - altura);
			}
		} finally {
			desenho.dispose();
		}
	}

	// CONSTRUTOR
	public Scene(Hotbar hotbar) {
		this.hotbar = hotbar;
	}

	// CENAS COM ITENS PODEM SOBRESCREVER ESTE MÉTODO
	public void solicitarColeta() {

		coletorItens.solicitarColeta();

	}

	protected void renderizarAstros(Graphics g, int horizonteY) {
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		try {
			desenho.translate(cameraRenderX, cameraRenderY);
			desenho.scale(1.0 / getZoom(), 1.0 / getZoom());
			int horizonte = (int) Math.round((horizonteY - cameraRenderY) * getZoom());
			main.Game.cicloDiaNoite.renderAstros(desenho, horizonte);
		} finally {
			desenho.dispose();
		}
	}

	public void solicitarDescarte(int slot) {
		coletorItens.solicitarDescarte(slot);
	}

	public void setColetaContinua(boolean ativa) {
		coletorItens.setColetaContinua(ativa);
	}

	public void setDescarteContinuo(boolean ativo) {
		coletorItens.setDescarteContinuo(ativo);
	}

	public void atualizarSomSerras(Player player) {
		float maiorVolume = 0f;
		boolean algumaSerraAtiva = false;

		Rectangle tela = areaVisivelParaSom();

		for (construcao.SerraCircular serra : serras) {
			float desligamento = serra.getFatorSom();

			if (desligamento <= 0f) {
				continue;
			}

			algumaSerraAtiva = true;

			float volume = volumeMaquina(player, serra, tela) * desligamento;

			maiorVolume = Math.max(maiorVolume, volume);
		}

		audios.Audio.ajustarVolumeSerra(maiorVolume);

		if (!algumaSerraAtiva) {
			audios.Audio.pararSerraCircular();
		}
	}

	private Rectangle areaVisivelParaSom() {
		return new Rectangle((int) Math.floor(cameraRenderX), (int) Math.floor(cameraRenderY),
				(int) Math.ceil(Game.CANVASWIDTH / getZoom()) + 1, (int) Math.ceil(Game.CANVASHEIGHT / getZoom()) + 1);
	}

	private static float volumeMaquina(Player jogador, objetos.Objeto maquina, Rectangle tela) {
		Rectangle corpo = new Rectangle(maquina.getX(), maquina.getY(), maquina.getWidth(), maquina.getHeight());
		if (!tela.intersects(corpo)) return 0f;
		double x = jogador.getX() + jogador.getWidth() / 2.0;
		double y = jogador.getY() + jogador.getHeight() / 2.0;
		double distancia = Math.hypot(x - corpo.getCenterX(), y - corpo.getCenterY());
		double proximidade = Math.clamp((350 - distancia) / (350 - 100), 0.0, 1.0);
		return 0.07f * (float) (proximidade * proximidade * (3 - 2 * proximidade));
	}

	public void atualizarSomFornalhas(Player player) {
		float maiorVolume = 0f;
		double jogadorX = player.getX() + player.getWidth() / 2.0;
		double jogadorY = player.getY() + player.getHeight() / 2.0;
		java.awt.Rectangle tela = new java.awt.Rectangle((int) Math.floor(cameraRenderX),
				(int) Math.floor(cameraRenderY), (int) Math.ceil(main.Game.CANVASWIDTH / getZoom()) + 1,
				(int) Math.ceil(main.Game.CANVASHEIGHT / getZoom()) + 1);

		for (construcao.Fornalha fornalha : fornalhas) {
			if (!fornalha.estaAcesa() || fornalha.estaDestruido() || fornalha.estaQuebrando())
				continue;
			java.awt.Rectangle corpo = new java.awt.Rectangle(fornalha.getX(), fornalha.getY(), fornalha.getWidth(),
					fornalha.getHeight());
			if (!tela.intersects(corpo))
				continue;
			double distancia = Math.hypot(jogadorX - corpo.getCenterX(), jogadorY - corpo.getCenterY());
			// Mesmos limites e curva suave usados pela serra circular.
			double proximidade = Math.max(0.0, Math.min(1.0, (350.0 - distancia) / 250.0));
			proximidade = proximidade * proximidade * (3.0 - 2.0 * proximidade);
			maiorVolume = Math.max(maiorVolume, 0.07f * (float) proximidade);
		}
		audios.Audio.atualizarSomFornalhas(maiorVolume);
	}

	public java.awt.Point getCentroPlayerNaTela(Player player) {
		double x = main.Game.getJogadorVisualX(player) + 8 * main.Game.WORLD_SCALE;
		double y = main.Game.getJogadorVisualY(player) + 16 * main.Game.WORLD_SCALE;
		return new java.awt.Point((int) Math.round((x - cameraRenderX) * getZoom()),
				(int) Math.round((y - cameraRenderY) * getZoom()));
	}

	public abstract void tick();

	// RENDERIZA A CENA
	public abstract void render(Graphics g);

	public boolean renderizarMapaInventario(Graphics g, Rectangle area) { return false; }

	public void renderizarInterface(Graphics g) {
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g;
		desenho.translate(cameraRenderX, cameraRenderY);
		desenho.scale(1.0 / getZoom(), 1.0 / getZoom());

		renderizarIndicadores(g);
		main.Game.cicloDiaNoite.renderEscuridao(g, getCentroPlayerNaTela(main.Game.player), this, main.Game.player);
	}

	protected void renderizarIndicadores(Graphics g) {
		for (var triturador : trituradores) desenharIndicador(g, triturador, triturador::renderIndicador);

		for (var porta : portasInteriores) desenharIndicador(g, porta, porta::renderIndicador);
        for (var bloco : plataformasTiles) desenharIndicador(g, bloco, bloco::renderIndicador);
        for (MesaMarceneiro objeto : bancadasMarceneiro) {
			desenharIndicador(g, objeto, objeto::renderIndicador);
		}

		for (construcao.MesaFerreiro mesa : mesasFerreiro) {
			desenharIndicador(g, mesa, mesa::renderIndicador);
		}
		for (construcao.Fornalha fornalha : fornalhas) {
			desenharIndicador(g, fornalha, fornalha::renderIndicador);
		}

		for (construcao.MesaEstudos objeto : mesasEstudos)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.Escada objeto : escadas)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.Longarina objeto : longarinas)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.Bau objeto : baus)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.SerraCircular objeto : serras)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.ProjetoCarroca objeto : projetosCarroca)
			desenharIndicador(g, objeto, objeto::renderIndicador);
		for (construcao.CasaDeMadeiraRustica objeto : casas)
			desenharIndicador(g, objeto, objeto::renderIndicador);

		for (MoverConstrucao objeto : construcoesDesmontagem()) {
			if ((objeto instanceof veiculos.Carroca || objeto instanceof objetos.Amolador)
					&& objeto.estaMarcadoParaDesmontar()) {

				desenharIndicador(g, objeto, objeto::renderIndicadorDesmontagem);
			}
		}
	}

	private void desenharIndicador(Graphics g, objetos.Objeto objeto, java.util.function.Consumer<Graphics> conteudo) {
		double centro = objeto.getX() + objeto.getWidth() / 2.0;
		double dx = (centro - cameraRenderX) * getZoom() - centro;
		double dy = (objeto.getY() - cameraRenderY) * getZoom() - objeto.getY();
		java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
		try {
			desenho.translate(main.Game.alinharPixelDaTela(dx), main.Game.alinharPixelDaTela(dy));
			if (objeto instanceof MoverConstrucao construcao && construcao.estaMarcadoParaDesmontar()) {

				construcao.renderIndicadorDesmontagem(desenho);

			} else {
				conteudo.accept(desenho);
			}
		} finally {
			desenho.dispose();
		}

	}

	void salvarEstadoLocal(save.DadosSave dados) {
		var nado = nadoParaSave();
		if (nado != null && nado.ativo()) dados.decimal("jogador.profundidade", nado.profundidade());
	}

	void restaurarEstadoLocal(save.DadosSave dados) {
		var nado = nadoParaSave();
		if (nado != null && dados.contem("jogador.profundidade"))
			nado.restaurarProfundidade(dados.decimal("jogador.profundidade"));
	}

	NadoCosteiro nadoParaSave() { return null; }

	void registrarInterioresSave(String id, java.util.Map<String, Scene> cenas) {
		for (int i = 0; i < casas.size(); i++)
			registrarInteriorSave(id + ".casas." + i + ".interior", casas.get(i).getInteriorExistente(), cenas);
		for (int i = 0; i < portasInteriores.size(); i++)
			registrarInteriorSave(id + ".portasInteriores." + i + ".interior",
					portasInteriores.get(i).getInteriorExistente(), cenas);
	}

	static void registrarInteriorSave(String id, Scene interior, java.util.Map<String, Scene> cenas) {
		if (interior == null) return;
		cenas.put(id, interior);
		interior.registrarInterioresSave(id, cenas);
	}

	public Hotbar getHotbarSave() {
		return hotbar;
	}

	// CAPTURA TODAS AS CONSTRUÇÕES E OS ITENS SOLTOS DESTA CENA.
	public void salvarEstadoMundo(save.DadosSave d, String c) {
        save.ObjetosSave.salvarLista(d, c + ".portasInteriores", portasInteriores);
        save.ObjetosSave.salvarLista(d, c + ".plataformasTiles", plataformasTiles);
		save.ObjetosSave.salvarLista(d, c + ".bancadasMarceneiro", bancadasMarceneiro);
		save.ObjetosSave.salvarLista(d, c + ".mesasEstudos", mesasEstudos);
		save.ObjetosSave.salvarLista(d, c + ".baus", baus);
		save.ObjetosSave.salvarLista(d, c + ".escadas", escadas);
		save.ObjetosSave.salvarLista(d, c + ".longarinas", longarinas);
		save.ObjetosSave.salvarLista(d, c + ".serras", serras);
		save.ObjetosSave.salvarLista(d, c + ".projetosCarroca", projetosCarroca);
		save.ObjetosSave.salvarLista(d, c + ".casas", casas);
		save.ObjetosSave.salvarLista(d, c + ".mesasFerreiro", mesasFerreiro);
		save.ObjetosSave.salvarLista(d, c + ".fornalhas", fornalhas);
		save.ObjetosSave.salvarLista(d, c + ".trituradores", trituradores);
		coletorItens.salvarEstado(d, c + ".itens");
	}

	// PREPARA TODAS AS LISTAS ANTES DE SUBSTITUIR A CENA ATUAL.
	public Runnable prepararEstadoMundo(save.DadosSave d, String c, save.ContextoMundo contexto) {
        var novasPortas = d.contem(c + ".portasInteriores.quantidade")
            ? save.ObjetosSave.lerLista(d,c + ".portasInteriores",construcao.PortaInterior.class,this,contexto,10000)
            : new ArrayList<construcao.PortaInterior>();
        if (novasPortas.stream().filter(construcao.PortaInterior::ehSaida).count() > 1)
            throw new IllegalArgumentException("Interior com saídas duplicadas.");
        var novosTiles = d.contem(c + ".plataformasTiles.quantidade")
                ? save.ObjetosSave.lerLista(d, c + ".plataformasTiles", plataformaTiles.PlataformaTiles.class, this, contexto, 10000)
                : new ArrayList<plataformaTiles.PlataformaTiles>();
		java.util.List<construcao.Bau> novos_baus = save.ObjetosSave.lerLista(d, c + ".baus", construcao.Bau.class,
				this, contexto, 10000);
		java.util.List<construcao.Escada> novos_escadas = save.ObjetosSave.lerLista(d, c + ".escadas",
				construcao.Escada.class, this, contexto, 10000);
		java.util.List<construcao.Longarina> novos_longarinas = save.ObjetosSave.lerLista(d, c + ".longarinas",
				construcao.Longarina.class, this, contexto, 10000);
		java.util.List<construcao.SerraCircular> novos_serras = save.ObjetosSave.lerLista(d, c + ".serras",
				construcao.SerraCircular.class, this, contexto, 10000);
		java.util.List<construcao.ProjetoCarroca> novos_projetosCarroca = save.ObjetosSave.lerLista(d,
				c + ".projetosCarroca", construcao.ProjetoCarroca.class, this, contexto, 10000);
		java.util.List<construcao.CasaDeMadeiraRustica> novos_casas = save.ObjetosSave.lerLista(d, c + ".casas",
				construcao.CasaDeMadeiraRustica.class, this, contexto, 10000);
		java.util.List<construcao.MesaEstudos> novasMesas = d.contem(c + ".mesasEstudos.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".mesasEstudos", construcao.MesaEstudos.class, this, contexto, 10000)
				: new java.util.ArrayList<>();
		java.util.List<MesaMarceneiro> novasBancadas = d.contem(c + ".bancadasMarceneiro.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".bancadasMarceneiro", MesaMarceneiro.class, this, contexto, 10000)
				: new java.util.ArrayList<>();
		Runnable itensNovos = coletorItens.prepararEstado(d, c + ".itens");
		List<construcao.MesaFerreiro> novasMesasFerreiro = d.contem(c + ".mesasFerreiro.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".mesasFerreiro", construcao.MesaFerreiro.class, this, contexto,
						10000)
				: new ArrayList<>();

		List<construcao.Fornalha> novasFornalhas = d.contem(c + ".fornalhas.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".fornalhas", construcao.Fornalha.class, this, contexto, 10000)
				: new ArrayList<>();
		var novosTrituradores = d.contem(c + ".trituradores.quantidade")
				? save.ObjetosSave.lerLista(d, c + ".trituradores", construcao.Triturador.class, this, contexto, 10000)
				: java.util.List.<construcao.Triturador>of();
		return () -> {
            portasInteriores.clear(); portasInteriores.addAll(novasPortas);
            plataformasTiles.clear();
            plataformasTiles.addAll(novosTiles);
			baus.clear();
			baus.addAll(novos_baus);
			mesasEstudos.clear();
			mesasEstudos.addAll(novasMesas);
			bancadasMarceneiro.clear();
			bancadasMarceneiro.addAll(novasBancadas);
			escadas.clear();
			escadas.addAll(novos_escadas);
			longarinas.clear();
			longarinas.addAll(novos_longarinas);
			serras.clear();
			serras.addAll(novos_serras);
			projetosCarroca.clear();
			projetosCarroca.addAll(novos_projetosCarroca);
			casas.clear();
			casas.addAll(novos_casas);
			itensNovos.run();
			for (var longarina : longarinas) longarina.devolverBarrotesLegados(coletorItens);
			pedidosSerra.clear();
			fagulhas.clear();
			depositoTroncosAtual = null;
			guardandoTroncos = false;
			mesasFerreiro.clear();
			mesasFerreiro.addAll(novasMesasFerreiro);
			fornalhas.clear();
			fornalhas.addAll(novasFornalhas);
			trituradores.clear();
			trituradores.addAll(novosTrituradores);
		};
	}

	public java.awt.Point getCabecaPlayerNaTela(Player player) {
		double x = main.Game.getJogadorVisualX(player) + 8 * main.Game.WORLD_SCALE;
		double y = main.Game.getJogadorVisualY(player);

		return new java.awt.Point((int) Math.round((x - cameraRenderX) * getZoom()),
				(int) Math.round((y - cameraRenderY) * getZoom()));
	}

}
