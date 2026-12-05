package plataformas;

import java.awt.Point;

public final class PlataformaInclinada extends Plataforma {
    private final Point[] perfil;
    private final boolean permiteDescida;

    public PlataformaInclinada(Point... perfil) {
        this(false, perfil);
    }

    public PlataformaInclinada(boolean permiteDescida, Point... perfil) {
        super(perfil[0].x, perfil[0].y, perfil[perfil.length - 1].x - perfil[0].x, 16);
        this.perfil = perfil;
        this.permiteDescida = permiteDescida;
    }

    public boolean permiteDescidaEm(int altura) {
        if (!permiteDescida) return false;
        for (int i = 1; i < perfil.length; i++) {
            int anterior = perfil[i - 1].y;
            int seguinte = perfil[i].y;
            if (altura > Math.min(anterior, seguinte) && altura < Math.max(anterior, seguinte)) return true;
        }
        return false;
    }

    @Override
    public int alturaEm(int x) {
        for (int i = 1; i < perfil.length; i++) {
            Point inicio = perfil[i - 1];
            Point fim = perfil[i];
            if (x > fim.x) continue;
            double trecho = (double) (Math.max(x, inicio.x) - inicio.x) / (fim.x - inicio.x);
            return (int) Math.round(inicio.y + trecho * (fim.y - inicio.y));
        }
        return perfil[perfil.length - 1].y;
    }
}
