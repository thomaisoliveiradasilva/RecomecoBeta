package objetos;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import main.Game;
import inventario.ItemStack;

// BAMBU
public class Bambu extends Objeto {
    // Tempos de "derrubando banbu.aseprite" com 50% a mais nos três quadros inclinados.
    private static final int[] DURACOES_MS = {100,50,50,50,50,100,100,100,100,100,
            100,100,100,100,60,45,45,40,100,500};
    private static final BufferedImage[] QUADROS = carregarQueda();
    // Ponta e inclinação do caule em cada quadro da queda.
    private record Ponta(int x, int y, int graus) {}
    private static final Ponta RETA = new Ponta(56,80,0);
    private static final Ponta[] PONTAS = {
        RETA,RETA,RETA,RETA,RETA,RETA,new Ponta(55,80,0),RETA,RETA,RETA,
        new Ponta(58,90,0),new Ponta(58,97,0),new Ponta(58,96,0),new Ponta(58,97,0),
        new Ponta(69,99,15),new Ponta(87,104,38),new Ponta(100,120,63),
        new Ponta(105,140,90),new Ponta(105,139,90),new Ponta(105,140,90)
    };
    private static final BufferedImage EXTENSAO = criarExtensao();

    private static BufferedImage criarExtensao() {
        // Repete os gomos originais sem esticar a arte.
        var caule = new BufferedImage(8, 320, BufferedImage.TYPE_INT_ARGB);
        var g = caule.createGraphics();
        try {
            for (int y=0; y<caule.getHeight(); y+=16)
                g.drawImage(QUADROS[0],0,y,8,y+16,52,80,60,96,null);
        } finally { g.dispose(); }
        return caule;
    }

    private static final int DURACAO = java.util.Arrays.stream(DURACOES_MS).sum();
    private boolean esquerda;

    private static BufferedImage[] carregarQueda() {
        var folha = new graficos.Spritsheet("/res/arvores/queda-bambu.png");
        var quadros = new BufferedImage[DURACOES_MS.length];
        for(int i=0;i<quadros.length;i++)
            quadros[i]=folha.getSprite(i%5*160, i/5*160,160,160);
        return quadros;
    }

    @Override protected int duracaoQuebra() {
        return (DURACAO * engine.GameLoop.FREQUENCIA + 999) / 1000;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta, int multiplicador) {
        boolean acertou=super.receberGolpe(ferramenta,multiplicador);
        if (acertou && estaQuebrando() && Game.player!=null)
            esquerda=Game.player.getHitbox().getCenterX()>getHitbox().getCenterX();
        return acertou;
    }

    @Override public void render(Graphics g) {
        if (estaDestruido()) return;
        int ms=tempoQuebra()*1000/engine.GameLoop.FREQUENCIA;
        int i=0;
        while (i<QUADROS.length-1 && ms>=DURACOES_MS[i]) ms-=DURACOES_MS[i++];
        var corpo=getHitbox();
        int centro=(int)corpo.getCenterX()+(estaQuebrando()?0:getDeslocamentoTremor());
        int piso=corpo.y+corpo.height;
        // A base do caule fica em (56,144) nos dois sentidos.
        int escala=(int)Game.WORLD_SCALE;
        int passo=esquerda?-escala:escala;
        var ponta=PONTAS[i];
        var caule=(java.awt.Graphics2D)g.create();
        try {
            caule.translate(centro+(ponta.x()-56)*passo,piso+(ponta.y()-144)*escala);
            caule.scale(passo,escala);
            caule.rotate(Math.toRadians(ponta.graus()));
            caule.drawImage(EXTENSAO,-4,-EXTENSAO.getHeight(),null);
        } finally { caule.dispose(); }
        g.drawImage(QUADROS[i],centro-56*passo,piso-144*escala,160*passo,160*escala,null);
    }

    @Override public void salvarEstado(save.DadosSave d,String c) {
        super.salvarEstado(d,c);
        d.logico(c+".quedaEsquerda",esquerda);
    }

    @Override public void carregarEstado(save.DadosSave d,String c,world.Scene cena,save.ContextoMundo contexto) {
        super.carregarEstado(d,c,cena,contexto);
        esquerda=d.contem(c+".quedaEsquerda") && d.logico(c+".quedaEsquerda");
    }

	public Bambu(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DE HITBOX
		configurarHitbox(7, 320, 17, 32*3);
		configurarDestruicao(Material.MADEIRA, 15, 1, -1, -1);
		
	}

}
