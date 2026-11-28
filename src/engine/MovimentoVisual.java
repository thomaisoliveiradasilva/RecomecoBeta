package engine;

/** Interpola somente o desenho; nunca altera coordenadas de colisão ou de save. */
public final class MovimentoVisual {
    private Object contexto;
    private double penultimoX, penultimoY, anteriorX, anteriorY, atualX, atualY;
    private boolean iniciado;

    public void registrar(Object contexto, double x, double y) {
        boolean salto = !iniciado || this.contexto != contexto
                || Math.abs(x - atualX) > 32 || Math.abs(y - atualY) > 32;
        penultimoX = salto ? x : anteriorX;
        penultimoY = salto ? y : anteriorY;
        anteriorX = salto ? x : atualX;
        anteriorY = salto ? y : atualY;
        atualX = x; atualY = y;
        this.contexto = contexto;
        iniciado = true;
    }

    public double x(Object contexto, double real, double fracao) {
        return iniciado && this.contexto == contexto && Math.abs(real - atualX) < 0.0001
                ? interpolar(penultimoX, anteriorX, atualX, fracao) : real;
    }

    public double y(Object contexto, double real, double fracao) {
        return iniciado && this.contexto == contexto && Math.abs(real - atualY) < 0.0001
                ? interpolar(penultimoY, anteriorY, atualY, fracao) : real;
    }

    private static double interpolar(double penultimo, double anterior, double atual, double fracao) {
        if (fracao < 0) return anterior + (anterior - penultimo) * fracao;
        return anterior + (atual - anterior) * fracao;
    }
}
