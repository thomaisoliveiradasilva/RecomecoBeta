package inventario;
import entidades.Player;
import items.*;
import plataformaTiles.Canteiro;
import world.*;
import save.*;
import java.awt.image.BufferedImage;
public class TerraCheck {
    static void check(boolean condition, String what) {
        if (!condition) throw new AssertionError(what);
    }
    public static void main(String[] args) throws Exception {
        main.Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player player = new Player(320, 240, 64, 96, new BufferedImage(64, 96, 2));
        Hotbar bar = new Hotbar();
        CasaInterior interior = new CasaInterior(player, bar, null);
        Subsolo mine = new Subsolo(player, bar, interior, null);
        var saved = new DadosSave();
        mine.salvarEstadoMundo(saved, "m");
        String terrain = saved.texto("m.terreno");
        int soil = terrain.indexOf('7');
        check(terrain.chars().filter(c -> c == '7').count() > terrain.length() / 2, "soil majority");
        mine.prepararEstadoMundo(saved, "m", new ContextoMundo()).run();
        var old = saved.copiarPropriedades();
        old.remove("m.terraEscavavel");
        old.setProperty("m.terreno", terrain.replace('7', '1'));
        mine.prepararEstadoMundo(new DadosSave(old), "m", new ContextoMundo()).run();
        mine.salvarEstadoMundo(saved, "m");
        check(terrain.equals(saved.texto("m.terreno")), "legacy migration preserves ores and openings");
        var breakBlock = Subsolo.class.getDeclaredMethod("concluirQuebra", int.class);
        breakBlock.setAccessible(true);
        breakBlock.invoke(mine, soil);
        var dropsField = Scene.class.getDeclaredField("coletorItens");
        dropsField.setAccessible(true);
        var drops = (ColetorItens) dropsField.get(mine);
        check(drops.temItemSolto(TipoItem.TERRA) && !drops.temItemSolto(TipoItem.PEDRA), "soil drop");
        var grid = new ConstructionGrid();
        grid.carregarConstrucaoManual();
        check(grid.getIdConstrutor(30) == Canteiro.RECEITA_CONSTRUTOR, "recipe listed");
        main.Game.player = player;
        main.Game.sceneManager = new SceneManager(player, bar);
        var current = SceneManager.class.getDeclaredField("currentScene");
        current.setAccessible(true);
        current.set(main.Game.sceneManager, interior);
        var builder = new construcao.Construtor(player);
        check(builder.iniciar(interior, Canteiro.RECEITA_CONSTRUTOR), "indoor recipe enabled");
        builder.tick();
        check(builder.localLivre(), "plot preview has valid indoor floor");
        builder.confirmar();
        builder.tick();
        var plots = Scene.class.getDeclaredMethod("getPlataformasTiles");
        plots.setAccessible(true);
        var plot = (Canteiro) ((java.util.List<?>) plots.invoke(interior)).getFirst();
        ColetorItens materials = new ColetorItens();
        materials.adicionar(new ItemColetavel(plot.getX(), plot.getY(), new ItemStack(TipoItem.TERRA, Canteiro.TERRAS)));
        plot.receberMateriais(materials);
        check(plot.estaPronta() && !materials.temItemSolto(TipoItem.TERRA), "soil delivered");
        ObjetosSave.salvar(saved, "canteiro", plot);
        check(((Canteiro) ObjetosSave.ler(saved, "canteiro", interior, new ContextoMundo())).estaPronta(), "plot persisted");
        System.out.println("OK: terreno, migracao, drop, canteiro e save.");
    }
}


