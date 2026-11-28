import engine.PixelCamera;

public class PixelCameraCheck {
    public static void main(String[] args) {
        PixelCamera camera = new PixelCamera();
        exigir(camera.atualizar(0, 1000, 0, false) == 0, "Inicialização");
        int anterior = 0;
        for (int i = 0; i < 120; i++) {
            int atual = camera.atualizar(100, 1000, 1.0 / 60, false);
            exigir(atual >= anterior && atual <= 100, "Oscilação ou ultrapassagem");
            if (i == 0) exigir(atual > 0 && atual < 100, "A câmera saltou para o alvo");
            anterior = atual;
        }
        exigir(anterior == 100, "Câmera não estabiliza");
        exigir(camera.atualizar(900, 1000, 0, true) == 900, "Troca de cena");
        exigir(camera.atualizar(900, 200, 0, false) == 200, "Limite direito");
        exigir(camera.atualizar(-10, 200, 0, true) == 0, "Limite esquerdo");

        PixelCamera a = new PixelCamera();
        PixelCamera b = new PixelCamera();
        a.atualizar(0, 1000, 0, true);
        b.atualizar(0, 1000, 0, true);
        int posicaoA = 0;
        int posicaoB = 0;
        for (int i = 0; i < 15; i++) posicaoA = a.atualizar(100, 1000, 1.0 / 60, false);
        for (int i = 0; i < 30; i++) posicaoB = b.atualizar(100, 1000, 1.0 / 120, false);
        exigir(posicaoA == posicaoB, "Suavização depende da taxa de quadros");

        // A âncora fica estável desde o primeiro passo, nos dois sentidos.
        for (double velocidade : new double[] {0.2, 0.6, 2.5, 3.5, -0.2, -2.5}) {
            PixelCamera alinhada = new PixelCamera();
            double jogador = 2000;
            int cameraAnterior = alinhada.seguirJogador((int) jogador, 304, 10000);
            for (int i = 0; i < 400; i++) {
                jogador += velocidade;
                int desenhoJogador = (int) jogador;
                int cameraX = alinhada.seguirJogador(desenhoJogador, 304, 10000);
                exigir(desenhoJogador - cameraX == 304, "Âncora instável: " + velocidade);
                exigir(velocidade > 0 ? cameraX >= cameraAnterior : cameraX <= cameraAnterior,
                        "Cenário recuou durante caminhada constante");
                cameraAnterior = cameraX;
            }
            for (int i = 0; i < 60; i++) {
                exigir(alinhada.seguirJogador((int) jogador, 304, 10000) == cameraAnterior,
                        "Cenário continua deslizando depois de parar");
            }
            int reverso = (int) jogador + (velocidade > 0 ? -3 : 3);
            exigir(alinhada.seguirJogador(reverso, 304, 10000) == reverso - 304,
                    "Atraso ao inverter a direção");
        }
        exigir(camera.seguirJogador(10, 304, 1000) == 0, "Borda esquerda");
        exigir(camera.seguirJogador(2000, 304, 1000) == 1000, "Borda direita");
        System.out.println("OK: câmera firme ao andar, parar e inverter; suavização dos projetos preservada.");
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) throw new AssertionError(mensagem);
    }
}
