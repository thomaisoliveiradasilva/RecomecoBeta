package audios;
import android.media.SoundPool;
import port.Host;
public class EfeitoSonoro {
 public static final SoundPool pool=new SoundPool.Builder().setMaxStreams(18).build();
 private static final java.util.List<EfeitoSonoro> longSounds=new java.util.ArrayList<>();
 private android.media.MediaPlayer player;
 private boolean playing,tail;
 private static boolean background;
 public static void pauseAll(boolean pause){
  background=pause;
  if(pause)pool.autoPause();else pool.autoResume();
  for(EfeitoSonoro sound:longSounds)sound.sync();
 }
 private void sync(){
  if(player==null)return;
  boolean active=wanted&&!paused&&!background;
  if(playing==active)return;
  if(active)player.start();else player.pause();
  playing=active;
 }
 private int sample,loop,ms;
 private float volume=1,speed=1;
 private boolean paused,wanted;
 public EfeitoSonoro(String name,Number... arguments){
  if(arguments.length>0)ms=arguments[0].intValue();
  if(arguments.length>1)speed=arguments[1].floatValue();
  try(android.content.res.AssetFileDescriptor fd=Host.context.getAssets().openFd(name.substring(1).replace('/','_').toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\x00-\\x7F]","_"))){
   if(fd.getLength()>950000&&ms==0){
    player=new android.media.MediaPlayer();
    player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
    player.prepare();
    player.setOnCompletionListener(mp->{playing=false;wanted=false;});
    longSounds.add(this);
   }else sample=pool.load(fd,1);}
  catch(Exception e){android.util.Log.w("Recomeco",name,e);}
 }
 public void definirPausado(boolean b){paused=b;sync();if(loop!=0){if(b)pool.pause(loop);else pool.resume(loop);}}
 public void tocar(){if(!paused){if(player!=null){player.seekTo(0);player.setLooping(false);wanted=true;sync();return;}int id=pool.play(sample,volume,volume,1,0,speed);if(ms>0&&id!=0)new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->pool.stop(id),ms);}}
 public void atualizarLoop(boolean b){if(player!=null){if(!b){parar();return;}if(!wanted||tail){tail=false;player.setLooping(true);player.seekTo(0);}wanted=true;sync();if(end>0&&playing&&player.getCurrentPosition()>=end)player.seekTo(start);return;}wanted=b;if(!b)parar();else if(loop==0&&!paused)loop=pool.play(sample,volume,volume,1,-1,speed);}
 public void definirLoopPausado(boolean b){definirPausado(b);if(!b&&player==null)atualizarLoop(wanted);}
 public void definirVolume(float v){if(volume==v)return;volume=v;if(player!=null)player.setVolume(v,v);if(loop!=0)pool.setVolume(loop,v,v);}
 public void parar(){wanted=false;tail=false;sync();if(loop!=0)pool.stop(loop);loop=0;}
 public void fechar(){parar();}
 private int start,end;
 public void definirPontosLoop(int a,int b){start=a*1000;end=b*1000;}
 public void tocarTrechoFinal(float seconds){if(player==null||tail)return;tail=true;player.setLooping(false);player.seekTo(Math.max(0,player.getDuration()-(int)(seconds*1000)));wanted=true;sync();}
}