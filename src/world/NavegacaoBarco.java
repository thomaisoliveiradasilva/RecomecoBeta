package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Font;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;

import engine.MovimentoVisual;
import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import objetos.Barco;

public final class NavegacaoBarco extends Scene {
    private enum Etapa { SAIDA_MANUAL, NO_MAR, EXPLORANDO, APROXIMANDO, RE_MANUAL }
    private enum Rumo { DIREITA, ESQUERDA, CIMA, BAIXO }

    private record Atracadouro(PontoDesembarque ponto, int x, int y) {
        String nome() { return ponto == null ? "Píer principal" : ponto.nomeCais(); }
    }

    private static final int MAR_AO_NORTE = 64;
    private static final int DISTANCIA_ATRACAR = 22;
    private static final int TICKS_APROXIMACAO = 210;
    private static final int DISTANCIA_DA_RE = 108;
    private static final double VELOCIDADE_FRENTE = 3.8;
    private static final double VELOCIDADE_RE = 1.45;
    private static final double VELOCIDADE = 1.1;
    private static final double ACELERACAO_MAR = .11;
    private static final double FRENAGEM_MAR = .15;
    private static final Spritsheet FOLHA = new Spritsheet("/res/Spritesheetudo1.0.png");
    private static final BufferedImage HORIZONTAL = FOLHA.getSprite(144, 128, 32, 16);
    private static final BufferedImage VERTICAL = FOLHA.getSprite(176, 112, 16, 32);

    private final Player jogador;
    private final BarcoInterior cabine;
    private final Pier pier;
    private final Barco barco;
    private final BufferedImage mapa;
    private final BufferedImage[] quadrosMapa;
    private final OceanoProfundo.Mapa regioesOceanicas;
    private final Atracadouro[] atracadouros;
    private Atracadouro localDaManobra;
    private final AtomicBoolean pedidoAtracacao = new AtomicBoolean();
    private final AtomicBoolean pedidoExplorar = new AtomicBoolean();
    private final ConvesNoMar conves;
    private volatile boolean perguntaAberta;
    private volatile boolean explorarSelecionado;
    private volatile Etapa etapa = Etapa.SAIDA_MANUAL;
    private int tempo;
    private double deslocamentoManobra;
    private double velocidadeManobra;
    private int limiteManobra;
    private int limiteRio;
    private double x;
    private double y;
    private double velocidadeX;
    private double velocidadeY;
    private MovimentoVisual movimentoVisual = new MovimentoVisual();
    private Rumo rumo = Rumo.DIREITA;
    private boolean navegando;

    NavegacaoBarco(Player jogador, Hotbar hotbar, BarcoInterior cabine, Pier pier, Barco barco, WorldMap worldMap) {
        super(hotbar);
        this.jogador = jogador;
        this.cabine = cabine;
        this.pier = pier;
        this.barco = barco;
        int margem = worldMap.getMargemDaArte();
        int marExtra = Math.max(0, MAR_AO_NORTE - margem);
        PontoDesembarque[] pontos = PontoDesembarque.values();
        this.atracadouros = new Atracadouro[pontos.length + 1];
        atracadouros[0] = new Atracadouro(null, PontoDesembarque.PIER_PRINCIPAL_MAR_X_ORIGINAL + margem,
                PontoDesembarque.PIER_PRINCIPAL_MAR_Y_ORIGINAL + margem + marExtra);
        for (int i = 0; i < pontos.length; i++) {
            var ponto = pontos[i];
            atracadouros[i + 1] = new Atracadouro(ponto, ponto.marX, ponto.marY + marExtra);
        }
        this.mapa = prepararMapaMaritimo(worldMap.getArteCompleta(), margem, marExtra);
        Shape aguaNoMapa = new Area(WorldMap.contornoDaAgua(mapa));
        this.regioesOceanicas = new OceanoProfundo.Mapa(mapa, aguaNoMapa);
        this.quadrosMapa = prepararQuadrosDoMapa(aguaNoMapa);
        this.conves = new ConvesNoMar(jogador, hotbar, cabine, barco);
    }

    private BufferedImage[] prepararQuadrosDoMapa(Shape agua) {
        int largura = mapa.getWidth(), altura = mapa.getHeight();
        var marcacoes = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB_PRE);
        var desenho = marcacoes.createGraphics();
        try {
            regioesOceanicas.desenhar(desenho, 0, 0);
            for(var porto:atracadouros)PontoDesembarque.desenharMarcador(desenho,porto.x(),porto.y());
            
        } finally {
            desenho.dispose();
        }

        var quadros = new BufferedImage[tiles.Mar.quadrosReflexosNoMapa()];
        for (int i = 0; i < quadros.length; i++) {
            quadros[i] = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
            var camada = quadros[i].createGraphics();
            try {
                camada.drawImage(mapa, 0, 0, null);
                tiles.Mar.renderizarReflexosNoMapa(camada, agua, i);
                camada.drawImage(marcacoes, 0, 0, null);
            } finally {
                camada.dispose();
            }
        }
        return quadros;
    }

    private void iniciarMarAberto() {
        etapa = Etapa.NO_MAR;
        velocidadeX = velocidadeY = 0;
        navegando = false;
        movimentoVisual = new MovimentoVisual();
        movimentoVisual.registrar(this, x, y);
    }

    ConvesNoMar convesParaSave() { return conves; }

    void salvarPosicaoDoBarco(save.DadosSave d) {
        d.decimal("barco.mar.x", x);
        d.decimal("barco.mar.y", y);
        d.texto("barco.mar.rumo", rumo.name());
        d.texto("barco.mar.etapa", etapa.name());
        if (emManobra()) {
            for (int i = 0; i < atracadouros.length; i++)
                if (atracadouros[i] == localDaManobra) d.inteiro("barco.mar.cais", i);
            d.decimal("barco.mar.deslocamento", deslocamentoManobra);
            d.inteiro("barco.mar.tempo", tempo);
        }
    }

    static void validarPosicaoDoBarco(save.DadosSave d) {
        d.decimal("barco.mar.x");
        d.decimal("barco.mar.y");
        Rumo.valueOf(d.texto("barco.mar.rumo"));
        Etapa salva = Etapa.valueOf(d.texto("barco.mar.etapa"));
        if (salva == Etapa.SAIDA_MANUAL || salva == Etapa.APROXIMANDO || salva == Etapa.RE_MANUAL) {
            d.intervalo("barco.mar.cais", 0, PontoDesembarque.values().length);
            d.decimal("barco.mar.deslocamento");
            d.intervalo("barco.mar.tempo", 0, Integer.MAX_VALUE);
        }
    }

    void restaurarPosicaoDoBarco(save.DadosSave d) {
        x = d.decimal("barco.mar.x");
        y = d.decimal("barco.mar.y");
        rumo = Rumo.valueOf(d.texto("barco.mar.rumo"));
        Etapa salva = Etapa.valueOf(d.texto("barco.mar.etapa"));
        iniciarMarAberto();
        etapa = salva;
        if (emManobra()) {
            iniciarManobra(salva, atracadouros[d.intervalo("barco.mar.cais", 0, atracadouros.length - 1)]);
            deslocamentoManobra = d.decimal("barco.mar.deslocamento");
            tempo = d.intervalo("barco.mar.tempo", 0, Integer.MAX_VALUE);
            atualizarCameraDaManobra();
        } else {
            conves.definirRegiao(regioesOceanicas.em(x, y));
        }
    }

    boolean explorando() { return etapa == Etapa.EXPLORANDO; }

    void retomar() {
        iniciarMarAberto();
        Game.sceneManager.mostrarNavegacao(this);
    }

    boolean sairAoConves() {
        conves.definirRegiao(regioesOceanicas.em(x, y));
        return conves.sairDaCabine();
    }

    boolean lancarSubmarino() {
        return explorando() && conves.lancarSubmarino(regioesOceanicas.em(x, y));
    }

    public boolean perguntaAberta() { return perguntaAberta; }

    public void abrirPergunta() {
        if (etapa != Etapa.NO_MAR || perguntaAberta) return;
        velocidadeX = velocidadeY = 0;
        navegando = false;
        movimentoVisual.registrar(this, x, y);
        explorarSelecionado = true;
        perguntaAberta = true;
    }

    public void responderPergunta(int tecla, boolean novoJ) {
        switch (tecla) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_UP, KeyEvent.VK_W -> explorarSelecionado = true;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_DOWN, KeyEvent.VK_S -> explorarSelecionado = false;
            case KeyEvent.VK_K, KeyEvent.VK_ESCAPE -> perguntaAberta = false;
            case KeyEvent.VK_J, KeyEvent.VK_ENTER -> {
                if (novoJ || tecla == KeyEvent.VK_ENTER) {
                    if (explorarSelecionado) pedidoExplorar.set(true);
                    perguntaAberta = false;
                }
            }
            default -> { }
        }
    }

    private static BufferedImage prepararMapaMaritimo(BufferedImage original, int margem, int marExtra) {
        var mar = new BufferedImage(original.getWidth(), original.getHeight() + marExtra, BufferedImage.TYPE_INT_ARGB);
        Graphics desenho = mar.createGraphics();
        try {
            desenho.setColor(new Color(original.getRGB(PontoDesembarque.PIER_PRINCIPAL_MAR_X_ORIGINAL + margem,
                    PontoDesembarque.PIER_PRINCIPAL_MAR_Y_ORIGINAL + margem), true));
            desenho.fillRect(0, 0, mar.getWidth(), marExtra);
            desenho.drawImage(original, 0, marExtra, null);
            // O barco atracado está pintado sobre o mapa terrestre, junto ao cais.
            int margemY = margem + marExtra;
            desenho.fillRect(75 + margem, margemY + 56, 23, 6);
            desenho.fillRect(69 + margem, margemY + 62, 29, 5);
            desenho.fillRect(74 + margem, margemY + 67, 24, 3);
        } finally {
            desenho.dispose();
        }
        return mar;
    }

    void partir() {
        PontoDesembarque ponto = barco.getPontoAtracado();
        Atracadouro origem = atracadouros[ponto == null ? 0 : ponto.ordinal() + 1];
        x = origem.x();
        y = origem.y();
        rumo = Rumo.DIREITA;
        for (Rumo direcao : Rumo.values()) {
            if (podeNavegar(x, y, direcao)) {
                rumo = direcao;
                break;
            }
        }
        iniciarManobra(Etapa.SAIDA_MANUAL, origem);
        Game.sceneManager.mostrarNavegacao(this);
        atualizarCameraDaManobra();
    }

    private void iniciarManobra(Etapa novaEtapa, Atracadouro local) {
        localDaManobra = local;
        tempo = 0;
        navegando = false;
        pedidoAtracacao.set(false);
        var cais = caisDaManobra();
        limiteManobra = cais == null ? pier.limiteDaManobra() : cais.limiteDaManobra(barco);
        limiteRio = cais == null ? 0 : cais.limiteDoRio();
        deslocamentoManobra = novaEtapa == Etapa.SAIDA_MANUAL ? 0 : limiteManobra;
        velocidadeManobra = 0;
        etapa = novaEtapa;
        if (novaEtapa == Etapa.APROXIMANDO) {
            atualizarCameraDaManobra();
            audios.Audio.tocarManobraBarco();
        }
    }

    private CaisDeDesembarque caisDaManobra() {
        return localDaManobra.ponto() == null ? null : Game.sceneManager.getCais(localDaManobra.ponto());
    }

    private void finalizarAtracacao() {
        if (cabine.voltarDaAtracacao()) {
            barco.atracarEm(localDaManobra.ponto());
            audios.Audio.pararSomManobraBarco();
        }
    }

    public boolean emManobra() {
        return etapa == Etapa.SAIDA_MANUAL || etapa == Etapa.APROXIMANDO || etapa == Etapa.RE_MANUAL;
    }

    public boolean aceitaDirecao() { return etapa != Etapa.APROXIMANDO; }
    @Override public boolean ambienteFechado() { return true; }
    @Override protected boolean recebeLuzDaLua() { return true; }
    @Override public boolean permiteConstrucao() { return false; }

    private Atracadouro encontrarAtracadouro() {
        if (etapa != Etapa.NO_MAR) return null;
        Atracadouro maisProximo = null;
        double menorDistancia = DISTANCIA_ATRACAR * DISTANCIA_ATRACAR;
        for (Atracadouro local : atracadouros) {
            double dx = x - local.x(), dy = y - local.y();
            double distancia = dx * dx + dy * dy;
            if (distancia <= menorDistancia) {
                maisProximo = local;
                menorDistancia = distancia;
            }
        }
        return maisProximo;
    }

    public boolean podeAtracarNaOficina() {
        return etapa == Etapa.SAIDA_MANUAL && limiteRio < 0 && Math.abs(deslocamentoManobra) <= 26;
    }

    @Override
    public boolean temPortaEmContato(Player player) {
        return podeAtracarNaOficina() || encontrarAtracadouro() != null;
    }

    @Override
    public boolean interagirPorta(Player player) {
        return temPortaEmContato(player) && pedidoAtracacao.compareAndSet(false, true);
    }

    @Override
    public void tick() {
        if (explorando()) return;
        barco.atualizarFlutuacao();
        if (emManobra()) {
            if (pedidoAtracacao.getAndSet(false) && podeAtracarNaOficina()) {
                finalizarAtracacao();
                return;
            }
            atualizarManobra();
            return;
        }
        if (perguntaAberta) return;
        if (pedidoExplorar.getAndSet(false)) {
            if (Game.sceneManager.irPara(cabine, cabine.getEntradaX(), cabine.getEntradaY()))
                etapa = Etapa.EXPLORANDO;
            return;
        }
        if (pedidoAtracacao.getAndSet(false)) {
            Atracadouro destino = encontrarAtracadouro();
            if (destino != null) {
                iniciarManobra(Etapa.APROXIMANDO, destino);
                return;
            }
        }
        int dx = (jogador.right ? 1 : 0) - (jogador.left ? 1 : 0);
        int dy = (jogador.down ? 1 : 0) - (jogador.up ? 1 : 0);
        movimentarNoMar(dx, dy);
    }

    private void movimentarNoMar(int dx, int dy) {
        double velocidade = VELOCIDADE * barco.fatorVelocidadeEmMarAberto();
        double passo = dx != 0 && dy != 0 ? velocidade / Math.sqrt(2) : velocidade;
        double diferencaX = dx * passo - velocidadeX;
        double diferencaY = dy * passo - velocidadeY;
        double variacao = Math.hypot(diferencaX, diferencaY);
        double limite = dx == 0 && dy == 0 ? FRENAGEM_MAR : ACELERACAO_MAR;
        double progresso = variacao > limite ? limite / variacao : 1;
        velocidadeX += diferencaX * progresso;
        velocidadeY += diferencaY * progresso;

        navegando = avancarNoMar(velocidadeX, velocidadeY);
        if (!navegando) {
            if (avancarNoMar(velocidadeX, 0)) navegando = true;
            else velocidadeX = 0;
            if (avancarNoMar(0, velocidadeY)) navegando = true;
            else velocidadeY = 0;
        }
        movimentoVisual.registrar(this, x, y);
    }

    private boolean avancarNoMar(double deltaX, double deltaY) {
        if (deltaX == 0 && deltaY == 0) return false;
        double destinoX = x + deltaX, destinoY = y + deltaY;
        Rumo preferido = Math.abs(deltaX) >= Math.abs(deltaY)
                ? deltaX > 0 ? Rumo.DIREITA : Rumo.ESQUERDA
                : deltaY < 0 ? Rumo.CIMA : Rumo.BAIXO;
        if (podeNavegar(destinoX, destinoY, preferido)) rumo = preferido;
        else if (preferido == rumo || !podeNavegar(destinoX, destinoY, rumo)) return false;
        x = destinoX;
        y = destinoY;
        return true;
    }

    private void atualizarManobra() {
        if (etapa == Etapa.APROXIMANDO) {
            double t = ++tempo / (double) TICKS_APROXIMACAO;
            double suave = t * t * (3 - 2 * t);
            deslocamentoManobra = limiteManobra + (DISTANCIA_DA_RE - limiteManobra) * suave;
            if (tempo >= TICKS_APROXIMACAO) {
                etapa = Etapa.RE_MANUAL;
                audios.Audio.pararSomManobraBarco();
            }
        } else {
            int direcao = ((jogador.right || jogador.up) ? 1 : 0) - ((jogador.left || jogador.down) ? 1 : 0);
            double alvo = direcao > 0 ? VELOCIDADE_FRENTE : direcao < 0 ? -VELOCIDADE_RE : 0;
            if (alvo == 0) {
                if (velocidadeManobra != 0) audios.Audio.pararSomManobraBarco();
                velocidadeManobra = 0;
            } else {
                if (velocidadeManobra == 0) audios.Audio.tocarManobraBarco();
                if (alvo * velocidadeManobra < 0) velocidadeManobra = 0;
                velocidadeManobra += Math.clamp(alvo - velocidadeManobra, -.18, .18);
            }
            int inicioCanal = etapa == Etapa.SAIDA_MANUAL ? limiteRio : 0;
            deslocamentoManobra = Math.clamp(deslocamentoManobra + velocidadeManobra, inicioCanal, limiteManobra);
            if (deslocamentoManobra >= limiteManobra && direcao > 0) {
                audios.Audio.pararSomManobraBarco();
                iniciarMarAberto();
                return;
            }
            if (inicioCanal == 0 && deslocamentoManobra <= 0 && direcao < 0) finalizarAtracacao();
        }
        atualizarCameraDaManobra();
    }

    private void atualizarCameraDaManobra() {
        var cais = caisDaManobra();
        int deslocamento = deslocamentoDaManobra();
        if (cais == null) pier.posicionarCameraManobra(jogador, deslocamento);
        else cais.posicionarCameraManobra(jogador, barco, deslocamento);
    }

    int deslocamentoDaManobra() {
        return (int) Math.round(deslocamentoManobra);
    }

    private boolean podeNavegar(double centroX, double centroY, Rumo direcao) {
        BufferedImage sprite = imagemDoBarco(direcao);
        int largura = sprite.getWidth(), altura = sprite.getHeight();
        int esquerda = (int) Math.round(centroX) - largura / 2;
        int topo = (int) Math.round(centroY) - altura / 2;
        if (esquerda < 0 || topo < 0 || esquerda + largura > mapa.getWidth() || topo + altura > mapa.getHeight())
            return false;
        for (int sy = 0; sy < altura; sy++) {
            for (int sx = 0; sx < largura; sx++) {
                if (sprite.getRGB(sx, sy) >>> 24 == 0) continue;
                int px = direcao == Rumo.ESQUERDA ? largura - 1 - sx : sx;
                int py = direcao == Rumo.BAIXO ? altura - 1 - sy : sy;
                if (!WorldMap.ehAzulDaAgua(mapa.getRGB(esquerda + px, topo + py) & 0xffffff)) return false;
            }
        }
        return true;
    }

    private static BufferedImage imagemDoBarco(Rumo direcao) {
        return direcao == Rumo.CIMA || direcao == Rumo.BAIXO ? VERTICAL : HORIZONTAL;
    }


    private int posicaoVisualX() {
        return (int) Math.round(movimentoVisual.x(this, x, Game.getFracaoVisual()));
    }

    private int posicaoVisualY() {
        return (int) Math.round(movimentoVisual.y(this, y, Game.getFracaoVisual()));
    }

    private int cameraX(int xVisual) {
        return Math.clamp(xVisual - Game.CANVASWIDTH / 2, 0, mapa.getWidth() - Game.CANVASWIDTH);
    }

    private int cameraY(int yVisual) {
        return Math.clamp(yVisual - Game.CANVASHEIGHT / 2, 0, mapa.getHeight() - Game.CANVASHEIGHT);
    }

    @Override
    public Point getCentroPlayerNaTela(Player player) {
        if (emManobra()) {
            var cais = caisDaManobra();
            return cais == null ? pier.getCentroPlayerNaTela(player) : cais.getCentroPlayerNaTela(player);
        }
        int xVisual = posicaoVisualX(), yVisual = posicaoVisualY();
        return new Point(xVisual - cameraX(xVisual), yVisual - cameraY(yVisual));
    }

    @Override
    public void render(Graphics g) {
        if (emManobra()) {
            Graphics painel = g.create();
            var cais = caisDaManobra();
            int deslocamento = deslocamentoDaManobra();
            try {
                if (cais == null) pier.renderizarManobra(g, deslocamento);
                else cais.renderizarManobra(g, barco, deslocamento);
                String ajuda = switch (etapa) {
                    case APROXIMANDO -> limiteRio < 0 ? "Aproximando da oficina náutica" : "Aproximando do píer";
                    case RE_MANUAL -> "A / ←  Dê ré até encostar no píer";
                    default -> limiteRio < 0
                            ? podeAtracarNaOficina() ? input.Dicas.texto("A  Rio  ·  J  Atracar  ·  D  Mar") : "A  Rio  ·  D  Mar"
                            : "D / →  Frente     A / ←  Ré";
                };
                CenarioDoAbrigo.placa(painel, ajuda, Game.CANVASWIDTH / 2, Game.CANVASHEIGHT - 24);
            } finally {
                painel.dispose();
            }
            return;
        }

        int xVisual = posicaoVisualX(), yVisual = posicaoVisualY();
        int cameraX = cameraX(xVisual), cameraY = cameraY(yVisual);
        g.drawImage(quadrosMapa[tiles.Mar.quadroReflexosNoMapa()], -cameraX, -cameraY, null);
        if(Game.inventoryMenuAtivo!=null){
            int destino=Game.inventoryMenuAtivo.getInventory().jornada().lareira();
            if(destino==1 || destino==2){
                var porto=atracadouros[destino==1?PontoDesembarque.VILAREJO.ordinal()+1:0];
                CenarioDoAbrigo.placa(g,destino==1?"▼ Vilarejo":"▼ Farol da vovó",porto.x()-cameraX,porto.y()-cameraY-12);
            }
        }
        Point centro = new Point(xVisual - cameraX, yVisual - cameraY);
        BufferedImage sprite = imagemDoBarco(rumo);
        int largura = sprite.getWidth(), altura = sprite.getHeight();
        int px = centro.x - largura / 2, py = centro.y - altura / 2;
        if (navegando) {
            desenharRastro(g, centro);
        }
        boolean espelharX = rumo == Rumo.ESQUERDA;
        boolean espelharY = rumo == Rumo.BAIXO;
        var casco = (java.awt.Graphics2D) g.create();
        try {
            casco.transform(barco.transformacaoBalanco(centro.x, centro.y, 0.5));
            SpritePixel.desenhar(casco, sprite,
                    espelharX ? px + largura : px, espelharY ? py + altura : py,
                    espelharX ? px : px + largura, espelharY ? py : py + altura,
                    0, 0, largura, altura, null);
        } finally {
            casco.dispose();
        }
        Game.cicloDiaNoite.renderEscuridao(g, centro, this, jogador);
        Atracadouro proximo = encontrarAtracadouro();
        if (proximo != null) CenarioDoAbrigo.placa(g, input.Dicas.texto("J  Atracar · ") + proximo.nome(),
                proximo.x() - cameraX, Math.max(18, proximo.y() - cameraY - 15));
        if (perguntaAberta) desenharPergunta(g);
    }

    private void desenharRastro(Graphics g, Point centro) {
        int x = centro.x;
        int y = centro.y;
        g.setColor(new Color(144, 207, 252));
        switch (rumo) {
            case DIREITA, ESQUERDA -> {
                int tras = rumo == Rumo.DIREITA ? -1 : 1;
                g.fillRect(x + tras * 19 - 2, y + 2, 5, 1);
                g.fillRect(x + tras * 25 - 2, y + 4, 4, 1);
            }
            case CIMA, BAIXO -> {
                int tras = rumo == Rumo.CIMA ? 1 : -1;
                g.fillRect(x - 2, y + tras * 18, 5, 1);
                g.fillRect(x - 4, y + tras * 22, 3, 1);
                g.fillRect(x + 2, y + tras * 22, 3, 1);
            }
        }
    }

    private void desenharPergunta(Graphics g) {
        Graphics painel = g.create(168, 129, 304, 103);
        try {
            painel.setColor(new Color(23, 26, 33));
            painel.fillRect(0, 0, 304, 103);
            painel.setColor(new Color(220, 187, 130));
            painel.drawRect(0, 0, 303, 102);
            painel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            painel.drawString("Você quer andar dentro do barco?", 36, 24);
            painel.translate(0, 25);
            BarcoInterior.desenharOpcao(painel, 13, "Sim", new Color(38, 120, 66), explorarSelecionado);
            BarcoInterior.desenharOpcao(painel, 156, "Não", new Color(156, 49, 53), !explorarSelecionado);
            painel.setColor(Color.WHITE);
            painel.drawString(input.Dicas.texto("Setas  ·  J confirmar  ·  K voltar"), 46, 64);
        } finally {
            painel.dispose();
        }
    }
}
