package engine;

import java.util.Objects;
import java.util.concurrent.locks.LockSupport;

/** Executa a lógica a 60 Hz, independentemente do tempo de desenho. */
public final class GameLoop implements Runnable {
	public static final int FREQUENCIA = 60;
	private static final int MAXIMO_ATUALIZACOES = 5;

	private final Runnable atualizar;
	private final java.util.function.DoubleConsumer desenhar;
	private final java.util.function.IntSupplier frequenciaTela;
	private volatile boolean executando;
	private Thread thread;

	public GameLoop(Runnable atualizar, Runnable desenhar) {
		this(atualizar, fracao -> desenhar.run(), () -> FREQUENCIA);
	}

	public GameLoop(Runnable atualizar, java.util.function.DoubleConsumer desenhar,
			java.util.function.IntSupplier frequenciaTela) {
		this.atualizar = Objects.requireNonNull(atualizar);
		this.desenhar = Objects.requireNonNull(desenhar);
		this.frequenciaTela = Objects.requireNonNull(frequenciaTela);
	}

	public synchronized void start() {
		if (thread != null && thread.isAlive()) {
			return;
		}
		executando = true;
		thread = new Thread(this, "game-loop");
		thread.start();
	}

	public void stop() {
		Thread atual;
		synchronized (this) {
			executando = false;
			atual = thread;
		}
		if (atual == null || atual == Thread.currentThread()) {
			return;
		}
		LockSupport.unpark(atual);
		try {
			atual.join();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public void run() {
		// O loop deve ser iniciado por start(), que controla sua única thread.
		synchronized (this) {
			if (Thread.currentThread() != thread) {
				return;
			}
		}
		long anterior = System.nanoTime();
		PassoFixo temporizador = new PassoFixo(FREQUENCIA, MAXIMO_ATUALIZACOES);
		long proximoQuadro = anterior;
		long intervaloAnterior = 0;
		try {
			while (executando) {
				long agora = System.nanoTime();
				int atualizacoes = temporizador.avancar(agora - anterior);
				anterior = agora;
				for (int i = 0; executando && i < atualizacoes; i++) {
					atualizar.run();
				}
				int hz = Math.max(60, Math.min(240, frequenciaTela.getAsInt()));
				long intervaloQuadro = (1_000_000_000L + hz - 1) / hz;
				if (intervaloQuadro != intervaloAnterior) {
					proximoQuadro = agora + intervaloQuadro;
					intervaloAnterior = intervaloQuadro;
				}
				if (executando && agora >= proximoQuadro) {
					// Pula somente os quadros vencidos e preserva a fase do relógio de desenho.
					long horarioQuadro = proximoQuadro + (agora - proximoQuadro) / intervaloQuadro * intervaloQuadro;
					proximoQuadro = horarioQuadro + intervaloQuadro;
					desenhar.accept(temporizador.fracaoNoHorarioDoQuadro(agora - horarioQuadro));
				}
				// Desconta o tempo gasto na lógica e no desenho antes de dormir.
				long fim = System.nanoTime();
				long espera = Math.min(temporizador.nanosAteProximoPasso() - (fim - agora), proximoQuadro - fim);
				if (executando && espera > 0)
					LockSupport.parkNanos(espera);
			}
		} finally {
			synchronized (this) {
				executando = false;
				thread = null;
			}
		}
	}
}
