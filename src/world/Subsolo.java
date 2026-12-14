package world;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import entidades.Player;
import inventario.Hotbar;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import plataformas.Plataforma;
import plataformas.PlataformaAndar;
import construcao.PortaInterior;
import construcao.Alcapao;
import construcao.Escada;
import tiles.ArteEscavacao;

/** Terreno escavável em células de 16 × 16 pixels na escala da arte. */
public final class Subsolo extends CasaInterior {
    public static final int LARGURA_BLOCO = (int) (16 * Game.WORLD_SCALE);
    public static final int ALTURA_BLOCO = LARGURA_BLOCO;
    public static final int COLUNAS = 2400 / LARGURA_BLOCO, LINHAS = 32;
    private static final int COLUNAS_DOS_BLOCOS_LARGOS = (COLUNAS + 1) / 2;
    public static final int LARGURA_SUBSOLO=COLUNAS*LARGURA_BLOCO, PROFUNDIDADE=LINHAS*ALTURA_BLOCO;
    public static final int INICIO_X=2*LARGURA_BLOCO, INICIO_Y=2*ALTURA_BLOCO, ESPACO_INICIAL=(int)(128*Game.WORLD_SCALE);
    private static final int PISO_ESCADA_ORIGINAL = INICIO_Y + ESPACO_INICIAL;
    private static final int PISO_ESCADA_NOVO = INICIO_Y + Alcapao.ESCADAS_NECESSARIAS * Escada.ALTURA;
    // Os pés chegam à altura do teto. Acima dele, a cabeça atravessa o poço do alçapão.
    private static final int TOPO_ESCADA = INICIO_Y;
    private static final int ESCADA_X = INICIO_X + ESPACO_INICIAL / 2;
    private int pisoEscada = PISO_ESCADA_NOVO;
    private static final Color LUZ_ENTRADA = new Color(255,255,255,150);
    private static final byte VAZIO=0, PEDRA=1, FERRO=2, ROCHA=3, COBRE=4, RUBI=5, CARVAO=6, TERRA=7;
    private static final byte BRONZE=8, OURO=9, VENENITA=10, DIAMANTITA=11, DRACONICO=12;
    private static final int DANO_VERTICAL=2;
    private static final int DANO_PRIMEIRA_RACHADURA=3, DANO_SEGUNDA_RACHADURA=6, DANO_DESTRUICAO=8;
    private static final int QUADROS_DESTRUICAO=4, TICKS_POR_QUADRO_DESTRUICAO=6;
    private static final int TICKS_DESTRUICAO=QUADROS_DESTRUICAO*TICKS_POR_QUADRO_DESTRUICAO;
    private byte[] terreno=new byte[COLUNAS*LINHAS], danos=new byte[COLUNAS*LINHAS];
    private byte[] quebras=new byte[COLUNAS*LINHAS];
    private final int[] tremores=new int[COLUNAS*LINHAS];
    private final List<Plataforma> colisoes=new ArrayList<>();
    private final BufferedImage escuridao=new BufferedImage(Game.CANVASWIDTH,Game.CANVASHEIGHT,BufferedImage.TYPE_INT_ARGB);

    public Subsolo(Player p,Hotbar barra,Scene origem,PortaInterior entrada) {
        super(p,barra,origem,entrada);
        configurarLarguraCenario(LARGURA_SUBSOLO);
        for(int y=0;y<LINHAS;y++)for(int x=0;x<COLUNAS;x++) {
            int indice=y*COLUNAS+x;
            terreno[indice]=x==0||x==COLUNAS-1||y==0||y==LINHAS-1 ? ROCHA
                    : temVeio(x,y) ? tipoMinerio(x,y) : tipoComum(x, y);
            if(x*LARGURA_BLOCO>=INICIO_X && x*LARGURA_BLOCO<INICIO_X+ESPACO_INICIAL
                && y*ALTURA_BLOCO>=INICIO_Y && y*ALTURA_BLOCO<pisoEscada)terreno[indice]=VAZIO;
        }
        protegerPisoDaEscada();
        acrescentarVeiosNovos();
        plataformas=new ArrayList<>();
        reconstruirColisoes();
        alinharSaida();
    }

    private void alinharSaida() {
        var saida = getPortaSaida();
        Rectangle area = saida.getHitbox();
        area.setLocation(ESCADA_X + (Escada.LARGURA - area.width) / 2, TOPO_ESCADA - area.height);
        saida.moverPara(area);
    }

    private void protegerPisoDaEscada() {
        int coluna = ESCADA_X / LARGURA_BLOCO;
        for (int y = 0; y < INICIO_Y / ALTURA_BLOCO; y++) {
            int indice = y * COLUNAS + coluna;
            terreno[indice] = VAZIO;
            danos[indice] = quebras[indice] = 0;
        }
        int indice = pisoEscada / ALTURA_BLOCO * COLUNAS + coluna;
        for (int i = indice - 1; i <= indice + 1; i++) {
            terreno[i] = ROCHA;
            danos[i] = quebras[i] = 0;
        }
    }

    @Override public int getEntradaX() { return ESCADA_X; }

    @Override public int getEntradaY() {
        return TOPO_ESCADA + ALTURA_BLOCO / 4 - ((int) player.getHitbox().getMaxY() - player.getY());
    }

    void iniciarEscaladaNaEntrada(Player jogador) {
        if (jogador.getX() == getEntradaX() && jogador.getY() == getEntradaY()) jogador.iniciarNaEscada();
    }

    private boolean dentroDaEscada(Player jogador, double limite) {
        Rectangle corpo = jogador.getHitbox();
        double pes = corpo.getMaxY();
        return corpo.x < ESCADA_X + Escada.LARGURA && corpo.getMaxX() > ESCADA_X
                && pes >= TOPO_ESCADA - 1 && pes <= limite;
    }

    @Override public Rectangle encontrarFaixaEscada(Player jogador) {
        return dentroDaEscada(jogador, pisoEscada + 1)
                ? new Rectangle(ESCADA_X, TOPO_ESCADA, Escada.LARGURA, pisoEscada - TOPO_ESCADA)
                : super.encontrarFaixaEscada(jogador);
    }

    @Override protected boolean portaEmContato(PortaInterior porta, Player jogador) {
        return porta.ehSaida() ? dentroDaEscada(jogador, TOPO_ESCADA + 1) : super.portaEmContato(porta, jogador);
    }

    private static int sementeVeio(int x, int y) {
        int setorX = x / 6, setorY = y / 5;
        return setorX * 73 + setorY * 151 + setorX * setorY * 7;
    }

    private static boolean temVeio(int x, int y) {
        int semente = sementeVeio(x, y);
        int coluna = 1 + Math.floorMod(semente, 3);
        int linha = 1 + Math.floorMod(semente / 3, 2);
        int dx = x % 6 - coluna, dy = y % 5 - linha;
        return (dy == 0 && (dx == 0 || dx == 1)) || (dx == 0 && dy == 1 && semente % 3 == 0);
    }

    private static byte tipoComum(int x, int y) {
        return Math.floorMod((x / 4) * 17 + (y / 3) * 13, 5) == 0 ? PEDRA : TERRA;
    }

    private static byte tipoMinerio(int x, int y) {
        int veio = Math.floorMod(sementeVeio(x, y) / 7, 10);
        if (veio == 0) return RUBI;
        if (veio <= 3) return CARVAO;
        return veio <= 6 ? FERRO : COBRE;
    }

    private static int linhaDaArte(int tipo) {
        return switch (tipo) {
            case FERRO -> ArteEscavacao.FERRO;
            case COBRE -> ArteEscavacao.COBRE;
            case RUBI -> ArteEscavacao.RUBI;
            case CARVAO -> ArteEscavacao.CARVAO;
            case TERRA -> ArteEscavacao.TERRA;
            default -> ArteEscavacao.PEDRA;
        };
    }

    private void acrescentarVeiosNovos() {
        for (int y = 4; y < LINHAS - 1; y += 6) {
            for (int x = 4; x < COLUNAS - 2; x += 9) {
                int grupo = Math.floorMod(x / 9 * 7 + y / 6 * 13, 8);
                byte veio = switch (grupo) {
                    case 0, 1, 2, 3 -> BRONZE;
                    case 4 -> OURO;
                    case 5 -> VENENITA;
                    case 6 -> DIAMANTITA;
                    default -> DRACONICO;
                };
                for (int dx = 0; dx < 2; dx++) {
                    int i = y * COLUNAS + x + dx;
                    if (danos[i] == 0 && (terreno[i] == TERRA || terreno[i] == PEDRA)) terreno[i] = veio;
                }
            }
        }
    }

    private static TipoItem minerioNovo(int tipo) {
        return switch (tipo) {
            case BRONZE -> TipoItem.MINERIO_BRONZE;
            case OURO -> TipoItem.PEPITA_OURO;
            case VENENITA -> TipoItem.MINERIO_VENENITA;
            case DIAMANTITA -> TipoItem.MINERIO_DIAMANTITA;
            case DRACONICO -> TipoItem.MINERIO_DRAGONICO;
            default -> null;
        };
    }
    private void reconstruirColisoes() {
        colisoes.clear();
        for(int y=0;y<LINHAS;y++) {
            int inicio=-1;
            for(int x=0;x<=COLUNAS;x++) {
                boolean solido=x<COLUNAS && getTipoBloco(x,y)!=VAZIO;
                if(solido && inicio<0)inicio=x;
                if(!solido && inicio>=0) {
                    colisoes.add(new PlataformaAndar(inicio*LARGURA_BLOCO,y*ALTURA_BLOCO,(x-inicio)*LARGURA_BLOCO,ALTURA_BLOCO,this));inicio=-1;
                }
            }
        }
        plataformas=new ArrayList<>(colisoes);
    }
    @Override public List<Plataforma> getPlataformasConstrucao() { return super.getPlataformasConstrucao(); }
    @Override public int getParedeEsquerdaVeiculos(){return LARGURA_BLOCO;}
    @Override public int getParedeDireitaVeiculos(){return LARGURA_SUBSOLO-LARGURA_BLOCO;}
    @Override public int getLimiteSuperiorConstrucao(){return ALTURA_BLOCO;}
    @Override public int getLimiteInferiorConstrucao(){return PROFUNDIDADE-ALTURA_BLOCO;}
    @Override public int getLimiteSuperiorVisivel(){return -80;}
    @Override public double getCameraRenderX(){return cameraRenderX;}
    @Override public double getCameraRenderY(){return cameraRenderY;}
    @Override public Point getCentroPlayerNaTela(Player p){
        Rectangle hitbox = p.getHitbox();
        double x = Game.getJogadorVisualX(p) + hitbox.getCenterX() - p.getX();
        double y = Game.getJogadorVisualY(p) + hitbox.getCenterY() - p.getY();
        return new Point((int)Math.round((x-getCameraRenderX())*getZoom()),
                (int)Math.round((y-getCameraRenderY())*getZoom()));
    }
    @Override public Point getCabecaPlayerNaTela(Player p){
        return new Point((int)Math.round((Game.getJogadorVisualX(p)+16-getCameraRenderX())*getZoom()),
                (int)Math.round((Game.getJogadorVisualY(p)-getCameraRenderY())*getZoom()));
    }
    @Override public boolean sairDaEscadaParaPiso(Player p){
        Rectangle corpo=p.getHitbox();
        for(Plataforma piso:getPlataformasConstrucao())
            if(Math.abs(corpo.getMaxY()-piso.getY())<=2 && corpo.x<piso.getX()+piso.getWidth() && corpo.getMaxX()>piso.getX()) {
                p.setY(piso.getY()-corpo.height-(corpo.y-p.getY()));p.confirmarApoioPulo();return true;
            }
        return false;
    }
    public int getTipoBloco(int x, int y) {
        if (!dentro(x, y)) return ROCHA;
        int indice = y * COLUNAS + x;
        return quebras[indice] > 0 ? VAZIO : terreno[indice];
    }
    public int getDanosBloco(int x,int y){return dentro(x,y)?danos[y*COLUNAS+x]:0;}
    private boolean dentro(int x,int y){return x>=0&&x<COLUNAS&&y>=0&&y<LINHAS;}
    private boolean exposto(int x,int y){return getTipoBloco(x-1,y)==0||getTipoBloco(x+1,y)==0||getTipoBloco(x,y-1)==0||getTipoBloco(x,y+1)==0;}
    @Override protected boolean processarImpactoEspecial(ItemStack ferramenta,Player p){
        if(ferramenta.getTipo()!=TipoItem.PICARRETA)return false;
        boolean vertical = p.estaNoImpactoVertical();
        if(vertical)for(var objeto:objetos)
            if(objeto instanceof objetos.Tocha && !objeto.estaDestruido() && p.cabecaFerramentaAtinge(objeto.getHitbox()))return false;
        Rectangle corpo = p.getHitbox();
        int pes = (int) corpo.getMaxY();
        int dano = p.getMultiplicadorGolpe() * (vertical ? DANO_VERTICAL : 1) + ferramenta.bonusDeGume();
        int escolhido = encontrarBlocoAtingido(p, null);
        if (escolhido >= 0) return golpearBloco(escolhido % COLUNAS, escolhido / COLUNAS, dano);
        if (!vertical) return false;

        for (var objeto : objetos) {
            if (!p.transportaObjeto(objeto) && objeto.podeReceberGolpe(ferramenta)
                    && p.cabecaFerramentaAtinge(objeto.getAreaAtaque())) return false;
        }
        Rectangle cabeca = p.getAreaImpactoFerramenta();
        int fundoCabeca = (int) cabeca.getMaxY();
        int margem = (int) Game.WORLD_SCALE;
        if (cabeca.isEmpty() || fundoCabeca + margem < pes) return false;
        Rectangle ponta = new Rectangle(cabeca.x, pes, cabeca.width, Math.max(1, fundoCabeca - pes + margem));
        escolhido = encontrarBlocoAtingido(p, ponta);
        return escolhido >= 0 && golpearBloco(escolhido % COLUNAS, escolhido / COLUNAS, dano);
    }

    private int encontrarBlocoAtingido(Player p, Rectangle contatoPiso) {
        Rectangle corpo=p.getHitbox();int escolhido=-1;double menor=Double.MAX_VALUE;
        for(int y=Math.max(1,corpo.y/ALTURA_BLOCO-3);y<Math.min(LINHAS-1,(int)corpo.getMaxY()/ALTURA_BLOCO+3);y++)
            for(int x=Math.max(1,corpo.x/LARGURA_BLOCO-3);x<Math.min(COLUNAS-1,(int)corpo.getMaxX()/LARGURA_BLOCO+3);x++){
                int indice=y*COLUNAS+x;
                if(terreno[indice]==VAZIO||terreno[indice]==ROCHA||quebras[indice]>0||!exposto(x,y))continue;
                Rectangle alvo=new Rectangle(x*LARGURA_BLOCO,y*ALTURA_BLOCO,LARGURA_BLOCO,ALTURA_BLOCO);
                boolean contato=contatoPiso != null ? contatoPiso.intersects(alvo)
                    : alvo.y < corpo.getMaxY() && p.cabecaFerramentaAtinge(alvo);
                if(!contato)continue;
                double distancia=Point2D.distanceSq(contatoPiso == null ? corpo.getCenterX() : contatoPiso.getCenterX(),
                        contatoPiso == null ? corpo.getCenterY() : contatoPiso.y, alvo.getCenterX(),alvo.getCenterY());
                if(distancia<menor){menor=distancia;escolhido=indice;}
            }
        return escolhido;
    }
    public boolean golpearBloco(int x,int y){
        return golpearBloco(x,y,1);
    }
    private boolean golpearBloco(int x,int y,int dano){
        if(!dentro(x,y))return false;int i=y*COLUNAS+x;
        if(terreno[i]==VAZIO||terreno[i]==ROCHA||quebras[i]>0||!exposto(x,y))return false;
        tremores[i]=10;
        danos[i]=(byte)Math.min(DANO_DESTRUICAO,danos[i]+dano);
        audios.Audio.tocarImpactoFerramenta(TipoItem.PICARRETA);
        inventario.Experiencia.conceder(1);
        if(danos[i]==DANO_DESTRUICAO) {
            quebras[i]=1;
            reconstruirColisoes();
            audios.Audio.tocarPedraDestruindo();
        }
        return true;
    }

    private void atualizarQuebras() {
        ArrayList<Integer> concluidas = null;
        for (int i = 0; i < quebras.length; i++) {
            if (quebras[i] == 0 || ++quebras[i] <= TICKS_DESTRUICAO) continue;
            if (concluidas == null) concluidas = new ArrayList<>();
            concluidas.add(i);
        }
        if (concluidas == null) return;
        for (int i : concluidas) concluirQuebra(i);
    }

    private void concluirQuebra(int indice) {
        int x = indice % COLUNAS, y = indice / COLUNAS;
        byte tipo = terreno[indice];
        terreno[indice] = VAZIO;
        danos[indice] = quebras[indice] = 0;
        inventario.Experiencia.conceder(tipo == PEDRA || tipo == TERRA ? 3 : 5);
        TipoItem extraido = minerioNovo(tipo);
        TipoItem produto = extraido != null ? extraido : switch (tipo) {
            case FERRO -> TipoItem.MINERIO_FERRO;
            case COBRE -> TipoItem.MINERIO_COBRE;
            case RUBI -> TipoItem.RUBI;
            case CARVAO -> TipoItem.CARVAO;
            case TERRA -> TipoItem.TERRA;
            default -> TipoItem.PEDRA;
        };
        soltar(x, y, produto);
        if (tipo != TERRA) soltar(x, y, TipoItem.PEDRA);
    }
    private void soltar(int x,int y,TipoItem tipo){
        var item=new items.ItemColetavel(x*LARGURA_BLOCO,y*ALTURA_BLOCO,tipo);
        // Expulsa o drop para uma célula aberta próxima ao jogador, fora do bloco quebrado.
        int destinoX=x, destinoY=y;
        double menor=Double.MAX_VALUE;
        for(int[] lado:new int[][]{{0,-1},{-1,0},{1,0},{0,1}}) {
            int cx=x+lado[0],cy=y+lado[1];
            if(getTipoBloco(cx,cy)!=0)continue;
            double distancia=Point2D.distanceSq((cx+.5)*LARGURA_BLOCO,(cy+.5)*ALTURA_BLOCO,
                    player.getHitbox().getCenterX(),player.getHitbox().getCenterY());
            if(distancia<menor){menor=distancia;destinoX=cx;destinoY=cy;}
        }
        while(getTipoBloco(destinoX,destinoY+1)==0)destinoY++;
        // Ao abrir um buraco no piso, pousa na borda em vez de voltar para o fundo dele.
        menor=Double.MAX_VALUE;
        for(int cy=Math.max(1,y-2);cy<=y;cy++)for(int cx=Math.max(1,x-2);cx<=Math.min(COLUNAS-2,x+2);cx++) {
            if(getTipoBloco(cx,cy)!=0 || getTipoBloco(cx,cy+1)==0 || (cx==x && cy==y))continue;
            double distancia=Point2D.distanceSq((cx+.5)*LARGURA_BLOCO,(cy+.5)*ALTURA_BLOCO,
                    player.getHitbox().getCenterX(),player.getHitbox().getCenterY());
            if(distancia<menor){menor=distancia;destinoX=cx;destinoY=cy;}
        }
        int px=destinoX*LARGURA_BLOCO+(LARGURA_BLOCO-item.getWidth())/2;
        int py=(destinoY+1)*ALTURA_BLOCO-item.getHeight();
        item.iniciarLancamento(x*LARGURA_BLOCO,y*ALTURA_BLOCO,px,py,24,24);
        item.iniciarAnimacaoMineracao();
        item.configurarQuiques(2,8);
        coletorItens.adicionar(item);
    }
    @Override public void tick(){
        atualizarQuebras();
        super.tick();
        if (player.up && portaEmContato(getPortaSaida(), player)) interagirPorta(player);
        for(int i=0;i<tremores.length;i++)if(tremores[i]>0)tremores[i]--;
    }
    @Override public boolean colocarTocha(Player p){
        int x = p.getX() + (p.direcaoAtual == p.direita ? LARGURA_BLOCO : -LARGURA_BLOCO);
        int y = (int) p.getHitbox().getMaxY() - ALTURA_BLOCO;
        int cx = Math.floorDiv(x + LARGURA_BLOCO / 2, LARGURA_BLOCO);
        int cy = Math.floorDiv(y + ALTURA_BLOCO / 2, ALTURA_BLOCO);
        return getTipoBloco(cx,cy)==0 && super.colocarTocha(p);
    }
    @Override public void render(Graphics g){
        double zoom = getZoom();
        double pixelsPorUnidade = zoom * Game.getEscalaApresentacao();
        double alvoX = Game.getJogadorVisualX(player) - Game.CANVASWIDTH / (2 * zoom);
        double alvoY = Game.getJogadorVisualY(player) - 300 / zoom;
        double cameraX = Math.max(0, Math.min(alvoX, LARGURA_SUBSOLO - Game.CANVASWIDTH / zoom));
        double cameraY = Math.max(-80 / zoom, Math.min(alvoY, PROFUNDIDADE - Game.CANVASHEIGHT / zoom));
        definirCameraRender(engine.EscalaPixel.alinhar(cameraX, pixelsPorUnidade),
                engine.EscalaPixel.alinhar(cameraY, pixelsPorUnidade));
        Graphics2D mundo=(Graphics2D)g.create();
        mundo.scale(zoom,zoom);mundo.translate(-getCameraRenderX(),-getCameraRenderY());
        mundo.setColor(new Color(33,27,25));mundo.fillRect(0,0,LARGURA_SUBSOLO,PROFUNDIDADE);
        int minX=Math.max(0,(int)getCameraRenderX()/LARGURA_BLOCO),maxX=Math.min(COLUNAS,(int)(getCameraRenderX()+Game.CANVASWIDTH/getZoom())/LARGURA_BLOCO+1);
        int minY=Math.max(0,(int)getCameraRenderY()/ALTURA_BLOCO),maxY=Math.min(LINHAS,(int)(getCameraRenderY()+Game.CANVASHEIGHT/getZoom())/ALTURA_BLOCO+1);
        for(int y=minY;y<maxY;y++)for(int x=minX;x<maxX;x++){
            int i=y*COLUNAS+x,tipo=terreno[i];if(tipo==VAZIO)continue;
            int px=x*LARGURA_BLOCO+(tremores[i]>0?(tremores[i]%2==0?2:-2):0),py=y*ALTURA_BLOCO;
            BufferedImage tile = tipo == ROCHA ? ArteEscavacao.indestrutivel()
                    : ArteEscavacao.tile(linhaDaArte(tipo), quadroDoBloco(i));
            mundo.drawImage(tile,px,py,LARGURA_BLOCO,ALTURA_BLOCO,null);
            TipoItem minerio = minerioNovo(tipo);
            if (minerio != null && quebras[i] == 0)
                graficos.SpritePixel.desenhar(mundo, minerio.getSprite(), px + 4, py + 4,
                        LARGURA_BLOCO - 8, ALTURA_BLOCO - 8, null);
        }
        for (int y = 0; y < pisoEscada; y += Escada.ALTURA)
            mundo.drawImage(Escada.getPrevia(), ESCADA_X, y, Escada.LARGURA, Escada.ALTURA, null);
        renderizarConstrucoes(mundo);renderizarObjetos(mundo);renderizarCarrocasAtras(mundo);
        player.renderTroncos(mundo);renderizarItensNoChao(mundo);player.render(mundo);renderizarCarrocasNaFrente(mundo);renderizarPuxadoresCarrocasNaFrente(mundo);
        for(var efeito:efeitosImpacto)efeito.render(mundo);
        player.renderObjetoNasMaos(mundo);
        mundo.dispose();
        Graphics2D sombra=escuridao.createGraphics();sombra.setComposite(AlphaComposite.Src);sombra.setColor(Color.BLACK);sombra.fillRect(0,0,Game.CANVASWIDTH,Game.CANVASHEIGHT);
        sombra.setComposite(AlphaComposite.DstOut);
        // A abertura ilumina a entrada mesmo quando ainda não há tochas na mina.
        sombra.setColor(LUZ_ENTRADA);
        sombra.fill(new java.awt.geom.Rectangle2D.Double(
                (INICIO_X - LARGURA_BLOCO - getCameraRenderX()) * zoom, (INICIO_Y - ALTURA_BLOCO - getCameraRenderY()) * zoom,
                (ESPACO_INICIAL + 2 * LARGURA_BLOCO) * zoom, (pisoEscada - INICIO_Y + 2 * ALTURA_BLOCO) * zoom));
        CicloDiaNoite.abrirLuzesLocais(sombra, getCentroPlayerNaTela(player), this, player, true);
        sombra.dispose();
        renderizarIndicadores(g);
        g.drawImage(escuridao, 0, 0, null);
    }

    private int quadroDoBloco(int indice) {
        if (quebras[indice] > 0) return 3 + (quebras[indice] - 1) / TICKS_POR_QUADRO_DESTRUICAO;
        if (danos[indice] >= DANO_SEGUNDA_RACHADURA) return 2;
        return danos[indice] >= DANO_PRIMEIRA_RACHADURA ? 1 : 0;
    }
    @Override public void salvarEstadoMundo(save.DadosSave d,String c){
        super.salvarEstadoMundo(d,c);
        StringBuilder t=new StringBuilder(),a=new StringBuilder(),q=new StringBuilder();
        for(int i=0;i<terreno.length;i++){
            t.append((char)('0'+terreno[i]));a.append((char)('0'+danos[i]));q.append((char)('A'+quebras[i]));
        }
        d.texto(c+".terreno",t.toString());d.texto(c+".danosTerreno",a.toString());
        d.texto(c+".quebrasTerreno",q.toString());
        d.logico(c+".veiosCarvao",true);
        d.logico(c + ".veiosEspacados", true);
        d.logico(c + ".terraEscavavel", true);
        d.logico(c + ".veiosDeLigas", true);
        d.inteiro(c+".pisoEscada",pisoEscada);
    }
    private void migrarTerreno(byte[] antigo, byte[] danoAntigo, byte[] quebraAntiga, boolean quadrado) {
        terreno = new byte[COLUNAS * LINHAS];
        danos = new byte[terreno.length];
        quebras = new byte[terreno.length];
        // A entrada antiga ocupava um bloco largo. Reconstrói o teto sem duplicar a abertura.
        java.util.Arrays.fill(terreno, 0, COLUNAS, ROCHA);
        int linhasPorBloco = quadrado ? 2 : 1;
        for (int y = 1; y < LINHAS; y++) {
            for (int x = 0; x < COLUNAS; x++) {
                int destino = y * COLUNAS + x;
                int origem = (y / linhasPorBloco) * COLUNAS_DOS_BLOCOS_LARGOS + x / 2;
                boolean primeiro = x % 2 == 0 && y % linhasPorBloco == 0;
                terreno[destino] = !primeiro && quebraAntiga[origem] > 0 ? VAZIO : antigo[origem];
                if (primeiro) {
                    danos[destino] = danoAntigo[origem];
                    quebras[destino] = quebraAntiga[origem];
                }
            }
        }
    }

    private void espacarVeios() {
        for (int i = 0; i < terreno.length; i++) {
            if (terreno[i] == VAZIO || terreno[i] == ROCHA || danos[i] != 0) continue;
            int x = i % COLUNAS, y = i / COLUNAS;
            terreno[i] = temVeio(x, y) ? tipoMinerio(x, y) : tipoComum(x, y);
        }
    }

    @Override public Runnable prepararEstadoMundo(save.DadosSave d,String c,save.ContextoMundo contexto){
        Runnable estado=super.prepararEstadoMundo(d,c,contexto);
        String t=d.texto(c+".terreno"),a=d.texto(c+".danosTerreno");
        String q=d.contem(c+".quebrasTerreno")?d.texto(c+".quebrasTerreno"):null;
        boolean temCarvao=d.contem(c+".veiosCarvao")&&d.logico(c+".veiosCarvao");
        int pisoSalvo=d.contem(c+".pisoEscada")?d.inteiro(c+".pisoEscada"):PISO_ESCADA_ORIGINAL;
        if(pisoSalvo!=PISO_ESCADA_NOVO&&pisoSalvo!=PISO_ESCADA_ORIGINAL)
            throw new IllegalArgumentException("Piso da escada inválido.");
        boolean retangular = t.length() == COLUNAS_DOS_BLOCOS_LARGOS * LINHAS;
        boolean quadrado = t.length() == COLUNAS_DOS_BLOCOS_LARGOS * (LINHAS / 2);
        if ((!retangular && !quadrado && t.length() != terreno.length) || a.length() != t.length()
                || (q != null && q.length() != t.length()))
            throw new IllegalArgumentException("Dimensões do subsolo inválidas.");
        int colunasSalvas = retangular || quadrado ? COLUNAS_DOS_BLOCOS_LARGOS : COLUNAS;
        boolean veiosEspacados = d.contem(c + ".veiosEspacados") && d.logico(c + ".veiosEspacados");
        boolean terraEscavavel = d.contem(c + ".terraEscavavel") && d.logico(c + ".terraEscavavel");
        boolean veiosDeLigas = d.contem(c + ".veiosDeLigas") && d.logico(c + ".veiosDeLigas");
        int tipoMaximo = q == null ? ROCHA : veiosDeLigas ? DRACONICO : terraEscavavel ? TERRA : temCarvao ? CARVAO : RUBI;
        int linhasSalvas = quadrado ? LINHAS / 2 : LINHAS;
        byte[] novo = new byte[t.length()], dano = new byte[t.length()], animacao = new byte[t.length()];
        for(int i=0;i<novo.length;i++){
            int tipo=t.charAt(i)-'0', durabilidade=a.charAt(i)-'0', quebra=q==null?0:q.charAt(i)-'A';
            int x=i%colunasSalvas,y=i/colunasSalvas;
            if(tipo<VAZIO||tipo>tipoMaximo||durabilidade<0||durabilidade>(q==null?2:DANO_DESTRUICAO)
                ||quebra<0||quebra>TICKS_DESTRUICAO||((durabilidade==DANO_DESTRUICAO)!=(quebra>0))
                ||((x==0||x==colunasSalvas-1||y==0||y==linhasSalvas-1)&&tipo!=ROCHA
                    && !(y==0&&x==ESCADA_X/(retangular || quadrado ? LARGURA_BLOCO * 2 : LARGURA_BLOCO)&&tipo==VAZIO))
                ||((tipo==VAZIO||tipo==ROCHA)&&durabilidade!=0))
                throw new IllegalArgumentException("Terreno do subsolo inválido.");
            // Os veios mistos dos saves antigos passam a gerar minérios distintos.
            novo[i]=q==null&&tipo==FERRO?tipoMinerio(x,y):(byte)tipo;
            dano[i]=(byte)durabilidade;
            animacao[i]=(byte)quebra;
        }
        return ()->{
            estado.run();
            if (retangular || quadrado) migrarTerreno(novo, dano, animacao, quadrado);
            else {
                terreno = novo;
                danos = dano;
                quebras = animacao;
            }
            if (!veiosEspacados) espacarVeios();
            else if (!terraEscavavel) {
                for (int i = 0; i < terreno.length; i++) {
                    if (terreno[i] == PEDRA && danos[i] == 0)
                        terreno[i] = tipoComum(i % COLUNAS, i / COLUNAS);
                }
            }
            pisoEscada=pisoSalvo;
            java.util.Arrays.fill(tremores,0);
            protegerPisoDaEscada();
            if (!veiosDeLigas) acrescentarVeiosNovos();
            alinharSaida();
            reconstruirColisoes();
        };
    }
}
