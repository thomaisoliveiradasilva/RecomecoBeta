package construcao;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;

import entidades.Player;
import main.Game;
import world.Scene;

public final class EditorBau {

	private static final java.awt.image.BufferedImage FUNDO_INSTRUCOES = new graficos.Spritsheet(
			"/res/menus/inventario.png").getSprite(9, 285, 379, 53);

	private static final graficos.Spritsheet BOTOES = new graficos.Spritsheet("/res/menus/inventario.png");

	private static final java.awt.image.BufferedImage SELETOR_CANCELAR = BOTOES.getSprite(976, 336, 16, 16);

	private static final java.awt.image.BufferedImage SELETOR_DESMONTAR = BOTOES.getSprite(1008, 336, 16, 16);

	private static final java.awt.image.BufferedImage SELETOR_MOVER = BOTOES.getSprite(992, 336, 16, 16);

	private final Player jogador;

	private final ConcurrentLinkedQueue<Runnable> comandos = new ConcurrentLinkedQueue<>();

	private final AtomicReference<Point> mouse = new AtomicReference<>();

	private final java.util.Set<Integer> teclasDirecionais = java.util.concurrent.ConcurrentHashMap.newKeySet();

	private volatile boolean ativo;

	private Scene cena;
	private MoverConstrucao selecionado;
	private boolean desmontar;
	private boolean cancelarDesmontagem;
	private String aviso = "";
	private int tempo;

	public EditorBau(Player jogador) {
		this.jogador = jogador;
	}

	public boolean estaAtivo() {
		return ativo;
	}

	public boolean iniciar(Scene destino, boolean desmontar) {
		return iniciar(destino, desmontar, false);
	}

	public boolean iniciarDesfazer(Scene destino) {
		return iniciar(destino, false, true);
	}

	private boolean iniciar(Scene destino, boolean desmontar, boolean cancelarDesmontagem) {
		if (ativo || destino == null || !destino.permiteConstrucao() || Game.construtor.estaPosicionando()
				|| jogador.segurando || jogador.temTransporteTroncos() || jogador.estaCarregandoEscada()
				|| jogador.estaPuxandoCarroca() || jogador.estaUsandoFerramenta() || jogador.pegando
				|| jogador.colocando || jogador.pegandoItem) {
			return false;
		}

		ativo = true;

		comandos.add(() -> {
			cena = destino;
			teclasDirecionais.clear();

			Rectangle corpo = jogador.getHitbox();

			mouse.set(new Point(corpo.x + corpo.width / 2, corpo.y + corpo.height / 2));
			this.desmontar = desmontar;
			this.cancelarDesmontagem = cancelarDesmontagem;
			selecionado = null;
			aviso = "";
			tempo = 0;
		});

		return true;
	}

	public void definirTecla(int tecla, boolean pressionada) {
		if (pressionada) {
			if (ativo) {
				teclasDirecionais.add(tecla);
			}
		} else {
			teclasDirecionais.remove(tecla);
		}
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

			int x = Math.max(0, Math.min(atual.x + dx * 3, cena.getLarguraCenario() - 1));

			int y = Math.max(cena.getLimiteSuperiorConstrucao(), Math.min(atual.y + dy * 3, cena.getLimiteInferiorConstrucao() - 1));
			return new Point(x, y);
		});

		aviso = "";
	}

	public void confirmar() {
		comandos.add(() -> {
			if (!ativo || cena == null) {
				return;
			}

			Point ponto = mouse.get();

			if (ponto == null) {
				return;
			}

			// No modo desmontar, J apenas seleciona o objeto.
			// A conclusão ficará por conta das cinco marteladas.
			if (desmontar && selecionado != null) {
				return;
			}

			processarClique(ponto.x, ponto.y);
		});
	}

	public void voltar() {
		comandos.add(() -> {
			if (!ativo) {
				return;
			}

			teclasDirecionais.clear();

			if (!desmontar && !cancelarDesmontagem) {
				encerrar();
				return;
			}

			if (selecionado != null) {
				selecionado = null;
				aviso = "";
			} else {
				encerrar();
			}
		});
	}

	public void moverMouse(int x, int y) {
		comandos.add(() -> {
			if (ativo && cena != null) {
				mouse.set(paraMundo(x, y));
			}
		});
	}

	public void clicar(int x, int y) {
		comandos.add(() -> {
			if (!ativo || cena == null) {
				return;
			}

			Point ponto = paraMundo(x, y);
			mouse.set(ponto);

			if (desmontar && selecionado != null) return;
			processarClique(ponto.x, ponto.y);
		});
	}

	public void cancelar() {
		comandos.add(this::encerrar);
	}

	private Point paraMundo(int telaX, int telaY) {
		return new Point((int) Math.floor(telaX / cena.getZoom() + cena.getCameraRenderX()),
				(int) Math.floor(telaY / cena.getZoom() + cena.getCameraRenderY()));
	}

	private Rectangle seletor(Point ponto) {
		return new Rectangle(ponto.x - 8, ponto.y - 8, 16, 16);
	}

	private void processarClique(int telaX, int telaY) {
		if (!ativo || cena == null) {
			return;
		}

		Point ponto = new Point(telaX, telaY);

		if (cancelarDesmontagem || desmontar) {
			// Desfazer ou desmontar um projeto inacabado:
			// remove o projeto sem exigir marretadas.
			objetos.Objeto projeto =
			        cena.encontrarProjetoInacabado(seletor(ponto));

			if (projeto != null) {
			    aviso = cena.removerProjetoInacabado(projeto);

			    if (aviso.isEmpty()) {
                    if (desmontar) selecionarOutroObjeto();
                    else encerrar();
			    }

			    return;
			}
			MoverConstrucao alvo = cena.encontrarObjetoDesmontagem(seletor(ponto));

			if (alvo == null) {
				aviso = "Selecione um objeto construído.";
				return;
			}

			// Cancelar não exige retirar cargas ou afastar o jogador.
			if (cancelarDesmontagem) {
				if (!alvo.estaMarcadoParaDesmontar()) {
					aviso = "Esse objeto não está marcado para desmontar.";
					return;
				}

				alvo.cancelarDesmontagem();

				audios.Audio.tocarConfirmar();
				encerrar();
				return;
			}


			aviso = cena.impedimentoDesmontagem(alvo, jogador);

			if (!aviso.isEmpty()) {
				return;
			}

			alvo.marcarParaDesmontar();

			audios.Audio.tocarConfirmar();
			selecionarOutroObjeto();
			return;
		}

		// Mover objetos.
		if (selecionado == null) {
			MoverConstrucao alvo = cena.encontrarConstrucaoEdicao(seletor(ponto));

			if (alvo == null) {
				aviso = "Selecione uma construção.";
				return;
			}

			if (alvo.estaMarcadoParaDesmontar()) {
				aviso = "Cancele a desmontagem antes de mover.";
				return;
			}

			aviso = cena.impedimentoAoMoverConstrucao(alvo, jogador);

			if (!aviso.isEmpty()) {
				return;
			}

			selecionado = alvo;

			Rectangle area = alvo.getHitbox();

			mouse.set(new Point(area.x + area.width / 2, area.y + area.height / 2));

			teclasDirecionais.clear();

			return;
		}

		aviso = cena.impedimentoAoMoverConstrucao(selecionado, jogador);

		if (!aviso.isEmpty()) {
			return;
		}

		Rectangle destino = cena.destinoMovimentoConstrucao(selecionado, ponto.x, ponto.y);

		if (!cena.localLivreConstrucaoEdicao(selecionado, jogador, destino)) {

			aviso = "Local ocupado ou fora dos limites.";
			return;
		}

		cena.moverConstrucaoComAcessorios(selecionado, destino);

		audios.Audio.tocarColocarObjeto();
        selecionado = null;
        aviso = "Selecione outro objeto para mover | B / K: sair";
	}

    private void selecionarOutroObjeto() {
        selecionado = null;
        aviso = "Selecione outro objeto para desmontar | B / K: sair";
    }

	public void tick() {
		Runnable comando;

		while ((comando = comandos.poll()) != null) {
			comando.run();
		}

		if (ativo && cena != null && cena != Game.sceneManager.getCurrentScene()) {
			encerrar();
		}

		if (ativo && cena != null) {
		    moverSeletorTeclado();

		    Point ponto = mouse.get();
		    cena.definirAlvoCameraEditor(ponto);

		    tempo++;
		}
	}

	private void encerrar() {
		teclasDirecionais.clear();
		ativo = false;
		if (cena != null) {
		    cena.definirAlvoCameraEditor(null);
		}

		mouse.set(null);
		cena = null;
		selecionado = null;
		aviso = "";
	}

	public void renderPrevia(Graphics g) {
		Point ponto = mouse.get();

		if (!ativo || cena == null || ponto == null) {
			return;
		}

		Graphics2D desenho = (Graphics2D) g.create();

		try {
			desenho.scale(cena.getZoom(), cena.getZoom());

			desenho.translate(-cena.getCameraRenderX(), -cena.getCameraRenderY());

			if (selecionado != null) {
				Rectangle original = selecionado.getHitbox();
				Rectangle contorno = desmontar ? original : cena.areaSelecaoConstrucao(selecionado);

				graficos.SeletorAnimado.desenhar(desenho, contorno, Color.YELLOW);

				if (!desmontar) {
					Rectangle destino = cena.destinoMovimentoConstrucao(selecionado, ponto.x, ponto.y);

					Graphics2D previa = (Graphics2D) desenho.create();

					try {
						previa.setComposite(AlphaComposite.SrcOver.derive(0.60f));

						previa.translate(destino.x - original.x, destino.y - original.y);

						selecionado.render(previa);
						cena.renderizarAcessoriosDaConstrucao(previa, selecionado);

					} finally {
						previa.dispose();
					}

					boolean livre = cena.localLivreConstrucaoEdicao(selecionado, jogador, destino);

					contorno.translate(destino.x - original.x, destino.y - original.y);
					graficos.SeletorAnimado.desenhar(desenho, contorno, livre ? Color.GREEN : Color.RED);
				}
			}

			desenharSeletor(desenho, seletor(ponto));

		} finally {
			desenho.dispose();
		}
	}

	private void desenharSeletor(Graphics g, Rectangle area) {
		Graphics2D desenho = (Graphics2D) g.create();

		try {
			desenho.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
					java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

			// O cancelamento usa a imagem do botão X.
			if (cancelarDesmontagem) {
				desenho.drawImage(SELETOR_CANCELAR, area.x, area.y, area.width, area.height, null);

				return;
			}

			// A desmontagem usa a imagem do botão do martelo.
			if (desmontar) {
				desenho.drawImage(SELETOR_DESMONTAR, area.x, area.y, area.width, area.height, null);

				return;
			}

			// Mover usa a imagem do próprio botão.
			desenho.drawImage(SELETOR_MOVER, area.x, area.y, area.width, area.height, null);

		} finally {
			desenho.dispose();
		}
	}

	public void renderInstrucoes(Graphics g) {
		if (!ativo) {
			return;
		}

		String texto;

		if (!aviso.isEmpty()) {
			texto = aviso;

		} else if (cancelarDesmontagem) {
			texto = "Selecione o objeto marcado | J / clique: cancelar desmontagem | K: voltar";

		} else if (desmontar) {
			texto = selecionado == null ? "Selecione uma construção | J: desmontar | K: voltar"
					: "Use a marreta para concluir a desmontagem | K: voltar";

		} else if (selecionado == null) {
			texto = "Selecione um objeto | Mouse / WASD: mover | J: selecionar | K: voltar";

		} else {
			texto = "Escolha um local com apoio | J / clique: colocar | K: voltar";
		}

		Graphics hud = g.create();

		try {
			hud.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 10));

			java.awt.FontMetrics medidas = hud.getFontMetrics();

			int largura = Game.CANVASWIDTH;
			int altura = 22;

			int painelX = 0;
			int painelY = Game.CANVASHEIGHT - altura;

			hud.drawImage(FUNDO_INSTRUCOES, painelX, painelY, largura, altura, null);

			int textoX = painelX + (largura - medidas.stringWidth(texto)) / 2;

			int textoY = painelY + (altura - medidas.getAscent() - medidas.getDescent()) / 2 + medidas.getAscent();

			hud.setColor(new Color(60, 40, 25));
			hud.drawString(texto, textoX, textoY);

		} finally {
			hud.dispose();
		}
	}

}
