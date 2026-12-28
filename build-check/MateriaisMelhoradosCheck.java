package inventario;
import items.TipoItem;
import construcao.Triturador;
import plataformaTiles.BombaDagua;

public class MateriaisMelhoradosCheck {
    static void conferir(ConstructionGrid grade, int slot, TipoItem tipo, int quantidade) {
        var pilha = grade.getMateriais(slot)[0];
        if (pilha.getTipo() != tipo || pilha.getQuantidade() != quantidade)
            throw new AssertionError("Receita incorreta no slot " + slot);
    }
    public static void main(String[] args) {
        var grade = new ConstructionGrid();
        grade.carregarConstrucaoManual();
        conferir(grade, ConstructionGrid.SLOT_MOTOR_SERRA, TipoItem.BARRA_FERRO_REFORCADO, 1);
        conferir(grade, ConstructionGrid.SLOT_MOTOR_REFORCADO, TipoItem.ACO, 2);
        conferir(grade, ConstructionGrid.SLOT_MOTOR_INDUSTRIAL, TipoItem.ACO_MELHORADO, 4);
        conferir(grade, 20, TipoItem.BARRA_FERRO_REFORCADO, 5);
        conferir(grade, 22, BombaDagua.MATERIAL, BombaDagua.BARRAS_NECESSARIAS);
        conferir(grade, ConstructionGrid.SLOT_BALDE_METAL, TipoItem.BARRA_FERRO_REFORCADO, ConstructionGrid.FERRO_POR_BALDE);
        conferir(grade, ConstructionGrid.SLOT_ENGRENAGEM, TipoItem.BARRA_FERRO_REFORCADO, 2);
        conferir(grade, ConstructionGrid.SLOT_AMOLADOR, TipoItem.BARRA_FERRO_REFORCADO, 1);
        if (Triturador.materiais(true).getLast().tipo() != TipoItem.BARRA_FERRO_REFORCADO)
            throw new AssertionError("Triturador grande sem receita atualizada");
        System.out.println("OK: receitas da bancada com ferro reforçado, aço e aço reforçado.");
    }
}
