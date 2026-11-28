package objetos;
import java.awt.Point;
import java.awt.Rectangle;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;

/** Tocha apoiada no chão; não é um obstáculo e não consome combustível. */
public final class Tocha extends Objeto {
    private boolean recolhivel;
    private boolean acesa = true;
    private int tempoAnimacao;
    private static final int TICKS_POR_FRAME=6;
    public Tocha(int x,int y) {
        super(x,y,(int)(16*Game.WORLD_SCALE),(int)(16*Game.WORLD_SCALE),graficos.ArteTocha.IMAGEM);
    }
    @Override public void tick() {
        super.tick();
        if(estaAcesa())tempoAnimacao=(tempoAnimacao+1)%(graficos.ArteTocha.TOTAL_FRAMES*TICKS_POR_FRAME);
    }
    public boolean estaAcesa() { return acesa && !recolhivel; }
    public void apagar() { acesa = false; }
    public void acender() { acesa = true; }

    public Point getCentroChama() {
        return new Point(getX() + getWidth() / 2, getY() + getHeight() - (int) (27 * Game.WORLD_SCALE));
    }

    public Rectangle getAreaChama() {
        Point centro = getCentroChama();
        return new Rectangle(centro.x - 5, centro.y - 5, 10, 10);
    }
    @Override public void render(java.awt.Graphics g) {
        if(recolhivel)return;
        // Preserva a base e as posições das tochas já salvas; a nova arte tem o dobro da altura.
        int altura=(int)(32*Game.WORLD_SCALE);
        g.drawImage(acesa ? graficos.ArteTocha.getFrame(tempoAnimacao/TICKS_POR_FRAME) : graficos.ArteTocha.SEM_CHAMA,
                getX(),getY()+getHeight()-altura,getWidth(),altura,null);
    }
    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return !recolhivel && ferramenta!=null && ferramenta.getTipo().podeEquiparNaLateral()
                && ferramenta.getTipo()!=TipoItem.PEDERNEIRA;
    }
    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if(!podeReceberGolpe(ferramenta))return false;
        recolhivel=true;audios.Audio.tocarMadeiraQuebrando();return true;
    }
    @Override public boolean estaDestruido() { return recolhivel; }

    @Override public void salvarEstado(save.DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.logico(chave + ".acesa", acesa);
    }

    @Override public void carregarEstado(save.DadosSave dados, String chave, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        acesa = !dados.contem(chave + ".acesa") || dados.logico(chave + ".acesa");
    }
}
