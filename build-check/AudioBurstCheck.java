import audios.EfeitoSonoro;
import java.lang.reflect.*;
import java.util.concurrent.*;
import javax.sound.sampled.Clip;

public class AudioBurstCheck {
    static class Canal implements InvocationHandler {
        int inicios, paradas, limpezas;
        boolean fechado;
        long frame = 50;
        public Object invoke(Object proxy, Method metodo, Object[] args) {
            switch (metodo.getName()) {
                case "start":
                    if (frame != 0 || paradas != inicios + 1 || limpezas != inicios + 1)
                        throw new AssertionError("Reinicio fora de ordem");
                    inicios++;
                    frame = 50;
                    return null;
                case "isRunning": return false; case "getLongFramePosition": return frame; case "getFrameLength": return 100; case "stop": paradas++; return null;
                case "flush": limpezas++; return null;
                case "setFramePosition": frame = (Integer) args[0]; return null;
                case "close": fechado = true; return null;
                default: throw new AssertionError(metodo.getName());
            }
        }
    }
    public static void main(String[] args) throws Exception {
        EfeitoSonoro efeito = new EfeitoSonoro("/recurso-de-teste-ausente.wav");
        Field campo = EfeitoSonoro.class.getDeclaredField("canais");
        campo.setAccessible(true);
        Clip[] clips = (Clip[]) campo.get(efeito);
        if (clips.length != 4) throw new AssertionError("Limite de vozes");
        Canal[] canais = new Canal[clips.length];
        for (int i = 0; i < clips.length; i++) {
            canais[i] = new Canal();
            clips[i] = (Clip) Proxy.newProxyInstance(Clip.class.getClassLoader(),
                new Class<?>[]{Clip.class}, canais[i]);
        }
        for (int i = 0; i < 4; i++) efeito.tocar();
        for (Canal c : canais) if (c.inicios != 1) throw new AssertionError("Ataque cortado");
        efeito.tocar();
        if (canais[0].inicios != 2 || canais[1].inicios != 1)
            throw new AssertionError("Nao substituiu o mais antigo");
        canais[2].frame = 100;
        efeito.tocar();
        if (canais[2].inicios != 2) throw new AssertionError("Canal livre ignorado");
        java.util.List<Future<?>> resultados = new java.util.ArrayList<>();
        try (ExecutorService chamadas = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 100; i++) resultados.add(chamadas.submit(efeito::tocar));
            for (Future<?> resultado : resultados) resultado.get();
        }
        int total = java.util.Arrays.stream(canais).mapToInt(c -> c.inicios).sum();
        if (total != 106) throw new AssertionError("Chamada perdida");
        Thread.sleep(250);
        if (java.util.Arrays.stream(canais).mapToInt(c -> c.inicios).sum() != total)
            throw new AssertionError("Fila atrasada");
        efeito.fechar();
        efeito.tocar();
        for (Canal c : canais) if (!c.fechado) throw new AssertionError("Fechamento");
        System.out.println("PASS: sobreposicao limitada, reserva durante inicio, canal livre, substituicao do mais antigo e 100 chamadas sem fila.");
    }
}
