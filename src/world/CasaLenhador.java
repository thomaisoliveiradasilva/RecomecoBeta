package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import entidades.Player;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;

final class CasaLenhador extends CasaInterior {
    private final BufferedImage oficina = new BufferedImage(LARGURA, ALTURA, BufferedImage.TYPE_INT_ARGB);

    CasaLenhador(Player jogador, Hotbar hotbar, Scene vila) {
        super(jogador, hotbar, vila);
        lareira=new Lareira(1,222,PISO_Y);
        var g = oficina.createGraphics();
        try {
            super.desenharFundo(g);
            // A decoração pertence ao fundo, sem criar itens coletáveis ou liberar receitas.
            g.scale(2,2);
            viga(g,16,114,336,7);
            for (int x : new int[]{148,276}) viga(g,x,16,9,176);
            viga(g,162,151,101,5);
            viga(g,290,150,56,5);
            for (int x : new int[]{76,262,314}) {
                g.setColor(new Color(0x241920));
                g.fillRect(x,120,2,11);
                g.drawImage(TipoItem.LAMPIAO.getSpriteColetavel(),x-7,128,16,16,null);
            }
            int x=176;
            for (var tipo : new TipoItem[]{TipoItem.SERROTE,TipoItem.MACHADO,TipoItem.MARRETA}) {
                g.drawImage(new ItemStack(tipo,1).getIcone(),x,134,16,16,null);
                x+=27;
            }
            g.drawImage(construcao.MesaMarceneiro.getPrevia(),188,160,48,32,null);
            for(int fila=0;fila<3;fila++)
                for(int i=0;i<4-fila;i++)
                    g.drawImage(TipoItem.LENHA.getSpriteColetavel(),288+14*i+7*fila,180-6*fila,16,16,null);
        } finally { g.dispose(); }
    }

    private static void viga(Graphics g,int x,int y,int w,int h) {
        g.setColor(new Color(0x23131a));
        g.fillRect(x,y,w,h);
        g.setColor(new Color(0x884126));
        g.fillRect(x+1,y+1,w-2,h-2);
        g.setColor(new Color(0xc37948));
        g.fillRect(x+1,y+1,w>h?w-2:1,w>h?1:h-2);
    }

    @Override protected void desenharFundo(Graphics g) {
        g.drawImage(oficina,0,0,null);
        lareira.desenhar(g);
    }
}
