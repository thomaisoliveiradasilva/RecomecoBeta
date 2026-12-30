package construcao;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import audios.Audio;
import entidades.Player;
import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;
import objetos.arvores.ArvoreQuadrada;

public class Longarina extends MoverConstrucao {
	public static final int RECEITA_CONSTRUTOR = 1;
	public static final int LINHAS_NECESSARIAS = 4;
	public static final int TABUAS_NECESSARIAS = 2;
	public static final int GOLPES_NECESSARIOS = 10;
	public static final int CAPACIDADE = 28;
	private static final int TRONCOS_POR_CAMADA = 7;// ORGANIZA A CARGA EM SETE TRONCOS POR CAMADA.
	private static final int ESPACO_ENTRE_TRONCOS = 6; // DISTÂNCIA ENTRE AS PONTAS, EM PIXELS DO SPRITE.
	public static final int LARGURA = (int) (80 * Game.WORLD_SCALE);
	public static final int ALTURA = (int) (60 * Game.WORLD_SCALE);

	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	// FUNDO DO INDICADOR DE MATERIAL E FERRAMENTA.
	// USA O SLOT MARROM COMO FUNDO COMPLETO DO INDICADOR.
	private static final int DESLOCAMENTO_INDICADOR_Y = 8;
	private static final BufferedImage PROJETO = FOLHA.getSprite(0, 320, 80, 64);
	private static final BufferedImage CONCLUIDA = FOLHA.getSprite(0, 384, 80, 64);
    private static final Rectangle[] APOIOS_LOCAIS = criarApoiosLocais();

	public enum Estado {
		RECEBENDO_MATERIAL, CONSTRUINDO, PRONTA
	}
 
	private Estado estado = Estado.RECEBENDO_MATERIAL;
	private int linhasRecebidas;
	private int tabuasRecebidas;
	private int troncosDaReceitaAnterior;
	private int golpesRecebidos;
	private final List<Objeto> troncos = new ArrayList<>();

	// CONSTRUTOR
	public static BufferedImage getPrevia() {
        return CONCLUIDA;
    }

    public Longarina(int x, int y) {
		super(x, y, LARGURA, ALTURA, PROJETO);
	}

	@Override
	protected void aposMover(int dx, int dy) {
	    for (var tronco : troncos) {
	        tronco.setX(tronco.getX() + dx);
	        tronco.setY(tronco.getY() + dy);
	    }
	}
	
	private boolean doLenhador;

    public static Longarina criarDoLenhador(int x,int y) {
        Longarina l=criarProntaParaTeste(x,y);
        l.doLenhador=true;
        return l;
    }

    public boolean doLenhador() { return doLenhador; }

    @Override public String impedimentoMovimento() {
        return doLenhador ? "Esta longarina pertence ao lenhador." : super.impedimentoMovimento();
    }

    @Override public void marcarParaDesmontar() {
        if(!doLenhador) super.marcarParaDesmontar();
    }

	public static Longarina criarProntaParaTeste(int x, int y) {
		Longarina longarina = new Longarina(x, y);

		// PREENCHE OS CONTADORES DA CONSTRUÇÃO.
		longarina.linhasRecebidas = LINHAS_NECESSARIAS;
		longarina.tabuasRecebidas = TABUAS_NECESSARIAS;
		longarina.golpesRecebidos = GOLPES_NECESSARIOS;

		// LIBERA O ARMAZENAMENTO E MOSTRA A ARTE CONCLUÍDA.
		longarina.estado = Estado.PRONTA;
		longarina.sprite = CONCLUIDA;

		return longarina;
	}

	public Estado getEstado() {
		return estado;
	}

	public int getMateriaisRecebidos() {
		return linhasRecebidas + tabuasRecebidas;
	}

	public int getTroncosDaReceitaAnterior() {
		return troncosDaReceitaAnterior;
	}

	public int getGolpesRecebidos() {
		return golpesRecebidos;
	}

	public int getQuantidadeTroncos() {
		return objetos.PilhaMadeira.contarTroncos(troncos);
	}

	public boolean cabeCarga(Objeto carga) {
        if(doLenhador && (!(carga instanceof ArvoreQuadrada) || Game.inventoryMenuAtivo==null
                || !Game.inventoryMenuAtivo.getInventory().jornada().pedeTronco()))return false;
        return objetos.PilhaMadeira.cabe(troncos, carga, TRONCOS_POR_CAMADA, (int) (64 * Game.WORLD_SCALE));
    }

    public boolean temEspacoParaCarga() {
        return cabeCarga(new objetos.PecaMadeira(0, 0, items.TipoItem.TABUA));
    }

    public int getQuantidadeCargas() { return troncos.size(); }

    public void devolverBarrotesLegados(ColetorItens coletor) {
        troncos.removeIf(carga -> coletor.recuperarBarroteLegado(carga, getX(), getY()));
    }

	public boolean estaPronta() {
		return estado == Estado.PRONTA;
	}

    // Mede os apoios na mesma imagem e escala usadas para desenhar a longarina.
    private static Rectangle[] criarApoiosLocais() {
        BufferedImage imagem = new BufferedImage(LARGURA, ALTURA, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D desenho = imagem.createGraphics();
        try {
            desenho.drawImage(CONCLUIDA, 0, 0, LARGURA, ALTURA, null);
        } finally { desenho.dispose(); }
        List<Rectangle> apoios = new ArrayList<>();
        int inicioColuna = -1;
        for (int x = 0; x <= LARGURA; x++) {
            boolean coluna = x < LARGURA && (imagem.getRGB(x, 0) >>> 24) >= 128;
            if (coluna && inicioColuna < 0) inicioColuna = x;
            if (!coluna && inicioColuna >= 0) {
                apoios.add(new Rectangle(inicioColuna, 0, x - inicioColuna, 1));
                inicioColuna = -1;
            }
        }
        boolean naTravessa = false;
        for (int y = 1; y < ALTURA; y++) {
            int opacos = 0;
            for (int x = 0; x < LARGURA; x++)
                if ((imagem.getRGB(x, y) >>> 24) >= 128) opacos++;
            boolean travessa = opacos >= LARGURA * 0.9;
            if (travessa && !naTravessa) apoios.add(new Rectangle(0, y, LARGURA, 1));
            naTravessa = travessa;
        }
        return apoios.toArray(Rectangle[]::new);
    }

    public Rectangle[] getApoiosJogador() {
        if (!estaPronta() || estaDestruido() || estaQuebrando()) return new Rectangle[0];
        Rectangle[] apoios = new Rectangle[APOIOS_LOCAIS.length];
        for (int i = 0; i < apoios.length; i++) {
            Rectangle apoio = APOIOS_LOCAIS[i];
            apoios[i] = new Rectangle(getX() + apoio.x, getY() + apoio.y, apoio.width, apoio.height);
        }
        return apoios;
    }
	public void receberMateriais(ColetorItens coletor) {
		if (!podeReceberMateriais()) return;
		if (troncosDaReceitaAnterior > 0) {
			var devolucao = new items.ItemColetavel(getX() + getWidth() / 2, getY() + getHeight() - 12,
					new ItemStack(TipoItem.MADEIRA, troncosDaReceitaAnterior));
			devolucao.bloquearEntregaAutomatica();
			coletor.adicionar(devolucao);
			troncosDaReceitaAnterior = 0;
		}

		TipoItem material = materialDaEtapa();
		int recebidos = coletor.entregarMateriais(getHitbox(), material, getQuantidadeFaltante(material));
		if (recebidos > 0) confirmarEntrega(material, recebidos);
	}

	public boolean receberPecaMadeira(objetos.PecaMadeira peca) {
		if (!podeReceberMateriais() || peca.getTipo() != materialDaEtapa() || !peca.estaApoiada()
				|| getQuantidadeFaltante(peca.getTipo()) == 0 || !getHitbox().intersects(peca.getHitbox())) return false;
		confirmarEntrega(peca.getTipo(), 1);
		return true;
	}

	private boolean podeReceberMateriais() {
		return estado == Estado.RECEBENDO_MATERIAL && !estaDestruido() && !estaQuebrando()
				&& !estaMarcadoParaDesmontar();
	}

	private boolean temTodosMateriais() {
		return linhasRecebidas == LINHAS_NECESSARIAS && tabuasRecebidas == TABUAS_NECESSARIAS;
	}

	private TipoItem materialDaEtapa() {
		return linhasRecebidas < LINHAS_NECESSARIAS ? TipoItem.LINHA : TipoItem.TABUA;
	}

	private void confirmarEntrega(TipoItem material, int quantidade) {
		if (material == TipoItem.LINHA) linhasRecebidas += quantidade;
		else tabuasRecebidas += quantidade;
		Audio.tocarConfirmarMaterial();
		if (temTodosMateriais()) estado = Estado.CONSTRUINDO;
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		return estado == Estado.CONSTRUINDO && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta))
			return false;
		golpesRecebidos++;
		iniciarTremor();
		Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
		if (golpesRecebidos == GOLPES_NECESSARIOS) {
			estado = Estado.PRONTA;
			sprite = CONCLUIDA;
			Audio.tocarConstrucaoConcluida();
		}
		return true;
	}

	// CALCULA A POSIÇÃO DE CADA TRONCO NA PILHA.
	private java.awt.Point getPosicaoTronco(int indice) {
		return objetos.PilhaMadeira.posicao(troncos, indice, TRONCOS_POR_CAMADA,
				(int) (ESPACO_ENTRE_TRONCOS * Game.WORLD_SCALE), getX(), LARGURA,
				getY() + ALTURA - (int) (4 * Game.WORLD_SCALE));
	}

	// Troncos grandes do ombro são guardados como objetos, sem virar itens
	// pequenos.
	public boolean guardarTronco(ArvoreQuadrada tronco) {
		return guardarCarga(tronco);
	}

	public boolean guardarCarga(Objeto tronco) {
		if (!estaPronta() || !objetos.PilhaMadeira.aceita(tronco) || !cabeCarga(tronco)
				|| troncos.contains(tronco))
			return false;
		tronco.vy = 0;
		if(!doLenhador || !world.Rota.ativa())troncos.add(tronco);
		return true;
	}

	// ENTREGA UM TRONCO DO TOPO DA PILHA AO JOGADOR.
	public ArvoreQuadrada entregarTronco(Player jogador) {
		if (troncos.isEmpty() || !(troncos.get(troncos.size() - 1) instanceof ArvoreQuadrada)) return null;
		return (ArvoreQuadrada) entregarCarga(jogador);
	}

	public Objeto entregarCarga(Player jogador) {
        if(doLenhador)return null;
		if (!estaPronta() || troncos.isEmpty()) {
			return null;
		}

		int ultimo = troncos.size() - 1;
		Objeto tronco = troncos.get(ultimo);

		java.awt.Point posicao = getPosicaoTronco(ultimo);

		// GUARDA A POSIÇÃO ANTERIOR CASO O JOGADOR NÃO POSSA PEGAR.
		int antigoX = tronco.getX();
		int antigoY = tronco.getY();

		tronco.setX(posicao.x);
		tronco.setY(posicao.y);

		if (!jogador.iniciarPegarCargaOmbro(tronco)) {
			tronco.setX(antigoX);
			tronco.setY(antigoY);
			return null;
		}

		// REMOVE DA CARGA SOMENTE QUANDO A PEGADA COMEÇAR.
		troncos.remove(ultimo);
		tronco.vy = 0;

		return tronco;
	}

	// INFORMA SE EXISTE MATÉRIA-PRIMA DISPONÍVEL PARA A SERRA.
	public boolean temTroncoParaCorte() {
		return !doLenhador && estaPronta() && getQuantidadeTroncos() > 0;
	}

	// REMOVE UMA UNIDADE QUANDO A SERRA CONFIRMAR O CONSUMO DO TRONCO.
	public ArvoreQuadrada consumirTroncoParaCorte() {
		if (!temTroncoParaCorte()) {
			return null;
		}

		for (int i = troncos.size() - 1; i >= 0; i--) {
			if (troncos.get(i) instanceof ArvoreQuadrada bruto) {
				troncos.remove(i);
				return bruto;
			}
		}
		return null;
	}

	@Override
	public void render(Graphics g) {
		Graphics desenho = g.create();

		try {
			desenho.translate(getDeslocamentoTremor(), 0);

        java.awt.Point[] posicoes = objetos.PilhaMadeira.organizar(troncos, TRONCOS_POR_CAMADA,
                (int) (ESPACO_ENTRE_TRONCOS * Game.WORLD_SCALE), getX(), LARGURA, getY() + ALTURA - (int) (4 * Game.WORLD_SCALE));
        for (int indice : objetos.PilhaMadeira.ordemDesenho(posicoes)) {
            Objeto tronco = troncos.get(indice);

					java.awt.Point posicao = posicoes[indice];

					Graphics carga = desenho.create();

					try {
						// MOVE SOMENTE O DESENHO DO TRONCO.
						carga.translate(posicao.x - tronco.getX(), posicao.y - tronco.getY());

						tronco.render(carga);
					} finally {
						carga.dispose();
					}
				}
			

			// DESENHA A DEPOIS DA CARGA PARA NÃO ESCONDER OS TRONCOS.
			desenho.drawImage(sprite, getX(), getY(), LARGURA, ALTURA, null);

		} finally {
			desenho.dispose();
		}

		
	}

	// MOSTRA O MATERIAL OU A FERRAMENTA NECESSÁRIA PARA A CONSTRUÇÃO.
	public void renderIndicador(Graphics g) {

		// ESCONDE O INDICADOR QUANDO A LONGARINA ESTIVER PRONTA.
		if (estaPronta()) {
			return;
		}

		TipoItem icone;
		String texto;

		if (estado == Estado.RECEBENDO_MATERIAL) {
			icone = materialDaEtapa();
			texto = icone == TipoItem.LINHA ? linhasRecebidas + "/" + LINHAS_NECESSARIAS
					: tabuasRecebidas + "/" + TABUAS_NECESSARIAS;
		} else {
			icone = TipoItem.MARRETA;
			texto = golpesRecebidos + "/" + GOLPES_NECESSARIOS;
		}

		int iy = getY() - 32;

		Graphics desenho = g.create();

		try {
			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			BufferedImage imagem = icone.getSprite();
			int espaco = 6;
			int largura = imagem.getWidth() + espaco + desenho.getFontMetrics().stringWidth(texto);
			int ix = getX() + (getWidth() - largura) / 2;
			desenho.drawImage(imagem, ix, iy + 13 - imagem.getHeight() / 2, null);
			int textoX = ix + imagem.getWidth() + espaco;

			// SOMBRA PARA FACILITAR A LEITURA.
			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, textoX + 1, iy + 21);

			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, textoX, iy + 20);

		} finally {
			desenho.dispose();
		}
	}

	public Rectangle getAreaInteracao() {
		return getHitbox();
	}

	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
		return switch (tipo) {
			case LINHA -> LINHAS_NECESSARIAS - linhasRecebidas;
			case TABUA -> TABUAS_NECESSARIAS - tabuasRecebidas;
			default -> -1;
		};
	}



    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);
        if(doLenhador)d.logico(c+".doLenhador",true);

        d.texto(c + ".estado", estado.name());
        d.inteiro(c + ".linhasRecebidas", linhasRecebidas);
        d.inteiro(c + ".tabuasRecebidas", tabuasRecebidas);
        d.inteiro(c + ".troncosDaReceitaAnterior", troncosDaReceitaAnterior);
        d.inteiro(c + ".golpesRecebidos", golpesRecebidos);
        save.ObjetosSave.salvarLista(d, c + ".troncos", troncos);
    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);
        doLenhador=d.contem(c+".doLenhador") && d.logico(c+".doLenhador");

        estado = Estado.valueOf(d.texto(c + ".estado"));
        golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, GOLPES_NECESSARIOS);
        if (d.contem(c + ".linhasRecebidas")) {
            linhasRecebidas = d.intervalo(c + ".linhasRecebidas", 0, LINHAS_NECESSARIAS);
            tabuasRecebidas = d.intervalo(c + ".tabuasRecebidas", 0, TABUAS_NECESSARIAS);
            troncosDaReceitaAnterior = d.intervalo(c + ".troncosDaReceitaAnterior", 0, 30);
        } else {
            int custoAnterior = custoMaterial(TipoItem.MADEIRA, 30);
            int troncosRecebidos = d.intervalo(c + ".materiaisRecebidos", 0, custoAnterior);
            save.ObjetosSave.validarConstrucao(estado.name(), troncosRecebidos == custoAnterior,
                    golpesRecebidos, GOLPES_NECESSARIOS);
            if (estado == Estado.RECEBENDO_MATERIAL) {
                troncosDaReceitaAnterior = troncosRecebidos;
            } else {
                linhasRecebidas = LINHAS_NECESSARIAS;
                tabuasRecebidas = TABUAS_NECESSARIAS;
            }
        }
        save.ObjetosSave.validarConstrucao(estado.name(), temTodosMateriais(), golpesRecebidos, GOLPES_NECESSARIOS);
        troncos.clear();
        troncos.addAll(save.ObjetosSave.lerLista(d, c + ".troncos", Objeto.class, cena, contexto, TRONCOS_POR_CAMADA * (64 / 5)));
        for (Objeto tronco : troncos) if (!objetos.PilhaMadeira.aceita(tronco))
            throw new IllegalArgumentException("Carga de longarina inválida.");
        if (!estaPronta() && !troncos.isEmpty()) throw new IllegalArgumentException("Longarina incompleta com carga.");
        sprite = estaPronta() ? CONCLUIDA : PROJETO;
    }

}
