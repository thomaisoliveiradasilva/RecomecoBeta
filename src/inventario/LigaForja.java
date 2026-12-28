package inventario;

import java.awt.Color;
import items.TipoItem;

public enum LigaForja {
        FERRO_REFORCADO("Ferro ref.", TipoItem.BARRA_FERRO_REFORCADO, 1, 0xb7c1ce, new ItemStack(TipoItem.BARRA_FERRO, 1),
                new ItemStack(TipoItem.PO_DE_CARVAO, 1)),
        ACO("Aço", TipoItem.ACO, 2, 0xc2d1d7, new ItemStack(TipoItem.BARRA_FERRO_REFORCADO, 1),
                new ItemStack(TipoItem.PO_DE_CARVAO, 2)),
        OURO("Ouro", TipoItem.OURO, 0, 0xf8cf32, true, new ItemStack(TipoItem.PEPITA_OURO, 1)),
        REFORCADO("Aço ref.", TipoItem.ACO_MELHORADO, 3, 0x718094, new ItemStack(TipoItem.ACO, 1),
                new ItemStack(TipoItem.PO_DE_COBRE, 2), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        ADAMANTITA("Adamantita", TipoItem.ADAMANTITA, 0, 0xe9ecfb, new ItemStack(TipoItem.ACO_MELHORADO, 1),
                new ItemStack(TipoItem.PO_DE_FERRO_PURO, 1), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        VENENITA("Venenita", TipoItem.ACO_MAGICO, 4, 0xba86ec, new ItemStack(TipoItem.VENENITA_BRUTA, 1), new ItemStack(TipoItem.PO_DE_FERRO_PURO, 1)),
        DIAMANTITA("Diamantita", TipoItem.ACO_MALIGNO, 5, 0x3fbeeb, new ItemStack(TipoItem.DIAMANTITA_BRUTA, 1), new ItemStack(TipoItem.PO_DE_ACO_MELHORADO, 1), new ItemStack(TipoItem.PO_DE_PEDRA, 1)),
        DRAGONITA("Dragônico", TipoItem.DRAGONITA, 0, 0xd74d64, new ItemStack(TipoItem.DRAGONITA_BRUTA, 1)),
        CURA("Cura lendária", TipoItem.ACO_LENDARIO, 6, 0x6bd94f, new ItemStack(TipoItem.DRAGONITA, 1),
                new ItemStack(TipoItem.PO_DE_FERRO_PURO, 2), new ItemStack(TipoItem.PO_DE_RUBI, 2)),
        DEUSES("Dos deuses", TipoItem.LENDARIO_DOS_DEUSES, 0, 0xfff0ab, new ItemStack(TipoItem.SUPREMO, 1),
                new ItemStack(TipoItem.OURO, 1), new ItemStack(TipoItem.DRAGONITA, 1), new ItemStack(TipoItem.ACO_LENDARIO, 1)),
        SUPREMO("Supremo", TipoItem.SUPREMO, 0, 0xf8dd31, ingredientesSupremo()),

        FERRO_COMUM("Ferro", TipoItem.BARRA_FERRO, TipoItem.MINERIO_FERRO),
        COBRE_COMUM("Cobre", TipoItem.BARRA_COBRE, TipoItem.MINERIO_COBRE),
        BRONZE_COMUM("Bronze", TipoItem.BRONZE, TipoItem.MINERIO_BRONZE),
        VENENITA_BRUTA("Venenita bruta", TipoItem.VENENITA_BRUTA, TipoItem.MINERIO_VENENITA, 1),
        DIAMANTITA_BRUTA("Diamantita bruta", TipoItem.DIAMANTITA_BRUTA, TipoItem.MINERIO_DIAMANTITA, 1),
        DRAGONITA_BRUTA("Dragônico bruto", TipoItem.DRAGONITA_BRUTA, TipoItem.MINERIO_DRAGONICO, 1);

        private final boolean fornalhaComum;

        LigaForja(String nome, TipoItem metal, TipoItem minerio) {
            this(nome, metal, minerio, construcao.Fornalha.MINERIOS_POR_LINGOTE);
        }

        LigaForja(String nome, TipoItem metal, TipoItem minerio, int quantidade) {
            this(nome, metal, 0, 0, true, new ItemStack(minerio, quantidade));
        }

        public boolean naFornalhaComum() { return fornalhaComum; }

        public static LigaForja paraNivel(int nivel) {
            for (var liga : values()) if (liga.nivel == nivel && nivel > 0) return liga;
            return null;
        }

        public Color corMetal() { return cor; }
        public int nivelDeEquipamento() { return nivel; }

        final String nome;
        final TipoItem metal;
        final int nivel;
        final Color cor;
        final ItemStack[] materiais;

        LigaForja(String nome, TipoItem metal, int nivel, int cor, ItemStack... materiais) {
            this(nome, metal, nivel, cor, false, materiais);
        }

        LigaForja(String nome, TipoItem metal, int nivel, int cor, boolean fornalhaComum, ItemStack... materiais) {
            this.fornalhaComum = fornalhaComum;
            this.nome = nome;
            this.metal = metal;
            this.nivel = nivel;
            this.cor = new Color(cor);
            this.materiais = materiais;
        }
    public TipoItem produto() { return metal; }
    public int custoEquipamento(TipoItem equipamento) {
        boolean arma = equipamento == TipoItem.ESPADA || equipamento == TipoItem.MACA_DE_GUERRA;
        if (nivel >= 5) return arma ? 3 : 2;
        return nivel >= 3 || nivel == 2 && arma ? 2 : 1;
    }
    public boolean podeRefinar(Inventory inventario) {
        return podeRefinar(inventario, 1);
    }

    public boolean podeRefinar(Inventory inventario, int quantidade) {
        if (naFornalhaComum() || quantidade < 1 || quantidade > produto().getLimitePilha()) return false;
        for (var item : materiais)
            if (inventario.contarMaterial(item.getTipo()) < item.getQuantidade() * quantidade) return false;
        return true;
    }
    public TipoItem base() { return materiais[0].getTipo(); }
    public int custoBase() { return materiais[0].getQuantidade(); }
    public int quantidadeDeAditivos() { return materiais.length - 1; }
    public ItemStack aditivo(int indice) { return materiais[indice + 1].copiar(materiais[indice + 1].getQuantidade()); }

    public static LigaForja paraProduto(TipoItem tipo) {
        for (var liga : values()) if (liga.metal == tipo) return liga;
        return null;
    }
    private static ItemStack[] ingredientesSupremo() {
        return java.util.stream.Stream.of(TipoItem.BARRA_FERRO, TipoItem.BARRA_FERRO_REFORCADO, TipoItem.BARRA_COBRE,
                TipoItem.ACO, TipoItem.BRONZE, TipoItem.OURO, TipoItem.ACO_MELHORADO, TipoItem.ADAMANTITA,
                TipoItem.ACO_MAGICO, TipoItem.ACO_MALIGNO, TipoItem.DRAGONITA, TipoItem.ACO_LENDARIO)
                .map(tipo -> new ItemStack(tipo, 1)).toArray(ItemStack[]::new);
    }
}
