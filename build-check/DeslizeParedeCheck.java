package world;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import java.awt.image.BufferedImage;

public class DeslizeParedeCheck {
    static java.lang.reflect.Field campo(String nome) throws Exception {
        var campo = Player.class.getDeclaredField(nome);
        campo.setAccessible(true);
        return campo;
    }
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(100, 92, 32, 64, null);
        Game.player = jogador;
        Hotbar barra = new Hotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        Subsolo mina = new Subsolo(jogador, barra, null, null);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        atual.set(Game.sceneManager, mina);
        var quadros = (BufferedImage[]) campo("deslizeParedeSprites").get(jogador);
        if (quadros.length != 4) throw new AssertionError("Contagem de quadros");
        for (int i = 0; i < 4; i++)
            for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++)
                if (quadros[i].getRGB(x, y) != Game.sprite.spritsheet.getRGB(1120 + i * 32 + x, y))
                    throw new AssertionError("Quadro recortado incorretamente");
        var lado = campo("ladoDeslizeParede");
        var quadro = campo("quadroDeslizeParede");
        for (int sentido : new int[]{1, -1}) {
            mina = new Subsolo(jogador, barra, null, null);
            atual.set(Game.sceneManager, mina);
            jogador.iniciarIdleAoEntrar();
            jogador.setX(sentido > 0 ? Subsolo.INICIO_X + Subsolo.ESPACO_INICIAL - 32 : Subsolo.INICIO_X);
            jogador.setY(Subsolo.INICIO_Y + 12);
            jogador.vy = 2;
            jogador.setRight(sentido > 0);
            jogador.setLeft(sentido < 0);
            for (int t = 0; t < 38; t++) {
                mina.tick();
                if (lado.getInt(jogador) != sentido || jogador.vy > 1.25 || quadro.getInt(jogador) != Math.min(3, t / 4))
                    throw new AssertionError("Deslize na parede " + sentido + " tick " + t + ": lado=" + lado.getInt(jogador) + " vy=" + jogador.vy);
            }
            int face = campo("faceDeslizeParede").getInt(jogador);
            var imagem = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
            var desenho = imagem.createGraphics();
            var render = Player.class.getDeclaredMethod("renderDeslizeNaParede", java.awt.Graphics.class);
            render.setAccessible(true);
            render.invoke(jogador, desenho);
            desenho.dispose();
            int borda = sentido > 0 ? 0 : imagem.getWidth();
            for (int y = 0; y < imagem.getHeight(); y++) for (int px = 0; px < imagem.getWidth(); px++) {
                if ((imagem.getRGB(px, y) >>> 24) != 0)
                    borda = sentido > 0 ? Math.max(borda, px) : Math.min(borda, px);
            }
            if (borda != (sentido > 0 ? face - 1 : face)) throw new AssertionError("Mão solta da parede");
            jogador.setPuloPressionado(true);
            mina.tick();
            if (lado.getInt(jogador) != 0 || jogador.vy >= 0)
                throw new AssertionError("O wall jump deve sair da pose");
            jogador.atualizarDeslizeNaParede(sentido, face);
            if (quadro.getInt(jogador) != 0) throw new AssertionError("Novo contato deve começar do primeiro quadro");
            int x = sentido > 0 ? Subsolo.INICIO_X + Subsolo.ESPACO_INICIAL - 32 : Subsolo.INICIO_X;
            int coluna = (x + 16) / Subsolo.LARGURA_BLOCO;
            int linha = Subsolo.INICIO_Y / Subsolo.ALTURA_BLOCO;
            while (mina.getTipoBloco(coluna, linha) == 0) linha++;
            int piso = linha * Subsolo.ALTURA_BLOCO;
            jogador.iniciarIdleAoEntrar();
            jogador.setX(x);
            jogador.setY(piso - jogador.getCorpoParaParede().height);
            jogador.setRight(sentido > 0);
            jogador.setLeft(sentido < 0);
            mina.tick();
            if (!jogador.estaNoChao()) throw new AssertionError("Sem apoio ao andar junto ao bloco");
            jogador.setPuloPressionado(true);
            mina.tick();
            if (jogador.vy >= 0) throw new AssertionError("Pulo bloqueado junto ao bloco");
            jogador.setPuloPressionado(false);
        }
        var bloco = new plataformas.PlataformaAndar(200, 96, 32, 32, mina);
        jogador.setX(168);
        jogador.setY(126);
        var corpoAntes = jogador.getCorpoParaParede();
        jogador.setX(170);
        jogador.setY(120);
        jogador.vy = -6;
        Collision.plataforma(jogador, bloco, corpoAntes);
        if (jogador.getX() != 168 || jogador.getY() != 120 || jogador.vy != -6)
            throw new AssertionError("A quina lateral interrompeu a subida");
        jogador.setX(200);
        jogador.setY(128);
        corpoAntes = jogador.getCorpoParaParede();
        jogador.setY(120);
        jogador.vy = -8;
        Collision.plataforma(jogador, bloco, corpoAntes);
        if (jogador.getY() != 122 || jogador.vy != 0)
            throw new AssertionError("A folga da cabeça não respeitou o teto real");
        System.out.println("OK: quatro quadros, ambas as paredes, avanço da animação e saída no wall jump.");
    }
}





