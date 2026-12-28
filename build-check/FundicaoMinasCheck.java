package world;
import construcao.Fornalha;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import save.*;
import java.awt.image.BufferedImage;

public class FundicaoMinasCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 100, 16, 32, null);
        var menu = new InventoryMenu();
        var barra = menu.getHotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var forno = new Fornalha(100, 100);
        var coletor = new ColetorItens();
        coletor.adicionar(new ItemColetavel(101, 101, new ItemStack(TipoItem.PEDRA, 50)));
        forno.receberMateriais(coletor);
        for(int i=0;i<5;i++) forno.receberGolpe(new ItemStack(TipoItem.MARRETA,1));
        for (int i=2;i<Fornalha.TOTAL_ENTRADAS;i++)
            if (forno.abastecerDoCursor(i, new ItemStack(Fornalha.tipoEntrada(i),3),false) != 3)
                throw new AssertionError("Entrada inválida " + i);
        forno.abastecerDoCursor(1,new ItemStack(TipoItem.CARVAO,2),false);
        if (!forno.acender()) throw new AssertionError("Sem ignição");
        for (int i=0;i<800;i++) forno.tick();
        for (int i=0;i<Fornalha.TOTAL_PRODUTOS;i++) if(forno.getSaida(i)!=1) throw new AssertionError("Fundição " + i);
        var dados = new DadosSave();
        ObjetosSave.salvar(dados,"forno",forno);
        var antigo = dados.copiarPropriedades();
        antigo.remove("forno.entrada.4");
        antigo.remove("forno.saida.2");
        antigo.remove("forno.receitaDescoberta.2");
        antigo.setProperty("forno.produto","1");
        var lido = (Fornalha) ObjetosSave.ler(new DadosSave(antigo),"forno",null,new ContextoMundo());
        if (lido.getSaida(2)!=0 || lido.getSaida(0)!=1 || lido.getSaida(1)!=1)
            throw new AssertionError("Save anterior não preservou ferro e cobre");
        var mina = new Subsolo(jogador,barra,null,null);
        mina.salvarEstadoMundo(dados,"mina");
        String mapa = dados.texto("mina.terreno");
        for(int tipo=8;tipo<=12;tipo++)
            if(mapa.indexOf('0'+tipo)<0) throw new AssertionError("Minério ausente " + tipo);
        mina.prepararEstadoMundo(dados,"mina",new ContextoMundo()).run();
        var menus = new MenuFornalha(menu);
        menus.abrir(Game.sceneManager.getCurrentScene(),forno);
        var imagem = new BufferedImage(640,360,2);
        var g=imagem.createGraphics();
        menus.render(g);
        g.dispose();
        javax.imageio.ImageIO.write(imagem,"png",new java.io.File("build-check/fornalha-bronze.png"));
        System.out.println("OK: ferro, cobre e bronze na fornalha, save antigo e novos minérios no subsolo.");
    }
}
