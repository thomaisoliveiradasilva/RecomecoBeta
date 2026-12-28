package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;

public class WalljumpInterioresCheck {
    static void verificar(Scene cena, Player jogador, int y, int lado, java.lang.reflect.Field atual) throws Exception {
        atual.set(Game.sceneManager, cena);
        jogador.iniciarIdleAoEntrar();
        jogador.setX(240);
        jogador.setY(y);
        var corpo = cena.corpoParaLimitesLaterais(jogador);
        int face = lado < 0 ? cena.getParedeEsquerdaVeiculos() : cena.getParedeDireitaVeiculos();
        jogador.setX(jogador.getX() + face - (lado < 0 ? corpo.x : (int) corpo.getMaxX()));
        jogador.setLeft(lado < 0);
        jogador.setRight(lado > 0);
        jogador.vy = 2;
        cena.tick();
        var pose = Player.class.getDeclaredField("ladoDeslizeParede");
        pose.setAccessible(true);
        if (pose.getInt(jogador) != lado || jogador.vy > 1.25)
            throw new AssertionError("Deslize falhou em " + cena.getClass().getSimpleName() + " lado=" + lado);
        double x = jogador.getXPreciso();
        jogador.setPuloPressionado(true);
        cena.tick();
        if (pose.getInt(jogador) != 0 || jogador.vy >= 0 || (jogador.getXPreciso() - x) * lado >= 0)
            throw new AssertionError("Walljump falhou em " + cena.getClass().getSimpleName() + " lado=" + lado);
    }

    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 120, 16, 32, null);
        Game.player = jogador;
        var barra = new Hotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        for (int lado : new int[]{-1, 1}) {
            verificar(new CasaInterior(jogador, barra, null), jogador, CasaInterior.PISO_Y - 120, lado, atual);
            verificar(new BarracaInterior(jogador, barra), jogador, 144, lado, atual);
            var pier = new Pier(jogador, barra);
            var cabine = new BarcoInterior(jogador, barra, pier, pier.barco);
            var teto = BarcoInterior.class.getDeclaredField("TETO_Y");
            teto.setAccessible(true);
            verificar(cabine, jogador, teto.getInt(null) + 12, lado, atual);
        }
        System.out.println("OK: walljump das paredes esquerda e direita da casa, barraca e cabine.");
    }
}
