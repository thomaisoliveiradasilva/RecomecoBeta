package input;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.InvocationTargetException;

/** Inclui a biblioteca local quando uma configuração de execução usa somente bin. */
public final class XboxRuntime {
    private XboxRuntime() {}

    public static boolean launchWithLibraryIfNeeded(Class<?> entryPoint, String[] args) throws Exception {
        try {
            Class.forName("com.github.strikerx3.jxinput.XInputDevice", false, entryPoint.getClassLoader());
            return false;
        } catch (ClassNotFoundException missingLibrary) {
            Path classes = Path.of(entryPoint.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path project = classes.getParent();
            if (project == null) return false;
            Path library = project.resolve("src/lib/jxinput-1.0.0.jar");
            if (!Files.isRegularFile(library)) return false;

            // Recarrega o jogo inteiro para evitar misturar classes de dois carregadores.
            // O carregador permanece vivo enquanto a janela e o loop do jogo estiverem ativos.
            URLClassLoader loader = new URLClassLoader(new URL[] {
                classes.toUri().toURL(),
                project.resolve("src").toUri().toURL(),
                library.toUri().toURL()
            }, ClassLoader.getPlatformClassLoader());
            Class<?> mainClass = Class.forName(entryPoint.getName(), true, loader);
            Thread.currentThread().setContextClassLoader(loader);
            try {
                mainClass.getMethod("main", String[].class).invoke(null, (Object) args);
            } catch (InvocationTargetException e) {
                Throwable cause = e.getCause();
                if (cause instanceof Exception exception) throw exception;
                if (cause instanceof Error error) throw error;
                throw e;
            }
            return true;
        }
    }
}
