package audios;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public class Audio {
	// MANTÉM A SAÍDA ATIVA PARA O DRIVER NÃO ACORDAR NA PRIMEIRA COLETA.
	private static Clip saidaSilenciosa;
	private static boolean pausado;

	private static float volumeSerraAtual;

	// SOM DA NAVEGAÇÃO DO CURSOR NO INVENTÁRIO.
	private static final EfeitoSonoro DIRECIONAL = new EfeitoSonoro("/audios/efeitos/direcional.wav", 90);
	private static final EfeitoSonoro VOZ_LENHADOR = new EfeitoSonoro("/audios/efeitos/xp.wav", 44, 0.82f, 1250, 2, 1.5f);
    public static void tocarPalavraLenhador() { if (!pausado) VOZ_LENHADOR.tocar(); }
    private static final EfeitoSonoro XP_ESTUDO = new EfeitoSonoro("/audios/efeitos/xp.wav", 38, 1f, 2_500);
	private static final EfeitoSonoro MOEDA = new EfeitoSonoro("/audios/efeitos/coinBuy.wav",420,1f,180,5);
    private static final EfeitoSonoro RECOMPENSA = new EfeitoSonoro("/audios/efeitos/recompensa.wav");
    private static final EfeitoSonoro CONCLUIR_ESTUDO = new EfeitoSonoro("/audios/efeitos/concluiestudo.wav");
	private static final EfeitoSonoro CONCLUIR_FABRICACAO = new EfeitoSonoro("/audios/efeitos/concluiestudo.wav");

	// EFEITO TOCADO QUANDO COMEÇA A COLETA DO ITEM.
	private static final EfeitoSonoro COLETAR = new EfeitoSonoro("/audios/efeitos/coletandoItens.wav");

	// EFEITO TOCADO AO COLOCAR UM ITEM EM UM SLOT DO INVENTÁRIO.
	private static final EfeitoSonoro COLOCAR_NO_SLOT = new EfeitoSonoro("/audios/efeitos/inventarioDevolver.wav");

	// EFEITO TOCANDO QUANDO O ITEM É LANÇADO PARA O CENÁRIO.
	private static final EfeitoSonoro TRITURAR = new EfeitoSonoro("/audios/efeitos/triturar.wav");
	private static final EfeitoSonoro BENTO = new EfeitoSonoro("/audios/efeitos/metalAgudo.wav",440,0.94f,0,2,0.24f);
    private static final EfeitoSonoro LINGOTE_NA_BIGORNA = new EfeitoSonoro("/audios/efeitos/metalAgudo.wav");
	private static final EfeitoSonoro JOGAR = new EfeitoSonoro("/audios/efeitos/jogandoItens.wav");

	private static final EfeitoSonoro MARRETA_NO_CHAO = new EfeitoSonoro("/audios/efeitos/batendo-na-areia.wav");
	private static final EfeitoSonoro PICARETA_NO_CHAO = new EfeitoSonoro("/audios/efeitos/batendo-na-areia.wav");

	// EFEITO TOCADO AO PEGAR UM OBJETO PARA CARREGAR.
	private static final EfeitoSonoro PEGAR_BLOCO = new EfeitoSonoro("/audios/efeitos/coletandoItens2.wav");
	private static final EfeitoSonoro PEGAR_BLOCO_ESTUDO = new EfeitoSonoro("/audios/efeitos/coletandoItens2.wav");
	private static final EfeitoSonoro MACHADO_NA_MADEIRA = new EfeitoSonoro("/audios/efeitos/machadoNaMadeira.wav");
    private static final EfeitoSonoro CORTE_LENHA = new EfeitoSonoro("/audios/efeitos/machadoCortandoLenha.wav");
	private static final EfeitoSonoro PICARETA_NA_PEDRA = new EfeitoSonoro("/audios/efeitos/picaretaNaPedra.wav");
	private static final EfeitoSonoro MARRETA_NA_PEDRA = new EfeitoSonoro("/audios/efeitos/MarretaNaPedra.wav");

	// TODO OBJETO NA MAO QUANDO COLOCADO NO CHAO FARA ESSE SOM
	private static final String SOM_ATERRISSAGEM = "/audios/efeitos/tronconochao.wav";
	private static final EfeitoSonoro COLOCAR_OBJETO = new EfeitoSonoro(SOM_ATERRISSAGEM);
	private static final EfeitoSonoro COLOCAR_BLOCO_ESTUDO = new EfeitoSonoro(SOM_ATERRISSAGEM);

	private static final EfeitoSonoro ANDANDO_NA_GRAMA = new EfeitoSonoro("/audios/efeitos/andandoNaGrama.wav", 240, 1f, 459, 4, 1.4f);

	// EFEITO ANDANDO NA AREIA
	private static final EfeitoSonoro ANDANDO_NA_AREIA = new EfeitoSonoro("/audios/efeitos/andandoNaAreia.wav", 180,
			2f);

	// EFEITO TOCADO QUANDO A ARVORE CAIR
	private static final EfeitoSonoro ARVORE_CAINDO = new EfeitoSonoro("/audios/efeitos/arvoreCaindo.wav", 0, 2.0f);
	private static final EfeitoSonoro MADEIRA_QUEBRANDO = new EfeitoSonoro("/audios/efeitos/maderiaquebrando.wav");

	private static final EfeitoSonoro PEDRA_DESTRUINDO = new EfeitoSonoro("/audios/efeitos/destroipedra.wav");
	static {
		PEDRA_DESTRUINDO.definirVolume(0.3f);
	}

	// EFEITOS CARROÇA
	private static final EfeitoSonoro SEGURAR_VEICULO = new EfeitoSonoro("/audios/efeitos/segurarVeiculo.wav");
	private static final EfeitoSonoro SOLTAR_VEICULO = new EfeitoSonoro("/audios/efeitos/sairdoVeiculo.wav");
	// SOM CONTÍNUO DA CARROÇA EM MOVIMENTO.
	private static final EfeitoSonoro CARROCA_ANDANDO = new EfeitoSonoro("/audios/efeitos/carrocaandando-_2_.wav");
	static {
		CARROCA_ANDANDO.definirVolume(0.5f);
	}

	private static final EfeitoSonoro ABRIR_BAU = new EfeitoSonoro("/audios/efeitos/abrirBau.wav");
	private static final EfeitoSonoro FECHAR_BAU = new EfeitoSonoro("/audios/efeitos/fecharBau.wav");

	// SOM TOCADO QUANDO ALGO É CONTRUIDO
	private static final EfeitoSonoro CONSTRUCAO_CONCLUIDA = new EfeitoSonoro("/audios/efeitos/segurarVeiculo.wav");
	// SOM TOCADO QUANDO A LONGARINA RECEBE UM MATERIAL.
	private static final EfeitoSonoro CONFIRMAR_MATERIAL = new EfeitoSonoro("/audios/efeitos/confirmar.wav", 180);
	// SOM DE CONFIRMAÇÃO DO MENU, ATIVO COM O INVENTÁRIO ABERTO.
	private static final EfeitoSonoro CONFIRMAR_MENU = new EfeitoSonoro("/audios/efeitos/confirmar.wav");
	private static final EfeitoSonoro ENTRADA_NA_AGUA = new EfeitoSonoro("/audios/efeitos/pulando-na-aqua.wav", 0, 1f, 328, 1);
	private static final EfeitoSonoro NADO_SUPERFICIE = new EfeitoSonoro("/audios/efeitos/nadando.wav", 0, 1f, 328, 1);
	private static final EfeitoSonoro NADO_BREVE = new EfeitoSonoro("/audios/efeitos/nadando.wav", 1000, 1f, 328, 1);
	private static final EfeitoSonoro CANCELAR = new EfeitoSonoro("/audios/efeitos/cancelar.wav", 0, 1f, 328, 1);
	private static final EfeitoSonoro SIM = new EfeitoSonoro("/audios/efeitos/sim.wav", 0, 1f, 328, 1);
	private static final EfeitoSonoro JUMP = new EfeitoSonoro("/audios/efeitos/jump2.wav");
	private static final EfeitoSonoro SERRACIRCULAR = new EfeitoSonoro("/audios/efeitos/serraCircular.wav");
	// CARREGA O SOM DA PORTA UMA ÚNICA VEZ.
	private static final EfeitoSonoro ABRIR_PORTA = new EfeitoSonoro("/audios/efeitos/PortaAbrindo.wav");
	// PASSO NA MADEIRA: UM TOQUE CURTO POR PISADA.
	private static final EfeitoSonoro ANDANDO_NA_MADEIRA = new EfeitoSonoro("/audios/efeitos/walkWood.wav", 180);
	static {
		ANDANDO_NA_MADEIRA.definirVolume(0.5f);
	}
	// TOQUE CURTO A CADA MOVIMENTO DE SUBIDA.
	private static final EfeitoSonoro SUBINDO_ESCADA = new EfeitoSonoro("/audios/efeitos/sudindo-escada.wav", 120);
	private static final EfeitoSonoro SENTAR_CADEIRA = new EfeitoSonoro("/audios/efeitos/tronconochao.wav");
	private static final EfeitoSonoro MANOBRA_BARCO = new EfeitoSonoro("/audios/efeitos/boutsompartida.wav", 2900, 1f, 328, 1);
	private static final EfeitoSonoro SERROTE_SERRANDO = new EfeitoSonoro("/audios/efeitos/serrote (1).wav");
	private static final EfeitoSonoro FOGO_FORNALHA = new EfeitoSonoro("/audios/efeitos/FornalhaFogo.wav", 0, 1f, 328, 1);
	private static final EfeitoSonoro PEDERNEIRA = new EfeitoSonoro("/audios/efeitos/pedraBatendo.wav");
	private static final EfeitoSonoro CHUVA = new EfeitoSonoro("/audios/efeitos/chuva-na-rua.wav", 0, 1f, 0, 1);
	private static final EfeitoSonoro CHUVA_INTERIOR = new EfeitoSonoro("/audios/efeitos/chuva-lugar-fechado.wav", 0, 1f, 0, 1);
	static {
		CHUVA.definirPontosLoop(5, 50);
		CHUVA_INTERIOR.definirPontosLoop(5, 50);
	}

	public enum AmbienteChuva { EXTERIOR, INTERIOR, SILENCIOSO }

	public static synchronized void atualizarSomChuva(float intensidade, AmbienteChuva ambiente, float segundosFimChuva) {
		if (intensidade <= 0f) {
			pararSomChuva();
			return;
		}

		if (ambiente != AmbienteChuva.EXTERIOR) CHUVA.definirLoopPausado(true);
		if (ambiente != AmbienteChuva.INTERIOR) CHUVA_INTERIOR.definirLoopPausado(true);
		if (ambiente == AmbienteChuva.SILENCIOSO) return;

		EfeitoSonoro efeito = ambiente == AmbienteChuva.INTERIOR ? CHUVA_INTERIOR : CHUVA;
		efeito.definirVolume(intensidade * 0.225f);
		if (intensidade < 1f) efeito.tocarTrechoFinal(intensidade * segundosFimChuva);
		else efeito.atualizarLoop(true);
		efeito.definirLoopPausado(false);
	}

	public static synchronized void pausarSomChuva() {
		CHUVA.definirLoopPausado(true);
		CHUVA_INTERIOR.definirLoopPausado(true);
	}

	public static synchronized void pararSomChuva() {
		CHUVA.atualizarLoop(false);
		CHUVA_INTERIOR.atualizarLoop(false);
	}

	public static synchronized void atualizarSomFornalhas(float volume) {
		// Volume original da gravação perto da fornalha, com redução pela distância.
		FOGO_FORNALHA.definirVolume(volume / 0.07f);
		FOGO_FORNALHA.atualizarLoop(volume > 0f && !pausado);
	}

	public static synchronized void atualizarSomPederneira(boolean usando) {
		PEDERNEIRA.atualizarLoop(usando && !pausado);
	}

	// REPRODUZ UMA VEZ NO INICIO DA QUEDA, JUNTO DO PRIMEIRO FRAME.
	public static void tocarArvoreCaindo() {
		ARVORE_CAINDO.tocar();
	}

	public static void tocarPedraDestruindo() {
		PEDRA_DESTRUINDO.tocar();
	}

	public static void tocarMadeiraQuebrando() {
		MADEIRA_QUEBRANDO.tocar();
	}

	public static void tocarColocarObjeto() {
		COLOCAR_OBJETO.tocar();
	}

	public static void tocarSegurarVeiculo() {
		SEGURAR_VEICULO.tocar();
	}

	public static void tocarSoltarVeiculo() {
		SOLTAR_VEICULO.tocar();
	}

	public static void tocarConstrucaoConcluida() {
		CONSTRUCAO_CONCLUIDA.tocar();
	}

	public static void tocarConfirmarMaterial() {
		CONFIRMAR_MATERIAL.tocar();
	}

	public static synchronized void atualizarSomCarroca(boolean andando) {
		CARROCA_ANDANDO.atualizarLoop(andando && !pausado);
	}

	public static void tocarJump() {
		JUMP.tocar();
	}

	public static void tocarAbrirPorta() {
		ABRIR_PORTA.tocar();
	}

	public static void serraCircular() {
		SERRACIRCULAR.definirVolume(volumeSerraAtual);
		SERRACIRCULAR.tocar();
	}

	public static void pararSerraCircular() {
		SERRACIRCULAR.parar();
	}

	public static void ajustarVolumeSerra(float volume) {
		volumeSerraAtual = volume;
		SERRACIRCULAR.definirVolume(volume);
	}

	public static void tocarAbrirBau() {
		ABRIR_BAU.tocar();
	}

	public static void tocarFecharBau() {
		FECHAR_BAU.tocar();
	}

	public static void tocarSubindoEscada() {
		if (!pausado) {
			SUBINDO_ESCADA.tocar();
		}
	}

	public static void tocarSentarCadeira() {
		SENTAR_CADEIRA.tocar();
	}

	public static void tocarManobraBarco() {
		MANOBRA_BARCO.tocar();
	}

	public static void pararSomManobraBarco() {
		MANOBRA_BARCO.parar();
	}

	public static synchronized void atualizarSomSerrote(boolean serrando) {
		SERROTE_SERRANDO.atualizarLoop(serrando && !pausado);
	}

	// CHAMADO SOMENTE QUANDO O OBJETO CONFIRMA UM GOLPE VALIDO.
    public static void tocarCorteLenha() {
        CORTE_LENHA.tocar();
    }
	public static void tocarImpactoFerramenta(items.TipoItem ferramenta) {
		switch (ferramenta) {
		case MACHADO:
			MACHADO_NA_MADEIRA.tocar();
			break;
		case PICARRETA:
			PICARETA_NA_PEDRA.tocar();
			break;
		case MARRETA:
			MARRETA_NA_PEDRA.tocar();
			break;
		default:
			break;
		}
	}

	// SOM DO GOLPE QUANDO NÃO ENCONTRA UM ALVO.
	public static void tocarImpactoNoChao(items.TipoItem ferramenta) {
		switch (ferramenta) {
		case MACHADO:
		case MARRETA:
			MARRETA_NO_CHAO.tocar();
			break;
		case PICARRETA:
			PICARETA_NO_CHAO.tocar();
			break;
		default:
			break;
		}
	}

	public static synchronized void definirPausado(boolean pausar) {

		if (pausado == pausar) {
			return;
		}

		pausado = pausar;
		if (pausar) {
			CARROCA_ANDANDO.atualizarLoop(false);
		}

		if (pausar) {
			CARROCA_ANDANDO.atualizarLoop(false);
			SERROTE_SERRANDO.atualizarLoop(false);
			FOGO_FORNALHA.atualizarLoop(false);
			PEDERNEIRA.atualizarLoop(false);
			pararSonsDeNado();
		}

		ANDANDO_NA_GRAMA.definirPausado(pausar);
		ANDANDO_NA_AREIA.definirPausado(pausar);
		ANDANDO_NA_MADEIRA.definirPausado(pausar); // PAUSA OS PASSOS AO ABRIR O MENU OU TROCAR DE CENA.

		// PAUSA SOMENTE OS SONS DAS ACOES NO CENARIO.
		JOGAR.definirPausado(pausar);
		TRITURAR.definirLoopPausado(pausar);
		PEGAR_BLOCO.definirPausado(pausar);
		MACHADO_NA_MADEIRA.definirPausado(pausar);
        CORTE_LENHA.definirPausado(pausar);
		PICARETA_NA_PEDRA.definirPausado(pausar);
		MARRETA_NA_PEDRA.definirPausado(pausar);
        BENTO.definirPausado(pausar);
		ARVORE_CAINDO.definirPausado(pausar);
		PICARETA_NO_CHAO.definirPausado(pausar);
		MARRETA_NO_CHAO.definirPausado(pausar);
		PEDRA_DESTRUINDO.definirPausado(pausar);
		MADEIRA_QUEBRANDO.definirPausado(pausar);
		COLOCAR_OBJETO.definirPausado(pausar);
		SEGURAR_VEICULO.definirPausado(pausar);
		SOLTAR_VEICULO.definirPausado(pausar);
		CONSTRUCAO_CONCLUIDA.definirPausado(pausar);
		CONFIRMAR_MATERIAL.definirPausado(pausar);
		JUMP.definirPausado(pausar);
		SERRACIRCULAR.definirPausado(pausar);
		SUBINDO_ESCADA.definirPausado(pausar);
		MANOBRA_BARCO.definirPausado(pausar);
		ENTRADA_NA_AGUA.definirPausado(pausar);
		CANCELAR.definirPausado(pausar);

	}

	public static void tocarPegarBloco() {
		PEGAR_BLOCO.tocar();
	}

	public static void tocarPegarBlocoEstudo() {
		PEGAR_BLOCO_ESTUDO.tocar();
	}

	public static void tocarColocarBlocoEstudo() {
		COLOCAR_BLOCO_ESTUDO.tocar();
	}

	public static void tocarPassoNaGrama() {
		if (!pausado) ANDANDO_NA_GRAMA.tocar();
	}

	public static void tocarPassoNaAreia() {
		if (!pausado) {
			ANDANDO_NA_AREIA.tocar();
		}
	}

	public static void tocarPassoNaMadeira() {
		if (!pausado) {
			ANDANDO_NA_MADEIRA.tocar();
		}
	}

	// IMPEDE A CRIAÇÃO DE OBJETOS DESTA CLASSE
	private Audio() {

	}

	// CJAMAR ESTE MÉTODO FORÇA O CARREGAMENTODOS EFEITOS
	public static synchronized void carregar() {
		if (saidaSilenciosa != null)
			return;
		try {
			AudioFormat formato = new AudioFormat(48000, 16, 1, true, false);
			saidaSilenciosa = AudioSystem.getClip();
			// PCM COM ZEROS: PREPARA O DISPOSITIVO SEM TOCAR UM EFEITO.
			saidaSilenciosa.open(formato, new byte[9600], 0, 9600);
			saidaSilenciosa.loop(Clip.LOOP_CONTINUOUSLY);
			Runtime.getRuntime().addShutdownHook(new Thread(Audio::fechar, "fechar-audio"));

			// ESPERA SOMENTE NA ABERTURA DO JOGO, NUNCA DURANTE UMA COLETA.
			long limite = System.nanoTime() + 1_000_000_000L;
			while (saidaSilenciosa.getLongFramePosition() < 960 && System.nanoTime() < limite) {
				Thread.sleep(5);
			}
		} catch (InterruptedException erro) {
			Thread.currentThread().interrupt();
		} catch (Exception erro) {
			if (saidaSilenciosa != null)
				saidaSilenciosa.close();
			saidaSilenciosa = null;
			System.err.println("Não foi possível preparar a saída de áudio: " + erro.getMessage());
		}
	}

	public static synchronized void fechar() {

		if (saidaSilenciosa != null) {
			saidaSilenciosa.close();
			saidaSilenciosa = null;
		}
		COLETAR.fechar();
		DIRECIONAL.fechar();
		XP_ESTUDO.fechar();
        VOZ_LENHADOR.fechar();
		RECOMPENSA.fechar();
        MOEDA.fechar();
        CONCLUIR_ESTUDO.fechar();
		CONCLUIR_FABRICACAO.fechar();
		COLOCAR_NO_SLOT.fechar();
		JOGAR.fechar();
		TRITURAR.fechar();
		PEGAR_BLOCO.fechar();
		PEGAR_BLOCO_ESTUDO.fechar();
		MACHADO_NA_MADEIRA.fechar();
        CORTE_LENHA.fechar();
		PICARETA_NA_PEDRA.fechar();
		MARRETA_NA_PEDRA.fechar();
        BENTO.fechar();
		ARVORE_CAINDO.fechar();
		MARRETA_NO_CHAO.fechar();
		PICARETA_NO_CHAO.fechar();
		ANDANDO_NA_GRAMA.fechar();
		ANDANDO_NA_AREIA.fechar();
		PEDRA_DESTRUINDO.fechar();
		MADEIRA_QUEBRANDO.fechar();
		COLOCAR_OBJETO.fechar();
		COLOCAR_BLOCO_ESTUDO.fechar();
		SEGURAR_VEICULO.fechar();
		SOLTAR_VEICULO.fechar();
		CONSTRUCAO_CONCLUIDA.fechar();
		CONFIRMAR_MATERIAL.fechar();
		CONFIRMAR_MENU.fechar();
		ENTRADA_NA_AGUA.fechar();
		NADO_SUPERFICIE.fechar();
		NADO_BREVE.fechar();
		CANCELAR.fechar();
		SIM.fechar();
		CARROCA_ANDANDO.fechar();
		JUMP.fechar();
		SERRACIRCULAR.fechar();
		ABRIR_BAU.fechar();
		FECHAR_BAU.fechar();
		ABRIR_PORTA.fechar();
		ANDANDO_NA_MADEIRA.fechar();
		SUBINDO_ESCADA.fechar();
		SENTAR_CADEIRA.fechar();
		MANOBRA_BARCO.fechar();
		SERROTE_SERRANDO.fechar();
		FOGO_FORNALHA.fechar();
		CHUVA.fechar();
		CHUVA_INTERIOR.fechar();
		PEDERNEIRA.fechar();
	}

	// METODO QUE REPRODUZ O SOM DE COLETA
	public static void tocarColeta() {
		COLETAR.tocar();
	}

	// REUTILIZA O SOM DE CONFIRMAÇÃO AO ABRIR UMA CATEGORIA.
	public static void tocarConfirmar() {
		// LIBERA O SOM DE CONFIRMAÇÃO DO MENU.
		CONFIRMAR_MENU.tocar();
	}

	public static void tocarDirecional() {
		DIRECIONAL.tocar();
	}

	public static void tocarEntradaNaAgua() { ENTRADA_NA_AGUA.tocar(); }

	public static void atualizarSomNado(boolean nadando) { NADO_SUPERFICIE.atualizarLoop(nadando && !pausado); }

	public static void tocarNadoBreve() {
		atualizarSomNado(false);
		NADO_BREVE.tocar();
	}

	public static void pararSonsDeNado() {
		NADO_SUPERFICIE.atualizarLoop(false);
		NADO_BREVE.parar();
	}

	public static void tocarCancelar() { CANCELAR.tocar(); }

	public static void tocarSim() { SIM.tocar(); }

	public static void tocarXpEstudo() {
		XP_ESTUDO.tocar();
	}

	public static void tocarMoeda(){ MOEDA.tocar(); }
    public static void tocarRecompensa() { if (!pausado) RECOMPENSA.tocar(); }

    public static void tocarConcluirEstudo() {
		CONCLUIR_ESTUDO.tocar();
	}

	public static void tocarConcluirFabricacao() {
		CONCLUIR_FABRICACAO.definirVolume(0.5f);
		CONCLUIR_FABRICACAO.tocar();
	}

	public static void tocarColocarNoSlot() {
		COLOCAR_NO_SLOT.tocar();
	}

	// METODO QUE REPRODUZ O SOM DE JOGAR
	public static void atualizarSomTriturador(boolean ativo, float volume) {
		TRITURAR.definirVolume(volume*4.25f);
		TRITURAR.atualizarLoop(ativo);
	}

	public static void tocarMarteloBento(){if(!pausado)BENTO.tocar();}
    public static void tocarLingoteNaBigorna() { LINGOTE_NA_BIGORNA.tocar(); }

	public static void tocarDescartar() {
		JOGAR.tocar();
	}

	public static EfeitoSonoro getArvoreCaindo() {
		return ARVORE_CAINDO;
	}
}
