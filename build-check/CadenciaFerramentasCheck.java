import entidades.Player;
import graficos.Spritsheet;
import main.Game;
import inventario.*;
import items.TipoItem;

public class CadenciaFerramentasCheck {
    private static void verificar(Player jogador, Hotbar barra, TipoItem tipo, boolean baixo, int esperado) {
        barra.setItem(0, new ItemStack(tipo, 1));
        jogador.down = baixo;
        if (!jogador.iniciarUsoFerramentaDirecional() || !jogador.estaUsandoFerramenta())
            throw new AssertionError("Falha ao iniciar " + tipo);
        int ticks = 0;
        int impactos = 0;
        while (jogador.estaUsandoFerramenta() && ticks < 100) {
            jogador.atualizarUsoFerramenta();
            ticks++;
            var impacto = jogador.consumirImpactoFerramenta();
            if (impacto != null) {
                if (impacto.getTipo() != tipo) throw new AssertionError("Ferramenta incorreta no impacto");
                impactos++;
            }
        }
        if (ticks != esperado || impactos != 1)
            throw new AssertionError(tipo + " ticks=" + ticks + " impactos=" + impactos);
    }

    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var chao = Player.class.getDeclaredField("noChao");
        chao.setAccessible(true);
        for (TipoItem tipo : new TipoItem[]{TipoItem.MACHADO, TipoItem.PICARRETA, TipoItem.MARRETA, TipoItem.ENXADA, TipoItem.SERROTE}) {
            Player jogador = new Player(80, 80, 16, 32, null);
            Hotbar barra = new Hotbar();
            jogador.setHotbar(barra);
            chao.setBoolean(jogador, true);
            int lateral = tipo == TipoItem.SERROTE ? 9 : tipo == TipoItem.ENXADA ? 12 : 18;
            verificar(jogador, barra, tipo, false, lateral);
            verificar(jogador, barra, tipo, true, tipo == TipoItem.SERROTE ? 9 : 12);
        }
        System.out.println("OK: golpes mais curtos e um impacto por ciclo para as cinco ferramentas.");
    }
}
