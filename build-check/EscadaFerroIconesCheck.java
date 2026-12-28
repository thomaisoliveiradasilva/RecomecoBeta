package inventario;
import construcao.Escada;
import graficos.Spritsheet;
import items.*;
import save.*;

public class EscadaFerroIconesCheck {
    public static void main(String[] args) {
        var grid = new ConstructionGrid();
        grid.carregarConstrucaoManual();
        var receita = grid.getMateriais(1);
        var inv = new Inventory();
        var bolsa = inv.getCursor().getMochila();
        bolsa.setItem(0, new ItemStack(TipoItem.MADEIRA_FINA, 10));
        if (receita.length != 1 || receita[0].getTipo() != TipoItem.MADEIRA_FINA || receita[0].getQuantidade() != 10
                || inv.fabricar(TipoItem.ESCADA, receita) == null)
            throw new AssertionError("Escada deve usar apenas 10 gravetos");
        var escada = new Escada(10, 20);
        var coletor = new ColetorItens();
        coletor.adicionar(new ItemColetavel(10, 20, new ItemStack(TipoItem.MADEIRA_FINA, 10)));
        coletor.adicionar(new ItemColetavel(10, 20, TipoItem.BARRA_FERRO_REFORCADO));
        escada.receberMateriais(coletor);
        if (!escada.estaPronta() || escada.getLingotesRecebidos() != 0 || !coletor.temItemSolto(TipoItem.BARRA_FERRO_REFORCADO))
            throw new AssertionError("Projeto consumiu ferro");
        var save = new DadosSave();
        ObjetosSave.salvar(save, "e", escada);
        var antigo = save.copiarPropriedades();
        antigo.remove("e.lingotesRecebidos");
        var antiga = (Escada) ObjetosSave.ler(new DadosSave(antigo), "e", null, new ContextoMundo());
        if (!antiga.estaPronta() || antiga.getLingotesRecebidos() != 0)
            throw new AssertionError("Escada antiga perdeu conclusão ou recebeu ferro fictício");
        var arte = new Spritsheet("/res/items/lingotes-forja.png");
        var ferro = TipoItem.BARRA_FERRO.getSprite();
        var cobre = TipoItem.BARRA_COBRE.getSprite();
        if (ferro.getWidth() != cobre.getWidth() || ferro.getHeight() != cobre.getHeight())
            throw new AssertionError("Ferro e cobre com escalas diferentes");
        int inicioX = 32, inicioY = 32, fimX = -1, fimY = -1;
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++)
            if ((arte.spritsheet.getRGB(x,y) >>> 24) != 0) {
                inicioX = Math.min(inicioX,x); inicioY = Math.min(inicioY,y);
                fimX = Math.max(fimX,x); fimY = Math.max(fimY,y);
            }
        if (ferro.getWidth()!=fimX-inicioX+1 || ferro.getHeight()!=fimY-inicioY+1)
            throw new AssertionError("Recorte do lingote de ferro");
        for (int y = 0; y < ferro.getHeight(); y++) for (int x = 0; x < ferro.getWidth(); x++)
            if (ferro.getRGB(x,y) != arte.spritsheet.getRGB(x + inicioX, y + inicioY))
                throw new AssertionError("Lingote de ferro deformado");
        System.out.println("OK: escada, entrega, save antigo e ferro na escala do cobre.");
    }
}
