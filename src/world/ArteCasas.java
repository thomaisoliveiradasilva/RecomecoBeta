package world;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import items.TipoItem;

/** Arte na grade de pixels original, sem colisoes nem itens de inventário. */
final class ArteCasas {
    private final Graphics2D g;
    private final int piso;
    private static final int BORDA=0x231827;

    private ArteCasas(BufferedImage fundo,int piso){
        g=fundo.createGraphics();
        this.piso=piso;
    }

    static BufferedImage decorar(BufferedImage original,int piso,boolean galpao){
        var imagem=new BufferedImage(original.getWidth(),original.getHeight(),BufferedImage.TYPE_INT_ARGB);
        var sala=new ArteCasas(imagem,piso);
        try{
            sala.g.drawImage(original,0,0,null);
            if(piso==161)
                sala.g.drawImage(original,94,120,121,143,94,69,121,92,null);
            sala.estrutura(imagem.getWidth(),galpao);
            if(galpao){
                for(int x:new int[]{152,264})sala.luz(x,69);
            }else if(piso==161)sala.farol();
            else sala.casa();
        }finally{sala.g.dispose();}
        return imagem;
    }

    private void bloco(int cor,int x,int y,int w,int h){
        g.setColor(new Color(cor));
        g.fillRect(x,y,w,h);
    }

    private void madeira(int x,int y,int w,int h){
        bloco(BORDA,x,y,w,h);
        bloco(0x673c37,x+1,y+1,w-2,h-2);
        bloco(0xa76040,x+1,y+1,w-2,h-4);
        bloco(0xe59759,x+1,y+1,w-2,1);
        for(int i=5;i<w-6;i+=19)bloco(0x803d31,x+i,y+3,5,1);
    }

    private void estrutura(int largura,boolean galpao){
        int y=piso-104;
        g.setColor(new Color(19,19,44,galpao?112:65));
        g.fillRect(16,16,largura-32,piso-16);
        for(int i=0;i<9;i++){
            g.setColor(new Color(10,8,27,65-7*i));
            g.fillRect(16,16+i*4,largura-32,4);
            g.fillRect(16,piso-3-i*3,largura-32,3);
            g.fillRect(16,y+8+2*i,largura-32,2);
        }
        for(int x=galpao?128:16;x<largura-16;x+=112){
            madeira(x,16,8,piso-16);
            for(int i=0;i<21;i++){
                bloco(BORDA,x+6+i,y+24-i,3,7);
                bloco(0x98523b,x+7+i,y+25-i,2,4);
            }
        }
        madeira(16,y,largura-32,9);
        for(int x=galpao?128:16;x<largura-16;x+=112){
            bloco(BORDA,x-1,y,10,9);
            bloco(0x535166,x,y+1,8,7);
            bloco(0xc3bcaa,x+3,y+3,2,2);
        }
        madeira(16,piso,largura-32,7);
    }

    private void luz(int x,int y){
        bloco(BORDA,x,piso-96,1,y-piso+97);
        bloco(BORDA,x-4,y,9,13);
        bloco(0xc97832,x-3,y+1,7,10);
        bloco(0xffd553,x-2,y+2,5,8);
        bloco(0xfff9ce,x-1,y+3,3,6);
        bloco(BORDA,x-6,y,13,2);
        bloco(BORDA,x-5,y+11,11,2);
        for(int r=36;r>0;r-=2){
            g.setColor(new Color(255,174,46,8));
            g.fillOval(x-r,y+6-r,2*r,2*r);
        }
    }

    private void vaso(int x,int y){
        bloco(BORDA,x-6,y-10,13,10);
        bloco(0xa74f39,x-5,y-9,11,8);
        bloco(0xeb8950,x-7,y-10,15,3);
        for(int i=-2;i<=2;i++){
            int h=10-Math.abs(i)*3;
            for(int j=0;j<h;j++){
                int a=x+i*j,b=y-11-j;
                bloco(0x142630,a-3,b-2,7,4);
                bloco(0x529034,a-2,b-1,5,2);
                bloco(0xb7cf54,a-2,b-1,2,1);
            }
        }
    }

    private void estante(int x,int y){
        madeira(x,y,48,6);
        for(int i=0;i<8;i++){
            int h=10+i*7%6,a=x+4+i*5;
            bloco(BORDA,a,y-h,5,h);
            bloco(new int[]{0x9e4341,0x487580,0x99674a,0x535677}[i%4],a+1,y-h+1,4,h-2);
            bloco(0xedd695,a+1,y-4,3,1);
        }
    }

    private void janela(int x,int y){
        madeira(x,y,46,38);
        bloco(BORDA,x+3,y+3,40,32);
        bloco(0x77d5e2,x+5,y+5,36,27);
        bloco(0xbaf1eb,x+7,y+11,21,3);
        bloco(0xbaf1eb,x+12,y+9,10,3);
        bloco(0x3e929b,x+5,y+23,36,9);
        bloco(0x89e3e4,x+9,y+26,11,1);
        bloco(0x89e3e4,x+25,y+29,9,1);
        madeira(x+20,y+2,5,34);
        bloco(BORDA,x+3,y+18,40,2);
        madeira(x-3,y+35,52,6);
    }

    static BufferedImage oficinaLenhador(){
        var fundo=CasaInterior.parede(true);
        var sala=new ArteCasas(fundo,192);
        try{
            sala.estrutura(fundo.getWidth(),false);
            sala.mezanino();
        }finally{sala.g.dispose();}
        return fundo;
    }

    private void mezanino(){
        janela(51,41);
        janela(266,41);
        estante(266,137);
        madeira(313,137,26,6);
        vaso(325,137);
        madeira(166,128,64,6);
        vaso(221,128);
        estante(166,128);

        // Quarto do lenhador sobre a bancada.
        madeira(144,70,11,18);
        madeira(222,66,10,22);
        bloco(BORDA,147,61,82,21);
        bloco(0xe5b583,149,63,78,15);
        bloco(0xffecc0,204,59,20,8);
        bloco(0xb26449,204,66,20,2);
        bloco(0x833340,149,60,54,18);
        bloco(0xc95640,150,61,51,11);
        for(int x=153;x<202;x+=10){
            bloco(0xffaa63,x,61,2,14);
            bloco(0x762c32,x+3,61,2,14);
        }
        bloco(0xf2b365,149,68,54,2);
        madeira(143,76,90,8);
        madeira(222,53,8,30);
        madeira(144,57,8,26);
        // Escada e reforços de ferro.
        for(int y=86;y<189;y+=12)madeira(135,y,24,5);
        for(int x:new int[]{133,155}){
            madeira(x,78,6,114);
            for(int y:new int[]{86,136,180}){
                bloco(BORDA,x-1,y,8,5);
                bloco(0x767081,x,y+1,6,3);
                bloco(0xe6ca96,x+2,y+1,2,2);
            }
        }
        // Painel para ferramentas e cavalete de toras.
        madeira(169,133,85,21);
        bloco(0x40252b,172,136,79,15);
        for(int x=174;x<249;x+=6)bloco(0x633a34,x,137,1,13);
        for(int x:new int[]{279,344})madeira(x,161,6,31);
        madeira(279,186,71,6);
        for(int fila=0;fila<3;fila++){
            for(int i=0;i<5-fila;i++){
                int x=285+i*11+fila*5,y=176-fila*10;
                bloco(BORDA,x,y,11,11);
                bloco(0xb4713c,x+1,y+1,9,9);
                bloco(0xf9c273,x+2,y+2,7,7);
                bloco(0x985133,x+4,y+4,3,3);
            }
        }
        vaso(323,88);
        luz(72,110);
        luz(258,108);
    }

    private void casa(){
        janela(51,41);
        estante(167,74);
        vaso(228,88);
        janela(266,41);
        estante(265,137);
        vaso(325,137);
        madeira(312,137,26,6);
        madeira(160,128,64,6);
        vaso(211,128);
        for(int i=0;i<3;i++)
            g.drawImage(TipoItem.GARRAFA_VIDRO.getSpriteColetavel(),163+11*i,112,10,16,null);
        luz(81,108);
        luz(255,111);
    }

    static void chamine(java.awt.Graphics g,int centro,int piso){
        g.setColor(new Color(BORDA));
        g.fillRect(centro-12,piso-95,24,60);
        for(int i=0;i<10;i++){
            int y=piso-94+i*6;
            g.setColor(new Color(i%2==0?0x844538:0x965646));
            g.fillRect(centro-11,y,22,5);
            g.setColor(new Color(0xbd7650));
            g.fillRect(centro-11,y,22,1);
            g.setColor(new Color(BORDA));
            g.fillRect(centro+(i%2==0?4:-5),y,1,5);
        }
    }

    private void farol(){
        chamine(g,133,piso);
        janela(48,68);
        janela(260,66);
        estante(180,91);
        vaso(236,161);
        vaso(42,161);
        madeira(144,46,58,6);
        for(int i=0;i<4;i++)
            g.drawImage(TipoItem.GARRAFA_VIDRO.getSpriteColetavel(),147+i*13,30,12,16,null);
        luz(108,77);
        luz(250,76);
        luz(335,70);
    }
}

