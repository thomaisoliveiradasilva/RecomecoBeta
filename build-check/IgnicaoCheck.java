import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.*;
import javax.imageio.ImageIO;
import construcao.Fornalha;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.TipoItem;
import main.Game;
import save.DadosSave;
import world.Scene;
import world.SceneRecursos;

public class IgnicaoCheck {
    static class Cena extends SceneRecursos {
        Cena(Player p) { super(p,new Hotbar()); }
        public void render(Graphics g) { renderizarConstrucoes(g); }
        void atualizar() { tickConstrucoes(); }
        void usar(Player p) { processarImpactoConstrucao(new ItemStack(TipoItem.PEDERNEIRA,1),p); }
    }
    static void check(boolean ok,String msg) { if(!ok)throw new AssertionError(msg); }
    static void campo(Object alvo,String nome,Object valor) throws Exception {
        Field f=alvo.getClass().getDeclaredField(nome);f.setAccessible(true);f.set(alvo,valor);
    }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Player p=new Player(100,100,16,32,null); Game.player=p;
        campo(p,"linhaFerramentas",5);campo(p,"direcaoAtaque",p.direita);
        check(p.getAreaImpactoFerramenta().isEmpty(),"Pederneira causou dano de outra ferramenta");
        Fornalha f=FornalhaPederneiraCheck.pronta(2,0,2,0);f.setX(160);f.setY(45);
        Cena cena=new Cena(p);
        Field lista=Scene.class.getDeclaredField("fornalhas");lista.setAccessible(true);
        ((java.util.List<Fornalha>)lista.get(cena)).add(f);
        cena.usar(p);for(int i=0;i<25;i++)cena.atualizar();
        check(!f.estaAcesa(),"Acendeu sem confirmar");
        check(f.prepararIgnicao(),"Nao preparou");
        check(!f.estaAcesa() && f.aguardaIgnicao(),"Confirmar iniciou producao");
        DadosSave aguardando=new DadosSave();f.salvarEstado(aguardando,"f");
        Fornalha recarregada=new Fornalha(0,0);recarregada.carregarEstado(aguardando,"f",null,null);
        check(recarregada.aguardaIgnicao()&&!recarregada.estaAcesa(),"Save perdeu confirmacao");
        campo(p,"direcaoAtaque",p.esquerda);cena.usar(p);
        for(int i=0;i<25;i++)cena.atualizar();
        check(!f.estaAcesa(),"Fagulha no sentido errado acendeu");
        campo(p,"direcaoAtaque",p.direita);cena.usar(p);
        for(int i=0;i<15;i++)cena.atualizar();
        check(f.estaAcesa(),"Colisao da fagulha nao acendeu");
        for(int i=0;i<130;i++)cena.atualizar();
        check(f.getSaida(0)==1,"Contagem do primeiro ciclo errada");
        BufferedImage imagem=new BufferedImage(600,360,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();g.setColor(new Color(65,75,85));g.fillRect(0,0,600,360);
        g.translate(-100,170);g.scale(2,2);cena.render(g);
        campo(p,"usandoFerramenta",true);campo(p,"ataqueIndex",2);p.renderUsoFerramenta(g);g.dispose();
        ImageIO.write(imagem,"png",new File("build-check/fornalha-fogo-producao.png"));
        for(int i=0;i<150;i++)cena.atualizar();
        check(!f.estaAcesa()&&f.getSaida(0)==2,"Nao encerrou ultimo item");
        p.consumirImpactoFerramenta();campo(p,"ataqueIndex",0);campo(p,"tempoSerroteMs",0.0);
        int impactos=0;
        for(int i=0;i<24;i++){p.atualizarUsoFerramenta();if(p.consumirImpactoFerramenta()!=null)impactos++;}
        // Define a ferramenta do golpe para verificar o evento real no próximo ciclo.
        campo(p,"ferramentaDoGolpe",new ItemStack(TipoItem.PEDERNEIRA,1));
        campo(p,"ataqueIndex",0);campo(p,"tempoSerroteMs",0.0);campo(p,"usandoFerramenta",true);
        for(int i=0;i<24;i++){p.atualizarUsoFerramenta();if(p.consumirImpactoFerramenta()!=null)impactos++;}
        check(impactos==1,"Impacto duplicado ou ausente");
        Inventory inventario=new Inventory();DadosSave antigo=new DadosSave();inventario.salvarDados(antigo);
        var propriedades=antigo.copiarPropriedades();propriedades.remove("inventario.pederneiraDisponivel");
        propriedades.setProperty("inventario.lateral.5.tipo","VAZIO");
        // Novo inventário: ferramenta presente e salvamento estável sem duplicação.
        Inventory outro=new Inventory();outro.carregarDados(new DadosSave(propriedades));
        DadosSave novo=new DadosSave();outro.salvarDados(novo);outro.carregarDados(novo);
        check(novo.item("inventario.lateral.5").getTipo()==TipoItem.PEDERNEIRA,"Save antigo nao recebeu ferramenta");
        int quantidade=0;
        DadosSave repetido=new DadosSave();outro.salvarDados(repetido);
        for(int i=0;i<10;i++) {
            ItemStack item=repetido.item("inventario.lateral."+i);
            if(item!=null&&item.getTipo()==TipoItem.PEDERNEIRA)quantidade+=item.getQuantidade();
        }
        check(quantidade==1,"Migracao duplicou ferramenta");
        check(new ferramentas.Pederneira().getNome().equals("Pederneira"),"Classe de ferramenta invalida");
        check(TipoItem.PEDERNEIRA.podeEquiparNaLateral(),"Ferramenta nao equipavel");
        System.out.println("PASS: confirmacao, save aguardando, fagulha com direcao/colisao, impacto unico, producao e inventario.");
    }
}
