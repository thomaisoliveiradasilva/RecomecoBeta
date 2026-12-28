package world;
import main.Game;
import inventario.*;
import items.TipoItem;
import objetos.Pedra;
import construcao.Alcapao;
import save.*;

public class MinaCheck {
    static void esperar() throws Exception {
        for(int i=0;i<300 && Game.sceneManager.estaEmTransicao();i++){
            Game.sceneManager.tickTransicao(); Thread.sleep(8);
        }
        assert !Game.sceneManager.estaEmTransicao();
    }
    static Alcapao abrir(CasaInterior origem, int x) throws Exception {
        var d = new DadosSave();
        var porta = new Alcapao(x,352);
        assert origem.localLivreSobreSuperficie(porta,Game.player,porta.getHitbox(),true) : porta.getHitbox();
        ObjetosSave.salvar(d,"a",porta);
        d.inteiro("a.troncosRecebidos",porta.getQuantidadeFaltante(TipoItem.MADEIRA));
        d.inteiro("a.escadasRecebidas",2);
        d.inteiro("a.golpesRecebidos",5);
        var pronta=(Alcapao)ObjetosSave.ler(d,"a",origem,new ContextoMundo());
        origem.adicionarPortaInterior(pronta);
        var p=Game.player;
        p.setX(x+32); p.setY(384-(int)p.getHitbox().getMaxY()+p.getY());
        assert origem.interagirPorta(p);
        esperar();
        assert Game.sceneManager.getCurrentScene() instanceof Subsolo;
        return pronta;
    }
    public static void main(String[] args) throws Exception {
        Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
        var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
        var barra=new Hotbar(); p.setHotbar(barra);
        var cenas=Game.sceneManager=new SceneManager(p,barra);
        var casa=new GalpaoInterior(p,barra,cenas.getBeach());
        assert cenas.irPara(casa,200,320);
        esperar();
        var entrada=abrir(casa,400);
        var mina=(Subsolo)cenas.getCurrentScene();
        assert mina.objetos.size()==26;
        var tipos=java.util.EnumSet.noneOf(Pedra.Veio.class);
        for(var obj:mina.objetos){
            assert obj.getHitbox().getMaxX()<=mina.getParedeDireitaVeiculos();
            tipos.add(((Pedra)obj).getVeio());
        }
        assert tipos.size()==Pedra.Veio.values().length;
        var tela=new java.awt.image.BufferedImage(640,360,2);
        var g=tela.createGraphics(); mina.render(g);g.dispose();
        javax.imageio.ImageIO.write(tela,"png",new java.io.File("build-check/verifyMina/mina.png"));
        for (var tipo : java.util.List.of(TipoItem.PICARRETA,TipoItem.MACHADO,TipoItem.MARRETA,
                TipoItem.MACA_DE_GUERRA,TipoItem.ESPADA,TipoItem.ENXADA)) {
            barra.setItem(0,new ItemStack(tipo,1));
            p.iniciarIdleAoEntrar();
            p.confirmarApoioPulo();
            assert p.iniciarUsoFerramentaDirecional();
            boolean impacto=false;
            for(int t=0;t<50;t++) {p.tick(); impacto |= p.estaNoImpactoVertical();}
            assert impacto : tipo;
        }
        p.setX(32); p.setY(190); p.vy=2.5; p.setLeft(true);
        mina.tick();
        assert p.vy>2 : "deslize";
        p.setLeft(false); p.setY(mina.getEntradaY()); p.vy=0;
        var alvo=(Pedra)mina.objetos.stream().filter(o->((Pedra)o).getVeio()==Pedra.Veio.VENENITA).findFirst().orElseThrow();
        var picareta=new ItemStack(TipoItem.PICARRETA,1);
        barra.setItem(0,picareta);
        p.setX(alvo.getX()-34); p.direcaoAtual=p.direita;
        for(int i=0;i<5;i++) mina.tick();
        assert p.iniciarUsoFerramentaDirecional();
        p.setUsoFerramentaContinuo(true);
        for(int i=0;i<240 && mina.objetos.contains(alvo);i++) mina.tick();
        p.setUsoFerramentaContinuo(false);
        for(int i=0;i<30;i++)mina.tick();
        assert !mina.objetos.contains(alvo) : "pedra não quebrou";
        assert mina.temItemGuardadoOuSolto(TipoItem.MINERIO_VENENITA);
        int posicao=520;
        while(posicao<2200) {
            var projeto=new Alcapao(posicao,352);
            if(mina.localLivreSobreSuperficie(projeto,p,projeto.getHitbox(),true)) break;
            posicao+=396;
        }
        assert posicao<2200;
        abrir(mina,posicao);
        var fundo=(Subsolo)cenas.getCurrentScene();
        assert fundo!=mina && fundo.objetos.size()==26;
        assert fundo.interagirPorta(p); esperar();
        assert cenas.getCurrentScene()==mina;
        var d=new DadosSave(); ObjetosSave.salvar(d,"a",entrada);
        var c=new ContextoMundo();
        var copia=(Alcapao)ObjetosSave.ler(d,"a",casa,c); c.resolver();
        var salva=(Subsolo)copia.getInteriorExistente();
        assert salva.objetos.size()==mina.objetos.size();
        assert salva.getPortasInteriores().stream().anyMatch(o->o.getInteriorExistente() instanceof Subsolo);
        var legado=new DadosSave();
        var anterior=new Subsolo(p,barra,casa,new Alcapao(0,0));
        anterior.objetos.clear();
        anterior.objetos.add(new objetos.PecaMadeira(400,820,TipoItem.LINHA));
        anterior.salvarEstadoMundo(legado,"antiga");
        legado.texto("antiga.terreno","0".repeat(2400));
        anterior.prepararEstadoMundo(legado,"antiga",new ContextoMundo()).run();
        assert anterior.objetos.stream().anyMatch(o->o instanceof Pedra);
        assert anterior.objetos.getFirst().getHitbox().getMaxY()==384;
        var ciclo=new CicloDiaNoite();
        for(int i=0;i<24;i++){ ciclo.restaurarTempo(i*CicloDiaNoite.TICKS_POR_DIA/24); assert ciclo.getHora()>=7 && ciclo.getHora()<17; }
        System.out.println("OK mina, golpes, minério, descidas, save e dia");
    }
}
