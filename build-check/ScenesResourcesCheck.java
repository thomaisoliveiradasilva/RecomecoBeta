import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import objetos.*;
import objetos.arvores.*;
import world.*;
import main.Game;

class ScenesResourcesCheck {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    public static void main(String[] args) {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        for(int n=0;n<3;n++) {
            int chao=n==2?295:285;
            Player p=new Player(140,chao-64,16,32,null);
            Hotbar h=new Hotbar();p.setHotbar(h);
            SceneRecursos c=n==0?new PraiaCoqueiral(p,h):n==1?new PraiaPequena(p,h):new PontaDePedra(p,h);
            int arvores=n==0?10:6;
            check(c.objetos.stream().filter(o -> o instanceof ArvoreQuadrada).count()==arvores,"Arvores");
            check(c.objetos.stream().filter(o -> o instanceof Pedra).count()==arvores*2,"Pedras");
            for(Objeto o:c.objetos)check(o.getHitbox().getMaxX()<c.getLarguraCenario() && o.getHitbox().getMaxY()==chao,"Posicao");
            h.setItem(0,new ItemStack(TipoItem.MACHADO,1));
            ArvoreQuadrada a=(ArvoreQuadrada)c.objetos.get(0);
            for(int g=0;g<5;g++){p.iniciarUsoFerramenta();for(int t=0;t<20;t++)c.tick();}
            for(int t=0;t<90;t++)c.tick();
            check(a.getEstado()==ArvoreQuadrada.Estado.NO_CHAO,"Queda");
            check(c.objetos.stream().filter(o -> o instanceof Toco).count()==1,"Toco");
            p.setX(294);h.setItem(0,new ItemStack(TipoItem.MARRETA,1));
            for(int g=0;g<3;g++){p.iniciarUsoFerramenta();for(int t=0;t<20;t++)c.tick();}
            for(int t=0;t<30;t++)c.tick();
            check(c.objetos.stream().filter(o -> o instanceof Pedra).count()==arvores*2-1,"Quebra de pedra");
            var img=new java.awt.image.BufferedImage(960,480,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            var graphics=img.createGraphics();c.render(graphics);graphics.dispose();
        }
        audios.Audio.fechar();
        System.out.println("PASS: distribuicao, limites, golpes, queda, toco e renderizacao nas tres cenas.");
    }
}
