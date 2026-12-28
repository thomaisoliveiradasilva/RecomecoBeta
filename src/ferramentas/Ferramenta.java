package ferramentas;

public class Ferramenta {
    private final String nome;
    private final int forca;

    public Ferramenta(String nome, int forca) {
        if (forca <= 0) throw new IllegalArgumentException("A força deve ser positiva.");
        this.nome = nome;
        this.forca = forca;
    }

    public String getNome() { return nome; }
    public int getForca() { return forca; }
}
