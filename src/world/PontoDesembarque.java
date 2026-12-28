package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;

public enum PontoDesembarque {
    CONTINENTE("Continente", 143, 228, 90, 233),
    ILHA("Ilha", 111, 338, 97, 315),
    VILAREJO("Vilarejo", 403, 250, 420, 266),
    ILHA_DISTANTE("Ilha Distante", 1155, 329, 1135, 351),
    ILHA_DA_RUINA("Ilha da Ruína", 380, 375, 393, 405);

    static final int PIER_PRINCIPAL_TERRA_X = 134;
    static final int PIER_PRINCIPAL_TERRA_Y = 146;
    static final int PIER_PRINCIPAL_MAR_X_ORIGINAL = 84;
    static final int PIER_PRINCIPAL_MAR_Y_ORIGINAL = 43;

    final String nome;
    final int terraX;
    final int terraY;
    final int marX;
    final int marY;

    PontoDesembarque(String nome, int terraX, int terraY, int marX, int marY) {
        this.nome = nome;
        this.terraX = terraX;
        this.terraY = terraY;
        this.marX = marX;
        this.marY = marY;
    }

    Rectangle entrada(int margem) {
        // Centro em terra junto à linha da água, sem alterar as posições de retorno.
        var beira=switch(this){
            case CONTINENTE -> new java.awt.Point(117,230);
            case ILHA -> new java.awt.Point(106,330);
            case VILAREJO -> new java.awt.Point(409,255);
            case ILHA_DISTANTE -> new java.awt.Point(1145,340);
            case ILHA_DA_RUINA -> new java.awt.Point(388,392);
        };
        return new Rectangle(beira.x-margem-10,beira.y-margem-9,21,19);
    }

    String nomeCais() {
        return switch (this) {
            case CONTINENTE -> "Píer das Pedras";
            case VILAREJO -> "Píer e oficina do Vilarejo";
            default -> "Píer · " + nome;
        };
    }

    static void desenharMarcador(Graphics g, int x, int y) {
        g.setColor(new Color(65, 41, 32));
        g.fillRect(x - 6, y - 3, 12, 6);
        g.fillRect(x - 2, y + 3, 4, 5);
        g.setColor(new Color(210, 157, 98));
        g.fillRect(x - 5, y - 2, 10, 3);
        g.fillRect(x - 1, y + 1, 2, 6);
    }
}
