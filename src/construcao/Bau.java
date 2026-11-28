package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import audios.Audio;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.Objeto;
import java.awt.Font;

public class Bau extends MoverConstrucao {

	// TAMANHO DO BAÚ NO CENÁRIO.
	public static final int LARGURA = (int) (23 * Game.WORLD_SCALE);
	public static final int ALTURA = (int) (21 * Game.WORLD_SCALE);

	public static final int GOLPES_DESMONTAGEM = 5;
	public static final int QUADROS_ABERTURA = 6;
	private static final int TAMANHO_QUADRO = 32;
	private static final BufferedImage[] ABERTURA = carregarAbertura();
	private volatile int quadroAbertura = -1;

	private boolean marcadoParaDesmontar;
	private int golpesDesmontagem;
	private String avisoDesmontagem = "";

	// QUANTIDADES NECESSÁRIAS PARA CONSTRUIR O BAÚ.
	public static final int MATERIAL_NECESSARIO = 20;
	public static final int GOLPES_NECESSARIOS = 5;
	private static final BufferedImage ICONE_DESMONTAGEM = carregarIconeDesmontagem();

	// MESMO FUNDO DO INDICADOR DA LONGARINA.

	private final inventario.BauGrid inventarioBau;
	private final TipoItem material;
	private final int custo;
	private final BufferedImage imagemProjeto;
	private final BufferedImage imagemPronta;

	public inventario.BauGrid getInventarioBau() {
		return inventarioBau;
	}

	@Override
	public void cancelarDesmontagem() {
	    marcadoParaDesmontar = false;
	    golpesDesmontagem = 0;
	    avisoDesmontagem = "";
	}

	@Override
	public int getGolpesDesmontagem() {
	    return golpesDesmontagem;
	}

	@Override
	public boolean receberGolpeDesmontagem(ItemStack ferramenta) {
	    return receberGolpe(ferramenta);
	}
	
	public void marcarParaDesmontar() {
		if (marcadoParaDesmontar) {
			return;
		}

		marcadoParaDesmontar = true;
		golpesDesmontagem = 0;
		avisoDesmontagem = "";
	}

	// MESMA FOLHA USADA PELA LONGARINA.
	private static final graficos.Spritsheet FOLHA = new graficos.Spritsheet("/res/items/TODOS OS ITENS-.png");

	// DESENHO TRANSPARENTE DO PROJETO.
	private static final BufferedImage PROJETO = FOLHA.getSprite(132, 395, 23, 21);

	// DESENHO DO BAÚ PRONTO.
	private static final BufferedImage CONCLUIDO = FOLHA.getSprite(132, 427, 23, 21);

	public enum Estado {
		RECEBENDO_MATERIAL, CONSTRUINDO, PRONTA
	}

	private Estado estado = Estado.RECEBENDO_MATERIAL;
	private int materiaisRecebidos;
	private int golpesRecebidos;

	// CONTRUTOR
	public static BufferedImage getPrevia() {
        return CONCLUIDO;
    }

    public Bau(int x, int y) {
		this(x, y, PROJETO, CONCLUIDO, TipoItem.MADEIRA_FINA, MATERIAL_NECESSARIO,
				new inventario.BauGrid());
	}

	protected Bau(int x, int y, BufferedImage projeto, BufferedImage pronto, TipoItem material, int custo,
			inventario.BauGrid inventario) {
		super(x, y, (int) (projeto.getWidth() * Game.WORLD_SCALE),
				(int) (projeto.getHeight() * Game.WORLD_SCALE), projeto);
		this.imagemProjeto = projeto;
		this.imagemPronta = pronto;
		this.material = material;
		this.custo = custo;
		this.inventarioBau = inventario;
		configurarHitbox(0, 0, getWidth(), getHeight());
	}

	public TipoItem getMaterial() {
		return material;
	}

	private static BufferedImage carregarIconeDesmontagem() {
		BufferedImage recorte = new graficos.Spritsheet("/res/menus/inventario.png").getSprite(532, 256, 20, 20);

		BufferedImage icone = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);

		for (int y = 0; y < 20; y++) {
			for (int x = 0; x < 20; x++) {
				int cor = recorte.getRGB(x, y);

				int vermelho = (cor >>> 16) & 255;
				int verde = (cor >>> 8) & 255;
				int azul = cor & 255;

				boolean pixelVermelho = vermelho > 90 && vermelho > verde * 1.6 && vermelho > azul * 1.6;

				if (pixelVermelho) {
					icone.setRGB(x, y, cor);
				}
			}
		}

		return icone;
	}

	public boolean estaMarcadoParaDesmontar() {
		return marcadoParaDesmontar;
	}

	public boolean terminouDesmontagem() {
		return marcadoParaDesmontar && golpesDesmontagem >= GOLPES_DESMONTAGEM;
	}

	public void registrarFalhaDesmontagem(String mensagem) {
		// Mantém o baú e seu conteúdo quando a devolução falhar.
		golpesDesmontagem = GOLPES_DESMONTAGEM - 1;
		avisoDesmontagem = mensagem;
	}

	// CRIA UM BAÚ JÁ CONSTRUÍDO PARA TESTAR O INVENTÁRIO.
	public static Bau criarProntoParaTeste(int x, int y) {
		Bau bau = new Bau(x, y);

		// PREENCHE OS CONTADORES DA CONSTRUÇÃO.
		bau.materiaisRecebidos = MATERIAL_NECESSARIO;
		bau.golpesRecebidos = GOLPES_NECESSARIOS;

		// LIBERA A ABERTURA E MOSTRA O SPRITE CONCLUÍDO.
		bau.estado = Estado.PRONTA;
		bau.sprite = CONCLUIDO;

		return bau;
	}

	public boolean estaPronta() {
		return estado == Estado.PRONTA;
	}

	public void receberMateriais(ColetorItens coletor) {

		if (marcadoParaDesmontar) {
			return;
		}

		if (estado != Estado.RECEBENDO_MATERIAL) {
			return;
		}

		int faltando = custoMaterial(material, custo) - materiaisRecebidos;

		int recebidos = coletor.entregarMateriais(getHitbox(), material, faltando);

		if (recebidos == 0) return;

		materiaisRecebidos += recebidos;
		Audio.tocarConfirmarMaterial();

		if (materiaisRecebidos >= custoMaterial(material, custo)) {
			estado = Estado.CONSTRUINDO;
		}
	}

	@Override
	public boolean podeReceberGolpe(ItemStack ferramenta) {
		if (ferramenta == null || ferramenta.getTipo() != TipoItem.MARRETA) {
			return false;
		}

		if (marcadoParaDesmontar) {
			return golpesDesmontagem < GOLPES_DESMONTAGEM;
		}

		return estado == Estado.CONSTRUINDO;
	}

	@Override
	public boolean receberGolpe(ItemStack ferramenta) {
		if (!podeReceberGolpe(ferramenta)) {
			return false;
		}

		if (marcadoParaDesmontar) {
			golpesDesmontagem++;
			avisoDesmontagem = "";

			iniciarTremor();
			Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

			return true;
		}

		golpesRecebidos++;
		iniciarTremor();
		Audio.tocarImpactoFerramenta(TipoItem.MARRETA);

		if (golpesRecebidos >= GOLPES_NECESSARIOS) {
			estado = Estado.PRONTA;
			sprite = imagemPronta;
			Audio.tocarConstrucaoConcluida();
		}

		return true;
	}

	private static BufferedImage[] carregarAbertura() {
		var folha = new graficos.Spritsheet("/res/items/bau abrindo-Sheet.png");
		BufferedImage[] quadros = new BufferedImage[QUADROS_ABERTURA];
		for (int i = 0; i < quadros.length; i++) {
			quadros[i] = folha.getSprite(i * TAMANHO_QUADRO, 0, TAMANHO_QUADRO, TAMANHO_QUADRO);
		}
		return quadros;
	}

	public void mostrarQuadroAbertura(int quadro) { quadroAbertura = quadro; }

	@Override
	public void render(Graphics g) {
		Graphics desenho = g.create();

		try {
			desenho.translate(getDeslocamentoTremor(), 0);
			int quadro = quadroAbertura;
			if (quadro < 0) {
				desenho.drawImage(sprite, getX(), getY(), getWidth(), getHeight(), null);
			} else {
				int tamanho = (int) (TAMANHO_QUADRO * Game.WORLD_SCALE);
				int x = getX() - (int) (4 * Game.WORLD_SCALE);
				int y = getY() + getHeight() - tamanho;
				desenho.drawImage(ABERTURA[quadro], x, y, tamanho, tamanho, null);
			}
		} finally {
			desenho.dispose();
		}

		// A RECEITA SERÁ DESENHADA DEPOIS, PELA CENA.
	}

	public void renderIndicador(Graphics g) {
		if (estaPronta() && !marcadoParaDesmontar) {
			return;
		}

		TipoItem icone;
		String texto;

		if (marcadoParaDesmontar) {
			icone = TipoItem.MARRETA;

			int restantes = Math.max(0, GOLPES_DESMONTAGEM - golpesDesmontagem);

			texto = restantes + "/" + GOLPES_DESMONTAGEM;

		} else if (estado == Estado.RECEBENDO_MATERIAL) {
			icone = material;
			texto = materiaisRecebidos + "/" + custoMaterial(material, custo);

		} else {
			icone = TipoItem.MARRETA;
			texto = golpesRecebidos + "/" + GOLPES_NECESSARIOS;
		}

		int ix = marcadoParaDesmontar ? getX() + (getWidth() - 48) / 2 : getX();

		int iy = marcadoParaDesmontar ? getY() - 38 : getY() - 50;

		Graphics desenho = g.create();

		try {

			if (marcadoParaDesmontar) {
				desenho.drawImage(ICONE_DESMONTAGEM, ix + (48 - 20) / 2, iy - 22, 20, 20, null);
			}

			desenho.drawImage(icone.getSprite(), ix + 5, iy + 5, 16, 16, null);

			desenho.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));

			int textoX = ix + 15 + (32 - desenho.getFontMetrics().stringWidth(texto)) / 2;

			desenho.setColor(Color.BLACK);
			desenho.drawString(texto, textoX + 1, iy + 21);

			desenho.setColor(Color.WHITE);
			desenho.drawString(texto, textoX, iy + 20);

			if (marcadoParaDesmontar && !avisoDesmontagem.isEmpty()) {

				desenho.drawString(avisoDesmontagem, ix, iy - 4);
			}

		} finally {
			desenho.dispose();
		}
	}

	private void salvarDesmontagem(save.DadosSave dados, String chave) {

		dados.logico(chave + ".marcadoParaDesmontar", marcadoParaDesmontar);

		dados.inteiro(chave + ".golpesDesmontagem", golpesDesmontagem);
	}

	private void carregarDesmontagem(save.DadosSave dados, String chave) {

		if (!dados.contem(chave + ".marcadoParaDesmontar")) {
			marcadoParaDesmontar = false;
			golpesDesmontagem = 0;
			return;
		}

		marcadoParaDesmontar = dados.logico(chave + ".marcadoParaDesmontar");

		golpesDesmontagem = dados.intervalo(chave + ".golpesDesmontagem", 0, GOLPES_DESMONTAGEM - 1);

		if (!marcadoParaDesmontar && golpesDesmontagem != 0) {
			throw new IllegalArgumentException("Desmontagem de baú inválida.");
		}

		avisoDesmontagem = "";
	}

	// SALVA A POSIÇÃO, O PROGRESSO DA CONSTRUÇÃO E OS ITENS.
	public void salvarDados(save.DadosSave dados, String chave) {
		if (this instanceof ArmarioLivros) dados.logico(chave + ".armarioLivros", true);
		salvarDominio(dados, chave);
		dados.inteiro(chave + ".x", getX());
		dados.inteiro(chave + ".y", getY());
		dados.texto(chave + ".estado", estado.name());
		dados.inteiro(chave + ".materiais", materiaisRecebidos);
		dados.inteiro(chave + ".golpes", golpesRecebidos);

		salvarDesmontagem(dados, chave);
		inventarioBau.salvarDados(dados, chave + ".inventario");
	}

	// RECONSTRÓI O BAÚ SEM CONSUMIR MATERIAIS OU EXECUTAR GOLPES.
	public static Bau carregarDados(save.DadosSave dados, String chave) {
		int x = dados.inteiro(chave + ".x");
		int y = dados.inteiro(chave + ".y");
		Estado estadoSalvo = Estado.valueOf(dados.texto(chave + ".estado"));
		int materiais = dados.inteiro(chave + ".materiais");
		int golpes = dados.inteiro(chave + ".golpes");

		boolean armario = dados.contem(chave + ".armarioLivros") && dados.logico(chave + ".armarioLivros");
		Bau bau = armario ? new ArmarioLivros(x, y) : new Bau(x, y);
		bau.carregarDominio(dados, chave);
		if (materiais < 0 || materiais > bau.custoMaterial(bau.material, bau.custo) || golpes < 0 || golpes > GOLPES_NECESSARIOS) {
			throw new IllegalArgumentException("Progresso do móvel inválido.");
		}
		bau.estado = estadoSalvo;
		bau.materiaisRecebidos = materiais;
		bau.golpesRecebidos = golpes;
		bau.validarProgressoSave();
		bau.sprite = bau.estaPronta() ? bau.imagemPronta : bau.imagemProjeto;

		bau.carregarDesmontagem(dados, chave);
		bau.inventarioBau.carregarDados(dados, chave + ".inventario");
		return bau;
	}

	@Override
	public int getQuantidadeFaltante(TipoItem tipo) {
		return tipo == material ? Math.max(0, custoMaterial(material, custo) - materiaisRecebidos) : -1;
	}

	// SALVA OS DADOS ESPECÍFICOS SEM EXECUTAR AÇÕES DO JOGO.
	@Override
	public void salvarEstado(save.DadosSave d, String c) {
		super.salvarEstado(d, c);

		d.texto(c + ".estado", estado.name());
		d.inteiro(c + ".materiaisRecebidos", materiaisRecebidos);
		d.inteiro(c + ".golpesRecebidos", golpesRecebidos);
		inventarioBau.salvarDados(d, c + ".inventario");
		salvarDesmontagem(d, c);
	}

	// RESTAURA EM UMA INSTÂNCIA TEMPORÁRIA, SEM CONSUMIR RECURSOS.
	@Override
	public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {
		super.carregarEstado(d, c, cena, contexto);

		estado = Estado.valueOf(d.texto(c + ".estado"));
		materiaisRecebidos = d.intervalo(c + ".materiaisRecebidos", 0, custoMaterial(material, custo));
		golpesRecebidos = d.intervalo(c + ".golpesRecebidos", 0, GOLPES_NECESSARIOS);
		validarProgressoSave();
		inventarioBau.carregarDados(d, c + ".inventario");
		sprite = estaPronta() ? imagemPronta : imagemProjeto;
		carregarDesmontagem(d, c);
	}

	private void validarProgressoSave() {
		boolean ok = switch (estado) {
		case RECEBENDO_MATERIAL -> materiaisRecebidos < custoMaterial(material, custo) && golpesRecebidos == 0;
		case CONSTRUINDO -> materiaisRecebidos == custoMaterial(material, custo) && golpesRecebidos < GOLPES_NECESSARIOS;
		case PRONTA -> materiaisRecebidos == custoMaterial(material, custo) && golpesRecebidos == GOLPES_NECESSARIOS;
		};
		if (!ok)
			throw new IllegalArgumentException("Progresso de baú inconsistente.");
	}

	public int getMateriaisInvestidos() {
		return materiaisRecebidos;
	}

}
