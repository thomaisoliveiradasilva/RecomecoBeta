package inventario;

import main.Game;
import items.TipoItem;
import construcao.*;
import world.*;
import save.*;

public class GalpaoCheck {
    static void atravessar(Scene cena) throws Exception {
        assert cena.interagirPorta(Game.player);
        for (int i=0; i<250 && Game.sceneManager.estaEmTransicao(); i++) {
            Game.sceneManager.tickTransicao();
            Thread.sleep(10);
        }
        assert !Game.sceneManager.estaEmTransicao();
    }
    public static void main(String[] args) throws Exception {
        Game.sprite = new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        var p = Game.player = new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
        var barra = new Hotbar();
        var menu = new ConstructionGrid();
        menu.carregarConstrucaoManual();
        assert menu.getIdConstrutor(31)==Galpao.RECEITA_CONSTRUTOR;
        assert menu.getMateriais(31)[0].getQuantidade()==2*menu.getMateriais(16)[0].getQuantidade();
        var cenas = Game.sceneManager = new SceneManager(p, barra);
        cenas.trocarCenaAgora(SceneType.PIER);
        var fora = cenas.getBeach();
        var galpao = new Galpao(200, 40);
        fora.adicionarCasa(galpao);
        var obra = new Pier(p, barra) {
            void entregar(objetos.PecaMadeira linha) {
                objetos.add(linha);
                tickConstrucoes();
                assert !objetos.contains(linha);
            }
        };
        obra.adicionarCasa(galpao);
        var martelo = new ItemStack(TipoItem.MARRETA,1);
        for(int i=0;i<12;i++) {
            assert !galpao.podeReceberGolpe(martelo);
            var linha = new objetos.PecaMadeira(300,300,TipoItem.LINHA);
            linha.confirmarPouso();
            obra.entregar(linha);
            assert galpao.getQuantidadeFaltante(TipoItem.LINHA)==11-i;
        }
        for(int i=0;i<10;i++) assert galpao.receberGolpe(martelo);
        assert galpao.estaPronta();
        var sala = (GalpaoInterior) galpao.getInterior(p,barra,fora);
        assert sala.getParedeDireitaVeiculos()-sala.getParedeEsquerdaVeiculos()==fora.getLarguraCenario();
        assert sala.permiteReceitaConstrucao(Fornalha.RECEITA_CONSTRUTOR);
        assert sala.permiteReceitaConstrucao(SerraCircular.RECEITA_CONSTRUTOR);
        assert sala.permiteReceitaConstrucao(plataformaTiles.ForjaRustica.RECEITA_CONSTRUTOR);
        assert !sala.permiteReceitaConstrucao(Galpao.RECEITA_CONSTRUTOR);
        p.setX(420-(int)p.getHitbox().getCenterX()+p.getX());
        p.setY(328-(int)p.getHitbox().getMaxY()+p.getY());
        var carroca = new veiculos.Carroca(285,240);
        fora.objetos.add(carroca);
        carroca.retomarPuxadaDepoisViagem(p);
        atravessar(fora);
        assert cenas.getCurrentScene()==sala && sala.objetos.contains(carroca) && !fora.objetos.contains(carroca);
        sala.soltarCarrocas();
        carroca.setX(280);
        p.setX(sala.getEntradaX()); p.setY(sala.getEntradaY());
        var quadro = new java.awt.image.BufferedImage(640,360,2);
        var g = quadro.createGraphics();
        sala.render(g);
        g.dispose();
        javax.imageio.ImageIO.write(quadro,"png",new java.io.File("build-check/verifyGalpao/interior.png"));
        for (var maquina : java.util.List.<objetos.Objeto>of(new Fornalha(900,0),new SerraCircular(900,0),
                new plataformaTiles.ForjaRustica(900,0,sala))) {
            maquina.setY(sala.getLimiteInferiorConstrucao() - (int)maquina.getHitbox().getMaxY());
            assert sala.localLivreSobreSuperficie(maquina,p,maquina.getHitbox(),false) : maquina.getClass()+" "+maquina.getHitbox();
        }
        sala.objetos.add(new objetos.Pedra(600,290,objetos.Pedra.Veio.COMUM));
        sala.objetos.add(new objetos.PecaMadeira(700,300,TipoItem.LINHA));
        sala.adicionarFornalha(new Fornalha(900,150));
        var dados = new DadosSave();
        ObjetosSave.salvar(dados,"g",galpao);
        var ctx = new ContextoMundo();
        var copia = (Galpao) ObjetosSave.ler(dados,"g",fora,ctx);
        ctx.resolver();
        assert copia.estaPronta() && copia.getInteriorExistente() instanceof GalpaoInterior;
        assert copia.getInteriorExistente().objetos.size()==3;
        assert !fora.impedimentoDesmontagem(galpao,p).isEmpty();
        p.setX(sala.getEntradaX()); p.setY(sala.getEntradaY());
        carroca.retomarPuxadaDepoisViagem(p);
        atravessar(sala);
        assert cenas.getCurrentScene()==fora && fora.objetos.contains(carroca) && !sala.objetos.contains(carroca);
        System.out.println("OK galpao");
    }
}
