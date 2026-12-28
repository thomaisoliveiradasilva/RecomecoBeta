package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;
import construcao.Escada;
import construcao.PortaInterior;
import entidades.Player;
import inventario.Hotbar;
import main.Game;
import objetos.Pedra;
import tiles.ArteEscavacao;

/** Cada alçapão mantém uma sala independente. As pedras são objetos normais do cenário. */
public final class Subsolo extends CasaInterior {
    public static final int LARGURA_SUBSOLO = 2400;
    private final int semente;
    private static final int ESCADA_X = 112;
    private static final int TETO = 96;
    private static final int TOPO = TETO + 64;
    private static final int BLOCO = 32;

    public Subsolo(Player jogador, Hotbar barra, Scene origem, PortaInterior entrada) {
        super(jogador, barra, origem, entrada, LARGURA_SUBSOLO);
        alinharSaida();
        semente = entrada == null ? 0 : entrada.getIdSave().hashCode();
        objetos.addAll(distribuirPedras());
    }

    private void alinharSaida() {
        Rectangle area = getPortaSaida().getHitbox();
        area.setLocation(ESCADA_X + (Escada.LARGURA - area.width) / 2, PISO_Y - area.height);
        getPortaSaida().moverPara(area);
    }

    private ArrayList<Pedra> distribuirPedras() {
        var pedras = new ArrayList<Pedra>();
        var sorteio = new Random(semente);
        var veios = new ArrayList<Pedra.Veio>();
        for (int i = 0; i < 2; i++) Collections.addAll(veios, Pedra.Veio.values());
        Collections.addAll(veios, Pedra.Veio.FERRO, Pedra.Veio.COBRE, Pedra.Veio.CARVAO, Pedra.Veio.BRONZE);
        Collections.shuffle(veios, sorteio);
        final int inicio = 230;
        for (int i = 0; i < veios.size(); i++) {
            // Intervalos maiores entre grupos deixam espaço para novos alçapões.
            int x = inicio + (i / 5) * 396 + (i % 5) * 56 + sorteio.nextInt(17);
            pedras.add(new Pedra(x, PISO_Y - 32, veios.get(i)));
        }
        return pedras;
    }

    @Override public double getZoom() { return 1; }
    @Override protected double getTelaY() { return Game.CANVASHEIGHT - PISO_Y - BLOCO; }
    @Override public int getLimiteSuperiorVisivel() { return getCameraY(); }
    @Override public int getLimiteSuperiorConstrucao() { return TETO; }
    @Override public boolean usaSomDePassoNaMadeira() { return false; }

    @Override public Rectangle encontrarFaixaEscada(Player jogador) {
        var faixa = new Rectangle(ESCADA_X, TOPO, Escada.LARGURA, PISO_Y - TOPO);
        return faixa.intersects(jogador.getHitbox()) ? faixa : super.encontrarFaixaEscada(jogador);
    }

    @Override protected boolean portaEmContato(PortaInterior porta, Player jogador) {
        if (!porta.ehSaida()) return super.portaEmContato(porta, jogador);
        return jogador.getHitbox().intersects(new Rectangle(ESCADA_X, TETO, Escada.LARGURA, PISO_Y - TETO));
    }

    @Override public void tick() {
        super.tick();
        if (player.up && player.getHitbox().getMaxY() <= TOPO + 1
                && portaEmContato(getPortaSaida(), player)) interagirPorta(player);
    }

    @Override public boolean localLivreSobreSuperficie(objetos.Objeto objeto, Player p, Rectangle area, boolean sobrepor) {
        if (objeto == getPortaSaida()) return false;
        return super.localLivreSobreSuperficie(objeto, p, area, sobrepor);
    }

    @Override protected void desenharFundo(Graphics g) {
        var rocha = ArteEscavacao.indestrutivel();
        var terra = ArteEscavacao.tile(ArteEscavacao.TERRA, 0);
        Rectangle vista = g.getClipBounds();
        int inicio = vista.x / BLOCO * BLOCO;
        int fim = Math.min(LARGURA_SUBSOLO, vista.x + vista.width);
        for (int x = inicio; x < fim; x += BLOCO) {
            for (int y = 32; y <= PISO_Y; y += BLOCO) {
                boolean borda = x == 0 || x == LARGURA_SUBSOLO - BLOCO || y < TETO || y == PISO_Y;
                g.drawImage(borda ? rocha : terra, x, y, BLOCO, BLOCO, null);
            }
        }
        g.setColor(new Color(18, 21, 34, 192));
        g.fillRect(BLOCO, TETO, LARGURA_SUBSOLO - 2 * BLOCO, PISO_Y - TETO);
        for (int x = 32; x < LARGURA_SUBSOLO; x += 288) {
            if (x + 288 < inicio || x > fim) continue;
            for (int raio = 104; raio > 0; raio -= 8) {
                g.setColor(new Color(255, 168, 66, 10));
                g.fillOval(x + 43 - raio, TETO + 33 - raio, raio * 2, raio * 2);
            }
            for (int i = 0; i < 16; i++) {
                int y = TETO + 16 + 4 * i;
                g.setColor(new Color(0x23191a));
                g.fillRect(x + 74 - 4 * i, y, 24, 4);
                g.fillRect(x + 210 + 4 * i, y, 24, 4);
                g.setColor(new Color(0x76482e));
                g.fillRect(x + 78 - 4 * i, y, 14, 4);
                g.fillRect(x + 216 + 4 * i, y, 14, 4);
            }
            g.setColor(new Color(0x23191a));
            g.fillRect(x, TETO, 22, PISO_Y - TETO);
            g.fillRect(x, TETO, 288, 20);
            g.setColor(new Color(0x66412c));
            g.fillRect(x + 2, TETO, 16, PISO_Y - TETO);
            g.fillRect(x, TETO + 2, 288, 14);
            g.setColor(new Color(0x936344));
            g.fillRect(x + 2, TETO + 20, 4, PISO_Y - TETO - 20);
            g.fillRect(x, TETO + 2, 288, 4);
            g.drawImage(items.TipoItem.LAMPIAO.getSprite(), x + 28, TETO + 18, 30, 30, null);
        }
        for (int y = PISO_Y - Escada.ALTURA; y >= TETO - BLOCO; y -= Escada.ALTURA)
            g.drawImage(Escada.getPrevia(), ESCADA_X, y, Escada.LARGURA, Escada.ALTURA, null);
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave d, String chave, save.ContextoMundo contexto) {
        Runnable restaurar = super.prepararEstadoMundo(d, chave, contexto);
        boolean antiga = d.contem(chave + ".terreno");
        return () -> {
            restaurar.run();
            alinharSaida();
            if (antiga) {
                for (var objeto : ocupantesEdicao()) {
                    if (objeto == getPortaSaida()) continue;
                    Rectangle area = objeto.getHitbox();
                    int deslocamento = PISO_Y - (int) area.getMaxY();
                    if (objeto instanceof construcao.MoverConstrucao projeto) {
                        area.translate(0, deslocamento);
                        projeto.moverPara(area);
                    } else objeto.setY(objeto.getY() + deslocamento);
                }
                coletorItens.apoiarNoPisoDaMina(PISO_Y);
                var existentes = ocupantesEdicao();
                for (var pedra : distribuirPedras()) {
                    Rectangle area = pedra.getHitbox();
                    if (existentes.stream().noneMatch(o -> area.intersects(o.getHitbox()))) objetos.add(pedra);
                }
            }
        };
    }

    @Override void restaurarEstadoLocal(save.DadosSave dados) {
        super.restaurarEstadoLocal(dados);
        Rectangle corpo = player.getHitbox();
        if (corpo.getMaxY() > PISO_Y || corpo.y < TETO) player.setY(getEntradaY());
    }
}
