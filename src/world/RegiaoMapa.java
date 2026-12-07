package world;

import java.awt.Rectangle;

enum RegiaoMapa {
    ILHA("Ilha", 151, 368, Paisagem.COSTA, 1080, 6, 4),
    ILHA_DISTANTE("Ilha Distante", 1230, 330, Paisagem.COSTA, 1440, 8, 6),
    COSTELA_ANTIGA("Costela Antiga", 235, 183, Paisagem.RUINAS, 1200, 2, 11),
    PEQUENA_MONTANHA("Pequena Montanha", 198, 154, Paisagem.MONTANHA, 1100, 3, 9),
    FLORESTA_DA_MONTANHA("Floresta da Montanha", 270, 126, Paisagem.FLORESTA, 1520, 13, 5),
    PONTE_DO_VILAREJO("Ponte do Vilarejo", 336, 193, Paisagem.PONTE, 1160, 4, 4),
    LAGOA_DO_RIO("Lagoa do Rio", 308, 231, Paisagem.RIO, 1260, 8, 4),
    MONTANHA_DO_RIO("Montanha do Rio", 337, 96, Paisagem.RIO, 1440, 5, 9),
    MONTANHA_LESTE("Montanha Leste", 372, 117, Paisagem.MONTANHA, 1540, 4, 14),
    MONTANHA_OESTE("Montanha Oeste", 302, 105, Paisagem.MONTANHA, 1500, 5, 13),
    PEDREIRA("Pedreira", 205, 173, Paisagem.ROCHA, 1300, 0, 20),
    GRANDE_PONTE("Grande Ponte", 266, 356, Paisagem.PONTE, 1760, 3, 3),
    PEDRA_ANTIGA("Pedra Antiga", 395, 341, Paisagem.RUINAS, 1180, 4, 12),
    VILAREJO("Vilarejo", 351, 254, Paisagem.VILA, 1380, 5, 5),
    ILHA_DA_RUINA("Ilha da Ruína", 367, 373, Paisagem.RUINAS, 1240, 5, 8);

    enum Paisagem { COSTA, MONTANHA, FLORESTA, PONTE, RIO, ROCHA, RUINAS, VILA }

    final String nome;
    final int xNaArte;
    final int yNaArte;
    final Paisagem paisagem;
    final int largura;
    final int arvores;
    final int pedras;

    RegiaoMapa(String nome, int x, int y, Paisagem paisagem, int largura, int arvores, int pedras) {
        this.nome = nome;
        this.xNaArte = x;
        this.yNaArte = y;
        this.paisagem = paisagem;
        this.largura = largura;
        this.arvores = arvores;
        this.pedras = pedras;
    }

    Rectangle entrada(int margem) {
        return new Rectangle(xNaArte - margem - 7, yNaArte - margem - 6, 15, 13);
    }

    SceneType tipo() { return SceneType.valueOf(name()); }
}
