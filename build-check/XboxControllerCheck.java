package input;

import java.awt.Canvas;
import java.awt.Graphics;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import javax.swing.SwingUtilities;
import entidades.Player;
import graficos.Spritsheet;
import inventario.InventoryMenu;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import world.Scene;
import world.SceneManager;

public class XboxControllerCheck {
    static class TestPlayer extends Player {
        boolean running, jumping, continuousTool, tool;
        TestPlayer() { super(100, 100, 16, 32, null); }
        @Override public void setCorridaPressionada(boolean b) { running = b; }
        @Override public void setPuloPressionado(boolean b) { jumping = b; }
        @Override public void setUsoFerramentaContinuo(boolean b) { continuousTool = b; }
        @Override public void iniciarUsoFerramenta() { tool = true; }
        @Override public boolean estaUsandoFerramenta() { return tool; }
    }
    static class TestMenu extends InventoryMenu {
        int confirmed;
        @Override public void confirmar() { confirmed++; }
    }
    static class TestScene extends Scene {
        boolean collecting, dropping, nearby;
        TestScene(TestMenu menu) { super(menu.getHotbar()); }
        @Override public void tick() {}
        @Override public void render(Graphics g) {}
        @Override public void setColetaContinua(boolean b) { collecting = b; }
        @Override public void setDescarteContinuo(boolean b) { dropping = b; }
        @Override public boolean temItemNaArea(java.awt.Rectangle area) { return nearby; }
    }
    static class TestManager extends SceneManager {
        Scene scene;
        boolean transition;
        TestManager(TestPlayer p, TestMenu m) { super(p, m.getHotbar()); scene = super.getCurrentScene(); }
        @Override public Scene getCurrentScene() { return scene; }
        @Override public boolean estaEmTransicao() { return transition; }
    }
    static void check(boolean b, String message) {
        if (!b) throw new AssertionError(message);
    }
    static long time;
    static void state(XboxController c, int... pressed) {
        boolean[] buttons = new boolean[11];
        for (int i : pressed) buttons[i] = true;
        c.applyState(buttons, time += 16);
    }
    static void runChecks() {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        TestPlayer p = new TestPlayer();
        TestMenu m = new TestMenu();
        TestManager manager = new TestManager(p, m);
        Scene world = manager.scene;
        TestScene scene = new TestScene(m);
        manager.scene = scene;
        Game.sceneManager = manager;
        Game.construtor = null;
        Keyboard k = new Keyboard(p, m);
        Canvas canvas = new Canvas();
        XboxController c = new XboxController(canvas, k);

        state(c, 3, 4, 7, 9); // direita + A + Y + RT
        check(p.right && p.running && p.jumping && p.continuousTool, "Combinacao perdeu comando");
        state(c, 3, 4, 9); // soltar Y nao solta A
        check(p.jumping && !p.continuousTool && p.running, "Y interferiu no pulo ou corrida");
        p.tool = false;
        state(c, 3, 9);
        check(!p.jumping && p.running && p.right, "A nao soltou o pulo");
        state(c, 3);
        check(!p.running && p.right, "RT deixou corrida presa");
        state(c);
        check(!p.right && !p.left && !p.up && !p.down, "Movimento preso");

        state(c, 3, 9);
        state(c, 3, 8, 9); // abre menu com direcao e RT segurados
        check(m.estaAberto() && !p.running && !p.right, "Menu nao parou comandos");
        state(c, 3, 9);
        state(c, 3, 5, 9); // B volta, direcao e RT retomam
        check(!m.estaAberto() && p.running && p.right && !p.jumping, "B ou retomada incorretos");
        state(c, 3);
        check(!p.running, "RT ficou preso apos fechar menu");
        state(c);

        state(c, 3, 9);
        manager.transition = true;
        state(c, 3, 9);
        check(!p.running && !p.right, "Transicao nao parou comandos");
        manager.transition = false;
        state(c, 3, 9);
        check(p.running && p.right, "Movimento nao voltou apos transicao");
        c.releaseAll();
        check(!p.running && !p.right && !p.jumping && !p.continuousTool, "Desconexao deixou comandos");

        k.keyPressed(new KeyEvent(canvas, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_L, 'l'));
        state(c, 9);
        state(c);
        check(p.running, "Soltar RT apagou L do teclado");
        k.keyReleased(new KeyEvent(canvas, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_L, 'l'));
        check(!p.running, "L ficou preso");
        state(c, 3, 9, 4, 7);
        k.focusLost(new FocusEvent(canvas, FocusEvent.FOCUS_LOST));
        c.releaseAll();
        check(!p.running && !p.right && !p.jumping && !p.continuousTool, "Perda de foco deixou comandos");
        p.tool = false;

        state(c, 1);
        check(!scene.collecting, "Analogico para baixo coletou itens");
        state(c, 6);
        check(scene.collecting, "X nao pegou itens");
        state(c);
        check(!scene.collecting, "X nao parou coleta");
        m.getHotbar().setItem(1, new ItemStack(TipoItem.PEDRA, 3));
        m.getHotbar().setIndice(1);
        state(c, 6);
        check(scene.dropping, "X nao soltou itens");
        state(c);
        check(!scene.dropping, "X deixou descarte preso");
        scene.nearby = true;
        state(c, 6);
        check(scene.collecting && !scene.dropping, "X nao priorizou coleta de item proximo");
        state(c);
        scene.nearby = false;
        p.segurando = true;
        state(c, 6);
        check(p.action, "X nao soltou objeto");
        state(c);
        p.segurando = false;

        state(c, 8, 4); // Start + A devem confirmar, sem pular
        check(m.estaAberto() && m.confirmed == 1 && !p.jumping, "Start+A incorreto");
        state(c);
        int before = m.confirmed;
        state(c, 4, 6); // A e X usam J no inventario
        check(m.confirmed == before + 1, "A+X confirmou duas vezes");
        state(c, 6);
        check(m.confirmed == before + 1, "Soltar A reativou X");
        state(c);
        state(c, 6);
        check(m.confirmed == before + 2, "X nao pega/coloca no inventario");
        state(c);
        state(c, 5);
        check(!m.estaAberto() && !p.jumping, "B nao cancelou inventario");
        state(c);

        state(c, 10, 3, 9);
        check(m.getHotbar().seletorEquipamentosAberto() && !p.running && !p.right, "LT nao pausou");
        state(c, 3, 9);
        check(!m.getHotbar().seletorEquipamentosAberto() && p.running && p.right, "Soltar LT nao retomou");
        state(c);
        manager.scene = world;
        state(c, 4);
        check(p.action && !p.jumping, "A nao confirmou no mapa");
        state(c);
        manager.scene = scene;
        k.keyPressed(new KeyEvent(canvas, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_SPACE, ' '));
        c.releaseAll();
        check(m.getHotbar().seletorEquipamentosAberto(), "Controle desconectado fechou seletor do teclado");
        k.keyReleased(new KeyEvent(canvas, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_SPACE, ' '));
        k.keyPressed(new KeyEvent(canvas, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_D, 'd'));
        state(c, 3);
        state(c);
        check(p.right, "Soltar analogico apagou D do teclado");
        k.keyReleased(new KeyEvent(canvas, KeyEvent.KEY_RELEASED, 0, 0, KeyEvent.VK_D, 'd'));
        check(!p.right, "D ficou preso");

        java.util.Random random = new java.util.Random(360);
        for (int step = 0; step < 2000; step++) {
            boolean[] buttons = new boolean[11];
            for (int i : new int[] {0, 1, 2, 3, 4, 5, 7, 9}) buttons[i] = random.nextBoolean();
            p.tool = false;
            c.applyState(buttons, time += 16);
            check(p.running == buttons[9], "Corrida divergente do RT na combinacao " + step);
            check(p.right == buttons[3] && p.left == buttons[2], "Direcao perdida na combinacao " + step);
        }
        c.releaseAll();
        check(!p.running && !p.right && !p.left && !p.jumping && !p.continuousTool, "Comandos presos apos combinacoes");

        check(!XboxController.triggerPressed(40, false), "Gatilho ativou em repouso");
        check(XboxController.triggerPressed(41, false), "Gatilho nao ativou");
        check(XboxController.triggerPressed(30, true), "Gatilho oscilou no limiar");
        check(!XboxController.triggerPressed(0, true), "Gatilho nao soltou");
        check(XboxController.axisPressed(9000, true) && !XboxController.axisPressed(9000, false), "Zona morta sem histerese");
        System.out.println("PASS: 2000 combinacoes, soltura RT/Y/A, menus, transicao, desconexao, foco, teclado, A/B/X/Y e gatilhos.");
    }
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(XboxControllerCheck::runChecks);
    }
}
