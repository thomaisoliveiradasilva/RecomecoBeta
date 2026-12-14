package world;

import java.awt.Rectangle;
import java.util.List;

import entidades.Entity;
import entidades.Player;
import plataformas.Plataforma;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;

public class Collision {

    private static final int FOLGA_CABECA_SUBSOLO = 6;

    public static int limiteDoSolo(Rectangle antes, Rectangle corpo, List<Plataforma> plataformas) {
        int base = (int) corpo.getMaxY();
        int pisoMaisBaixo = Integer.MIN_VALUE;
        int pisoCruzado = Integer.MAX_VALUE;
        for (Plataforma piso : plataformas) {
            if (piso instanceof plataformas.PlataformaAndar || piso instanceof PlataformaAtravessavel) continue;
            int esquerda = Math.max(corpo.x, piso.getX());
            int direita = Math.min((int) corpo.getMaxX(), piso.getX() + piso.getWidth());
            if (esquerda >= direita) continue;
            int altura = Math.min(piso.alturaEm(esquerda), piso.alturaEm(direita - 1));
            pisoMaisBaixo = Math.max(pisoMaisBaixo, altura);
            if (antes != null && antes.getMaxY() <= altura && base >= altura) {
                pisoCruzado = Math.min(pisoCruzado, altura);
            }
        }
        if (pisoCruzado != Integer.MAX_VALUE) return pisoCruzado;
        return pisoMaisBaixo == Integer.MIN_VALUE ? Integer.MAX_VALUE : pisoMaisBaixo;
    }

    static void corrigirPenetracaoNoSolo(objetos.Objeto objeto, Rectangle antes, List<Plataforma> plataformas) {
        Rectangle corpo = objeto.getHitbox();
        int altura = limiteDoSolo(antes, corpo, plataformas);
        if (corpo.getMaxY() > altura) {
            apoiarBloco(objeto, objeto.getY() + altura - (int) corpo.getMaxY());
        }
    }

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


        Rectangle hitbox = corpoDeColisao(entidade);

        if (plataforma instanceof PlataformaInclinada || plataforma instanceof PlataformaAtravessavel) {
            colidirSuperficie(entidade, plataforma, hitbox, corpoAntes);
            return;
        }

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

    private static void colidirSuperficie(Entity entidade, Plataforma piso, Rectangle corpo, Rectangle antes) {
        if (entidade.getVy() < 0) return;

        int centro = (int) corpo.getCenterX();
        boolean inclinada = piso instanceof PlataformaInclinada;
        if (inclinada ? centro < piso.getX() || centro >= piso.getX() + piso.getWidth()
                : corpo.getMaxX() <= piso.getX() || corpo.x >= piso.getX() + piso.getWidth()) return;

        int altura = piso.alturaEm(centro);
        Player jogadorNaLadeira = entidade instanceof Player jogador && piso instanceof PlataformaInclinada rampa
                && rampa.permiteDescidaEm(altura) ? jogador : null;
        if (jogadorNaLadeira != null && jogadorNaLadeira.deveIgnorarApoio(altura)) return;

        int offsetPes = (int) corpo.getMaxY() - entidade.getY();
        double pes = entidade.getYPreciso() + offsetPes;
        double pesAntes = antes == null ? pes - entidade.getVy() : antes.getMaxY();

        if (piso instanceof PlataformaAtravessavel && entidade instanceof Player jogador) {
            apoiarPorCima(jogador, new Rectangle(piso.getX(), altura, piso.getWidth(), 1), pesAntes);
            return;
        }

        // Quem já estava apoiado acompanha a subida ou a descida com o movimento horizontal.
        boolean acompanhando = inclinada && antes != null
                && Math.abs(pesAntes - piso.alturaEm((int) antes.getCenterX())) <= 1;
        if (acompanhando || (pesAntes <= altura && pes >= altura)) {
            if (jogadorNaLadeira != null) {
                jogadorNaLadeira.setY(altura - offsetPes);
                jogadorNaLadeira.vy = 0;
                jogadorNaLadeira.confirmarApoioAtravessavel();
            } else {
                apoiarBloco(entidade, altura - offsetPes);
            }
        }
    }

    private static void colidirAndar(Entity entidade, plataformas.PlataformaAndar andar, Rectangle corpoAntes) {
        Player jogador = entidade instanceof Player player ? player : null;
        boolean jogadorNoSubsolo = jogador != null && andar.estaNoSubsolo();
        Rectangle corpo = jogadorNoSubsolo ? jogador.getCorpoParaParede() : corpoDeColisao(entidade);
        Rectangle piso = new Rectangle(andar.getX(), andar.getY(), andar.getWidth(), andar.getHeight());
        int offsetX = corpo.x - entidade.getX();
        int offsetPes = corpo.y - entidade.getY();
        int offsetTopo = jogador == null ? offsetPes : jogador.getOffsetTopoColisaoSolida();
        if (jogadorNoSubsolo && !jogador.estaEmPosturaBaixa()) offsetTopo += FOLGA_CABECA_SUBSOLO;
        double topo = entidade.getYPreciso() + offsetTopo;
        double base = entidade.getYPreciso() + offsetPes + corpo.height;
        if (corpo.getMaxX() <= piso.x || corpo.x >= piso.getMaxX() || base < piso.y) return;
        double baseAntes = corpoAntes == null ? base - entidade.getVy() : corpoAntes.getMaxY();
        if (topo >= piso.getMaxY()) {
            if (!(entidade instanceof Player) && baseAntes <= piso.y && entidade.getVy() >= 0) {
                apoiarBloco(entidade, piso.y - corpo.height - offsetPes);
            }
            return;
        }
        double topoAntes = baseAntes - (offsetPes + corpo.height - offsetTopo);
        // Ao subir junto a uma parede, a quina do bloco acima continua sendo uma face lateral.
        if (corpoAntes != null && baseAntes > piso.y + 1
                && (jogadorNoSubsolo || topoAntes < piso.getMaxY())) {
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

    private static Rectangle corpoDeColisao(Entity entidade) {
        return entidade instanceof items.ItemColetavel item ? item.getCorpoParaApoio() : entidade.getHitbox();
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
