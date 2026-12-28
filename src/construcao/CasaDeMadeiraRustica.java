package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import audios.Audio;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;
import world.CasaInterior;
import world.Scene;

public class CasaDeMadeiraRustica extends MoverConstrucao {
	public static final int RECEITA_CONSTRUTOR = 4;

	public static final int TRONCOS_NECESSARIOS = 1;
	public static final int MADEIRAS_NECESSARIAS = 1;
	public static final int PEDRAS_NECESSARIAS = 1;
	public static final int GOLPES_NECESSARIOS = 5;

	private static final BufferedImage IMAGEM = new Spritsheet(
			"/res/COSTRUÇAO/CASAS/casadeMaderiaRustica.png").spritsheet;
	public static final world.PerfilTelhado PERFIL_TELHADO = new world.PerfilTelhado(IMAGEM, 16, 80);
	public static final int LARGURA = (int) (IMAGEM.getWidth() * Game.WORLD_SCALE);
	public static final int ALTURA = (int) (IMAGEM.getHeight() * Game.WORLD_SCALE);

	private int troncosRecebidos;
	private int madeirasRecebidas;
	private int pedrasRecebidas;
	private int golpesRecebidos;

	private CasaInterior interior;

	public CasaDeMadeiraRustica(int x, int y) {
		this(x, y, IMAGEM);
	}

	protected CasaDeMadeiraRustica(int x, int y, BufferedImage imagem) {
		super(x, y, escala(imagem.getWidth()), escala(imagem.getHeight()), imagem);
		configurarHitboxCasa();
	}

	protected void configurarHitboxCasa() {
		// Contorno das paredes de troncos; o telhado não ocupa área de construção.
		configurarHitbox(escala(16), escala(80), escala(176), escala(64));
	}

	public static BufferedImage getImagem() {
		return IMAGEM;
	}

	// PRÉVIA MENOR PARA CABER NO PAINEL DO INVENTÁRIO.
	public static BufferedImage getPrevia() {
		int largura = 120;
		int altura = Math.max(1, IMAGEM.getHeight() * largura / IMAGEM.getWidth());

		BufferedImage previa = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);

		Graphics desenho = previa.getGraphics();

		try {
			desenho.drawImage(IMAGEM, 0, 0, largura, altura, null);
		} finally {
			desenho.dispose();
		}

		return previa;
	}

	public world.PerfilTelhado perfilTelhado() { return PERFIL_TELHADO; }
	protected int golpesNecessarios() { return GOLPES_NECESSARIOS; }
	protected int golpesRecebidos() { return golpesRecebidos; }
	protected boolean materiaisCompletos() {
		return troncosRecebidos == TRONCOS_NECESSARIOS && madeirasRecebidas == MADEIRAS_NECESSARIAS
				&& pedrasRecebidas == PEDRAS_NECESSARIAS;
	}

	public boolean estaPronta() {
		return golpesRecebidos >= golpesNecessarios();
	}

	public void receberMateriais(ColetorItens coletor) {
		if (materiaisCompletos()) {
			return;
		}

		int troncos = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA, TRONCOS_NECESSARIOS - troncosRecebidos);

		int madeiras = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA_FINA,
				MADEIRAS_NECESSARIAS - madeirasRecebidas);

		int pedras = coletor.entregarMateriais(getHitbox(), TipoItem.PEDRA, PEDRAS_NECESSARIAS - pedrasRecebidas);

		troncosRecebidos += troncos;
		madeirasRecebidas += madeiras;
		pedrasRecebidas += pedras;

		if (troncos + madeiras + pedras > 0) {
			Audio.tocarConfirmarMaterial();
		}
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		return materiaisCompletos() && !estaPronta() && ferramenta != null && ferramenta.getTipo() == TipoItem.MARRETA;
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta)) {
			return false;
		}

		golpesRecebidos++;
		iniciarTremor();
		Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

		if (estaPronta()) {
			Audio.tocarConstrucaoConcluida();
		}

		return true;
	}

	public Rectangle getPorta() {
		// COORDENADAS DA PORTA NO SPRITE ORIGINAL.
		return new Rectangle(getX() + escala(39), getY() + escala(100), escala(28), escala(44));
	}

	protected static int escala(int valor) {
		return (int) (valor * Game.WORLD_SCALE);
	}

	public CasaInterior getInterior(Player jogador, Hotbar hotbar, Scene exterior) {

		if (interior == null) {
			interior = criarInterior(jogador, hotbar, exterior);
		}

		return interior;
	}

	protected CasaInterior criarInterior(Player jogador, Hotbar hotbar, Scene exterior) {
		return new CasaInterior(jogador, hotbar, exterior);
	}

	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
	    if (tipo == TipoItem.MADEIRA) {
	        return Math.max(0, TRONCOS_NECESSARIOS - troncosRecebidos);
	    }

	    if (tipo == TipoItem.MADEIRA_FINA) {
	        return Math.max(0, MADEIRAS_NECESSARIAS - madeirasRecebidas);
	    }

	    if (tipo == TipoItem.PEDRA) {
	        return Math.max(0, PEDRAS_NECESSARIAS - pedrasRecebidas);
	    }

	    return -1;
	}
	
	@Override
	public void render(Graphics g) {
	    Graphics2D desenho = (Graphics2D) g.create();

	    try {
	        if (!estaPronta()) {
	            desenho.setComposite(AlphaComposite.SrcOver.derive(0.45f));
	        }

	        desenho.drawImage(
	            sprite,
	            getX() + getDeslocamentoTremor(),
	            getY(),
	            getWidth(),
	            getHeight(),
	            null
	        );
	    } finally {
	        desenho.dispose();
	    }

	    // ESTE MÉTODO DESENHA SOMENTE A CASA.
	}

	// DESENHA A RECEITA DEPOIS DOS OBJETOS DO CENÁRIO.
	public void renderIndicador(Graphics g) {
	    if (estaPronta()) {
	        return;
	    }

	    boolean materiaisEntregues = materiaisCompletos();
	    int quantidade = materiaisEntregues ? 1 : 3;
	    int ix = getX() + (LARGURA - quantidade * 64) / 2;
	    int iy = getY() - 35;

	    if (!materiaisEntregues) {
	        renderIndicador(
	            g, ix, iy, TipoItem.MADEIRA,
	            troncosRecebidos, TRONCOS_NECESSARIOS
	        );

	        renderIndicador(
	            g, ix + 64, iy, TipoItem.MADEIRA_FINA,
	            madeirasRecebidas, MADEIRAS_NECESSARIAS
	        );

	        renderIndicador(
	            g, ix + 128, iy, TipoItem.PEDRA,
	            pedrasRecebidas, PEDRAS_NECESSARIAS
	        );
	    } else {
	        renderIndicador(
	            g, ix, iy, TipoItem.MARRETA,
	            golpesRecebidos, GOLPES_NECESSARIOS
	        );
	    }
	}
	
	protected void renderIndicador(
	        Graphics g,
	        int x,
	        int y,
	        TipoItem item,
	        int recebido,
	        int necessario) {

	    Graphics desenho = g.create();

	    try {
	        // MESMO FUNDO E TAMANHO UTILIZADOS NA SERRA.

	        // ÍCONE DO MATERIAL OU DA FERRAMENTA.
	        desenho.drawImage(
	            item.getSprite(),
	            x + 10, y + 5,
	            16, 16,
	            null
	        );

	        desenho.setFont(
	            new Font(Font.SANS_SERIF, Font.BOLD, 10)
	        );

	        // MOSTRA O PROGRESSO COM A SEPARAÇÃO CORRETA.
	        String texto = recebido + "/" + necessario;

	        int textoX = x + 32
	            + (32 - desenho.getFontMetrics()
	                .stringWidth(texto)) / 2;

	        // SOMBRA PARA FACILITAR A LEITURA.
	        desenho.setColor(Color.BLACK);
	        desenho.drawString(texto, textoX + 1, y + 21);

	        desenho.setColor(Color.WHITE);
	        desenho.drawString(texto, textoX, y + 20);
	    } finally {
	        desenho.dispose();
	    }
	}
	
	

    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);

        d.inteiro(c + ".troncosRecebidos", troncosRecebidos);
        d.inteiro(c + ".madeirasRecebidas", madeirasRecebidas);
        d.inteiro(c + ".pedrasRecebidas", pedrasRecebidas);
        d.inteiro(c + ".golpesRecebidos", golpesRecebidos);
        d.logico(c + ".temInterior", interior != null);
        if (interior != null) interior.salvarEstadoMundo(d, c + ".interior");
    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);
		configurarHitboxCasa();

        troncosRecebidos = d.intervalo(c + ".troncosRecebidos", 0, 1);
        madeirasRecebidas = d.intervalo(c + ".madeirasRecebidas", 0, 1);
        pedrasRecebidas = d.intervalo(c + ".pedrasRecebidas", 0, 1);
        golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, golpesNecessarios());
        carregarMateriaisAdicionais(d, c);
        if (golpesRecebidos > 0 && !materiaisCompletos())
            throw new IllegalArgumentException("Casa com progresso inconsistente.");
        if (d.logico(c + ".temInterior")) {
            if (!estaPronta()) throw new IllegalArgumentException("Interior de casa incompleta.");
            interior = criarInterior(Game.player, cena.getHotbarSave(), cena);
            interior.prepararEstadoMundo(d, c + ".interior", contexto).run();
        }
    }
    
    protected void carregarMateriaisAdicionais(save.DadosSave d, String c) {}

    public CasaInterior getInteriorExistente() {
        return interior;
    }

}
