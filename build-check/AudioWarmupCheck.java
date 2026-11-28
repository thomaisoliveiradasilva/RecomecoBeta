import audios.Audio;
import javax.sound.sampled.Clip;
import java.lang.reflect.Field;
public class AudioWarmupCheck {
 public static void main(String[] args) throws Exception {
  try {
   Audio.carregar();
   Field f = Audio.class.getDeclaredField("saidaSilenciosa"); f.setAccessible(true);
   Clip c = (Clip)f.get(null);
   System.out.println("clip="+c+" running="+(c != null && c.isRunning())+" frames="+(c == null ? -1 : c.getLongFramePosition())); if(c == null || !c.isRunning() || c.getLongFramePosition() < 960) throw new AssertionError("Saida nao preparada");
   Audio.carregar();
   if(f.get(null) != c) throw new AssertionError("Canal duplicado");
   System.out.println("PASS: saida silenciosa ativa antes da primeira coleta; inicializacao sem duplicacao.");
  } finally { Audio.fechar(); }
 }
}
