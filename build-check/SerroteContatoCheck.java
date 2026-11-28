import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.arvores.ArvoreQuadrada;
import world.SceneRecursos;

public class SerroteContatoCheck {
    static class Cena extends SceneRecursos {
        Cena(Player p) { super(p, new Hotbar()); }
        public void render(Graphics g) {}
    }
    static void field(Player p, String name, Object value) throws Exception {
        var f = Player.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(p, value);
    }
    static void check(boolean ok, String text) {
        if (!ok) throw new AssertionError(text);
    }
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Player p = new Player(100, 100, 16, 32, null);
        Cena cena = new Cena(p);
        field(p, "linhaFerramentas", 4);
        field(p, "ataqueIndex", 2);
        field(p, "usandoFerramenta", true);
        for (int direcao : new int[]{p.direita, p.esquerda}) {
            field(p, "direcaoAtaque", direcao);
            check(!cena.serroteEmContato(p), "Som sem alvo");
            Rectangle area = p.getAreaImpactoFerramenta();
            ArvoreQuadrada tronco = ArvoreQuadrada.criarTroncoCarregavel(
                    area.x, area.y + area.height);
            cena.objetos.add(tronco);
            check(cena.serroteEmContato(p), "Contato nao detectado");
            field(p, "usandoFerramenta", false);
            check(!cena.serroteEmContato(p), "Som com ferramenta parada");
            field(p, "usandoFerramenta", true);
            tronco.setX(10000);
            check(!cena.serroteEmContato(p), "Som com tronco distante");
            cena.objetos.clear();
            cena.objetos.add(new ArvoreQuadrada(area.x, area.y, 160, 112, null));
            check(!cena.serroteEmContato(p), "Som em arvore em pe");
            cena.objetos.clear();
        }
        // A colisão de metal acompanha os recortes corrigidos nos dois sentidos.
        for (int row=0; row<3; row++) for (int direcao : new int[]{p.direita,p.esquerda}) {
            field(p,"linhaFerramentas",row); field(p,"ataqueIndex",2);
            field(p,"direcaoAtaque",direcao);
            int localX=-16+(row==0?0:-1)+40;
            int localY=-16+(row==2?-1:0)+36;
            if(direcao==p.esquerda) localX=16-localX-1;
            check(p.cabecaFerramentaAtinge(new Rectangle(
                    100+localX*2,100+localY*2,2,2)),"Metal sem colisao, linha="+row);
            check(!p.cabecaFerramentaAtinge(new Rectangle(110,125,2,2)),
                    "Corpo causou impacto, linha="+row);
        }
        BufferedImage out = new BufferedImage(960, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(65,75,85)); g.fillRect(0,0,960,800);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        field(p, "direcaoAtaque", p.direita);
        p.setX(0); p.setY(0);
        for (int row=0; row<4; row++) for(int frame=0;frame<4;frame++) {
            field(p, "linhaFerramentas", row); field(p, "ataqueIndex", frame);
            Graphics2D cell=(Graphics2D)g.create();
            cell.translate(frame*240+80,row*200+64);
            cell.scale(2,2);
            p.renderUsoFerramenta(cell); cell.dispose();
        }
        g.dispose();
        ImageIO.write(out,"png",new File("build-check/alinhamento-corrigido.png"));
        System.out.println("PASS: contato nos dois sentidos; silencio sem alvo, parado, distante e em arvore em pe.");
    }
}
