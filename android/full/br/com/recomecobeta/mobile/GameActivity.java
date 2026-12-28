package br.com.recomecobeta.mobile;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import java.util.*;
import main.Game;
import static port.event.KeyEvent.*;

public final class GameActivity extends Activity {
 private Screen screen;
 private static Game game;
 public void onCreate(Bundle b){
  super.onCreate(b);
  port.Host.context=getApplicationContext();
  port.Host.finish=this::finish;
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  screen=new Screen();setContentView(screen);
 }
 public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);
  if(focus)getWindow().getDecorView().setSystemUiVisibility(5894);
 }
 public void onResume(){super.onResume();screen.running=true;screen.last=0;screen.invalidate();if(game!=null)audios.EfeitoSonoro.pauseAll(false);}
 public void onPause(){screen.running=false;screen.reset();if(game!=null)audios.EfeitoSonoro.pauseAll(true);super.onPause();}
 public void onBackPressed(){if(game==null||Game.menuInicial.estaAberto())super.onBackPressed();else game.keyboard.cancelarControle();}
 public void onDestroy(){port.Host.finish=()->{};super.onDestroy();}

 private static class Button {
  String label;int key;RectF box;
  Button(String s,int k,int x,int y,int w,int h){label=s;key=k;box=new RectF(x,y,x+w,y+h);}
 }
 private class Screen extends View {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Paint pixel=new Paint(0);
  final Map<Integer,Integer> held=new HashMap<>();
  final ArrayList<Button> buttons=new ArrayList<>();
  boolean running,menu,map;
  final Set<Integer> pendingUp=new HashSet<>();
  long last;
  float scale,dx,dy;
  int pointer=-1;
  Screen(){super(GameActivity.this);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.DEFAULT_BOLD);}
  void layoutControls(boolean compact){
   buttons.clear();menu=compact;map=Game.sceneManager.getCurrentScene() instanceof world.WorldMap;
   if(compact){
    add("▲",VK_UP,2,98,36,42);add("◀",VK_LEFT,2,143,36,42);add("▶",VK_RIGHT,2,188,36,42);add("▼",VK_DOWN,2,233,36,42);
    add("OK",VK_J,602,93,36,44);add("Voltar",VK_K,602,140,36,44);add("U",VK_U,602,187,36,44);
    add("I",VK_I,602,234,36,44);add("Tab",VK_TAB,602,281,36,44);add("Sair",VK_ESCAPE,602,34,36,44);
    add("‹",VK_PAGE_UP,2,53,36,42);add("›",VK_PAGE_DOWN,2,278,36,42);
    add("Q",VK_Q,2,8,36,42);add("O",VK_O,2,322,36,36);add("R",VK_R,602,1,36,31);add("½",-2,602,328,36,30);
   }else if(map){
    add("▲",VK_UP,476,173,48,48);add("◀",VK_LEFT,425,224,48,48);add("▶",VK_RIGHT,527,224,48,48);add("▼",VK_DOWN,476,275,48,48);
    add("Entrar",VK_J,552,285,75,55);add("Salvar",VK_F5,425,58,70,40);
    add("Mochila",VK_ESCAPE,506,58,79,40);add("Criar",VK_TAB,425,106,70,40);add("Item",VK_I,506,106,79,40);
   }else{
    add("▲",VK_UP,60,199,50,48);add("◀",VK_LEFT,7,250,50,48);add("▶",VK_RIGHT,113,250,50,48);add("▼",VK_DOWN,60,301,50,48);
    add("Correr",VK_L,9,145,60,40);add("Salvar",VK_F5,87,54,60,35);
    add("Mochila",VK_ESCAPE,480,54,73,37);add("Equip.",VK_SPACE,558,50,73,37);
    add("‹",VK_Q,545,91,41,36);add("›",VK_O,590,91,41,36);
    add("Criar",VK_TAB,495,133,68,36);add("Menu",VK_BACK_SPACE,570,133,61,36);
    add("Usar",VK_J,493,244,63,50);add("Pular",VK_K,560,288,70,59);
    add("Ação",VK_U,563,204,66,52);add("Item",VK_I,483,302,61,43);
   }
  }
  void add(String s,int key,int x,int y,int w,int h){buttons.add(new Button(s,key,x,y,w,h));}
  protected void onDraw(Canvas c){
   c.drawColor(0xff15151b);
   if(!running)return;
   scale=Math.min(getWidth()/640f,getHeight()/360f);dx=(getWidth()-640*scale)/2;dy=(getHeight()-360*scale)/2;
   c.translate(dx,dy);c.scale(scale,scale);
   if(game==null){
    paint.setColor(Color.WHITE);paint.setTextSize(16);c.drawText("Carregando Recomeço…",320,180,paint);
    post(()->{if(game==null)game=new Game();invalidate();});return;
   }
   long now=System.nanoTime();
   if(last==0||now-last>100000000)last=now-16666667;
   while(now-last>=16666666){port.Timer.tick();game.tick();flushKeys();last+=16666666;}
   game.render();c.drawBitmap(game.frame(),0,0,pixel);
   if(!Game.menuInicial.estaAberto()){
    boolean compact=Game.inventoryMenu.estaAberto()||Game.estudoMesa.estaAtivo();
    if(compact!=menu||map!=(Game.sceneManager.getCurrentScene() instanceof world.WorldMap)||buttons.isEmpty())layoutControls(compact);
    for(Button b:buttons){
     boolean down=held.containsValue(b.key);
     paint.setColor(down?0xffeeb956:0xb51c2230);paint.setStyle(Paint.Style.FILL);
     c.drawRoundRect(b.box,9,9,paint);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);
     paint.setColor(0xccebd8ac);c.drawRoundRect(b.box,9,9,paint);
     paint.setStyle(Paint.Style.FILL);paint.setColor(down?Color.BLACK:Color.WHITE);
     paint.setTextSize(b.label.length()==1?17:menu?10:12);
     c.drawText(b.label,b.box.centerX(),b.box.centerY()-(paint.ascent()+paint.descent())/2,paint);
    }
   }
   postInvalidateOnAnimation();
  }
  void release(int id){
   Integer k=held.remove(id);
   if(k!=null&&k>=0&&!held.containsValue(k))pendingUp.add(k);
  }
  void flushKeys(){
   for(int key:pendingUp)game.keyboard.comandoControle(key,false);
   pendingUp.clear();
  }
  void reset(){if(game==null)return;for(int id:new ArrayList<>(held.keySet()))release(id);flushKeys();if(pointer>=0)game.mouseReleased(-1,-1,1);pointer=-1;}
  public boolean onTouchEvent(MotionEvent e){
   if(game==null||scale<=0)return true;
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_CANCEL){reset();return true;}
   for(int i=0;i<e.getPointerCount();i++){
    if(action!=MotionEvent.ACTION_MOVE&&i!=e.getActionIndex())continue;
    int id=e.getPointerId(i),x=(int)((e.getX(i)-dx)/scale),y=(int)((e.getY(i)-dy)/scale);
    if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
     release(id);if(id==pointer){game.mouseReleased(x,y,1);pointer=-1;}continue;
    }
    boolean move=action==MotionEvent.ACTION_MOVE;
    if(Game.menuInicial.estaAberto()){
     if(!move&&x>=256&&x<384){
      int n=y>=108&&y<136?0:y>=136&&y<167?1:y>=204&&y<243?2:-1;
      if(n>=0)Game.menuInicial.toque(n);
     }
     continue;
    }
    if(move&&id==pointer){game.mouseDragged(x,y,1);continue;}
    if(move&&!held.containsKey(id))continue;
    int k=0;for(Button b:buttons)if(b.box.contains(x,y)){k=b.key;break;}
    if(move&&held.get(id)==k)continue;
    if(move)release(id);
    if(k==-2){held.put(id,k);}
    else if(k==VK_F5){if(!move)Game.saves.solicitarSalvar();}
    else if(k!=0){if(pendingUp.remove(k))game.keyboard.comandoControle(k,false);if(!held.containsValue(k))game.keyboard.comandoControle(k,true);held.put(id,k);}
    else if(!move&&pointer<0&&x>=0&&x<640&&y>=0&&y<360){pointer=id;game.mouseMoved(x,y,1);game.mousePressed(x,y,held.containsValue(-2)?3:1);}
   }
   return true;
  }
 }
}