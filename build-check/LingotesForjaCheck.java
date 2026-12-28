package inventario;
import construcao.Triturador;
import entidades.Player;
import graficos.*;
import items.*;
import main.Game;
import plataformaTiles.ForjaRustica;
import world.CasaInterior;
import save.DadosSave;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.*;

public class LingotesForjaCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(40, 100, 16, 32, null);
        var menu = new InventoryMenu();
        var cena = new CasaInterior(jogador, menu.getHotbar(), null);
        var usina = new ForjaRustica(100, 100, cena);
        var coletor = new ColetorItens();
        for (var pilha : new ItemStack[]{new ItemStack(TipoItem.LINHA, ForjaRustica.LINHAS),
                new ItemStack(TipoItem.PEDRA, ForjaRustica.PEDRAS), new ItemStack(TipoItem.CARVAO, ForjaRustica.CARVOES)})
            coletor.adicionar(new ItemColetavel(110, 110, pilha));
        usina.receberMateriais(coletor);
        for (int i = 0; i < ForjaRustica.MARTELADAS; i++) usina.receberGolpe(new ItemStack(TipoItem.MARRETA, 1));
        var forja = new MenuForja(menu);
        forja.abrir(usina);
        var campoLigas = MenuForja.class.getDeclaredField("LIGAS");
        campoLigas.setAccessible(true);
        var ligas = (Object[]) campoLigas.get(null);
        TipoItem[] ordem = {TipoItem.BARRA_FERRO_REFORCADO, TipoItem.ACO, TipoItem.OURO, TipoItem.ACO_MELHORADO,
                TipoItem.ADAMANTITA, TipoItem.ACO_MAGICO, TipoItem.ACO_MALIGNO, TipoItem.DRAGONITA, TipoItem.ACO_LENDARIO,
                TipoItem.SUPREMO, TipoItem.LENDARIO_DOS_DEUSES};
        if (ligas.length != ordem.length) throw new AssertionError("Total de liga incorreto");
        var campoMetal = ligas[0].getClass().getDeclaredField("metal");
        campoMetal.setAccessible(true);
        var campoReceita = ligas[0].getClass().getDeclaredField("materiais");
        campoReceita.setAccessible(true);
        var inv = menu.getInventory();
        var mochila = inv.getCursor().getMochila();
        for (int i = 0; i < ligas.length; i++) {
            TipoItem metal = (TipoItem) campoMetal.get(ligas[i]);
            if (metal != ordem[i]) throw new AssertionError("Ordem da liga: " + metal);
            ItemStack[] receita = (ItemStack[]) campoReceita.get(ligas[i]);
            if (i == 0 && (receita.length != 2 || receita[0].getTipo() != TipoItem.BARRA_FERRO
                    || receita[1].getTipo() != TipoItem.PO_DE_CARVAO
                    || receita[0].getQuantidade() != 1 || receita[1].getQuantidade() != 1))
                throw new AssertionError("Ferro reforçado deve usar lingote comum e pó de carvão");
            if (metal == TipoItem.SUPREMO) {
                if (receita.length != 12 || Arrays.stream(receita).map(ItemStack::getTipo).distinct().count() != 12
                        || Arrays.stream(receita).anyMatch(pilha -> pilha.getTipo() == TipoItem.SUPREMO))
                    throw new AssertionError("Receita suprema incompleta");
                var img = new BufferedImage(640, 360, 2);
                var g = img.createGraphics();
                forja.render(g);
                g.dispose();
                javax.imageio.ImageIO.write(img, "png", new java.io.File("build-check/forja-supremo.png"));
            }
            for (int j = 0; j < receita.length; j++) mochila.setItem(j, receita[j].copiar(receita[j].getQuantidade()));
            int antes = inv.contarMaterial(metal);
            forja.receberTecla(KeyEvent.VK_J);
            if (inv.contarMaterial(metal) != antes + 1) throw new AssertionError("Falha ao fundir: " + metal);
            var po = new Triturador(0,0,false).triturar(metal, 1);
            var dados = new DadosSave();
            dados.item("produto", po);
            if (dados.item("produto").getTipo() != po.getTipo()) throw new AssertionError("save do pó");
            forja.receberTecla(KeyEvent.VK_DOWN);
        }
        System.out.println("OK: todos os lingotes fundidos na ordem, incluindo a fusão suprema e o lingote dos deuses.");
    }
}


