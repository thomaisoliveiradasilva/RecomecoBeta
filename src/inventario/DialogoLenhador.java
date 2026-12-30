package inventario;

import java.awt.*;
import java.awt.image.BufferedImage;
import entidades.Player;
import graficos.Spritsheet;

public final class DialogoLenhador {
    private static final BufferedImage NPC = new Spritsheet("/res/Npcs/npc velho lenhador.png").getSprite(14,7,16,41);
    private static final BufferedImage FALA = new Spritsheet("/res/menus/dialogo-lenhador.png").getSprite(0,16,368,56);
    private DialogoLenhador() {}

    private static final BufferedImage NICO=criarNico();
    private static BufferedImage criarNico(){
        String[] linhas={
            "....#######.....",
            "..##hhhhhhh##...",
            ".#hhaahhhhhh#...",
            ".#ahhhhhhhhhh#..",
            "..#hhhhhhhhhh#..",
            "..#ppppphhhhh#..",
            "..#pppppphhph#..",
            "..#p#pp#phppt#..",
            "..#p#pp#phppt#..",
            ".#tpppppphht#...",
            ".#pppppppppt#...",
            "..#hhhhhhppt#...",
            ".#hhppphhhpt#...",
            "..#tttttttt#....",
            "......##pppp##........",
            "....##gg#pp#gg###.....",
            "...#ggggg##gggggg#....",
            "..#llggglgggggggll#...",
            "..#ggggglggggggggg#...",
            ".#gggggglggllllgggg#..",
            ".#gggggglggddddgggg#..",
            "#lgggggglggddddgggg#..",
            "#lgggggglgggggg####...",
            "#lgggggglgggggg#ppp#..",
            "#ggggggglgggggd#ppp#..",
            "#ggggggglggggdd#ppt#..",
            ".#ddddddddddddd#tt#...",
            "..#######yy#######....",
            "...#bbbbbyybbbbb#.....",
            "....############......",
            "....#ccccnncccc#......",
            "....#ccccnncccc#......",
            "....#cccnnncccn#......",
            "....#cccn##cccn#......",
            "....#cccn##cccn#......",
            "....#nnnn##nnnn#......",
            "...#############......",
            "..#bbbyy##bbbyy#......",
            ".#bbbbbb#bbbbbb#......",
            ".#bbbbbb#bbbbbb#......",
            ".###############......"
        };
        String paleta="#haptgldbycn";
        int[] cores={0x201722,0x4a2c24,0x805035,0xffb474,0xbc6644,0x548346,0x9fba55,0x2c5336,0x66361f,0xffc657,0x416584,0x2b374e};
        var arte=new BufferedImage(22,41,BufferedImage.TYPE_INT_ARGB);

        for(int y=0;y<linhas.length;y++)for(int x=0;x<linhas[y].length();x++){
            int i=paleta.indexOf(linhas[y].charAt(x));
            if(i>=0)arte.setRGB(x+(y<14?3:0),y,0xff000000|cores[i]);
        }
        return arte;
    }

    public static void nico(Graphics g,int x,int piso){
        int dy=System.nanoTime()/750000000L%2==0?0:2;
        g.drawImage(NICO,x-20,piso-80+dy,x+24,piso-24,0,0,22,28,null);
        g.drawImage(NICO,x-20,piso-24,x+24,piso+2,0,28,22,41,null);
    }

    public static void cabecaFerreiro(Graphics g,int x,int y) {
        g.drawImage(NPC,x,y,x+32,y+34,0,0,16,17,null);
        g.setColor(new Color(0x342022));
        g.fillRect(x+8,y+16,24,6);
        g.setColor(new Color(0xeaa346));
        g.fillRect(x+10,y+16,8,4);
        g.fillRect(x+22,y+16,8,4);
        g.setColor(new Color(0x532d25));
        g.fillRect(x+10,y+26,20,6);
        g.fillRect(x+14,y+32,12,4);
    }

    public static void marcador(Graphics g,int x,int y,int tamanho) {
        g.drawImage(NPC,x-tamanho/2,y-tamanho,x-tamanho/2+tamanho,y,0,0,16,17,null);
    }

    public static void personagem(Graphics g, int x, int piso) {
        long t=System.nanoTime()/1_000_000L;
        int dy=t%1640<820 ? 0 : 2;
        g.drawImage(NPC,x-16,piso-28,x+16,piso,0,27,16,41,null);
        g.drawImage(NPC,x-16,piso-48+dy,x+16,piso-28,0,17,16,27,null);
        g.drawImage(NPC,x-16,piso-82+dy,x+16,piso-48+dy,0,0,16,17,null);
        if(t%3360<125){
            g.setColor(new Color(0xe89880));
            for(int olho:new int[]{2,8}) g.fillRect(x+olho,piso-64+dy,2,8);
            g.setColor(new Color(0x3f0900));
            for(int olho:new int[]{2,8}) g.fillRect(x+olho,piso-58+dy,2,2);
        }
    }

    public static void conversa(Graphics g,int x,int y) {
        y+=(int)Math.round(2*Math.sin(System.nanoTime()/180000000.0));
        g.setColor(MenuMissoes.TINTA);
        g.fillRoundRect(x-15,y-10,30,19,7,7);
        g.fillPolygon(new int[]{x-5,x-5,x+3},new int[]{y+6,y+14,y+6},3);
        g.setColor(Color.WHITE);
        g.fillRoundRect(x-13,y-8,26,15,5,5);
        g.fillPolygon(new int[]{x-3,x-3,x+2},new int[]{y+5,y+10,y+5},3);
        g.setColor(MenuMissoes.TINTA);
        for(int i=-1;i<=1;i++)g.fillRect(x-1+i*6,y-2,3,3);
    }

    private static final java.util.regex.Pattern DESTAQUE=java.util.regex.Pattern.compile(
        "(?iu)machado|serrote|marreta|picareta|pederneira|enxada|madeira|troncos?|árvores?|longarina|pedras?|fornalha|livros?|projetos?|missão|recompensa|vilarejo|lixo|minérios?|ferro|carvão|gravetos|galpão|baú|[0-9]+");

    private static void texto(Graphics g,String frase,int visiveis,int x,int y) {
        var normal=new Font(Font.SANS_SERIF,Font.PLAIN,13);
        var forte=normal.deriveFont(Font.BOLD);
        int px=x, inicio=0;
        while(inicio<visiveis && inicio<frase.length()){
            int fim=frase.indexOf(' ',inicio);
            fim=fim<0?frase.length():fim+1;
            String palavra=frase.substring(inicio,fim);
            g.setFont(DESTAQUE.matcher(palavra).find()?forte:normal);
            int largura=g.getFontMetrics().stringWidth(palavra);
            if(px+largura>x+310){ px=x; y+=16; }
            g.drawString(frase.substring(inicio,Math.min(fim,visiveis)),px,y);
            px+=largura;
            inicio=fim;
        }
    }

    private static final int[] INTERROGACAO = {14,17,17,2,4,4,0,4};
    public static void desenharInterrogacao(Graphics g,int x,int y) {
        double pulso=(1+Math.sin(System.nanoTime()/210_000_000.0))/2;
        int raio=10+(int)(pulso*4);
        g.setColor(new Color(255,213,52,70+(int)(pulso*65)));
        g.fillOval(x-raio,y-raio,2*raio,2*raio);
        for(int margem=1;margem>=0;margem--) {
            g.setColor(margem==1 ? MenuMissoes.TINTA : new Color(255,225+(int)(30*pulso),55+(int)(160*pulso)));
            for(int linha=0;linha<INTERROGACAO.length;linha++)
                for(int col=0;col<5;col++)
                    if ((INTERROGACAO[linha] & (16>>col))!=0)
                        g.fillRect(x-5+2*col-margem,y-8+2*linha-margem,2+2*margem,2+2*margem);
        }
    }

    private static int alturaBalao(int total) {
        return total==2 ? 144 : (total>=3?148:108) + (total<=3 ? 0 : 24*((total-1)/2));
    }

    static Rectangle areaOpcao(int i,int total) {
        int x=main.Game.CANVASWIDTH/2-174;
        int y=(main.Game.CANVASHEIGHT-alturaBalao(total))/2+(total==2 ? 96 : total>=3 ? 100 : 60);
        if(total==2) return new Rectangle(x+30+i*146,y,142,22);
        if(total==3) return new Rectangle(x+i*117,y,113,22);
        return new Rectangle(x+i%2*176,y+i/2*24,172,22);
    }

    private static void desenharOpcoes(Graphics g,JornadaLenhador jornada) {
        var opcoes=jornada.opcoes();
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));
        for(int i=0;i<opcoes.size();i++) {
            var r=areaOpcao(i,opcoes.size());
            boolean foco=i==jornada.selecionada();
            g.setColor(MenuMissoes.TINTA);
            g.fillRoundRect(r.x,r.y,r.width,r.height,6,6);
            g.setColor(foco ? new Color(0xffdf83) : new Color(0xfba368));
            g.fillRect(r.x+2,r.y+2,r.width-4,r.height-5);
            if (foco) MenuMissoes.desenharSeta(g,r.x+7,r.y+10);
            String nome=opcoes.get(i).nome();
            g.setColor(MenuMissoes.TINTA);
            var icone=opcoes.get(i).icone();
            if(icone!=null) MenuMissoes.desenharImagem(g,icone,r.x+19,r.y+2,18,17);
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));
            int margem=icone==null?18:42;
            if(g.getFontMetrics().stringWidth(nome)>r.width-margem-5)g.setFont(g.getFont().deriveFont(10f));
            int textoX=icone==null ? Math.max(margem,(r.width-g.getFontMetrics().stringWidth(nome))/2) : margem;
            g.drawString(nome,r.x+textoX,r.y+14);
        }
    }

    public static void desenhar(Graphics g, int cabecaX, int cabecaY, boolean perto, Player jogador, JornadaLenhador jornada) {
        if(jogador.celebrandoPremio() || jornada.premioPendente() && !jornada.falando())return;
        if (jornada.menu()!=null) return;
        if (!jornada.falando() && (!perto || jornada.resposta().isEmpty())) {
            if (perto) conversa(g,cabecaX,cabecaY-16);
            return;
        }
        var d=g.create();
        try {
            int quadro=jornada.quadroBalao();
            if(jornada.cenaDaCarroca()){
                d.setColor(new Color(0x161118));
                int faixa=quadro*9;
                d.fillRect(0,0,main.Game.CANVASWIDTH,faixa);
                d.fillRect(0,main.Game.CANVASHEIGHT-faixa,main.Game.CANVASWIDTH,faixa);
            }
            int largura=368*quadro/3, altura=alturaBalao(jornada.opcoes().size())*quadro/3;
            int x=(main.Game.CANVASWIDTH-largura)/2;
            int y=(main.Game.CANVASHEIGHT-altura)/2;
            int baseBalao=y+altura-16*quadro/3;
            d.drawImage(FALA,x,y,x+largura,baseBalao,0,0,368,48,null);
            d.drawImage(FALA,main.Game.CANVASWIDTH/2-4,baseBalao,main.Game.CANVASWIDTH/2+4,
                    y+altura,0,48,8,56,null);
            if (quadro<3) return;
            d.setColor(MenuMissoes.TINTA);
            d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,13));
            d.drawString(jornada.nomeInterlocutor(),x+14,y+21);
            for(int i=14;i<352;i+=7) d.fillRect(x+i,y+27,4,1);
            d.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));
            String fala=input.Dicas.texto(jornada.resposta());
            int visiveis=jornada.letrasVisiveis();
            texto(d,fala,visiveis>=jornada.resposta().length()?fala.length():Math.min(fala.length(),visiveis),x+14,y+44);
            desenharOpcoes(d,jornada);
            if (jornada.falando()) {
                int px=x+335, py=y+(jornada.opcoes().isEmpty()?66:35)-jornada.saltoBotao();
                TeclasMenu.tecla(d,px,py,20,20,"J");
            }
        } finally { d.dispose(); }
    }
}
