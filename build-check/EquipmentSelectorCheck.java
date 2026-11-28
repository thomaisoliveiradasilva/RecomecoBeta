import inventario.*;
import items.TipoItem;
import entidades.Player;
import input.Keyboard;
import main.Game;
import graficos.Spritsheet;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import javax.imageio.ImageIO;

public class EquipmentSelectorCheck {
    static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    static KeyEvent key(Canvas source, int code, boolean released) {
        return new KeyEvent(source, released ? KeyEvent.KEY_RELEASED : KeyEvent.KEY_PRESSED,
                System.currentTimeMillis(), 0, code, KeyEvent.CHAR_UNDEFINED);
    }
    public static void main(String[] args) throws Exception {
        try {
            Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
            InventoryMenu menu = new InventoryMenu();
            Field field = InventoryMenu.class.getDeclaredField("inventory");
            field.setAccessible(true);
            Inventory inventory = (Inventory) field.get(menu);
            LGrid lateral = inventory.getCursor().getLateral();
            Hotbar hotbar = menu.getHotbar();
            ItemStack machado = new ItemStack(TipoItem.MACHADO, 1);
            ItemStack picareta = new ItemStack(TipoItem.PICARRETA, 1);
            lateral.setItem(0, machado);
            lateral.setItem(1, picareta);
            check(hotbar.getItem(0) == machado, "Slot zero acompanha a lateral");
            Player player = new Player(40, 100, 16, 32, null);
            Keyboard keyboard = new Keyboard(player, menu);
            Canvas canvas = new Canvas();
            keyboard.keyPressed(key(canvas, KeyEvent.VK_P, false));
            check(hotbar.seletorEquipamentosAberto(), "P abre seletor");
            keyboard.keyPressed(key(canvas, KeyEvent.VK_D, false));
            keyboard.keyPressed(key(canvas, KeyEvent.VK_P, false));
            check(hotbar.getItem(0) == machado, "Repetição de P não confirma nem reinicia");
            keyboard.keyReleased(key(canvas, KeyEvent.VK_P, true));
            check(!hotbar.seletorEquipamentosAberto() && hotbar.getItem(0) == picareta,
                    "Soltar P equipa seleção");
            check(lateral.getItem(1) == picareta && lateral.getItem(0) == machado,
                    "Selecionar preserva itens originais");
            hotbar.abrirSeletorEquipamentos();
            hotbar.moverSeletorEquipamentos(1);
            hotbar.fecharSeletorEquipamentos(true);
            check(hotbar.getItem(0) == picareta, "Vazio preserva equipamento");
            hotbar.setItem(0, null);
            check(lateral.getItem(1) == null, "Remover pelo slot zero atualiza lateral");
            lateral.setItem(1, picareta);
            keyboard.keyPressed(key(canvas, KeyEvent.VK_P, false));
            keyboard.keyPressed(key(canvas, KeyEvent.VK_A, false));
            keyboard.focusLost(new FocusEvent(canvas, FocusEvent.FOCUS_LOST));
            check(!hotbar.seletorEquipamentosAberto() && hotbar.getItem(0) == picareta,
                    "Perda de foco cancela sem equipar");
            hotbar.abrirSeletorEquipamentos();
            hotbar.moverSeletorEquipamentos(10);
            BufferedImage preview = new BufferedImage(600, 340, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = preview.createGraphics();
            g.setColor(new Color(45, 65, 55));
            g.fillRect(0, 0, 600, 340);
            hotbar.render(g);
            hotbar.renderSeletorEquipamentos(g, 300, 170);
            g.dispose();
            ImageIO.write(preview, "png", new File("build-check/equipment-selector-preview.png"));
            keyboard.keyPressed(key(canvas, KeyEvent.VK_BACK_SPACE, false));
            check(menu.estaAberto() && !hotbar.seletorEquipamentosAberto(), "Inventário cancela seletor");
            System.out.println("PASS: seleção por P, referência à lateral, vazio, repetição, foco e inventário.");
        } finally {
            audios.Audio.fechar();
        }
    }
}
