import engine.PassoFixo;
import engine.GameLoop;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class PassoFixoCheck {
    public static void main(String[] args) throws Exception {
        PassoFixo tempo = new PassoFixo(60, 5);
        long total = 0;
        int passos = 0;
        for (int i = 0; i < 600; i++) {
            long espera = tempo.nanosAteProximoPasso();
            exigir(espera > 0 && espera <= 16_666_667, "Espera inválida");
            total += espera;
            passos += tempo.avancar(espera);
        }
        exigir(passos == 600, "Perdeu passos na cadência de 60 Hz");
        exigir(Math.abs(total - 10_000_000_000L) <= 1, "Acumulou deriva no relógio");
        exigir(tempo.avancar(10_000_000_000L) <= 5, "Recuperação de atraso sem limite");
        exigir(tempo.avancar(0) == 0, "Atraso não foi descartado");
        exigir(tempo.avancar(-1) == 0, "Tempo negativo gerou atualização");

        AtomicInteger atualizacoes = new AtomicInteger();
        AtomicInteger desenhos = new AtomicInteger();
        CountDownLatch executou = new CountDownLatch(6);
        GameLoop loop = new GameLoop(() -> {
            atualizacoes.incrementAndGet();
            executou.countDown();
        }, desenhos::incrementAndGet);
        try {
            loop.start();
            loop.start(); // Não pode criar uma segunda thread.
            exigir(executou.await(3, TimeUnit.SECONDS), "Loop não iniciou");
        } finally {
            loop.stop();
        }
        exigir(desenhos.get() > 0 && desenhos.get() <= atualizacoes.get(), "Cadência de desenho inválida");
        int parou = atualizacoes.get();
        Thread.sleep(40);
        exigir(atualizacoes.get() == parou, "Loop não parou");
        loop.stop();
        System.out.println("OK: 60 Hz sem deriva, atrasos limitados, início único e parada responsiva.");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
