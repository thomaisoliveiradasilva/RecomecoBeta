import construcao.Triturador;
import entidades.Player;
import inventario.*;
import items.*;
import main.Game;
import world.*;
import java.awt.image.BufferedImage;
import java.util.List;
public class AlcanceDescarteCheck {
    public static void main(String[] args) throws Exception {
        Game.menuInicial.fechar();
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        Player jogador = new Player(320, 240, 32, 48, new BufferedImage(32, 48, 2));
        Game.player = jogador;
        InventoryMenu menu = new InventoryMenu(); Hotbar barra = menu.getHotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        for (boolean direita : new boolean[]{true, false}) {
            CasaInterior cena = new CasaInterior(jogador, barra, null);
            atual.set(Game.sceneManager, cena);
            jogador.direcaoAtual = direita ? jogador.direita : jogador.esquerda;
            var coletor = new ColetorItens();
            barra.setItem(1,new ItemStack(TipoItem.PEDRA,2));
            barra.selecionar(1);
            int pes=(int)jogador.getHitbox().getMaxY();
            coletor.solicitarDescarte(1);
            for(int i=0;i<60;i++) coletor.tick(jogador,barra,List.of(new plataformas.Plataforma(0,pes,800,1)));
            var campo=ColetorItens.class.getDeclaredField("itens");
            campo.setAccessible(true);
            var item=(ItemColetavel)((List<?>)campo.get(coletor)).get(0);
            int distancia=direita?item.getX()-jogador.getX()-32:jogador.getX()-item.getX()-item.getWidth();
            if(distancia!=16) throw new AssertionError(distancia);
            System.out.println("OK direita="+direita+" distancia="+distancia);
        }
    }
}