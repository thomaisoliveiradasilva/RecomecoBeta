package objetos.arvores;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import objetos.Objeto;

// BASE FIXA DA ARVORE: CINCO GOLPES DE MACHADO OU SERROTE, SEM PODER SER CARREGADA.
public class Toco extends Objeto {
    private int golpes;
    private boolean serrado;

    public TipoItem recurso() { return serrado ? TipoItem.MADEIRA : TipoItem.MADEIRA_FINA; }

    public Toco(int x, int y, BufferedImage sprite) {
        super(x, y, (int) (sprite.getWidth() * Game.WORLD_SCALE),
                (int) (sprite.getHeight() * Game.WORLD_SCALE), sprite);
        configurarHitbox(0, 0, width, height);
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return !estaDestruido() && ferramenta != null && (ferramenta.getTipo() == TipoItem.MACHADO || ferramenta.getTipo() == TipoItem.SERROTE);
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
    	
        if (!podeReceberGolpe(ferramenta)) return false;
        // CONTA GOLPES, NAO DANO: EXIGE CINCO ACERTOS MESMO COM MACHADO DE NIVEL MAIOR.
        golpes++;
        iniciarTremor();
        audios.Audio.tocarImpactoFerramenta(ferramenta.getTipo());
        
        if (golpes == 5) {
            serrado = ferramenta.getTipo() == TipoItem.SERROTE;
            audios.Audio.tocarMadeiraQuebrando();
        }
        
        return true;
    }

    @Override public boolean estaDestruido() { return golpes >= 5; }
    @Override public void render(Graphics g) { if (!estaDestruido()) super.render(g); }


    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);

        d.inteiro(c + ".golpes", golpes);

    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);

        golpes = d.intervalo(c + ".golpes", 0, 5);

    }

}
