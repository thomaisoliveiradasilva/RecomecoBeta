package save;

// RECONSTRÓI AS REFERÊNCIAS SOMENTE DEPOIS DE LER TODOS OS OBJETOS.
public final class ContextoMundo {
    private final java.util.Map<String, objetos.Objeto> objetos = new java.util.HashMap<>();
    private final java.util.List<Runnable> referencias = new java.util.ArrayList<>();
    private int profundidade;

    public void entrar() {
        if (++profundidade > 64) throw new IllegalArgumentException("Mundo com profundidade excessiva.");
    }
    public void sair() { profundidade--; }
    public void registrar(objetos.Objeto objeto) {
        if (objetos.size() >= 100000 || objetos.putIfAbsent(objeto.getIdSave(), objeto) != null)
            throw new IllegalArgumentException("Objeto duplicado ou limite do mundo excedido.");
    }
    public void depois(Runnable acao) { referencias.add(acao); }
    public veiculos.Carroca carroca(String id) {
        if (id.isEmpty()) return null;
        if (!(objetos.get(id) instanceof veiculos.Carroca carroca))
            throw new IllegalArgumentException("Referência de carroça inválida: " + id);
        return carroca;
    }
    public void resolver() {
        referencias.forEach(Runnable::run);
        for (objetos.Objeto objeto : objetos.values()) {
            if (objeto instanceof veiculos.Carroca carroca) carroca.validarEngatesSave();
        }
    }
}
