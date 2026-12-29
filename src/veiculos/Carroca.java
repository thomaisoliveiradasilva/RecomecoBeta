package veiculos;

import java.awt.image.BufferedImage;
import main.Game;
import java.awt.Rectangle;
import entidades.Player;
import java.awt.Graphics;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import objetos.arvores.ArvoreQuadrada;
import objetos.Pedra;
import objetos.Objeto;

import graficos.Spritsheet;

public class Carroca extends Veiculo {

	// VAIAVEIS
	private Player condutor;
	private int ultimoXcondutor;
	private static final Spritsheet SPRITES = new Spritsheet("/res/veiculos/carroçaSprite-Sheet.png");
	private static final int ALTURA_FRAME = SPRITES.spritsheet.getHeight();
	private static final int CAPACIDADE_TRONCOS = 12;
	private static final int CAPACIDADE_PEDRA = 12;
	private static final int PEDRAS_POR_CAMADA = 3;
	private final List<Objeto> cargaMadeira = new ArrayList<>();
	private final List<Pedra> cargaPedra = new ArrayList<>();
	private static final int TRONCOS_POR_CAMADA = 3;
	private static final int ESPACO_ENTRE_TRONCOS = 6; // DISTANCIA ENTRE AS PONTAS, EM PIXELS DO SPRITE
	// JOGADOR APOIADO DENTRO DA CAÇAMBA.
	private Player passageiro;
	private int alturaUltimoApoio;
	// LIMITE TOTAL, INCLUINDO A CARROÇA PUXADA PELO JOGADOR.
	private static final int MAXIMO_CARROCAS = 5;

	// VARIAVEIS DA ANIMAÇÃO DA CARROÇA
	private final BufferedImage[] framesMovimento = new BufferedImage[6];
	private int frameMovimento;
	private int tempoFrame;
	private BufferedImage mascaraCarga;
	private static final int TICKS_POR_FRAME = 6;
	private boolean alinhandoPuxada;
    private boolean aluguel, esquerda;
    private static final int DURACAO_GIRO=18;
    private int giro;

    // O eixo da virada passa pelas mãos. A fila inteira muda de lado junta.
    private void orientarFila(world.Scene cena,int largura) {
        if(giro>0) giro--;
        if(condutor==null || alinhandoPuxada || condutor.left==condutor.right || condutor.left==esquerda) return;
        int eixo=getX()+ancora(esquerda);
        int destinoFrente=eixo-ancora(!esquerda);
        int origemFrente=getX();
        var fila=listarFilaViagem();
        for(var c:fila){
            int destino=destinoFrente-(c.getX()-origemFrente);
            if(destino<cena.getParedeEsquerdaVeiculos() || destino+largura>cena.getParedeDireitaVeiculos()) return;
        }
        for(var c:fila){
            c.setX(destinoFrente-(c.getX()-origemFrente));
            c.esquerda=!c.esquerda;
        }
        giro=DURACAO_GIRO-giro;
    }

    // Projeta comprimento e largura separadamente, mantendo o cabo nas mãos.
    private void desenharGiro(java.awt.Graphics2D g, Carroca primeira) {
        double angulo=Math.PI*primeira.giro/DURACAO_GIRO;
        double cos=Math.cos(angulo);
        int eixo=primeira.getX()+ancora(primeira.esquerda);
        int centro=eixo+(int)Math.round((getAreaCarga().getCenterX()-eixo)*cos);
        int sentido=(esquerda?-1:1)*(cos<0?-1:1);
        int metade=(int)Math.round(64*Math.abs(cos));
        int profundidade=(int)Math.round(32*Math.sin(angulo));
        int frente=centro+sentido*metade;
        int y=getY();
        int base=y+ALTURA_FRAME*2;
        int lateral=centro-sentido*profundidade;

        // A roda oposta aparece aos poucos por trás da caçamba.
        int roda=centro+sentido*(metade/2+profundidade);
        int raio=Math.max(7,metade/4);
        g.drawImage(sprite,roda-raio,base-32,roda+raio,base,40,ALTURA_FRAME-16,56,ALTURA_FRAME,null);

        if(!cargaMadeira.isEmpty() || !cargaPedra.isEmpty()){
            var carga=(java.awt.Graphics2D)g.create();
            try{
                carga.translate(centro,0);
                carga.scale(sentido*Math.min(64,metade+profundidade)/64.0,1);
                carga.translate(-getX()-64,0);
                renderCarga(carga);
            }finally{carga.dispose();}
        }

        // A lateral usa o quadro original, com a roda sempre apoiada no chão.
        if(metade>0){
            g.drawImage(sprite,lateral-sentido*metade,y,lateral+sentido*metade,base,
                    0,0,64,ALTURA_FRAME,null);
            if(metade<28){
                int traseira=lateral-sentido*metade/2;
                g.drawImage(sprite,traseira-raio,base-32,traseira+raio,base,8,ALTURA_FRAME-16,24,ALTURA_FRAME,null);
            }
        }
        int borda=frente-sentido*profundidade;
        int outra=frente+sentido*profundidade;
        int topo=y+6+getBalancoCarga();
        if(profundidade>0){
            int x=Math.min(borda,outra), largura=2*profundidade;
            g.setColor(new java.awt.Color(0x301d12));
            g.fillRect(x,topo,largura,30);
            for(int i=0;i<3;i++){
                g.setColor(new java.awt.Color(0x865532));
                g.fillRect(x+2,topo+2+i*9,largura-4,7);
                g.setColor(new java.awt.Color(0xba8955));
                g.fillRect(x+2,topo+2+i*9,largura-4,2);
            }
            if(metade<28){
                int perto=centro+sentido*(metade/2-profundidade);
                g.drawImage(sprite,perto-raio,base-32,perto+raio,base,8,ALTURA_FRAME-16,24,ALTURA_FRAME,null);
            }
        }
        if(metade>0)
            g.drawImage(sprite,frente,y,frente+sentido*metade/2,base,64,0,80,ALTURA_FRAME,null);
    }

    public boolean alugada(){return aluguel;}
    public void marcarAlugada(){aluguel=true;}
    private static int ancora(boolean esquerda){return esquerda?9:135;}
    public int ajusteCabo(){return esquerda?-6:-10;}
    public static java.awt.image.BufferedImage icone(){return SPRITES.getSprite(0,0,80,ALTURA_FRAME);}

	// ALUTA DA CAÇAMBA EM CADA FRAME, RELATIVO AO FRAME 0 VOLORES EM PIXEL DO
	// SPRITE, ANTES DA ESCALA
	private static final int[] BALANCO_CARGA = { -1, -2, -3, -2, -1, 0 };

	// CONTROLE DE SUSPENÇÃO
	private int tempoSuspensao;
	private static final int DURACAO_SUSPENSAO = 12;
	private static final int FRAME_ABAIXADO = 5;

	// CONEXÃO ENTRE DUAS CARROÇAS.
	private Carroca carrocaDaFrente;
	private Carroca carrocaDeTras;

	// CONTA CINCO GOLPES NA MESMA CONEXÃO.
	private Carroca alvoEngate;
	private int golpesEngate;
	private static final int GOLPES_PARA_ENGATAR = 5;

	// CONTRUTOR
	public Carroca(int x, int y) {
		super(x, y, 80, 32, SPRITES.getSprite(0, 0, 80, ALTURA_FRAME));

		configurarHitbox(0, -12, (int) (80 * Game.WORLD_SCALE), (int) (32 * Game.WORLD_SCALE));

		for (int i = 0; i < framesMovimento.length; i++) {
			framesMovimento[i] = SPRITES.getSprite(i * 80, 0, 80, ALTURA_FRAME);
		}

		sprite = framesMovimento[0];

	}

	public boolean estaSendoConduzidaPor(Player jogador) {
		return condutor == jogador;
	}

	public List<Carroca> listarFilaViagem() {
		List<Carroca> fila = new ArrayList<>();

		for (Carroca atual = getPrimeiraCarroca(); atual != null; atual = atual.carrocaDeTras) {

			if (fila.contains(atual) || fila.size() >= MAXIMO_CARROCAS) {
				throw new IllegalStateException("Fila de carroças inválida.");
			}

			fila.add(atual);
		}

		return List.copyOf(fila);
	}

	public boolean podeViajar(Player jogador) {
		if (condutor != jogador || carrocaDaFrente != null || alinhandoPuxada || jogador.estaAlinhandoComCarroca()) {
			return false;
		}

		for (Carroca carroca : listarFilaViagem()) {
			if (carroca.estaDestruido() || carroca.estaQuebrando() || carroca.estaMarcadoParaDesmontar()
					|| carroca.passageiro != null) {
				return false;
			}
		}

		return true;
	}

	// Chamado depois de posicionar a fila no cenário de destino.
	public void retomarPuxadaDepoisViagem(Player jogador) {
		condutor = jogador;
		ultimoXcondutor = jogador.getX();
		alinhandoPuxada = false;
		passageiro = null;

		jogador.setPuxandoCarroca(true);
        jogador.direcaoAtual=esquerda?jogador.esquerda:jogador.direita;
		atualizarAnimacao(0);
	}

	public boolean temCargaParaDesmontagem() {
		return !cargaMadeira.isEmpty() || !cargaPedra.isEmpty();
	}

	public boolean podeIniciarPuxada(Player jogador) {
		if (carrocaDaFrente != null || estaSendoPuxada() || estaDestruido() || estaQuebrando()
				|| estaMarcadoParaDesmontar()) {
			return false;
		}

		if (jogador.segurando || jogador.temTransporteTroncos() || jogador.estaCarregandoEscada() || jogador.pegando
				|| jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
			return false;
		}

		return getAreaDoCabo().intersects(jogador.getHitbox());
	}

	@Override
	public String impedimentoMovimento() {
		String aviso = super.impedimentoMovimento();

		if (!aviso.isEmpty()) {
			return aviso;
		}

		if (condutor != null || passageiro != null || alinhandoPuxada || carrocaDaFrente != null
				|| carrocaDeTras != null) {

			return "Solte a carroça e desengate-a antes de mover.";
		}

		return "";
	}

	@Override
	protected void aposMover(int dx, int dy) {
		for (var tronco : cargaMadeira) {
			tronco.setX(tronco.getX() + dx);
			tronco.setY(tronco.getY() + dy);
		}

		for (var pedra : cargaPedra) {
			pedra.setX(pedra.getX() + dx);
			pedra.setY(pedra.getY() + dy);
		}
	}

	// ENCONTRA A PRIMEIRA CARROÇA DA FILA.
	private Carroca getPrimeiraCarroca() {
		Carroca atual = this;

		while (atual.carrocaDaFrente != null) {
			atual = atual.carrocaDaFrente;
		}

		return atual;
	}


	
	// CONTA TODAS AS CARROÇAS CONECTADAS.
	private int contarCarrocasConectadas() {
		int quantidade = 0;

		for (Carroca atual = getPrimeiraCarroca(); atual != null; atual = atual.carrocaDeTras) {
			quantidade++;
		}

		return quantidade;
	}

	// ENCONTRA A ÚLTIMA CARROÇA PARA CALCULAR O LIMITE DO CENÁRIO.
	private Carroca getUltimaCarroca() {
		Carroca atual = this;

		while (atual.carrocaDeTras != null) {
			atual = atual.carrocaDeTras;
		}

		return atual;
	}

	// IMPEDE ENGATAR FILAS COM CARROÇAS DANIFICADAS OU OCUPADAS.
	private boolean filaLivreParaEngatar() {
		for (Carroca atual = getPrimeiraCarroca(); atual != null; atual = atual.carrocaDeTras) {

			if (atual.estaDestruido() || atual.estaQuebrando() || atual.estaSendoPuxada() || atual.passageiro != null) {
				return false;
			}
		}

		return true;
	}

	// TRASEIRA DA CAÇAMBA: LADO ESQUERDO DO SPRITE.
	public Rectangle getAreaTraseira() {
		Rectangle corpo = getHitbox();

		return new Rectangle(corpo.x+(esquerda?corpo.width-12:0), corpo.y, (int) (6 * Game.WORLD_SCALE), corpo.height);
	}

	// CONECTA A ÚLTIMA CARROÇA DE UMA FILA À PRIMEIRA DE OUTRA.
	public boolean podeEngatar(Carroca outra) {
		if (outra == null || outra == this) {
			return false;
		}

		// OS DOIS PONTOS DE CONEXÃO PRECISAM ESTAR LIVRES.
		if (carrocaDeTras != null || outra.carrocaDaFrente != null) {
			return false;
		}

		// IMPEDE CRIAR UM CICLO NA MESMA FILA.
		if (getPrimeiraCarroca() == outra.getPrimeiraCarroca()) {
			return false;
		}

		if (!filaLivreParaEngatar() || !outra.filaLivreParaEngatar()) {
			return false;
		}

		// A SOMA DAS DUAS FILAS NÃO PODE ULTRAPASSAR CINCO.
		if (contarCarrocasConectadas() + outra.contarCarrocasConectadas() > MAXIMO_CARROCAS) {
			return false;
		}

		return outra.esquerda==esquerda && (esquerda?outra.getX()>getX():outra.getX()<getX()) && getAreaTraseira().intersects(outra.getAreaDoCabo());
	}

	// RECEBE GOLPES PARA CONECTAR OU DESCONECTAR A CARROÇA TRASEIRA.
	public boolean receberGolpeEngate(Carroca candidata) {
		if (estaSendoPuxada() || estaDestruido() || estaQuebrando() || passageiro != null) {
			return false;
		}

		// UMA CONEXÃO EXISTENTE TEM PRIORIDADE PARA SER DESFEITA.
		Carroca alvo = carrocaDeTras != null ? carrocaDeTras : candidata;

		if (alvo == null || (carrocaDeTras == null && !podeEngatar(alvo))) {
			alvoEngate = null;
			golpesEngate = 0;
			return false;
		}

		// NÃO SOMA GOLPES DESTINADOS A CARROÇAS DIFERENTES.
		if (alvoEngate != alvo) {
			alvoEngate = alvo;
			golpesEngate = 0;
		}

		audios.Audio.tocarImpactoFerramenta(items.TipoItem.MARRETA);
		golpesEngate++;

		if (golpesEngate < GOLPES_PARA_ENGATAR) {
			return true;
		}

		if (carrocaDeTras != null) {
			// SOLTA A CARROÇA TRASEIRA SEM ALTERAR SUA CARGA.
			carrocaDeTras.carrocaDaFrente = null;
			carrocaDeTras = null;
			audios.Audio.tocarSoltarVeiculo();
		} else {
			// PRESERVA A POSIÇÃO DO ENCONTRO ENTRE CABO E TRASEIRA.
			carrocaDeTras = alvo;
			alvo.carrocaDaFrente = this;
			audios.Audio.tocarSegurarVeiculo();
		}

		golpesEngate = 0;
		alvoEngate = null;
		return true;
	}

	// APOIO INTERNO QUE ACOMPANHA A SUSPENSÃO DA CAÇAMBA.
	public Rectangle getApoioJogador() {
		double escala = Game.WORLD_SCALE;

		// DESCONTA O BALANÇO DO FRAME NORMAL PARA PRESERVAR A ALTURA ATUAL.
		int movimentoSuspensao = getBalancoCarga() - (int) (BALANCO_CARGA[0] * escala);

		return new Rectangle(getAreaCarga().x + (int) (2 * escala), getY() + (int) (3 * escala) + 20 + movimentoSuspensao,
				(int) (60 * escala), 1);
	}

	// Escolhe a superfície mais alta sob o jogador.
	public Rectangle getApoioJogador(Player jogador) {
		Rectangle apoio = getApoioJogador();
		Rectangle corpo = jogador.getHitbox();

		for (int indice = 0; indice < cargaMadeira.size(); indice++) {
			Objeto tronco = cargaMadeira.get(indice);
			Point posicao = getPosicaoTronco(indice);

			boolean sobreTronco = corpo.x < posicao.x + tronco.getWidth() && corpo.x + corpo.width > posicao.x;

			// O MENOR Y CORRESPONDE AO TRONCO MAIS ALTO.
			if (sobreTronco && posicao.y < apoio.y) {
				apoio = new Rectangle(posicao.x, posicao.y, tronco.getWidth(), 1);
			}
		}

		for (int indice = 0; indice < cargaPedra.size(); indice++) {
			Pedra pedra = cargaPedra.get(indice);
			Point posicao = getPosicaoPedra(indice);
			Rectangle superficie = pedra.getHitbox();
			superficie.translate(posicao.x - pedra.getX(), posicao.y - pedra.getY());
			if (corpo.x < superficie.x + superficie.width && corpo.x + corpo.width > superficie.x
					&& superficie.y < apoio.y) {
				apoio = new Rectangle(superficie.x, superficie.y, superficie.width, 1);
			}
		}

		return apoio;
	}

	// BLOQUEIA AS ABAS LATERAIS ATÉ OS PÉS PASSAREM ACIMA DELAS.
	public void colidirAbas(Player jogador, Rectangle corpoAnterior) {
		if (estaDestruido() || estaQuebrando() || estaSendoPuxada()) {
			return;
		}

		double escala = Game.WORLD_SCALE;

		int movimentoSuspensao = getBalancoCarga() - (int) (BALANCO_CARGA[0] * escala);

		int topo = getY() + movimentoSuspensao;
		int altura = (int) (16 * escala);
		int espessura = (int) (2 * escala);

		Rectangle[] abas = {
				// ABA ESQUERDA.
				new Rectangle(getAreaCarga().x + 5, topo, espessura, altura),

				// ABA DIREITA, ANTES DO CABO.
				new Rectangle(getAreaCarga().x + (int) (62 * escala) - 20, topo, espessura, altura) };

		for (Rectangle aba : abas) {
			Rectangle corpo = jogador.getHitbox();

			// ACIMA DAS ABAS OU ABAIXO DA CAÇAMBA, NÃO BLOQUEIA.
			if (corpo.y + corpo.height <= aba.y || corpo.y >= aba.y + aba.height) {
				continue;
			}

			int deslocamentoX = corpo.x - jogador.getX();

			// CRUZOU A ABA MOVENDO-SE PARA A DIREITA.
			if (corpoAnterior.x + corpoAnterior.width <= aba.x && corpo.x + corpo.width > aba.x
					&& corpo.x < aba.x + aba.width) {

				jogador.setX(aba.x - corpo.width - deslocamentoX);
			}

			// CRUZOU A ABA MOVENDO-SE PARA A ESQUERDA.
			else if (corpoAnterior.x >= aba.x + aba.width && corpo.x < aba.x + aba.width
					&& corpo.x + corpo.width > aba.x) {

				jogador.setX(aba.x + aba.width - deslocamentoX);
			}
		}
	}

	// ACIONA A SUSPENSÃO AO ATERRISSAR E ACOMPANHA SEU MOVIMENTO.
	public void apoiarJogador(Player jogador, double pesAntes) {

		if (estaDestruido() || estaQuebrando() || estaSendoPuxada()) {
			passageiro = null;
			return;
		}

		Rectangle apoio = getApoioJogador(jogador);
		Rectangle corpo = jogador.getHitbox();

		boolean sobreCacamba = corpo.x < apoio.x + apoio.width && corpo.x + corpo.width > apoio.x;

		int deslocamentoPes = corpo.y - jogador.getY() + corpo.height;

		// MANTÉM O JOGADOR APOIADO MESMO QUANDO A SUSPENSÃO SOBE OU DESCE.
		if (passageiro == jogador) {
			// ACOMPANHA A SUSPENSÃO; AO SAIR DA PILHA, DEIXA O JOGADOR CAIR.
			boolean continuaApoiado = sobreCacamba && jogador.getVy() >= 0
					&& Math.abs(pesAntes - alturaUltimoApoio) < 0.01
					&& apoio.y <= alturaUltimoApoio + (int) Game.WORLD_SCALE;

			if (continuaApoiado) {
				jogador.setY(apoio.y - deslocamentoPes);
				jogador.vy = 0;
				jogador.confirmarApoioPulo();
				alturaUltimoApoio = apoio.y;
				return;
			}

			// LIBERA O JOGADOR QUANDO ELE PULA OU SAI PELA LATERAL.
			passageiro = null;
		}

		if (!sobreCacamba || jogador.getVy() < 0) {
			return;
		}

		double pesAgora = jogador.y + deslocamentoPes;

		// RECONHECE SOMENTE A ENTRADA POR CIMA DA CAÇAMBA.
		if (pesAntes > apoio.y || pesAgora < apoio.y) {
			return;
		}

		// REUTILIZA O MESMO IMPACTO DOS TRONCOS.
		iniciarImpactoCarga();
		audios.Audio.tocarColocarObjeto();

		// O IMPACTO MUDA O FRAME; RECALCULA A ALTURA DO APOIO.
		apoio = getApoioJogador(jogador);

		jogador.setY(apoio.y - deslocamentoPes);
		jogador.vy = 0;
		jogador.confirmarApoioPulo();

		passageiro = jogador;
		alturaUltimoApoio = apoio.y;
	}

	// INFORMA QUANTOS TRONCOS ESTÃO NA CARROÇA.
	public boolean cabeCarga(Objeto carga) {
		if (carga instanceof Pedra)
			return temEspacoParaPedra();
		return objetos.PilhaMadeira.cabe(cargaMadeira, carga, TRONCOS_POR_CAMADA, (int) (64 * Game.WORLD_SCALE));
	}

	public boolean temEspacoParaCarga() {
		return cabeCarga(new objetos.PecaMadeira(0, 0, items.TipoItem.TABUA));
	}

	public int getQuantidadeCargas() {
		return cargaMadeira.size();
	}

	public void devolverBarrotesLegados(items.ColetorItens coletor) {
		cargaMadeira.removeIf(carga -> coletor.recuperarBarroteLegado(carga, getX(), getY()));
	}

	public int getQuantidadeTroncos() {
		return objetos.PilhaMadeira.contarTroncos(cargaMadeira);
	}

	private void iniciarImpactoCarga() {

		tempoSuspensao = DURACAO_SUSPENSAO;
		tempoFrame = 0;
		frameMovimento = FRAME_ABAIXADO;
		sprite = framesMovimento[frameMovimento];
	}

	// ATUALIZA A ANIMAÇÃO
	private void atualizarAnimacao(int deslocamento) {

		// MANTÉM A CARROÇA ABAIXADA DURANTE O IMPACTO DA CARGA.
		if (tempoSuspensao > 0) {
			frameMovimento = FRAME_ABAIXADO;
			sprite = framesMovimento[frameMovimento];
			return;
		}

		if (deslocamento == 0) {
			frameMovimento = 0;
			tempoFrame = 0;
		} else {
			tempoFrame++;

			if (tempoFrame >= TICKS_POR_FRAME) {
				tempoFrame = 0;

				int sentido = deslocamento > 0 ? 1 : -1;

				frameMovimento = Math.floorMod(frameMovimento + sentido, framesMovimento.length);
			}
		}

		sprite = framesMovimento[frameMovimento];
	}

	// METODO QUE VERIFICA SE TEM CARGA NA CARROÇA
	public boolean temEspacoParaTronco() {
		return cabeCarga(ArvoreQuadrada.criarTroncoCarregavel(0, 0));

	}

	public boolean temEspacoParaPedra() {
		return cargaPedra.size() < CAPACIDADE_PEDRA;
	}

	private Point getPosicaoPedra(int indice) {
		Pedra pedra = cargaPedra.get(indice);
		int centro = getAreaCarga().x + (int) ((14 + 17 * (indice % PEDRAS_POR_CAMADA)) * Game.WORLD_SCALE);
		int base = getBaseCargaY() - (int) (10 * (indice / PEDRAS_POR_CAMADA) * Game.WORLD_SCALE);
		int alturaAteBase = (int) pedra.getHitbox().getMaxY() - pedra.getY();
		return new Point(centro - pedra.getLarguraVisual() / 2, base - alturaAteBase);
	}

	public Pedra entregarPedra(Player jogador) {
		if (cargaPedra.isEmpty() || estaSendoPuxada())
			return null;
		int ultimo = cargaPedra.size() - 1;
		Pedra pedra = cargaPedra.get(ultimo);
		Point posicao = getPosicaoPedra(ultimo);
		int x = pedra.getX();
		int y = pedra.getY();
		pedra.setX(posicao.x);
		pedra.setY(posicao.y);
		if (!jogador.iniciarPegarObjetoSolto(pedra)) {
			pedra.setX(x);
			pedra.setY(y);
			return null;
		}
		return cargaPedra.remove(ultimo);
	}

	// AREA DA CAÇAMBA, SEM INCLUIR O PUXADOR.
	public Rectangle getAreaCarga() {
		return new Rectangle(getX()+(esquerda?32:0), getY(), (int) (64 * Game.WORLD_SCALE), (int) (32 * Game.WORLD_SCALE));
	}

	// GET TRONCOS ACOMPANHAO A CAÇAMBA
	public int getBalancoCarga() {
		return (int) (BALANCO_CARGA[frameMovimento] * Game.WORLD_SCALE);
	}

	private int getBaseCargaY() {
		return getY() + (int) (16 * Game.WORLD_SCALE) + getBalancoCarga();
	}

	// GET POSIÇÃO DO TRONDO NA CARROÇA
	private java.awt.Point getPosicaoTronco(int indice) {

		Rectangle cacamba = getAreaCarga();
		return objetos.PilhaMadeira.posicao(cargaMadeira, indice, TRONCOS_POR_CAMADA,
				(int) (ESPACO_ENTRE_TRONCOS * Game.WORLD_SCALE), cacamba.x, cacamba.width, getBaseCargaY());
	}

	public ArvoreQuadrada entregarTronco(Player jogador) {
		if (cargaMadeira.isEmpty() || !(cargaMadeira.get(cargaMadeira.size() - 1) instanceof ArvoreQuadrada))
			return null;
		return (ArvoreQuadrada) entregarCarga(jogador);
	}

	public Objeto entregarCarga(Player jogador) {

		// PERMITE EMPILHAR ATÉ TRÊS TRONCOS NO OMBRO.
		if (cargaMadeira.isEmpty() || estaSendoPuxada() || (jogador.segurando && !jogador.temTransporteTroncos())
				|| jogador.pegando || jogador.colocando || jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
			return null;
		}

		// ACEITA O CONTATO DO CORPO DO JOGADOR COM A CAÇAMBA.
		java.awt.Rectangle contato = new java.awt.Rectangle(jogador.getX(), jogador.getY(),
				(int) (16 * Game.WORLD_SCALE), (int) (32 * Game.WORLD_SCALE));

		contato.grow(1, 1);

		if (!contato.intersects(getAreaCarga())) {
			return null;
		}

		int ultimo = cargaMadeira.size() - 1;
		Objeto tronco = cargaMadeira.get(ultimo);

		// CALCULA A POSICAO VISUAL DO TRONCO NO TOPO.
		// POSICAO EXATA EM QUE O TRONCO ESTA DESENHADO.
		Point posicao = getPosicaoTronco(ultimo);

		// GUARDA A POSICAO ANTERIOR CASO A PEGADA FALHE.
		int antigoX = tronco.getX();
		int antigoY = tronco.getY();

		tronco.setX(posicao.x);
		tronco.setY(posicao.y);

		// REUTILIZA A ANIMACAO DE PEGAR TRONCO.
		if (!jogador.iniciarPegarCargaOmbro(tronco)) {
			tronco.setX(antigoX);
			tronco.setY(antigoY);
			return null;
		}

		// SO REMOVE DA CARROCA QUANDO A PEGADA COMECA.
		cargaMadeira.remove(ultimo);
		tronco.vy = 0;

		return tronco;

	}

	public boolean guardarTronco(ArvoreQuadrada tronco) {
		return guardarCarga(tronco);
	}

	public boolean guardarCarga(Objeto tronco) {
		if (tronco instanceof Pedra pedra) {
			if (estaSendoPuxada() || !temEspacoParaPedra() || cargaPedra.contains(pedra)
					|| pedra.estaDestruido() || pedra.estaQuebrando())
				return false;
			pedra.vy = 0;
			pedra.pararTremor();
			cargaPedra.add(pedra);
			iniciarImpactoCarga();
			return true;
		}

		if (!objetos.PilhaMadeira.aceita(tronco) || estaSendoPuxada() || !cabeCarga(tronco)
				|| cargaMadeira.contains(tronco)) {
			return false;
		}

		tronco.vy = 0;
		cargaMadeira.add(tronco);
		iniciarImpactoCarga();
		return true;
	}

	// AS DUAS CARROÇAS SÃO CONSIDERADAS EM TRANSPORTE.
	public boolean estaSendoPuxada() {
		return condutor != null || (carrocaDaFrente != null && carrocaDaFrente.estaSendoPuxada());
	}

	// A LATERAL COBRE AS PERNAS DO JOGADOR DENTRO DA CAÇAMBA.
	public boolean deveFicarNaFrenteDoJogador() {
		return passageiro != null;
	}

	public boolean iniciarPuxada(Player jogador) {

		if (!podeIniciarPuxada(jogador)) {
			return false;
		}

		// NESTE SPRITE, O CABO FICA NA EXTREMIDADE DIREITA.
		Rectangle areaDoCabo = getAreaDoCabo();

		// O CABO DA CARROÇA TRASEIRA JÁ ESTÁ PRESO À DA FRENTE.
		if (carrocaDaFrente != null || estaSendoPuxada()) {
			return false;
		}

		// O JOGADOR PRECISA ESTAR COM AS MÃOS LIVRES E SEM EXECUTAR OUTRA AÇÃO.
		if (jogador.segurando || jogador.temTransporteTroncos() || jogador.pegando || jogador.colocando
				|| jogador.pegandoItem || jogador.estaUsandoFerramenta()) {
			return false;
		}

		if (!areaDoCabo.intersects(jogador.getHitbox())) {
			return false;
		}

		// ALINHA O CENTRO DO JOGADOR COM O MEIO DO PUXADOR.
		Rectangle corpoJogador = jogador.getHitbox();

		int ajusteX = (int) Math.round(areaDoCabo.getCenterX() - corpoJogador.getCenterX() + ajusteCabo());
		int destinoX = jogador.getX() + ajusteX;
		world.Scene cena = Game.sceneManager.getCurrentScene();
		if (cena.ambienteFechado()) {
			int offset = corpoJogador.x - jogador.getX();
			destinoX = Math.max(cena.getParedeEsquerdaVeiculos() - offset,
					Math.min(destinoX, cena.getParedeDireitaVeiculos() - corpoJogador.width - offset));
		}

		condutor = jogador;
		ultimoXcondutor = jogador.getX();
		alinhandoPuxada = true;

		condutor.setPuxandoCarroca(true);
        condutor.direcaoAtual=esquerda?condutor.esquerda:condutor.direita;
		condutor.iniciarAlinhamentoCarroca(destinoX);
		audios.Audio.tocarSegurarVeiculo();

		return true;

	}

	public void soltar() {
        giro=0;

		if (condutor != null) {
			// INTERROMPE O SOM DE MOVIMENTO AO SOLTAR A CARROÇA.
			audios.Audio.atualizarSomCarroca(false);

			condutor.setPuxandoCarroca(false);
			audios.Audio.tocarSoltarVeiculo();
		}

		condutor = null;
		alinhandoPuxada = false;
		atualizarAnimacao(0);
	}

	public Rectangle getAreaDoCabo() {
		Rectangle corpo = getHitbox();

		return new Rectangle(corpo.x + (esquerda?1:132), corpo.y, 27, corpo.height);

	}

	@Override
	public void tick() {
		super.tick();

		if (tempoSuspensao > 0) {
			tempoSuspensao--;
		}

		// A CARROÇA TRASEIRA É MOVIMENTADA PELA DA FRENTE.
		if (carrocaDaFrente != null) {
			if (!carrocaDaFrente.estaSendoPuxada()) {
				atualizarAnimacao(0);
			}
			return;
		}

		world.Scene cena = Game.sceneManager.getCurrentScene();
		int larguraCenario = cena.getLarguraCenario();

		// USA A LARGURA DO SPRITE COM A ESCALA DO JOGO.
		int larguraCarroca = (int) (80 * Game.WORLD_SCALE);
		orientarFila(cena,larguraCarroca);
        int extremoEsquerdo=Math.min(getX(),getUltimaCarroca().getX());
        int extremoDireito=Math.max(getX(),getUltimaCarroca().getX());
        if (!cena.ambienteFechado() && condutor != null && podeViajar(condutor)) {
			boolean saindoEsquerda = condutor.left && !condutor.right && extremoEsquerdo <= 0;

			boolean saindoDireita = condutor.right && !condutor.left && extremoDireito + larguraCarroca >= larguraCenario;

			if (saindoEsquerda || saindoDireita) {
				if(cena instanceof world.SceneRecursos recursos) recursos.sairComCarroca(saindoDireita);
				return;
			}
		}
		int limiteDireito = Math.max(cena.getParedeEsquerdaVeiculos(), cena.getParedeDireitaVeiculos() - larguraCarroca - (extremoDireito-getX()));
		// PROTEGE A ÚLTIMA CARROÇA DA FILA CONTRA A BORDA ESQUERDA.
		int limiteEsquerdo = cena.getParedeEsquerdaVeiculos() + getX()-extremoEsquerdo;

		// MANTEM A CARROCA INTEIRA DENTRO DO CENARIO.
		x = Math.max(limiteEsquerdo, Math.min(x, limiteDireito));

		if (!estaSendoPuxada()) {
			atualizarAnimacao(0);
			return;
		}
		if (cena.ambienteFechado() && condutor != null) {
			Rectangle corpo = condutor.getHitbox();
			int offset = corpo.x - condutor.getX();
			condutor.setX(Math.max(cena.getParedeEsquerdaVeiculos() - offset,
					Math.min(condutor.getX(), cena.getParedeDireitaVeiculos() - corpo.width - offset)));
		}

		// ESPERA O JOGADOR CHEGAR AO PUXADOR.
		if (alinhandoPuxada) {
			ultimoXcondutor = condutor.getX();

			if (!condutor.estaAlinhandoComCarroca()) {
				alinhandoPuxada = false;
			}

			atualizarAnimacao(0);
			return;
		}

		int posicaoAtual = condutor.getX();
		int deslocamentoDesejado = posicaoAtual - ultimoXcondutor;

		int posicaoAnterior = getX();
		int destinoX = posicaoAnterior + deslocamentoDesejado;

		int posicaoPermitida = Math.max(limiteEsquerdo, Math.min(destinoX, limiteDireito));

		int deslocamentoPermitido = posicaoPermitida - posicaoAnterior;

		setX(posicaoPermitida);

		// MOVIMENTA TODA A FILA PRESERVANDO A DISTÂNCIA ENTRE AS CARROÇAS.
		for (Carroca atual = carrocaDeTras; atual != null; atual = atual.carrocaDeTras) {

			atual.setX(atual.getX() + deslocamentoPermitido);
			atual.atualizarAnimacao(deslocamentoPermitido);
		}

		// DESFAZ NO JOGADOR A PARTE DO PASSO BLOQUEADA PELA BORDA.
		int excesso = deslocamentoDesejado - deslocamentoPermitido;

		if (excesso != 0) {
			condutor.setX(posicaoAtual - excesso);
		}

		ultimoXcondutor = condutor.getX();

		// A RODA SO GIRA SE A CARROCA REALMENTE SE MOVEU.
		atualizarAnimacao(deslocamentoPermitido);

		// TOCA O SOM SOMENTE QUANDO A CARROÇA REALMENTE SE MOVE.
		audios.Audio.atualizarSomCarroca(deslocamentoPermitido != 0 && !cena.jogadorEstaNaAgua());

	}

	// Considera os pixels da peça e do frame atual, ignorando margens
	// transparentes.
	private boolean cargaEscondida(Objeto carga, Point posicao) {
		int largura = Math.max(1, carga.getLarguraVisual());
		int altura = Math.max(1, carga.getHeight());
		if (mascaraCarga == null || mascaraCarga.getWidth() < largura || mascaraCarga.getHeight() < altura)
			mascaraCarga = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D mascara = mascaraCarga.createGraphics();
		try {
			mascara.setComposite(java.awt.AlphaComposite.Clear);
			mascara.fillRect(0, 0, mascaraCarga.getWidth(), mascaraCarga.getHeight());
			mascara.setComposite(java.awt.AlphaComposite.SrcOver);
			mascara.translate(-carga.getX(), -carga.getY());
			carga.render(mascara);
		} finally {
			mascara.dispose();
		}
		boolean temPixels = false;
		double escala = Game.WORLD_SCALE;
		for (int py = 0; py < altura; py++) {
			for (int px = 0; px < largura; px++) {
				if ((mascaraCarga.getRGB(px, py) >>> 24) < 128)
					continue;
				temPixels = true;
				int sx = (int) Math.floor((posicao.x + px - getX() - getDeslocamentoTremor()) / escala);
				int sy = (int) Math.floor((posicao.y + py - getY()) / escala);
				if (sx < 0 || sy < 0 || sx >= sprite.getWidth() || sy >= sprite.getHeight()
						|| (sprite.getRGB(sx, sy) >>> 24) < 250)
					return false;
			}
		}
		return temPixels;
	}

	@Override
	public void render(Graphics g) {
		java.awt.Graphics2D desenho = desenhoInterpolado(g);
		try {
            var primeira=getPrimeiraCarroca();
            if(primeira.giro>0) desenharGiro(desenho,primeira);
            else renderCorpoComCarga(desenho);
        }
		finally { desenho.dispose(); }
	}

	public void animarConclusaoConstrucao() {
		iniciarTremor();
	}

    private java.awt.Graphics2D desenhoInterpolado(Graphics g) {
		java.awt.Graphics2D desenho = (java.awt.Graphics2D)g.create();
		Carroca primeira = getPrimeiraCarroca();
		Player jogador = primeira.condutor;
		if (jogador != null) {
			double dx = Game.getJogadorVisualX(jogador) - jogador.getXPreciso();
			double escala = desenho.getTransform().getScaleX();
			// Usa a mesma referência de pixels para manter a distância visual dos engates.
			double tela = (primeira.getX() + dx) * escala + desenho.getTransform().getTranslateX();
			if (escala != 0) dx += (Math.round(tela) - tela) / escala;
			desenho.translate(dx, 0);
		}
        if(esquerda && primeira.giro==0){
            desenho.translate(2*getX()+getHitbox().width,0);
            desenho.scale(-1,1);
        }
        return desenho;
    }

	private boolean renderCarga(Graphics g) {
		java.awt.Point[] posicoes = objetos.PilhaMadeira.organizar(cargaMadeira, TRONCOS_POR_CAMADA,
				(int) (ESPACO_ENTRE_TRONCOS * Game.WORLD_SCALE), getX(), getAreaCarga().width,
				getBaseCargaY());
		boolean revelarCarga = !cargaMadeira.isEmpty() || !cargaPedra.isEmpty();
		for (int indice : objetos.PilhaMadeira.ordemDesenho(posicoes)) {
			Objeto tronco = cargaMadeira.get(indice);
			java.awt.Point posicao = posicoes[indice];
			if (revelarCarga && !cargaEscondida(tronco, posicao))
				revelarCarga = false;

			Graphics desenho = g.create();

			try {
				desenho.translate(posicao.x - tronco.getX(), posicao.y - tronco.getY());

				tronco.render(desenho);
			} finally {
				desenho.dispose();
			}
		}
		for (int i = 0; i < cargaPedra.size(); i++) {
			Pedra pedra = cargaPedra.get(i);
			Point posicao = getPosicaoPedra(i);
            if(esquerda)posicao.x-=32;
			if (revelarCarga && !cargaEscondida(pedra, posicao))
				revelarCarga = false;
			Graphics desenho = g.create();
			try {
				desenho.translate(posicao.x - pedra.getX(), posicao.y - pedra.getY());
				pedra.render(desenho);
			} finally {
				desenho.dispose();
			}
		}

		return revelarCarga;
    }

    private void renderCorpoComCarga(Graphics g){
        boolean revelarCarga=renderCarga(g);
        // Revela a carga somente enquanto nenhuma peça estiver visível.
		if (!revelarCarga || passageiro != null) {
			super.render(g);
		} else {
			java.awt.geom.Area cacamba = new java.awt.geom.Area(new Rectangle(getX(),getY(),getAreaCarga().width,getAreaCarga().height));
			// Preserva as duas rodas opacas na área sobreposta à caçamba.
			double escala = Game.WORLD_SCALE;
			for (int centroX : new int[] { 16, 48 }) {
				cacamba.subtract(new java.awt.geom.Area(
						new java.awt.geom.Ellipse2D.Double(getX() + getDeslocamentoTremor() + (centroX - 8) * escala,
								getY() + 10 * escala, 16 * escala, 16 * escala)));
			}
			java.awt.Graphics2D desenho = (java.awt.Graphics2D) g.create();
			try {
				java.awt.geom.Area fora = new java.awt.geom.Area(
						new Rectangle(getX() - 8, getY() - 8, (int) (sprite.getWidth() * Game.WORLD_SCALE) + 16,
								(int) (sprite.getHeight() * Game.WORLD_SCALE) + 16));
				fora.subtract(cacamba);
				desenho.clip(fora);
				super.render(desenho);
			} finally {
				desenho.dispose();
			}
			desenho = (java.awt.Graphics2D) g.create();
			try {
				desenho.clip(cacamba);
				desenho.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.40f));
				super.render(desenho);
			} finally {
				desenho.dispose();
			}
		}
	}

	// Só o puxador sobrepõe o condutor; a caçamba mantém sua camada no cenário.
	public void renderizarPuxadorNaFrente(Graphics g) {
		if (condutor == null || estaDestruido() || estaQuebrando())
			return;
		if(giro>0)return;
        int inicio = (int) (66 * Game.WORLD_SCALE);
		int largura = (int) (80 * Game.WORLD_SCALE) - inicio;
		Graphics desenho = desenhoInterpolado(g);
		try {
			desenho.clipRect(getX() + getDeslocamentoTremor() + inicio, getY(), largura,
					(int) (ALTURA_FRAME * Game.WORLD_SCALE));
			// Reutiliza o frame atual e a posição do corpo, sem redesenhar a carga.
			super.render(desenho);
		} finally {
			desenho.dispose();
		}
	}

	// SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
	@Override
	public void salvarEstado(save.DadosSave d, String c) {
		super.salvarEstado(d, c);
        d.logico(c+".aluguel",aluguel);
        d.logico(c+".esquerda",esquerda);

		d.inteiro(c + ".golpesEngate", golpesEngate);
		save.ObjetosSave.salvarLista(d, c + ".madeira", cargaMadeira);
		save.ObjetosSave.salvarLista(d, c + ".pedra", cargaPedra);
		d.texto(c + ".frente", carrocaDaFrente == null ? "" : carrocaDaFrente.getIdSave());
		d.texto(c + ".tras", carrocaDeTras == null ? "" : carrocaDeTras.getIdSave());
		d.texto(c + ".alvo", alvoEngate == null ? "" : alvoEngate.getIdSave());
	}

	// RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
	@Override
	public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
		super.carregarEstado(d, c, cena, contexto);
        aluguel=d.contem(c+".aluguel") && d.logico(c+".aluguel");
        esquerda=d.contem(c+".esquerda") && d.logico(c+".esquerda");

		golpesEngate = d.intervalo(c + ".golpesEngate", 0, 5);
		cargaMadeira.clear();
		cargaMadeira.addAll(save.ObjetosSave.lerLista(d, c + ".madeira", Objeto.class, cena, contexto,
				TRONCOS_POR_CAMADA * (64 / 5)));
		cargaPedra.clear();
		cargaPedra.addAll(save.ObjetosSave.lerLista(d, c + ".pedra", Pedra.class, cena, contexto, CAPACIDADE_PEDRA));
		for (Objeto tronco : cargaMadeira)
			if (!objetos.PilhaMadeira.aceita(tronco))
				throw new IllegalArgumentException("Tronco inválido na carroça.");
		String frente = d.texto(c + ".frente"), tras = d.texto(c + ".tras"), alvo = d.texto(c + ".alvo");
		contexto.depois(() -> {
			carrocaDaFrente = contexto.carroca(frente);
			carrocaDeTras = contexto.carroca(tras);
			alvoEngate = contexto.carroca(alvo);
		});
	}

	// REJEITA ENGATES QUE FORMARIAM UM CICLO OU UMA FILA INVÁLIDA.
	public void validarEngatesSave() {
		if ((carrocaDaFrente != null && carrocaDaFrente.carrocaDeTras != this)
				|| (carrocaDeTras != null && carrocaDeTras.carrocaDaFrente != this) || alvoEngate == this)
			throw new IllegalArgumentException("Engate inconsistente.");
		java.util.Set<Carroca> vistas = new java.util.HashSet<>();
		for (Carroca atual = this; atual != null; atual = atual.carrocaDaFrente) {
			if (!vistas.add(atual) || vistas.size() > MAXIMO_CARROCAS)
				throw new IllegalArgumentException("Fila de carroças inválida.");
		}
	}

}
