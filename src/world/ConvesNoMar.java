package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;

import audios.Audio;
import engine.GameLoop;
import entidades.Player;
import graficos.ArteMergulho;
import inventario.Hotbar;
import items.TipoItem;
import main.Game;
import objetos.Barco;
import plataformas.PlataformaInclinada;

public final class ConvesNoMar extends CenarioDoAbrigo {
    @Override public boolean usaSomDePassoNaMadeira(){return true;}
    private static final int BORDA_CONVES_Y = 272;
    private static final int PISO = BORDA_CONVES_Y + Barco.profundidadeDoConves();
    private static final int LARGURA = 1088;
    private static final int BARCO_X = 320;
    private static final int SUPERFICIE = 326;
    private static final int PE_FLUTUANDO = SUPERFICIE + 38;
    private static final int PORTA_X = BARCO_X + Barco.escala(Barco.CENTRO_PORTA);
    private final BarcoInterior cabine;
    private final Barco barco;
    private final PlataformaInclinada pisoConves;
    private final NadoCosteiro nado = new NadoCosteiro();
    private OceanoProfundo.Regiao regiao = OceanoProfundo.Regiao.MAR_ABERTO;
    private TipoItem equipamento;
    private boolean lancamentoPendente;
    private Integer submarinoNaSuperficieX;
    private int tempoNaRegiao;
    private int ticksSobPressao;
    private int avisoResgate;
    private volatile boolean farolLigado;

    @Override NadoCosteiro nadoParaSave() { return nado; }

    @Override void salvarEstadoLocal(save.DadosSave dados) {
        super.salvarEstadoLocal(dados);
        dados.texto("conves.regiao", regiao.name());
        if (equipamento != null) dados.texto("conves.equipamento", equipamento.name());
        if (submarinoNaSuperficieX != null) dados.inteiro("conves.submarinoX", submarinoNaSuperficieX);
        dados.logico("conves.farol", farolLigado);
    }

    @Override void restaurarEstadoLocal(save.DadosSave dados) {
        super.restaurarEstadoLocal(dados);
        regiao = OceanoProfundo.Regiao.valueOf(dados.texto("conves.regiao"));
        if (dados.contem("conves.equipamento")) equipamento = TipoItem.valueOf(dados.texto("conves.equipamento"));
        if (dados.contem("conves.submarinoX")) submarinoNaSuperficieX = dados.inteiro("conves.submarinoX");
        farolLigado = dados.logico("conves.farol");
    }

    void definirRegiao(OceanoProfundo.Regiao destino) {
        nado.sair(player, SUPERFICIE);
        regiao = destino;
        equipamento = null;
        lancamentoPendente = false;
        submarinoNaSuperficieX = null;
        farolLigado = false;
        ticksSobPressao = avisoResgate = 0;
    }

    boolean lancarSubmarino(OceanoProfundo.Regiao destino) {
        if (!viajar(player, this, BARCO_X - 100, PE_FLUTUANDO, false)) return false;
        definirRegiao(destino);
        lancamentoPendente = true;
        player.up = false;
        player.down = false;
        return true;
    }

    public boolean pilotandoSubmarino() { return nado.ativo() && equipamento == TipoItem.SUBMARINO; }

    public void alternarFarolSubmarino() {
        if (pilotandoSubmarino()) farolLigado = !farolLigado;
    }

    private boolean equipamentoSubmarino() { return equipamento == TipoItem.SUBMARINO; }

    private boolean escotilhaAberta() {
        return pilotandoSubmarino() && nado.ativo() && !nado.mergulhando();
    }

    private boolean podeEmbarcarNoSubmarino(Player jogador) {
        return submarinoNaSuperficieX != null && nado.ativo() && nado.podeSairDaAgua()
                && Math.abs(jogador.getHitbox().getCenterX() - submarinoNaSuperficieX) <= 54
                && !jogador.temCargaQueImpedeNado() && !jogador.estaCarregandoEscada();
    }

    private int profundidadeDoFundo() {
        return regiao.fundoEm((int) player.getHitbox().getCenterX(), LARGURA);
    }

    private int limiteSeguro() {
        if (equipamentoSubmarino()) return OceanoProfundo.MAXIMO;
        if (equipamento == TipoItem.ROUPA_MERGULHO) return OceanoProfundo.INICIO_HADAL - 1;
        return OceanoProfundo.INICIO_ABISSAL - 1;
    }

    @Override public void renderizarProfundidade(Graphics g) {
        if (nado.submerso()) {
            int fundo = profundidadeDoFundo();
            OceanoProfundo.desenharHud(g, OceanoProfundo.metros(nado.profundidade()),
                    OceanoProfundo.metros(Math.min(fundo, limiteSeguro())), OceanoProfundo.metros(fundo));
        }
        if (pilotandoSubmarino())
            placa(g, farolLigado ? "I  Farol ligado" : "I  Farol desligado", 74, nado.submerso() ? 92 : 54);
        else if (sobPressao()) placa(g, "Pressão perigosa", 68, 92);
        else if (avisoResgate > 0) placa(g, "De volta à zona segura", 84, 92);
    }

    private boolean sobPressao() {
        return nado.submerso() && nado.profundidade() >= limiteSeguro() + 1;
    }

    private void atualizarPressao() {
        if (!sobPressao()) {
            ticksSobPressao = 0;
            return;
        }
        if (++ticksSobPressao < GameLoop.FREQUENCIA) return;
        ticksSobPressao = 0;
        int dano = nado.profundidade() >= OceanoProfundo.INICIO_HADAL ? 20 : 8;
        player.setVida(player.getVida() - dano);
        if (player.getVida() > 0) return;
        nado.voltarAProfundidadeSegura(player, PE_FLUTUANDO, limiteSeguro() - 12);
        player.setVida(Player.VIDA_MAXIMA / 4);
        avisoResgate = 3 * GameLoop.FREQUENCIA;
        Audio.tocarCancelar();
    }

    ConvesNoMar(Player jogador, Hotbar hotbar, BarcoInterior cabine, Barco barco) {
        super(jogador, hotbar, LARGURA, Barco.criarPisoConves(BARCO_X, PISO));
        pisoConves = (PlataformaInclinada) plataformas.getFirst();
        this.cabine = cabine;
        this.barco = barco;
    }

    @Override public boolean permiteConstrucao() { return false; }
    @Override public boolean jogadorEstaNaAgua() { return nado.ativo(); }

    @Override public boolean objetoNaAgua(Rectangle corpo) {
        return tocaColunaDeAgua(corpo, SUPERFICIE, PE_FLUTUANDO + profundidadeDoFundo());
    }
    @Override protected int getLimiteInferiorVisivel() { return PE_FLUTUANDO + regiao.profundidade + 35; }
    @Override protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        return Math.max(super.getTopoCameraDesejado(jogador, alturaVisivel), jogador.getYPreciso() + 48 - alturaVisivel * .76);
    }

    boolean sairDaCabine() { return viajar(player, this, PORTA_X - 36, PISO, true); }

    @Override public boolean temPortaEmContato(Player jogador) { return podeEmbarcarNoSubmarino(jogador) || perto(jogador, PORTA_X, PISO, 24); }

    @Override public boolean interagirPorta(Player jogador) {
        if (!podeInteragir(jogador)) return false;
        if (podeEmbarcarNoSubmarino(jogador)) {
            posicionarNaEntrada(jogador, submarinoNaSuperficieX, PE_FLUTUANDO);
            submarinoNaSuperficieX = null;
            equipamento = TipoItem.SUBMARINO;
            return true;
        }
        return !nado.ativo() && perto(jogador, PORTA_X, PISO, 24)
                && Game.sceneManager.atravessarPorta(cabine, cabine.getEntradaX(), cabine.getEntradaY());
    }

    // A corrente leva as mesmas pilhas do pier ao mar aberto. O pier guarda o estado salvo.
    private volatile boolean recolherLixo;
    private volatile items.ItemColetavel aoAlcance;
    private items.ColetorItens corrente(){
        return Game.sceneManager.getBeach().coletorItens;
    }
    private int deslocamentoX(items.ItemColetavel item){
        int x=item.getX();
        return x<1130 ? -780 : -450;
    }
    private int deslocamentoY(items.ItemColetavel item){
        return SUPERFICIE-item.getY()-item.getHeight()/2+
                (int)Math.round(3*Math.sin(tempoNaRegiao/17.0+item.getX()));
    }
    private void desenharCorrente(Graphics g){
        for(var item:corrente().lixoCosteiro())if(item.flutuando()){
            var d=g.create();
            d.translate(deslocamentoX(item),deslocamentoY(item));
            item.render(d);
            d.dispose();
        }
    }
    @Override public boolean temItemColetavel(Player p){
        return aoAlcance!=null || super.temItemColetavel(p);
    }
    @Override public void solicitarColeta(){
        if(aoAlcance!=null)recolherLixo=true;
        else super.solicitarColeta();
    }
    private void atualizarCorrente(){
        var alcance=player.getHitbox();
        alcance.grow(16,12);
        items.ItemColetavel perto=null;
        if(nado.ativo() && !pilotandoSubmarino()){
            for(var item:corrente().lixoCosteiro())if(item.flutuando()){
                var r=new Rectangle(item.getHitbox());
                r.translate(deslocamentoX(item),deslocamentoY(item));
                if(alcance.intersects(r)){perto=item;break;}
            }
        }
        if(recolherLixo){
            recolherLixo=false;
            if(perto!=null && perto==aoAlcance) corrente().recolherFlutuante(perto,getHotbarSave());
            perto=null;
        }
        aoAlcance=perto;
    }

    @Override public void tick() {
        tempoNaRegiao++;
        if (avisoResgate > 0) avisoResgate--;
        barco.atualizarFlutuacao();
        super.tick();
        atualizarCorrente();
    }

    @Override protected void atualizarMovimentoDoJogador() {
        nado.atualizarRespingos();
        if (nado.subindoAoApoio()) return;
        Rectangle corpo = player.getHitbox();
        if (corpo.getMaxY() < PE_FLUTUANDO && !nado.saltandoNaSuperficie()) {
            nado.sair(player, SUPERFICIE);
            super.atualizarMovimentoDoJogador();
            return;
        }
        int centro = (int) corpo.getCenterX();
        if (escotilhaAberta() && player.consumirPedidoPulo()) {
            submarinoNaSuperficieX = centro;
            equipamento = null;
            nado.saltarDaEscotilha();
        }
        if (!pilotandoSubmarino() && nado.querSubirAoApoio(player, PE_FLUTUANDO) && Barco.aoAlcanceDaPopa(BARCO_X, centro, 0)) {
            int x = Barco.pontoDeSubidaNaPopa(BARCO_X, 0);
            nado.subirAoApoio(player, x, pisoConves.alturaEm(x));
            return;
        }
        if (!nado.ativo()) {
            var selecionado = getHotbarSave().getItemSelecionado();
            if (lancamentoPendente) {
                equipamento = TipoItem.SUBMARINO;
                lancamentoPendente = false;
                nado.iniciarDescida();
            } else {
                equipamento = selecionado == null ? null : selecionado.getTipo();
            }
        }
        nado.movimentar(player, !equipamentoSubmarino());
    }

    @Override protected void aplicarGravidadeAoJogador() {
        int fundo = PE_FLUTUANDO + profundidadeDoFundo();
        if (nado.ativo()) {
            nado.ajustarProfundidade(player, SUPERFICIE, PE_FLUTUANDO, fundo, equipamentoSubmarino());
            atualizarPressao();
        } else {
            double pes = player.getHitbox().getMaxY();
            super.aplicarGravidadeAoJogador();
            nado.registrarEntrada(player, pes, SUPERFICIE, fundo);
        }
    }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, nado.profundidade() >= OceanoProfundo.INICIO_ABISSAL
                ? new Color(0x111d32) : new Color(78, 161, 207));
        g.setColor(new Color(26, 89, 147));
        g.fillRect(0, BORDA_CONVES_Y - 30, LARGURA, SUPERFICIE - BORDA_CONVES_Y + 30);
        OceanoProfundo.desenharAgua(g, regiao, LARGURA, SUPERFICIE, PE_FLUTUANDO, tempoNaRegiao);
    }

    @Override
    protected boolean sobrepoeObjetoDoCenario(java.awt.geom.Rectangle2D area) {
        var barcoNoConves = barco.getAreaVisual();
        barcoNoConves.translate(BARCO_X - barco.getX(), BORDA_CONVES_Y - barco.alturaDaBordaDoConves());
        return barco.transformacaoBalanco(BARCO_X + Barco.escala(104), BORDA_CONVES_Y, 1)
                .createTransformedShape(barcoNoConves).intersects(area);
    }

    private void desenharBarco(Graphics g, boolean casco) {
        Graphics camada = g.create();
        try {
            camada.translate(BARCO_X - barco.getX(), BORDA_CONVES_Y - barco.alturaDaBordaDoConves());
            barco.renderizarCamada(camada, casco);
        } finally {
            camada.dispose();
        }
    }

    private int rumoDoFarol() { return player.direcaoAtual == player.esquerda ? -1 : 1; }

    private void desenharEscuridao(Graphics g, int topo, int base, Color sombra) {
        int esquerda = (int) Math.floor(getCameraRenderX());
        int direita = (int) Math.ceil(getCameraRenderX() + Game.CANVASWIDTH / getZoom());
        Rectangle faixa = new Rectangle(esquerda, topo, direita - esquerda, base - topo);
        g.setColor(sombra);
        if (!pilotandoSubmarino() || !farolLigado || !nado.submerso()) {
            g.fillRect(faixa.x, faixa.y, faixa.width, faixa.height);
            return;
        }

        Rectangle corpo = player.getHitbox();
        int x = (int) corpo.getCenterX();
        int y = (int) corpo.getMaxY() - 36;
        int rumo = rumoDoFarol();
        Area areaEscura = new Area(faixa);
        Area iluminada = new Area(new Ellipse2D.Double(x - 49, y - 37, 98, 74));
        var feixe = new Polygon(new int[]{x + 23 * rumo, x + 224 * rumo, x + 248 * rumo, x + 224 * rumo, x + 23 * rumo},
                new int[]{y - 6, y - 68, y, y + 68, y + 6}, 5);
        iluminada.add(new Area(feixe));
        iluminada.intersect(new Area(new Rectangle(0, topo, LARGURA, base - topo)));
        areaEscura.subtract(iluminada);

        Graphics2D luz = (Graphics2D) g.create();
        try {
            luz.fill(areaEscura);
            luz.clip(iluminada);
            luz.setColor(new Color(113, 192, 174, 41));
            luz.fill(feixe);
            luz.setColor(new Color(198, 238, 183, 36));
            luz.fillPolygon(new int[]{x + 32 * rumo, x + 207 * rumo, x + 239 * rumo, x + 209 * rumo},
                    new int[]{y, y - 36, y, y + 36}, 4);
            luz.setColor(new Color(0xffebac));
            luz.fillRect(x + 30 * rumo - 2, y - 2, 5, 4);
        } finally {
            luz.dispose();
        }
    }

    @Override public void render(Graphics g) {
        iniciarCamera2D(g, player);
        renderizarCenario(g);
        renderizarMadeiras(g);
        var conves = (java.awt.Graphics2D) g.create();
        try {
            conves.transform(barco.transformacaoBalanco(BARCO_X + Barco.escala(104), BORDA_CONVES_Y, 1));
            desenharBarco(conves, false);
            if (!nado.ativo()) {
                player.renderTroncos(conves);
                player.render(conves);
                player.renderObjetoNasMaos(conves);
            }
            desenharBarco(conves, true);
        } finally {
            conves.dispose();
        }
        if (submarinoNaSuperficieX != null)
            ArteMergulho.desenharSubmarino(g, submarinoNaSuperficieX - 40, PE_FLUTUANDO - 65, 80, 50, true);
        if (nado.ativo()) {
            Rectangle corpo = player.getHitbox();
            int x = (int) corpo.getCenterX();
            int y = (int) corpo.getMaxY() - 44;
            if (equipamento == TipoItem.SUBMARINO && !nado.subindoAoApoio()) {
                Graphics2D casco = (Graphics2D) g.create();
                try {
                    casco.translate(x, y);
                    casco.scale(rumoDoFarol(), 1);
                    ArteMergulho.desenharSubmarino(casco, -40, -21, 80, 50, escotilhaAberta());
                } finally {
                    casco.dispose();
                }
                if (escotilhaAberta()) placa(g, "K  Saltar pela escotilha", x, y - 31);
            } else {
                player.renderTroncos(g);
                nado.render(g, player);
                player.renderObjetoNasMaos(g);
                if (equipamento == TipoItem.ROUPA_MERGULHO && nado.submerso()) {
                    g.setColor(new Color(0x91874e));
                    g.fillRect(x - 9, y + 2, 6, 13);
                    g.setColor(new Color(0x455a56));
                    g.fillRect(x - 9, y + 5, 6, 2);
                }
            }
        }
        renderizarItensNoChao(g);
        desenharCorrente(g);
        tiles.Mar.renderizarSuperficie(g, 0, SUPERFICIE, LARGURA, 32);
        nado.renderRespingos(g);
        int abissal = PE_FLUTUANDO + OceanoProfundo.INICIO_ABISSAL;
        int hadal = PE_FLUTUANDO + OceanoProfundo.INICIO_HADAL;
        desenharEscuridao(g, abissal, hadal, new Color(3, 9, 18, 100));
        if (regiao.profundidade >= OceanoProfundo.INICIO_HADAL) {
            int inicioEscuro = nado.profundidade() >= OceanoProfundo.INICIO_HADAL ? 0 : hadal;
            desenharEscuridao(g, inicioEscuro, getLimiteInferiorVisivel(), Color.BLACK);
        }
        if (!pilotandoSubmarino()) nado.renderFolego(g, player);
        if (podeEmbarcarNoSubmarino(player))
            placa(g, "J  Embarcar no submarino", submarinoNaSuperficieX, SUPERFICIE - 39);
        renderizarInterface(g);
    }
}
