import entidades.Player;
import graficos.Spritsheet;
import inventario.InventoryMenu;
import main.Game;
import save.ArquivoSave;
import world.SceneManager;
import java.nio.file.*;

public class SalvarPartidaCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player = new Player(40, 100, 16, 32, Game.sprite.getSprite(112, 64, 16, 32));
        Game.inventoryMenuAtivo = new InventoryMenu();
        Game.sceneManager = new SceneManager(Game.player, Game.inventoryMenuAtivo.getHotbar());
        if (!Game.saves.continuar()) throw new AssertionError("Falhou ao carregar o save copiado");
        Path arquivo = Path.of(System.getProperty("user.home"), "ConquistaDoParaiso", "saves", "mundo.save");
        var antes = Files.getLastModifiedTime(arquivo);
        System.out.println("Cena carregada: " + Game.sceneManager.getCurrentScene().getClass().getSimpleName());
        Game.saves.solicitarSalvar();
        Game.saves.processarSolicitacao();
        if (Files.getLastModifiedTime(arquivo).equals(antes)) throw new AssertionError("Save não foi gravado");
        if (!Game.saves.temSaveValido() || !Game.saves.continuar()) throw new AssertionError("Save recém-gravado inválido");
        System.out.println("OK: carregou a cópia, gravou e abriu o save novamente.");
    }
}
