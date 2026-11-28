package construcao;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;

public class SerraCircular extends MoverConstrucao {
    @Override
    protected java.awt.Rectangle getAreaVisualDesmontagem() {
        int alturaVisual = estaPronta() ? (int) (24 * Game.WORLD_SCALE) : ALTURA;
        return new java.awt.Rectangle(getX(), getY(), LARGURA, alturaVisual);
    }

	public static final int RECEITA_CONSTRUTOR = 2;
	public static final int LARGURA = (int) (48 * Game.WORLD_SCALE);
	public static final int ALTURA = (int) (25 * Game.WORLD_SCALE);

	public static final int MATERIAL_NECESSARIO = 50;
	public static final int GOLPES_NECESSARIOS = 20;
	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	private static final BufferedImage PROJETO = FOLHA.getSprite(80, 359, 48, 25);
	private static final BufferedImage CONCLUIDA = FOLHA.getSprite(80, 423, 48, 25);
	private static final Spritsheet FOLHA_ANIMACAO = new Spritsheet("/res/Maquinas/serraCircular.png");
	private static final BufferedImage[] FRAMES_SERRA = carregarFramesSerra();

	private int frameSerra;
	private int tempoFrameSerra;

	private int tempoParaPararSom; // 60 ATUALIZAÇÕES CORRESPONDEM A UM SEGUNDO DE JOGO.
	private static final int TEMPO_DESLIGAMENTO = 140;
	private volatile boolean motorQueimado;
	private volatile TipoItem motorInstalado = TipoItem.MOTOR_SERRA;
	private int progressoMotor;

	public enum Estado {
		RECEBENDO_MATERIAL, CONSTRUINDO, PRONTA
	}

	private Estado estado = Estado.RECEBENDO_MATERIAL;
	private int troncosRecebidos;
	private int madeirasRecebidas;
	private int golpesRecebidos;
	// GUARDA OS PRODUTOS NA ORDEM EM QUE SERÃO FABRICADOS.
	private final java.util.ArrayDeque<TipoItem> filaProducao = new java.util.ArrayDeque<>();

	private static BufferedImage[] carregarFramesSerra() {
		BufferedImage[] frames = new BufferedImage[11];

		for (int i = 0; i < frames.length; i++) {
			frames[i] = FOLHA_ANIMACAO.getSprite(i * 48, 0, 48, 24);
		}

		return frames;
	}

	// CONTA AS PASSAGENS DO TRONCO DA RECEITA ATUAL.
	private int passagemTronco;

	// IDENTIFICA A TROCA DE RECEITA PARA RECOMEÇAR COM UM TRONCO INTEIRO.
	private TipoItem produtoPassagem;
	
	// SOMENTE UMA PEÇA É PROCESSADA POR VEZ.
	private AnimacaoCorte corteAtual;

	public static BufferedImage getPrevia() {
        return CONCLUIDA;
    }

    public SerraCircular(int x, int y) {
		super(x, y, LARGURA, ALTURA, PROJETO);
		configurarHitbox(0, 0, LARGURA, ALTURA);
	}
	
	@Override
	public String impedimentoMovimento() {
	    String aviso = super.impedimentoMovimento();

	    if (!aviso.isEmpty()) {
	        return aviso;
	    }

	    if (motorOperacional() && (corteAtual != null || !filaProducao.isEmpty())) {
	        return "Espere a serra terminar a produção.";
	    }

	    return "";
	}

	// CRIA UMA SERRA JÁ CONCLUÍDA PARA TESTES DO MENU.
	public static SerraCircular criarProntaParaTeste(int x, int y) {

		// CRIA A SERRA COM A POSIÇÃO E A HITBOX NORMAIS.
		SerraCircular serra = new SerraCircular(x, y);

		// PREENCHE OS CONTADORES PARA MANTER O ESTADO COERENTE.
		serra.troncosRecebidos = MATERIAL_NECESSARIO;
		serra.madeirasRecebidas = MATERIAL_NECESSARIO;
		serra.golpesRecebidos = GOLPES_NECESSARIOS;

		// LIBERA A UTILIZAÇÃO E MOSTRA O SPRITE CONCLUÍDO.
		serra.estado = Estado.PRONTA;
		serra.sprite = CONCLUIDA;

		return serra;
	}

	public Estado getEstado() {
		return estado;
	}

	public boolean estaPronta() {
		return estado == Estado.PRONTA;
	}

	public boolean motorQueimado() {
		return motorQueimado;
	}

	public TipoItem getMotorInstalado() {
		return motorInstalado;
	}

	public boolean motorOperacional() {
		return motorInstalado != null && !motorQueimado;
	}

	public int getPotenciaMotor() {
		return switch (motorInstalado) {
			case null -> 0;
			case MOTOR_SERRA_REFORCADO -> 150;
			case MOTOR_SERRA_INDUSTRIAL -> 200;
			default -> 100;
		};
	}

	public synchronized void atualizarExposicaoChuva(boolean naChuva) {
		if (!naChuva || !estaPronta() || estaDestruido() || !motorOperacional()) return;
		motorQueimado = true;
		tempoParaPararSom = 0;
		frameSerra = tempoFrameSerra = 0;
	}

	public synchronized boolean trocarMotor(inventario.Inventory inventario, boolean naChuva) {
		if (motorOperacional() || !podeTrocarMotor(naChuva)) return false;
		if (!inventario.consumirMateriais(new ItemStack[] { new ItemStack(TipoItem.MOTOR_SERRA, 1) }))
			return false;
		motorInstalado = TipoItem.MOTOR_SERRA;
		motorQueimado = false;
		return true;
	}

	public synchronized boolean trocarMotor(inventario.Hotbar hotbar, int slot, boolean naChuva) {
		if (!podeTrocarMotor(naChuva) || slot <= 0 || slot >= inventario.Hotbar.TOTAL_SLOTS) return false;
		ItemStack pilha = hotbar.getItem(slot);
		if (pilha == null || !pilha.getTipo().ehMotorDaSerra()) return false;
		TipoItem novoMotor = pilha.getTipo();
		if (!motorOperacional()) {
			hotbar.retirarDoSlot(slot, novoMotor, 1);
		} else if (novoMotor == motorInstalado) {
			return false;
		} else if (pilha.getQuantidade() == 1) {
			hotbar.setItem(slot, new ItemStack(motorInstalado, 1));
		} else {
			if (!hotbar.receberColeta(new ItemStack(motorInstalado, 1))) return false;
			hotbar.retirarDoSlot(slot, novoMotor, 1);
		}
		motorInstalado = novoMotor;
		motorQueimado = false;
		return true;
	}

	private boolean podeTrocarMotor(boolean naChuva) {
		return !naChuva && podeAcessarMotor();
	}

	private boolean podeAcessarMotor() {
		return estaPronta() && !estaDestruido() && !estaQuebrando()
				&& !estaMarcadoParaDesmontar();
	}

	public synchronized boolean retirarMotor(inventario.Hotbar hotbar) {
		if (!podeAcessarMotor() || motorInstalado == null) return false;
		if (!motorQueimado && !hotbar.receberColeta(motorInstalado)) return false;
		motorInstalado = null;
		motorQueimado = false;
		tempoParaPararSom = 0;
		frameSerra = tempoFrameSerra = 0;
		return true;
	}

	public synchronized boolean instalarMotorDoCursor(TipoItem novo, boolean naChuva,
			java.util.function.Predicate<TipoItem> guardarAnterior) {
		if (!novo.ehMotorDaSerra() || !podeTrocarMotor(naChuva)) return false;
		if (motorOperacional() && (novo == motorInstalado || !guardarAnterior.test(motorInstalado))) return false;
		motorInstalado = novo;
		motorQueimado = false;
		return true;
	}

	@Override
	protected void aposMover(int dx, int dy) {
		if (corteAtual != null) corteAtual.moverComSerra(dx, dy);
	}

	public int getTroncosRecebidos() {
		return troncosRecebidos;
	}

	public int getMadeirasRecebidas() {
		return madeirasRecebidas;
	}

	public int getGolpesRecebidos() {
		return golpesRecebidos;
	}

	// ADICIONA AS PEÇAS SEM SOLTÁ-LAS IMEDIATAMENTE NO CENÁRIO.
	public void enfileirarProduto(TipoItem produto, int quantidade) {

		if (!estaPronta() || !motorOperacional() || produto == null || quantidade <= 0) {
			return;
		}

		for (int i = 0; i < quantidade; i++) {
			filaProducao.addLast(produto);
		}
	}

	public void atualizarProducao(
	        ColetorItens coletor,
	        int larguraCenario) {

	    atualizarProducao(coletor, larguraCenario, true);
	}

	public void atualizarProducao(
	        ColetorItens coletor,
	        int larguraCenario,
	        boolean emitirSom) {
		atualizarProducao(coletor, larguraCenario, emitirSom, coletor::adicionar);
	}

	public synchronized void atualizarProducao(ColetorItens coletor, int larguraCenario, boolean emitirSom,
			java.util.function.Consumer<items.ItemColetavel> entregarProduto) {

	    // Aqui permanece o corpo original do método.
	

		if (!estaPronta() || !motorOperacional()) {
			return;
		}

		// CONTROLA SOMENTE O TEMPO DO DESLIGAMENTO.
		// O VOLUME SERÁ CALCULADO PELA CENA.
		if (corteAtual != null || !filaProducao.isEmpty()) {
		    tempoParaPararSom = 0;

		} else if (tempoParaPararSom > 0) {
		    tempoParaPararSom--;
		}

		if (corteAtual == null) {
			TipoItem proximoProduto = filaProducao.pollFirst();

			if (proximoProduto != null) {
			    // RECOMEÇA A CONTAGEM QUANDO MUDA O PRODUTO.
			    if (produtoPassagem != proximoProduto) {
			        produtoPassagem = proximoProduto;
			        passagemTronco = 0;
			    }

			    int totalPassagens = AnimacaoCorte.getTotalPassagens(proximoProduto);

			    // DESENHA O TRONCO COM O RECORTE DA PASSAGEM ATUAL.
			    corteAtual = new AnimacaoCorte(
			            this, proximoProduto, larguraCenario, passagemTronco); 

			    // AO COMPLETAR A RECEITA, O PRÓXIMO TRONCO COMEÇA INTEIRO.
			    passagemTronco = (passagemTronco + 1) % totalPassagens;
			}

			return;
		}

		progressoMotor += getPotenciaMotor() / 50;
		while (progressoMotor >= 2 && !corteAtual.terminou()) {
			corteAtual.tick(emitirSom);
			progressoMotor -= 2;
		}

		if (corteAtual.terminou()) {
			progressoMotor %= 2;
			entregarProduto.accept(corteAtual.criarProduto());
			inventario.Experiencia.conceder(4);
			corteAtual = null;

			// A ÚLTIMA PEÇA CAIU: COMEÇA A CONTAGEM.
			if (filaProducao.isEmpty()) {
				tempoParaPararSom = TEMPO_DESLIGAMENTO;
			}
		}
	}

	public float getFatorSom() {
	    if (!estaPronta() || !motorOperacional()) {
	        return 0f;
	    }

	    if (corteAtual != null || !filaProducao.isEmpty()) {
	        return 1f;
	    }

	    if (tempoParaPararSom > 0) {
	        float restante = tempoParaPararSom
	                / (float) TEMPO_DESLIGAMENTO;

	        return restante * restante;
	    }

	    return 0f;
	}
	
	
	
	public void receberMateriais(ColetorItens coletor) {
		if (estado != Estado.RECEBENDO_MATERIAL)
			return;
		int troncos = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA, custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) - troncosRecebidos);
		int madeiras = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA_FINA,
				custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO) - madeirasRecebidas);
		if (troncos + madeiras == 0)
			return;
		troncosRecebidos += troncos;
		madeirasRecebidas += madeiras;
		Audio.tocarConfirmarMaterial();
		if (troncosRecebidos == custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) && madeirasRecebidas == custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO)) {
			estado = Estado.CONSTRUINDO;
		}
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

	@Override
	public void tick() {
		// MANTÉM A ATUALIZAÇÃO DO TREMOR DO OBJETO.
		super.tick();

		boolean produzindo = corteAtual != null || !filaProducao.isEmpty();

		boolean girando = estaPronta() && motorOperacional() && (produzindo || tempoParaPararSom > 0);

		if (!girando) {
			frameSerra = 0;
			tempoFrameSerra = 0;
			return;
		}

		// TROCA DE FRAME A CADA 3 ATUALIZAÇÕES.
		int intervalo = 3;

		// DESACELERA DURANTE O DESLIGAMENTO.
		if (!produzindo && tempoParaPararSom > 0) {
			float progresso = 1f - tempoParaPararSom / (float) TEMPO_DESLIGAMENTO;

			intervalo += Math.round(progresso * 9);
		}

		tempoFrameSerra++;

		if (tempoFrameSerra >= intervalo) {
			tempoFrameSerra = 0;
			frameSerra = (frameSerra + 1) % FRAMES_SERRA.length;
		}
	}

	@Override
	public void render(Graphics g) {
	    Graphics desenho = g.create();

	    try {
	        desenho.translate(getDeslocamentoTremor(), 0);

	        if (estaPronta()) {
	            int alturaAnimacao = (int) (24 * Game.WORLD_SCALE);
	            desenho.drawImage(
	                FRAMES_SERRA[frameSerra],
	                getX(), getY(), LARGURA, alturaAnimacao, null
	            );
	        } else {
	            desenho.drawImage(
	                sprite, getX(), getY(), LARGURA, ALTURA, null
	            );
	        }

	        if (corteAtual != null) {
	            corteAtual.render(desenho);
	        }
	    } finally {
	        desenho.dispose();
	    }

	    // ESTE MÉTODO DESENHA SOMENTE A SERRA E O CORTE.
	}

	// A CENA CHAMA ESTE MÉTODO DEPOIS DE DESENHAR OS OBJETOS.
	public void renderIndicador(Graphics g) {
	    if (estaPronta()) {
			if (motorQueimado) {
				g.setColor(new Color(255, 187, 113));
				g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
				g.drawString("Motor queimado", getX() + 6, getY() - 9);
			}
	        return;
	    }

	    int quantidade = estado == Estado.RECEBENDO_MATERIAL ? 2 : 1;
	    int ix = getX() + (LARGURA - quantidade * 64) / 2;
	    int iy = getY() - 35;

	    if (estado == Estado.RECEBENDO_MATERIAL) {
	        renderIndicador(
	            g, ix, iy, TipoItem.MADEIRA,
	            troncosRecebidos, custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO)
	        );

	        renderIndicador(
	            g, ix + 64, iy, TipoItem.MADEIRA_FINA,
	            madeirasRecebidas, custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO)
	        );
	    } else {
	        renderIndicador(
	            g, ix, iy, TipoItem.MARRETA,
	            golpesRecebidos, GOLPES_NECESSARIOS
	        );
	    }
	}

	private void renderIndicador(Graphics g, int x, int y, TipoItem item, int recebido, int necessario) {
		Graphics desenho = g.create();
		try {
			desenho.drawImage(item.getSprite(), x + 10, y + 5, 16, 16, null);
			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			String texto = recebido + "/" + necessario;
			int textoX = x + 32 + (32 - desenho.getFontMetrics().stringWidth(texto)) / 2;
			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, textoX + 1, y + 21);
			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, textoX, y + 20);
		} finally {
			desenho.dispose();
		}
	}
	
	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
	    if (tipo == TipoItem.MADEIRA) {
	        return Math.max(0, custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) - troncosRecebidos);
	    }

	    if (tipo == TipoItem.MADEIRA_FINA) {
	        return Math.max(0, custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO) - madeirasRecebidas);
	    }

	    return -1;
	}
	


    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public synchronized void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);

        d.texto(c + ".estado", estado.name());
		d.logico(c + ".motorQueimado", motorQueimado);
		d.texto(c + ".motorInstalado", motorInstalado == null ? "" : motorInstalado.name());
		d.inteiro(c + ".progressoMotor", progressoMotor);
        d.inteiro(c + ".troncosRecebidos", troncosRecebidos);
        d.inteiro(c + ".madeirasRecebidas", madeirasRecebidas);
        d.inteiro(c + ".golpesRecebidos", golpesRecebidos);
        d.inteiro(c + ".passagemTronco", passagemTronco);
        d.texto(c + ".produtoPassagem", produtoPassagem == null ? "" : produtoPassagem.name());
        d.inteiro(c + ".fila.quantidade", filaProducao.size());
        int i = 0;
        for (TipoItem produto : filaProducao) d.texto(c + ".fila." + i++, produto.name());
        d.logico(c + ".temCorte", corteAtual != null);
        if (corteAtual != null) corteAtual.salvarEstado(d, c + ".corte");
    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);

        estado = Estado.valueOf(d.texto(c + ".estado"));
		motorQueimado = estaPronta() && d.contem(c + ".motorQueimado") && d.logico(c + ".motorQueimado");
		String motor = d.contem(c + ".motorInstalado") ? d.texto(c + ".motorInstalado") : TipoItem.MOTOR_SERRA.name();
		motorInstalado = motor.isEmpty() ? null : TipoItem.valueOf(motor);
		if (motorInstalado != null && !motorInstalado.ehMotorDaSerra()) throw new IllegalArgumentException("Motor inválido no save.");
		if (motorInstalado == null) motorQueimado = false;
		progressoMotor = d.contem(c + ".progressoMotor") ? d.intervalo(c + ".progressoMotor", 0, 1) : 0;
        troncosRecebidos = d.intervalo(c + ".troncosRecebidos", 0, custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO));
        madeirasRecebidas = d.intervalo(c + ".madeirasRecebidas", 0, custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO));
        golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, 20);
        passagemTronco = d.intervalo(c + ".passagemTronco", 0, 9);
        save.ObjetosSave.validarConstrucao(estado.name(), troncosRecebidos == custoMaterial(TipoItem.MADEIRA, MATERIAL_NECESSARIO) && madeirasRecebidas == custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO), golpesRecebidos, GOLPES_NECESSARIOS);
        String produto = d.texto(c + ".produtoPassagem");
        produtoPassagem = produto.isEmpty() ? null : TipoItem.valueOf(produto);
        if (produtoPassagem != null) {
            save.ObjetosSave.validarProduto(produtoPassagem);
            if (passagemTronco >= AnimacaoCorte.getTotalPassagens(produtoPassagem))
                throw new IllegalArgumentException("Passagem de serra inválida.");
        }
        int total = d.intervalo(c + ".fila.quantidade", 0, 100000);
        for (int i = 0; i < total; i++) {
            TipoItem item = TipoItem.valueOf(d.texto(c + ".fila." + i));
            save.ObjetosSave.validarProduto(item);
            filaProducao.addLast(item);
        }
        if (d.logico(c + ".temCorte")) corteAtual = AnimacaoCorte.carregarEstado(d, c + ".corte", this);
        if (!estaPronta() && (corteAtual != null || !filaProducao.isEmpty()))
            throw new IllegalArgumentException("Serra incompleta produzindo.");
        sprite = estaPronta() ? CONCLUIDA : PROJETO;
    }

}
