package construcao;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import main.Game;
import inventario.ItemStack;
import items.TipoItem;

/** Entrada do subsolo; usa a mesma construção, edição e persistência das portas. */
public final class Alcapao extends PortaInterior {
    public static final int RECEITA_CONSTRUTOR = 12;
    public static final int LARGURA = (int)(48 * Game.WORLD_SCALE);
    public static final int ALTURA = (int)(16 * Game.WORLD_SCALE);
    public static final int ESCADAS_NECESSARIAS = 2;
    private static final graficos.Spritsheet FOLHA = new graficos.Spritsheet("/res/items/TODOS OS ITENS-.png");
    private static final BufferedImage PROJETO = recortar(512);
    private static final BufferedImage PRONTO = recortar(528);
    private static final BufferedImage ICONE = new graficos.Spritsheet("/res/icones/todos os icones do menu .png").getSprite(96,16,16,16);
    private int escadasRecebidas;
    private int gravetosNasEscadas;
   
    
    public Alcapao(int x,int y) {
        super(x,y);width=LARGURA;height=ALTURA;ajustarColisao();
    }
    
    private static BufferedImage recortar(int y) {
        // Preserva o recorte informado mesmo em versões da folha com a borda inferior menor.
        var imagem=new BufferedImage(48,16,BufferedImage.TYPE_INT_ARGB);var g=imagem.createGraphics();
        g.drawImage(FOLHA.spritsheet,-80,-y,null);g.dispose();return imagem;
    }
    @Override protected void ajustarColisao() { configurarHitbox(0,0,LARGURA,ALTURA); }
    @Override protected int larguraPorta() { return LARGURA; }
    @Override protected int alturaPorta() { return ALTURA; }
    @Override protected java.awt.Rectangle getAreaVisualDesmontagem() { return getHitbox(); }
    public static BufferedImage getPrevia() { return PRONTO; }
    public static BufferedImage getIcone() { return ICONE; }

    public boolean receberEscada(Escada escada) {
        return escada != null && escada.estaPronta()
                && receberEscadaPronta(escada.custoMaterial(TipoItem.MADEIRA_FINA, Escada.MATERIAL_NECESSARIO));
    }

    public boolean receberEscadaDaHotbar() {
        return receberEscadaPronta(Escada.MATERIAL_NECESSARIO);
    }

    private boolean receberEscadaPronta(int gravetos) {
        if (estaPronta() || estaMarcadoParaDesmontar() || escadasRecebidas >= ESCADAS_NECESSARIAS) return false;
        escadasRecebidas++;
        gravetosNasEscadas += gravetos;
        audios.Audio.tocarConfirmarMaterial();
        return true;
    }

    public int getGravetosNasEscadas() { return gravetosNasEscadas; }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return escadasRecebidas == ESCADAS_NECESSARIAS && super.podeReceberGolpe(ferramenta);
    }

    @Override public void renderIndicador(Graphics g) {
        if (!estaPronta() && getQuantidadeFaltante(TipoItem.MADEIRA) == 0 && escadasRecebidas < ESCADAS_NECESSARIAS) {
            renderIndicador(g, Escada.getPrevia(), escadasRecebidas + "/" + ESCADAS_NECESSARIAS);
        } else {
            super.renderIndicador(g);
        }
    }

    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);
        d.inteiro(c + ".escadasRecebidas", escadasRecebidas);
        d.inteiro(c + ".gravetosNasEscadas", gravetosNasEscadas);
    }

    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);
        escadasRecebidas = d.contem(c + ".escadasRecebidas")
                ? d.intervalo(c + ".escadasRecebidas", 0, ESCADAS_NECESSARIAS)
                : d.inteiro(c + ".golpesRecebidos") > 0 ? ESCADAS_NECESSARIAS : 0;
        gravetosNasEscadas = d.contem(c + ".gravetosNasEscadas")
                ? d.intervalo(c + ".gravetosNasEscadas", 0, escadasRecebidas * Escada.MATERIAL_NECESSARIO) : 0;
        if (d.inteiro(c + ".golpesRecebidos") > 0 && escadasRecebidas != ESCADAS_NECESSARIAS)
            throw new IllegalArgumentException("Alçapão sem as escadas necessárias.");
    }
    @Override protected world.CasaInterior criarInterior(entidades.Player p,inventario.Hotbar barra,world.Scene origem) {
        return new world.Subsolo(p,barra,origem,this);
    }
    @Override public void render(Graphics g) {
        BufferedImage imagem=estaPronta()?PRONTO:PROJETO;
        // O recorte pronto termina na borda da folha e tem linhas transparentes abaixo da arte.
        // Alinha a base visível, e não a borda transparente do recorte, ao piso da colisão.
        int ultimaLinha=imagem.getHeight()-1;
        while(ultimaLinha>=0) {
            boolean visivel=false;
            for(int x=0;x<imagem.getWidth();x++)if((imagem.getRGB(x,ultimaLinha)>>>24)!=0){visivel=true;break;}
            if(visivel)break;
            ultimaLinha--;
        }
        int ajusteY=(int)((imagem.getHeight()-1-ultimaLinha)*Game.WORLD_SCALE);
        g.drawImage(imagem,getX()+getDeslocamentoTremor(),getY()+ajusteY,LARGURA,ALTURA,null);
    }
}
