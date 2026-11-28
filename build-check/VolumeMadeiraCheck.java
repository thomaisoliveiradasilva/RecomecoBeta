import construcao.Longarina;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.TipoItem;
import main.Game;
import objetos.*;
import save.*;
import veiculos.Carroca;
import world.*;

public class VolumeMadeiraCheck extends CargaOmbroCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player=jogador(); Game.sceneManager=new SceneManager(Game.player,new Hotbar());
        TipoItem[] tipos={TipoItem.TABUA,TipoItem.LINHA,TipoItem.COLUNA};
        int[] porColuna={12,7,4};
        for(int t=0;t<tipos.length;t++) {
            Longarina l=Longarina.criarProntaParaTeste(300,200); Carroca c=new Carroca(300,200);
            for(int i=0;i<7*porColuna[t];i++) check(l.guardarCarga(new PecaMadeira(0,0,tipos[t])),"Capacidade física longarina");
            for(int i=0;i<3*porColuna[t];i++) check(c.guardarCarga(new PecaMadeira(0,0,tipos[t])),"Capacidade física carroça");
            check(!l.guardarCarga(new PecaMadeira(0,0,tipos[t])) && !c.guardarCarga(new PecaMadeira(0,0,tipos[t])),"Excedeu altura máxima");
            DadosSave d=new DadosSave(); l.salvarEstado(d,"l");c.salvarEstado(d,"c");
            ContextoMundo ctx=new ContextoMundo(); Cena cena=new Cena(jogador(),new Hotbar());
            Longarina lr=new Longarina(0,0);Carroca cr=new Carroca(0,0);
            lr.carregarEstado(d,"l",cena,ctx);cr.carregarEstado(d,"c",cena,ctx);ctx.resolver();
            check(lr.getQuantidadeCargas()==7*porColuna[t] && cr.getQuantidadeCargas()==3*porColuna[t],"Save perdeu carga ampliada");
            Player p=jogador();check(cr.entregarCarga(p) instanceof PecaMadeira,"Não retirou carga ampliada");animar(p,25);
            check(p.transportaObjeto(p.getCargaOmbroNoTopo()),"Retirada perdeu peça");
        }
        Carroca c=new Carroca(300,200);
        for(int i=0;i<33;i++) c.guardarCarga(new PecaMadeira(0,0,TipoItem.TABUA));
        check(!c.cabeCarga(new PecaMadeira(0,0,TipoItem.COLUNA)),"Coluna maior que espaço restante");
        check(c.cabeCarga(new PecaMadeira(0,0,TipoItem.TABUA)),"Recusou tábua que cabe");
        java.util.List<Objeto> cargas=new java.util.ArrayList<>();
        for(int i=0;i<21;i++) cargas.add(new PecaMadeira(0,0,tipos[i%3]));
        java.awt.Point[] pos=PilhaMadeira.organizar(cargas,7,12,0,160,200);
        for(int i=0;i<pos.length;i++) {
            check(pos[i].x>=0 && pos[i].x+cargas.get(i).getWidth()<=160,"Carga escapou da largura");
            int fundo=pos[i].y+cargas.get(i).getHeight();
            boolean apoiada=fundo==200;
            for(int j=0;j<i;j++) if(pos[j].x==pos[i].x && pos[j].y==fundo) apoiada=true;
            check(apoiada,"Peça flutuando");
        }
        Player p=jogador();Cena cena=new Cena(p,new Hotbar());
        Longarina l=Longarina.criarProntaParaTeste(300,200);
        for(int i=0;i<28;i++) l.guardarCarga(new PecaMadeira(0,0,TipoItem.TABUA));
        pegar(p,new PecaMadeira(0,0,TipoItem.TABUA));
        java.lang.reflect.Method m=Scene.class.getDeclaredMethod("transferirTronco",Player.class,Objeto.class);m.setAccessible(true);
        m.invoke(cena,p,l);check(l.getQuantidadeCargas()==29,"Interação manteve limite antigo");
        java.awt.image.BufferedImage imagem=new java.awt.image.BufferedImage(840,340,java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g=imagem.createGraphics();g.setColor(new java.awt.Color(58,69,76));g.fillRect(0,0,840,340);
        for(int t=0;t<3;t++) {
            Carroca visual=new Carroca(35+t*270,170);
            for(int i=0;i<3*porColuna[t];i++) visual.guardarCarga(new PecaMadeira(0,0,tipos[t]));
            visual.render(g);
            g.setColor(java.awt.Color.WHITE);g.drawString(tipos[t]+" x "+3*porColuna[t],35+t*270,25);
        }
        Longarina visual=Longarina.criarProntaParaTeste(340,300);
        for(int i=0;i<40;i++) visual.guardarCarga(new PecaMadeira(0,0,tipos[i%3]));
        visual.render(g);g.dispose();javax.imageio.ImageIO.write(imagem,"png",new java.io.File("build-check/volume-madeira.png"));
        audios.Audio.fechar();System.out.println("PASS: "+verificacoes+" verificações de espaço, alinhamento, save e transferência");
    }
}
