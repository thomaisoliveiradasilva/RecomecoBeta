import javax.sound.sampled.*;
public class AudioFormatCheck {
 public static void main(String[] args)throws Exception {
  for(String name:new String[]{"pegandoBloco","coletandoItens2","jogandoItens"}) {
   try(AudioInputStream in=AudioSystem.getAudioInputStream(AudioFormatCheck.class.getResource("/audios/efeitos/"+name+".wav"))) {
    AudioFormat f=in.getFormat(); byte[] b=in.readAllBytes();
    System.out.println(name+": "+f);
    for(double threshold:new double[]{.01,.05,.1}) {
     int bytes=f.getSampleSizeInBits()/8, first=-1;
     for(int i=0;i+bytes<=b.length;i+=bytes) {
      int v=0; for(int j=0;j<bytes;j++) v|=(b[i+j]&255)<<(8*j);
      v=(v<<(32-f.getSampleSizeInBits()))>>(32-f.getSampleSizeInBits());
      if(Math.abs((double)v)>=Math.pow(2,f.getSampleSizeInBits()-1)*threshold) {first=i/f.getFrameSize();break;}
     }
     System.out.println(threshold+" onset ms="+first*1000/f.getFrameRate());
    }
   }
  }
 }
}
