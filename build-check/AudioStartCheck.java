import javax.sound.sampled.*;
import java.lang.reflect.Method;
import audios.EfeitoSonoro;
public class AudioStartCheck {
 public static void main(String[] args)throws Exception {
  Method m=EfeitoSonoro.class.getDeclaredMethod("encontrarInicioAudivel",byte[].class,AudioFormat.class);m.setAccessible(true);
  for(String name:new String[]{"coletandoItens","jogandoItens"}){
   try(AudioInputStream in=AudioSystem.getAudioInputStream(AudioStartCheck.class.getResource("/audios/efeitos/"+name+".wav"))){
    AudioFormat f=in.getFormat();byte[] bytes=in.readAllBytes();int frame=(Integer)m.invoke(null,bytes,f);
    if(frame<=0 || frame>=bytes.length/f.getFrameSize())throw new AssertionError(name);
    System.out.printf("%s: início em %.3f s, sem alterar WAV.%n",name,frame/f.getFrameRate());
   }
  }
  AudioFormat f=new AudioFormat(48000,16,1,true,false);
  if((Integer)m.invoke(null,new byte[100],f)!=0)throw new AssertionError("silence fallback");
  if((Integer)m.invoke(null,new byte[]{0,16},f)!=0)throw new AssertionError("immediate attack");
 }
}
