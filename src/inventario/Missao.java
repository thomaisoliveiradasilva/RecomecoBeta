package inventario;

import java.awt.image.BufferedImage;
import java.util.function.Supplier;

import construcao.ArmarioLivros;
import construcao.Bau;
import construcao.CasaDeMadeiraRustica;
import construcao.Fornalha;
import construcao.Longarina;
import construcao.MesaEstudos;
import construcao.MoverConstrucao;
import construcao.ProjetoCarroca;
import construcao.SerraCircular;
import items.TipoItem;

enum Missao {
    TOCHAS("Construa 10 tochas", 10, 40, TipoItem.TOCHA::getSprite,
            "Fabrique dez tochas no menu de construção.",
            "Abra a construção com Tab.", "Escolha Tocha artesanal.", "Cada tocha usa 1 carvão", "e 1 tronco cortado."),
    CARROCA("Construa uma carroça", 1, 150, ProjetoCarroca::getPrevia,
            "Conclua uma carroça no cenário.",
            "Posicione o projeto.", "Entregue " + ProjetoCarroca.MADEIRAS_NECESSARIAS + " gravetos.",
            "Finalize com a marreta."),
    FORNALHA("Construa uma fornalha", 1, 120, Fornalha::getPrevia,
            "Conclua uma fornalha no cenário.",
            "Posicione o projeto.", "Entregue " + Fornalha.MATERIAL_NECESSARIO + " pedras e", "finalize com a marreta."),
    SERRA("Construa uma serra", 1, 180, SerraCircular::getPrevia,
            "Conclua uma serra circular de bancada.",
            "Posicione o projeto.", "Entregue " + SerraCircular.MATERIAL_NECESSARIO + " gravetos e",
            SerraCircular.MATERIAL_NECESSARIO + " troncos cortados.", "Finalize com a marreta."),
    BAU("Construa um baú", 1, 65, Bau::getPrevia,
            "Conclua um baú no cenário.",
            "Posicione o projeto.", "Entregue " + Bau.MATERIAL_NECESSARIO + " gravetos e", "finalize com a marreta."),
    CASA("Construa uma casa", 1, 160, CasaDeMadeiraRustica::getPrevia,
            "Conclua uma casa de madeira rústica.",
            "Posicione o projeto.", "Entregue os troncos", "cortados, gravetos e", "pedras indicados.", "Finalize com a marreta."),
    LONGARINA("Construa uma longarina", 1, 90, Longarina::getPrevia,
            "Conclua uma longarina no cenário.",
            "Posicione o projeto.", "Entregue " + Longarina.LINHAS_NECESSARIAS + " linhas e "
                    + Longarina.TABUAS_NECESSARIAS + " tábuas.", "Finalize com a marreta."),
    RECEITA("Aprenda uma receita", 1, 80, ArmarioLivros::getPrevia,
            "Aprenda a receita do armário de livros.",
            "Compre o primeiro volume", "com a vovó no píer.", "Leia na mesa de estudos", "e resolva o enigma."),
    OBJETO("Estude um objeto", 1, 45, TipoItem.PEDRA::getSprite,
            "Estude um tipo de item pela primeira vez.",
            "Interaja com a mesa", "de estudos. Selecione", "um item na hotbar e", "confirme com J ou A."),
    MESA("Faça a mesa de estudos", 1, 100, MesaEstudos::getPrevia,
            "Conclua uma mesa de estudos no cenário.",
            "Posicione a mesa dentro", "de um local fechado.", "Entregue o material", "indicado e finalize", "com a marreta.");

    final String titulo;
    final int meta;
    final int recompensa;
    final Supplier<BufferedImage> imagem;
    final String descricao;
    final String[] detalhes;

    Missao(String titulo, int meta, int recompensa, Supplier<BufferedImage> imagem,
           String descricao, String... detalhes) {
        this.titulo = titulo;
        this.meta = meta;
        this.recompensa = recompensa;
        this.imagem = imagem;
        this.descricao = descricao;
        this.detalhes = detalhes;
    }

    static void registrarProjeto(MoverConstrucao projeto, Economia economia) {
        Missao missao = switch (projeto) {
            case ProjetoCarroca carroca -> CARROCA;
            case Fornalha fornalha -> FORNALHA;
            case SerraCircular serra -> SERRA;
            case Bau bau -> BAU;
            case CasaDeMadeiraRustica casa -> CASA;
            case Longarina longarina -> LONGARINA;
            case MesaEstudos mesa -> MESA;
            default -> null;
        };
        if (missao != null) economia.avancar(missao);
    }

    TipoItem[] materiais() {
        return switch (this) {
            case TOCHAS -> new TipoItem[] {TipoItem.CARVAO, TipoItem.MADEIRA};
            case CARROCA, SERRA -> new TipoItem[] {TipoItem.MADEIRA_FINA, TipoItem.MADEIRA};
            case FORNALHA -> new TipoItem[] {Fornalha.MATERIAL};
            case BAU -> new TipoItem[] {TipoItem.MADEIRA_FINA};
            case CASA -> new TipoItem[] {TipoItem.MADEIRA, TipoItem.MADEIRA_FINA, TipoItem.PEDRA};
            case LONGARINA -> new TipoItem[] {TipoItem.LINHA, TipoItem.TABUA};
            case RECEITA -> new TipoItem[] {TipoItem.LIVRO_MARCENEIRO_I};
            case OBJETO -> new TipoItem[0];
            case MESA -> new TipoItem[] {MesaEstudos.MATERIAL};
        };
    }
}
