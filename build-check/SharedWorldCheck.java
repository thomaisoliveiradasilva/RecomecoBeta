import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.List;
import construcao.Escada;
import engine.GameLoop;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import inventario.ItemStack;
import items.ColetorItens;
import items.TipoItem;
import main.Game;
import objetos.*;
import world.*;

public class SharedWorldCheck {
    private static int checks;
    private static void check(boolean result, String message) {
        checks++;
        if (!result) throw new AssertionError(message);
    }
    private static Object field(Object target, Class<?> type, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }
    private static void active(Scene scene) throws Exception {
        Field current = SceneManager.class.getDeclaredField("currentScene");
        current.setAccessible(true);
        current.set(Game.sceneManager, scene);
    }
    private static double feet(Player player) {
        Rectangle body = player.getHitbox();
        return player.y + body.y - player.getY() + body.height;
    }
    private static Escada ladder(Scene scene, int x, int y) throws Exception {
        Escada ladder = new Escada(x,y);
        Field materials = Escada.class.getDeclaredField("materiaisRecebidos");
        materials.setAccessible(true);
        materials.setInt(ladder, Escada.MATERIAL_NECESSARIO);
        scene.adicionarEscada(ladder);
        return ladder;
    }
    private static void action(Scene scene, Player player) {
        player.setAction(true);
        scene.tick();
        player.setAction(false);
        scene.tick();
    }
    private static void verifyScene(String name) throws Exception {
        Player p = new Player(220,100,16,32,Game.sprite.getSprite(0,0,16,32));
        Game.player = p;
        Hotbar hotbar = new Hotbar();
        Game.sceneManager = new SceneManager(p,hotbar);
        SceneRecursos scene = (SceneRecursos) field(Game.sceneManager,SceneManager.class,name);
        active(scene);
        check(scene.getClass().getMethod("tick").getDeclaringClass() == SceneRecursos.class,
                name+": atualização compartilhada");
        int ground = scene.plataformas.get(0).getY();
        p.setY(ground-64);
        scene.tick();
        p.setPuloPressionado(true);
        double start = p.y;
        scene.tick();
        check(p.y < start && p.vy < 0,name+": pulo normal");
        p.setPuloPressionado(false);
        for(int i=0;i<150;i++) scene.tick();
        check(feet(p)==ground,name+": aterrissagem");
        Escada ladder = ladder(scene,220,ground-Escada.ALTURA);
        p.setX(220); p.setY(ground-64); p.vy=0;
        action(scene,p);
        check(p.getEscadaNoOmbro()==ladder,name+": pega escada");
        scene.tick();
        p.setPuloPressionado(true);
        start=p.y;
        scene.tick();
        check(p.y < start && p.vy < 0,name+": pula com escada");
        p.setPuloPressionado(false);
        for(int i=0;i<150;i++) scene.tick();
        action(scene,p);
        check(!p.estaCarregandoEscada(),name+": recoloca escada");
        p.setX(ladder.getX()); p.setY(ground-64); p.vy=0;
        p.setUp(true);
        for(int i=0;i<20;i++) scene.tick();
        check(p.estaNaEscada() && feet(p)<ground,name+": sobe escada");
        p.setUp(false);
        double stopped=p.y;
        for(int i=0;i<10;i++) scene.tick();
        check(p.y==stopped,name+": permanece na escada");
        p.setUp(true);
        for(int i=0;i<80;i++) scene.tick();
        p.setUp(false); scene.tick();
        check(feet(p)==ladder.getY() && !p.estaNaEscada(),name+": apoio no topo");
        p.setDown(true);
        for(int i=0;i<90;i++) scene.tick();
        p.setDown(false); scene.tick();
        check(feet(p)==ground,name+": desce ao chão");
        if(scene instanceof Pier pier) {
            int bridgeX=pier.ponte.getX(), bridgeY=pier.ponte.getY();
            int boatX=pier.barco.getX(), boatY=pier.barco.getY();
            for(int i=0;i<120;i++) scene.tick();
            check(pier.ponte.getX()==bridgeX && pier.ponte.getY()==bridgeY,"Ponte fixa");
            check(pier.barco.getX()==boatX && pier.barco.getY()==boatY,"Barco fixo");
            p.setX(550); p.setY(ground-64);
            check(pier.estaPisandoNaPonte(p),"Som da ponte preservado");
        }
        scene.objetos.clear();
        p.setX(50);p.setY(ground-64);p.vy=0;
        Game.construtor=new construcao.Construtor(p);
        @SuppressWarnings("unchecked")
        List<construcao.Bau> chests=(List<construcao.Bau>)field(scene,Scene.class,"baus");
        int previous=chests.size();
        check(Game.construtor.iniciar(scene,0),name+": inicia construção");
        Game.construtor.tick();
        check(Game.construtor.localLivre(),name+": prévia válida");
        Game.construtor.confirmar();Game.construtor.tick();
        check(chests.size()==previous+1 && Game.construtor.estaPosicionando(),name+": construção contínua");
        Game.construtor.confirmar();Game.construtor.tick();
        check(chests.size()==previous+1,name+": impede sobreposição do projeto");
        for(int i=0;i<construcao.Bau.LARGURA+8;i++) Game.construtor.mover(1,0);
        Game.construtor.tick();Game.construtor.confirmar();Game.construtor.tick();
        check(chests.size()==previous+2,name+": segundo projeto independente");
        Game.construtor.cancelar();Game.construtor.tick();
        check(!Game.construtor.estaPosicionando(),name+": cancela construção");
        System.out.println("OK: "+name+" (pulo, transporte, subida, descida e apoio)");
    }
    private static void verifyForestDrops() throws Exception {
        Player p=new Player(220,231,16,32,null); Game.player=p;
        Hotbar h=new Hotbar(); Game.sceneManager=new SceneManager(p,h);
        ForestBambu forest=(ForestBambu)field(Game.sceneManager,SceneManager.class,"forestBambu");
        active(forest);
        ColetorItens collector=(ColetorItens)field(forest,Scene.class,"coletorItens");
        @SuppressWarnings("unchecked")
        List<items.ItemColetavel> items=(List<items.ItemColetavel>)field(collector,ColetorItens.class,"itens");
        for(Class<?> target:new Class<?>[]{Bambu.class,Caixa.class}) {
            Objeto object=forest.objetos.stream().filter(target::isInstance).findFirst().orElseThrow();
            int before=items.size();
            ItemStack axe=new ItemStack(TipoItem.MACHADO,1);
            for(int i=0;i<5;i++) object.receberGolpe(axe);
            for(int i=0;i<60;i++) forest.tick();
            int expected=target==Bambu.class?10:5;
            check(!forest.objetos.contains(object),"Remove "+target.getSimpleName());
            check(items.size()==before+expected,"Recursos corretos: "+target.getSimpleName());
            for(int i=0;i<10;i++) forest.tick();
            check(items.size()==before+expected,"Sem duplicar recursos");
        }
        for(Class<?> target:new Class<?>[]{Balde.class,Caixa.class}) {
            Objeto object=target==Balde.class
                    ? new Balde(244,263,16,16,Game.sprite.getSprite(112,176,16,16))
                    : new Caixa(244,263,16,16,Game.sprite.getSprite(16,416,16,16));
            forest.objetos.clear(); forest.objetos.add(object); items.clear();
            p.setX(220);p.setY(231);p.vy=0;p.direcaoAtual=p.direita;
            sceneReset(p);
            action(forest,p);
            check(p.objetoSegurando==object,"Pega "+target.getSimpleName());
            for(int i=0;i<60;i++) forest.tick();
            check(p.segurando,"Carrega "+target.getSimpleName());
            action(forest,p);
            for(int i=0;i<60;i++) forest.tick();
            check(!p.segurando,"Solta "+target.getSimpleName());
        }
    }
    private static void sceneReset(Player p) {
        p.setAction(false);p.setUp(false);p.setDown(false);p.setPuloPressionado(false);
    }
    private static void verifyLoop() throws Exception {
        java.util.concurrent.atomic.AtomicInteger ticks=new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger renders=new java.util.concurrent.atomic.AtomicInteger();
        GameLoop loop=new GameLoop(ticks::incrementAndGet,renders::incrementAndGet);
        loop.stop();loop.start();loop.start();
        Thread.sleep(350);
        loop.stop();
        int count=ticks.get();
        check(count>=5 && count<=40,"Loop 60 Hz sem duplicação: "+count);
        Thread.sleep(40);
        check(ticks.get()==count,"Stop encerra a atualização");
        check(renders.get()>0 && renders.get()<=count,"Renderiza somente após atualizar");
        loop.start();Thread.sleep(80);loop.stop();
        check(ticks.get()>count,"Reinício do motor");
        GameLoop[] self=new GameLoop[1];
        java.util.concurrent.CountDownLatch stopped=new java.util.concurrent.CountDownLatch(1);
        self[0]=new GameLoop(()->{self[0].stop();stopped.countDown();},()->{});
        self[0].start();
        check(stopped.await(2,java.util.concurrent.TimeUnit.SECONDS),"Stop dentro do tick sem deadlock");
        self[0].stop();
    }
    public static void main(String[] args) throws Exception {
        Game.sprite=new Spritsheet("/res/Spritesheetudo1.0.png");
        audios.Audio.definirPausado(true);
        try {
            for(String name:new String[]{"praiaPequena","praiaCoqueiral","pontaDePedra","forestBambu","pier"})
                verifyScene(name);
            verifyForestDrops();
            verifyLoop();
            System.out.println("PASS: "+checks+" verificações de regras compartilhadas e motor.");
        } finally { audios.Audio.fechar(); }
    }
}
