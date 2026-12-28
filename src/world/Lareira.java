package world;

import java.awt.*;
import main.Game;

final class Lareira {
    private final int casa,x,piso;
    Lareira(int casa,int x,int piso){this.casa=casa;this.x=x;this.piso=piso;}
    boolean receber(objetos.Fagulha faisca){
        if(Game.inventoryMenuAtivo==null || !faisca.getAreaContato().intersects(x-35,piso-64,70,64))return false;
        return Game.inventoryMenuAtivo.getInventory().jornada().acenderCasa(casa);
    }
    void desenhar(Graphics g){
        var d=g.create();
        try{
            d.translate(x,piso);
            d.setColor(new Color(0x291e25));
            d.fillRect(-39,-71,78,71);
            for(int i=0;i<6;i++)for(int j=0;j<4;j++){
                d.setColor(new Color((i+j)%2==0?0x875145:0xa96850));
                d.fillRect(-36+18*j,-65+11*i,16,9);
                d.setColor(new Color(0xc9825b));
                d.fillRect(-36+18*j,-65+11*i,16,2);
            }
            d.setColor(new Color(0x23161c));d.fillRect(-24,-44,48,42);
            d.fillRect(-42,-74,84,10);
            d.setColor(new Color(0xc18b55)); d.fillRect(-40,-72,80,5);
            d.drawImage(items.TipoItem.LENHA.getSprite(),-16,-28,32,30,null);
            int etapa=Game.inventoryMenuAtivo==null?0:Game.inventoryMenuAtivo.getInventory().jornada().lareira();
            if(etapa>casa){
                int t=(int)(System.nanoTime()/110000000L%4);
                for(int i=-2;i<=2;i++){
                    int h=26-6*Math.abs(i)+4*((i+t+4)%3);
                    d.setColor(new Color(0xff6022));d.fillRect(i*6-3,-h-6,6,h);
                    d.setColor(new Color(0xffd343));d.fillRect(i*6-3,-h/2-6,6,h/2);
                }
            }else if(etapa==casa)CenarioDoAbrigo.placa(d,"U  Pederneira",0,-83);
        }finally{d.dispose();}
    }
}
