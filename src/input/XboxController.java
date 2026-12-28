package input;

import java.awt.Canvas;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;
import javax.swing.Timer;
import com.github.strikerx3.jxinput.XInputDevice;
import com.github.strikerx3.jxinput.XInputAxes;
import com.github.strikerx3.jxinput.XInputButtons;

// CONSTRUTOR
public final class XboxController {

	private static final int[] ORDER = { 8, 10, 5, 0, 1, 2, 3, 7, 4, 6, 9, 11, 12, 13 };
	private final Canvas canvas;
	private final Keyboard keyboard;
	private final boolean[] held = new boolean[14];
	private final int[] bindings = new int[14];
	private final long[] repeatAt = new long[4];
	private XInputDevice[] devices;
	private XInputDevice active;
	private final Timer timer;
	private boolean readErrorReported;
	private boolean analogicoDireitoInclinado;
	private boolean seletorDoAnalogico;

	public XboxController(Canvas canvas, Keyboard keyboard) {
		this.canvas = canvas;
		this.keyboard = keyboard;
		timer = new Timer(16, e -> poll());
	}

	public void start() {
		try {
			if (!XInputDevice.isAvailable()) {
				System.err.println("Controle Xbox: XInput indisponivel; teclado continua ativo.");
				return;
			}
			devices = XInputDevice.getAllDevices();
			timer.start();
		} catch (Exception | LinkageError e) {
			System.err.println("Controle Xbox indisponivel: " + e.getMessage());
		}
	}

	private void atualizarAnalogicoDireito(XInputAxes axes) {
		double x = axes.rxRaw / 32768.0;
		double y = -axes.ryRaw / 32768.0;

		double intensidade = Math.hypot(x, y);
		double limite = analogicoDireitoInclinado ? 0.22 : 0.35;
		boolean inclinado = intensidade > limite;

		// Reconhece quando J, A, K ou B fecharam o seletor.
		if (!keyboard.seletorFerramentasAberto()) {
			seletorDoAnalogico = false;
		}

		if (!inclinado) {
			// Voltar ao centro não confirma nem fecha.
			analogicoDireitoInclinado = false;
			return;
		}

		if (!analogicoDireitoInclinado) {
            Dicas.controle();
			if (seletorDoAnalogico) {
				// Retoma a escolha depois de passar pelo centro.
				seletorDoAnalogico = keyboard.atualizarSeletorAnalogico(x, y, false);
			} else {
				seletorDoAnalogico = keyboard.atualizarSeletorAnalogico(x, y, true);
			}
		} else if (seletorDoAnalogico) {
			seletorDoAnalogico = keyboard.atualizarSeletorAnalogico(x, y, false);
		}

		analogicoDireitoInclinado = true;
	}

	void releaseAll() {
		if (seletorDoAnalogico) {
			keyboard.finalizarSeletorAnalogico(false);
		}

		analogicoDireitoInclinado = false;
		seletorDoAnalogico = false;
		keyboard.soltarControle();
		java.util.Arrays.fill(held, false);
		java.util.Arrays.fill(bindings, KeyEvent.VK_UNDEFINED);
	}

	static boolean axisPressed(int value, boolean previous) {
		return value > (previous ? 8000 : 10000);
	}

	static boolean triggerPressed(int value, boolean previous) {
		return value > (previous ? 25 : 40);
	}

	private void poll() {
		if (!canvas.isFocusOwner()) {
			releaseAll();
			return;
		}
		try {
			if (active == null || !active.poll()) {
				releaseAll();
				active = null;
				for (XInputDevice device : devices) {
					if (device.poll()) {
						active = device;
						break;
					}
				}
				if (active == null) { Dicas.teclado(); return; }
			}
			XInputAxes axes = active.getComponents().getAxes();
			XInputButtons buttons = active.getComponents().getButtons();
			boolean[] now = { axisPressed(axes.lyRaw, held[0]) || buttons.up,
					axisPressed(-axes.lyRaw, held[1]) || buttons.down,
					axisPressed(-axes.lxRaw, held[2]) || buttons.left,
					axisPressed(axes.lxRaw, held[3]) || buttons.right, buttons.a, buttons.b, buttons.x, buttons.y,
					buttons.start, triggerPressed(axes.rtRaw, held[9]), triggerPressed(axes.ltRaw, held[10]),
					buttons.lShoulder, // LB
					buttons.rShoulder, buttons.back // RB e Back
			};
			applyState(now, System.currentTimeMillis());
			atualizarAnalogicoDireito(axes);
			readErrorReported = false;
		} catch (RuntimeException | LinkageError e) {
			releaseAll();
			active = null;
			if (!readErrorReported)
				System.err.println("Falha ao ler controle Xbox: " + e.getMessage());
			readErrorReported = true;
		}
	}

	private boolean keyStillHeld(int key) {
		for (int i = 0; i < held.length; i++)
			if (held[i] && bindings[i] == key)
				return true;
		return false;
	}

	private Set<Integer> heldKeys() {
		Set<Integer> result = new HashSet<>();
		for (int i = 0; i < held.length; i++)
			if (held[i] && bindings[i] != KeyEvent.VK_UNDEFINED)
				result.add(bindings[i]);
		return result;
	}

	// Separado da leitura XInput para verificar combinacoes sem depender do
	// hardware.
	void applyState(boolean[] now, long time) {
		Set<Integer> previousKeys = heldKeys();
		for (int i = 0; i < now.length; i++) {
			if (held[i] && !now[i]) {
				held[i] = false;
				bindings[i] = KeyEvent.VK_UNDEFINED;
			}
		}
		for (int key : previousKeys)
			if (!keyStillHeld(key))
				keyboard.comandoControle(key, false);

		for (int i : ORDER) {
			if (i>=now.length) continue;
            if (now[i] && !held[i]) {
                Dicas.controle();
				int key = switch (i) {
				case 0 -> KeyEvent.VK_UP;
				case 1 -> KeyEvent.VK_DOWN;
				case 2 -> KeyEvent.VK_LEFT;
				case 3 -> KeyEvent.VK_RIGHT;
				case 4 -> keyboard.teclaAControle();
				case 6 -> keyboard.teclaXControle();
				case 7 -> keyboard.teclaYControle();
				case 8 -> KeyEvent.VK_BACK_SPACE;
				case 9 -> KeyEvent.VK_L;
				case 10 -> KeyEvent.VK_TAB;
				case 11 -> keyboard.paginaOuHotbar(false);
				case 12 -> keyboard.paginaOuHotbar(true);
                case 13 -> KeyEvent.VK_M;
				default -> KeyEvent.VK_UNDEFINED;
				};
				boolean alreadyHeld = keyStillHeld(key);
				bindings[i] = key;
				held[i] = true;
				if (i == 5)
					keyboard.cancelarControle();
				else if (key != KeyEvent.VK_UNDEFINED && !alreadyHeld)
					keyboard.comandoControle(key, true);
				if (i < 4)
					repeatAt[i] = time + 300;
			} else if (i < 4 && now[i] && time >= repeatAt[i]) {
				keyboard.comandoControle(bindings[i], true);
				repeatAt[i] = time + 100;
			}
		}
		keyboard.sincronizarControle();
	}
}