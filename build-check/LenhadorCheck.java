package inventario;
import main.Game;
import world.*;
import save.*;
import items.TipoItem;
import java.awt.image.BufferedImage;
import java.io.File;
public class LenhadorCheck {
 static Inventory inv;
 static void foto(String nome,java.util.function.Consumer<java.awt.Graphics> render) throws Exception {
  var tela=new BufferedImage(640,360,2);
  var g=tela.createGraphics();render.accept(g);g.dispose();
  javax.imageio.ImageIO.write(tela,"png",new File("build-check/verifyLenhador/"+nome+".png"));
 }
 static void posicionar(entidades.Player p,int x){
   p.setX(x+p.getX()-(int)p.getHitbox().getCenterX());
   p.setY(300+p.getY()-(int)p.getHitbox().getMaxY());
 }
 static void premio(Scene vila,entidades.Player p)throws Exception{
   var j=inv.jornada();
   assert j.premioPendente();
   if(j.falando()){
    for(int i=0;i<200;i++)vila.tick();
    assert j.resposta().startsWith("Muito obrigado!");
    assert j.letrasVisiveis()==j.resposta().length();
    j.avancarFala();assert j.resposta().contains("recompensa");
    foto("obrigado",vila::render);
    assert vila.falarComLenhador(p);vila.tick();
    assert !j.falando();
   }
   var pedido=j.atual();
   for(int i=0;i<60;i++)vila.tick();
   var save=new DadosSave();
   vila.salvarEstadoMundo(save,"v");inv.salvarDados(save);
   var ctx=new ContextoMundo();vila.prepararEstadoMundo(save,"v",ctx).run();ctx.resolver();inv.carregarDados(save);
   vila.tick();
   posicionar(p,564);vila.tick();
   foto("chao"+j.numero(),vila::render);
   assert vila.temItemColetavel(p):pedido;
   vila.solicitarColeta();
   for(int t=0;t<65 && !p.celebrandoPremio();t++)vila.tick();
   assert p.celebrandoPremio():pedido;
   for(int i=0;i<20;i++)vila.tick();
   foto("premio"+pedido.ordinal(),vila::render);
   assert !j.premioPendente();
   assert !vila.temItemColetavel(p);
   if(pedido.ferramenta!=null && pedido.ferramenta.ehEquipamentoForjavel())assert java.util.stream.IntStream.range(0,30).mapToObj(inv::pilhaEntrega).anyMatch(a->a!=null && a.getTipo()==pedido.ferramenta && a.getNivelFerramenta()==2);
   for(int i=0;i<100;i++)vila.tick();
   assert p.celebrandoPremio();p.iniciarIdleAoEntrar();
   if(pedido==Missao.LIMPEZA){
    for(int i=0;i<210;i++)vila.tick();
    assert j.falando() && j.resposta().contains("machado");
    foto("dicaMachado",vila::render);
    assert vila.falarComLenhador(p);vila.tick();assert !j.falando();
   }
   posicionar(p,768);
 }
 static void entrega(Scene vila,entidades.Player p) throws Exception {
   posicionar(p,608);
   assert vila.falarComLenhador(p);vila.tick();
   var j=inv.jornada();
   if(j.falando()){
    foto("balao1",vila::render);
    for(int i=0;i<4;i++)vila.tick();
    foto("balao2",vila::render);
    for(int i=0;i<30;i++)vila.tick();
    assert j.letrasVisiveis()>0 && j.letrasVisiveis()<j.resposta().length();
    foto("fala",vila::render);
    assert vila.falarComLenhador(p);vila.tick();
   }
   if(j.opcoes().size()==2) {
     for(int i=0;i<240;i++)vila.tick();
     foto("aceitar",vila::render);
     j.clicarOpcao(370,212);vila.tick();
     assert !j.falando() && !j.temPedido() && j.menu()==null;
     j.conversar();j.avancarFala();
     for(int i=0;i<12;i++)vila.tick();
     j.clicarOpcao(265,212);vila.tick();
     assert j.temPedido();
   }
   assert j.menu()!=null;
   Thread.sleep(150);foto("livro"+j.numero(),j.menu()::render);
   for(int i=0;i<j.linhas() && j.menu()!=null;i++){
     var menu=j.menu();
     if(j.atual()==Missao.LIMPEZA){
        int slot=31;
        while(slot<40 && (inv.pilhaEntrega(slot)==null || inv.pilhaEntrega(slot).getTipo()!=j.item(i)))slot++;
        assert slot<40;
        menu.clicar(80+(slot-30)*31,245);
        menu.clicar(360,65+39*((i+1)%4));
        vila.tick(); assert inv.pilhaEntrega(slot)!=null;
        menu.clicar(360,65+39*i);
     }else{
        if(!j.atual().troncos())menu.tecla(74);
        menu.tecla(74);
     }
     vila.tick();
   }
   if(j.menu()!=null){j.menu().tecla(75);vila.tick();}
 }
 static void lerProjeto(Missao livro) throws Exception {
  var m=Game.inventoryMenuAtivo;
  var j=inv.jornada();
  int id=livro.projetoPrincipal();
  assert !j.liberou(id):livro;
  assert j.livroPendente()==livro;
  m.alternar();
  assert m.clicarAbas(142,15);
  Game.estudoMesa.tick();
  if(id==0)foto("leitura",m::render);
  Game.estudoMesa.receberTecla(85);
   Game.estudoMesa.tick();assert !j.liberou(id);
   java.awt.Rectangle slot=null;
   for(int i=1;i<10;i++){
    var it=m.getHotbar().getItem(i);
    if(it!=null && it.projeto()==livro)slot=InventoryMenu.slotHotbarInventario(i);
   }
   for(int i=0;i<30;i++){
    var it=inv.getCursor().getMochila().getItem(i);
    if(it!=null && it.projeto()==livro)slot=InventoryMenu.slotMochilaInventario(i);
   }
   assert slot!=null:livro;
   Game.estudoMesa.clicar(40+slot.x+10,12+slot.y+10);
   assert m.temItemNoCursor();
   Game.estudoMesa.clicar(256,117);
   assert inv.getLivroEstudoPortatil()!=null;
   assert inv.getLivroEstudoPortatil().projeto()==livro;
   if(id==0){
    foto("encaixe",m::render);
    var salvando=new DadosSave();inv.salvarDados(salvando);
    var copia=new Inventory();copia.carregarDados(salvando);
    assert copia.contarMaterial(TipoItem.PROJETO_LENHADOR)==1;
    assert !copia.jornada().liberou(id);
   }
   Game.estudoMesa.receberTecla(85);
  for(int t=0;t<90;t++){
   Game.estudoMesa.tick();
   if(t==9 && id==0)foto("luzLivro",m::render);
   if(!Game.estudoMesa.estaAtivo())m.atualizarFabricacao();
  }
  assert inv.getCategoriaAtual()==InventoryCategory.CONTRUIR:inv.getCategoriaAtual();
  assert !j.liberou(id);
  if(id==0)foto("cometa",m::render);
   for(int t=0;t<36;t++)m.atualizarFabricacao();
   if(id==0)foto("vibracao",m::render);
  for(int t=0;t<40;t++)m.atualizarFabricacao();
  assert j.liberou(id):livro;
  if(id==0)foto("liberado",m::render);
   for(int t=0;t<38;t++)m.atualizarFabricacao();
   assert inv.getCategoriaAtual()==InventoryCategory.ESTUDOS;
   for(int t=0;t<50;t++) {
     Game.estudoMesa.tick();
     if(t==16 && id==0)foto("volta",m::render);
   }
   assert inv.getExperiencia().estudoItemConcluido(TipoItem.PROJETO_LENHADOR);
   if(id==0){
     foto("estante",m::render);
     for(int tecla:new int[]{39,39,40,40}) Game.estudoMesa.receberTecla(tecla);
     foto("ultimoLivro",m::render);
     Game.estudoMesa.receberTecla(75);
     Game.estudoMesa.clicar(343,58);
     foto("abaEstudar",m::render);
   }
   Game.estudoMesa.sairDaAbaInventario();
  m.alternar();
 }
 static void vazio() {
  for(int i=0;i<10;i++)assert inv.getHotbar().getItem(i)==null;
  for(var t:TipoItem.values()) assert inv.contarMaterial(t)==0:t;
  for(int i=0;i<=21;i++)assert !inv.jornada().liberou(i);
 }
 public static void main(String[] args) throws Exception {
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var m=Game.inventoryMenuAtivo=Game.inventoryMenu=new InventoryMenu();
  inv=m.getInventory();
  var barra=m.getHotbar(); p.setHotbar(barra);
  var cenas=Game.sceneManager=new SceneManager(p,barra);
  if(args.length>0 && args[0].equals("extras")){
    Game.menuInicial.fechar();Game.construtor=new construcao.Construtor(p);Game.editorBau=new construcao.EditorBau(p);
    var comp=new java.awt.Canvas();
    var k=new input.Keyboard(p,m);
    var xbox=new input.XboxController(comp,k);
    var apply=input.XboxController.class.getDeclaredMethod("applyState",boolean[].class,long.class);apply.setAccessible(true);
    boolean[] estado=new boolean[14];estado[13]=true;
    apply.invoke(xbox,estado,1000L);assert input.Dicas.xbox() && m.estaComMissoesAbertas();
    estado[13]=false;apply.invoke(xbox,estado,1010L);m.alternarMissoes();
    k.keyPressed(new java.awt.event.KeyEvent(comp,401,1020L,0,java.awt.event.KeyEvent.VK_F6,' '));
    assert !input.Dicas.xbox();estado[11]=true;apply.invoke(xbox,estado,1030L);
    assert input.Dicas.xbox() && input.Dicas.texto("J / A  K  U").equals("A  B  Y");
    var carro=new veiculos.Carroca(0,0);
    while(carro.temEspacoParaTronco()){assert carro.guardarTronco(objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(0,0));assert carro.getQuantidadeTroncos()<80;}
    cenas.getWorldMap().receberCarrocasViagem(java.util.List.of(carro));
    cenas.trocarCenaAgora(SceneType.VILAREJO);var vila=cenas.getCurrentScene();vila.tick();
    var j=inv.jornada();assert j.falando();
    for(int i=0;i<200;i++)vila.tick();foto("carrocaFala",g->{vila.render(g);barra.render(g);});
    j.avancarFala();j.avancarFala();assert j.opcoes().size()==4;
    for(int i=0;i<120;i++)vila.tick();foto("servicos",vila::render);
    j.avancarFala();j.avancarFala();assert j.servico()!=null;
    var salvo=new DadosSave();inv.salvarDados(salvo);inv.carregarDados(salvo);assert j.servico()!=null;
    barra.receberPilhaColetada(new ItemStack(TipoItem.LENHA,8));int saldo=inv.getEconomia().saldo();
    j.conversar();j.moverOpcao(2);j.avancarFala();assert inv.getEconomia().saldo()==saldo+60 && j.servico()==null;
    var outro=new Inventory().jornada();outro.chegadaComMadeira();outro.moverOpcao(1);outro.avancarFala();
    assert outro.resposta().contains("zangado");outro.avancarFala();outro.chegadaComMadeira();assert !outro.falando();
    System.out.println("OK controle e contratos");return;
  }
    if(args.length>0 && args[0].equals("fala")){
    Game.menuInicial.fechar();
    Game.construtor=new construcao.Construtor(p);
    Game.editorBau=new construcao.EditorBau(p);
    var k=new input.Keyboard(p,m);
    cenas.trocarCenaAgora(SceneType.VILAREJO);
    var vila=cenas.getCurrentScene();
    posicionar(p,608);vila.tick();
    var comp=new java.awt.Canvas();
    for(int i=0;i<2;i++){
        k.keyPressed(new java.awt.event.KeyEvent(comp,401,0,0,74,'j'));
        vila.tick();
        k.keyReleased(new java.awt.event.KeyEvent(comp,402,0,0,74,'j'));
        if(i==0){
            assert inv.jornada().falando();
            for(int n=0;n<30;n++)vila.tick();
            assert inv.jornada().letrasVisiveis()==11;
        }
    }
    assert inv.jornada().menu()!=null;
    inv.jornada().fechar();
    var esc=Game.class.getDeclaredField("escalaApresentacao");esc.setAccessible(true);
    for(int n=1;n<=4;n++){
        esc.setInt(null,n);
        var tela=new BufferedImage(640*n,360*n,1);
        var g=tela.createGraphics();g.scale(n,n);
        for(int x=566;x<620;x++){
            posicionar(p,x);vila.tick();vila.render(g);
            double pixel=vila.getZoom()*n;
            assert Math.abs(2*pixel-Math.round(2*pixel))<0.00001;
            double cx=vila.getCameraRenderX()*pixel;
            assert Math.abs(cx-Math.round(cx))<0.00001;
        }
        g.dispose();
    }
    System.out.println("OK tecla J e camera");return;
  }
  if(args.length>0 && args[0].equals("estudar")){
    cenas.trocarCenaAgora(SceneType.VILAREJO);
    barra.receberPilhaColetada(new ItemStack(TipoItem.PEDRA,3));
    assert InventoryMenu.descricaoConhecida(TipoItem.PEDRA).contains("???");
    m.alternarMochila();assert m.clicarAbas(142,15);
    var est=Game.estudoMesa;
    est.tick();est.clicar(343,58);
    foto("teclas",m::render);
    est.clicar(121,248);est.clicar(262,117);
    assert m.getPilhaEmEstudo()!=null;
    foto("antesEstudo",m::render);
    long antes=inv.getExperiencia().getTotal();
    est.receberTecla(85);
    for(int t=0;t<Experiencia.metaEstudoItem(TipoItem.PEDRA)+4;t++){est.tick();if(t==9)foto("luzEstudo",m::render);}
    assert !InventoryMenu.descricaoConhecida(TipoItem.PEDRA).isEmpty();
    assert inv.getExperiencia().getTotal()>antes;
    foto("estudado",m::render);
    System.out.println("OK estudo");return;
  }
  if(args.length>0 && args[0].equals("mapa")){
    Game.menuInicial.fechar();
    Game.construtor=new construcao.Construtor(p);
    Game.editorBau=new construcao.EditorBau(p);
    var k=new input.Keyboard(p,m);
    var press=input.Keyboard.class.getDeclaredMethod("processarPressionamento",int.class);
    press.setAccessible(true);
    inv.jornada().conversar();inv.jornada().fechar();
    foto("mapaM",g->{cenas.getCurrentScene().render(g);m.renderAvisoMissao(g);});
    press.invoke(k,77);assert m.estaComMissoesAbertas();foto("missoesM",m::render);
    press.invoke(k,77);assert !m.estaAberto();
    p.celebrarPremio(TipoItem.MACHADO.getSprite(),"Machado");
    for(int t=0;t<300;t++)p.avancarPremio();
    assert p.celebrandoPremio();
    press.invoke(k,65);assert !p.celebrandoPremio();
    var mapa=cenas.getCurrentScene();
    var centro=WorldMap.class.getDeclaredMethod("centroDosPesNaArte");centro.setAccessible(true);
    var area=WorldMap.class.getDeclaredMethod("getAreasEntradas");area.setAccessible(true);
    var areas=(java.awt.Rectangle[])area.invoke(mapa);
    var contato=WorldMap.class.getDeclaredMethod("getEntradaEmContato");contato.setAccessible(true);
    var agua=WorldMap.class.getDeclaredMethod("colideComAgua");agua.setAccessible(true);
    for(int i=0;i<areas.length;i++){
       if(i>0 && i<areas.length-PontoDesembarque.values().length)continue;
       boolean ok=false;
       for(int xx=areas[i].x;xx<areas[i].getMaxX() && !ok;xx++)for(int yy=areas[i].y;yy<areas[i].getMaxY();yy++){
           var pos=(java.awt.Point)centro.invoke(mapa);p.setX(p.getX()+xx+64-pos.x);p.setY(p.getY()+yy+64-pos.y);
           if(!(boolean)agua.invoke(mapa) && (int)contato.invoke(mapa)==i){ok=true;break;}
       }
       assert ok:i;
    }
        var inicio=(java.awt.Point)centro.invoke(mapa);
    p.setX(p.getX()+302-inicio.x);p.setY(p.getY()+166-inicio.y);
    p.up=true;for(int t=0;t<22;t++)mapa.tick();p.up=false;mapa.tick();
    assert !cenas.estaEmTransicao();
    foto("coniferas",mapa::render);
    p.setAction(true);mapa.tick();assert cenas.estaEmTransicao():centro.invoke(mapa);
    System.out.println("OK M e premio");return;
  }
  if(args.length>0 && args[0].equals("bambu")){
    cenas.trocarCenaAgora(SceneType.FOREST_BAMBU);
    var mata=cenas.getForestBambu();
    mata.tick();
    foto("bambu",mata::render);
    var b=ForestBambu.b1;
    var machado=new ItemStack(TipoItem.MACHADO,1);
    for(int t=0;t<10 && !b.estaQuebrando();t++)assert b.receberGolpe(machado);
    assert b.estaQuebrando() && !b.estaDestruido();
    for(int t=0;t<40;t++)mata.tick();
    var dados=new DadosSave();mata.salvarEstadoMundo(dados,"mata");
    var ctx=new ContextoMundo();mata.prepararEstadoMundo(dados,"mata",ctx).run();ctx.resolver();
    b=ForestBambu.b1;
    assert b.estaQuebrando();
    for(int t=40;t<125;t++){
      mata.tick();
      if(t==76 || t==90 || t==124)foto("bambu"+t,mata::render);
    }
    assert !mata.objetos.contains(b);
    System.out.println("OK bambu");return;
  }
  if(args.length>0 && args[0].equals("mata")){
    cenas.trocarCenaAgora(SceneType.FLORESTA);
    var mata=(Floresta)cenas.getCurrentScene();
    mata.tick();
    foto("mata",mata::render);
    assert mata.objetos.size()==3;
    var machado=new ItemStack(TipoItem.MACHADO,1);
    for(var a:mata.objetos) assert a.podeReceberGolpe(machado);
    var arv=(objetos.arvores.ArvoreQuadrada)mata.objetos.get(0);
    machado.setNivelFerramenta(2);
    var serrote=new ItemStack(TipoItem.SERROTE,1);
    var toco=new objetos.arvores.Toco(0,0,new java.awt.image.BufferedImage(17,16,2));
    for(int k=0;k<5;k++)assert toco.receberGolpe(serrote);
    assert toco.estaDestruido() && toco.recurso()==TipoItem.MADEIRA && !toco.receberGolpe(serrote);
    for(int k=0;k<80;k++)arv.receberGolpe(serrote);
    assert arv.getEstado()==objetos.arvores.ArvoreQuadrada.Estado.EM_PE;
    for(int i=0;i<10;i++){ assert arv.getEstado()==objetos.arvores.ArvoreQuadrada.Estado.EM_PE; assert arv.receberGolpe(machado); }
    var pedra=new objetos.Pedra(100,100,objetos.Pedra.Veio.FERRO);
    var marreta=new ItemStack(TipoItem.MARRETA,1);marreta.setNivelFerramenta(2);
    assert !pedra.receberGolpe(machado);
    for(int i=0;i<5;i++){assert !pedra.estaQuebrando();assert pedra.receberGolpe(marreta);}
    assert pedra.estaQuebrando();
    for(int i=0;i<180;i++) mata.tick();
    assert arv.getEstado()==objetos.arvores.ArvoreQuadrada.Estado.NO_CHAO:arv.getEstado();
    for(int k=0;k<8;k++)arv.receberGolpe(serrote);
    assert arv.getMadeirasExtraidas()>0;
    var dados=new DadosSave();mata.salvarEstadoMundo(dados,"mata");
    var ctx=new ContextoMundo();mata.prepararEstadoMundo(dados,"mata",ctx).run();ctx.resolver();
    assert mata.objetos.stream().filter(a->a instanceof objetos.arvores.ArvoreQuadrada b && b.getEstado()==objetos.arvores.ArvoreQuadrada.Estado.EM_PE).count()==2;
    System.out.println("OK mata");return;
  }
  vazio();
  cenas.trocarCenaAgora(SceneType.VILAREJO);
  cenas.getCurrentScene().tick();
  assert !cenas.getCurrentScene().sobrePisoDeMadeira(p);
  assert !cenas.getBeach().sobrePisoDeMadeira(p);
  audios.Audio.tocarPassoNaGrama();
  if(args.length>0 && args[0].equals("grama")){System.out.println("OK grama");return;}
  foto("inicio",cenas.getCurrentScene()::render);
  if(args.length>0 && args[0].equals("livro")){
   assert p.getHitbox().getCenterX()==64;
   var troca=SceneManager.class.getDeclaredMethod("trocarCenaAgora",SceneType.class,boolean.class);
   troca.setAccessible(true);
   cenas.trocarCenaAgora(SceneType.WORLD_MAP);
   troca.invoke(cenas,SceneType.VILAREJO,true);
   assert p.getHitbox().getCenterX()==64;
   cenas.getCurrentScene().tick();
   var j=inv.jornada();
   var save=new DadosSave();inv.salvarDados(save);
   save.inteiro("lenhador.etapa",3);
   save.inteiro("lenhador.entregue.0",20);
   inv.carregarDados(save);
   premio(cenas.getCurrentScene(),p);
   inv.salvarDados(save);inv.carregarDados(save);
   lerProjeto(Missao.BAU);
   inv.salvarDados(save);inv.carregarDados(save);
   assert j.liberou(0) && j.livroPendente()==null;
   System.out.println("OK entrada, livro, desbloqueio e save");return;
  }
  if(args.length>0 && args[0].equals("xp")){
   var rua=cenas.getCurrentScene();
   assert p.getHitbox().getCenterX()==64;
   long antes=inv.getExperiencia().getTotal();
   for(int t=0;t<600;t++){rua.tick();cenas.atualizarMaquinasDoMundo();}
   assert antes==inv.getExperiencia().getTotal();
   var f=new construcao.Fornalha(100,100);
   for(String campo:new String[]{"pedrasRecebidas","golpesRecebidos"}){
    var v=f.getClass().getDeclaredField(campo);v.setAccessible(true);v.setInt(f,campo.startsWith("p")?f.getQuantidadeFaltante(TipoItem.PEDRA):5);
   }
   assert f.estaPronta();
   f.abastecerDoCursor(1,new ItemStack(TipoItem.CARVAO,2),false);
   f.abastecerDoCursor(2,new ItemStack(TipoItem.MINERIO_FERRO,2*construcao.Fornalha.custoProduto(0)),false);assert f.acender();
   for(int t=0;t<30000;t++) f.tick();
   assert f.getSaida(0)==2;
   assert inv.getExperiencia().getTotal()==antes;
   assert f.recolherProdutos(barra)==2;
   assert inv.getExperiencia().getTotal()==antes+8;
   posicionar(p,446);rua.tick();
   assert rua.interagirPorta(p);
   for(int t=0;t<200 && cenas.estaEmTransicao();t++){Thread.sleep(12);cenas.tickTransicao();}
   assert cenas.getCurrentScene() instanceof CasaInterior;
   cenas.getCurrentScene().tick();
   foto("casa",cenas.getCurrentScene()::render);
   assert cenas.getCurrentScene().interagirPorta(p);
   for(int t=0;t<200 && cenas.estaEmTransicao();t++){Thread.sleep(12);cenas.tickTransicao();}
   assert cenas.getCurrentScene()==rua;
   assert barra.receberPremio(new ItemStack(TipoItem.MACHADO,1));
   assert barra.receberPremio(new ItemStack(TipoItem.PICARRETA,1));
   var dados=new DadosSave();inv.salvarDados(dados);inv.carregarDados(dados);
   assert inv.pilhaEntrega(1).ferramentaNova();
   m.alternarMochila();
   for(int t=0;t<180;t++){
    m.atualizarFabricacao();
    if(t==19)foto("luz",m::render);
    if(t==48)foto("brilho",m::render);
   }
   assert !inv.pilhaEntrega(1).ferramentaNova();
   var a=InventoryMenu.slotMochilaInventario(0);var b=InventoryMenu.slotHotbarInventario(0);
   assert m.clicarItensDaMochila(a.x+44,a.y+16);
   assert m.temItemNoCursor();
   assert m.clicarItensDaMochila(b.x+44,b.y+16);
   assert barra.getItem(0)!=null && barra.getItem(0).getTipo()==TipoItem.MACHADO;
   assert m.clicarItensDaMochila(b.x+44,b.y+16);
   assert m.clicarItensDaMochila(361,61);
   assert inv.getCursor().getLateral().getItem(0).getTipo()==TipoItem.MACHADO;
   assert m.clicarItensDaMochila(361,61);
   assert m.clicarItensDaMochila(a.x+44,a.y+16);
   assert inv.pilhaEntrega(0).getTipo()==TipoItem.MACHADO;
   System.out.println("OK xp vila ferramentas");return;
  }
  foto("primeira",g->new MenuMissoes(inv).render(g,true,true));
  if(args.length>0 && args[0].equals("troncos")){
   var vila=cenas.getCurrentScene();
   var j=inv.jornada();
   assert !vila.falarComLenhador(p);
   assert vila.getLarguraCenario()==2400;
   posicionar(p,1260);foto("loja",vila::render);
   posicionar(p,2250);foto("fimVila",vila::render);
   posicionar(p,608);
   var campo=Scene.class.getDeclaredField("coletorItens");campo.setAccessible(true);
   var coletor=(items.ColetorItens)campo.get(vila);
   coletor.adicionar(new items.ItemColetavel(596,270,TipoItem.PEDRA));
   vila.tick();
   assert vila.temItemColetavel(p);
   assert !vila.falarComLenhador(p);
   vila.solicitarColeta();
   for(int t=0;t<45;t++)vila.tick();
   assert inv.contarMaterial(TipoItem.PEDRA)==1;
   assert !vila.temItemColetavel(p);
   p.setLeft(true);
   int antes=p.getX();
   assert vila.falarComLenhador(p);
   for(int i=0;i<20;i++)vila.tick();
   assert j.falando() && antes==p.getX();
   j.fechar();
   var d=new DadosSave();inv.salvarDados(d);d.inteiro("lenhador.etapa",1);inv.carregarDados(d);
   for(int k=0;k<2;k++){
    cenas.trocarCenaAgora(SceneType.BEACHCOQUEIRAL);
    var praia=cenas.getCurrentScene();p.setX(70);
    var tronco=objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(40,285);
    praia.getObjetosConstrucao().add(tronco);
    assert p.iniciarPegarTronco(tronco);
    for(int t=0;t<50;t++)praia.tick();
    assert p.getQuantidadeTroncos()==1;
    p.setLeft(true);
    for(int t=0;t<200 && !cenas.estaEmTransicao();t++)praia.tick();
    assert cenas.estaEmTransicao():"borda "+p.getX();
    while(cenas.estaEmTransicao()){Thread.sleep(12);cenas.tickTransicao();}
    assert cenas.getCurrentScene()==cenas.getWorldMap();
    p.setLeft(false);p.setRight(true);
    for(int t=0;t<8;t++)cenas.getWorldMap().tick();
    p.setRight(false);
    assert p.getQuantidadeTroncos()==1;
    cenas.trocarCenaAgora(SceneType.VILAREJO);
    assert p.getQuantidadeTroncos()==1;
    assert vila.getObjetosConstrucao().contains(tronco);
    posicionar(p,768);vila.tick();
    assert !vila.falarComLenhador(p);
    assert j.entregue(0)==k;
    p.setAction(true);vila.tick();p.setAction(false);
    for(int t=0;t<32;t++)vila.tick();
    foto("deposito"+k,vila::render);
    assert !vila.getObjetosConstrucao().contains(tronco):"falha ao guardar "+p.getHitbox();
    assert p.getQuantidadeTroncos()==0;
    assert vila.getTroncosDisponiveisLongarinas()==0;
    var mundo=new DadosSave();vila.salvarEstadoMundo(mundo,"v");
    assert mundo.inteiro("v.longarinas.quantidade")==1;
    var ctx=new ContextoMundo();vila.prepararEstadoMundo(mundo,"v",ctx).run();ctx.resolver();
    assert vila.getObjetosConstrucao().stream().noneMatch(o->o instanceof objetos.arvores.ArvoreQuadrada);
   }
   premio(vila,p);
   assert j.atual()==Missao.SERRARIA;
   assert barra.getItem(0).getTipo()==TipoItem.SERROTE;
   System.out.println("OK dialogo, viagem, longarina, save e recompensa");return;
  }
  if(args.length>0 && args[0].equals("limpeza")){
   var d=new DadosSave();inv.salvarDados(d);
   d.logico("lenhador.apresentado",true);
   int[] antigo={140,101,100,99};
   for(int i=0;i<4;i++)d.inteiro("lenhador.entregue."+i,antigo[i]);
   inv.carregarDados(d);
   var j=inv.jornada();assert j.atual().meta==100;
   for(int i=0;i<4;i++)assert j.entregue(i)==Math.min(100,antigo[i]);
   assert !j.pronta(p);
   var tipo=JornadaLenhador.LIXO.get(3);
   barra.receberPilhaColetada(new ItemStack(tipo,5));
   assert j.pronta(p);
   var vila=cenas.getCurrentScene();
   posicionar(p,608);
   assert vila.falarComLenhador(p);vila.tick();
   if(j.falando()){vila.falarComLenhador(p);vila.tick();}
   j.menu().tecla(74);j.menu().tecla(74);vila.tick();
   assert inv.contarMaterial(tipo)==4;
   premio(vila,p);
   assert barra.getItem(0)==null && inv.pilhaEntrega(0).getTipo()==TipoItem.MACHADO;
   assert j.atual()==Missao.TRONCOS;
   System.out.println("OK meta, migracao, excedente e machado");return;
  }
  var prop=new java.util.Properties();
  try(var in=new java.io.FileInputStream("build-check/mundo.antes-lenhador-e5cfcac3-c1d5-4793-9a25-db21721c3968.backup")){prop.load(in);}
  var antigo=new DadosSave(prop);
  inv.carregarDados(antigo);vazio();
  cenas.prepararRestauracaoMundo(antigo).run();
  System.out.println("OK migracao");
  var locais=new java.util.LinkedHashMap<String,Scene>();
  for(var t:new SceneType[]{SceneType.BEACHCOQUEIRAL,SceneType.BEACHPEQUENA,SceneType.PIER,SceneType.PONTADEPEDRA}){
   cenas.trocarCenaAgora(t);locais.put(t.name(),cenas.getCurrentScene());
  }
  var cais=SceneManager.class.getDeclaredMethod("getCais",PontoDesembarque.class);cais.setAccessible(true);
  for(var t:PontoDesembarque.values())locais.put(t.name(),(Scene)cais.invoke(cenas,t));
  for(var scene:locais.keySet()){
   var praia=locais.get(scene);
   foto(scene,praia::render);
   var d=new DadosSave();praia.salvarEstadoMundo(d,"c");
   var ctx=new ContextoMundo();
   praia.prepararEstadoMundo(d,"c",ctx).run();ctx.resolver();
   var s=new DadosSave();praia.salvarEstadoMundo(s,"c");
   boolean marTestado=false;
   var soma=new java.util.EnumMap<TipoItem,Integer>(TipoItem.class);
   for(int i=0;i<s.inteiro("c.itens.quantidade");i++){
    var k="c.itens."+i;
    var item=s.item(k+".pilha");
    if(item==null||!JornadaLenhador.LIXO.contains(item.getTipo()))continue;
    soma.merge(item.getTipo(),item.getQuantidade(),Integer::sum);
    int x=(int)s.decimal(k+".x")+item.getSpriteColetavel().getWidth();
    int y=s.inteiro(k+".costaY")+item.getSpriteColetavel().getHeight()*2;
    boolean boia=s.logico(k+".boia");
    boolean agua=boia||y>390;
    if(scene.equals("PIER") && boia && !marTestado){
     var constr=ConvesNoMar.class.getDeclaredConstructors()[0];constr.setAccessible(true);
     var mar=(ConvesNoMar)constr.newInstance(p,barra,null,cenas.getBeach().barco);
     x-=(int)s.decimal(k+".x")<1130?780:450;
     p.setX(x+p.getX()-(int)p.getHitbox().getCenterX());
     p.setY(364-(int)p.getHitbox().getMaxY()+p.getY());p.vy=0;
     for(int t=0;t<6;t++)mar.tick();
     assert mar.temItemColetavel(p): x+" "+p.getHitbox()+" "+mar.jogadorEstaNaAgua();
     int anterior=inv.contarMaterial(item.getTipo());
     mar.solicitarColeta();mar.tick();
     assert inv.contarMaterial(item.getTipo())==anterior+item.getQuantidade();
     marTestado=true;
     continue;
    }
    p.setX(x+p.getX()-(int)p.getHitbox().getCenterX());
    p.setY((agua?370:praia instanceof CaisDeDesembarque?280:praia instanceof PontaDePedra?295:285)-(int)p.getHitbox().getMaxY()+p.getY());
    p.vy=0; p.confirmarApoioPulo();
    p.up=boia;p.down=agua&&!boia;
    for(int t=0;t<(agua?155:2);t++)praia.tick();
    p.up=p.down=false;
    if(agua&&!boia && scene.equals("PIER"))foto("mergulho",praia::render);
    if(!praia.temItemColetavel(p))System.out.println("fora "+x+" "+y+" "+p.getHitbox());
    praia.solicitarColeta();
    for(int t=0;t<36;t++)praia.tick();
   }
   for(var tipo:JornadaLenhador.LIXO)assert soma.get(tipo)==(scene.equals("VILAREJO")?104:praia instanceof CaisDeDesembarque?4:praia instanceof PontaDePedra?12:36):soma;
   if(scene.equals("BEACHCOQUEIRAL")){
    cenas.trocarCenaAgora(SceneType.VILAREJO);
    var npc=cenas.getCurrentScene();npc.tick();
    entrega(npc,p);
    var parcial=new DadosSave();inv.salvarDados(parcial);inv.carregarDados(parcial);
    for(int i=0;i<4;i++)assert inv.jornada().entregue(i)==36;
    vazio();
   }
   System.out.println(scene+" "+JornadaLenhador.LIXO.stream().map(inv::contarMaterial).toList());
  }
  cenas.trocarCenaAgora(SceneType.VILAREJO);
  var vila=cenas.getCurrentScene(); vila.tick();
  foto("praca",vila::render);
  foto("quadro",g->new MenuMissoes(inv).render(g,true,true));
  entrega(vila,p);
  premio(vila,p);
  var d=new DadosSave();inv.salvarDados(d); inv.carregarDados(d);
  assert barra.getItem(0)==null && inv.pilhaEntrega(0).getTipo()==TipoItem.MACHADO;
  foto("ganhou",vila::render);
  for(var pedido:Missao.values()){
   if(pedido==Missao.LIMPEZA)continue;
   assert inv.jornada().atual()==pedido:pedido;
   var oferta=inv.jornada();assert !oferta.temPedido();oferta.conversar();assert oferta.opcoes().size()==2;oferta.avancarFala();assert oferta.temPedido();oferta.fechar();
   if(pedido==Missao.TRONCOS){
    posicionar(p,583);vila.tick();
    foto("pergunta",g->{vila.render(g);barra.render(g);});
    assert vila.falarComLenhador(p);vila.tick();
    assert inv.jornada().falando();
    for(int n=0;n<70;n++)vila.tick();
    foto("retorno",g->{vila.render(g);barra.render(g);});
    for(int n=0;n<600;n++)vila.tick();
    assert inv.jornada().falando() && inv.jornada().menu()==null;
    var j=inv.jornada();
    assert j.opcoes().size()==3;
    j.clicarOpcao(320,196);vila.tick();
    assert j.opcoes().get(0).nome().equals("MACHADO");
    assert j.opcoes().stream().noneMatch(o->o.nome().equals("SERROTE"));
    for(int t=0;t<80;t++)vila.tick();
    foto("perguntas",vila::render);
    j.moverVertical(1);assert j.selecionada()==2;j.moverVertical(-1);assert j.selecionada()==0;
    j.clicarOpcao(200,183);vila.tick();
    assert j.resposta().contains("machadadas");
    j.voltarPergunta();assert j.opcoes().size()>3;j.voltarPergunta();j.moverOpcao(-1);
    assert j.opcoes().size()==3;
    j.moverOpcao(-1);j.avancarFala(); assert !j.falando() && j.menu()==null;
    assert vila.falarComLenhador(p);vila.tick();
    assert vila.falarComLenhador(p);vila.tick();
    assert inv.jornada().menu()!=null;
    foto("entregaTronco",inv.jornada().menu()::render);
    inv.jornada().fechar();
    foto("missaoTronco",g->new MenuMissoes(inv).render(g,true,true));
    posicionar(p,768);vila.tick();
    foto("barraVila",g->{vila.render(g);barra.render(g);Game.cicloDiaNoite.renderRelogio(g);});
    barra.abrirSeletorEquipamentos();
    Thread.sleep(300);
    foto("espacoVila",g->{vila.render(g);barra.render(g);Game.cicloDiaNoite.renderRelogio(g);barra.renderSeletorEquipamentos(g,320,259,315);});
    barra.fecharSeletorEquipamentos(false);
   }
   if(pedido.troncos()) {
    for(int k=0;k<pedido.meta;k++){
     var tronco=objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(p.getX(),300);
     vila.getObjetosConstrucao().add(tronco);
     assert p.iniciarPegarTronco(tronco);
     for(int t=0;t<50;t++)vila.tick();
     assert p.getQuantidadeTroncos()==1;
     p.setAction(true);vila.tick();p.setAction(false);
     for(int t=0;t<30;t++)vila.tick();
     assert !vila.getObjetosConstrucao().contains(tronco):pedido+" "+k+" "+p.getHitbox()+" "+tronco.getHitbox()+" "+p.getQuantidadeTroncos();
    }
   } else {
    assert barra.receberPilhaColetada(new ItemStack(pedido.material,pedido.meta))==pedido.meta;
    entrega(vila,p);
   }
   premio(vila,p);
   if(pedido==Missao.FOGO){
       vila.tick();var j=inv.jornada();assert j.falando();j.avancarFala();assert j.lareira()==1;
       assert !j.acenderCasa(2);
       var impacto=Scene.class.getDeclaredMethod("processarImpactoConstrucao",ItemStack.class,entidades.Player.class);impacto.setAccessible(true);
       var tick=Scene.class.getDeclaredMethod("tickConstrucoes");tick.setAccessible(true);
       for(String local:new String[]{"casaLenhador","casaFarol"}){
           var campo=SceneManager.class.getDeclaredField(local);campo.setAccessible(true);var sala=(Scene)campo.get(cenas);
           int x=local.equals("casaLenhador")?222:266;int piso=x==222?384:322;
           p.setX(x-p.getOrigemFagulha().x+p.getX());p.setY(piso-30-p.getOrigemFagulha().y+p.getY());
           impacto.invoke(sala,new ItemStack(TipoItem.PEDERNEIRA,1),p);tick.invoke(sala);
           foto("fogo"+local,sala::render);
       }
       assert j.lareira()==3;posicionar(p,768);vila.tick();
   }
   if(pedido.ferramenta==null)lerProjeto(pedido);
   var save=new DadosSave();inv.salvarDados(save);inv.carregarDados(save);
  }
  assert inv.jornada().atual()==null;
  for(int i=0;i<=21;i++)assert inv.jornada().liberou(i);
  var fim=inv.jornada();vila.tick();assert fim.falando();fim.avancarFala();fim.avancarFala();assert fim.agenda();fim.avancarFala();
  foto("agenda",g->new MenuMissoes(inv).render(g,true,true));
  System.out.println("OK campanha");
 }
}
