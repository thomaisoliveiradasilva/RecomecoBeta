package world;

import entidades.Player;
import inventario.Hotbar;
import inventario.InventoryMenu;
import inventario.JornadaLenhador;
import java.awt.*;


final class FerroVelho extends CasaInterior {
    static final int PORTA = 1710;
    private static final int BALCAO = LARGURA/2;

    FerroVelho(Player p, Hotbar barra, Scene vila) { super(p,barra,vila); }

    private boolean perto(Player p) {
        return p.getHitbox().intersects(BALCAO-65,PISO_Y-90,130,90);
    }

    boolean atender(Player p, InventoryMenu menu) {
        return perto(p) && p.podeSentarParaEstudar() && menu.abrirFerroVelho();
    }

    static void fachada(Graphics g,int piso) {
        g.drawImage(construcao.Galpao.getImagem(),PORTA-160,piso-204,320,204,null);
        CenarioDoAbrigo.placa(g,"J  Ferro-velho",PORTA,piso-96);
    }

    private static void balcao(Graphics g,int centro,int piso){
        for(int i=0;i<4;i++){
            int x=centro-112+i*54;
            g.setColor(new Color(0x301e1a));
            g.fillRect(x,piso-62,54,29);
            g.setColor(new Color(0x785033));
            g.fillRect(x+2,piso-60,50,25);
            g.setColor(new Color(0x382628));
            g.fillRect(x+4,piso-58,46,21);
            var icone=JornadaLenhador.LIXO.get(i).getSprite();
            for(int j=0;j<2;j++)g.drawImage(icone,x+5+20*j,piso-61,21,23,null);
            g.setColor(new Color(0xbe8250));
            g.fillRect(x+2,piso-40,50,4);
        }
    }

    @Override protected void desenharFundo(Graphics g) {
        super.desenharFundo(g);
        int y=PISO_Y;
        g.setColor(new Color(0x311e19));
        g.fillRect(BALCAO-114,y-44,220,44);
        for(int x=BALCAO-110;x<BALCAO+104;x+=18){
            g.setColor(new Color(0x915130));
            g.fillRect(x,y-38,16,34);
            g.setColor(new Color(0xbc7641));
            g.fillRect(x,y-38,3,34);
        }
        balcao(g,BALCAO,y);
        for(int lado:new int[]{-1,1}){
            int x=BALCAO+lado*195;
            for(int i=0;i<3;i++){
                g.setColor(new Color(0x452d25));
                g.fillRect(x-42,y-4-i*42,84,4);
                for(int j=0;j<3;j++)g.drawImage(JornadaLenhador.LIXO.get((i+j)%4).getSprite(),
                        x-39+j*26,y-30-i*42,25,26,null);
            }
        }
        CenarioDoAbrigo.placa(g,"Ferro-velho",BALCAO,y-142);
        if(perto(player)) CenarioDoAbrigo.placa(g,"J  Vender ou alugar",BALCAO,y-104);
    }
}
