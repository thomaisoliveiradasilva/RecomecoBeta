import inventario.BackpackGrid;
import inventario.ItemStack;
import items.TipoItem;
import save.DadosSave;
import java.nio.file.*;
import java.util.Properties;

public class AdicionarMineriosSave {
    private static int total(DadosSave dados, TipoItem tipo) {
        int total = 0;
        for (int i=0; i<BackpackGrid.COLUNAS * BackpackGrid.LINHAS; i++) {
            var pilha = dados.item("inventario.mochila." + i);
            if (pilha != null && pilha.getTipo() == tipo) total += pilha.getQuantidade();
        }
        return total;
    }
    private static void adicionar(DadosSave dados, TipoItem tipo, int quantidade) {
        for (boolean juntar : new boolean[]{true, false}) {
            for (int i=0; i<BackpackGrid.COLUNAS * BackpackGrid.LINHAS && quantidade > 0; i++) {
                String chave = "inventario.mochila." + i;
                var pilha = dados.item(chave);
                if (juntar ? pilha == null || pilha.getTipo() != tipo : pilha != null) continue;
                int atual = pilha == null ? 0 : pilha.getQuantidade();
                int adicao = Math.min(quantidade, tipo.getLimitePilha() - atual);
                if (adicao <= 0) continue;
                dados.item(chave, new ItemStack(tipo, atual + adicao));
                quantidade -= adicao;
            }
        }
        if (quantidade != 0) throw new IllegalStateException("Sem espaço na mochila para " + tipo);
    }
    public static void main(String[] args) throws Exception {
        var entrada = Path.of(args[0]);
        var props = new Properties();
        try (var stream = Files.newInputStream(entrada)) { props.load(stream); }
        var dados = new DadosSave(props);
        int cobre = total(dados, TipoItem.BARRA_COBRE);
        int rubis = total(dados, TipoItem.RUBI);
        adicionar(dados, TipoItem.BARRA_COBRE, 500);
        adicionar(dados, TipoItem.RUBI, 300);
        if (total(dados, TipoItem.BARRA_COBRE) != cobre + 500 || total(dados, TipoItem.RUBI) != rubis + 300)
            throw new AssertionError("Saldo incorreto");
        try (var stream = Files.newOutputStream(Path.of(args[1]))) { dados.copiarPropriedades().store(stream, "Conquista do Paraiso"); }
        System.out.printf("Mochila: cobre %d -> %d; rubis %d -> %d.%n", cobre, cobre + 500, rubis, rubis + 300);
    }
}
