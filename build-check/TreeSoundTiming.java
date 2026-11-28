import javax.sound.sampled.*;
class TreeSoundTiming {
 public static void main(String[] args)throws Exception {
  try(var in=AudioSystem.getAudioInputStream(TreeSoundTiming.class.getResource("/audios/efeitos/arvoreCaindo.wav"))) {
   var f=in.getFormat();var b=in.readAllBytes();System.out.println(f);
   int fs=f.getFrameSize(), start=0;
   for(int p=0;p+1<b.length;p+=2){int v=(short)((b[p]&255)|((b[p+1]&255)<<8));if(Math.abs(v)>=328){start=Math.max(0,p/fs-(int)(f.getFrameRate()*.001));break;}}
   int step=(int)(f.getFrameRate()*2*.05);
   for(int t=start;t<b.length/fs;t+=step){double sum=0;int count=0;
    for(int i=t;i<Math.min(t+step,b.length/fs);i++)for(int c=0;c<f.getChannels();c++){int p=i*fs+c*2;int v=(short)((b[p]&255)|((b[p+1]&255)<<8));sum+=(double)v*v;count++;}
    System.out.printf("%.2f %.0f%n",(t-start)/(2*f.getFrameRate()),Math.sqrt(sum/count));
   }
  }
 }
}
