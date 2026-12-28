package inventario;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import graficos.BrilhoPremio;
import items.TipoItem;

final class EstanteProjetos {
    private static final Missao[] LIVROS = Arrays.stream(Missao.values())
            .filter(m -> m.ferramenta == null).toArray(Missao[]::new);
    private final BufferedImage livro = TipoItem.PROJETO_LENHADOR.getSprite();
    private final BufferedImage sombra = ConstructionGrid.silhueta(livro);
    private int indice;
    private int chegada;
    boolean foco;

    private Rectangle slot(int i) {
        return new Rectangle(409 + i%3*41, 57 + i/3*39, 35, 34);
    }

    void receber(Missao projeto) {
        indice = Arrays.asList(LIVROS).indexOf(projeto);
        foco = true;
        chegada = 1;
    }

    void tick() {
        if (chegada>0 && ++chegada>72) chegada=0;
    }

    void fechar() { foco=false; chegada=0; }

    boolean clicar(int x,int y) {
        if (chegada>0 && chegada<36) return true;
        for(int i=0;i<LIVROS.length;i++) {
            if(slot(i).contains(x,y)) {
                indice=i;
                foco=true;
                audios.Audio.tocarDirecional();
                return true;
            }
        }
        foco=false;
        return false;
    }

    void tecla(int tecla) {
        if(chegada>0 && chegada<36) return;
        int anterior=indice;
        switch(tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> {
                if(indice%3==0) foco=false;
                else indice--;
            }
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> { if(indice%3<2 && indice+1<LIVROS.length) indice++; }
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> { if(indice+3<LIVROS.length) indice+=3; }
            case KeyEvent.VK_W, KeyEvent.VK_UP -> { if(indice>=3) indice-=3; }
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE -> foco=false;
        }
        if(anterior!=indice || !foco) { chegada=0; audios.Audio.tocarDirecional(); }
    }

    private void texto(Graphics g,String s,int y,int tamanho) {
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,tamanho));
        g.setColor(new Color(0x52281d));
        g.drawString(s,467-g.getFontMetrics().stringWidth(s)/2,y);
    }

    void render(Graphics g,Inventory inv) {
        var jornada=inv.jornada();
        int faltam=0;
        texto(g,"Projetos do lenhador",37,11);
        for(int i=0;i<LIVROS.length;i++) {
            Rectangle r=slot(i);
            boolean lido=jornada.concluiu(LIVROS[i]);
            if(!lido) faltam++;
            boolean aceso=lido && !(i==indice && chegada>0 && chegada<36);
            g.setColor(new Color(0x683722));
            g.fillRoundRect(r.x,r.y,r.width,r.height,5,5);
            g.setColor(new Color(aceso?0xffd187:0xbf7145));
            g.fillRect(r.x+2,r.y+2,31,30);
            if(i==indice && chegada>=36) BrilhoPremio.desenhar(g,r.x+17,r.y+17,20);
            g.drawImage(aceso?livro:sombra,r.x+4,r.y+4,25,25,null);
            if(aceso) {
                var icone=main.Game.inventoryMenuAtivo.iconeProjeto(LIVROS[i]);
                g.drawImage(icone,r.x+18,r.y+17,15,15,null);
            }
        }
        texto(g,"Por ler  "+faltam+" / "+LIVROS.length,50,9);
        Rectangle r=slot(indice);
        if(foco) graficos.SeletorAnimado.desenhar(g,r,Color.YELLOW);
        texto(g,LIVROS[indice].premio,184,9);
        texto(g,jornada.concluiu(LIVROS[indice])?"Aprendido":jornada.faltaLer(LIVROS[indice])?"Pronto para ler":"Ainda bloqueado",197,9);
        if(chegada>0 && chegada<36) cometa(g,224,105,r.x+17,r.y+17,chegada);
    }

    static void cometa(Graphics g,int x,int y,int dx,int dy,int tempo) {
        for(int i=12;i>=0;i--) {
            double t=Math.max(0,tempo-i)/36.0;
            int a=(int)Math.round(x+(dx-x)*t);
            int b=(int)Math.round(y+(dy-y)*t-44*Math.sin(Math.PI*t));
            int raio=4-i/4;
            g.setColor(new Color(255,203,54,230-i*17));
            g.fillOval(a-raio,b-raio,2*raio,2*raio);
            if(i==0) {
                BrilhoPremio.desenhar(g,a,b,12);
                g.setColor(Color.WHITE);
                g.fillRect(a-6,b-1,13,3);
                g.fillRect(a-1,b-6,3,13);
            }
        }
    }
}
