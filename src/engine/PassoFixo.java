package engine;

/** Agenda passos fixos e descarta atrasos excessivos para evitar uma espiral de atualizações. */
public final class PassoFixo {
    private static final long MAXIMO_INTERVALO_NANOS = 250_000_000L;
    private final double nanosPorPasso;
    private final int maximoPassos;
    private double acumulado;

    public PassoFixo(int frequencia, int maximoPassos) {
        if (frequencia <= 0 || maximoPassos <= 0) {
            throw new IllegalArgumentException("Frequência e limite devem ser positivos");
        }
        nanosPorPasso = 1_000_000_000.0 / frequencia;
        this.maximoPassos = maximoPassos;
    }

    public int avancar(long nanos) {
        acumulado += Math.max(0, Math.min(nanos, MAXIMO_INTERVALO_NANOS));
        int pendentes = (int) (acumulado / nanosPorPasso);
        acumulado -= pendentes * nanosPorPasso;
        return Math.min(pendentes, maximoPassos);
    }

    public long nanosAteProximoPasso() {
        return Math.max(1, (long) Math.ceil(nanosPorPasso - acumulado));
    }

    public double fracaoPasso() {
        return Math.max(0, Math.min(1, acumulado / nanosPorPasso));
    }

    double fracaoNoHorarioDoQuadro(long atrasoNanos) {
        // Se a thread acordou depois de um tick, o quadro pode pertencer ao intervalo anterior.
        return Math.max(-1, fracaoPasso() - atrasoNanos / nanosPorPasso);
    }
}
