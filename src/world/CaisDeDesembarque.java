package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;
import plataformas.Plataforma;
import plataformas.PlataformaInclinada;

public final class CaisDeDesembarque extends CenarioDoAbrigo {
    private static final int LARGURA = 1088;
    private static final int PISO = 280;
    private static final int COSTA = 234;
    private static final int FIM_PIER = 414;
    private static final int INICIO_TABLADO = COSTA - 8;
    private static final int FIM_TABLADO = INICIO_TABLADO + CostaPontaDePedra.LARGURA_TABLADO;
    private static final int SAIDA_X = 50;
    private static final int EMBARQUE_X = 376;
    private static final int BARCO_X = 396;
    private static final Point[] RELEVO_CONTINENTE = {new Point(0, PISO), new Point(COSTA, PISO),
            new Point(298, 303), new Point(386, 360), new Point(490, 436),
            new Point(594, 485), new Point(730, 497), new Point(LARGURA, 475)};
    private static final Spritsheet FOLHA = new Spritsheet("/res/Spritesheetudo1.0.png");
    private static final java.awt.image.BufferedImage PIER = FOLHA.getSprite(256, 224, 112, 64);

    private final PontoDesembarque ponto;
    private final Pier pierPrincipal;
    private final CostaPontaDePedra costaContinental;
    private final PlataformaInclinada fundoDoMar;
    private final PlataformaInclinada conves;
    private final OficinaNautica oficina;
    private final NadoCosteiro nado = new NadoCosteiro();
    @Override NadoCosteiro nadoParaSave() { return nado; }
    private final int superficie;
    private int tempoAgua;

    CaisDeDesembarque(Player jogador, Hotbar hotbar, PontoDesembarque ponto, Pier pierPrincipal) {
        super(jogador, hotbar, LARGURA, ponto == PontoDesembarque.CONTINENTE
                ? new Plataforma(LARGURA - FIM_TABLADO, PISO, FIM_TABLADO, 16)
                : new Plataforma(0, PISO, FIM_PIER, 16));
        this.ponto = ponto;
        oficina = ponto == PontoDesembarque.VILAREJO ? new OficinaNautica() : null;
        this.pierPrincipal = pierPrincipal;
        boolean espelhado = ponto == PontoDesembarque.CONTINENTE;
        superficie = PISO + (espelhado ? 33 : 18);
        costaContinental = espelhado
                ? new CostaPontaDePedra(RELEVO_CONTINENTE, superficie, INICIO_TABLADO, PISO, CostaPontaDePedra.LARGURA_TABLADO)
                : null;
        Point[] perfil;
        if (espelhado) {
            perfil = new Point[RELEVO_CONTINENTE.length];
            for (int i = 0; i < perfil.length; i++) {
                Point p = RELEVO_CONTINENTE[perfil.length - 1 - i];
                perfil[i] = new Point(LARGURA - p.x, p.y);
            }
        } else {
            perfil = new Point[] {new Point(COSTA, PISO), new Point(COSTA + 112, 402),
                    new Point(560, 488), new Point(LARGURA, 499)};
        }
        fundoDoMar = new PlataformaInclinada(perfil);
        plataformas.addFirst(fundoDoMar);
        espalharLixo();
        adicionarLixoDoVilarejo();
        conves = Barco.criarPisoConves(BARCO_X, PISO + Barco.profundidadeDoConves(), espelhado ? LARGURA : 0);
    }

    private void adicionarLixoDoVilarejo() {
        if (ponto != PontoDesembarque.VILAREJO) return;
        int x=48;
        for (var tipo : inventario.JornadaLenhador.LIXO) {
            var item=new items.ItemColetavel(0,0,new inventario.ItemStack(tipo,100));
            item.setX(x-item.getWidth()/2);
            item.posicionarNaCosta(PISO,false,0);
            coletorItens.adicionar(item);
            x+=80;
        }
    }

    @Override public void salvarEstadoMundo(save.DadosSave d,String c) {
        super.salvarEstadoMundo(d,c);
        if (ponto==PontoDesembarque.VILAREJO) d.logico(c+".pilhasVilarejo",true);
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave d,String c,save.ContextoMundo contexto) {
        var restaurar=super.prepararEstadoMundo(d,c,contexto);
        return () -> {
            restaurar.run();
            if (!d.contem(c+".pilhasVilarejo")) adicionarLixoDoVilarejo();
        };
    }

    @Override int fundoLixo(int x){return fundoDoMar.alturaEm(x);}
    int margemLixo(int x){return xNoCais(x);}
    int superficieLixo(){return superficie;}

    boolean entrarDaTerra(Player jogador) { return viajar(jogador, this, xNoCais(92), PISO, false); }

    boolean desembarcar(Player jogador) { return viajar(jogador, this, xNoCais(332), PISO, false); }

    int limiteDoRio() { return oficina == null ? 0 : -OficinaNautica.RECUO_RIO; }

    private boolean pertoDaOficina(Player jogador) {
        return oficina != null && perto(jogador, OficinaNautica.BANCADA_X, PISO, 23);
    }

    public boolean oficinaAberta() { return oficina != null && oficina.aberto(); }

    public void teclaOficina(int tecla, boolean novoJ) { oficina.tecla(tecla, novoJ); }

    public void clicarOficina(int x, int y) { oficina.clicar(x, y); }

    public void renderPainelOficina(Graphics g) { oficina.renderPainel(g); }

    int limiteDaManobra(Barco barco) { return LARGURA - (BARCO_X + barco.getLarguraVisual() / 2) + 38; }

    void posicionarCameraManobra(Player jogador, Barco barco, int deslocamento) {
        posicionarNaEntrada(jogador, xNoCais(BARCO_X + barco.getLarguraVisual() / 2 + deslocamento), PISO);
    }

    @Override protected boolean permiteSaidaPelasBordas() { return true; }

    @Override
    protected boolean solicitarSaidaPelaBorda(boolean direita) {
        return direita == (costaContinental != null) && Game.sceneManager.getWorldMap().sairDoCais(ponto);
    }

    private int xNoCais(int x) {
        return costaContinental == null ? x : LARGURA - x;
    }

    @Override public boolean permiteConstrucao() { return false; }
    @Override public boolean usaSomDePassoNaMadeira() { return xNoCais((int)player.getHitbox().getCenterX())>=INICIO_TABLADO; }
    @Override public boolean jogadorEstaNaAgua() { return nado.ativo(); }

    @Override public boolean objetoNaAgua(Rectangle corpo) {
        return tocaColunaDeAgua(corpo, superficie, fundoDoMar.alturaEm((int) corpo.getCenterX()));
    }
    @Override public double getZoom() { return 1; }
    @Override public int getLimiteSuperiorVisivel() { return 0; }
    @Override protected int getLimiteInferiorVisivel() {
        return 558;
    }

    @Override
    protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        int minimo = costaContinental == null ? 0 : 84;
        return Math.max(minimo, jogador.getYPreciso() + 48 - alturaVisivel * .76);
    }

    private boolean barcoAtracado() { return pierPrincipal.barco != null && pierPrincipal.barco.getPontoAtracado() == ponto; }

    @Override public List<Plataforma> getPlataformasConstrucao() {
        List<Plataforma> pisos = super.getPlataformasConstrucao();
        if (barcoAtracado()) pisos.add(conves);
        return pisos;
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        int porta = xNoCais(BARCO_X + Barco.escala(Barco.CENTRO_PORTA));
        return pertoDaOficina(jogador) || perto(jogador, xNoCais(EMBARQUE_X), PISO, 29)
                || barcoAtracado() && perto(jogador, porta, conves.alturaEm(porta), 24);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador) || jogador.estaNaEscada()) return false;
        if (!temPortaEmContato(jogador)) return false;
        Barco barco = pierPrincipal.barco;
        if (pertoDaOficina(jogador)) {
            if (barcoAtracado()) oficina.abrir(barco);
            else if (Game.inventoryMenuAtivo != null)
                Game.inventoryMenuAtivo.mostrarMensagemSave("Atraque o barco no Vilarejo para instalar melhorias.");
            return true;
        }
        if (barco == null || barco.getPontoAtracado() != ponto) {
            if (Game.inventoryMenuAtivo != null) Game.inventoryMenuAtivo.mostrarMensagemSave("O barco não está neste píer.");
            return true;
        }
        return barco.embarcarNoCais(jogador, getHotbarSave(), pierPrincipal);
    }

    @Override
    public void tick() {
        tempoAgua++;
        if (barcoAtracado()) pierPrincipal.barco.atualizarFlutuacao();
        if (!oficinaAberta()) super.tick();
    }

    @Override protected void atualizarMovimentoDoJogador() {
        nado.atualizarRespingos();
        if (nado.subindoAoApoio()) return;
        Rectangle corpo = player.getHitbox();
        int centro = (int) corpo.getCenterX();
        int pesNaSuperficie = superficie + 38;
        if ((corpo.getMaxY() < pesNaSuperficie && !nado.saltandoNaSuperficie())
                || fundoDoMar.alturaEm(centro) < pesNaSuperficie || player.estaNaEscada()) {
            nado.sair(player, superficie);
            super.atualizarMovimentoDoJogador();
            return;
        }
        if (nado.querSubirAoApoio(player, pesNaSuperficie)) {
            int limiteCais = costaContinental != null ? FIM_TABLADO : FIM_PIER;
            int local = xNoCais(centro);
            if (local >= COSTA && local <= limiteCais + 16) {
                int x = xNoCais(Math.min(local, limiteCais - 8));
                nado.subirAoApoio(player, x, PISO);
                return;
            }
            int larguraEspelhada = costaContinental == null ? 0 : LARGURA;
            if (barcoAtracado() && Barco.aoAlcanceDaPopa(BARCO_X, centro, larguraEspelhada)) {
                int x = Barco.pontoDeSubidaNaPopa(BARCO_X, larguraEspelhada);
                nado.subirAoApoio(player, x, conves.alturaEm(x));
                return;
            }
        }
        nado.movimentar(player);
    }

    @Override public void renderizarProfundidade(Graphics g) {
        int centro = (int) player.getHitbox().getCenterX();
        nado.renderProfundidadeCosteira(g, fundoDoMar.alturaEm(centro) - (superficie + 38));
    }

    @Override
    protected void aplicarGravidadeAoJogador() {
        Rectangle corpo = player.getHitbox();
        int fundo = fundoDoMar.alturaEm((int) corpo.getCenterX());
        if (nado.ativo()) nado.ajustarProfundidade(player, superficie, superficie + 38, fundo);
        else {
            super.aplicarGravidadeAoJogador();
            nado.registrarEntrada(player, corpo.getMaxY(), superficie, fundo);
        }
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, new Color(109, 178, 206));
        renderizarAstros(g, PISO - 118);
        if (costaContinental != null) {
            costaContinental.renderFundo(g, tempoAgua);
            return;
        }
        g.setColor(new Color(51, 139, 133));
        g.fillPolygon(new int[] {0, 54, 136, 206, 282, 0}, new int[] {225, 178, 206, 232, PISO, PISO}, 6);
        g.setColor(new Color(43, 111, 163));
        g.fillRect(0, superficie, LARGURA, 558 - superficie);
        g.setColor(new Color(0x6d6451));
        for (int x = COSTA; x < LARGURA; x += 2) {
            int fundo = fundoDoMar.alturaEm(x);
            g.fillRect(x, fundo, 2, 558 - fundo);
        }
        tiles.Mar.renderizarSuperficie(g, COSTA, superficie, LARGURA - COSTA, 32);
        g.setColor(new Color(192, 135, 83));
        g.fillRect(0, PISO, COSTA, 112);
        g.setColor(new Color(231, 186, 119));
        g.fillRect(0, PISO, COSTA, 10);
        if (oficina != null) OficinaNautica.desenharFundo(g, PISO, superficie);
        SpritePixel.desenhar(g, PIER, COSTA - 8, PISO - 26, FIM_PIER - COSTA + 10, 104, null);
        if (oficina != null) OficinaNautica.desenharBancada(g, PISO);
    }

    @Override
    protected void desenharCamadaDoCenario(Graphics g) {
        renderizarCenario(g);
        Barco barco = pierPrincipal.barco;
        if (barcoAtracado()) desenharBarco(g, barco, 0);
        renderizarConstrucoes(g);
        renderizarObjetos(g);
        renderizarCarrocasAtras(g);
        player.renderTroncos(g);
        if (nado.ativo()) nado.render(g, player);
        else player.render(g);
        renderizarCarrocasNaFrente(g);
        renderizarPuxadoresCarrocasNaFrente(g);
        renderizarItensNoChao(g);
        player.renderObjetoNasMaos(g);
        for (var efeito : efeitosImpacto) efeito.render(g);
        if (costaContinental != null) costaContinental.renderSuperficie(g);
        if (oficina != null) OficinaNautica.desenharTelhado(g, PISO);
        nado.renderRespingos(g);
        nado.renderFolego(g, player);
        if (pertoDaOficina(player) && !oficinaAberta())
            placa(g, "J  Melhorar barco", OficinaNautica.BANCADA_X, PISO - 74);
        if (perto(player, xNoCais(SAIDA_X), PISO, 26))
            placa(g, costaContinental == null ? "←  Seguir por terra" : "Seguir por terra  →",
                    xNoCais(SAIDA_X + 18), PISO - 73);
        if (perto(player, xNoCais(EMBARQUE_X), PISO, 29)) {
            boolean atracado = barco != null && barco.getPontoAtracado() == ponto;
            if (!atracado) placa(g, "Píer sem barco", xNoCais(EMBARQUE_X), PISO - 77);
        }
    }

    void renderizarManobra(Graphics g, Barco barco, int deslocamento) {
        iniciarCamera2D(g, player);
        renderizarCenario(g);
        desenharBarco(g, barco, deslocamento);
        if (oficina != null) {
            OficinaNautica.desenharTelhado(g, PISO);
            placa(g, "←  Rio", 253, PISO - 122);
            placa(g, "Mar  →", 931, PISO - 122);
        }
        if (costaContinental != null) costaContinental.renderSuperficie(g);
        renderizarInterface(g);
    }

    @Override
    protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) {
        Barco barco = pierPrincipal.barco;
        if (barco == null || barco.getPontoAtracado() != ponto) return false;
        var casco = barco.getAreaVisual();
        casco.translate(BARCO_X - barco.getX(), deslocamentoVertical(barco));
        if (costaContinental != null) casco.x = LARGURA - casco.x - casco.width;
        return area.intersects(casco);
    }

    private static int deslocamentoVertical(Barco barco) {
        return PISO - (barco.alturaDaBordaDoConves() - barco.getFlutuacaoY());
    }

    private void desenharBarco(Graphics g, Barco barco, int deslocamento) {
        Graphics2D casco = (Graphics2D) g.create();
        try {
            if (costaContinental != null) {
                casco.translate(LARGURA, 0);
                casco.scale(-1, 1);
            }
            casco.translate(BARCO_X + deslocamento - barco.getX(), deslocamentoVertical(barco));
            barco.render(casco);
        } finally {
            casco.dispose();
        }
    }
}
