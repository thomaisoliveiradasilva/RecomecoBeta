package world;

import entidades.Player;
import inventario.DialogoLenhador;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

final class OficinaFerreiro {
    static final int X=4186;
    private static final BufferedImage CASA=fachada();
    private int pulso;

    private static BufferedImage fachada(){
        var folha=new graficos.Spritsheet("/res/cenarios/vilarejo-comercio.png").spritsheet;
        var casa=new BufferedImage(134,130,BufferedImage.TYPE_INT_ARGB);
        var g=casa.createGraphics();
        g.drawImage(folha,0,0,134,130,32,56,856,855,null);
        g.dispose();
        // Ardósia azulada nos telhados e madeira escura, mantendo a luz nas janelas.
        for(int y=0;y<130;y++)for(int x=0;x<134;x++){
            int cor=casa.getRGB(x,y), r=cor>>16&255, v=cor>>8&255, b=cor&255;
            if((cor>>>24)==0 || (v>160 && y>48))continue;
            int luz=(r*3+v*5+b*2)/10;
            if(y<80 && r>v*1.35){
                r=luz*44/100;v=luz*62/100;b=luz*81/100;
            }else{
                r=r*65/100;v=v*56/100;b=b*72/100;
            }
            casa.setRGB(x,y,(cor&0xff000000)|(r<<16)|(v<<8)|b);
        }
        return casa;
    }

    void tick(Player jogador){
        pulso=(pulso+1)%54;
        if(pulso==13 && Math.abs(jogador.getX()-X)<440)audios.Audio.tocarMarteloBento();
    }

    private static void braco(Graphics g,int x,int y,int meioX,int meioY,int fimX,int fimY,int raio,int cor){
        g.setColor(new Color(cor));
        for(int i=0;i<=14;i++){
            g.fillRect(x+(meioX-x)*i/14-raio,y+(meioY-y)*i/14-raio,2*raio,2*raio);
            g.fillRect(meioX+(fimX-meioX)*i/14-raio,meioY+(fimY-meioY)*i/14-raio,2*raio,2*raio);
        }
    }

    void desenhar(Graphics g,int piso,Player jogador,boolean perto){
        g.drawImage(CASA,X-334,piso-260,268,260,null);
        g.drawImage(plataformaTiles.ForjaRustica.getPrevia(),X-30,piso-224,428,224,null);
        int quadro=pulso<8?0:pulso<13?1:pulso<19?2:pulso<28?3:pulso<36?1:0;
        int abaixa=quadro==2 || quadro==3 ? 6:0;
        // Brasa, lingote e faíscas acompanham a batida.
        g.setColor(new Color(0x9e321b));
        g.fillRect(X+152,piso-48,70,32);
        g.setColor(new Color(0xff9e22));
        for(int i=0;i<8;i++){
            int h=4+(i*7+pulso/4)%10;
            g.fillRect(X+154+i*8,piso-16-2*h,8,2*h);
        }
        g.setColor(new Color(0xff932b));
        g.fillRect(X+26,piso-34,22,4);
        if(pulso>=13 && pulso<25){
            int t=pulso-11;
            for(int i=0;i<7;i++){
                g.setColor(new Color(i%2==0?0xffe895:0xff8224));
                g.fillRect(X+36+(i-3)*t,piso-34-(4+i%3)*t+t*t/3,3,3);
            }
        }
        var d=(Graphics2D)g.create();
        try{
            d.translate(X-16,piso-64);
            d.scale(2,2);
            int y=abaixa/2;
            d.setColor(new Color(0x241722));
            d.fillRect(1,9+y,14,15-y);
            d.fillRect(1,23,6,9);
            d.fillRect(9,23,6,9);
            d.setColor(new Color(0x74402a));
            d.fillRect(2,21,4,8);
            d.fillRect(10,21,4,8);
            d.setColor(new Color(0x9c5931));
            d.fillRect(3,10+y,2,7);
            d.fillRect(11,10+y,2,7);
            d.fillRect(2,15+y,12,8-y);
            d.setColor(new Color(0x52291f));
            d.fillRect(2,20,12,2);
            d.fillRect(5,16+y,6,3);
            d.setColor(new Color(0xf1b557));
            d.fillRect(7,20,3,2);
            d.fillRect(3,15+y,1,1);
            d.fillRect(12,15+y,1,1);
            d.setColor(new Color(0xd78451));
            d.fillRect(0,13+y,3,7);
            d.setColor(new Color(0x412327));
            d.fillRect(0,18+y,4,4);
        }finally{d.dispose();}
        DialogoLenhador.cabecaFerreiro(g,X-16+abaixa,piso-80+abaixa);
        var golpe=(Graphics2D)g.create();
        try{
            int origemX=X+(quadro==0?18:quadro==1?16:-10);
            int origemY=piso-(quadro==0?98:quadro==1?97:93);
            int maoX=origemX+(quadro==0?2:quadro==1?26:30);
            int maoY=origemY+(quadro==0?16:quadro==1?26:46);
            int ombroX=X+10,ombroY=piso-44+abaixa;
            int cotoveloX=quadro==0?X+23:quadro==1?X+24:X+14;
            int cotoveloY=quadro==0?piso-60:quadro==1?piso-43:piso-30;
            braco(g,ombroX,ombroY,cotoveloX,cotoveloY,maoX,maoY,6,0x311a1c);
            braco(g,ombroX,ombroY,cotoveloX,cotoveloY,maoX,maoY,4,0xd78351);
            g.setColor(new Color(0x542b21));
            g.fillRect(maoX-5,maoY-5,10,10);
            golpe.translate(origemX,origemY);
            golpe.scale(2,2);
            jogador.desenharMarretaFerreiro(golpe,quadro);
        }finally{golpe.dispose();}
        if(perto)DialogoLenhador.conversa(g,X-25,piso-107);
    }
}
