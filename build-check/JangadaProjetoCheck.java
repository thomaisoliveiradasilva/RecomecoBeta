package world;
import construcao.Construtor;
import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import main.Game;
import plataformaTiles.ProjetoJangada;
import save.*;
import java.awt.Point;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicReference;

public class JangadaProjetoCheck {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(280, 260, 16, 32, null);
        Game.player = jogador;
        var barra = new Hotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        var cena = new RegiaoExploravel(jogador, barra, RegiaoMapa.LAGOA_DO_RIO);
        var current = SceneManager.class.getDeclaredField("currentScene");
        current.setAccessible(true);
        current.set(Game.sceneManager, cena);
        var editor = new Construtor(jogador);
        if (editor.iniciar(new CasaInterior(jogador, barra, null), ProjetoJangada.RECEITA_CONSTRUTOR)
                || !editor.iniciar(cena, ProjetoJangada.RECEITA_CONSTRUTOR)) throw new AssertionError("Disponibilidade do projeto");
        editor.tick();
        var mouse = Construtor.class.getDeclaredField("mouse");
        mouse.setAccessible(true);
        var seletor = (AtomicReference<Point>) mouse.get(editor);
        seletor.set(new Point(120, 300));
        editor.tick();
        if (editor.localLivre()) throw new AssertionError("Projeto aceito em terra");
        seletor.set(new Point(330, 390));
        editor.tick();
        if (!editor.localLivre()) throw new AssertionError("Água inválida para projeto");
        editor.confirmar();
        editor.tick();
        var jangada = (ProjetoJangada) cena.getPlataformasTiles().getFirst();
        CenarioDoAbrigo.posicionarNaEntrada(jogador, 310, RioLateral.FLUTUACAO);
        if (jangada.estaPronta() || cena.comandoJangada(false)) throw new AssertionError("Embarque prematuro");
        var campo = Scene.class.getDeclaredField("coletorItens");
        campo.setAccessible(true);
        var coletor = (ColetorItens) campo.get(cena);
        for (TipoItem tipo : new TipoItem[]{TipoItem.TABUA, TipoItem.MADEIRA_FINA}) {
            int unidades = jangada.getQuantidadeFaltante(tipo);
            barra.setItem(1, new ItemStack(tipo, unidades));
            jogador.direcaoAtual = jogador.direita;
            for (int i = 0; i < unidades; i++) {
                coletor.solicitarDescarte(1);
                for (int t = 0; t < 100; t++) {
                    coletor.tick(jogador, barra, cena.getPlataformasConstrucao(), cena);
                    cena.tickConstrucoes();
                }
            }
            if (jangada.getQuantidadeFaltante(tipo) != 0 || barra.getItem(1) != null)
                throw new AssertionError("Entrega falhou: " + tipo);
            var d = new DadosSave();
            ObjetosSave.salvar(d, "jangada", jangada);
            var lida = (ProjetoJangada) ObjetosSave.ler(d, "jangada", cena, new ContextoMundo());
            if (lida.getQuantidadeFaltante(tipo) != 0 || lida.estaPronta() != jangada.estaPronta())
                throw new AssertionError("Progresso não persistiu: " + tipo);
        }
        if (!jangada.estaPronta() || !cena.comandoJangada(false)) throw new AssertionError("Embarque falhou");
        int x = jangada.getX();
        jogador.setRight(true);
        cena.comandoJangada(false);
        cena.atualizarMovimentoDoJogador();
        if (jangada.getX() <= x) throw new AssertionError("Jangada do projeto não remou");
        var local = new DadosSave();
        cena.salvarEstadoLocal(local);
        cena.restaurarEstadoLocal(local);
        if (local.inteiro("jogador.jangadaX") != jangada.getX())
            throw new AssertionError("Local do embarque não persistiu");
        if (!cena.comandoJangada(true)) throw new AssertionError("Desembarque falhou");
        System.out.println("OK: projeto na água, entregas, save, embarque e remo.");
    }
}

