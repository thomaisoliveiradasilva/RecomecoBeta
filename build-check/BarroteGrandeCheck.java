import construcao.*;
import graficos.Spritsheet;
import inventario.*;
import items.TipoItem;
import main.Game;
import world.*;
import java.util.*;

public class BarroteGrandeCheck extends MenusPrioridadeCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player=jogador();Game.inventoryMenu=new InventoryMenu();Game.inventoryMenuAtivo=Game.inventoryMenu;
        Game.sceneManager=new SceneManager(Game.player,Game.inventoryMenu.getHotbar());Game.menuInicial.fechar();
        try {
            Cena cena=new Cena(Game.player,Game.inventoryMenu.getHotbar());cenaAtual(cena);
            SerraCircular serra=new SerraCircular(300,200);
            campo(SerraCircular.class,"estado").set(serra,SerraCircular.Estado.PRONTA);cena.adicionarSerraCircular(serra);
            BackpackGrid mochila=Game.inventoryMenu.getInventory().getCursor().getMochila();mochila.setItem(0,new ItemStack(TipoItem.MADEIRA,2));
            MenuSerraCircular menu=new MenuSerraCircular(Game.inventoryMenu.getInventory());menu.abrir(cena,serra,null);
            menu.mover(0,1);imagem("serra-seta-tronco",menu::render);
            menu.mover(1,0);menu.mover(1,0);menu.mover(1,0);
            check(inteiro(menu,"corteSelecionado")==6,"Barrote grande ausente");
            menu.mover(0,-1);check(((int[])valor(menu,"quantidades"))[6]==1,"Cima não aumenta quantidade");
            menu.mover(0,1);check(((int[])valor(menu,"quantidades"))[6]==0,"Baixo não diminui quantidade");
            menu.mover(0,-1);imagem("serra-barrote-grande-setas",menu::render);
            menu.confirmar();check(mochila.getItem(0).getQuantidade()==2,"Consumiu antes da confirmação");
            menu.mover(1,0);check(menu.confirmar(),"Não confirmou corte");
            @SuppressWarnings("unchecked") Queue<Runnable> pedidos=(Queue<Runnable>)campo(Scene.class,"pedidosSerra").get(cena);pedidos.remove().run();
            check(mochila.getItem(0).getQuantidade()==1,"Consumo incorreto");
            @SuppressWarnings("unchecked") Deque<TipoItem> fila=(Deque<TipoItem>)campo(SerraCircular.class,"filaProducao").get(serra);
            check(fila.size()==2 && fila.stream().allMatch(t->t==TipoItem.BARROTE_GRANDE),"Produto/rendimento incorreto");
            AnimacaoCorte animacao=new AnimacaoCorte(serra,TipoItem.BARROTE_GRANDE,2000);
            check(((java.awt.image.BufferedImage)valor(animacao,"madeira")).getWidth()==TipoItem.MADEIRA.getSprite().getWidth(),"Animou tronco errado");
            System.out.println("PASS: "+verificacoes+" verificações de barrote grande e controles");
        } finally {audios.Audio.fechar();}
    }
}
