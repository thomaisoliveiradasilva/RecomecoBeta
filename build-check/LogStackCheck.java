import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import objetos.arvores.*;
import world.*;
import main.Game;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

class LogStackCheck {
    static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    static ArvoreQuadrada log(int x) {
        var a=new ArvoreQuadrada(x,61,160,112,null);
        var m=new ItemStack(TipoItem.MACHADO,1);
        for(int i=0;i<5;i++)a.receberGolpe(m);
        for(int i=0;i<110;i++)a.tick();
        a.consumirTocoPendente();
        for(int i=0;i<5;i++)a.receberGolpe(m);
        for(int i=0;i<20;i++)a.tick();
        a.consumirMadeiraPendente();return a;
    }
    public static void main(String[] args)throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Player p=new Player(220,221,16,32,null);Hotbar h=new Hotbar();p.setHotbar(h);
        PraiaCoqueiral cena=new PraiaCoqueiral(p,h);cena.objetos.clear();
        var logs=new ArvoreQuadrada[]{log(80),log(180),log(280),log(380)};
        for(var a:logs)cena.objetos.add(a);
        int ultimoDeslocamento=100;
        for(int i=0;i<3;i++) {
            check(p.iniciarPegarTronco(logs[i]),"Recusou tronco");
            for(int t=0;t<30;t++)cena.tick();
            check(p.getQuantidadeTroncos()==i+1 && p.segurando,"Pilha incorreta");
            int inicio=p.getX();p.right=true;
            for(int t=0;t<10;t++)cena.tick();p.right=false;
            int deslocamento=p.getX()-inicio;
            check(deslocamento<ultimoDeslocamento,"Peso nao reduziu velocidade");ultimoDeslocamento=deslocamento;
        }
        check(!p.iniciarPegarTronco(logs[3]),"Aceitou quarto tronco");
        check(logs[0].getY()-logs[1].getY()==32 && logs[1].getY()-logs[2].getY()==32,"Altura da pilha");
        BufferedImage preview=new BufferedImage(480,320,BufferedImage.TYPE_INT_RGB);
        var g=preview.createGraphics();g.setColor(new java.awt.Color(90,120,140));g.fillRect(0,0,480,320);
        var cell=g.create();cell.translate(-p.getX()+80,-100);p.renderTroncos(cell);p.render(cell);cell.dispose();
        p.left=true;cena.tick();p.left=false;
        cell=g.create();cell.translate(-p.getX()+320,-100);p.renderTroncos(cell);p.render(cell);cell.dispose();g.dispose();
        ImageIO.write(preview,"png",new File("build-check/log-stack-preview.png"));
        for(int i=2;i>=0;i--) {
            p.iniciarColocarTronco();for(int t=0;t<20;t++)cena.tick();
            check(p.getQuantidadeTroncos()==i,"Nao soltou uma unidade");
            check(logs[i].getHitbox().getMaxY()==285,"Tronco nao pousou");
        }
        check(!p.segurando && p.objetoSegurando==null,"Estado preso");
        audios.Audio.fechar();System.out.println("PASS: pilha de 3, limite, peso, espelhamento e descarga individual.");
    }
}
