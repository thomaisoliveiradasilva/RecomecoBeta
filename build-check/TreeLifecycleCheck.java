import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import objetos.*;
import objetos.arvores.ArvoreQuadrada;
import world.*;
import main.Game;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

class TreeLifecycleCheck {
    static void check(boolean ok, String s) { if(!ok) throw new AssertionError(s); }
    static void golpe(Player p, PraiaCoqueiral c) {
        p.iniciarUsoFerramenta(); for(int i=0;i<20;i++) c.tick();
    }
    static BufferedImage desenhar(ArvoreQuadrada a) {
        BufferedImage img=new BufferedImage(400,300,BufferedImage.TYPE_INT_ARGB);
        var g=img.createGraphics();a.render(g);g.dispose();return img;
    }
    static void verificarTremor() {
        ArvoreQuadrada a=new ArvoreQuadrada(0,0,160,112,null);
        ItemStack machado=new ItemStack(TipoItem.MACHADO,1);
        for(int fase=0;fase<2;fase++) {
            BufferedImage antes=desenhar(a);
            a.receberGolpe(machado);
            BufferedImage depois=desenhar(a);
            int diferencas=0;
            for(int y=0;y<224;y++)for(int x=0;x<320;x++) {
                boolean tronco=fase==0 ? (x>=98 && x<124 && y>=112) : y>=193;
                if(tronco) check(antes.getRGB(x,y)==depois.getRGB(x,y),"Tronco vibrou");
                else if(antes.getRGB(x,y)!=depois.getRGB(x,y)) diferencas++;
            }
            check(diferencas>0,"Copa nao vibrou");
            if(fase==0) {
                for(int i=0;i<4;i++)a.receberGolpe(machado);
                for(int i=0;i<110;i++)a.tick();
            }
        }
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        verificarTremor();
        Player p=new Player(140,221,16,32,null);
        Hotbar h=new Hotbar(); p.setHotbar(h); h.setItem(0,new ItemStack(TipoItem.MACHADO,1));
        PraiaCoqueiral c=new PraiaCoqueiral(p,h);
        check(c.objetos.stream().filter(o -> o instanceof ArvoreQuadrada).count()==10,"Arvores");
        check(c.objetos.stream().filter(o -> o instanceof Pedra).count()==20,"Pedras");
        ArvoreQuadrada a=(ArvoreQuadrada)c.objetos.get(0);
        check(!a.receberGolpe(new ItemStack(TipoItem.PICARRETA,1)),"Picareta cortou arvore");
        BufferedImage preview=new BufferedImage(960,320,BufferedImage.TYPE_INT_RGB);
        var g=preview.createGraphics(); g.setColor(new java.awt.Color(80,110,135));g.fillRect(0,0,960,320);
        a.render(g);
        for(int i=0;i<5;i++) golpe(p,c);
        check(a.getEstado()==ArvoreQuadrada.Estado.CAINDO,"Nao caiu");
        check(!a.podeCarregar(),"Carregavel durante queda");
        for(int i=0;i<110;i++) c.tick();
        check(a.getEstado()==ArvoreQuadrada.Estado.NO_CHAO,"Nao terminou queda");
        var cell=g.create();cell.translate(320,0);a.render(cell);cell.dispose();
        var field=Scene.class.getDeclaredField("coletorItens"); field.setAccessible(true);
        var coletor=(ColetorItens)field.get(c);
        var lista=ColetorItens.class.getDeclaredField("itens");lista.setAccessible(true);
        List<ItemColetavel> itens=(List<ItemColetavel>)lista.get(coletor);
        check(itens.isEmpty(),"Drop antes de separar copa");
        p.setX(176);
        for(int i=0;i<4;i++) {
            golpe(p,c);
            check(a.getEstado()==ArvoreQuadrada.Estado.NO_CHAO,"Separacao antes do quinto golpe");
            check(itens.isEmpty(),"Drop antes do quinto golpe");
        }
        golpe(p,c);
        check(a.getEstado()==ArvoreQuadrada.Estado.SEPARANDO,"Quinto golpe nao iniciou separacao");
        check(!a.podeCarregar() && itens.isEmpty(),"Recursos liberados durante animacao");
        check(!a.receberGolpe(new ItemStack(TipoItem.MACHADO,1)),"Golpe interrompeu separacao");
        for(int i=0;i<20;i++)c.tick();
        check(a.podeCarregar(),"Tronco nao liberado");
        check(itens.size()==5 && itens.stream().allMatch(i -> i.getTipo()==TipoItem.MADEIRA_FINA),"Drop madeira fina");
        cell=g.create();cell.translate(640,0);a.render(cell);cell.dispose();g.dispose();
        ImageIO.write(preview,"png",new File("build-check/tree-lifecycle.png"));
        check(a.podeReceberGolpe(new ItemStack(TipoItem.MACHADO,1)),"Tronco nao aceita machado");
        p.setX(a.getX()-25);p.action=true;c.tick();p.action=false;
        for(int i=0;i<45;i++)c.tick();
        check(p.segurando && p.objetoSegurando==a,"Nao carregou tronco");
        p.action=true;c.tick();p.action=false;
        for(int i=0;i<45;i++)c.tick();
        check(!p.segurando && p.objetoSegurando==null,"Nao soltou tronco");
        check(a.getHitbox().y+a.getHitbox().height==285,"Tronco fora do chao");
        check(itens.size()==5,"Drop repetido");
        // O TRONCO ACEITA DEZ GOLPES NO CHAO E SOLTA EXATAMENTE QUATRO MADEIRAS.
        check(!a.receberGolpe(new ItemStack(TipoItem.PICARRETA,1)),"Picareta cortou tronco");
        p.setX(a.getX()-36);
        for(int i=0;i<9;i++) {
            golpe(p,c);
            check(c.objetos.contains(a),"Tronco removido antes de dez golpes");
        }
        golpe(p,c);
        check(!c.objetos.contains(a),"Tronco nao removido no decimo golpe");
        for(int i=0;i<30;i++)c.tick();
        check(itens.stream().filter(i -> i.getTipo()==TipoItem.MADEIRA).count()==4,"Drop do tronco");
        // VERIFICA O TOCO INDEPENDENTE, CINCO GOLPES E UMA UNICA MADEIRA.
        var toco=c.objetos.stream().filter(o -> o instanceof objetos.arvores.Toco).findFirst().orElseThrow();
        check(c.objetos.stream().filter(o -> o instanceof objetos.arvores.Toco).count()==1,"Toco duplicado");
        check(!toco.receberGolpe(new ItemStack(TipoItem.PICARRETA,1)),"Picareta cortou toco");
        p.setX(toco.getX()-36);
        for(int i=0;i<4;i++) {
            golpe(p,c);
            check(c.objetos.contains(toco),"Toco removido antes de cinco golpes");
        }
        golpe(p,c);
        check(!c.objetos.contains(toco),"Toco nao removido");
        for(int i=0;i<30;i++)c.tick();
        check(itens.stream().filter(i -> i.getTipo()==TipoItem.MADEIRA).count()==5,"Drop do toco incorreto");
        p.setX(294);h.setItem(0,new ItemStack(TipoItem.MARRETA,1));
        for(int i=0;i<3;i++)golpe(p,c);
        for(int i=0;i<30;i++)c.tick();
        check(itens.stream().filter(i -> i.getTipo()==TipoItem.PEDRA).count()==5,"Pedra sem drop no coqueiral");
        audios.Audio.fechar();
        System.out.println("PASS: queda, cinco golpes no chao, separacao automatica, drop so ao final e tronco carregavel.");
    }
}
