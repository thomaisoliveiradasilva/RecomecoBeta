package inventario;

import java.awt.*;
import java.util.ArrayList;
import main.Game;

/** Coordenadas locais ao menu, com margem para o último slot da barra. */
final class BalaoItem {
    private BalaoItem(){}
    static void desenhar(Graphics g, Rectangle slot, ItemStack item, String descricao,
                         String preco, int origemX, int origemY) {
        Graphics d=g.create();
        try{
            var fonte=new Font(Font.SANS_SERIF,Font.PLAIN,10);
            var negrito=fonte.deriveFont(Font.BOLD);
            int largura=Math.clamp(d.getFontMetrics(negrito).stringWidth(item.getNome())+20,148,210);
            var linhas=new ArrayList<String>();
            if(descricao.contains("????"))descricao="Ainda não estudado.";
            for(String trecho:new String[]{item.getNome(),descricao}){
                d.setFont(linhas.isEmpty()?negrito:fonte);
                var medidas=d.getFontMetrics();
                String linha="";
                for(String palavra:trecho.split(" ")){
                    String tentativa=linha.isEmpty()?palavra:linha+" "+palavra;
                    if(!linha.isEmpty() && medidas.stringWidth(tentativa)>largura-18){
                        linhas.add(linha);
                        linha=palavra;
                    }else linha=tentativa;
                }
                linhas.add(linha);
            }
            int altura=18+12*linhas.size()+(preco==null?0:19);
            int x=slot.x+slot.width+2, y=slot.y+slot.height+2;
            if(x+largura+origemX>Game.CANVASWIDTH-5)x=slot.x-largura-2;
            y=Math.min(y,Game.CANVASHEIGHT-altura-origemY-6);
            d.setColor(new Color(0,0,0,95));
            d.fillRect(x+3,y+4,largura,altura);
            d.setColor(new Color(0x451d20));d.fillRect(x,y,largura,altura);
            d.setColor(new Color(0xac5033));d.fillRect(x+2,y+2,largura-4,altura-4);
            d.setColor(new Color(0xffac68));d.fillRect(x+4,y+4,largura-8,altura-8);
            d.setColor(new Color(0xffda8a));d.fillRect(x+4,y+4,largura-8,2);
            d.setColor(new Color(0x512420));
            for(int i=0;i<linhas.size();i++){
                d.setFont(i==0?negrito:fonte);
                d.drawString(linhas.get(i),x+9,y+16+i*12+(i>0?4:0));
            }
            d.drawLine(x+9,y+19,x+largura-10,y+19);
            if(preco!=null){
                d.setColor(new Color(0x563322));d.fillRect(x+5,y+altura-22,largura-10,17);
                d.setColor(new Color(0xd48223));d.fillOval(x+10,y+altura-19,10,11);
                d.setColor(new Color(0xffdf63));d.fillOval(x+11,y+altura-19,8,9);
                d.setFont(negrito);
                d.drawString(preco,x+26,y+altura-10);
            }
        }finally{d.dispose();}
    }
}
