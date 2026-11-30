import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import construcao.Escada;
import construcao.Construtor;
import entidades.Player;
import graficos.Spritsheet;
import inventario.ConstructionGrid;
import inventario.Hotbar;
import items.ItemColetavel;
import items.TipoItem;
import main.Game;
import plataformas.Plataforma;
import world.SceneManager;
import world.SceneRecursos;

public class EscadaCheck {
    static int checks;
    static class Cenario extends SceneRecursos {
        Cenario(Player p, Hotbar h) { super(p,h); plataformas.add(new Plataforma(0,300,1000,40)); configurarLarguraCenario(1000); }
        public void render(Graphics g) { renderizarConstrucoes(g); player.render(g); }
        void madeira(int x,int y,TipoItem tipo) { coletorItens.adicionar(new ItemColetavel(x,y,tipo)); }
        void coletorPendente(ItemColetavel item) { coletorItens.adicionar(item); }
        int sobras(Rectangle r,TipoItem tipo) { return coletorItens.entregarMateriais(r,tipo,100); }
    }
    static void check(boolean result,String message) {
        checks++; if(!result) throw new AssertionError(message);
    }
    static double feet(Player p) { Rectangle b=p.getHitbox(); return p.y+b.y-p.getY()+b.height; }
    static Escada pronta(Cenario c,int x,int y) {
        Escada e=new Escada(x,y); c.adicionarEscada(e);
        for(int i=0;i<10;i++) c.madeira(x+2,y+20,TipoItem.MADEIRA_FINA);
        c.tick(); check(e.estaPronta(),"Concluir com dez madeiras"); return e;
    }
    static void j(Cenario c,Player p) { p.setAction(true); c.tick(); p.setAction(false); c.tick(); }
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Player p=new Player(200,236,16,32,Game.sprite.getSprite(0,0,16,32)); Game.player=p;
        Hotbar h=new Hotbar();
        Game.sceneManager=new SceneManager(p,h);
        Cenario c=new Cenario(p,h);
        Field scene=SceneManager.class.getDeclaredField("currentScene"); scene.setAccessible(true); scene.set(Game.sceneManager,c);
        audios.Audio.definirPausado(true);
        ConstructionGrid grid=new ConstructionGrid();
        var carregarGrade = ConstructionGrid.class.getDeclaredMethod("carregarConstrucaoManual");
        carregarGrade.setAccessible(true);
        carregarGrade.invoke(grid);
        check("Escada".equals(grid.getReceita(1)),"Receita na grade");
        check(grid.getMateriais(1)[0].getQuantidade()==10,"Custo dez");
        check(grid.getMateriais(1)[0].getTipo()==TipoItem.MADEIRA_FINA,"Material correto");
        Escada baixo=new Escada(200,236); c.adicionarEscada(baixo);
        check(baixo.getWidth()==32 && baixo.getHeight()==64,"Dimensões respeitam WORLD_SCALE");
        c.madeira(202,256,TipoItem.MADEIRA);
        for(int i=0;i<9;i++) c.madeira(202,256,TipoItem.MADEIRA_FINA);
        c.tick(); check(!baixo.estaPronta() && baixo.getQuantidadeFaltante(TipoItem.MADEIRA_FINA)==1,"Nove não concluem");
        c.madeira(202,256,TipoItem.MADEIRA_FINA); c.madeira(202,256,TipoItem.MADEIRA_FINA);
        c.tick(); check(baixo.estaPronta(),"Décima conclui");
        check(c.sobras(baixo.getHitbox(),TipoItem.MADEIRA_FINA)==1,"Excedente não consumido");
        check(c.sobras(baixo.getHitbox(),TipoItem.MADEIRA)==1,"Material errado não consumido");
        p.setX(260);
        check(Construtor.localLivre(c,p,new Rectangle(200,172,32,64),true),"Lance alinhado tem apoio");
        check(!Construtor.localLivre(c,p,new Rectangle(201,172,32,64),true),"Lance desalinhado não tem apoio");
        Escada cima=pronta(c,200,172);
        p.setX(200); p.setY(236); p.setUp(true);
        for(int i=0;i<20;i++) c.tick();
        check(p.estaNaEscada() && feet(p)<300 && feet(p)>236,"Subida controla gravidade");
        p.setUp(false); double parado=p.y;
        for(int i=0;i<15;i++) c.tick();
        check(p.y==parado && p.estaNaEscada(),"Soltar W mantém posição");
        BufferedImage image=new BufferedImage(1000,400,BufferedImage.TYPE_INT_ARGB);
        Graphics g=image.createGraphics(); c.render(g); g.dispose();
        p.setUp(true); for(int i=0;i<110;i++) c.tick(); p.setUp(false); c.tick();
        check(!p.estaNaEscada() && feet(p)==172,"Apoio no topo sem queda");
        p.setDown(true); for(int i=0;i<35;i++) c.tick();
        check(p.estaNaEscada() && feet(p)>172 && feet(p)<236,"Descida atravessa apoios");
        for(int i=0;i<90;i++) c.tick(); p.setDown(false); c.tick();
        check(!p.estaNaEscada() && feet(p)==300,"Descida termina no chão");
        p.setUp(true); c.tick(); p.setUp(false);
        double xNaEscada=p.getXPreciso(), yNaEscada=p.getYPreciso();
        p.setRight(true); c.tick(); p.setRight(false);
        check(p.estaNaEscada() && p.getXPreciso()>xNaEscada && p.getYPreciso()==yNaEscada,"D move na escada sem cair");
        p.setLeft(true); c.tick(); p.setLeft(false);
        check(p.estaNaEscada() && p.getXPreciso()==xNaEscada,"A move no sentido oposto");
        p.setRight(true);
        for(int i=0;i<40 && p.estaNaEscada();i++) c.tick();
        p.setRight(false);
        check(!p.estaNaEscada(),"Sai da escada pela borda");
        p.setX(200); p.setY(236); j(c,p);
        check(!p.estaCarregandoEscada(),"Não retira apoio de lance superior");
        p.setX(200); p.setY(108); p.vy=0; j(c,p);
        check(p.estaCarregandoEscada() && p.getEscadaNoOmbro()==cima,"J retira somente lance superior");
        check(!c.colideComEscada(cima.getHitbox()) && c.colideComEscada(baixo.getHitbox()),"Retirada preserva outro lance");
        p.setX(300); p.setY(236); p.vy=0;
        p.setRight(true); p.setCorridaPressionada(true); c.tick(); p.setRight(false); p.setCorridaPressionada(false);
        check(p.estaCarregandoEscada() && p.getX()>300,"Corre transportando");
        g=image.createGraphics(); c.render(g); g.dispose();
        j(c,p); check(!p.estaCarregandoEscada() && cima.estaPronta(),"J coloca sem cobrar novamente");
        check(c.colideComEscada(cima.getHitbox()),"Escada recolocada na cena");
        p.setY(100); p.vy=0; world.Gravity.apply(p);
        check(p.y>100,"Gravidade normal continua ativa fora da escada");
        Cenario entrega=new Cenario(p,h); scene.set(Game.sceneManager,entrega);
        Escada projeto=new Escada(200,236); entrega.adicionarEscada(projeto);
        p.setX(200); p.setY(236); p.vy=0;
        for(int i=0;i<10;i++) {
            ItemColetavel item=new ItemColetavel(200,200,TipoItem.MADEIRA_FINA);
            item.iniciarLancamento(200,200,202,280);
            entrega.coletorPendente(item);
        }
        check(entrega.deveBloquearDescarteConstrucao(p,TipoItem.MADEIRA_FINA,new Rectangle(202,280,16,16)),"Itens em voo reservam quantidade máxima");
        check(!entrega.deveBloquearDescarteConstrucao(p,TipoItem.MADEIRA_FINA,new Rectangle(400,280,16,16)),"Descarte para fora continua livre");
        check(Integer.valueOf(299).equals(entrega.encontrarAlturaEntregaEscada(TipoItem.MADEIRA_FINA,202,16,300)),"Destino do material no projeto");
        for(int i=0;i<30;i++) entrega.tick();
        check(projeto.estaPronta(),"Materiais em arco chegam e concluem");
        check(!entrega.deveBloquearDescarteConstrucao(p,TipoItem.MADEIRA_FINA,new Rectangle(202,280,16,16)),"Construção pronta permite descarte normal");
        p.setX(190); p.setY(236); p.vy=0; j(entrega,p);
        check(p.estaCarregandoEscada(),"Retira projeto concluído");
        Escada bloqueio=pronta(entrega,224,236);
        j(entrega,p);
        check(p.estaCarregandoEscada(),"Local ocupado conserva carga");
        Game.construtor=new Construtor(p);
        check(Game.construtor.iniciar(entrega,5),"Construtor aceita receita cinco");
        Game.construtor.tick();
        check(Game.construtor.estaPosicionando(),"Prévia é criada");
        g=image.createGraphics(); Game.construtor.render(g); g.dispose();
        Game.construtor.cancelar(); Game.construtor.tick();
        check(!Game.construtor.estaPosicionando(),"Cancelar não cria projeto");
        System.out.println("OK: " + checks + " verificações da escada; carregamento e render dos sprites sem exceções.");
    }
}
