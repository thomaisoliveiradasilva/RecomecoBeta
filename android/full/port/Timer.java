package port;
public class Timer {
 private static final java.util.Set<Timer> active=new java.util.HashSet<>();
 private int delay,first; private long next; private final java.util.function.Consumer<Object> action;
 public Timer(int ms,java.util.function.Consumer<Object> a){first=delay=ms;action=a;}
 public void restart(){next=android.os.SystemClock.uptimeMillis()+first;active.add(this);}
 public void stop(){active.remove(this);}
 public void setDelay(int ms){delay=ms;}
 public void setInitialDelay(int ms){first=ms;}
 public boolean isRunning(){return active.contains(this);}
 public static void tick(){long now=android.os.SystemClock.uptimeMillis();for(Timer t:active.toArray(new Timer[0]))if(now>=t.next){t.next=now+t.delay;t.action.accept(null);}}
}