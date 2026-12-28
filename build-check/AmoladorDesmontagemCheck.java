package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import objetos.Amolador;
import save.*;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.*;

public class AmoladorDesmontagemCheck {
    static int pose(Player jogador, int tick, int direcao, boolean submerso) {
        var imagem = new BufferedImage(320, 320, 2);
        var g = imagem.createGraphics();
        jogador.renderNado(g, tick, direcao, true, submerso, 28);
        g.dispose();
        return Arrays.hashCode(imagem.getRGB(0, 0, 320, 320, null, 0, 320));
    }

    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(120, 120, 32, 64, null) {
            @Override public boolean estaNoImpactoVertical() { return true; }
            @Override public boolean cabecaFerramentaAtinge(Rectangle alvo) { return true; }
        };
        if (pose(jogador, 0, 0, true) != pose(jogador, 13, 0, true)
                || pose(jogador, 0, 0, true) == pose(jogador, 14, 0, true)
                || pose(jogador, 0, 0, false) != pose(jogador, 14, 0, false)
                || pose(jogador, 0, 1, true) == pose(jogador, 14, 1, true))
            throw new AssertionError("Apenas a flutuação submersa deve dobrar de ritmo");
        CasaInterior cena = new CasaInterior(jogador, new Hotbar(), null);
        int piso = cena.getPlataformasConstrucao().getFirst().getY();
        var maquina = new Amolador(240, piso - Amolador.ALTURA);
        maquina.definirFerramenta(new ItemStack(TipoItem.MACHADO, 1));
        cena.getObjetosConstrucao().add(maquina);
        if (cena.encontrarObjetoDesmontagem(maquina.getHitbox()) != maquina) throw new AssertionError("Fora do seletor");
        maquina.marcarParaDesmontar();
        ItemStack marreta = new ItemStack(TipoItem.MARRETA, 1);
        for (int i = 0; i < 4; i++)
            if (!cena.processarImpactoConstrucao(marreta, jogador) || !cena.getObjetosConstrucao().contains(maquina))
                throw new AssertionError("Golpe sem efeito ou remoção prematura");
        var save = new DadosSave();
        ObjetosSave.salvar(save, "amolador", maquina);
        var salvo = (Amolador) ObjetosSave.ler(save, "amolador", cena, new ContextoMundo());
        if (!salvo.estaMarcadoParaDesmontar() || salvo.getGolpesDesmontagem() != 4 || salvo.getFerramenta() == null)
            throw new AssertionError("Desmontagem não preservada no save");
        var antigo = save.copiarPropriedades();
        antigo.remove("amolador.desmontagemMarcada");
        antigo.remove("amolador.desmontagemGolpes");
        if (((Amolador) ObjetosSave.ler(new DadosSave(antigo), "amolador", cena, new ContextoMundo())).estaMarcadoParaDesmontar())
            throw new AssertionError("Save antigo recebeu marcação");
        if (!cena.processarImpactoConstrucao(marreta, jogador) || cena.getObjetosConstrucao().contains(maquina))
            throw new AssertionError("Amolador não desmontado");
        Map<TipoItem,Integer> devolvidos = new EnumMap<>(TipoItem.class);
        var campo = Scene.class.getDeclaredField("coletorItens");
        campo.setAccessible(true);
        var coletor = (ColetorItens) campo.get(cena);
        var itens = ColetorItens.class.getDeclaredField("itens");
        itens.setAccessible(true);
        for (var obj : (List<?>) itens.get(coletor)) {
            var item = (ItemColetavel) obj;
            devolvidos.merge(item.getTipo(), item.getQuantidade(), Integer::sum);
        }
        if (!devolvidos.equals(Map.of(TipoItem.BARRA_FERRO_REFORCADO, 1, TipoItem.MADEIRA_FINA, 10, TipoItem.PEDRA, 10, TipoItem.MACHADO, 1))
                || cena.processarImpactoConstrucao(marreta, jogador))
            throw new AssertionError("Devolução incorreta ou repetida: " + devolvidos);
        System.out.println("OK: flutuação em dobro, cinco marteladas, devolução completa e saves antigos.");
    }
}


