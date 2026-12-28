package inventario;
import entidades.Player;
import graficos.*;
import items.*;
import main.Game;
import plataformaTiles.ForjaRustica;
import save.DadosSave;
import world.CasaInterior;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

public class ForjaSpritesCheck {
    public static void main(String[] args) throws Exception {
        var folha = new Spritsheet("/res/items/TODOS OS ITENS-.png");
        TipoItem[] tipos = {TipoItem.MACA_DE_GUERRA, TipoItem.PICARRETA, TipoItem.MARRETA,
                TipoItem.MACHADO, TipoItem.ENXADA, TipoItem.SERROTE, TipoItem.ESPADA};
        for (int nivel = 1; nivel <= 6; nivel++) for (int i = 0; i < tipos.length; i++) {
            var item = new ItemStack(tipos[i], 1);
            item.setNivelFerramenta(nivel);
            var arte = item.getIcone();
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
                if (arte.getRGB(x,y) != folha.spritsheet.getRGB((i == 6 ? 464 : 480 + i * 16) + x, (nivel-1)*16 + y))
                    throw new AssertionError("Sprite incorreto " + tipos[i] + " nível " + nivel);
            var save = new DadosSave();
            save.item("item", item);
            if (save.item("item").getNivelFerramenta() != nivel)
                throw new AssertionError("Nível perdido no save");
        }
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 100, 16, 32, null);
        var inventario = new InventoryMenu();
        var cena = new CasaInterior(jogador, inventario.getHotbar(), null);
        var forja = new ForjaRustica(100, 100, cena);
        var coletor = new ColetorItens();
        coletor.adicionar(new ItemColetavel(100, 100, new ItemStack(TipoItem.LINHA, ForjaRustica.LINHAS)));
        coletor.adicionar(new ItemColetavel(100, 100, new ItemStack(TipoItem.PEDRA, ForjaRustica.PEDRAS)));
        coletor.adicionar(new ItemColetavel(100, 100, new ItemStack(TipoItem.CARVAO, ForjaRustica.CARVOES)));
        forja.receberMateriais(coletor);
        for (int i = 0; i < ForjaRustica.MARTELADAS; i++) forja.receberGolpe(new ItemStack(TipoItem.MARRETA, 1));
        if (!forja.estaPronta()) throw new AssertionError("Forja incompleta");
        var mochila = inventario.getInventory().getCursor().getMochila();
        mochila.setItem(0, new ItemStack(TipoItem.ACO_MALIGNO, 6));
        mochila.setItem(1, new ItemStack(TipoItem.PO_DE_FERRO_PURO, 12));
        mochila.setItem(2, new ItemStack(TipoItem.PO_DE_RUBI, 12));
        mochila.setItem(3, new ItemStack(TipoItem.MADEIRA, 2));
        var menu = new MenuForja(inventario);
        menu.abrir(forja);
        mochila.setItem(4, new ItemStack(TipoItem.BARRA_FERRO, 2));
        mochila.setItem(5, new ItemStack(TipoItem.CARVAO, 2));
        mochila.setItem(6, new ItemStack(TipoItem.PO_DE_CARVAO, 1));
        var reforcado = TipoItem.BARRA_FERRO_REFORCADO.getSprite();
        for (int y = 0; y < 20; y++) for (int x = 0; x < 20; x++)
            if (reforcado.getRGB(x,y) != folha.spritsheet.getRGB(320+x, 284+y))
                throw new AssertionError("Arte do lingote reforçado");
        menu.receberTecla(KeyEvent.VK_J);
        if (inventario.getInventory().contarMaterial(TipoItem.BARRA_FERRO_REFORCADO) != 1)
            throw new AssertionError("Não refinou o lingote de ferro");
        menu.receberTecla(KeyEvent.VK_DOWN);
        menu.receberTecla(KeyEvent.VK_J);
        if (inventario.getInventory().contarMaterial(TipoItem.ACO) != 1
                || inventario.getInventory().contarMaterial(TipoItem.BARRA_FERRO_REFORCADO) != 0)
            throw new AssertionError("A receita do aço não consumiu o reforçado");
        menu.receberTecla(KeyEvent.VK_UP);
        menu.receberTecla(KeyEvent.VK_UP);
        var imagem = new BufferedImage(Game.CANVASWIDTH, Game.CANVASHEIGHT, BufferedImage.TYPE_INT_ARGB);
        var g = imagem.createGraphics();
        menu.render(g);
        g.dispose();
        javax.imageio.ImageIO.write(imagem, "png", new java.io.File("build-check/preview-menu-forja.png"));
        for (int i = 0; i < 3; i++) menu.receberTecla(KeyEvent.VK_J);
        if (inventario.getInventory().contarMaterial(TipoItem.ACO_LENDARIO) != 3)
            throw new AssertionError("Receita lendária não produziu lingotes");
        menu.receberTecla(KeyEvent.VK_LEFT);
        menu.receberTecla(KeyEvent.VK_J);
        boolean nivelSeis = false;
        for (int i = 1; i < Hotbar.TOTAL_SLOTS; i++) {
            var item = inventario.getHotbar().getItem(i);
            if (item != null && item.getTipo() == TipoItem.MACA_DE_GUERRA && item.getNivelFerramenta() == 6) nivelSeis = true;
        }
        if (!nivelSeis) throw new AssertionError("Arma lendária não chegou ao inventário");
        System.out.println("OK: arte das seis faixas, saves e fabricação da liga e arma lendária pela forja.");
    }
}


