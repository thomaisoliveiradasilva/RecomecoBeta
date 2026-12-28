package world;
import java.util.*;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.*;
import main.Game;
import plataformas.*;

public class ParedesEApoioDoItemCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        var jogador = new Player(100, 120, 16, 32, null);
        Game.player = jogador;
        var barra = new Hotbar();
        Game.sceneManager = new SceneManager(jogador, barra);
        List<Plataforma> solidos = new ArrayList<>();
        var casa = new CasaInterior(jogador, barra, null) {
            @Override public List<Plataforma> getPlataformasConstrucao() { return solidos; }
        };
        var atual = SceneManager.class.getDeclaredField("currentScene");
        atual.setAccessible(true);
        atual.set(Game.sceneManager, casa);
        solidos.add(new PlataformaAndar(300, 70, 32, 300, casa));
        jogador.setX(300 - (int) (jogador.getHitbox().getMaxX() - jogador.getX()));
        jogador.setRight(true);
        jogador.vy = 2;
        casa.tick();
        var lado = Player.class.getDeclaredField("ladoDeslizeParede");
        lado.setAccessible(true);
        if (lado.getInt(jogador) != 1 || jogador.vy > 1.25) throw new AssertionError("Parede sólida fora da mina");
        jogador.setPuloPressionado(true);
        casa.tick();
        if (lado.getInt(jogador) != 0 || jogador.vy >= 0) throw new AssertionError("Salto fora da mina");
        
        var item = new ItemColetavel(100, 100, TipoItem.PEDRA);
        item.iniciarAnimacaoMineracao();
        for (int t = 0; t < 100; t++) item.tick();
        int topo = 180;
        int offset = item.getCorpoParaApoio().x - item.getX();
        if (offset <= 0) throw new AssertionError("Arte de pedra sem margem para o teste");
        item.setX(200 - offset);
        item.setY(topo - item.getHeight());
        var apoiado = new ItemColetavel(150, 100, TipoItem.PEDRA);
        apoiado.iniciarAnimacaoMineracao();
        for (int t = 0; t < 100; t++) apoiado.tick();
        apoiado.setX(176 - offset);
        apoiado.setY(topo - apoiado.getHeight());
        var coletor = new ColetorItens();
        coletor.adicionar(item);
        coletor.adicionar(apoiado);
        var borda = new PlataformaAndar(150, topo, 50, 32, casa);
        var fundo = new PlataformaAndar(140, 290, 120, 32, casa);
        for (int t = 0; t < 80; t++) coletor.tick(jogador, barra, List.of(borda, fundo), casa);
        if (item.getHitbox().getMaxY() != 290 || apoiado.getHitbox().getMaxY() != topo)
            throw new AssertionError("Margem invisível sustentou a pedra ou apoio visível falhou");
        System.out.println("OK: apoio pela arte e deslizamento com salto fora do subsolo.");
    }
}
