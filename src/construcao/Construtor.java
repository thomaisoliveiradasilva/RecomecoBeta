package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.concurrent.ConcurrentLinkedQueue;

import entidades.Player;

import main.Game;
import objetos.Objeto;
import plataformas.Plataforma;
import world.Scene;
import audios.Audio;
import java.awt.Point;

public class Construtor {

	private static final java.awt.image.BufferedImage FUNDO_INSTRUCOES = graficos.Spritsheet.inventario().getSprite(9, 285, 379, 53);

	private enum Tipo {
		INICIAR, MOVER, CONFIRMAR, CANCELAR
	}

	private record Comando(Tipo tipo, Scene cena, int dx, int dy) {
	}

	private final ConcurrentLinkedQueue<Comando> comandos = new ConcurrentLinkedQueue<>();
	private final Player jogador;
	private volatile boolean posicionando;
	private Scene cena;
	private Objeto previa;
	private int receitaSelecionada;
	private String aviso = "";
	private static final int PASSO = 1;
	private final java.util.concurrent.atomic.AtomicReference<java.awt.Point> mouse = new java.util.concurrent.atomic.AtomicReference<>();
	private final java.util.Set<Integer> teclasDirecionais = java.util.concurrent.ConcurrentHashMap.newKeySet();

	public void definirTecla(int tecla, boolean pressionada) {
		if (pressionada) {
			if (posicionando)
				teclasDirecionais.add(tecla);
		} else {
			teclasDirecionais.remove(tecla);
		}
	}

	public void moverMouse(int x, int y) {
		if (!posicionando || cena == null) {
			return;
		}

		int mundoX = (int) Math.floor(cena.getCameraRenderX() + x / cena.getZoom());

		int mundoY = (int) Math.floor(cena.getCameraRenderY() + y / cena.getZoom());

		mouse.set(new Point(mundoX, mundoY));
	}

	private boolean pressionada(int letra, int seta) {
		return teclasDirecionais.contains(letra) || teclasDirecionais.contains(seta);
	}

	private void moverSeletorTeclado() {
		int dx = (pressionada(java.awt.event.KeyEvent.VK_D, java.awt.event.KeyEvent.VK_RIGHT) ? 1 : 0)
				- (pressionada(java.awt.event.KeyEvent.VK_A, java.awt.event.KeyEvent.VK_LEFT) ? 1 : 0);

		int dy = (pressionada(java.awt.event.KeyEvent.VK_S, java.awt.event.KeyEvent.VK_DOWN) ? 1 : 0)
				- (pressionada(java.awt.event.KeyEvent.VK_W, java.awt.event.KeyEvent.VK_UP) ? 1 : 0);

		if (dx == 0 && dy == 0) {
			return;
		}

		mouse.updateAndGet(atual -> {
			if (atual == null) {
				return null;
			}

			int x = Math.max(0, Math.min(atual.x + dx * 2, cena.getLarguraCenario() - 1));

			int y = Math.max(cena.getLimiteSuperiorConstrucao(), Math.min(atual.y + dy * 2, cena.getLimiteInferiorConstrucao() - 1));

			return new Point(x, y);
		});
	}

	private void atualizarPosicaoPeloSeletor() {
		Point ponto = mouse.get();

		if (ponto == null || cena == null || previa == null) {
			return;
		}

		Rectangle destino = cena.destinoConstrucaoEdicao(previa, ponto.x, ponto.y);

		Rectangle atual = previa.getHitbox();

		if (destino.x != atual.x || destino.y != atual.y) {
			previa.setX(previa.getX() + destino.x - atual.x);
			previa.setY(previa.getY() + destino.y - atual.y);

			aviso = "";
		}
	}

	public Construtor(Player jogador) {
		this.jogador = jogador;
	}

	public boolean estaPosicionando() {
		return posicionando;
	}

	// MANTÉM AS CHAMADAS ANTIGAS CRIANDO LONGARINA.
	public synchronized boolean iniciar(Scene destino) {
		return iniciar(destino, 1);
	}

	// 0 = BAÚ; 1 = LONGARINA.
	public synchronized boolean iniciar(Scene destino, int receita) {
		if (posicionando || destino == null || !destino.permiteReceitaConstrucao(receita) || receita < 0
				|| receita > Galpao.RECEITA_CONSTRUTOR
				|| receita == Triturador.RECEITA_GRANDE
				|| !inventario.MenuInventarioEstudar.receitaAprendida(receita)) {
			return false;
		}
		receitaSelecionada = receita;
		teclasDirecionais.clear();
		mouse.set(null);
		posicionando = true;
		comandos.add(new Comando(Tipo.INICIAR, destino, 0, 0));
		return true;
	}

	public void mover(int dx, int dy) {
		comandos.add(new Comando(Tipo.MOVER, null, dx, dy));
	}

	public void confirmar() {
		comandos.add(new Comando(Tipo.CONFIRMAR, null, 0, 0));
	}

	public void cancelar() {
		comandos.add(new Comando(Tipo.CANCELAR, null, 0, 0));
	}

	// CRIA UM NOVO PROJETO DO TIPO SELECIONADO.
	private Objeto criarPrevia() {
		Objeto projeto = switch (receitaSelecionada) {
		case plataformaTiles.BlocoMadeira.RECEITA_CONSTRUTOR -> new plataformaTiles.BlocoMadeira(0, 0, cena);
		case plataformaTiles.CoberturaMaquinas.RECEITA_CONSTRUTOR -> new plataformaTiles.CoberturaMaquinas(0, 0, cena);
		case plataformaTiles.BombaDagua.RECEITA_CONSTRUTOR -> new plataformaTiles.BombaDagua(0, 0, cena);
		case plataformaTiles.Canteiro.RECEITA_CONSTRUTOR -> new plataformaTiles.Canteiro(0, 0, cena);
		case plataformaTiles.ProjetoJangada.RECEITA_CONSTRUTOR -> new plataformaTiles.ProjetoJangada(0, 0, cena);
		case plataformaTiles.ForjaRustica.RECEITA_CONSTRUTOR -> new plataformaTiles.ForjaRustica(0, 0, cena);
        case PortaInterior.RECEITA_CONSTRUTOR -> new PortaInterior(0, 0);
        case Alcapao.RECEITA_CONSTRUTOR -> new Alcapao(0, 0);
        case ArmarioLivros.RECEITA_CONSTRUTOR -> new ArmarioLivros(0, 0);
        case 0 -> new Bau(0, 0);
		case Longarina.RECEITA_CONSTRUTOR -> new Longarina(0, 0);
		case SerraCircular.RECEITA_CONSTRUTOR -> new SerraCircular(0, 0);
		case 3 -> new ProjetoCarroca(0, 0);
		case Galpao.RECEITA_CONSTRUTOR -> new Galpao(0, 0);
		case CasaDeMadeiraRustica.RECEITA_CONSTRUTOR -> new CasaDeMadeiraRustica(0, 0);
		case 5 -> new Escada(0, 0);
		case MesaEstudos.RECEITA_CONSTRUTOR -> new MesaEstudos(0, 0);
		case MesaMarceneiro.RECEITA_CONSTRUTOR -> new MesaMarceneiro(0, 0);
		case MesaFerreiro.RECEITA_CONSTRUTOR -> new MesaFerreiro(0, 0);

		case Fornalha.RECEITA_CONSTRUTOR -> new Fornalha(0, 0);
		case Triturador.RECEITA_PEQUENO -> new Triturador(0, 0, false);
		default -> throw new IllegalStateException("Receita inválida");
		};
		inventario.Experiencia.aplicarDominioAtual(projeto);
		return projeto;
	}

	public void tick() {
		Comando comando;
		while ((comando = comandos.poll()) != null) {
			if (comando.tipo() == Tipo.INICIAR) {
				cena = comando.cena();

				// CRIA A PRÉVIA ANTES DE CALCULAR A POSIÇÃO.
				previa = criarPrevia();

				int px = jogador.direcaoAtual == jogador.direita ? jogador.getHitbox().x + jogador.getHitbox().width + 8
						: jogador.getHitbox().x - previa.getWidth() - 8;
				int py = jogador.getHitbox().y + jogador.getHitbox().height - previa.getHeight();
				px = limitarX(px);
				int distanciaApoio = Integer.MAX_VALUE;
				int alturaInicialPes = py + previa.getHeight();

				for (Rectangle apoio : cena.getSuperficiesConstrucao(null)) {

					Rectangle candidato = new Rectangle(px, apoio.y - previa.getHeight(), previa.getWidth(),
							previa.getHeight());

					if (!cena.temApoioSolido(candidato, null)) {
						continue;
					}

					int distancia = Math.abs(apoio.y - alturaInicialPes);

					if (distancia < distanciaApoio) {
						distanciaApoio = distancia;
						py = apoio.y - previa.getHeight();
					}
				}

				previa.setX(px);
				previa.setY(limitarY(py));
				Rectangle corpo = previa.getHitbox();

				mouse.set(new Point(corpo.x + corpo.width / 2, corpo.y + corpo.height / 2));

				aviso = "";
			} else if (previa != null && posicionando) {

				if (comando.tipo() == Tipo.MOVER) {

					// GUARDA A POSIÇÃO ANTES DO MOVIMENTO.
					int xAnterior = previa.getX();
					int yAnterior = previa.getY();

					// MOVIMENTA A PRÉVIA DENTRO DOS LIMITES DO CENÁRIO.
					previa.setX(limitarX(previa.getX() + comando.dx() * PASSO));

					previa.setY(limitarY(previa.getY() + comando.dy() * PASSO));

					// TOCA O DIRECIONAL SOMENTE SE A POSIÇÃO MUDAR.
					if (previa.getX() != xAnterior || previa.getY() != yAnterior) {
						Audio.tocarDirecional();
					}

					aviso = "";
				}

				else if (comando.tipo() == Tipo.CANCELAR) {
					encerrar();
				} else if (comando.tipo() == Tipo.CONFIRMAR) {

					atualizarPosicaoPeloSeletor();
					if (localLivre()) {
						if (previa instanceof MoverConstrucao projeto) cena.colocarConstrucaoNaFrente(projeto);

						// COLOCA O PROJETO SOMENTE EM UM LOCAL VÁLIDO.
						if (previa instanceof plataformaTiles.PlataformaTiles bloco) {
                            cena.adicionarPlataformaTile(bloco);
                        } else if (previa instanceof PortaInterior porta) {
                            cena.adicionarPortaInterior(porta);
                        } else if (previa instanceof Bau bau) {
							cena.adicionarBau(bau);
						} else if (previa instanceof Longarina longarina) {
							cena.adicionarLongarina(longarina);
						} else if (previa instanceof SerraCircular serra) {
							cena.adicionarSerraCircular(serra);
						} else if (previa instanceof ProjetoCarroca carroca) {
							cena.adicionarProjetoCarroca(carroca); // REGISTRA O PROJETO PARA RECEBER MATERIAIS E
																	// MARTELADAS.
						} else if (previa instanceof CasaDeMadeiraRustica casa) {
							cena.adicionarCasa(casa);
						} else if (previa instanceof Escada escada) {
							cena.adicionarEscada(escada);
						} else if (previa instanceof MesaEstudos mesa) {
							cena.adicionarMesaEstudos(mesa);
						} else if (previa instanceof MesaMarceneiro bancada) {
							cena.adicionarBancadaMarceneiro(bancada);
						} else if (previa instanceof MesaFerreiro mesa) {
						    cena.adicionarMesaFerreiro(mesa);
						} else if (previa instanceof Fornalha fornalha) {
						    cena.adicionarFornalha(fornalha);
						} else if (previa instanceof Triturador triturador) {
						    cena.adicionarTriturador(triturador);
						}

						inventario.Experiencia.conceder(1);
						Audio.tocarColeta();

						// Após colocar a cobertura, devolve o próximo clique ao cenário.
						if (previa instanceof Galpao || previa instanceof plataformaTiles.CoberturaMaquinas || previa instanceof plataformaTiles.ProjetoJangada) {
							encerrar();
							continue;
						}

						// GUARDA A POSIÇÃO DO PROJETO QUE ACABOU DE SER COLOCADO.
						int x = previa.getX();
						int y = previa.getY();

						// CRIA OUTRA INSTÂNCIA PARA CONTINUAR COLOCANDO PROJETOS.
						previa = criarPrevia();
						previa.setX(limitarX(x));
						previa.setY(limitarY(y));

						aviso = "";

					} else {

						// NÃO TOCA O SOM SE A COLOCAÇÃO FOR RECUSADA.
						aviso = previa instanceof plataformaTiles.ProjetoJangada
								? "Escolha um trecho livre na água do rio" : "Local ocupado ou sem apoio no chão";
					}
				}
			}
		}
		if (posicionando && previa != null) {
			if (Game.sceneManager.getCurrentScene() != cena) {
				encerrar();
			} else {
				moverSeletorTeclado();
				atualizarPosicaoPeloSeletor();

				cena.definirAlvoCameraEditor(mouse.get());
			}
		}
	}

	private int limitarX(int x) {
		return cena.limitarXConstrucao(x, previa.getWidth());
	}

	private int limitarY(int y) {
		int limiteInferior = cena.getLimiteInferiorConstrucao() - previa.getHeight();

		for (Plataforma plataforma : cena.getPlataformasConstrucao()) {
			boolean sobrepoeChao = previa.getX() < plataforma.getX() + plataforma.getWidth()
					&& previa.getX() + previa.getWidth() > plataforma.getX();

			if (sobrepoeChao && !(plataforma instanceof plataformas.PlataformaAndar)) {
				limiteInferior = Math.min(limiteInferior, plataforma.getY() - previa.getHeight());
			}
		}

		return Math.max(cena.getLimiteSuperiorConstrucao(), Math.min(y, limiteInferior));
	}

	private void encerrar() {
		teclasDirecionais.clear();
		mouse.set(null);

		if (cena != null) {
			cena.definirAlvoCameraEditor(null);
			cena.definirCentroCameraConstrucao(null);
		}

		previa = null;
		cena = null;
		posicionando = false;
		aviso = "";
	}

	public boolean localLivre() {
		if (previa == null || cena == null) {
			return false;
		}

		Rectangle area = previa.getHitbox();

		if (cena.maquinaSobreMaquina(previa, area)) {
			return false;
		}

		return cena.localLivreSobreSuperficie(previa, jogador, area, false);
	}

	public static boolean localLivre(Scene cena, Player jogador, Rectangle area) {
		return localLivre(cena, jogador, area, false);
	}

	public static boolean localLivre(Scene cena, Player jogador, Rectangle area, boolean escada) {

		if (cena == null) {
			return false;
		}

		return cena.localLivreSobreSuperficie(null, jogador, area, false);
	}

	public void render(Graphics g) {
		renderPrevia(g);
		renderInstrucoes(g);
	}

	public void renderPrevia(Graphics g) {
		if (!posicionando || previa == null || cena == null)
			return;
		Graphics2D desenho = (Graphics2D) g.create();
		try {
			desenho.scale(cena.getZoom(), cena.getZoom());
			desenho.translate(-cena.getCameraRenderX(), -cena.getCameraRenderY());
			desenho.setComposite(AlphaComposite.SrcOver.derive(0.70f));
			previa.render(desenho);
			desenho.setComposite(AlphaComposite.SrcOver);
			desenho.setColor(localLivre() ? Color.GREEN : Color.RED);
			Rectangle area = previa.getHitbox();
			graficos.SeletorAnimado.desenhar(desenho, area, desenho.getColor());
		} finally {
			desenho.dispose();
		}
	}

	public void renderInstrucoes(Graphics g) {
		if (!posicionando || previa == null || cena == null) {
			return;
		}

		Graphics hud = g.create();

		try {
			hud.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 10));

			String texto = aviso.isEmpty() ? "Mouse / WASD: mover | J / clique: colocar | Esc: ou K cancelar" : aviso;

			java.awt.FontMetrics medidas = hud.getFontMetrics();

			int largura = Game.CANVASWIDTH;
			int altura = 22;

			int painelX = 0;
			int painelY = Game.CANVASHEIGHT - altura;

			hud.drawImage(FUNDO_INSTRUCOES, painelX, painelY, largura, altura, null);

			texto=input.Dicas.texto(texto);
            int textoX = painelX + (largura - medidas.stringWidth(texto)) / 2;

			int textoY = painelY + (altura - medidas.getAscent() - medidas.getDescent()) / 2 + medidas.getAscent();

			hud.setColor(new Color(60, 40, 25));
			hud.drawString(texto, textoX, textoY);

		} finally {
			hud.dispose();
		}
	}

}
