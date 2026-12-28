package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import construcao.*;
import save.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class ConstrucoesNaFrenteCheck {
    static void pintar(Graphics g, Color cor) {
        g.setColor(cor);
        g.fillRect(0, 0, 8, 8);
    }
    public static void main(String[] args) {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 110, 16, 32, null);
        Game.player = jogador;
        var cena = new CasaInterior(jogador, new Hotbar(), null);
        int piso = CasaInterior.PISO_Y;
        var fundo = new Bau(240, 0) {
            @Override public void render(Graphics g) { pintar(g, Color.RED); }
        };
        fundo.setY(piso - fundo.getHeight());
        cena.adicionarBau(fundo);
        var amolador = new objetos.Amolador(240, piso - objetos.Amolador.ALTURA);
        cena.getObjetosConstrucao().add(amolador);
        var mesa = new MesaEstudos(240, 0);
        mesa.setY(piso - mesa.getHeight());
        if (!cena.localLivreSobreSuperficie(mesa, jogador, mesa.getHitbox(), false))
            throw new AssertionError("Construções já colocadas bloquearam o móvel");
        Rectangle semApoio = mesa.getHitbox();
        semApoio.y -= 20;
        if (cena.localLivreSobreSuperficie(mesa, jogador, semApoio, false))
            throw new AssertionError("Móvel foi aceito no ar");
        var frente = new Bau(240, 0) {
            @Override public void render(Graphics g) { pintar(g, Color.GREEN); }
        };
        frente.setY(piso - frente.getHeight());
        cena.colocarConstrucaoNaFrente(frente);
        cena.adicionarBau(frente);
        var tela = new BufferedImage(500, 450, BufferedImage.TYPE_INT_ARGB);
        var g = tela.createGraphics();
        cena.renderizarConstrucoes(g);
        g.dispose();
        if (tela.getRGB(1, 1) != Color.GREEN.getRGB()
                || cena.encontrarConstrucaoEdicao(new Rectangle(242, frente.getY() + 2, 2, 2)) != frente)
            throw new AssertionError("O objeto da frente não foi desenhado ou selecionado primeiro");
        var bau = new Bau(350, piso - fundo.getHeight());
        cena.colocarConstrucaoNaFrente(bau);
        var dados = new DadosSave();
        ObjetosSave.salvar(dados, "bau", bau);
        var lido = (Bau) ObjetosSave.ler(dados, "bau", cena, new ContextoMundo());
        if (lido.getOrdemNaCamada() != bau.getOrdemNaCamada())
            throw new AssertionError("Ordem de desenho não persistiu");
        System.out.println("OK: construção na frente de objetos existentes, apoio no piso, desenho, seleção e save.");
    }
}
