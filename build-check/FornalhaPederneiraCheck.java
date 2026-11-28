import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.HashSet;
import javax.imageio.ImageIO;
import construcao.Fornalha;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import save.DadosSave;

public class FornalhaPederneiraCheck {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    static Field field(String nome) throws Exception {
        Field f=Fornalha.class.getDeclaredField(nome); f.setAccessible(true); return f;
    }
    static Fornalha pronta(int ferro,int cobre,int lenha,int carvao) throws Exception {
        Fornalha f=new Fornalha(100,100);
        field("pedrasRecebidas").setInt(f,50); field("golpesRecebidos").setInt(f,5);
        ColetorItens coletor=new ColetorItens();
        TipoItem[] tipos={TipoItem.LENHA,TipoItem.CARVAO,TipoItem.MINERIO_FERRO,TipoItem.MINERIO_COBRE};
        int[] quantidades={lenha,carvao,ferro,cobre};
        for(int i=0;i<4;i++) if(quantidades[i]>0)
            coletor.adicionar(new ItemColetavel(100,100,new ItemStack(tipos[i],quantidades[i])));
        f.receberMateriais(coletor);
        return f;
    }
    static void ticks(Fornalha f,int total) { for(int i=0;i<total;i++) f.tick(); }
    static boolean iniciar(Fornalha f) { return f.prepararIgnicao() && f.acender(); }
    static int ciclo() throws Exception { return field("TICKS_POR_PRODUCAO").getInt(null); }
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        int ciclo=ciclo();
        Fornalha f=pronta(2,3,0,1);
        check(!f.estaAcesa(),"Abastecimento acendeu sozinho");
        check(iniciar(f),"Nao acendeu com recursos");
        Rectangle hitbox=f.getHitbox();
        var frames=new HashSet<Integer>();
        BufferedImage animacao=new BufferedImage(7*224,160,BufferedImage.TYPE_INT_RGB);
        Graphics2D desenho=animacao.createGraphics();
        desenho.setColor(new Color(65,75,85));desenho.fillRect(0,0,animacao.getWidth(),160);
        for(int i=0;i<ciclo;i++) {
            int frame=f.getFrameAnimacao();
            if(frames.add(frame)) {
                Graphics2D g=(Graphics2D)desenho.create();
                g.translate(frame*224-36,-68);f.render(g);g.dispose();
            }
            check(f.getSaida(0)+f.getSaida(1)==0,"Barra antes do fim do ciclo");
            check(f.getHitbox().equals(hitbox),"Animacao alterou colisao");
            f.tick();
        }
        desenho.dispose();ImageIO.write(animacao,"png",new File("build-check/fornalha-animacao.png"));
        check(frames.size()==7,"Nem todos os frames exibidos");
        check(f.getSaida(0)+f.getSaida(1)==1,"Ciclo nao gerou exatamente uma barra");
        ticks(f,ciclo*4);
        check(f.getSaida(0)==2 && f.getSaida(1)==3,"Lote misto incorreto");
        check(f.getEntrada(1)==0 && f.getUsosCombustivelRestantes()==0,"Carvao nao rendeu cinco");
        check(!f.estaAcesa(),"Nao apagou no fim do lote");
        Fornalha lenha=pronta(2,0,1,0);iniciar(lenha);ticks(lenha,ciclo*3);
        check(lenha.getSaida(0)==1 && lenha.getEntrada(2)==1 && !lenha.estaAcesa(),"Lenha nao rendeu uma");
        check(!pronta(1,0,0,0).acender(),"Acendeu sem combustivel");
        check(!pronta(0,0,1,1).acender(),"Acendeu sem minerio");
        check(!new Fornalha(0,0).acender(),"Projeto acendeu");
        Fornalha pausa=pronta(1,0,1,0);iniciar(pausa);ticks(pausa,ciclo/2);pausa.apagar();
        ticks(pausa,ciclo*2);check(pausa.getSaida(0)==0 && pausa.getEntrada(0)==1,"Apagar consumiu recursos");
        iniciar(pausa);ticks(pausa,ciclo);check(pausa.getSaida(0)==1,"Reacender nao concluiu");
        Fornalha salvo=pronta(2,1,0,1);iniciar(salvo);ticks(salvo,ciclo+10);
        DadosSave dados=new DadosSave();salvo.salvarEstado(dados,"f");
        Fornalha carregado=new Fornalha(0,0);carregado.carregarEstado(dados,"f",null,null);
        check(carregado.estaAcesa() && carregado.getFrameAnimacao()==salvo.getFrameAnimacao(),"Save perdeu animacao");
        ticks(salvo,ciclo*3);ticks(carregado,ciclo*3);
        check(carregado.getSaida(0)==salvo.getSaida(0) && carregado.getSaida(1)==salvo.getSaida(1),"Save duplicou/perdeu barras");
        var legado=dados.copiarPropriedades();legado.remove("f.versaoAnimacao");
        legado.remove("f.acesa");legado.remove("f.produtoEmProducao");legado.setProperty("f.tempo","59");
        Fornalha antiga=new Fornalha(0,0);antiga.carregarEstado(new DadosSave(legado),"f",null,null);
        check(!antiga.estaAcesa() && antiga.getSaida(0)==1,"Save antigo invalido");
        Fornalha cheia=pronta(1,0,1,0);((int[])field("saidas").get(cheia))[0]=999;
        check(!cheia.acender() && cheia.getEntrada(0)==1,"Saida cheia consumiu recurso");
        Hotbar h=new Hotbar();int recebidos=f.recolherProduto(0,h);
        check(recebidos==2 && f.getSaida(0)==0 && f.recolherProduto(0,h)==0,"Coleta duplicada");
        // Reabastecer uma máquina apagada não a religa.
        ColetorItens c=new ColetorItens();c.adicionar(new ItemColetavel(100,100,TipoItem.MINERIO_FERRO));
        f.receberMateriais(c);ticks(f,ciclo);check(!f.estaAcesa(),"Religou ao reabastecer");
        InventoryMenu dono=new InventoryMenu();MenuFornalha menu=new MenuFornalha(dono);
        Fornalha visual=pronta(12,8,10,3);iniciar(visual);
        ((int[])field("saidas").get(visual))[0]=4;((int[])field("saidas").get(visual))[1]=2;
        menu.abrir(null,visual);
        BufferedImage tela=new BufferedImage(Game.CANVASWIDTH,Game.CANVASHEIGHT,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=tela.createGraphics();g.setColor(new Color(65,75,85));g.fillRect(0,0,tela.getWidth(),tela.getHeight());
        menu.render(g);g.dispose();
        ImageIO.write(tela,"png",new File("build-check/fornalha-menu.png"));
        System.out.println("PASS: sete frames, uma barra por ciclo, combustiveis, lote misto, desligamento, coleta e saves novos/antigos.");
    }
}
