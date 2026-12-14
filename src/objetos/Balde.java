package objetos;

import java.awt.image.BufferedImage;
import java.awt.Rectangle;
import engine.GameLoop;
import graficos.Spritsheet;
import main.Game;
import items.TipoItem;
import save.ContextoMundo;
import save.DadosSave;
import world.Scene;

public class Balde extends Objeto {
	private static final int TEMPO_ENCHER = 2 * GameLoop.FREQUENCIA;
	private static final Spritsheet ARTE = new Spritsheet("/res/Spritesheetudo1.0.png");
	private static final BufferedImage VAZIO = ARTE.getSprite(112, 176, 16, 16);
	private static final BufferedImage VAZIO_MADEIRA = ARTE.getSprite(96, 176, 16, 16);
	private static final BufferedImage CHEIO = new Spritsheet("/res/balde-dagua.png").spritsheet;
	private int agua;
	private TipoItem tipoVazio;

	public static BufferedImage getIcone() {
		return VAZIO;
	}

	public static BufferedImage getIconeMadeira() {
		return VAZIO_MADEIRA;
	}

	public static boolean ehBaldeVazio(TipoItem tipo) {
		return tipo == TipoItem.BALDE_MADEIRA || tipo == TipoItem.BALDE_METAL;
	}

	public Balde(int x, int y, TipoItem tipo) {
		this(x, y, 16, 16, tipo == TipoItem.BALDE_MADEIRA ? VAZIO_MADEIRA : VAZIO);
		if (!ehBaldeVazio(tipo)) throw new IllegalArgumentException("Tipo de balde inválido.");
		tipoVazio = tipo;
	}

	public String getNome() {
		return tipoVazio == null ? "BALDE" : tipoVazio.getNome();
	}

	public TipoItem getTipoDoRecipiente() {
		return tipoVazio == null ? TipoItem.BALDE_METAL : tipoVazio;
	}

	// CONTRUTOR
	public Balde(int x, int y, int width, int height, BufferedImage sprite) {
		super(x, y, width, height, sprite);
		
		// CONFIGURAÇÃO DA HITBOX	
		configurarHitbox(2, 0, 28, 32);
	}

	public boolean estaCheio() {
		return agua == TEMPO_ENCHER;
	}

	public boolean receberAgua(int bocalX, int pisoY) {
		if (estaCheio() || !estaSobBocal(bocalX, pisoY)) return false;
		if (++agua == TEMPO_ENCHER) sprite = CHEIO;
		return true;
	}

	public boolean estaSobBocal(int bocalX, int pisoY) {
		Rectangle corpo = getHitbox();
		return !estaDestruido() && !estaQuebrando() && bocalX >= corpo.x && bocalX < corpo.x + corpo.width
				&& Math.abs(corpo.y + corpo.height - pisoY) <= Game.WORLD_SCALE;
	}

	@Override public void salvarEstado(DadosSave dados, String chave) {
		super.salvarEstado(dados, chave);
		dados.inteiro(chave + ".agua", agua);
		if (tipoVazio != null) dados.texto(chave + ".tipoVazio", tipoVazio.name());
	}

	@Override public void carregarEstado(DadosSave dados, String chave, Scene cena, ContextoMundo contexto) {
		super.carregarEstado(dados, chave, cena, contexto);
		agua = dados.contem(chave + ".agua") ? dados.intervalo(chave + ".agua", 0, TEMPO_ENCHER) : 0;
		if (dados.contem(chave + ".tipoVazio")) {
			tipoVazio = TipoItem.valueOf(dados.texto(chave + ".tipoVazio"));
			if (!ehBaldeVazio(tipoVazio)) throw new IllegalArgumentException("Tipo de balde inválido.");
		}
		if (estaCheio()) sprite = CHEIO;
		else if (tipoVazio == TipoItem.BALDE_MADEIRA) sprite = VAZIO_MADEIRA;
	}
}
