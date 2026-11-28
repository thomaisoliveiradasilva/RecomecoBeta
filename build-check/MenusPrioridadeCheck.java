import java.awt.*;
import java.awt.event.KeyEvent;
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
import main.Game;
import world.*;

public class MenusPrioridadeCheck extends CargaOmbroCheck {
    static Object valor(Object alvo, String nome) throws Exception { return campo(alvo.getClass(),nome).get(alvo); }
    static int inteiro(Object alvo,String nome) throws Exception { return campo(alvo.getClass(),nome).getInt(alvo); }
    static Rectangle slot(Object menu,String metodo,int indice) throws Exception {
        Method m=menu.getClass().getDeclaredMethod(metodo,int.class);m.setAccessible(true);
        return (Rectangle)m.invoke(menu,indice);
    }
    static void cenaAtual(Scene cena) throws Exception { campo(SceneManager.class,"currentScene").set(Game.sceneManager,cena); }
    static void imagem(String nome, java.util.function.Consumer<Graphics> desenho) throws Exception {
        BufferedImage imagem=new BufferedImage(640,360,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=imagem.createGraphics();g.setColor(new Color(65,75,85));g.fillRect(0,0,640,360);
        Game.inventoryMenu.getHotbar().render(g);desenho.accept(g);g.dispose();
        ImageIO.write(imagem,"png",new File("build-check/"+nome+".png"));
    }
    public static void main(String[] args) throws Exception {
        Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player=jogador();Game.inventoryMenu=new InventoryMenu();Game.inventoryMenuAtivo=Game.inventoryMenu;
        Game.sceneManager=new SceneManager(Game.player,Game.inventoryMenu.getHotbar());
        Game.menuInicial.fechar();
        try {
            Cena cena=new Cena(Game.player,Game.inventoryMenu.getHotbar());cenaAtual(cena);
            SerraCircular serra=new SerraCircular(300,200);
            campo(SerraCircular.class,"estado").set(serra,SerraCircular.Estado.PRONTA);
            cena.adicionarSerraCircular(serra);
            ArvoreQuadrada bruto=ArvoreQuadrada.criarTroncoCarregavel(300,260);pegar(Game.player,bruto);
            cena.objetos.add(bruto);
            MenuSerraCircular menu=new MenuSerraCircular(Game.inventoryMenu.getInventory());menu.abrir(cena,serra,null);
            check(inteiro(menu,"area")==0,"Menu nao abriu na aba");
            menu.mover(1,0);check(inteiro(menu,"area")==1,"Direita nao entrou nos cortes");
            for(int i=0;i<3;i++) {
                int corte=inteiro(menu,"corteSelecionado");
                Rectangle area=slot(menu,"getSlotCorte",corte);
                TipoItem tipo=new TipoItem[]{TipoItem.TABUA,TipoItem.LINHA,TipoItem.COLUNA}[i];
                check(tipo.getSprite().getWidth()<=area.width,"Icone largo fora do slot");
                if(i<2)menu.mover(1,0);
            }
            menu.mover(1,0);check(inteiro(menu,"corteSelecionado")==0,"Receita antiga de pequenos troncos sumiu");
            check(slot(menu,"getSlotCorte",0).x<286,"Paginacao fora do painel");
            menu.mover(-1,0);menu.mover(-1,0);menu.mover(-1,0);
            menu.mover(0,-1);check(((int[])valor(menu,"quantidades"))[3]==1,"Nao aumentou quantidade");
            imagem("serra-grande-nova",menu::render);
            check(!menu.confirmar()&&inteiro(menu,"area")==2,"Nao abriu confirmacao");
            imagem("serra-confirmacao-nova",menu::render);
            check(!menu.confirmar()&&Game.player.getQuantidadeTroncos()==1,"Nao consumiu ao cancelar");
            check(((int[])valor(menu,"quantidades"))[3]==1,"Cancelamento apagou o pedido");
            menu.confirmar();menu.mover(1,0);check(menu.confirmar(),"Sim nao enviou pedido");
            @SuppressWarnings("unchecked") Queue<Runnable> pedidos=(Queue<Runnable>)campo(Scene.class,"pedidosSerra").get(cena);
            check(pedidos.size()==1,"Pedido duplicado");pedidos.remove().run();
            check(Game.player.getQuantidadeTroncos()==0,"Nao consumiu tronco da mao");
            check(((Deque<?>)campo(SerraCircular.class,"filaProducao").get(serra)).size()==4,"Rendimento da tabua mudou");

            Game.inventoryMenu.getInventory().getCursor().getMochila().setItem(0,new ItemStack(TipoItem.MADEIRA,2));
            menu.abrir(cena,serra,null);menu.mover(0,1);
            check(inteiro(menu,"tipoSelecionado")==1,"Nao mudou para tronco pequeno");
            menu.mover(1,0);menu.mover(0,-1);
            check(inteiro(menu,"corteSelecionado")==1,"Pequeno selecionou receita grande");
            check(slot(menu,"getSlotCorte",1).width==30,"Slot pequeno mudou de tamanho");
            imagem("serra-pequena-nova",menu::render);
            menu.mover(-1,0);check(inteiro(menu,"area")==0,"Esquerda nao voltou a aba");

            Fornalha forno=new Fornalha(0,0);
            campo(Fornalha.class,"pedrasRecebidas").setInt(forno,50);
            campo(Fornalha.class,"golpesRecebidos").setInt(forno,5);
            int[] entradas=(int[])campo(Fornalha.class,"entradas").get(forno);
            int[] saidas=(int[])campo(Fornalha.class,"saidas").get(forno);
            Arrays.fill(entradas,6);Arrays.fill(saidas,4);
            MenuFornalha mf=new MenuFornalha(Game.inventoryMenu);mf.abrir(cena,forno);
            check(slot(mf,"slot",4).y<slot(mf,"slot",2).y,"Lingote nao ficou acima do minerio");
            check(slot(mf,"slot",0).y>slot(mf,"slot",2).y,"Combustivel nao ficou embaixo");
            mf.receberTecla(KeyEvent.VK_DOWN);check(inteiro(mf,"foco")==2,"Navegacao da saida para entrada incorreta");
            mf.receberTecla(KeyEvent.VK_DOWN);check(inteiro(mf,"foco")==0,"Navegacao da entrada para combustivel incorreta");
            mf.receberTecla(KeyEvent.VK_RIGHT);check(inteiro(mf,"foco")==1,"Navegacao entre combustiveis incorreta");
            imagem("fornalha-menu-novo",mf::render);
            for(int i=1;i<Hotbar.TOTAL_SLOTS;i++)Game.inventoryMenu.getHotbar().setItem(i,null);
            for(int i=0;i<6;i++) {Rectangle area=slot(mf,"slot",i);mf.clicar(area.x+area.width/2,area.y+area.height/2);}
            check(Arrays.stream(entradas).sum()==0&&Arrays.stream(saidas).sum()==0,"Clique coletou o material errado");
            imagem("fornalha-coleta-hotbar",mf::render);

            // Exercita a tecla real e o tick da pegada com maquinas e carroca sobrepostas.
            Method verificar=SceneRecursos.class.getDeclaredMethod("verificarPegada");verificar.setAccessible(true);
            for(boolean troncoBruto:new boolean[]{false,true}) {
                Player p=jogador();p.setHotbar(Game.inventoryMenu.getHotbar());Game.player=p;
                Cena colisao=new Cena(p,Game.inventoryMenu.getHotbar());cenaAtual(colisao);
                colisao.objetos.add(new veiculos.Carroca(280,200));
                colisao.objetos.add(new Pedra(300,200,16,16,Game.sprite.getSprite(16,448,16,16)));
                Objeto carga=troncoBruto?ArvoreQuadrada.criarTroncoCarregavel(300,232):new PecaMadeira(300,200,TipoItem.TABUA);
                colisao.objetos.add(carga);colisao.adicionarSerraCircular(serra);colisao.adicionarFornalha(forno);
                Game.inventoryMenu.getHotbar().setIndice(3);
                input.Keyboard teclado=new input.Keyboard(p,Game.inventoryMenu);
                Canvas origem=new Canvas();
                teclado.keyPressed(new KeyEvent(origem,KeyEvent.KEY_PRESSED,1,0,KeyEvent.VK_J,'j'));
                check(!Game.inventoryMenu.estaAberto(),"Maquina abriu antes de pegar carga");
                verificar.invoke(colisao);
                check(p.pegando&&!p.estaPuxandoCarroca(),"Outro objeto ganhou prioridade");
                animar(p,25);check(p.transportaObjeto(carga),"Carga nao chegou ao ombro");
                teclado.keyReleased(new KeyEvent(origem,KeyEvent.KEY_RELEASED,2,0,KeyEvent.VK_J,'j'));
            }
            System.out.println("PASS: "+verificacoes+" verificacoes de prioridade, navegacao, confirmacao, receitas e coleta.");
        } finally {audios.Audio.fechar();}
    }
}
