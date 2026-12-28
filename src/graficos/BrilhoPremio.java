package graficos;

import java.awt.Color;
import java.awt.Graphics;

public final class BrilhoPremio {
    private BrilhoPremio() {}

    public static void desenhar(Graphics g,int x,int y,int raio){
        var d=g.create();
        double fase=System.nanoTime()/300000000.0;
        int r=raio+(int)(3*Math.sin(fase));
        d.setColor(new Color(255,208,54,45));
        for(int a=r;a>4;a-=6)d.fillOval(x-a,y-a,2*a,2*a);
        for(int i=0;i<10;i++){
            double ang=i*Math.PI/5+fase*.12;
            int px=x+(int)(r*.82*Math.cos(ang)),py=y+(int)(r*.82*Math.sin(ang));
            int tamanho=2+(int)(2*Math.sin(fase*2+i*4));
            d.setColor(i%2==0?Color.WHITE:new Color(255,241,121));
            d.fillRect(px-tamanho,py,2*tamanho+1,2);
            d.fillRect(px,py-tamanho-1,2,2*tamanho+3);
        }
        d.dispose();
    }
}
