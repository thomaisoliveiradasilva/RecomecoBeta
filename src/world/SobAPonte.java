package world;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.image.BufferedImage;

import entidades.Player;
import graficos.SpritePixel;
import graficos.Spritsheet;
import inventario.Hotbar;
import main.Game;
import plataformas.Plataforma;
import plataformas.PlataformaAtravessavel;
import plataformas.PlataformaInclinada;

public class SobAPonte extends CenarioDoAbrigo {
    @Override public boolean usaSomDePassoNaMadeira(){
        var pes=player.getHitbox();
        return Math.abs(pes.getMaxY()-PISO)<=3 && pes.getCenterX()>=INICIO_LADEIRA && pes.getCenterX()<=FIM_LADEIRA;
    }
    private static final BufferedImage ARTE = new Spritsheet("/res/cenarios para o jogo/adebaixo da ponte.png").spritsheet;
    private static final int ESCALA = 2;
    private static final int LARGURA_ARTE = ARTE.getWidth() * ESCALA;
    private static final int ALTURA_ARTE = ARTE.getHeight() * ESCALA;
    private static final Color COR_DO_CEU = new Color(ARTE.getRGB(0, 0));
    private static final int PISO = 112 * ESCALA;
    private static final int PISO_BAIXO = 192 * ESCALA;
    private static final int ENTRADA = 13 * ESCALA;
    private static final int PORTA = 273 * ESCALA;
    private static final int INICIO_LADEIRA = 32 * ESCALA;
    private static final int FIM_LADEIRA = 480 * ESCALA;
    private boolean veioDoMapa;

    public SobAPonte(Player jogador, Hotbar hotbar) {
        super(jogador, hotbar, LARGURA_ARTE, new PlataformaInclinada(true,
                new Point(0, PISO), new Point(INICIO_LADEIRA, PISO), new Point(192 * ESCALA, PISO_BAIXO),
                new Point(320 * ESCALA, PISO_BAIXO), new Point(FIM_LADEIRA, PISO),
                new Point(LARGURA_ARTE, PISO)));
        plataformas.add(new PlataformaAtravessavel(INICIO_LADEIRA, PISO, FIM_LADEIRA - INICIO_LADEIRA));
        plataformas.add(new Plataforma(0, PISO_BAIXO, LARGURA_ARTE, 16));
    }

    @Override java.awt.geom.Area recorteVisualDaChuva(){
        var area=super.recorteVisualDaChuva();
        double z=getZoom(),cy=getCameraRenderY();
        // O abrigo cobre o andar da porta. A chuva alcança todo o piso inferior.
        area.add(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(
                0,(42-cy)*z,Game.CANVASWIDTH,(PISO-42)*z)));
        area.add(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(
                0,(PISO_BAIXO-cy)*z,Game.CANVASWIDTH,Game.CANVASHEIGHT)));
        return area;
    }

    @Override
    public boolean estaNaChuva(java.awt.Rectangle corpo) {
        return corpo.getMaxY()>PISO+2 && super.estaNaChuva(corpo);
    }

    @Override
    protected int getLimiteInferiorVisivel() {
        return ALTURA_ARTE;
    }

    @Override
    public int getLimiteSuperiorVisivel() {
        return Math.min(0, (int) Math.floor(ALTURA_ARTE - Game.CANVASHEIGHT / getZoom()));
    }

    @Override
    protected double getTopoCameraDesejado(Player jogador, double alturaVisivel) {
        double pes = jogador.getYPreciso() + jogador.getHitbox().getMaxY() - jogador.getY();
        double descida = Math.max(0, Math.min(1, (pes - PISO) / (PISO_BAIXO - PISO)));
        return getLimiteSuperiorVisivel() + descida * Math.max(0, ALTURA_ARTE - alturaVisivel);
    }

    void entrarPeloMapa(Player jogador) {
        posicionarNaEntrada(jogador, ENTRADA, PISO);
        jogador.direcaoAtual = jogador.direita;
        veioDoMapa = true;
    }

    boolean entrarPeloPier(Player jogador) {
        if (!viajar(jogador, this, ENTRADA, PISO, false)) return false;
        jogador.direcaoAtual = jogador.direita;
        veioDoMapa = false;
        return true;
    }

    @Override
    protected boolean permiteSaidaPelasBordas() {
        return true;
    }

    @Override
    protected boolean solicitarSaidaPelaBorda(boolean direita) {
        return veioDoMapa ? Game.sceneManager.changeScene(SceneType.WORLD_MAP)
                : Game.sceneManager.getBeach().voltarAoPier(player);
    }

    @Override
    public boolean temPortaEmContato(Player jogador) {
        return perto(jogador, PORTA, PISO, 25);
    }

    @Override
    public boolean interagirPorta(Player jogador) {
        return podeInteragir(jogador) && temPortaEmContato(jogador)
                && viajar(jogador, Game.sceneManager.getBarraca(), BarracaInterior.ENTRADA, BarracaInterior.PISO, true);
    }

    @Override public void salvarEstadoMundo(save.DadosSave d,String chave){
        super.salvarEstadoMundo(d,chave);
        d.logico(chave+".veioDoMapa",veioDoMapa);
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave d,String chave,save.ContextoMundo contexto){
        Runnable restaurar=super.prepararEstadoMundo(d,chave,contexto);
        boolean mapa=d.contem(chave+".veioDoMapa") && d.logico(chave+".veioDoMapa");
        return ()->{restaurar.run();veioDoMapa=mapa;};
    }

    boolean voltarDaBarraca(Player jogador) {
        return viajar(jogador, this, PORTA, PISO, true);
    }

    @Override
    protected void renderizarCenario(Graphics g) {
        preencherFundoDaCamera(g, COR_DO_CEU);
        SpritePixel.desenhar(g, ARTE, 0, 0, LARGURA_ARTE, ALTURA_ARTE, null);
    }
}
