package audios;

import java.net.URL;
import java.util.Arrays;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
public class EfeitoSonoro {

	// SOBREPOSIÇÃO LIMITADA, SEM FILA DE REPRODUÇÕES ATRASADAS.
	private static final int TOTAL_CANAIS = 4;
	private boolean pausado;
	private final boolean[] retomarCanal;
	private final int[] posicaoPausa;
	private boolean reproduzindoLoop;
	private boolean trechoFinal;
	private float volumeAplicado = -1f;
	
	
	// CADA CLIP GUARDA O ÁUDIO CARREGANDO NA MEMÓRIA
	private final Clip[] canais;

	private boolean fechado;
	private final long[] ordemInicio;
	private long sequencia;

	// CARREGA O MESMO ARQUIVO NOS CANAIS DIPONÍVEIS
	public EfeitoSonoro(String caminho) {
		this(caminho, 0);
	}

	public EfeitoSonoro(String caminho, int duracaoMaximaMs) {
		this(caminho, duracaoMaximaMs, 1.0f);
	}

	public EfeitoSonoro(String caminho, int duracaoMaximaMs, float velocidade) {
		this(caminho, duracaoMaximaMs, velocidade, 328);
	}

	EfeitoSonoro(String caminho, int duracaoMaximaMs, float velocidade, int limiarInicio) {
		this(caminho, duracaoMaximaMs, velocidade, limiarInicio, TOTAL_CANAIS);
	}

	EfeitoSonoro(String caminho, int duracaoMaximaMs, float velocidade, int limiarInicio, int totalCanais) {
        this(caminho,duracaoMaximaMs,velocidade,limiarInicio,totalCanais,1f);
    }

    EfeitoSonoro(String caminho,int duracaoMaximaMs,float velocidade,int limiarInicio,int totalCanais,float ganhoPcm) {
		canais = new Clip[totalCanais];
		retomarCanal = new boolean[totalCanais];
		posicaoPausa = new int[totalCanais];
		ordemInicio = new long[totalCanais];
		if (!Float.isFinite(velocidade) || velocidade <= 0)
			throw new IllegalArgumentException("VELOCIDADE DO AUDIO DEVE SER POSITIVA");

		URL arquivo = EfeitoSonoro.class.getResource(caminho);

		if (arquivo == null) {
			System.out.println("audio não encontrado " + caminho);
			return;
		}

		try (AudioInputStream entrada = AudioSystem.getAudioInputStream(arquivo)) {
			AudioFormat formato = entrada.getFormat();
			byte[] dados = entrada.readAllBytes();
            if (ganhoPcm!=1f && AudioFormat.Encoding.PCM_SIGNED.equals(formato.getEncoding())
                    && formato.getSampleSizeInBits()==16 && !formato.isBigEndian()) {
                for (int p=0;p+1<dados.length;p+=2) {
                    int amostra=(short)((dados[p]&255) | (dados[p+1]<<8));
                    int valor=Math.clamp(Math.round(amostra*ganhoPcm),Short.MIN_VALUE,Short.MAX_VALUE);
                    dados[p]=(byte)valor;
                    dados[p+1]=(byte)(valor>>8);
                }
            }
			int frameInicial = encontrarInicioAudivel(dados, formato, limiarInicio);
			// CARREGA SOMENTE O TRECHO ÚTIL: NÃO PRECISA BUSCAR O ATAQUE AO TOCAR.
			dados = Arrays.copyOfRange(dados, frameInicial * formato.getFrameSize(), dados.length);
			// 2X REPRODUZ AS MESMAS AMOSTRAS NA METADE DO TEMPO, SEM ALTERAR O WAV ORIGINAL.
			// A VELOCIDADE PADRAO E 1X; ACELERAR TAMBEM ELEVA O TOM DO SOM.
			if (velocidade != 1.0f) {
				formato = new AudioFormat(formato.getEncoding(), formato.getSampleRate() * velocidade,
						formato.getSampleSizeInBits(), formato.getChannels(), formato.getFrameSize(),
						formato.getFrameRate() * velocidade, formato.isBigEndian());
			}
			if (duracaoMaximaMs > 0 && AudioFormat.Encoding.PCM_SIGNED.equals(formato.getEncoding())
					&& formato.getSampleSizeInBits() == 16 && !formato.isBigEndian()) {
				int tamanhoFrame = formato.getFrameSize();
				int frames = Math.min(dados.length / tamanhoFrame,
						Math.max(1, (int) (formato.getFrameRate() * duracaoMaximaMs / 1000)));
				dados = Arrays.copyOf(dados, frames * tamanhoFrame);
				// FADE DE 8 MS NO FINAL DO TOQUE PARA EVITAR ESTALO NO CORTE.
				int fade = Math.min(frames, Math.max(1, (int) (formato.getFrameRate() * 0.008)));
				for (int f = frames - fade; f < frames; f++) {
					double ganho = (frames - 1 - f) / (double) Math.max(1, fade - 1);
					for (int c = 0; c < formato.getChannels(); c++) {
						int p = f * tamanhoFrame + c * 2;
						int amostra = (short) ((dados[p] & 255) | ((dados[p + 1] & 255) << 8));
						int valor = (int) (amostra * ganho);
						dados[p] = (byte) valor;
						dados[p + 1] = (byte) (valor >> 8);
					}
				}
			}
			for (int i = 0; i < canais.length; i++) {

				canais[i] = AudioSystem.getClip();
				// CARREGA O ÁUDIO NA MEMÓRIA PARA TOCAR SEM RELER O WAV.
				canais[i].open(formato, dados, 0, dados.length);
			}
		} catch (Exception erro) {
			// LIBERA OS CANAIS SE NÃO FOR POSSIVEL CARREGAR O EFEITO.
			fechar();

			// UMA FALHA NO SOM NÃOIMPEDE OJOGO DE CONTINUAR.
			System.err.println("ERRO AO CARREGAR ÁUDIO " + caminho);
			erro.printStackTrace();
		}

	}

	public synchronized void definirPausado(boolean pausar) {
	    if (fechado || pausado == pausar) {
	        return;
	    }

	    pausado = pausar;

	    for (int i = 0; i < canais.length; i++) {
	        Clip canal = canais[i];

			if (canal == null || ordemInicio[i] == 0) {
	            continue;
	        }

	        if (pausar) {
	            // INCLUI SONS RECEM-INICIADOS QUE O DRIVER AINDA VAI TOCAR.
	            retomarCanal[i] = canal.getFramePosition() < canal.getFrameLength();
	            if (!retomarCanal[i]) continue;

	            canal.stop();
	            posicaoPausa[i] = canal.getFramePosition();
	        } else {
	            // SO RETOMA OS SONS QUE AINDA NAO TINHAM TERMINADO.
	            if (retomarCanal[i]
	                    && posicaoPausa[i] < canal.getFrameLength()) {
	                canal.setFramePosition(posicaoPausa[i]);
	                canal.start();
	            }

	            retomarCanal[i] = false;
	        }
	    }
	}
	
	// METODO REPRODU O EFEITO UMA VEZ.
	public synchronized void tocar() {
		if (fechado || pausado || canais[0] == null) {
			return;
		}
		
		int escolhido = 0;
		for (int i = 0; i < canais.length; i++) {
			// UM CANAL RECÉM-INICIADO CONTINUA RESERVADO ENQUANTO O DRIVER ACORDA.
			if (ordemInicio[i] == 0 || (!canais[i].isRunning()
					&& canais[i].getLongFramePosition() >= canais[i].getFrameLength())) {
				escolhido = i;
				break;
			}
			if (ordemInicio[i] < ordemInicio[escolhido]) escolhido = i;
		}
		Clip canal = canais[escolhido];
		// SE TODOS ESTÃO OCUPADOS, SUBSTITUI SOMENTE O MAIS ANTIGO.
		canal.stop();
		canal.flush();
		canal.setFramePosition(0);
		ordemInicio[escolhido] = ++sequencia;
		canal.start();
	}
	
	// REPETE O SOM ENQUANTO A AÇÃO ESTIVER ATIVA.
	public synchronized void atualizarLoop(boolean ativo) {
	    if (fechado || canais[0] == null) {
	        return;
	    }

	    if (reproduzindoLoop == ativo && (!ativo || !trechoFinal)) {
	        return;
	    }

	    reproduzindoLoop = ativo;
	    trechoFinal = false;
	    Clip canal = canais[0];

	    canal.stop();

	    if (ativo) {
	        canal.setFramePosition(0);
	        if (!pausado) canal.loop(Clip.LOOP_CONTINUOUSLY);
	    } else {
	        canal.flush();
	        canal.setFramePosition(0);
	    }
	}

	synchronized void definirPontosLoop(int inicioSegundos, int fimSegundos) {
		Clip canal = canais[0];
		if (canal == null) return;

		float framesPorSegundo = canal.getFormat().getFrameRate();
		int inicio = Math.round(inicioSegundos * framesPorSegundo);
		int fim = Math.min(canal.getFrameLength(), Math.round(fimSegundos * framesPorSegundo));
		if (inicio < fim) canal.setLoopPoints(inicio, fim - 1);
	}

	synchronized void tocarTrechoFinal(float segundosRestantes) {
		Clip canal = canais[0];
		if (canal == null || trechoFinal) return;

		reproduzindoLoop = true;
		trechoFinal = true;
		canal.stop();
		canal.flush();
		int framesRestantes = Math.max(1, Math.round(segundosRestantes * canal.getFormat().getFrameRate()));
		canal.setFramePosition(Math.max(0, canal.getFrameLength() - framesRestantes));
		if (!pausado) canal.start();
	}

	public synchronized void definirLoopPausado(boolean pausar) {
		if (fechado || canais[0] == null || pausado == pausar) return;

		pausado = pausar;
		if (reproduzindoLoop) {
			if (pausar) canais[0].stop();
			else if (trechoFinal) canais[0].start();
			else canais[0].loop(Clip.LOOP_CONTINUOUSLY);
		}
	}
	
	// IGNORA O TRECHO QUASE SILENCIOSO DOS WAV PCM DE 16 BITS.
	private static int encontrarInicioAudivel(byte[] dados, AudioFormat formato, int limiarInicio) {
		if (!AudioFormat.Encoding.PCM_SIGNED.equals(formato.getEncoding())
				|| formato.getSampleSizeInBits() != 16 || formato.isBigEndian()) {
			return 0;
		}
		int tamanhoFrame = formato.getFrameSize();
		if (tamanhoFrame <= 0) return 0;
		for (int posicao = 0; posicao + 1 < dados.length; posicao += 2) {
			int amostra = (short) ((dados[posicao] & 0xff) | ((dados[posicao + 1] & 0xff) << 8));
			if (Math.abs(amostra) >= limiarInicio) {
				// PRESERVA 1 MILISSEGUNDO PARA NÃO CORTAR O ATAQUE DO EFEITO.
				return Math.max(0, posicao / tamanhoFrame - (int) (formato.getFrameRate() * 0.001));
			}
		}
		return 0;
	}

	
	// AJUSTA O VOLUME DOS CANAIS DESTE EFEITO.
	public synchronized void definirVolume(float volume) {
	    // VOLUME ENTRE 0 (MUDO) E 1 (ORIGINAL).
	    volume = Math.max(0f, Math.min(1f, volume));
	    // O volume ambiente é consultado a cada tick; só envia mudanças ao dispositivo.
	    if (Float.compare(volumeAplicado, volume) == 0) return;
	    volumeAplicado = volume;

	    for (Clip canal : canais) {
	        if (canal == null
	                || !canal.isControlSupported(
	                        FloatControl.Type.MASTER_GAIN)) {
	            continue;
	        }

	        FloatControl controle = (FloatControl)
	                canal.getControl(FloatControl.Type.MASTER_GAIN);

	        float decibeis = volume == 0f
	                ? controle.getMinimum()
	                : (float) (20.0 * Math.log10(volume));

	        controle.setValue(Math.max(
	                controle.getMinimum(),
	                Math.min(controle.getMaximum(), decibeis)));
	    }
	}
	
	// PARA TODOS OS CANAIS DESTE EFEITO.
	public synchronized void parar() {
	    reproduzindoLoop = false;
	    trechoFinal = false;

	    for (int i = 0; i < canais.length; i++) {
	        retomarCanal[i] = false;
	        posicaoPausa[i] = 0;
	        ordemInicio[i] = 0;

	        if (canais[i] != null) {
	            canais[i].stop();
	            canais[i].flush();
	            canais[i].setFramePosition(0);
	        }
	    }
	}
	
	// METODO FECHAR
	public synchronized void fechar() {
		fechado = true;
		
		for(int i = 0; i < canais.length; i++) {
			
			if(canais[i] != null) {
				canais[i].close();
				canais[i] = null;
			}
		}
	}
	
}
