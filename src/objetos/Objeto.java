package objetos;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import entidades.Entity;
import items.TipoItem;
import java.util.EnumSet;
import main.Game;

public class Objeto extends Entity {

	// VARIAVEIS
	protected boolean sendoCarregado;
    private boolean aguardandoPouso;
    private final EnumSet<TipoItem> materiaisEstudados = EnumSet.noneOf(TipoItem.class);

    public final void definirMateriaisEstudados(java.util.Set<TipoItem> estudados) {
        materiaisEstudados.clear();
        for (TipoItem tipo : estudados)
            if (getQuantidadeFaltante(tipo) > 1) materiaisEstudados.add(tipo);
    }

    public static int custoComDominio(int base) {
        return base <= 1 ? base : base - Math.max(1, base / 5);
    }

    public final int custoMaterial(TipoItem tipo, int base) {
        return materiaisEstudados.contains(tipo) ? custoComDominio(base) : base;
    }

    protected final void salvarDominio(save.DadosSave dados, String chave) {
        if (!materiaisEstudados.isEmpty())
            dados.texto(chave + ".materiaisEstudados", String.join(",",
                    materiaisEstudados.stream().map(TipoItem::name).toList()));
    }

    protected final void carregarDominio(save.DadosSave dados, String chave) {
        materiaisEstudados.clear();
        if (dados.contem(chave + ".materiaisEstudados")) {
            for (String nome : dados.texto(chave + ".materiaisEstudados").split(",")) {
                TipoItem tipo = save.DadosSave.tipoItemSalvo(nome);
                if (tipo != null) materiaisEstudados.add(tipo);
            }
        }
    }

    public void iniciarQuedaSolto() {
        vy = 0;
        sendoCarregado = false;
        aguardandoPouso = true;
    }

    public void confirmarPouso() {
        if (aguardandoPouso) {
            aguardandoPouso = false;
            audios.Audio.tocarColocarObjeto();
        }
    }

	public enum Material {
		NENHUM, MADEIRA, PEDRA, MINERIO_DURO
	}

    public Rectangle getAreaAtaque() { return getHitbox(); }

	private Material material = Material.NENHUM;
	private int resistencia;
	private int nivelMinimo = 1;
	private BufferedImage[] quebra;
	private boolean quebrando;
	private boolean destruido;
	private int tempoQuebra;
	private int tempoTremor;
	private static final int TICKS_POR_FRAME_QUEBRA = 7;
	private boolean dropLiberado;

	// IDENTIFICA O TIPO DO OBJETO NO ARQUIVO.
	// MANTENHA ESTES NOMES ESTÁVEIS ENTRE AS VERSÕES.
	public enum TipoObjetoSave {
		ARVORE, TOCO, PEDRA, BAMBU, CAIXA, BALDE, POCO, BARCO, PONTE, CARROCA
	}

	public void configurarDestruicao(Material material, int resistencia, int nivelMinimo, int spriteX, int spriteY) {
		this.material = material;
		this.resistencia = resistencia;
		this.nivelMinimo = nivelMinimo;
		if (spriteX >= 0) {
			quebra = new BufferedImage[6];
			for (int i = 0; i < quebra.length; i++)
				quebra[i] = main.Game.sprite.getSprite(spriteX + i * 48, spriteY, 48, 32);
		}
	}

	
	
	public boolean estaQuebrando() {
		return quebrando;
	}

	public boolean estaDestruido() {
		return destruido;
	}

	public int getResistencia() {
		return resistencia;
	}

	protected void iniciarTremor() {
		tempoTremor = 10;
	}

	public void pararTremor() {
		tempoTremor = 0;
	}

	// LIBERA O DROP UMA ÚNICA VEZ, ANTES DO FIM DA QUEBRA.
	public boolean consumirDropAntecipado() {

		if (!quebrando || dropLiberado) {
			return false;
		}

		int momentoDrop = quebra == null ? 0 : Math.max(0, quebra.length - 2) * TICKS_POR_FRAME_QUEBRA;

		if (!destruido && tempoQuebra < momentoDrop) {
			return false;
		}

		dropLiberado = true;
		return true;
	}

	protected int getDeslocamentoTremor() {
		if (tempoTremor == 0)
			return 0;
		return (tempoTremor / 2 % 2 == 0 ? 1 : -1) * (tempoTremor > 4 ? 2 : 1);
	}

	private int calcularDano(inventario.ItemStack ferramenta) {
		if (quebrando || destruido || ferramenta == null || ferramenta.estaSemDurabilidade()
				|| ferramenta.getNivelFerramenta() < nivelMinimo)
			return 0;
		items.TipoItem tipo = ferramenta.getTipo();
		int dano = 0;
		if (material == Material.MADEIRA && (tipo == items.TipoItem.MACHADO || tipo == items.TipoItem.ESPADA))
			dano = 3;
		if (material == Material.PEDRA && tipo == items.TipoItem.PICARRETA)
			dano = 3;
		if ((material == Material.PEDRA || material == Material.MINERIO_DURO)
				&& (tipo == items.TipoItem.MARRETA || tipo == items.TipoItem.MACA_DE_GUERRA))
			dano = 5;
		return dano == 0 ? 0 : dano * ferramenta.getNivelFerramenta() + ferramenta.bonusDeGume();
	}

	public boolean podeReceberGolpe(inventario.ItemStack ferramenta) {
		return machadoContraPedra(ferramenta) || calcularDano(ferramenta) > 0;
	}

	private boolean machadoContraPedra(inventario.ItemStack ferramenta) {
		return !quebrando && !destruido && ferramenta != null && !ferramenta.estaSemDurabilidade()
				&& ferramenta.getTipo() == items.TipoItem.MACHADO
				&& (material == Material.PEDRA || material == Material.MINERIO_DURO);
	}

	public boolean receberGolpe(inventario.ItemStack ferramenta) {
		return receberGolpe(ferramenta, 1);
	}

	public boolean receberGolpe(inventario.ItemStack ferramenta, int multiplicador) {
		if (machadoContraPedra(ferramenta)) {
			audios.Audio.tocarImpactoFerramenta(items.TipoItem.PICARRETA);
			ferramenta.baterMachadoNaPedra();
			iniciarTremor();
			return true;
		}
		int dano = calcularDano(ferramenta);
		if (dano == 0)
			return false;
		audios.Audio.tocarImpactoFerramenta(ferramenta.getTipo());
		tempoTremor = 10;
		resistencia = Math.max(0, resistencia - dano * multiplicador);

		if (resistencia == 0) {
			quebrando = true;
			tempoQuebra = 0;
			vy = 0;

			// TOCA UMA VEZ QUANDO COMEÇA A QUEBRA DA PEDRA.
			if (quebra != null) {
				if (this instanceof Pedra) {
					audios.Audio.tocarPedraDestruindo();
				} else if (this instanceof Caixa) {
					audios.Audio.tocarMadeiraQuebrando();
				}
			}

			if (quebra == null) {
				destruido = true;
			}
		}
		return true;
	}

	// DESLOCAMENTO DA HITBOX EM RELAÇÃO AO JOGADOR
	protected int hitboxOffsetX = 0;
	protected int hitboxOffsetY = 0;

	// TAMANHO DA HITBOX
	protected int hitboxWidth;
	protected int hitboxHeight;

	// CONTRUTOR
	public Objeto(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);

		// POR TRAS DO HITBOX TEM O TAMANHNO DO OBJETO
		this.hitboxWidth = width;
		this.hitboxHeight = height;

	}

	// ATUALIZA OS OBJETOOS
	public void tick() {
		if (tempoTremor > 0)
			tempoTremor--;
		if (quebrando && !destruido && ++tempoQuebra >= quebra.length * TICKS_POR_FRAME_QUEBRA)
			destruido = true;
	}

	// RENDERIZA OS OBJETOS
	public BufferedImage getImagemDoObjeto() {
		return sprite;
	}

	public void render(Graphics g) {
		if (destruido)
			return;
		int tremor = getDeslocamentoTremor();
		double escalaVisual = escalaVisual();
		if (quebrando && quebra != null) {
			int largura = (int) (48 * Game.WORLD_SCALE * escalaVisual);
			int altura = (int) (32 * Game.WORLD_SCALE * escalaVisual);
			Rectangle corpo = getHitbox();
			int desenhoX = corpo.x + corpo.width / 2 - largura / 2 + tremor;
			int desenhoY = corpo.y + corpo.height - altura;
			if (g.hitClip(desenhoX, desenhoY, largura, altura))
				g.drawImage(quebra[tempoQuebra / TICKS_POR_FRAME_QUEBRA], desenhoX, desenhoY, largura, altura, null);
			return;
		}

		if (sprite == null) {
			return;
		}

		int larguraOriginal = (int) (sprite.getWidth() * Game.WORLD_SCALE);
		int alturaOriginal = (int) (sprite.getHeight() * Game.WORLD_SCALE);
		int largura = (int) (larguraOriginal * escalaVisual);
		int altura = (int) (alturaOriginal * escalaVisual);

		int desenhoX = (int) x + (larguraOriginal - largura) / 2 + tremor;
		int desenhoY = (int) y + alturaOriginal - altura;
		if (g.hitClip(desenhoX, desenhoY, largura, altura))
			g.drawImage(sprite, desenhoX, desenhoY, largura, altura, null);

	}

	public Rectangle getAreaVisual() {
		BufferedImage imagem = getImagemDoObjeto();
		if (imagem == null) return getHitbox();

		int larguraOriginal = (int) (imagem.getWidth() * Game.WORLD_SCALE);
		int alturaOriginal = (int) (imagem.getHeight() * Game.WORLD_SCALE);
		int largura = (int) (larguraOriginal * escalaVisual());
		int altura = (int) (alturaOriginal * escalaVisual());
		return new Rectangle(getX() + (larguraOriginal - largura) / 2 + getDeslocamentoTremor(),
				getY() + alturaOriginal - altura, largura, altura);
	}

	protected double escalaVisual() {
		return 1.0;
	}

	// CONFIGURA A HITBOX
	public void configurarHitbox(int offsetX, int offsetY, int width, int height) {

		this.hitboxOffsetX = offsetX;
		this.hitboxOffsetY = offsetY;
		this.hitboxWidth = width;
		this.hitboxHeight = height;

	}

	// RETANGLO DA COLISÃO
	@Override
	public Rectangle getHitbox() {

		return new Rectangle(getX() + hitboxOffsetX, getY() + hitboxOffsetY, hitboxWidth, hitboxHeight);
	}

	// -1 SIGNIFICA QUE ESTE OBJETO NÃO USA O MATERIAL NA CONSTRUÇÃO.
	public int getQuantidadeFaltante(items.TipoItem tipo) {
		return -1;
	}

	// RENDERIZA O DEBUG DA HITBOX
	public void renderDebug(Graphics g) {

		Rectangle hitbox = getHitbox();
		g.setColor(Color.RED);
		g.drawRect(hitbox.x, hitbox.y, hitbox.width, hitbox.height);
	}


    // A IDENTIDADE NÃO MUDA QUANDO O OBJETO É MOVIDO.
    private String idSave = java.util.UUID.randomUUID().toString();
    public String getIdSave() { return idSave; }

    // SALVA A POSIÇÃO COM PRECISÃO E O ESTADO DOS RECURSOS JÁ LIBERADOS.
    public void salvarEstado(save.DadosSave d, String c) {

        salvarDominio(d, c);
        d.texto(c + ".idSave", idSave);
        d.decimal(c + ".x", x);
        d.decimal(c + ".y", y);
        d.decimal(c + ".vy", vy);
        d.inteiro(c + ".width", width);
        d.inteiro(c + ".height", height);
        d.inteiro(c + ".hitboxWidth", hitboxWidth);
        d.inteiro(c + ".hitboxHeight", hitboxHeight);
        d.inteiro(c + ".hitboxOffsetX", hitboxOffsetX);
        d.inteiro(c + ".hitboxOffsetY", hitboxOffsetY);
        d.inteiro(c + ".resistencia", resistencia);
        d.logico(c + ".quebrando", quebrando);
        d.logico(c + ".destruido", destruido);
        d.inteiro(c + ".tempoQuebra", tempoQuebra);
        d.logico(c + ".dropLiberado", dropLiberado);
    }

    // CHAMADO SOMENTE EM OBJETOS NOVOS, ANTES DE APLICAR O MUNDO.
    public void carregarEstado(save.DadosSave d, String c, world.Scene cena, save.ContextoMundo contexto) {

        carregarDominio(d, c);
        idSave = d.texto(c + ".idSave");
        x = d.decimal(c + ".x");
        y = d.decimal(c + ".y");
        vy = d.decimal(c + ".vy");
        width = d.intervalo(c + ".width", 1, 100000);
        height = d.intervalo(c + ".height", 1, 100000);
        hitboxWidth = d.intervalo(c + ".hitboxWidth", 1, 100000);
        hitboxHeight = d.intervalo(c + ".hitboxHeight", 1, 100000);
        hitboxOffsetX = d.intervalo(c + ".hitboxOffsetX", -100000, 100000);
        hitboxOffsetY = d.intervalo(c + ".hitboxOffsetY", -100000, 100000);
        resistencia = d.intervalo(c + ".resistencia", 0, 100000);
        quebrando = d.logico(c + ".quebrando");
        destruido = d.logico(c + ".destruido");
        tempoQuebra = d.intervalo(c + ".tempoQuebra", 0, 100000);
        dropLiberado = d.logico(c + ".dropLiberado");

        java.util.UUID.fromString(idSave);
        if (Math.abs(x) > 1000000 || Math.abs(y) > 1000000 || Math.abs(vy) > 10000)
            throw new IllegalArgumentException("Posição ou velocidade inválida.");
        if (quebrando && !destruido && quebra == null)
            throw new IllegalArgumentException("Animação de quebra ausente.");
        sendoCarregado = false;
    }


}
