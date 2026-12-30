package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import entidades.Player;
import graficos.SpritePixel;
import inventario.Hotbar;
import main.Game;
import objetos.Pedra;
import objetos.arvores.ArvoreQuadrada;
import plataformas.PlataformaAtravessavel;

final class RegiaoExploravel extends CenarioDoAbrigo {
    private static final int PISO = 300;
    private static final int LARGURA_VILA_ANTIGA = 1380;
    private static final int BASE = 392;
    private static final int ESCALA = 2;

    private record Paleta(int ceu, int distante, int proxima, int terra, int borda) {}

    final RegiaoMapa regiao;
    static final int CARROCA_NICO=1364;
    private veiculos.Carroca mostruario;
    private boolean alugada;
    private int checarAluguel;
    void atualizarAluguel(boolean valor){alugada=valor;checarAluguel=30;}
    boolean pertoDaCarroca(Player p){
        return regiao==RegiaoMapa.VILAREJO && !alugada && !p.estaPuxandoCarroca()
            && Math.abs(p.getHitbox().getMaxY()-PISO)<50 && p.getHitbox().intersects(CARROCA_NICO-8,PISO-75,162,75);
    }
    private final RioLateral rio;
    @Override NadoCosteiro nadoParaSave() { return rio == null ? null : rio.nadoParaSave(); }
    private final List<Rectangle> patamares = new ArrayList<>();
    private final BufferedImage arte;
    private final Color ceu;

    RegiaoExploravel(Player jogador, Hotbar hotbar, RegiaoMapa regiao) {
        super(jogador, hotbar, regiao.largura, PISO);
        this.regiao = regiao;
        if(regiao==RegiaoMapa.VILAREJO){
            mostruario=new veiculos.Carroca(CARROCA_NICO,PISO+12-(int)(32*Game.WORLD_SCALE));
            plataformas.set(0,ArteVilarejo.SOLO);
            plataformas.add(ArteVilarejo.MORRO);
        }
        rio = regiao == RegiaoMapa.LAGOA_DO_RIO || regiao == RegiaoMapa.PONTE_DO_VILAREJO
                ? new RioLateral(regiao.largura, regiao == RegiaoMapa.PONTE_DO_VILAREJO) : null;
        if (rio != null) {
            plataformas.clear();
            plataformas.add(rio.leito);
            if (rio.tablado != null) plataformas.add(rio.tablado);
        }
        adicionarPatamares();
        semearRecursos();
        if(regiao==RegiaoMapa.FLORESTA_DO_RIO)garantirLongarinaLenhador(236,PISO);
        if(regiao==RegiaoMapa.VILAREJO) garantirLongarinaLenhador(LONGARINA_X,PISO);
        Paleta paleta = paleta(regiao.paisagem);
        ceu = new Color(paleta.ceu);
        arte = regiao == RegiaoMapa.VILAREJO
                ? ArteVilarejo.criar(regiao.largura / ESCALA, BASE / ESCALA, PISO / ESCALA)
                : criarPaisagem(paleta);
    }

    private void adicionarPatamares() {
        if (regiao.paisagem != RegiaoMapa.Paisagem.MONTANHA && regiao.paisagem != RegiaoMapa.Paisagem.ROCHA
                && regiao != RegiaoMapa.MONTANHA_DO_RIO) return;
        for (int i = 0; i < 5; i++) {
            int x = regiao.largura / 2 - 330 + i * 132;
            int y = PISO - 40 - Math.min(i, 4 - i) * 37;
            var area = new Rectangle(x, y, 148, 12);
            patamares.add(area);
            plataformas.add(new PlataformaAtravessavel(x, y, area.width));
        }
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave dados, String chave, save.ContextoMundo contexto) {
        Runnable restaurar = super.prepararEstadoMundo(dados, chave, contexto);
        if(regiao==RegiaoMapa.FLORESTA_DO_RIO)return ()->{restaurar.run();garantirLongarinaLenhador(236,PISO);};
        if (regiao != RegiaoMapa.VILAREJO) return restaurar;
        return () -> {
            restaurar.run();
            coletorItens.retirarPremioAntigo();
            coletorItens.retirarLixoNatural();
            var sorteio = new SplittableRandom(7429L + regiao.ordinal());
            garantirLongarinaLenhador(LONGARINA_X,PISO);
            objetos.removeIf(o -> o instanceof objetos.arvores.Toco
                    || o instanceof ArvoreQuadrada a && a.getEstado()==ArvoreQuadrada.Estado.EM_PE);
            // Mantém a sequência usada para localizar as pedras das partidas antigas.
            for(int i=0;i<regiao.arvores;i++) posicaoArvore(i,sorteio);
            if (!dados.contem(chave + ".vilaAmpliada")) {
                for (int i=0; i<regiao.pedras; i++) {
                    int antigo=dados.contem(chave+".pracaLivre")
                            ? pedraNaEntrada(i,LARGURA_VILA_ANTIGA)
                            : 80+(LARGURA_VILA_ANTIGA-170)*i/regiao.pedras+sorteio.nextInt(30);
                    for (var obj : objetos)
                        if (obj instanceof Pedra && obj.getX()==antigo && obj.getY()==PISO-32)
                            obj.setX(pedraNaEntrada(i,regiao.largura));
                }
            }
        };
    }

    @Override public void salvarEstadoMundo(save.DadosSave dados, String chave) {
        super.salvarEstadoMundo(dados,chave);
        if (regiao == RegiaoMapa.VILAREJO) {
            dados.logico(chave + ".pracaLivre", true);
            dados.logico(chave + ".vilaAmpliada", true);
        }
    }

    private int pedraNaEntrada(int i,int largura) {
        return i < 3 ? 52 + i * 112 : largura - 84 - (i - 3) * 180;
    }

    private int posicaoArvore(int i, SplittableRandom sorteio) {
        return 100 + (regiao.largura - 240) * i / Math.max(1, regiao.arvores) + sorteio.nextInt(55);
    }

    private void semearRecursos() {
        var sorteio = new SplittableRandom(7429L + regiao.ordinal());
        for (int i = 0; i < regiao.arvores; i++) {
            if(regiao==RegiaoMapa.VILAREJO) break;
            int x = regiao==RegiaoMapa.FLORESTA_DO_RIO ? 390+i*126 : posicaoArvore(i, sorteio);
            if (regiao.paisagem == RegiaoMapa.Paisagem.PONTE && x > regiao.largura / 4 && x < regiao.largura * 3 / 4)
                x = i % 2 == 0 ? 100 + i * 27 : regiao.largura - 140 - i * 27;
            if (rio != null && x > 130 && x < regiao.largura - 130) continue;
            objetos.add(new ArvoreQuadrada(x, PISO - 224, 160, 112, null));
        }
        for (int i = 0; i < regiao.pedras; i++) {
            int x = 80 + (regiao.largura - 170) * i / Math.max(1, regiao.pedras) + sorteio.nextInt(30);
            if (regiao == RegiaoMapa.VILAREJO) x = pedraNaEntrada(i,regiao.largura);
            if (rio != null && x > 135 && x < regiao.largura - 135) continue;
            int y = PISO;
            if (!patamares.isEmpty() && i % 3 == 0) {
                Rectangle area = patamares.get(i % patamares.size());
                x = area.x + 12 + sorteio.nextInt(area.width - 44);
                y = area.y;
            }
            Pedra.Veio veio = switch (regiao.paisagem) {
                case ROCHA, MONTANHA, RUINAS -> i % 5 == 1 ? Pedra.Veio.FERRO
                        : i % 5 == 3 ? Pedra.Veio.COBRE : Pedra.Veio.COMUM;
                default -> i % 6 == 4 ? Pedra.Veio.COBRE : Pedra.Veio.COMUM;
            };
            objetos.add(new Pedra(x, y - 32, veio));
        }
    }

    void entrarPeloMapa(Player jogador) {
        posicionarNaEntrada(jogador, regiao == RegiaoMapa.VILAREJO ? 64 : 42, PISO);
        jogador.direcaoAtual = jogador.direita;
        if (rio != null) rio.entrar(jogador, Game.sceneManager != null && Game.sceneManager.getWorldMap().estaNaJangada());
    }

    @Override public boolean usaSomDePassoNaMadeira(){
        var pes=player.getHitbox();
        if(Math.abs(pes.getMaxY()-PISO)>3)return false;
        int margem=rio!=null && rio.tablado!=null?140:regiao.largura/5;
        return (rio!=null && rio.tablado!=null || regiao.paisagem==RegiaoMapa.Paisagem.PONTE)
            && pes.getCenterX()>=margem && pes.getCenterX()<=regiao.largura-margem;
    }

    @Override public boolean jogadorEstaNaAgua() { return rio != null && rio.nadando(); }

    @Override public boolean objetoNaAgua(java.awt.Rectangle corpo) {
        return rio != null && tocaColunaDeAgua(corpo, RioLateral.AGUA, rio.leito.alturaEm((int) corpo.getCenterX()));
    }

    @Override public boolean comandoJangada(boolean sair) {
        return rio != null && rio.comando(player, getHotbarSave(), sair, getPlataformasTiles());
    }

    @Override void salvarEstadoLocal(save.DadosSave dados) {
        super.salvarEstadoLocal(dados);
        if (rio != null) rio.salvarEmbarque(dados);
    }

    @Override void restaurarEstadoLocal(save.DadosSave dados) {
        if (rio != null) rio.restaurarEmbarque(dados, player, getPlataformasTiles());
        super.restaurarEstadoLocal(dados);
    }

    @Override public boolean permiteReceitaConstrucao(int receita) {
        if (receita == plataformaTiles.ProjetoJangada.RECEITA_CONSTRUTOR) return rio != null;
        return super.permiteReceitaConstrucao(receita);
    }

    @Override public java.awt.Rectangle destinoConstrucaoEdicao(objetos.Objeto projeto, int mouseX, int mouseY) {
        if (projeto instanceof plataformaTiles.ProjetoJangada) {
            return new java.awt.Rectangle(mouseX - projeto.getWidth() / 2, RioLateral.AGUA - 2,
                    projeto.getWidth(), projeto.getHeight());
        }
        return super.destinoConstrucaoEdicao(projeto, mouseX, mouseY);
    }

    @Override public boolean localLivreSobreSuperficie(objetos.Objeto projeto, Player jogador,
            java.awt.Rectangle area, boolean permitirSobreporJogador) {
        if (projeto instanceof plataformaTiles.ProjetoJangada) {
            return rio != null && rio.cabeProjeto(area)
                    && getPlataformasTiles().stream().noneMatch(outro -> outro != projeto
                            && !outro.estaDestruido() && outro.getHitbox().intersects(area));
        }
        return super.localLivreSobreSuperficie(projeto, jogador, area, permitirSobreporJogador);
    }

    @Override protected void atualizarMovimentoDoJogador() {
        if (rio == null || !rio.mover(player)) super.atualizarMovimentoDoJogador();
    }

    @Override protected void aplicarGravidadeAoJogador() {
        if (rio != null && rio.ajustar(player)) return;
        double pes = player.getHitbox().getMaxY();
        super.aplicarGravidadeAoJogador();
        if (rio != null) rio.entradaNaAgua(player, pes);
    }

    @Override public void renderizarProfundidade(Graphics g) {
        if (rio != null) rio.renderHud(g, player);
    }

    private final OficinaFerreiro ferreiro = new OficinaFerreiro();
    private boolean pertoFerreiro(Player p){
        return regiao==RegiaoMapa.VILAREJO && p.getHitbox().intersects(OficinaFerreiro.X-50,ArteVilarejo.ALTO-84,100,84)
                && podeInteragir(p) && !p.estaPuxandoCarroca() && !p.celebrandoPremio()
                && !p.segurando && !p.temTransporteTroncos() && !temItemColetavel(p);
    }
    private static final int LENHADOR_X = 608;
    private static final int LONGARINA_X = LENHADOR_X + 72;
    private boolean aulaNaFloresta() {
        return regiao==RegiaoMapa.FLORESTA_DA_MONTANHA && Game.inventoryMenuAtivo!=null
                && Game.inventoryMenuAtivo.getInventory().jornada().aulaDisponivel();
    }
    private int posicaoLenhador() { return aulaNaFloresta() ? 152 : LENHADOR_X; }
    private static final Rectangle CORPO_LENHADOR=new Rectangle(LENHADOR_X-26,PISO-82,52,82);

    private boolean podeFalar(Player p){
        return (aulaNaFloresta() ? p.getHitbox().intersects(posicaoLenhador()-26,PISO-82,52,82)
                : regiao==RegiaoMapa.VILAREJO && CORPO_LENHADOR.intersects(p.getHitbox()))
                && podeInteragir(p) && !p.celebrandoPremio() && !p.segurando && !p.temTransporteTroncos()
                && !temItemColetavel(p) && !temObjetoSoltoParaPegar(p);
    }

    private void lancarPremio(inventario.JornadaLenhador jornada){
        if(!jornada.premioPendente() || coletorItens.temPremio())return;
        var premio=new items.ItemColetavel(0,0,jornada.premio());
        premio.marcarPremio();
        int destinoY=PISO-(int)premio.getCorpoParaApoio().getMaxY();
        premio.iniciarLancamento(LENHADOR_X-premio.getWidth()/2,PISO-54,
                LENHADOR_X-44-premio.getWidth()/2,destinoY,32,46);
        premio.configurarQuiques(2,9);
        coletorItens.adicionar(premio);
        audios.Audio.tocarSim();
    }
    private boolean naPortaLenhador(Player p) {
        return regiao == RegiaoMapa.VILAREJO && p.getHitbox().intersects(426, PISO-84, 40, 84);
    }

    @Override public boolean temPortaEmContato(Player p){
        return naPortaLenhador(p) || super.temPortaEmContato(p);
    }

    @Override public boolean interagirPorta(Player p) {
        boolean loja=regiao==RegiaoMapa.VILAREJO && p.getHitbox().intersects(FerroVelho.PORTA-42,PISO-84,84,84);
        if (!loja && !naPortaLenhador(p)) return super.interagirPorta(p);
        if (p.estaPuxandoCarroca() || p.estaUsandoFerramenta() || p.pegando || p.colocando || p.pegandoItem) return false;
        return loja ? Game.sceneManager.entrarFerroVelho() : Game.sceneManager.entrarCasaLenhador();
    }

    private volatile boolean conversaSolicitada;
    @Override List<Rectangle> telhadosDasCasas(){
        var tetos=super.telhadosDasCasas();
        if(regiao==RegiaoMapa.VILAREJO){
            tetos.add(ArteVilarejo.TOLDO);
            tetos.add(new Rectangle(328,PISO-147,254,2));
            tetos.add(new Rectangle(FerroVelho.PORTA-175,PISO-149,318,2));
            tetos.add(new Rectangle(OficinaFerreiro.X-330,ArteVilarejo.ALTO-147,258,2));
            tetos.add(new Rectangle(OficinaFerreiro.X-29,ArteVilarejo.ALTO-133,389,2));
        }
        return tetos;
    }

    private int tempoFeirante;
    private boolean pertoFeirante(Player p){
        return regiao==RegiaoMapa.VILAREJO && p.getHitbox().intersects(ArteVilarejo.FEIRANTE-76,PISO-70,152,70)
            && podeInteragir(p) && !p.estaPuxandoCarroca() && !p.segurando && !p.temTransporteTroncos();
    }
    boolean interagirFeirante(Player p,inventario.InventoryMenu menu){
        return pertoFeirante(p) && menu.abrirFrutaria();
    }

    private boolean comNico;
    private boolean pertoNico(Player p){
        return regiao==RegiaoMapa.VILAREJO && p.getHitbox().intersects(FerroVelho.NICO-42,PISO-82,84,82)
                && podeInteragir(p) && !p.estaPuxandoCarroca() && !p.segurando
                && !p.temTransporteTroncos() && !p.celebrandoPremio() && !temItemColetavel(p);
    }

    @Override public boolean falarComLenhador(Player jogador) {
        if (Game.inventoryMenuAtivo == null || (regiao!=RegiaoMapa.VILAREJO && !aulaNaFloresta())) return false;
        if(Rota.ativa() && !Game.inventoryMenuAtivo.getInventory().jornada().falando() && !pertoFerreiro(jogador))return false;
        if (!Game.inventoryMenuAtivo.getInventory().jornada().falando() && !podeFalar(jogador) && !pertoFerreiro(jogador) && !pertoNico(jogador)) return false;
        conversaSolicitada = true;
        return true;
    }

    @Override public void tick() {
        if(regiao==RegiaoMapa.VILAREJO){if(Rota.ativa() && --checarAluguel<=0)atualizarAluguel(Game.sceneManager.temAluguel());ferreiro.tick(player);tempoFeirante=(tempoFeirante+1)%720;}
        if ((regiao==RegiaoMapa.VILAREJO || aulaNaFloresta()) && Game.inventoryMenuAtivo!=null) {
            var jornada=Game.inventoryMenuAtivo.getInventory().jornada();
            if(player.celebrandoPremio()){player.avancarPremio();return;}
            jornada.orientarAposPremio();
            jornada.atualizarFala();
            if(comNico){
                if(conversaSolicitada && jornada.falando())jornada.avancarFala();
                conversaSolicitada=false;
                if(!jornada.falando()){
                    comNico=false;
                    Game.inventoryMenuAtivo.abrirFerroVelho();
                }
                return;
            }
            if (jornada.falando()) {
                if (conversaSolicitada) {
                    conversaSolicitada=false;
                    jornada.avancarFala();
                }
                return;
            }
            lancarPremio(jornada);
            if (jornada.menu()!=null && (jornada.menu().doBento() ? !pertoFerreiro(player) : !CORPO_LENHADOR.intersects(player.getHitbox()))) jornada.fechar();
            var menu=jornada.menu();
            if (menu!=null) { menu.tick(); return; }
            
        }
        if (conversaSolicitada) {
            conversaSolicitada = false;
            if(pertoNico(player)){
                player.iniciarIdleAoEntrar();
                comNico=true;
                Game.sceneManager.conversarComNico();
                return;
            }
            if(pertoFerreiro(player)){
                player.iniciarIdleAoEntrar();
                Game.inventoryMenuAtivo.getInventory().jornada().conversarBento();
                return;
            }
            if (podeFalar(player)) {
                player.iniciarIdleAoEntrar();
                var jornada=Game.inventoryMenuAtivo.getInventory().jornada();
                if(aulaNaFloresta()) jornada.ensinarCorte();
                else jornada.conversar();
                return;
            }
        }
        super.tick();
    }

    @Override public void render(Graphics g) {
        super.render(g);
        if ((regiao == RegiaoMapa.VILAREJO || aulaNaFloresta()) && Game.inventoryMenuAtivo != null)
            inventario.DialogoLenhador.desenhar(g, (int)Math.round((posicaoLenhador()-getCameraRenderX())*getZoom()),
                    (int)Math.round((PISO-82-getCameraRenderY())*getZoom()), podeFalar(player),
                    player, Game.inventoryMenuAtivo.getInventory().jornada());
    }

    @Override protected void desenharJogadorNoCenario(Graphics g) {
        if (rio != null) rio.renderJogador(g, player);
        else super.desenharJogadorNoCenario(g);
    }

    RegiaoExploravel criarModeloInicial() {
        return new RegiaoExploravel(player, getHotbarSave(), regiao);
    }

    @Override protected boolean solicitarSaidaPelaBorda(boolean direita) {
        if (!super.solicitarSaidaPelaBorda(direita)) return false;
        var mapa = Game.sceneManager.getWorldMap();
        if (regiao == RegiaoMapa.FLORESTA_DA_MONTANHA) mapa.prepararRetornoDaFlorestaDaMontanha(direita);
        if (rio != null) mapa.prepararRetornoDeMargem(regiao, direita);
        return true;
    }

    @Override protected boolean permiteSaidaPelasBordas() { return true; }
    @Override protected int getLimiteInferiorVisivel() { return rio == null ? BASE : RioLateral.FUNDO + 53; }
    @Override public int getLimiteSuperiorVisivel(){
        return super.getLimiteSuperiorVisivel()-(regiao==RegiaoMapa.VILAREJO?PISO-ArteVilarejo.CUME:0);
    }
    @Override protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        if(regiao==RegiaoMapa.VILAREJO){
            var corpo=jogador.getHitbox();
            int x=(int)corpo.getCenterX();
            int solo=ArteVilarejo.SOLO.alturaEm(x);
            double alvo=solo;
            if(x>=ArteVilarejo.MORRO.getX() && x<ArteVilarejo.MORRO.getX()+ArteVilarejo.MORRO.getWidth())
                alvo=Math.min(solo,Math.max(ArteVilarejo.MORRO.alturaEm(x),corpo.getMaxY()+12));
            return super.getLimiteSuperiorVisivel()+alvo-PISO;
        }
        if (rio == null) return super.getTopoCameraDesejado(jogador, alturaVisivel);
        return Math.max(0, jogador.getYPreciso() + 48 - alturaVisivel * .65);
    }
    @Override public int getLimiteInferiorConstrucao() { return PISO; }

    @Override public double getZoom() {
        return regiao == RegiaoMapa.VILAREJO ? engine.EscalaPixel.zoomCompativel(0.75,Game.WORLD_SCALE,Game.getEscalaApresentacao()) : super.getZoom();
    }

    @Override protected void renderizarItensNoChao(Graphics g){
        super.renderizarItensNoChao(g);
        Rota.desenharQuebra(g,this,player);
    }

    @Override protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, ceu);
        if (regiao == RegiaoMapa.VILAREJO) renderizarAstros(g, PISO - 114);
        SpritePixel.desenhar(g, arte, 0, BASE-arte.getHeight()*ESCALA, regiao.largura, arte.getHeight()*ESCALA, null);
        if (regiao == RegiaoMapa.VILAREJO) {
            ferreiro.desenhar(g,ArteVilarejo.ALTO,player,pertoFerreiro(player) && Game.inventoryMenuAtivo!=null
                    && !Game.inventoryMenuAtivo.getInventory().jornada().falando());
            FerroVelho.fachada(g,PISO);
            if(Rota.ativa() && !alugada){
                mostruario.render(g);
                if(pertoDaCarroca(player) && !Game.inventoryMenuAtivo.getInventory().jornada().falando())
                    placa(g,"J  Carroça",CARROCA_NICO+80,PISO-78);
            }
            ArteVilarejo.acessos(g,player);
            ArteVilarejo.animarFeirante(g,tempoFeirante);
            if(pertoFeirante(player))placa(g,"J  Frutas",ArteVilarejo.FEIRANTE,158);
            if(pertoNico(player) && !comNico && !Game.inventoryMenuAtivo.getInventory().jornada().falando())inventario.DialogoLenhador.conversa(g,FerroVelho.NICO,PISO-98);
            if (naPortaLenhador(player)) placa(g,"J  Casa do lenhador",446,PISO-100);
            inventario.DialogoLenhador.personagem(g, LENHADOR_X, PISO);
        }
        else renderizarAstros(g, PISO - 114);
        Rota.cenario(g,this);
        if (rio != null) {
            rio.desenharAgua(g);
            rio.desenharVeiculo(g, player);
            if (rio.tablado != null && player.getHitbox().getMaxY() <= PISO + 3)
                placa(g, "S + K  Descer da ponte", regiao.largura / 2, PISO - 82);
        }
        if (regiao == RegiaoMapa.FLORESTA_DA_MONTANHA) {
            if (aulaNaFloresta()) inventario.DialogoLenhador.personagem(g,posicaoLenhador(),PISO);
            placa(g, "←  Vale", 86, PISO - 78);
            placa(g, "Montanhas  →", regiao.largura - 100, PISO - 78);
        } else {
            placa(g, regiao.nome, 62, PISO - 78);
        }
    }

    private static Paleta paleta(RegiaoMapa.Paisagem paisagem) {
        return switch (paisagem) {
            case COSTA -> new Paleta(0x90dbd9, 0x75b5b9, 0x308998, 0x99724d, 0xf4cd8a);
            case MONTANHA -> new Paleta(0xa7c8d2, 0x869cae, 0x5f7183, 0x53505b, 0x877f77);
            case FLORESTA -> new Paleta(0x9ecdc0, 0x709d8a, 0x3d735b, 0x4b4836, 0x789448);
            case PONTE -> new Paleta(0x9ed3ca, 0x7aad9c, 0x50886f, 0x51483c, 0xc29766);
            case RIO -> new Paleta(0x93d1da, 0x72a9b5, 0x448392, 0x504e3a, 0x8c9a55);
            case ROCHA -> new Paleta(0xc4ccd0, 0x9b9d9c, 0x757b82, 0x51505a, 0x90877d);
            case RUINAS -> new Paleta(0xb3c8bb, 0x8da294, 0x627f6c, 0x514a41, 0x96936e);
            case VILA -> new Paleta(0x2ec6ff, 0x88ac8c, 0x5e876b, 0x69533e, 0xc59d68);
        };
    }

    private BufferedImage criarPaisagem(Paleta paleta) {
        int largura = regiao.largura / ESCALA;
        int piso = PISO / ESCALA;
        var imagem = new BufferedImage(largura, BASE / ESCALA, BufferedImage.TYPE_INT_RGB);
        var g = imagem.createGraphics();
        var sorteio = new SplittableRandom(1181L + regiao.ordinal() * 77L);
        try {
            g.setColor(ceu);
            g.fillRect(0, 0, largura, imagem.getHeight());
            g.setColor(new Color(235, 246, 232, 115));
            for (int x = 30; x < largura; x += 112) {
                int y = sorteio.nextInt(12, 38);
                g.fillRect(x, y + 4, 55, 4);
                g.fillRect(x + 11, y, 29, 4);
            }
            serras(g, largura, piso - 26, paleta.distante, sorteio, 48);
            serras(g, largura, piso - 8, paleta.proxima, sorteio, 30);
            if (rio == null) {
                desenharMarco(g, largura, piso, sorteio);
                g.setColor(new Color(paleta.terra));
                g.fillRect(0, piso, largura, imagem.getHeight() - piso);
                g.setColor(new Color(paleta.borda));
                g.fillRect(0, piso, largura, 4);
                for (int i = 0; i < largura / 3; i++) {
                    int x = sorteio.nextInt(largura);
                    int y = piso + sorteio.nextInt(4, imagem.getHeight() - piso);
                    g.fillRect(x, y, sorteio.nextInt(1, 4), 1);
                }
                if (regiao.paisagem == RegiaoMapa.Paisagem.PONTE) desenharPonte(g, largura, piso);
            }
            for (Rectangle area : patamares) {
                int x = area.x / ESCALA, y = area.y / ESCALA, w = area.width / ESCALA;
                g.setColor(new Color(paleta.terra));
                g.fillPolygon(new int[] {x, x + w, x + w - 12, x + 10}, new int[] {y, y, y + 9, y + 9}, 4);
                g.setColor(new Color(paleta.borda));
                g.fillRect(x, y, w, 3);
            }
        } finally {
            g.dispose();
        }
        return imagem;
    }

    private void serras(Graphics g, int largura, int base, int cor, SplittableRandom sorteio, int relevo) {
        g.setColor(new Color(cor));
        for (int x = -48; x < largura; x += 64) {
            int altura = sorteio.nextInt(relevo / 2, relevo);
            int pico = x + 30 + sorteio.nextInt(20);
            g.fillPolygon(new int[] {x, pico - 10, pico, pico + 11, x + 110},
                    new int[] {base, base - altura + 9, base - altura, base - altura + 6, base}, 5);
        }
        g.fillRect(0, base, largura, 150);
    }

    private void desenharMarco(Graphics g, int largura, int piso, SplittableRandom sorteio) {
        int meio = largura / 2;
        switch (regiao.paisagem) {
            case COSTA, RIO -> {
                g.setColor(new Color(0x327e9b));
                g.fillRect(0, piso - 35, largura, 35);
                g.setColor(new Color(0x8fd2d3));
                for (int i = 0; i < 27; i++) g.fillRect(sorteio.nextInt(largura), piso - sorteio.nextInt(2, 33), 11, 1);
                if (regiao == RegiaoMapa.MONTANHA_DO_RIO) {
                    g.setColor(new Color(0xc4e8e5));
                    g.fillPolygon(new int[] {meio - 22, meio, meio + 24, meio + 12},
                            new int[] {piso - 78, piso - 78, piso - 35, piso - 35}, 4);
                }
            }
            case FLORESTA -> {
                for (int x = 10; x < largura; x += 24) {
                    int altura = sorteio.nextInt(18, 58);
                    g.setColor(new Color(0x456452));
                    g.fillRect(x + 10, piso - altura, 3, altura);
                    g.setColor(new Color(0x315d4b));
                    g.fillPolygon(new int[] {x, x + 11, x + 23}, new int[] {piso - 12, piso - altura, piso - 12}, 3);
                }
            }
            case RUINAS -> {
                for (int i = -3; i <= 3; i++) {
                    int x = meio + i * 29;
                    int altura = sorteio.nextInt(13, 41);
                    g.setColor(new Color(0x424d4d));
                    g.fillRect(x, piso - altura, 15, altura);
                    g.setColor(new Color(0x99ab9a));
                    g.fillRect(x + 2, piso - altura + 2, 9, 2);
                    g.fillRect(x + 4, piso - altura + 6, 2, 6);
                }
            }
            case ROCHA -> {
                for (int i = 0; i < 6; i++) {
                    g.setColor(new Color(i % 2 == 0 ? 0x535763 : 0x626875));
                    g.fillRect(meio - 120 + i * 18, piso - 18 - i * 9, 244 - i * 36, 18 + i * 9);
                }
            }
            case MONTANHA -> {
                g.setColor(new Color(0xd4e0db));
                g.fillPolygon(new int[] {meio - 34, meio, meio + 29, meio + 15, meio + 3, meio - 10},
                        new int[] {piso - 66, piso - 102, piso - 65, piso - 72, piso - 64, piso - 73}, 6);
            }
            case PONTE, VILA -> { }
        }
    }

    private void desenharPonte(Graphics g, int largura, int piso) {
        int inicio = largura / 5;
        int fim = largura - inicio;
        g.setColor(new Color(0x376e89));
        g.fillRect(inicio, piso + 8, fim - inicio, 50);
        g.setColor(new Color(0x8abfc4));
        for (int x = inicio + 5; x < fim - 20; x += 29) g.fillRect(x, piso + 23 + x % 11, 17, 1);
        g.setColor(new Color(0x624638));
        g.fillRect(inicio, piso - 12, fim - inicio, 2);
        g.setColor(new Color(0xaf7950));
        g.fillRect(inicio, piso, fim - inicio, 8);
        g.setColor(new Color(0x624638));
        for (int x = inicio; x < fim; x += 12) {
            g.fillRect(x, piso - 12, 2, 19);
            if ((x - inicio) % 48 == 0) g.fillRect(x, piso + 7, 5, 23);
        }
    }
}
