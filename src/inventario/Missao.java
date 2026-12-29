package inventario;

import items.TipoItem;

enum Missao {
    LIMPEZA("Maré limpa", null, 100, "100 moedas", TipoItem.MACHADO, "Limpe a areia, a superfície e o fundo do mar."),
    TRONCOS("Primeiro corte", null, 3, "Serrote", TipoItem.SERROTE, "Leve as toras à longarina ao lado da casa."),
    FOGO("Noites de vigília", TipoItem.LENHA, 100, "Pederneira e tocha", TipoItem.PEDERNEIRA, "Rache troncos cortados com o machado."),
    SERRARIA("Corte preciso", TipoItem.MADEIRA, 3, "Marreta", TipoItem.MARRETA, "Use o serrote nos troncos."),
    BAU("Um lugar para guardar", TipoItem.MADEIRA_FINA, 20, "Projeto de baú", null, "Aproxime-se dos gravetos da copa."),
    PEDREIRA("Cabos de reposição", TipoItem.MADEIRA, 4, "Picareta", TipoItem.PICARRETA, "Serre uma tora inteira."),
    CARROCA("Caminho de pedra", TipoItem.PEDRA, 30, "Projeto de carroça", null, "Quebre pedras com a picareta."),
    SERRA("A oficina", null, 3, "Serra e bancada", null, "Leve as toras à longarina ao lado da casa."),
    CASA("Um teto novo", TipoItem.MADEIRA, 6, "Casa e escada", null, "Use o serrote nos troncos."),
    HORTA("Terra fértil", TipoItem.MADEIRA_FINA, 40, "Enxada e canteiro", TipoItem.ENXADA, "Recolha gravetos das copas."),
    MINA("Além da pedra", TipoItem.PEDRA, 50, "Alçapão e portas", null, "Extraia pedras para reforçar a mina."),
    FORNO("Fogo de fundição", TipoItem.CARVAO, 12, "Fornalha", null, "Procure pedras com carvão na mina."),
    METAL("Veios de ferro", TipoItem.MINERIO_FERRO, 18, "Forja e triturador", null, "Quebre as pedras com ferro."),
    DEPOSITO("Madeira de lei", TipoItem.MADEIRA, 8, "Longarina e coberta", null, "Serre uma tora inteira."),
    GALPAO("A grande obra", null, 5, "Galpão e demais projetos", null, "Leve as toras à longarina ao lado da casa.");

    final String titulo, premio, dica;
    final TipoItem material, ferramenta;
    final int meta;

    Missao(String titulo, TipoItem material, int meta, String premio, TipoItem ferramenta, String dica) {
        this.titulo = titulo;
        this.material = material;
        this.meta = meta;
        this.premio = premio;
        this.ferramenta = ferramenta;
        this.dica = dica;
    }

    int projetoPrincipal() {
        return switch(this){
            case BAU -> 0;
            case CARROCA -> 3;
            case SERRA -> 2;
            case CASA -> 4;
            case MINA -> 12;
            case FORNO -> 9;
            case METAL -> 18;
            case DEPOSITO -> 1;
            case GALPAO -> 21;
            default -> -1;
        };
    }

    ItemStack recompensa() {
        var pilha=new ItemStack(ferramenta==null?TipoItem.PROJETO_LENHADOR:ferramenta,1);
        if(ferramenta==null) pilha.definirProjeto(name());
        if(ferramenta!=null && ferramenta.ehEquipamentoForjavel())
            pilha.setNivelFerramenta(LigaForja.ACO.nivelDeEquipamento());
        return pilha;
    }

    int pagamento(){
        if(this==LIMPEZA)return 100;
        if(troncos())return meta*20;
        if(material==TipoItem.MADEIRA)return meta*4;
        if(material==TipoItem.LENHA || material==TipoItem.MADEIRA_FINA)return meta;
        return 0;
    }

    boolean troncos() { return this != LIMPEZA && material == null; }
}
