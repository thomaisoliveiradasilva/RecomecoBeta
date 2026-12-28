package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.util.regex.Pattern;

final class TeclasMenu {
    private static final Pattern TECLA = Pattern.compile("(?<![\\p{L}0-9])(?:[WASDIJUKYBMOQ]|Start|Back|LB|RB|LT|RT|RS|D-pad|Tab|Esc|Enter|Space|Backspace|Setas|[↑↓←→])(?![\\p{L}0-9])");
    private static final Font FONTE = new Font("SansSerif",Font.BOLD,9);
    static void base(Graphics g,int x,int y,int w,int h) {
        g.setColor(new Color(0x252331));
        g.fillRect(x+1,y,w-2,h);
        g.fillRect(x,y+1,w,h-2);
        g.setColor(new Color(0xb7b8c2));
        g.fillRect(x+1,y+1,w-2,h-2);
        g.setColor(Color.WHITE);
        g.fillRect(x+1,y+1,w-2,h-4);
        g.setColor(new Color(0x858594));
        g.fillPolygon(new int[]{x+w-1,x+w-1,x+w-5},new int[]{y+h-5,y+h-1,y+h-1},3);
        g.setColor(Color.BLACK);
    }
    static void tecla(Graphics g,int x,int y,int w,int h,String letra){
        if(input.Dicas.xbox()){
            letra=input.Dicas.botao(letra);
            g.setColor(new Color(0x161821));
            g.fillRoundRect(x,y,w,h,h,h);
            g.setColor(switch(letra){
                case "A" -> new Color(0x80df49);
                case "B" -> new Color(0xff645b);
                case "X" -> new Color(0x59baff);
                case "Y" -> new Color(0xffda53);
                default -> Color.WHITE;
            });
        } else base(g,x,y,w,h);
        g.setFont(h>15?FONTE.deriveFont(12f):FONTE);
        g.drawString(letra,x+(w-g.getFontMetrics().stringWidth(letra))/2,y+(h+g.getFontMetrics().getAscent())/2-2);
    }
    private TeclasMenu() {}

    static void linha(Graphics g,String texto,int x,int base) {
        var d=g.create();
        try {
            var fonte=g.getFont();
            var cor=g.getColor();
            texto=input.Dicas.texto(texto);
            var m=TECLA.matcher(texto);
            int inicio=0;
            while(m.find()) {
                String trecho=texto.substring(inicio,m.start());
                d.drawString(trecho,x,base);
                x+=d.getFontMetrics().stringWidth(trecho);
                d.setFont(FONTE);
                int w=d.getFontMetrics().stringWidth(m.group());
                int largura=Math.max(13,w+6);
                tecla(d,x,base-10,largura,14,m.group());
                d.setFont(fonte);
                d.setColor(cor);
                x+=largura+1;
                inicio=m.end();
            }
            d.drawString(texto.substring(inicio),x,base);
        } finally { d.dispose(); }
    }
}
