package world;

import graficos.Spritsheet;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.SplittableRandom;

/** A praça é composta uma única vez na resolução dos sprites. */
final class ArteVilarejo {
    // Coordenadas na escala da arte. A oficina continua alinhada ao cepo e ao lenhador.
    private static final int FIM_OFICINA = 295;
    private static final int LOJA_X = 1108;
    static final int FEIRANTE=LOJA_X*2+124;
    private static final BufferedImage COMERCIO=new Spritsheet("/res/cenarios/vilarejo-comercio.png").spritsheet;
    static final int ALTO=140;
    static final plataformas.PlataformaInclinada SOLO=new plataformas.PlataformaInclinada(
        new java.awt.Point(0,300),new java.awt.Point(3456,300),new java.awt.Point(3776,ALTO),
        new java.awt.Point(4832,ALTO),new java.awt.Point(5152,300),new java.awt.Point(RegiaoMapa.VILAREJO.largura,300));

    static final int CUME = -64;
    static final plataformas.PlataformaInclinada MORRO = new plataformas.PlataformaInclinada(true,
        new java.awt.Point(838,286), new java.awt.Point(906,286), new java.awt.Point(1226,110),
        new java.awt.Point(1370,110), new java.awt.Point(1690,CUME),
        new java.awt.Point(2520,CUME), new java.awt.Point(2840,110),
        new java.awt.Point(2984,110), new java.awt.Point(3304,286), new java.awt.Point(3384,286));

    private ArteVilarejo() {}

    static BufferedImage criar(int largura, int altura, int piso) {
        var mata = new Spritsheet("/res/cenarios/floresta.png").spritsheet;
        var comercio = COMERCIO;
        var rampa=new Spritsheet("/res/cenarios para o jogo/adebaixo da ponte.png").spritsheet;
        var arte = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        var vila=new BufferedImage(largura,altura+80+182,BufferedImage.TYPE_INT_ARGB);
        var g = vila.createGraphics();
        g.translate(0,182);
        var sorteio = new SplittableRandom(495);
        try {
            for (int x = 0; x < largura; x += 94) {
                int y = sorteio.nextInt(9, 48) + SOLO.alturaEm(2*x+60)/2-piso+80;
                g.setColor(new Color(0x99e5ff));
                g.fillRoundRect(x, y+7, 63, 8, 8, 8);
                g.setColor(new Color(0xdafaff));
                g.fillRoundRect(x+8, y+4, 43, 9, 8, 8);
                g.fillRoundRect(x+20, y, 18, 10, 8, 8);
            }
            for (int camada = 0; camada < 2; camada++) {
                for (int x = -60; x < largura; x += 72) {
                    int y = piso - sorteio.nextInt(66, 108) + camada * 26 + SOLO.alturaEm(2*x+72)/2-piso+80;
                    g.setColor(new Color(camada == 0 ? 0x63c4cd : 0x409fa0));
                    g.fillPolygon(new int[]{x-32,x+33,x+42,x+116}, new int[]{piso+80,y,y,piso+80},4);
                    g.setColor(new Color(camada == 0 ? 0x82d8de : 0x57b3ad));
                    g.fillPolygon(new int[]{x-32,x+33,x+42,x+23,x+27,x-4},
                            new int[]{piso+80,y,y,y+28,y+25,piso+80},6);
                }
            }
            montanhas(g);
            g.dispose();
            g=arte.createGraphics();
            // Copas arredondadas do fundo e a árvore da direita da floresta.
            var arvore = arvoreDaFloresta(mata);
            for (int x = -24; x < largura; x += 12) {
                int y = piso - sorteio.nextInt(29, 52);
                g.setColor(new Color(0x236d29));
                g.fillRoundRect(x, y, 40, piso-y+16, 32, 32);
            }
            for (int x : new int[]{6, 94, 144, 283, 345, 436, 493, 656, 743, 919, 1070, 1190, 1320, 1460, 1668, 1926, 2046, 2316, 2366, 2586, 2716, 2796})
                g.drawImage(arvore, x, piso-64, null);
            for (int x = 0; x < largura; x += 24) {
                madeira(g, x, piso-17, 26, 5);
                madeira(g, x, piso-9, 26, 5);
                madeira(g, x, piso-22, 6, 23);
            }
            for (int x = 0; x < largura; x += 8) {
                int h = sorteio.nextInt(4, 11);
                g.setColor(new Color(0x38771e));
                g.fillRoundRect(x, piso-h, 16, h+4, 7, 7);
                g.setColor(new Color(0x71c71e));
                g.fillRoundRect(x+1, piso-h, 9, 4, 4, 4);
                if (sorteio.nextBoolean()) {
                    g.setColor(new Color(sorteio.nextBoolean() ? 0xffdf55 : 0xff9583));
                    g.fillRect(x+4, piso-h-2, 3, 3);
                }
            }
            // A porta e o balcão assentam na mesma linha dos pés do jogador.
            g.drawImage(comercio, FIM_OFICINA-134, piso-130, FIM_OFICINA, piso, 32,56,856,855,null);

        } finally {
            g.dispose();
        }
        // O relevo e a colisão usam o mesmo perfil. Uma coluna da arte equivale a duas unidades.
        var v=vila.createGraphics();
        v.translate(0,182);
        for(int x=0;x<largura;x++){
            int chao=80+SOLO.alturaEm(x*2)/2;
            v.drawImage(arte,x,chao-piso,x+1,chao,x,0,x+1,piso,null);
            piso(v,rampa,x,chao,altura+80);
        }
        for(int i=2;i<160;i++){
            int h=i/2;
            v.drawImage(rampa,1728+i,230-h,1729+i,230,320+i,192-h,321+i,192,null);
            v.drawImage(rampa,2416+i,150+h,2417+i,230,32+i,112+h,33+i,192,null);
        }
        morro(v,arvoreDaFloresta(mata),rampa);
        // Cerca da rua, independente da cerca no alto do morro.
        for(int x=472;x<1630;x+=24){
            madeira(v,x,213,25,5);
            madeira(v,x,221,25,5);
            madeira(v,x,208,5,22);
        }
        for(int x=472;x<1650;x+=6){
            int h=sorteio.nextInt(2,7);
            v.setColor(new Color(0x38771e));
            v.fillRect(x,230-h,7,h);
            v.setColor(new Color(0x72c321));
            v.fillRect(x+1,229-h,3,h+1);
            if(sorteio.nextInt(7)==0){
                v.setColor(new Color(0xffdb68));
                v.fillRect(x+1,227-h,3,2);
            }
        }
        v.drawImage(comercio, LOJA_X,141,LOJA_X+138,230,926,328,1750,855,null);
        v.dispose();
        return vila;
    }

    private static void montanhas(Graphics2D g) {
        for(int x=360;x<1692;x+=88){
            int y=80+MORRO.alturaEm(2*x)/2;
            g.setColor(new Color(0x65bfc0));
            g.fillPolygon(new int[]{x-100,x-8,x+5,x+108},new int[]{230,y-88,y-88,230},4);
            g.setColor(new Color(0xe1faff));
            g.fillRoundRect(x-20,y-119,50,8,8,8);
            g.fillRoundRect(x-8,y-125,21,10,8,8);
        }
    }

    private static void morro(Graphics2D g, BufferedImage arvore, BufferedImage rampa) {
        for(int x:new int[]{850,898,1140,1192})g.drawImage(arvore,x,80+CUME/2-64,null);
        for(int x=MORRO.getX()/2;x<(MORRO.getX()+MORRO.getWidth())/2;x++){
            int y=80+MORRO.alturaEm(2*x)/2;
            piso(g,rampa,x,y,230);
        }
        // As ripas acompanham a superfície, os mourões continuam verticais.
        cerca(g,453,845);
        cerca(g,1260,1652);
        for(int x=960;x<1128;x+=24){
            madeira(g,x,32,25,4);
            madeira(g,x,40,25,4);
            madeira(g,x,28,5,20);
        }
    }

    private static void cerca(Graphics2D g,int inicio,int fim){
        for(int x=inicio;x<=fim;x++){
            int y=80+MORRO.alturaEm(2*x)/2;
            for(int h:new int[]{17,9}){
                g.setColor(new Color(0x331e2c));
                g.fillRect(x,y-h,1,5);
                g.setColor(new Color(0x925338));
                g.fillRect(x,y-h+1,1,3);
                g.setColor(new Color(0xca8954));
                g.fillRect(x,y-h+1,1,1);
            }
        }
        for(int x=inicio;x<=fim;x+=28){
            int y=80+MORRO.alturaEm(2*x)/2;
            madeira(g,x-2,y-22,5,22);
        }
    }

    private static void piso(Graphics2D g,BufferedImage tiles,int x,int y,int fundo){
        int coluna=x%32;
        int topo=Math.min(64,fundo-y);
        g.drawImage(tiles,x,y,x+1,y+topo,coluna,112,coluna+1,112+topo,null);
        for(int linha=y+topo;linha<fundo;linha+=43){
            int h=Math.min(43,fundo-linha);
            g.drawImage(tiles,x,linha,x+1,linha+h,coluna,130,coluna+1,130+h,null);
        }
    }

    // Borda inferior do toldo, na escala do mundo.
    static final java.awt.Rectangle TOLDO = new java.awt.Rectangle(LOJA_X*2+10,175,222,6);

    static void animarFeirante(java.awt.Graphics g,int tick){
        int x=FEIRANTE, y=188;
        int dy=tick%90<45?-2:0;
        // Recorta o rosto da própria barraca e mantém as mãos sobre o balcão.
        g.drawImage(COMERCIO,x-17,y+dy,x+17,y+dy+32,1242,523,1344,618,null);
        if(tick%161<7){
            g.setColor(new Color(0xf2aa71));
            for(int lado:new int[]{-1,1}){
                g.fillRect(x+lado*4-2,y+dy+13,4,5);
                g.setColor(new Color(0x291b16));
                g.fillRect(x+lado*4-2,y+dy+16,4,1);
                g.setColor(new Color(0xf2aa71));
            }
        }
    }

    static void acessos(java.awt.Graphics g, entidades.Player jogador){
        for(int x:new int[]{838,3304}){
            int largura=x==838?68:80;
            if(jogador.getHitbox().intersects(x-12,292,largura+24,10))
                CenarioDoAbrigo.placa(g,"K  Subir o morro",x+largura/2,164);
        }
    }

    private static void madeira(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0x331e2c));
        g.fillRect(x,y,w,h);
        g.setColor(new Color(0x925338));
        g.fillRect(x+1,y+1,w-2,h-2);
        g.setColor(new Color(0xca8954));
        g.fillRect(x+1,y+1,w-2,1);
    }

    private static BufferedImage arvoreDaFloresta(BufferedImage mata) {
        var arvore = new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB);
        // A arte é achatada. Só as cores do fundo ficam transparentes.
        for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            int cor = mata.getRGB(294+x,64+y);
            switch (cor & 0xffffff) {
                case 0x236d29, 0x2c3e1c, 0x041b05, 0x302c15, 0x1e2322, 0x5a9f18 -> {}
                default -> arvore.setRGB(x,y,cor);
            }
        }
        return arvore;
    }
}
