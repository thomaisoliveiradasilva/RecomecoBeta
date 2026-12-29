package world;

import entidades.Player;
import inventario.Hotbar;
import inventario.InventoryMenu;
import java.awt.*;


final class FerroVelho extends CasaInterior {
    static final int PORTA = 1846;
    static final int NICO=PORTA-280;
    private static final java.awt.image.BufferedImage ARTE =
            new graficos.Spritsheet("/res/cenarios/ferro-velho.png").spritsheet;
    private static final java.awt.image.BufferedImage HELI =
            new graficos.Spritsheet("/res/cenarios/heli-sucata.png").spritsheet;
    private static final java.awt.image.BufferedImage SALA =
            new graficos.Spritsheet("/res/cenarios/interior-sucata.png").spritsheet;
    private boolean apresentou;

    FerroVelho(Player p, Hotbar barra, Scene vila) { super(p,barra,vila); }

    void conversar(InventoryMenu menu){
        var jornada=menu.getInventory().jornada();
        if(jornada.procuraNico() && !jornada.temContratoDeLimpeza()){
            jornada.falarComNico();
        }else if(jornada.faltaMachado()){
            jornada.iniciarConversa("Nico • Ferro-velho","A praia ficou limpa! O lenhador está vendendo um machado por 50 moedas. Procure a casa de telhado laranja.");
        }else if(!apresentou){
            jornada.iniciarConversa("Nico • Ferro-velho",
                "Sou o Nico. Viu o ônibus lá em cima? Chegou sem rodas. Agora é meu escritório.",
                "Pago 2 moedas por lata ou garrafa de vidro. Plástico e papelão valem 1 por unidade.",
                "Vai buscar toras? Alugo a carroça por 30 moedas. Devolva vazia aqui na porta.");
            apresentou=true;
        }else jornada.iniciarConversa("Nico • Ferro-velho",main.Game.sceneManager.temAluguel()
                ?"Trouxe a carroça? Deixe ela vazia e solta aqui na frente. Depois escolha Devolver."
                :"O que temos hoje? Posso comprar seus recicláveis ou alugar uma carroça.");
    }

    static void fachada(Graphics g,int piso) {
        int x=PORTA-249,y=piso-304;
        // Divide a folha na altura do heliponto, preservando a torre e a bandeira.
        g.drawImage(ARTE,x,y,x+241,y+122,36,3,722,350,null);
        g.drawImage(ARTE,x,y+122,PORTA+181,piso,36,350,1260,875,null);
        g.drawImage(HELI,x+238,y+65,119,59,null);
        CenarioDoAbrigo.placa(g,"J  Ferro-velho",PORTA,piso-84);
        inventario.DialogoLenhador.nico(g,NICO,piso);
    }

    @Override public double getZoom(){
        return engine.EscalaPixel.zoomCompativel(1.0,main.Game.WORLD_SCALE,main.Game.getEscalaApresentacao());
    }

    @Override protected double getTelaY(){
        return main.Game.alinharPixelDaTela(Math.min((main.Game.CANVASHEIGHT-ALTURA*getZoom())*.5, main.Game.CANVASHEIGHT-28-PISO_Y*getZoom()));
    }

    @Override protected void desenharFundo(Graphics g){
        g.drawImage(SALA,0,0,LARGURA,PISO_Y+32,null);

    }
}
