import com.github.strikerx3.jxinput.XInputDevice;

public class XboxProbe {
    public static void main(String[] args) throws Exception {
        if (input.XboxRuntime.launchWithLibraryIfNeeded(XboxProbe.class, args)) return;
        if (!XInputDevice.isAvailable()) throw new AssertionError("XInput indisponivel");
        System.out.println("Biblioteca: " + XInputDevice.getLibraryVersion());
        int connected = 0;
        for (XInputDevice device : XInputDevice.getAllDevices()) {
            if (device.poll()) connected++;
        }
        System.out.println("Controles conectados: " + connected);
    }
}
