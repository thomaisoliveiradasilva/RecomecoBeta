package plataformaTiles;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import graficos.ArteForja;
import graficos.Spritsheet;
import graficos.SpritePixel;
import inventario.Hotbar;
import inventario.LigaForja;
import engine.GameLoop;
import inventario.ItemStack;
import items.ColetorItens;
import items.ItemColetavel;
import items.TipoItem;
import main.Game;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public final class ForjaRustica extends PlataformaTiles {
    public static final int RECEITA_CONSTRUTOR = 18;
    public static final int LINHAS = 10;
    public static final int PEDRAS = 200;
    public static final int CARVOES = 500;
    private static final int LINGOTES_ANTIGOS = 8;
    public static final int MARTELADAS = 8;
    private static final Color BRASA = new Color(0xd44f30);
    private static final Color FOGO = new Color(0xffad58);
    private static final BufferedImage ARTE = new Spritsheet("/res/COSTRUÇAO/CASAS/forja-rustica.png").spritsheet;
    private int golpes;
    private int faseBrasa;
    private final Hotbar hotbar;
    private int pedras;
    private int carvoes;
    private int ferroAntigo;
    private enum Etapa { VAZIA, FRIA, AQUECENDO, EM_ARCO, PRIMEIROS_GOLPES, ADITIVOS, ULTIMOS_GOLPES, MOLDANDO_PECA, BRILHANDO }
    public static final int GOLPES_POR_ETAPA = 5;
    public static final int GOLPES_POR_PECA = 20;
    public static final int SEGUNDOS_AQUECIMENTO = 2;
    private static final int TICKS_BRILHO = 30;
    private static final int TICKS_ARCO = 24;
    private static final LigaForja[] LIGAS = java.util.Arrays.stream(LigaForja.values())
            .filter(liga -> !liga.naFornalhaComum()).toArray(LigaForja[]::new);
    private Etapa etapa = Etapa.VAZIA;
    private TipoItem base;
    private LigaForja liga;
    private ItemStack projetoPeca;
    private int golpesNaBigorna;
    private int aditivo;
    private int recebido;
    private int tempoForja;
    private int brilho;
    private static final int TICKS_IMPACTO = 12;
    private int efeitoImpacto;
    private int lote = 1;
    private static final int INTERVALO_LINGOTES = 3;
    private BufferedImage spriteQuente;
    private BufferedImage spriteImpacto;

    private Rectangle areaBigorna() {
        return new Rectangle(getX() + 35, getY() + 178, 66, 37);
    }

    private Rectangle bocaFornalha() {
        return new Rectangle(getX() + 180, getY() + 139, 100, 46);
    }

    private boolean operacional() {
        return estaPronta() && !estaDestruido() && !estaQuebrando() && !estaMarcadoParaDesmontar();
    }

    private final java.util.EnumMap<LigaForja, java.util.EnumSet<TipoItem>> pontasForjadas =
            new java.util.EnumMap<>(LigaForja.class);

    public boolean temPecasForjadas() { return !pontasForjadas.isEmpty(); }

    private void guardarPontaForjada(LigaForja material, TipoItem ferramenta) {
        if (LigaForja.paraNivel(material.nivelDeEquipamento()) != material || !ferramenta.ehEquipamentoForjavel())
            throw new IllegalArgumentException("Peça de forja inválida.");
        pontasForjadas.computeIfAbsent(material, chave -> java.util.EnumSet.noneOf(TipoItem.class)).add(ferramenta);
    }

    public boolean iniciarRefino(LigaForja receita, inventario.Inventory inventario) {
        return iniciarRefino(receita, inventario, 1);
    }

    public boolean iniciarRefino(LigaForja receita, inventario.Inventory inventario, int quantidade) {
        if (!operacional() || lingoteNaForja() || !receita.podeRefinar(inventario, quantidade)) return false;
        // Os aditivos são entregues na bigorna depois da primeira rodada de golpes.
        if (!inventario.consumirMateriais(new ItemStack[]{new ItemStack(receita.base(), receita.custoBase() * quantidade)}))
            return false;
        lote = quantidade;
        liga = receita;
        base = receita.base();
        etapa = Etapa.AQUECENDO;
        tempoForja = SEGUNDOS_AQUECIMENTO * GameLoop.FREQUENCIA;
        return true;
    }

    public boolean iniciarEquipamento(LigaForja material, TipoItem equipamento, inventario.Inventory inventario) {
        if (!inventario.jornada().podeForjar() || !operacional() || lingoteNaForja() || !equipamento.ehEquipamentoForjavel()
                || material.nivelDeEquipamento() == 0)
            return false;
        int lingotes = material.custoEquipamento(equipamento);
        ItemStack projeto = new ItemStack(equipamento, 1);
        projeto.setNivelFerramenta(material.nivelDeEquipamento());
        if (!inventario.consumirMateriais(new ItemStack[] { new ItemStack(material.produto(), lingotes) })) return false;
        projetoPeca = projeto;
        base = material.produto();
        etapa = Etapa.AQUECENDO;
        tempoForja = SEGUNDOS_AQUECIMENTO * GameLoop.FREQUENCIA;
        return true;
    }

    public boolean lingoteNaForja() { return etapa != Etapa.VAZIA; }

    public boolean recolherLingoteFrio(world.Scene cena, entidades.Player jogador) {
        if (etapa != Etapa.FRIA || !operacional()) return false;
        Rectangle alcance = areaBigorna();
        alcance.grow(30, 32);
        if (!alcance.intersects(jogador.getHitbox())) return false;
        Hotbar barra = cena.getHotbarSave();
        if (!barra.adicionar(base)) return false;
        limparBigorna();
        return true;
    }

    public Integer alturaDeEntrega(TipoItem tipo, int x, int largura, int pes) {
        if (!operacional()) return null;
        if (etapa == Etapa.VAZIA) {
            boolean aceito = false;
            for (var candidata : LIGAS) if (candidata.base() == tipo) aceito = true;
            if (aceito) {
                var boca = bocaFornalha();
                if (encaixa(boca, x, largura, pes)) return (int) boca.getMaxY() - 2;
                var bigorna = areaBigorna();
                if (encaixa(bigorna, x, largura, pes)) return (int) bigorna.getMaxY() - 2;
            }
        }
        if (etapa == Etapa.ADITIVOS && aceitaAditivo(tipo)) {
            var bigorna = areaBigorna();
            if (encaixa(bigorna, x, largura, pes)) return (int) bigorna.getMaxY() - 2;
        }
        return null;
    }

    private static boolean encaixa(Rectangle area, int x, int largura, int pes) {
        return x + largura / 2 >= area.x && x + largura / 2 < area.getMaxX()
                && Math.abs(area.getMaxY() - pes) <= 100;
    }

    private boolean aceitaAditivo(TipoItem tipo) {
        if (liga != null) return liga.aditivo(aditivo).getTipo() == tipo;
        for (var candidata : LIGAS)
            if (candidata.base() == base && candidata.quantidadeDeAditivos() > 0
                    && candidata.aditivo(0).getTipo() == tipo) return true;
        return false;
    }

    public boolean martelarBigorna(entidades.Player jogador) {
        if (!operacional() || !jogador.estaNoImpactoVertical()
                || !jogador.cabecaFerramentaAtinge(areaBigorna())) return false;
        boolean moldandoPeca = etapa == Etapa.MOLDANDO_PECA;
        if (!moldandoPeca && etapa != Etapa.PRIMEIROS_GOLPES && etapa != Etapa.ULTIMOS_GOLPES) return false;
        audios.Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        efeitoImpacto = TICKS_IMPACTO;
        if (++golpesNaBigorna == (moldandoPeca ? GOLPES_POR_PECA : GOLPES_POR_ETAPA * lote)) {
            golpesNaBigorna = 0;
            if (moldandoPeca || etapa == Etapa.ULTIMOS_GOLPES || liga != null && liga.quantidadeDeAditivos() == 0) {
                etapa = Etapa.BRILHANDO;
                tempoForja = TICKS_BRILHO;
            } else etapa = Etapa.ADITIVOS;
        }
        return true;
    }

    private void limparBigorna() {
        etapa = Etapa.VAZIA;
        base = null;
        liga = null;
        projetoPeca = null;
        aditivo = recebido = golpesNaBigorna = tempoForja = brilho = 0;
        lote = 1;
        spriteQuente = spriteImpacto = null;
        efeitoImpacto = 0;
    }

    private void trabalharMetal(ColetorItens coletor) {
        if (brilho > 0) brilho--;
        if (efeitoImpacto > 0) efeitoImpacto--;
        if (etapa == Etapa.AQUECENDO && --tempoForja == 0) {
            etapa = Etapa.EM_ARCO;
            tempoForja = duracaoArcos();
            audios.Audio.tocarDescartar();
        } else if (etapa == Etapa.EM_ARCO) {
            if (--tempoForja == 0) {
                etapa = projetoPeca == null ? Etapa.PRIMEIROS_GOLPES : Etapa.MOLDANDO_PECA;
                brilho = 10;
                audios.Audio.tocarColocarObjeto();
                audios.Audio.tocarLingoteNaBigorna();
            }
        } else if (etapa == Etapa.BRILHANDO && --tempoForja == 0) {
            ItemStack produto = projetoPeca == null ? new ItemStack(liga.produto(), lote) : projetoPeca;
            soltarProduto(coletor, produto);
            audios.Audio.tocarConstrucaoConcluida();
            limparBigorna();
        } else if (etapa == Etapa.VAZIA) {
            for (var candidata : LIGAS) {
                if (coletor.receberNaForja(bocaFornalha(), candidata.base())) {
                    base = candidata.base();
                    liga = candidata.quantidadeDeAditivos() == 0 ? candidata : null;
                    etapa = Etapa.AQUECENDO;
                    tempoForja = SEGUNDOS_AQUECIMENTO * GameLoop.FREQUENCIA;
                    return;
                }
            }
            for (var candidata : LIGAS) {
                if (!coletor.receberNaForja(areaBigorna(), candidata.base())) continue;
                base = candidata.base();
                etapa = Etapa.FRIA;
                return;
            }
        } else if (etapa == Etapa.ADITIVOS) {
            for (var candidata : LIGAS) {
                if (candidata.base() != base || liga != null && candidata != liga
                        || candidata.quantidadeDeAditivos() <= aditivo) continue;
                var material = candidata.aditivo(aditivo);
                int necessario = material.getQuantidade() * lote;
                int entregues = coletor.receberNaForja(areaBigorna(), material.getTipo(), necessario - recebido);
                if (entregues == 0) continue;
                liga = candidata;
                brilho = 12;
                recebido += entregues;
                if (recebido == necessario) {
                    recebido = 0;
                    if (++aditivo == liga.quantidadeDeAditivos()) etapa = Etapa.ULTIMOS_GOLPES;
                }
                return;
            }
        }
    }

    private void soltarProduto(ColetorItens coletor, ItemStack produto) {
        Rectangle area = areaBigorna();
        var item = new ItemColetavel(0, 0, produto);
        int x = (int) area.getCenterX() - item.getWidth() / 2;
        int y = area.y + 17 - item.getHeight();
        item.bloquearEntregaAutomatica();
        item.iniciarLancamento(x, y, area.x + 43, getY() + getHeight() - item.getHeight(), 16, 4);
        coletor.adicionar(item);
    }

    public ForjaRustica(int x, int y, Scene cena) {
        super(x, y, ARTE, TipoItem.LINHA, LINHAS, cena,
                (int) (224 * Game.WORLD_SCALE), (int) (112 * Game.WORLD_SCALE), 0, 1);
        hotbar = cena == null ? null : cena.getHotbarSave();
    }

    public static BufferedImage getPrevia() { return ARTE; }

    public Rectangle areaCoberta() {
        return new Rectangle(getX(), getY() + (int) (46 * Game.WORLD_SCALE),
                (int) (214 * Game.WORLD_SCALE), 1);
    }

    public Rectangle areaDeTrabalho() {
        return new Rectangle(getX() + (int) (12 * Game.WORLD_SCALE), getY() + (int) (65 * Game.WORLD_SCALE),
                (int) (196 * Game.WORLD_SCALE), (int) (47 * Game.WORLD_SCALE));
    }

    public Point centroDoFogo() {
        return new Point(getX() + (int) (107 * Game.WORLD_SCALE), getY() + (int) (84 * Game.WORLD_SCALE));
    }

    @Override public void tick() {
        super.tick();
        faseBrasa = (faseBrasa + 1) % 36;
    }

    @Override public void render(Graphics g) {
        super.render(g);
        if (!estaPronta() || estaDestruido() || estaQuebrando()) return;
        desenharLingote(g);
        Point centro = centroDoFogo();
        int pixel = (int) Game.WORLD_SCALE;
        Graphics desenho = g.create();
        try {
            desenho.setColor(BRASA);
            desenho.fillRect(centro.x - 7 * pixel, centro.y, 14 * pixel, 2 * pixel);
            desenho.setColor(FOGO);
            for (int i = 0; i < 3; i++) {
                int altura = 1 + (faseBrasa / 4 + i * 2) % 3;
                desenho.fillRect(centro.x + (i - 1) * 4 * pixel, centro.y - altura * pixel, 2 * pixel, altura * pixel);
            }
        } finally {
            desenho.dispose();
        }
    }

    private TipoItem aditivoIndicado() {
        if (liga != null) return liga.aditivo(aditivo).getTipo();
        for (var candidata : LIGAS)
            if (candidata.base() == base && candidata.quantidadeDeAditivos() > 0)
                return candidata.aditivo(0).getTipo();
        return null;
    }

    private int duracaoArcos() {
        return TICKS_ARCO + (lote - 1) * INTERVALO_LINGOTES;
    }

    private void desenharArcos(Graphics g, int x, int y) {
        int tempo = duracaoArcos() - tempoForja;
        Rectangle boca = bocaFornalha();
        int chegaram = Math.max(0, (tempo - TICKS_ARCO + INTERVALO_LINGOTES) / INTERVALO_LINGOTES);
        if (chegaram > 0) desenharLingoteNoCenario(g, spriteQuente(), x, y + 9);
        for (int i = chegaram; i < lote && i * INTERVALO_LINGOTES <= tempo; i++) {
            double t = (tempo - i * INTERVALO_LINGOTES) / (double) TICKS_ARCO;
            int px = (int) Math.round(boca.getCenterX() * (1 - t) + x * t);
            int py = (int) Math.round(boca.getCenterY() * (1 - t) + y * t - 192 * t * (1 - t));
            desenharLingoteNoCenario(g, spriteQuente(), px, py + 9);
        }
    }

    private BufferedImage spriteQuente() {
        if (spriteQuente != null) return spriteQuente;
        spriteQuente = tingirLingote(false);
        spriteImpacto = tingirLingote(true);
        return spriteQuente;
    }

    private BufferedImage tingirLingote(boolean intenso) {
        BufferedImage original = base.getSpriteColetavel();
        var resultado = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < original.getHeight(); y++) {
            for (int x = 0; x < original.getWidth(); x++) {
                int cor = original.getRGB(x, y);
                int luz = ((cor >> 16 & 255) + (cor >> 8 & 255) + (cor & 255)) / 3;
                int vermelho = intenso ? 180 + luz * 75 / 255 : 96 + luz * 159 / 255;
                int verde = luz * (intenso ? 83 : 130) / 255;
                int azul = luz * (intenso ? 49 : 60) / 255;
                resultado.setRGB(x, y, (cor & 0xff000000) | (vermelho << 16) | (verde << 8) | azul);
            }
        }
        return resultado;
    }

    private void desenharMicroFagulhas(Graphics g, int x, int y) {
        int idade = TICKS_IMPACTO - efeitoImpacto;
        for (int i = 0; i < 9; i++) {
            int vx = i - 4;
            int px = x + vx * (idade + 3) / 2;
            int py = y - 4 - idade * (4 + i % 3) / 2 + idade * idade / 7;
            g.setColor(i % 3 == 0 && idade < 5 ? new Color(0xffe1a0)
                    : idade < 8 ? new Color(0xffa33d) : new Color(0xc44429));
            int tamanho = idade < 5 && i % 3 == 0 ? 2 : 1;
            g.fillRect(px, py, tamanho, tamanho);
        }
    }

    private void desenharLingoteNoCenario(Graphics g, BufferedImage sprite, int centroX, int baseY) {
        int largura = graficos.ArteForja.larguraItemNoCenario(base, sprite);
        int altura = graficos.ArteForja.alturaItemNoCenario(base, sprite);
        SpritePixel.desenhar(g, sprite, centroX - largura / 2, baseY - altura, largura, altura, null);
    }

    private BufferedImage iconeMarreta() {
        ItemStack selecionado = hotbar == null ? null : hotbar.getItemSelecionado();
        if (selecionado != null && selecionado.getTipo() == TipoItem.MARRETA) return selecionado.getIcone();
        return ArteForja.equipamento(TipoItem.MARRETA, 1);
    }

    private void desenharLingote(Graphics g) {
        if (etapa == Etapa.VAZIA || etapa == Etapa.AQUECENDO) return;
        Rectangle area = areaBigorna();
        int x = (int) area.getCenterX(), y = area.y + 8;
        if (etapa == Etapa.EM_ARCO) {
            desenharArcos(g, x, y);
            return;
        }
        if (etapa == Etapa.FRIA) desenharLingoteNoCenario(g, base.getSpriteColetavel(), x, y + 9);
        else {
            boolean faisca = brilho > 0 || etapa == Etapa.BRILHANDO && tempoForja % 6 >= 3;
            BufferedImage normal = spriteQuente();
            boolean pulsoVermelho = efeitoImpacto > 0 ? (TICKS_IMPACTO - efeitoImpacto) % 6 < 3 : faisca;
            if (etapa == Etapa.BRILHANDO && projetoPeca != null) {
                BufferedImage peca = projetoPeca.getIcone();
                int largura = ArteForja.larguraItemNoCenario(projetoPeca.getTipo(), peca);
                int altura = ArteForja.alturaItemNoCenario(projetoPeca.getTipo(), peca);
                SpritePixel.desenhar(g, peca, x - largura / 2, y + 9 - altura, largura, altura, null);
            } else desenharLingoteNoCenario(g, pulsoVermelho ? spriteImpacto : normal, x, y + 9);
            if (efeitoImpacto > 0) desenharMicroFagulhas(g, x, y);
            g.setColor(new Color(0xffffde));
            if (faisca) {
                g.fillRect(x - 16, y - 5, 3, 3);
                g.fillRect(x + 14, y - 9, 3, 3);
            }
        }
        Graphics indicador = g.create();
        try {
            int topo = y - 47;
            indicador.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            indicador.setColor(new Color(0xffe8b5));
            switch (etapa) {
                case FRIA -> {
                    SpritePixel.desenhar(indicador, ARTE, x - 33, topo + 3, 25, 13, null);
                    indicador.drawString("Aquecer", x - 3, topo + 13);
                    indicador.drawString(input.Dicas.texto("J recolher"), x - 23, topo + 24);
                }
                case PRIMEIROS_GOLPES, ULTIMOS_GOLPES -> {
                    SpritePixel.desenhar(indicador, iconeMarreta(), x - 30, topo + 4, null);
                    desenharGolpes(indicador, GOLPES_POR_ETAPA * lote - golpesNaBigorna, x - 8, topo + 13);
                    indicador.drawString(input.Dicas.texto("↓ + U"), x - 8, topo + 24);
                }
                case MOLDANDO_PECA -> {
                    BufferedImage peca = projetoPeca.getIcone();
                    int largura = ArteForja.larguraItemNoCenario(projetoPeca.getTipo(), peca);
                    int altura = ArteForja.alturaItemNoCenario(projetoPeca.getTipo(), peca);
                    SpritePixel.desenhar(indicador, peca, x - largura / 2, topo + 5 - altura, largura, altura, null);
                    desenharGolpes(indicador, GOLPES_POR_PECA - golpesNaBigorna, x - 28, topo + 16);
                    indicador.drawString(input.Dicas.texto("↓ + U"), x - 13, topo + 27);
                }
                case ADITIVOS -> {
                    TipoItem tipo = aditivoIndicado();
                    if (tipo != null) {
                        BufferedImage icone = ArteForja.iconeMaterialInventario(tipo);
                        if (icone == null) icone = tipo.getSprite();
                        int largura = ArteForja.larguraItemNoCenario(tipo, icone);
                        int altura = ArteForja.alturaItemNoCenario(tipo, icone);
                        SpritePixel.desenhar(indicador, icone, x - largura / 2,
                                topo + 14 - altura / 2, largura, altura, null);
                        if (liga != null) {
                            indicador.setColor(Color.WHITE);
                            indicador.drawString(recebido + "/" + (liga.aditivo(aditivo).getQuantidade() * lote),
                                    x + largura / 2 + 3, topo + 17);
                        }
                    }
                }
                case BRILHANDO -> indicador.drawString("Finalizando", x - 23, topo + 18);
                default -> { }
            }
        } finally {
            indicador.dispose();
        }
    }

    private static void desenharGolpes(Graphics g, int restantes, int x, int y) {
        Graphics texto = g.create();
        try {
            String rotulo = restantes + (restantes == 1 ? " golpe" : " golpes");
            texto.setFont(g.getFont().deriveFont(11f));
            texto.setColor(Color.BLACK);
            texto.drawString(rotulo, x + 1, y + 1);
            texto.setColor(Color.WHITE);
            texto.drawString(rotulo, x, y);
        } finally {
            texto.dispose();
        }
    }

    @Override public boolean estaPronta() { return golpes == MARTELADAS; }

    private boolean quitadaNaReceitaAnterior() {
        return ferroAntigo == LINGOTES_ANTIGOS;
    }

    private boolean temMateriais() {
        return quitadaNaReceitaAnterior() || (super.estaPronta() && pedras == PEDRAS && carvoes == CARVOES);
    }

    @Override public int getQuantidadeFaltante(TipoItem tipo) {
        return switch (tipo) {
            case LINHA -> quitadaNaReceitaAnterior() ? 0 : super.getQuantidadeFaltante(tipo);
            case PEDRA -> quitadaNaReceitaAnterior() ? 0 : PEDRAS - pedras;
            case CARVAO -> quitadaNaReceitaAnterior() ? 0 : CARVOES - carvoes;
            default -> -1;
        };
    }

    public int getPedrasRecebidas() { return pedras; }
    public int getCarvoesRecebidos() { return carvoes; }
    public int getFerroAntigo() { return ferroAntigo; }

    @Override public void receberMateriais(ColetorItens coletor) {
        if (operacional()) {
            if (temPecasForjadas()) {
                pontasForjadas.forEach((metal, ferramentas) -> ferramentas.forEach(ferramenta -> {
                    ItemStack peca = new ItemStack(ferramenta, 1);
                    peca.setNivelFerramenta(metal.nivelDeEquipamento());
                    soltarProduto(coletor, peca);
                }));
                pontasForjadas.clear();
            }
            trabalharMetal(coletor);
            return;
        }
        if (temMateriais() || estaDestruido() || estaQuebrando() || estaMarcadoParaDesmontar()) return;
        if (ferroAntigo > 0) {
            var devolucao = new ItemColetavel(getX() + getWidth() / 2, getY() + getHeight() - 32,
                    new ItemStack(TipoItem.BARRA_FERRO, ferroAntigo));
            devolucao.bloquearEntregaAutomatica();
            coletor.adicionar(devolucao);
            ferroAntigo = 0;
        }
        int linhasRecebidas = receberMaterialPrincipal(coletor);
        int pedrasRecebidas = coletor.entregarMateriais(getHitbox(), TipoItem.PEDRA, PEDRAS - pedras);
        int carvoesRecebidos = coletor.entregarMateriais(getHitbox(), TipoItem.CARVAO, CARVOES - carvoes);
        pedras += pedrasRecebidas;
        carvoes += carvoesRecebidos;
        if (linhasRecebidas + pedrasRecebidas + carvoesRecebidos > 0) tocarEntrega();
    }

    @Override public boolean podeReceberGolpe(ItemStack ferramenta) {
        return temMateriais() && !estaPronta() && !estaDestruido() && !estaQuebrando()
                && !estaMarcadoParaDesmontar() && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
    }

    @Override public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) return false;
        golpes++;
        iniciarTremor();
        audios.Audio.tocarImpactoFerramenta(TipoItem.MARRETA);
        if (estaPronta()) audios.Audio.tocarConstrucaoConcluida();
        return true;
    }

    @Override public void renderIndicador(Graphics g) {
        if (estaPronta()) return;
        TipoItem tipo = TipoItem.MARRETA;
        int recebido = golpes;
        int total = MARTELADAS;
        if (!temMateriais()) {
            if (!super.estaPronta()) {
                tipo = TipoItem.LINHA;
                recebido = getMateriaisInvestidos();
                total = LINHAS;
            } else if (pedras < PEDRAS) {
                tipo = TipoItem.PEDRA;
                recebido = pedras;
                total = PEDRAS;
            } else {
                tipo = TipoItem.CARVAO;
                recebido = carvoes;
                total = CARVOES;
            }
        }
        Graphics desenho = g.create();
        try {
            desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            BufferedImage icone = tipo.getSprite();
            int largura = icone.getWidth() + desenho.getFontMetrics().stringWidth(recebido + "/" + total);
            desenharProgresso(desenho, icone, icone.getWidth(), icone.getHeight(),
                    recebido, total, getX() + (getWidth() - largura) / 2);
        } finally {
            desenho.dispose();
        }
    }

    @Override public void salvarEstado(DadosSave dados, String chave) {
        super.salvarEstado(dados, chave);
        dados.inteiro(chave + ".golpes", golpes);
        dados.inteiro(chave + ".pedras", pedras);
        dados.inteiro(chave + ".carvoes", carvoes);
        dados.inteiro(chave + ".ferroAntigo", ferroAntigo);
        dados.texto(chave + ".etapaForja", etapa.name());
        dados.inteiro(chave + ".loteForja", lote);
        if (base != null) dados.texto(chave + ".baseForja", base.name());
        if (liga != null) dados.texto(chave + ".ligaForja", liga.name());
        if (projetoPeca != null) dados.item(chave + ".projetoPeca", projetoPeca);
        dados.inteiro(chave + ".golpesNaBigorna", golpesNaBigorna);
        dados.inteiro(chave + ".aditivoForja", aditivo);
        dados.inteiro(chave + ".recebidoForja", recebido);
        dados.inteiro(chave + ".tempoForja", tempoForja);
        if (temPecasForjadas()) {
            String pontas = pontasForjadas.entrySet().stream()
                    .flatMap(entrada -> entrada.getValue().stream().map(tipo -> entrada.getKey().name() + ":" + tipo.name()))
                    .collect(java.util.stream.Collectors.joining(","));
            dados.texto(chave + ".pontasForjadas", pontas);
        }
    }

    @Override protected int restaurarMaterialPrincipal(DadosSave dados, String chave) {
        return TipoItem.BARRA_FERRO.name().equals(dados.texto(chave + ".materialConstrucao"))
                ? 0 : super.restaurarMaterialPrincipal(dados, chave);
    }

    @Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
        super.carregarEstado(dados, chave, cena, contexto);
        if (TipoItem.BARRA_FERRO.name().equals(dados.texto(chave + ".materialConstrucao"))) {
            ferroAntigo = dados.intervalo(chave + ".materiaisRecebidos", 0, LINGOTES_ANTIGOS);
        } else {
            pedras = dados.intervalo(chave + ".pedras", 0, PEDRAS);
            carvoes = dados.intervalo(chave + ".carvoes", 0, CARVOES);
            ferroAntigo = dados.intervalo(chave + ".ferroAntigo", 0, LINGOTES_ANTIGOS);
        }
        golpes = dados.intervalo(chave + ".golpes", 0, temMateriais() ? MARTELADAS : 0);
        limparBigorna();
        pontasForjadas.clear();
        if (dados.contem(chave + ".pontasForjadas")) {
            for (String ponta : dados.texto(chave + ".pontasForjadas").split(",")) {
                String[] partes = ponta.split(":", -1);
                if (partes.length != 2) throw new IllegalArgumentException("Ponta forjada inválida.");
                guardarPontaForjada(LigaForja.valueOf(partes[0]), TipoItem.valueOf(partes[1]));
            }
        }
        if (!dados.contem(chave + ".etapaForja")) return;
        etapa = Etapa.valueOf(dados.texto(chave + ".etapaForja"));
        if (etapa == Etapa.VAZIA) return;
        base = TipoItem.valueOf(dados.texto(chave + ".baseForja"));
        base = switch (base) {
            case MINERIO_VENENITA -> TipoItem.VENENITA_BRUTA;
            case MINERIO_DIAMANTITA -> TipoItem.DIAMANTITA_BRUTA;
            case MINERIO_DRAGONICO -> TipoItem.DRAGONITA_BRUTA;
            default -> base;
        };
        if (dados.contem(chave + ".ligaForja")) liga = LigaForja.valueOf(dados.texto(chave + ".ligaForja"));
        if (dados.contem(chave + ".projetoPeca.tipo")) {
            projetoPeca = dados.item(chave + ".projetoPeca");
            // Um cabo antigo em andamento devolve o metal na próxima atualização.
            if (projetoPeca != null && projetoPeca.getTipo() == base
                    && (dados.texto(chave + ".projetoPeca.tipo").equals(TipoItem.CABO_FORJADO.name())
                        || etapa == Etapa.BRILHANDO && liga == null && projetoPeca.getQuantidade() <= 2)) {
                etapa = Etapa.BRILHANDO;
                tempoForja = 1;
                return;
            }
            if (projetoPeca == null || !projetoPeca.getTipo().ehEquipamentoForjavel()
                    || LigaForja.paraNivel(projetoPeca.getNivelFerramenta()) == null
                    || LigaForja.paraNivel(projetoPeca.getNivelFerramenta()).produto() != base)
                throw new IllegalArgumentException("Projeto de forja inválido.");
        }
        if (etapa == Etapa.MOLDANDO_PECA && projetoPeca == null)
            throw new IllegalArgumentException("Projeto de forja ausente.");
        int maximo = liga == null || projetoPeca != null ? 1 : liga.produto().getLimitePilha();
        lote = dados.contem(chave + ".loteForja") ? dados.intervalo(chave + ".loteForja", 1, maximo) : 1;
        golpesNaBigorna = dados.intervalo(chave + ".golpesNaBigorna", 0,
                (etapa == Etapa.MOLDANDO_PECA ? GOLPES_POR_PECA : GOLPES_POR_ETAPA * lote) - 1);
        aditivo = dados.intervalo(chave + ".aditivoForja", 0, liga == null ? 0 : liga.quantidadeDeAditivos());
        int limite = liga != null && aditivo < liga.quantidadeDeAditivos()
                ? liga.aditivo(aditivo).getQuantidade() * lote - 1 : 0;
        recebido = dados.intervalo(chave + ".recebidoForja", 0, limite);
        tempoForja = dados.intervalo(chave + ".tempoForja", etapa == Etapa.EM_ARCO ? 1 : 0,
                etapa == Etapa.EM_ARCO ? duracaoArcos() : 2 * GameLoop.FREQUENCIA);
    }
}
