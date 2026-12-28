package items;

import java.awt.Graphics;
import java.awt.image.BufferedImage;

import entidades.Entity;

public class ItemColetavel extends Entity {

	private final TipoItem tipo;
	private static final int DURACAO_LANCAMENTO_TICKS = 28;
	private static final double ALTURA_ARCO = 24.0;
	private static final double ALTURA_ARCO_COLETA = 8.0;
	private int duracaoMovimento = DURACAO_LANCAMENTO_TICKS;
	private double alturaMovimento = ALTURA_ARCO;
	private boolean emLancamento;
    private boolean quedaFisica;
	private int tempoLancamento;
	private static final int TICKS_POR_QUADRO_MINERACAO = 6;
	private int tempoAnimacaoMineracao = -1;
	private int inicioX, inicioY, destinoX, destinoY;
	private final inventario.ItemStack pilha;
	private int quiquesRestantes;
	private double alturaQuique;
	private boolean entregaAutomaticaPermitida = true;
	private boolean descartadoPeloJogador;

	// CONSTRUTOR
	public ItemColetavel(int x, int y, TipoItem tipo) {
		this(x, y, new inventario.ItemStack(tipo, 1));
	}

	// CONTRUTOR
	public ItemColetavel(int x, int y, inventario.ItemStack conteudo) {
		this(x, y, conteudo, conteudo.getSpriteColetavel());
	}

	private ItemColetavel(int x, int y, inventario.ItemStack conteudo, BufferedImage imagem) {
		super(x, y, graficos.ArteForja.larguraItemNoCenario(conteudo.getTipo(), imagem),
				graficos.ArteForja.alturaItemNoCenario(conteudo.getTipo(), imagem), imagem);

		tipo = conteudo.getTipo();
		pilha = conteudo.copiar(conteudo.getQuantidade());
	}

	// 0 = ícone normal; 1 e 2 = metades do tronco cortado.
	private int varianteLenha;
    private int costaY, lata, onda;
    private boolean boia;
    private static class Latas {
        static final graficos.Spritsheet ARTE=new graficos.Spritsheet("/res/items/TODOS OS ITENS-.png");
        static final BufferedImage[] IMAGENS=new BufferedImage[6];
        static {
            for(int i=0;i<6;i++) IMAGENS[i]=ARTE.getSprite(48+i%3*16,160+i/3*16,16,16);
        }
    }
    public void posicionarNaCosta(int piso, boolean flutua, int variante) {
        lata=variante;
        costaY=1;
        boia=flutua;
        costaY=piso-(int)getCorpoParaApoio().getMaxY()+getY();
        setY(costaY);
        bloquearEntregaAutomatica();
    }
    public boolean flutuando(){return boia && !emLancamento;}
    boolean naCosta(){return costaY!=0;}
    boolean atualizarCosta(){
        if(!naCosta() || emLancamento)return false;
        if(!boia && getY()<costaY){
            setY(Math.min(costaY,getY()+2));
            return true;
        }
        setY(costaY+(boia?(int)Math.round(3*Math.sin(++onda/17.0+getX())):0));
        return true;
    }
	private BufferedImage imagemDoApoio;
	private int apoioEsquerda;
	private int apoioDireita;

	public java.awt.Rectangle getCorpoParaApoio() {
		BufferedImage imagem = imagemAtual();
		if (imagem != imagemDoApoio) {
			imagemDoApoio = imagem;
			int esquerda = imagem.getWidth();
			int direita = 0;
			int ultimaLinha = -1;
			for (int y = imagem.getHeight() - 1; y >= 0; y--) {
				if (ultimaLinha >= 0 && y < ultimaLinha - 2) break;
				for (int x = 0; x < imagem.getWidth(); x++) {
					if (imagem.getRGB(x, y) >>> 24 == 0) continue;
					if (ultimaLinha < 0) ultimaLinha = y;
					esquerda = Math.min(esquerda, x);
					direita = Math.max(direita, x + 1);
				}
			}
			apoioEsquerda = direita == 0 ? 0 : esquerda * getWidth() / imagem.getWidth();
			apoioDireita = direita == 0 ? getWidth()
					: (int) Math.ceil((double) direita * getWidth() / imagem.getWidth());
		}
		return new java.awt.Rectangle(getX() + apoioEsquerda, getY(),
				apoioDireita - apoioEsquerda, getHeight());
	}

	private static class ImagensLenha {
		private static final graficos.Spritsheet FOLHA = new graficos.Spritsheet(
				"/res/animação de objeots/tronco pequeno anin.png");

		private static final java.awt.image.BufferedImage[] METADES = { FOLHA.getSprite(9 * 48 + 5, 16, 16, 16),
				FOLHA.getSprite(9 * 48 + 31, 16, 16, 16) };
	}

	public void definirVarianteLenha(int variante) {
		if (tipo != TipoItem.LENHA || variante < 0 || variante > 2) {
			throw new IllegalArgumentException("Variante de lenha inválida.");
		}

		varianteLenha = variante;
	}

	public void iniciarLancamento(int inicioX, int inicioY, int destinoX, int destinoY) {
        quedaFisica = false;
		duracaoMovimento = DURACAO_LANCAMENTO_TICKS;
		alturaMovimento = ALTURA_ARCO;
		this.inicioX = inicioX;
		this.inicioY = inicioY;
		this.destinoX = destinoX;
		this.destinoY = destinoY;
		setX(inicioX);
		setY(inicioY);
		tempoLancamento = 0;
		emLancamento = true;
	}

    /** Descarte da mão: sobe em arco na diagonal e depois cai verticalmente. */
    public void iniciarDescarte(int inicioX, int inicioY, int destinoX, int destinoY) {
        descartadoPeloJogador = true;
        iniciarLancamento(inicioX, inicioY, destinoX, destinoY);
        quedaFisica = true;
        // A altura extra garante um arco mesmo quando o projeto está acima da mão.
        double altura = Math.max(0, inicioY - destinoY) + ALTURA_ARCO;
        vy = -Math.sqrt(2 * world.Gravity.GRAVITY * altura);
        duracaoMovimento = Math.max(1, (int)Math.ceil(-vy / world.Gravity.GRAVITY));

    }

	private boolean premio;
    public void marcarPremio(){ premio=true; bloquearEntregaAutomatica(); }
    public boolean premio(){return premio;}

    public void bloquearEntregaAutomatica() {
		entregaAutomaticaPermitida = false;
	}

	public boolean permiteEntregaAutomatica() {
		return entregaAutomaticaPermitida;
	}

	public boolean concedeXpNaColeta() {
		return !descartadoPeloJogador;
	}

	public boolean foiDescartadoPeloJogador() { return descartadoPeloJogador; }

	// LANÇA COM ALTURA E DURAÇÃO ESPECÍFICAS.
	public void iniciarLancamento(int inicioX, int inicioY, int destinoX, int destinoY, int duracaoTicks,
			double altura) {
		quiquesRestantes = 0;
		alturaQuique = 0;
		iniciarLancamento(inicioX, inicioY, destinoX, destinoY);

		duracaoMovimento = Math.max(1, duracaoTicks);
		alturaMovimento = Math.max(0.0, altura);
	}

	public void configurarQuiques(int quantidade, double altura) {
		quiquesRestantes = Math.max(0, Math.min(3, quantidade));

		alturaQuique = Math.max(0.0, altura);
	}

	// REUTILIZA O ARCO, AGORA DO CHÃO ATÉ A MÃO, COM MENOR ALTURA.
	public void iniciarColeta(int maoX, int maoY, int duracaoTicks) {
		iniciarLancamento(getX(), getY(), maoX, maoY);
		duracaoMovimento = Math.max(1, duracaoTicks);
		alturaMovimento = ALTURA_ARCO_COLETA;
	}

	public void atualizarDestinoColeta(int maoX, int maoY) {
		destinoX = maoX;
		destinoY = maoY;
	}

	public void devolverAoChao() {
		quiquesRestantes = 0;
		alturaQuique = 0;
		setX(inicioX);
		setY(inicioY);
		emLancamento = false;
	}

	public boolean estaEmLancamento() {
		return emLancamento;
	}

	public void iniciarAnimacaoMineracao() {
		if (tiles.ArteEscavacao.linhaDoMinerio(tipo) >= 0) tempoAnimacaoMineracao = 0;
	}

    public void colidirComBloco(plataformas.PlataformaAndar bloco, java.awt.Rectangle antes) {
        double xAnterior = x, yAnterior = y;
        world.Collision.plataforma(this, bloco, antes);
        if (x == xAnterior && y == yAnterior) return;
        inicioX = destinoX = getX();
        quiquesRestantes = 0;
        if (getHitbox().getMaxY() == bloco.getY()) {
            emLancamento = false;
            quedaFisica = false;
            destinoY = getY();
            vy = 0;
        } else if (emLancamento) {
            quedaFisica = true;
            // Colisão no teto ou na lateral interrompe o arco e inicia a queda vertical.
            vy = 0;
        }
    }

    void corrigirPenetracaoNoSolo(int altura) {
        var corpo = getHitbox();
        if (corpo.getMaxY() <= altura) return;
        setY(getY() + altura - (int) corpo.getMaxY());
        destinoX = getX();
        destinoY = getY();
        emLancamento = quedaFisica = false;
        quiquesRestantes = 0;
        vy = 0;
    }

	@Override
	public void tick() {
		if (tempoAnimacaoMineracao >= 0 && tempoAnimacaoMineracao < duracaoAnimacaoMineracao() - 1)
			tempoAnimacaoMineracao++;
		if (!emLancamento) {
			return;
		}

		tempoLancamento++;

        if (quedaFisica) {
            double progresso = Math.min(1.0, (double)tempoLancamento / duracaoMovimento);
            x = inicioX + (destinoX - inicioX) * progresso;
            world.Gravity.apply(this);
            if (vy >= 0 && y >= destinoY) {
                setX(destinoX);
                setY(destinoY);
                vy = 0;
                emLancamento = false;
                quedaFisica = false;
            }
            return;
        }

		double progresso = Math.min(1.0, (double) tempoLancamento / duracaoMovimento);

		x = inicioX + (destinoX - inicioX) * progresso;

		y = inicioY + (destinoY - inicioY) * progresso - 4.0 * alturaMovimento * progresso * (1.0 - progresso);

		if (tempoLancamento < duracaoMovimento) {
			return;
		}

		setX(destinoX);
		setY(destinoY);

		if (quiquesRestantes > 0 && alturaQuique >= 1.0) {
			int restantes = quiquesRestantes - 1;
			double altura = alturaQuique;

			int duracao = Math.max(8, (int) Math.round(Math.sqrt(8.0 * altura / 0.55)));

			int chaoX = destinoX;
			int chaoY = destinoY;

			iniciarLancamento(chaoX, chaoY, chaoX, chaoY, duracao, altura);

			quiquesRestantes = restantes;
			alturaQuique = altura * 0.32;

		} else {
			emLancamento = false;
			quiquesRestantes = 0;
			alturaQuique = 0;
		}
	}

	public inventario.ItemStack getPilha() {
		return pilha.copiar(pilha.getQuantidade());
	}

	public int getQuantidade() {
		return pilha.getQuantidade();
	}

	// Retorna true quando o item deve sair da lista do cenário.
	public boolean retirarQuantidade(int quantidade) {
		if (quantidade < 1 || quantidade > pilha.getQuantidade()) {
			throw new IllegalArgumentException("Quantidade de retirada inválida.");
		}

		if (quantidade == pilha.getQuantidade()) {
			return true;
		}

		pilha.setQuantidade(pilha.getQuantidade() - quantidade);
		return false;
	}

	public TipoItem getTipo() {
		return tipo;
	}

	@Override
	public void render(Graphics g) {
		if(premio)graficos.BrilhoPremio.desenhar(g,getX()+getWidth()/2,getY()+getHeight()/2,26);
        renderParaColeta(g);

		if (!emLancamento && pilha.getQuantidade() > 1) {
			graficos.NumerosPixel.desenharQuantidade(g, pilha.getQuantidade(), getX() + getWidth(),
					getY() + getHeight());
		}
	}

	@Override
	public void renderParaColeta(Graphics g) {
		BufferedImage imagem = imagemAtual();
		int y = getY();
		if (!emLancamento && tempoAnimacaoMineracao >= 0) {
			int linha = tiles.ArteEscavacao.linhaDoMinerio(tipo);
			int quadro = tempoAnimacaoMineracao / TICKS_POR_QUADRO_MINERACAO;
			y += tiles.ArteEscavacao.margemInferiorQueda(linha, quadro)
					* getHeight() / imagem.getHeight();
		}

		g.drawImage(imagem, getX(), y, getWidth(), getHeight(), null);
	}

	private BufferedImage imagemAtual() {
        if(tipo==TipoItem.LATINHA && naCosta())return Latas.IMAGENS[lata];
		if (tempoAnimacaoMineracao >= 0) {
			return tiles.ArteEscavacao.queda(tiles.ArteEscavacao.linhaDoMinerio(tipo),
					tempoAnimacaoMineracao / TICKS_POR_QUADRO_MINERACAO);
		}
		return tipo == TipoItem.LENHA && varianteLenha > 0 ? ImagensLenha.METADES[varianteLenha - 1] : sprite;
	}

	private static int duracaoAnimacaoMineracao() {
		return tiles.ArteEscavacao.QUADROS_QUEDA * TICKS_POR_QUADRO_MINERACAO;
	}

	// INFORMA ONDE O ITEM POUSARÁ, SEM ESPERAR A ANIMAÇÃO TERMINAR.
	public java.awt.Rectangle getAreaDestino() {
		if (emLancamento) {
			return new java.awt.Rectangle(destinoX, destinoY, getWidth(), getHeight());
		}

		return getHitbox();
	}

	// CADA ITEM COLETÁVEL ATUAL REPRESENTA UMA UNIDADE DO TIPO.
	public void salvarEstado(save.DadosSave d, String c, boolean cancelarColeta) {
		d.texto(c + ".tipo", tipo.name());
		d.item(c + ".pilha", pilha);
		d.decimal(c + ".x", x);
		d.decimal(c + ".y", y);
		d.logico(c + ".emLancamento", emLancamento);
        d.logico(c + ".quedaFisica", !cancelarColeta && quedaFisica);
        d.decimal(c + ".velocidadeQueda", vy);
		d.inteiro(c + ".tempoLancamento", tempoLancamento);
		if (tempoAnimacaoMineracao >= 0) d.inteiro(c + ".tempoAnimacaoMineracao", tempoAnimacaoMineracao);
		d.inteiro(c + ".inicioX", inicioX);
		d.inteiro(c + ".inicioY", inicioY);
		d.inteiro(c + ".destinoX", destinoX);
		d.inteiro(c + ".destinoY", destinoY);
		d.inteiro(c + ".duracaoMovimento", duracaoMovimento);
		d.decimal(c + ".alturaMovimento", alturaMovimento);
		d.inteiro(c + ".quiquesRestantes", cancelarColeta ? 0 : quiquesRestantes);
		d.decimal(c + ".alturaQuique", cancelarColeta ? 0.0 : alturaQuique);
		d.logico(c + ".entregaAutomaticaPermitida", entregaAutomaticaPermitida);
		d.logico(c + ".descartadoPeloJogador", descartadoPeloJogador);
		d.inteiro(c + ".varianteLenha", varianteLenha);
        if(premio)d.logico(c+".premio",true);
        if(naCosta()){
            d.inteiro(c+".costaY",costaY);
            d.logico(c+".boia",boia);
            d.inteiro(c+".lata",lata);
        }

		// UMA COLETA INTERROMPIDA RETORNA AO CHÃO SOMENTE NA CÓPIA SALVA.
		if (cancelarColeta) {
			d.decimal(c + ".x", inicioX);
			d.decimal(c + ".y", inicioY);
			d.logico(c + ".emLancamento", false);
		}
	}

	public static ItemColetavel carregarEstado(save.DadosSave d, String c) {
		inventario.ItemStack conteudo;
		if (d.contem(c + ".pilha.tipo")) {
			conteudo = d.item(c + ".pilha");
		} else {
			TipoItem tipoLegado = save.DadosSave.tipoItemSalvo(d.texto(c + ".tipo"));
			conteudo = tipoLegado == null ? null : new inventario.ItemStack(tipoLegado, 1);
		}
		if (conteudo == null) return null;

		ItemColetavel a = new ItemColetavel(0, 0, conteudo);
		if(d.contem(c+".costaY")){
            a.costaY=d.intervalo(c+".costaY",1,1000);
            a.boia=d.logico(c+".boia");
            a.lata=d.intervalo(c+".lata",0,5);
        }
        a.premio=d.contem(c+".premio") && d.logico(c+".premio");
        a.x = d.decimal(c + ".x");
		a.y = d.decimal(c + ".y");
		a.emLancamento = d.logico(c + ".emLancamento");
        a.quedaFisica = d.contem(c + ".quedaFisica") && d.logico(c + ".quedaFisica");
        a.vy = d.contem(c + ".velocidadeQueda") ? d.decimal(c + ".velocidadeQueda") : 0;
        if (a.vy < -1000 || a.vy > world.Gravity.MAX_FALL_SPEED)
            throw new IllegalArgumentException("Velocidade de queda de item inválida.");
		a.tempoLancamento = d.intervalo(c + ".tempoLancamento", 0, 100000);
		if (d.contem(c + ".tempoAnimacaoMineracao") && tiles.ArteEscavacao.linhaDoMinerio(a.tipo) >= 0)
			a.tempoAnimacaoMineracao = d.intervalo(c + ".tempoAnimacaoMineracao", 0, duracaoAnimacaoMineracao() - 1);
		a.inicioX = d.intervalo(c + ".inicioX", -1000000, 1000000);
		a.inicioY = d.intervalo(c + ".inicioY", -1000000, 1000000);
		a.destinoX = d.intervalo(c + ".destinoX", -1000000, 1000000);
		a.destinoY = d.intervalo(c + ".destinoY", -1000000, 1000000);
		a.duracaoMovimento = d.intervalo(c + ".duracaoMovimento", 1, 100000);
		a.alturaMovimento = d.decimal(c + ".alturaMovimento");
		a.entregaAutomaticaPermitida = !d.contem(c + ".entregaAutomaticaPermitida")
				|| d.logico(c + ".entregaAutomaticaPermitida");
		a.descartadoPeloJogador = d.contem(c + ".descartadoPeloJogador")
				&& d.logico(c + ".descartadoPeloJogador");
		if (Math.abs(a.x) > 1000000 || Math.abs(a.y) > 1000000 || a.alturaMovimento < 0 || a.alturaMovimento > 100000)
			throw new IllegalArgumentException("Posição de item inválida.");

		if (d.contem(c + ".quiquesRestantes")) {
			a.quiquesRestantes = d.intervalo(c + ".quiquesRestantes", 0, 3);

			a.alturaQuique = d.decimal(c + ".alturaQuique");

			if (a.alturaQuique < 0 || a.alturaQuique > 100000) {
				throw new IllegalArgumentException("Altura de quique inválida.");
			}
		}
		
		if (a.getTipo() == TipoItem.LENHA
		        && d.contem(c + ".varianteLenha")) {

		    a.definirVarianteLenha(
		            d.intervalo(c + ".varianteLenha", 0, 2));
		}

		return a;
	}

}
