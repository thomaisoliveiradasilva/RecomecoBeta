import javax.sound.sampled.*;
import java.io.*;
public class AudioFornalhaDiagnostico {
 public static void main(String[] args) throws Exception {
  for(String nome: new String[]{"FornalhaFogo.wav","serraCircular.wav"}) {
   try(var in=AudioSystem.getAudioInputStream(new File("src/audios/efeitos/"+nome))) {
    AudioFormat f=in.getFormat();byte[] b=in.readAllBytes();
    System.out.println(nome+" "+f+" segundos="+(b.length/f.getFrameSize()/f.getFrameRate()));
    if(f.getSampleSizeInBits()==16) {
     for(int s=0;s<Math.min(5,b.length/f.getFrameSize()/f.getFrameRate());s++) {
      int start=(int)(s*f.getFrameRate())*f.getFrameSize(),end=Math.min(b.length,(int)((s+1)*f.getFrameRate())*f.getFrameSize());
      double sum=0;int peak=0;
      for(int i=start;i+1<end;i+=2) {int v=(short)((b[i]&255)|((b[i+1]&255)<<8));sum+=(double)v*v;peak=Math.max(peak,Math.abs(v));}
      System.out.println("seg="+s+" rms="+Math.sqrt(sum/((end-start)/2))/32768+" peak="+peak/32768.0);
     }
    }
   }
  }
  audios.Audio.atualizarSomFornalhas(0.07f);
  var ef=audios.Audio.class.getDeclaredField("FOGO_FORNALHA");ef.setAccessible(true);Object e=ef.get(null);
  var cf=audios.EfeitoSonoro.class.getDeclaredField("canais");cf.setAccessible(true);Clip c=((Clip[])cf.get(e))[0];
  Thread.sleep(250);
  System.out.println("clip aberto="+c.isOpen()+" ativo="+c.isActive()+" frame="+c.getLongFramePosition()+" ganho="+c.getControl(FloatControl.Type.MASTER_GAIN));
  audios.Audio.fechar();
 }
}
