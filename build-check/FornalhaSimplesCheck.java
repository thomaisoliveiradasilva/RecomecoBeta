import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import construcao.Fornalha;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import save.DadosSave;

public class FornalhaSimplesCheck extends FornalhaPederneiraCheck {
    static void pedido(Fornalha f, TipoItem... itens) {
        check(java.util.Arrays.equals(f.getItensNecessarios(), itens), "Pedido incorreto");
    }
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Fornalha vazia = pronta(0,0,0,0);
        Fornalha combustivel = pronta(0,0,1,0);
        Fornalha f = pronta(3,0,3,0);
        pedido(vazia, TipoItem.CARVAO, TipoItem.LENHA);
        pedido(combustivel, TipoItem.MINERIO_FERRO, TipoItem.MINERIO_COBRE);
        pedido(f, TipoItem.PEDERNEIRA);
        ticks(f, 600);
        check(f.getSaida(0)==0 && !f.estaAcesa(), "Produziu sem fagulha");
        check(f.acender(), "Exigiu confirmacao pelo menu");
        pedido(f);
        int cicloAnimacao = 7 * 8;
        for (int i=0;i<cicloAnimacao*5-1;i++) {
            check(f.getFrameAnimacao()==(i/8)%7, "Animacao nao repetiu");
            f.tick();
            check(f.getSaida(0)==0, "Produziu antes dos cinco ciclos");
        }
        f.tick();
        check(f.getSaida(0)==1, "Cinco ciclos nao produziram um lingote");
        ticks(f, 39);
        DadosSave dados = new DadosSave(); f.salvarEstado(dados,"f");
        Fornalha carregada = new Fornalha(0,0); carregada.carregarEstado(dados,"f",null,null);
        ticks(f, cicloAnimacao*5-39); ticks(carregada,cicloAnimacao*5-39);
        check(f.getSaida(0)==2 && carregada.getSaida(0)==2,"Save alterou progresso");
        Hotbar hotbar = new Hotbar();
        check(f.recolherEntrada(2,hotbar)==1 && !f.estaAcesa(),"Retirada de minerio nao parou");
        pedido(f,TipoItem.MINERIO_FERRO,TipoItem.MINERIO_COBRE);
        check(f.recolherEntrada(2,hotbar)==0,"Duplicou entrada");
        BackpackGrid mochila = new BackpackGrid();
        Hotbar cheia = new Hotbar(new LGrid(),mochila);
        for(int i=1;i<Hotbar.TOTAL_SLOTS;i++) cheia.setItem(i,new ItemStack(TipoItem.PEDRA,999));
        check(f.recolherProduto(0,cheia)==2,"Nao enviou para mochila");
        check(mochila.getItem(0).getTipo()==TipoItem.BARRA_FERRO
            && mochila.getItem(0).getQuantidade()==2,"Mochila recebeu errado");
        for(int i=0;i<BackpackGrid.COLUNAS*BackpackGrid.LINHAS;i++)
            mochila.setItem(i,new ItemStack(TipoItem.PEDRA,999));
        Fornalha lotada=pronta(1,0,1,0);
        check(lotada.recolherEntrada(2,cheia)==0 && lotada.getEntrada(2)==1,"Perdeu material sem espaco");

        InventoryMenu dono = new InventoryMenu();
        Fornalha visual = pronta(12,8,10,3);
        ((int[])field("saidas").get(visual))[0]=4;
        ((int[])field("saidas").get(visual))[1]=2;
        MenuFornalha menu = new MenuFornalha(dono); menu.abrir(null,visual);
        BufferedImage imagem=new BufferedImage(640,360,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();
        g.setColor(new Color(65,75,85));g.fillRect(0,0,640,360);
        dono.getHotbar().render(g);menu.render(g);
        Fornalha[] etapas={vazia,combustivel,pronta(1,0,1,0)};
        for(int i=0;i<etapas.length;i++) {
            etapas[i].setX(100+i*175);etapas[i].setY(305);
            etapas[i].render(g);etapas[i].renderIndicador(g);
        }
        g.dispose(); ImageIO.write(imagem,"png",new File("build-check/fornalha-simples.png"));
        System.out.println("PASS: cinco ciclos, ignicao direta, pedidos, save, retirada, mochila cheia e visual.");
        audios.Audio.fechar();
    }
}
