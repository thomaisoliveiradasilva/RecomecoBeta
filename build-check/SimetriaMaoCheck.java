package world;
import main.Game;
import entidades.Player;
import objetos.*;
import construcao.Triturador;
public class SimetriaMaoCheck {
    public static void main(String[] args) {
        Game.menuInicial.fechar();
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player p = new Player(320, 220, 16, 32, null);
        Game.player = p;
        var sprite = Game.sprite.getSprite(16, 448, 16, 16);
        for (Objeto o : new Objeto[]{new Pedra(0,0,Pedra.Veio.COMUM), new Pedra(0,0,Pedra.Veio.FERRO),
                new Caixa(0,0,16,16,sprite), new Balde(0,0,16,16,sprite),
                new Triturador(0,0,false), new Triturador(0,0,true)}) {
            p.objetoSegurando = o;
            p.direcaoAtual = p.direita;
            p.atualizarPosicaoObjeto();
            int dx = o.getX()-p.getX(), y = o.getY();
            p.direcaoAtual = p.esquerda;
            p.atualizarPosicaoObjeto();
            int largura = o instanceof Triturador ? o.getWidth() : o.getLarguraVisual();
            if (dx != 23 || o.getX()+largura-p.getX() != 32-dx || y != o.getY())
                throw new AssertionError(o.getClass());
            System.out.println(o.getClass().getSimpleName()+" "+largura+" OK");
            if (o instanceof Triturador) {
                p.segurando = true;
                var imagem = new java.awt.image.BufferedImage(672, 480, 2);
                var g = imagem.createGraphics();
                p.renderObjetoNasMaos(g);
                p.direcaoAtual = p.direita;
                p.atualizarPosicaoObjeto();
                p.renderObjetoNasMaos(g);
                g.dispose();
                int pixels = 0;
                for (int i = 0; i < 336; i++) for (int j = 0; j < 480; j++) {
                    int cor = imagem.getRGB(i,j);
                    if (cor != imagem.getRGB(671-i,j)) throw new AssertionError("Assimetria visual");
                    if (cor != 0) pixels++;
                }
                if (pixels == 0) throw new AssertionError("Imagem vazia");
                p.segurando = false;
            }
        }
    }
}
