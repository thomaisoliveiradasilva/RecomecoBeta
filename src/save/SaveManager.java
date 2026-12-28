package save;

import java.io.IOException;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

import inventario.Inventory;
import main.Game;

public final class SaveManager {

	private static final String FORMATO = "mundo-completo-3";
	

	private final AtomicBoolean salvarSolicitado = new AtomicBoolean();

	public void solicitarSalvar() {
		salvarSolicitado.set(true);
	}

	// CHAMADO PELA THREAD DO JOGO, MESMO COM O INVENTÁRIO ABERTO.
	public void processarSolicitacao() {
		if (Game.sceneManager.estaEmTransicao() || !salvarSolicitado.getAndSet(false)) {
			return;
		}

		if (Game.inventoryMenuAtivo.temItemNoCursor()) {
			Game.inventoryMenuAtivo.mostrarResultadoSave("Guarde o item do cursor antes de salvar.");
			return;
		}

		// O CHECKPOINT ATUAL AINDA NÃO RESTAURA OBJETOS CARREGADOS.
		if (Game.player.segurando || Game.player.temTransporteTroncos() || Game.player.estaCarregandoEscada()
				|| Game.player.estaPuxandoCarroca()) {

			Game.inventoryMenuAtivo.mostrarResultadoSave("Guarde os objetos carregados antes de salvar.");
			return;
		}

		try {
			DadosSave dados = new DadosSave();

			dados.texto("partida.formato", FORMATO);
			dados.inteiro("jogador.x", Game.player.getX());
			dados.inteiro("jogador.y", Game.player.getY());
			dados.inteiro("jogador.direcao", Game.player.direcaoAtualTop);
			dados.inteiro("jogador.vida", Game.player.getVida());
			dados.inteiro("jogador.vidaMaxima", entidades.Player.VIDA_MAXIMA);

			dados.inteiro("mundo.tempo", Game.cicloDiaNoite.getTempoSalvo());
			dados.inteiro("mundo.ticksPorDia", world.CicloDiaNoite.TICKS_POR_DIA);
			dados.inteiro("mundo.dia", Game.cicloDiaNoite.getDiaSalvo());
			dados.inteiro("mundo.sementeChuva", Game.cicloDiaNoite.getSementeChuva());

			Game.inventoryMenuAtivo.getInventory().salvarDados(dados);
			Game.inventoryMenuAtivo.salvarPilhaEmEstudo(dados);

			// PRESERVA O SLOT USADO ANTES DE ABRIR O INVENTÁRIO.
			dados.inteiro("inventario.slotSelecionado", Game.inventoryMenuAtivo.estaAberto()
					? Game.inventoryMenuAtivo.getSlotAntesDoMenu()
					: Game.inventoryMenuAtivo.getHotbar().getIndice());

			// CAPTURA O MUNDO INTEIRO ANTES DE VALIDAR E GRAVAR.
			Game.sceneManager.salvarMundo(dados);
			Game.sceneManager.salvarLocal(dados);

			validar(dados);

			ArquivoSave.gravar(dados.copiarPropriedades());

			// CONFIRMA SOMENTE DEPOIS DA GRAVAÇÃO.
			Game.inventoryMenuAtivo.mostrarResultadoSave("Jogo salvo.");

			audios.Audio.tocarConfirmar();
		} catch (IOException | RuntimeException erro) {
			Game.inventoryMenuAtivo.mostrarResultadoSave("Não foi possível salvar. Confira o console.");

			erro.printStackTrace();
		}
	}

	public void cancelarSolicitacao() {
	    salvarSolicitado.set(false);
	}
	
	public boolean temSaveValido() {
		try {
			return lerValidado() != null;
		} catch (IOException | RuntimeException erro) {
			erro.printStackTrace();
			return false;
		}
	}

	public boolean continuar() {
		try {
			DadosSave dados = lerValidado();

			if (dados == null) {
				Game.menuInicial.mostrarAviso("Nenhum save disponível.");
				return false;
			}

			// PREPARA O MUNDO INTEIRO ANTES DE ALTERAR A PARTIDA.
			Runnable restaurarMundo = prepararMundo(dados);

			// TODOS OS DADOS JÁ FORAM VALIDADOS.
			Game.inventoryMenuAtivo.getInventory().carregarDados(dados);

			Game.player.direcaoAtualTop = dados.inteiro("jogador.direcao");
			Game.player.setVida(vidaSalva(dados));

			if (dados.contem("mundo.sementeChuva")) {
				Game.cicloDiaNoite.restaurarCalendario(tempoSalvo(dados), diaSalvo(dados), dados.inteiro("mundo.sementeChuva"));
			} else {
				Game.cicloDiaNoite.restaurarCalendario(tempoSalvo(dados), diaSalvo(dados));
			}

			// APLICA O MUNDO JÁ LIDO E VALIDADO.
			restaurarMundo.run();
			Game.sceneManager.restaurarLocal(dados);
			return true;
			
		} catch (IOException | RuntimeException erro) {
			Game.menuInicial.mostrarAviso("Não foi possível carregar o save.");

			erro.printStackTrace();
			return false;
			
			
		}
	}

	private DadosSave lerValidado() throws IOException {
		Properties propriedades = ArquivoSave.carregar();

		if (propriedades == null) {
			return null;
		}

		DadosSave dados = new DadosSave(propriedades);
		validar(dados);

		return dados;
	}

	private static int diaSalvo(DadosSave dados) {
		return dados.contem("mundo.dia") ? dados.intervalo("mundo.dia", 0, Integer.MAX_VALUE) : 0;
	}

	private static int tempoSalvo(DadosSave dados) {
		int ticksPorDiaSalvo = dados.contem("mundo.ticksPorDia")
				? dados.intervalo("mundo.ticksPorDia", 1, Integer.MAX_VALUE) : 4 * 60 * 60;
		int tempo = dados.intervalo("mundo.tempo", 0, ticksPorDiaSalvo - 1);
		return (int) ((long) tempo * world.CicloDiaNoite.TICKS_POR_DIA / ticksPorDiaSalvo);
	}

	static int vidaSalva(DadosSave dados) {
		int maximo = entidades.Player.VIDA_MAXIMA;
		if (!dados.contem("jogador.vida")) return maximo;
		// A escala antiga era de 100 pontos. Arredondar para cima preserva o último ponto.
		int anterior = dados.contem("jogador.vidaMaxima") ? dados.intervalo("jogador.vidaMaxima", 1, 100) : 100;
		return Math.ceilDiv(dados.intervalo("jogador.vida", 0, anterior) * maximo, anterior);
	}

	private void validar(DadosSave dados) {
		if (!FORMATO.equals(dados.texto("partida.formato"))
                && !"checkpoint-mapa-2".equals(dados.texto("partida.formato"))) {
			throw new IllegalArgumentException("Formato de partida incompatível.");
		}

		int direcao = dados.inteiro("jogador.direcao");
		vidaSalva(dados);

		Game.sceneManager.validarLocal(dados);

		if (direcao < Game.player.topIdle || direcao > Game.player.topRight) {
			throw new IllegalArgumentException("Direção inválida.");
		}

		tempoSalvo(dados);
		diaSalvo(dados);
		if (dados.contem("mundo.sementeChuva")) dados.inteiro("mundo.sementeChuva");

		// VALIDA EM UM INVENTÁRIO SEPARADO ANTES DE ALTERAR O ATUAL.
		Inventory teste = new Inventory();
		teste.carregarDados(dados);
		// VALIDA O MUNDO SEM APLICAR A RESTAURAÇÃO.
		prepararMundo(dados);
	}


    // O FORMATO ANTIGO RESTAURA APENAS OS DADOS QUE REALMENTE POSSUI.
    private Runnable prepararMundo(DadosSave dados) {
        if ("checkpoint-mapa-2".equals(dados.texto("partida.formato")))
            return Game.sceneManager.prepararRestauracaoBaus(dados);
        return Game.sceneManager.prepararRestauracaoMundo(dados);
    }

}
