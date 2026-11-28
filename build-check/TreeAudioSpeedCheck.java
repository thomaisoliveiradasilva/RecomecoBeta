import audios.EfeitoSonoro;
import javax.sound.sampled.Clip;
class TreeAudioSpeedCheck {
 public static void main(String[] args)throws Exception {
  EfeitoSonoro normal=new EfeitoSonoro("/audios/efeitos/arvoreCaindo.wav");
  EfeitoSonoro rapido=new EfeitoSonoro("/audios/efeitos/arvoreCaindo.wav",0,2f);
  try {
   var f=EfeitoSonoro.class.getDeclaredField("canais");f.setAccessible(true);
   Clip a=((Clip[])f.get(normal))[0], b=((Clip[])f.get(rapido))[0];
   if(a==null || b==null)throw new AssertionError("Audio nao carregou");
   if(b.getFormat().getFrameRate()!=2*a.getFormat().getFrameRate())throw new AssertionError("Velocidade");
   if(Math.abs(a.getMicrosecondLength()-2*b.getMicrosecondLength())>2)throw new AssertionError("Duracao");
   System.out.println("PASS: audio carregado em 2X e metade da duracao.");
  } finally {normal.fechar();rapido.fechar();}
 }
}
