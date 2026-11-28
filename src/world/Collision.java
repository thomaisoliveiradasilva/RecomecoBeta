package world;

import java.awt.Rectangle;

import entidades.Entity;
import entidades.Player;
import plataformas.Plataforma;

public class Collision {

    // COLISÃO DA ENTIDADE COM UMA PLATAFORMA
    public static void plataforma(Entity entidade, Plataforma plataforma) {
        plataforma(entidade, plataforma, null);
    }

    public static void plataforma(Entity entidade, Plataforma plataforma, Rectangle corpoAntes) {
        if (plataforma instanceof plataformas.PlataformaAndar andar) {
            colidirAndar(entidade, andar, corpoAntes);
            return;
        }
if (entidade instanceof entidades.Player jogador && jogador.estaNaEscada())
    return;


        Rectangle hitbox = entidade.getHitbox();

        int plataformaX = plataforma.getX();
        int plataformaY = plataforma.getY();
        int plataformaLargura = plataforma.getWidth();
        int plataformaAltura = plataforma.getHeight();

        // VERIFICA SE A ENTIDADE ESTÁ CAINDO
        if (entidade.getVy() < 0) {
            return;
        }

        // VERIFICA COLISÃO HORIZONTAL
        boolean colidiuHorizontalmente =
                hitbox.x < plataformaX + plataformaLargura &&
                hitbox.x + hitbox.width > plataformaX;

        if (!colidiuHorizontalmente) {
            return;
        }

        // VERIFICA SE A PARTE INFERIOR DA HITBOX PASSOU DA PLATAFORMA
        boolean colidiuVerticalmente =
                hitbox.y + hitbox.height >= plataformaY &&
                hitbox.y < plataformaY + plataformaAltura;

        if (!colidiuVerticalmente) {
            return;
        }

        // POSICIONA A ENTIDADE EXATAMENTE SOBRE A PLATAFORMA
        int novaY = plataformaY - entidade.getHitbox().height - (entidade.getHitbox().y - entidade.getY());

        entidade.setY(novaY);

        // PARA A QUEDA
        entidade.vy = 0;
        if (entidade instanceof objetos.Objeto objeto) objeto.confirmarPouso();
        if (entidade instanceof entidades.Player player) player.confirmarApoioPulo();
    }

    private static void colidirAndar(Entity entidade, plataformas.PlataformaAndar andar, Rectangle corpoAntes) {
        Rectangle corpo = entidade instanceof Player jogador && andar.estaNoSubsolo()
                ? jogador.getCorpoParaParede() : entidade.getHitbox();
        Rectangle piso = new Rectangle(andar.getX(), andar.getY(), andar.getWidth(), andar.getHeight());
        int offsetX = corpo.x - entidade.getX();
        int offsetPes = corpo.y - entidade.getY();
        int offsetTopo = entidade instanceof entidades.Player jogador ? jogador.getOffsetTopoColisaoSolida() : offsetPes;
        double topo = entidade.getYPreciso() + offsetTopo;
        double base = entidade.getYPreciso() + offsetPes + corpo.height;
        if (corpo.getMaxX() <= piso.x || corpo.x >= piso.getMaxX()
                || base < piso.y || topo >= piso.getMaxY()) return;
        double baseAntes = corpoAntes == null ? base - entidade.getVy() : corpoAntes.getMaxY();
        double topoAntes = baseAntes - (offsetPes + corpo.height - offsetTopo);
        if (corpoAntes != null && baseAntes > piso.y + 1 && topoAntes < piso.getMaxY()) {
            if (corpoAntes.getMaxX() <= piso.x) {
                entidade.setX(piso.x - corpo.width - offsetX);
                return;
            }
            if (corpoAntes.x >= piso.getMaxX()) {
                entidade.setX((int)piso.getMaxX() - offsetX);
                return;
            }
        }
        if (baseAntes <= piso.y + 1 && entidade.getVy() >= 0) {
            apoiarBloco(entidade, piso.y - corpo.height - offsetPes);
            return;
        }
        if (topoAntes >= piso.getMaxY() - 1 && entidade.getVy() < 0) {
            entidade.setY((int)piso.getMaxY() - offsetTopo);
            entidade.vy = 0;
            return;
        }
        // Se a carga já começou sobreposta, resolve pela face mais próxima.
        double esquerda = corpo.getMaxX() - piso.x, direita = piso.getMaxX() - corpo.x;
        double cima = base - piso.y, baixo = piso.getMaxY() - topo;
        double minimo = Math.min(Math.min(esquerda, direita), Math.min(cima, baixo));
        if (minimo == cima) apoiarBloco(entidade, piso.y - corpo.height - offsetPes);
        else if (minimo == baixo) {
            entidade.setY((int)piso.getMaxY() - offsetTopo);
            entidade.vy = 0;
        } else if (minimo == esquerda) entidade.setX(piso.x - corpo.width - offsetX);
        else entidade.setX((int)piso.getMaxX() - offsetX);

    }
    private static void apoiarBloco(Entity entidade, int y) {
        entidade.setY(y);
        entidade.vy = 0;
        if (entidade instanceof entidades.Player jogador) jogador.confirmarApoioPulo();
        if (entidade instanceof objetos.Objeto objeto) objeto.confirmarPouso();
    }

    
 // PERMITE SUBIR POR BAIXO E ATERRISSAR SOBRE O APOIO.
    public static void apoiarPorCima(entidades.Player jogador, Rectangle apoio, double pesAntes) {
// DEIXA SUBIR/DESCER PELOS APOIOS SEM SER REPOSICIONADO A CADA TICK.
if (jogador.estaNaEscada()) return;


    	// PERMITE ATRAVESSAR O APOIO AO PRESSIONAR BAIXO + PULO.
    	if (jogador.deveIgnorarApoio(apoio.y)) {
    	    return;
    	}
    	
        if (jogador.getVy() < 0) {
            return;
        }

        Rectangle corpo = jogador.getHitbox();

        boolean sobreApoio =
                corpo.x < apoio.x + apoio.width
                && corpo.x + corpo.width > apoio.x;

        if (!sobreApoio) {
            return;
        }

        // USA A POSIÇÃO REAL PARA PRESERVAR AS FRAÇÕES DA GRAVIDADE.
        int deslocamentoPes =
                corpo.y - jogador.getY() + corpo.height;

        double pesAgora = jogador.y + deslocamentoPes;

        // SÓ APOIA QUANDO OS PÉS CRUZAM A SUPERFÍCIE DURANTE A QUEDA.
        if (pesAntes > apoio.y || pesAgora < apoio.y) {
            return;
        }

        jogador.setY(apoio.y - deslocamentoPes);
        jogador.vy = 0;
        jogador.confirmarApoioAtravessavel();
        
        
    }
}
