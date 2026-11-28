import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import java.util.*;
import javax.imageio.ImageIO;
import entidades.Player;
import inventario.*;
import items.*;
import objetos.*;
import objetos.arvores.ArvoreQuadrada;
import construcao.*;
import graficos.Spritsheet;
import main.Game;
import save.*;
import world.*;

public class CargaOmbroCheck {
    static int verificacoes;
    static void check(boolean ok, String texto) {
        verificacoes++;
        if (!ok) throw new AssertionError(texto);
    }
    static Field campo(Class<?> tipo, String nome) throws Exception {
        Field campo = tipo.getDeclaredField(nome); campo.setAccessible(true); return campo;
    }
    static final class Cena extends SceneRecursos {
        Cena(Player p, Hotbar h) { super(p, h); configurarLarguraCenario(2000); }
        @Override public void render(Graphics g) { renderizarObjetos(g); }
        void entregar(ItemColetavel item) { receberProdutoSerra(item); }
        ColetorItens coletor() { return coletorItens; }
    }
    static Player jogador() { return new Player(300, 200, 16, 32, null); }
    static void animar(Player p, int ticks) throws Exception {
        Method metodo=Player.class.getDeclaredMethod("atualizarTransporteTroncos");
        metodo.setAccessible(true);
        for(int i=0;i<ticks;i++) metodo.invoke(p);
    }
    static void pegar(Player p, Objeto objeto) throws Exception {
        check(p.iniciarPegarCargaOmbro(objeto), "Recusou carga válida");
        check(!p.iniciarPegarCargaOmbro(new PecaMadeira(0,0,TipoItem.TABUA)), "Permitiu duas pegadas simultâneas");
        animar(p,25);
        check(p.transportaObjeto(objeto), "Animação perdeu a carga");
    }
    static void renderPilha(Graphics2D g, Player p, int x, int y, String titulo) {
        Graphics2D d=(Graphics2D)g.create();
        d.setColor(Color.WHITE);d.drawString(titulo,x-35,20);
        d.translate(x-p.getX(),y-p.getY());
        p.renderTroncosNaPosicaoAtual(d);p.render(d);d.dispose();
    }
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player=jogador();
        Game.sceneManager=new SceneManager(Game.player,new Hotbar());
        BufferedImage preview=new BufferedImage(720,300,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=preview.createGraphics();g.setColor(new Color(65,75,85));g.fillRect(0,0,720,300);
        TipoItem[] tipos={TipoItem.TABUA,TipoItem.LINHA,TipoItem.COLUNA};
        int[] limites={9,5,3};
        for(int t=0;t<tipos.length;t++) {
            Player p=jogador();ArrayList<PecaMadeira> pecas=new ArrayList<>();
            for(int i=0;i<limites[t];i++) {
                PecaMadeira peca=new PecaMadeira(0,0,tipos[t]);pecas.add(peca);pegar(p,peca);
                if(i>0) check(peca.getY()+peca.getHeight()==pecas.get(i-1).getY(),"Pilha tem folga ou sobreposição");
            }
            check(p.getQuantidadeTroncos()==0,"Peça foi contada como tronco bruto");
            check(!p.iniciarPegarCargaOmbro(new PecaMadeira(0,0,tipos[t])),"Aceitou além do limite");
            check(p.retirarTroncosParaSerra(1).isEmpty(),"Serra consumiu produto serrado");
            check(p.guardarTroncoNaLongarina(new Longarina(0,0))==null,"Longarina aceitou peça serrada");
            check(p.guardarTroncoNaCarroca(new veiculos.Carroca(0,0))==null,"Carroça aceitou peça serrada");
            renderPilha(g,p,110+t*230,170,tipos[t].name()+" x "+limites[t]);
            p.left=true;animar(p,1);p.left=false;
            for(PecaMadeira peca:pecas) check(peca.getWidth()==96,"Espelhamento alterou o comprimento");
            p.iniciarColocarTronco();animar(p,13);
            check(!p.transportaObjeto(pecas.get(pecas.size()-1)),"Não soltou o topo");
            pegar(p,new PecaMadeira(0,0,tipos[t]));
        }
        g.dispose();ImageIO.write(preview,"png",new File("build-check/carga-ombro.png"));
        Player misto=jogador();ArvoreQuadrada bruto=ArvoreQuadrada.criarTroncoCarregavel(0,0);
        pegar(misto,bruto);for(int i=0;i<6;i++) pegar(misto,new PecaMadeira(0,0,TipoItem.TABUA));
        check(misto.getAlturaCargaOmbro()==92,"Altura mista incorreta");
        check(!misto.cabeCargaOmbro(new PecaMadeira(0,0,TipoItem.TABUA)),"Carga mista excedeu 48 px");
        check(misto.getQuantidadeTroncos()==1,"Contagem de brutos em carga mista");
        check(misto.retirarTroncosParaSerra(1).equals(java.util.List.of(bruto)),"Consumo misto retirou peça errada");
        check(misto.getAlturaCargaOmbro()==60,"Serra removeu peças serradas");
        Player antigos=jogador();
        for(int i=0;i<3;i++) pegar(antigos,ArvoreQuadrada.criarTroncoCarregavel(0,0));
        check(!antigos.cabeCargaOmbro(ArvoreQuadrada.criarTroncoCarregavel(0,0)),"Aceitou quarto tronco bruto");

        Cena cena=new Cena(jogador(),new Hotbar());
        cena.entregar(new ItemColetavel(100,100,new ItemStack(TipoItem.TABUA,4)));
        check(cena.objetos.size()==4,"Não criou uma peça por unidade");
        check(!cena.coletor().temItemColetavel(cena.player),"Produto também ficou no coletor");
        Method coleta=SceneRecursos.class.getDeclaredMethod("tentarPegarTroncoDoChao");coleta.setAccessible(true);
        PecaMadeira perto=(PecaMadeira)cena.objetos.get(0);
        perto.setX(cena.player.getX());perto.setY(cena.player.getY());
        check((boolean)coleta.invoke(cena),"Interação do chão não reconheceu a peça");
        animar(cena.player,25);check(cena.player.transportaObjeto(perto),"Pegada do cenário falhou");
        cena.player.iniciarColocarTronco();animar(cena.player,13);

        cena.coletor().adicionar(new ItemColetavel(0,0,new ItemStack(TipoItem.LINHA,3)));
        cena.coletor().converterPecasMadeira(cena::entregar);
        check(cena.objetos.size()==7,"Migração de pilha antiga perdeu unidades");
        cena.coletor().converterPecasMadeira(cena::entregar);
        check(cena.objetos.size()==7,"Migração duplicou peças");
        DadosSave dados=new DadosSave();cena.salvarEstadoMundo(dados,"cena");
        Cena restaurada=new Cena(jogador(),new Hotbar());ContextoMundo contexto=new ContextoMundo();
        Runnable restaurar=restaurada.prepararEstadoMundo(dados,"cena",contexto);contexto.resolver();restaurar.run();
        check(restaurada.objetos.size()==7,"Save perdeu peças físicas");
        check(restaurada.objetos.stream().filter(o->o instanceof PecaMadeira p&&p.getTipo()==TipoItem.LINHA).count()==3,"Save mudou tipos");

        SerraCircular serra=new SerraCircular(100,100);
        campo(SerraCircular.class,"estado").set(serra,SerraCircular.Estado.PRONTA);
        cena.adicionarSerraCircular(serra);serra.enfileirarProduto(TipoItem.COLUNA,2);
        for(int i=0;i<300;i++) cena.atualizarMaquinas(false);
        check(cena.objetos.stream().filter(o->o instanceof PecaMadeira p&&p.getTipo()==TipoItem.COLUNA).count()==2,"Produção fora da cena falhou");
        audios.Audio.fechar();
        System.out.println("PASS: "+verificacoes+" verificações de carga, pilha, animação, depósitos, serra, migração e save.");
    }
}
