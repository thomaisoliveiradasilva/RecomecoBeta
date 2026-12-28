package world;
import entidades.Player;
import graficos.Spritsheet;
import main.Game;

public class VelocidadeNadoCheck {
    private static void perto(double atual, double esperado) {
        if (Math.abs(atual - esperado) > 0.0001)
            throw new AssertionError("Esperado " + esperado + ", recebido " + atual);
    }

    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        int[] ritmo = {0};
        Player jogador = new Player(100, 100, 32, 64, null) {
            @Override public void renderNado(java.awt.Graphics g, int tempo, int direcao, boolean mergulho, int ticks) {
                ritmo[0] = ticks;
            }
        };
        jogador.right = true;
        NadoCosteiro nado = new NadoCosteiro();
        double x = jogador.getXPreciso();
        nado.movimentar(jogador);
        perto(jogador.getXPreciso() - x, 2.0);
        nado.render(null, jogador);
        if (ritmo[0] != 28) throw new AssertionError("Ritmo na superfície");
        nado.restaurarProfundidade(40);
        nado.ajustarProfundidade(jogador, 200, 238, 320);
        if (!nado.submerso()) throw new AssertionError("Esperado submerso");
        nado.render(null, jogador);
        if (ritmo[0] != 28) throw new AssertionError("Ritmo do sprite submerso");
        nado.restaurarProfundidade(0);
        jogador.setCorridaPressionada(true);
        x = jogador.getXPreciso();
        nado.movimentar(jogador);
        perto(jogador.getXPreciso() - x, 3.125);
        jogador.setCorridaPressionada(false);
        jogador.down = true;
        nado.movimentar(jogador);
        nado.ajustarProfundidade(jogador, 200, 238, 300);
        perto(nado.profundidade(), 2.2);
        nado.ajustarProfundidade(jogador, 200, 238, 240);
        jogador.down = false;
        x = jogador.getXPreciso();
        nado.movimentar(jogador);
        perto(jogador.getXPreciso() - x, 0.75);
        if (!jogador.estaNoChao()) throw new AssertionError("Sem apoio no fundo");
        nado.ajustarProfundidade(jogador, 200, 238, 242);
        perto(nado.profundidade(), 4);
        nado.ajustarProfundidade(jogador, 200, 238, 320);
        perto(nado.profundidade(), 4);
        x = jogador.getXPreciso();
        nado.movimentar(jogador);
        perto(jogador.getXPreciso() - x, 2.0);
        if (jogador.estaNoChao()) throw new AssertionError("Preso ao fundo após o desnível");
        jogador.up = true;
        nado.movimentar(jogador);
        nado.ajustarProfundidade(jogador, 200, 238, 320);
        perto(nado.profundidade(), 1.6);
        System.out.println("OK: nado livre, fundo, rampa, desnível, subida e descida.");
    }
}

