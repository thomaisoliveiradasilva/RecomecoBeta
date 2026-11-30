package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;

public class ProjetoCarroca extends MoverConstrucao {
    @Override
    protected java.awt.Rectangle getAreaVisualDesmontagem() {
        return new java.awt.Rectangle(getX(), getY() + DESLOCAMENTO_CARROCA_Y,
                LARGURA, (int) (IMAGEM.getHeight() * Game.WORLD_SCALE));
    }


    // QUANTIDADES NECESSÁRIAS PARA CONSTRUIR A CARROÇA.
    public static final int MADEIRAS_NECESSARIAS = 50;
    private static final int TRONCOS_RECEITA_ANTIGA = 20;
    public static final int GOLPES_NECESSARIOS = 15;

    // USA AS MESMAS MEDIDAS DA HITBOX DA CARROÇA EXISTENTE.
    public static final int LARGURA = (int) (80 * Game.WORLD_SCALE);
    public static final int ALTURA = (int) (32 * Game.WORLD_SCALE);

    // COMPENSA O DESLOCAMENTO VERTICAL DA HITBOX DA CARROÇA.
    private static final int DESLOCAMENTO_CARROCA_Y = 12;

    private static final Spritsheet FOLHA =
            new Spritsheet("/res/veiculos/carroçaSprite-Sheet.png");

    private static final BufferedImage IMAGEM =
            FOLHA.getSprite(0, 0, 80, FOLHA.spritsheet.getHeight());


    public static BufferedImage getPrevia() {
        return IMAGEM;
    }

    private enum Estado {
        RECEBENDO_MATERIAL, CONSTRUINDO, PRONTA
    }

    private Estado estado = Estado.RECEBENDO_MATERIAL;
    private int madeirasRecebidas;
    private int troncosDaReceitaAntiga;
    private int golpesRecebidos;

    public ProjetoCarroca(int x, int y) {
        super(x, y, LARGURA, ALTURA, IMAGEM);

        // RESERVA A MESMA ÁREA QUE A CARROÇA OCUPARÁ QUANDO PRONTA.
        configurarHitbox(0, 0, LARGURA, ALTURA);
    }

    public boolean estaPronta() {
        return estado == Estado.PRONTA;
    }

    public void receberMateriais(ColetorItens coletor) {
        if (estado != Estado.RECEBENDO_MATERIAL) {
            return;
        }

        // RECEBE SOMENTE AS QUANTIDADES QUE AINDA FALTAM.
        int madeiras = coletor.entregarMateriais(
                getHitbox(),
                TipoItem.MADEIRA_FINA,
                custoMaterial(TipoItem.MADEIRA_FINA, MADEIRAS_NECESSARIAS) - madeirasRecebidas);

        if (madeiras == 0) {
            return;
        }

        madeirasRecebidas += madeiras;
        Audio.tocarConfirmarMaterial();

        if (getQuantidadeFaltante(TipoItem.MADEIRA_FINA) == 0) {
            estado = Estado.CONSTRUINDO;
        }
    }

    @Override
    public boolean podeReceberGolpe(ItemStack ferramenta) {
        return estado == Estado.CONSTRUINDO
                && ferramenta != null
                && ferramenta.getTipo() == TipoItem.MARRETA;
    }

    @Override
    public boolean receberGolpe(ItemStack ferramenta) {
        if (!podeReceberGolpe(ferramenta)) {
            return false;
        }

        golpesRecebidos++;
        iniciarTremor();
        Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

        // CONCLUI O PROJETO NA DÉCIMA QUINTA MARTELADA.
        if (golpesRecebidos >= GOLPES_NECESSARIOS) {
            estado = Estado.PRONTA;
            Audio.tocarConstrucaoConcluida();
        }

        return true;
    }

    public veiculos.Carroca criarCarroca() {
        if (!estaPronta()) {
            throw new IllegalStateException("Projeto ainda não concluído");
        }

        // MANTÉM A HITBOX NA MESMA POSIÇÃO DO PROJETO.
        var carroca = new veiculos.Carroca(getX(), getY() + DESLOCAMENTO_CARROCA_Y);
        carroca.animarConclusaoConstrucao();
        return carroca;
    }

    @Override
    public void render(Graphics g) {
        Graphics2D desenho = (Graphics2D) g.create();

        try {
            desenho.translate(getDeslocamentoTremor(), 0);
            desenho.setComposite(AlphaComposite.SrcOver.derive(0.45f));

            desenho.drawImage(
                IMAGEM,
                getX(),
                getY() + DESLOCAMENTO_CARROCA_Y,
                LARGURA,
                (int) (IMAGEM.getHeight() * Game.WORLD_SCALE),
                null
            );
        } finally {
            desenho.dispose();
        }

        // ESTE MÉTODO DESENHA SOMENTE O PROJETO DA CARROÇA.
    }

    // DESENHA A RECEITA SEPARADAMENTE, NA CAMADA DA FRENTE.
    public void renderIndicador(Graphics g) {
        if (estaPronta()) {
            return;
        }

        int ix = getX() + (LARGURA - 64) / 2;
        int iy = getY() - 35;

        if (estado == Estado.RECEBENDO_MATERIAL) {
            renderIndicador(
                g, ix, iy, TipoItem.MADEIRA_FINA,
                madeirasRecebidas, custoMaterial(TipoItem.MADEIRA_FINA, MADEIRAS_NECESSARIAS)
            );

        } else {
            renderIndicador(
                g, ix, iy, TipoItem.MARRETA,
                golpesRecebidos, GOLPES_NECESSARIOS
            );
        }
    }

    private void renderIndicador(
            Graphics g, int x, int y,
            TipoItem item, int recebido, int necessario) {

        Graphics desenho = g.create();

        try {
            desenho.drawImage(
                    item.getSprite(), x + 10, y + 5, 16, 16, null);

            desenho.setFont(
                    new Font(Font.SANS_SERIF, Font.BOLD, 10));

            String texto = recebido + "/" + necessario;
            int textoX = x + 32
                    + (32 - desenho.getFontMetrics()
                            .stringWidth(texto)) / 2;

            // DESENHA A SOMBRA E O NÚMERO DO INDICADOR.
            desenho.setColor(Color.BLACK);
            desenho.drawString(texto, textoX + 1, y + 21);

            desenho.setColor(Color.WHITE);
            desenho.drawString(texto, textoX, y + 20);
        } finally {
            desenho.dispose();
        }
    }
    
    @Override
    public int getQuantidadeFaltante(TipoItem tipo) {
        if (tipo == TipoItem.MADEIRA_FINA) {
            return Math.max(0, custoMaterial(TipoItem.MADEIRA_FINA, MADEIRAS_NECESSARIAS) - madeirasRecebidas);
        }

        return -1;
    }

    public int getTroncosDaReceitaAntiga() {
        return troncosDaReceitaAntiga;
    }
    


    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);

        d.texto(c + ".estado", estado.name());
        d.inteiro(c + ".madeirasRecebidas", madeirasRecebidas);
        if (troncosDaReceitaAntiga > 0) d.inteiro(c + ".troncosRecebidos", troncosDaReceitaAntiga);
        d.inteiro(c + ".golpesRecebidos", golpesRecebidos);

    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);

        estado = Estado.valueOf(d.texto(c + ".estado"));
        madeirasRecebidas = d.intervalo(c + ".madeirasRecebidas", 0, custoMaterial(TipoItem.MADEIRA_FINA, MADEIRAS_NECESSARIAS));
        boolean temTroncosAntigos = d.contem(c + ".troncosRecebidos");
        troncosDaReceitaAntiga = temTroncosAntigos
                ? d.intervalo(c + ".troncosRecebidos", 0, custoMaterial(TipoItem.MADEIRA, TRONCOS_RECEITA_ANTIGA))
                : 0;
        golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, GOLPES_NECESSARIOS);
        boolean materiaisCompletos = getQuantidadeFaltante(TipoItem.MADEIRA_FINA) == 0;
        // Projetos antigos que só aguardavam troncos passam para as marteladas.
        if (temTroncosAntigos && materiaisCompletos && estado == Estado.RECEBENDO_MATERIAL && golpesRecebidos == 0) {
            estado = Estado.CONSTRUINDO;
        }
        save.ObjetosSave.validarConstrucao(estado.name(), materiaisCompletos, golpesRecebidos, GOLPES_NECESSARIOS);
    }

}
