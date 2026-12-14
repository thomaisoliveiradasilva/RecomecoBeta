package construcao;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;
import java.awt.Font;

public class Escada extends MoverConstrucao {
	public static final int MATERIAL_NECESSARIO = 10;
	public static final int LINGOTES_NECESSARIOS = 1;
	// 16X32 NA ARTE; PRESERVA A ESCALA ATUAL DO MUNDO.
	public static final int LARGURA = (int) (16 * Game.WORLD_SCALE);
	public static final int ALTURA = (int) (32 * Game.WORLD_SCALE);

	// USA EXATAMENTE O MESMO FUNDO DAS OUTRAS CONSTRUÇÕES.
	private static final Spritsheet FOLHA = new Spritsheet("/res/items/TODOS OS ITENS-.png");
	private static final BufferedImage ICONE = FOLHA.getSprite(80, 48, 16, 16);
	private static final BufferedImage PROJETO = FOLHA.getSprite(160, 384, 16, 32);
	private static final BufferedImage PRONTA = FOLHA.getSprite(160, 416, 16, 32);
	private static final BufferedImage OMBRO = FOLHA.getSprite(176, 432, 32, 16);

	private int materiaisRecebidos;
	private int lingotesRecebidos;
	private boolean prontaAntesDaReceitaComFerro;

	public Escada(int x, int y) {
		super(x, y, LARGURA, ALTURA, PROJETO);
	}

	public static BufferedImage getIcone() {
		return ICONE;
	}

	public static BufferedImage getPrevia() {
		return PRONTA;
	}

	public static Escada criarPronta(int x, int y) {
		Escada escada = new Escada(x, y);
		escada.materiaisRecebidos = MATERIAL_NECESSARIO;
		escada.lingotesRecebidos = LINGOTES_NECESSARIOS;
		escada.sprite = PRONTA;
		return escada;
	}

	public boolean estaPronta() {
		return materiaisRecebidos == custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO)
				&& (prontaAntesDaReceitaComFerro || lingotesRecebidos == LINGOTES_NECESSARIOS);
	}

	public int getLingotesRecebidos() { return lingotesRecebidos; }

	// SALVA A POSIÇÃO E O PROGRESSO DA ESCADA.
	public void salvarDados(save.DadosSave dados, String chave) {
	    salvarDominio(dados, chave);
	    dados.inteiro(chave + ".x", getX());
	    dados.inteiro(chave + ".y", getY());
	    dados.inteiro(chave + ".materiais", materiaisRecebidos);
	    salvarFerro(dados, chave);
	}

	// RECONSTRÓI A ESCADA SEM CONSUMIR RECURSOS NOVAMENTE.
	public static Escada carregarDados(
	        save.DadosSave dados, String chave) {

	    int x = dados.inteiro(chave + ".x");
	    int y = dados.inteiro(chave + ".y");
	    int materiais = dados.inteiro(chave + ".materiais");

	    Escada escada = new Escada(x, y);
	    escada.carregarDominio(dados, chave);
	    if (materiais < 0 || materiais > escada.custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO)) {
	        throw new IllegalArgumentException(
	                "Quantidade de materiais inválida na escada.");
	    }

	    escada.materiaisRecebidos = materiais;
	    escada.carregarFerro(dados, chave);

	    // RESTAURA A APARÊNCIA SEM EXECUTAR A CONSTRUÇÃO.
	    escada.sprite =
	            escada.estaPronta() ? PRONTA : PROJETO;

	    return escada;
	}
	
	
	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
		return switch (tipo) {
			case MADEIRA_FINA -> custoMaterial(tipo, MATERIAL_NECESSARIO) - materiaisRecebidos;
			case BARRA_FERRO_REFORCADO -> prontaAntesDaReceitaComFerro ? 0 : LINGOTES_NECESSARIOS - lingotesRecebidos;
			default -> -1;
		};
	}

	public void receberMateriais(ColetorItens coletor) {
		if (estaPronta())
			return;
		int recebidos = coletor.entregarMateriais(getHitbox(), TipoItem.MADEIRA_FINA,
				custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO) - materiaisRecebidos);
		int ferro = coletor.entregarMateriais(getHitbox(), TipoItem.BARRA_FERRO_REFORCADO,
				LINGOTES_NECESSARIOS - lingotesRecebidos);
		if (recebidos == 0 && ferro == 0)
			return;
		materiaisRecebidos += recebidos;
		lingotesRecebidos += ferro;
		Audio.tocarConfirmarMaterial();
		if (estaPronta()) {
			sprite = PRONTA;
			Audio.tocarConstrucaoConcluida();
		}
	}

	public Rectangle getApoio() {
		return new Rectangle(getX(), getY(), LARGURA, 1);
	}

	@Override
	public void render(Graphics g) {
		// DESENHA SOMENTE A ESCADA NA CAMADA DO CENÁRIO.
		g.drawImage(sprite, getX(), getY(), LARGURA, ALTURA, null);
	}

	public void renderIndicador(Graphics g) {
		// ESCONDE AS INFORMAÇÕES QUANDO A ESCADA ESTIVER PRONTA.
		if (estaPronta()) {
			return;
		}

		// CENTRALIZA O QUADRO ACIMA DA ESCADA.
		int ix = getX() + LARGURA / 2 - 36;
		int iy = getY() - 35;
		String madeira = materiaisRecebidos + "/" + custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO);
		String ferro = lingotesRecebidos + "/" + LINGOTES_NECESSARIOS;

		Graphics desenho = g.create();

		try {
			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
			desenharProgresso(desenho, TipoItem.MADEIRA_FINA, madeira, ix, iy);
			desenharProgresso(desenho, TipoItem.BARRA_FERRO_REFORCADO, ferro, ix + 40, iy);
		} finally {
			desenho.dispose();
		}
	}

	private void desenharProgresso(Graphics g, TipoItem tipo, String quantidade, int x, int y) {
		g.drawImage(tipo.getSprite(), x, y, 16, 16, null);
		g.setColor(Color.BLACK);
		g.drawString(quantidade, x + 17, y + 12);
		g.setColor(Color.WHITE);
		g.drawString(quantidade, x + 16, y + 11);
	}

	public static void renderNoOmbro(Graphics g, int jogadorX, int jogadorY, boolean direita) {
		int largura = (int) (32 * Game.WORLD_SCALE);
		int altura = (int) (16 * Game.WORLD_SCALE);
		int px = jogadorX + (int) ((direita ? 12 : 4) * Game.WORLD_SCALE) - largura / 2;
		int py = jogadorY;
		g.drawImage(OMBRO, direita ? px : px + largura, py, direita ? largura : -largura, altura, null);
	}


    // SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
    @Override public void salvarEstado(save.DadosSave d, String c) {
        super.salvarEstado(d, c);

        d.inteiro(c + ".materiaisRecebidos", materiaisRecebidos);
        salvarFerro(d, c);

    }
    // RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
    @Override public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
        super.carregarEstado(d, c, cena, contexto);

        materiaisRecebidos = d.intervalo(c + ".materiaisRecebidos", 0, custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO));
        carregarFerro(d, c);
        sprite = estaPronta() ? PRONTA : PROJETO;
    }

	private void salvarFerro(save.DadosSave dados, String chave) {
		dados.inteiro(chave + ".lingotesRecebidos", lingotesRecebidos);
		if (prontaAntesDaReceitaComFerro) dados.logico(chave + ".prontaAntesDaReceitaComFerro", true);
	}

	private void carregarFerro(save.DadosSave dados, String chave) {
		boolean temFerro = dados.contem(chave + ".lingotesRecebidos");
		lingotesRecebidos = temFerro ? dados.intervalo(chave + ".lingotesRecebidos", 0, LINGOTES_NECESSARIOS) : 0;
		prontaAntesDaReceitaComFerro = temFerro
				? dados.contem(chave + ".prontaAntesDaReceitaComFerro") && dados.logico(chave + ".prontaAntesDaReceitaComFerro")
				: materiaisRecebidos == custoMaterial(TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO);
	}


}
