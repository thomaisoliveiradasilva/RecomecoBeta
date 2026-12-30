package inventario;
import main.Game;import static items.TipoItem.*;
import items.*;
import world.*;

import java.awt.image.BufferedImage;
public class CapituloCheck {
 static void render(String nome,java.util.function.Consumer<java.awt.Graphics> render)throws Exception{
  var tela=new BufferedImage(640,360,2);
  var g=tela.createGraphics();render.accept(g);g.dispose();
  javax.imageio.ImageIO.write(tela,"png",new java.io.File("../build-check/"+nome+".png"));
 }
 static void pos(int x,int y){
  var p=Game.player;p.setX(x+p.getX()-(int)p.getHitbox().getCenterX());
  p.setY(y+p.getY()-(int)p.getHitbox().getMaxY());p.confirmarApoioPulo();
 }
 static void minerar(Scene s,boolean veio){
  var p=Game.player;
  for(int i=0;i<3;i++){
   Rota.tick(s,p);
   var pedra=(objetos.Pedra)s.getObjetosConstrucao().stream().filter(o -> o instanceof objetos.Pedra r && !r.estaQuebrando() && !r.estaDestruido() && (veio?r.getMinerio()==MINERIO_FERRO:r.getMinerio()==null)).findFirst().orElseThrow();
   for(int j=0;j<5;j++)assert pedra.receberGolpe(new ItemStack(PICARRETA,1));
   for(int j=0;j<85;j++){s.tick();Rota.tick(s,p);}
  }
 }
 public static void main(String[] args)throws Exception{
  Game.sprite=new graficos.Spritsheet("/res/Spritesheetudo1.0.png");
  var p=Game.player=new entidades.Player(40,100,16,32,Game.sprite.getSprite(112,64,16,32));
  var m=Game.inventoryMenuAtivo=Game.inventoryMenu=new InventoryMenu();
  var b=m.getHotbar();p.setHotbar(b);var inv=m.getInventory();
  var sm=Game.sceneManager=new SceneManager(p,b);
  Game.menuInicial.fechar();Game.construtor=new construcao.Construtor(p);Game.editorBau=new construcao.EditorBau(p);


  var c=inv.capitulo;c.iniciar();sm.iniciarNoAbrigo();
  sm.clarearPartida();assert sm.estaEmTransicao();
  var quadro=new BufferedImage(640,360,2);sm.renderTransicao(quadro.getGraphics());
  assert quadro.getRGB(300,150)==0xff000000;
  Thread.sleep(750);sm.tickTransicao();assert !sm.estaEmTransicao();
  var casa=sm.getCurrentScene();assert casa==sm.getBarraca();casa.tick();
  var diario=new MenuMissoes(inv);
  assert c.noPrologo() && !c.novidade() && diario.visiveis().length==0;
  var antes=new save.DadosSave();inv.salvarDados(antes);
  var copia=new Inventory();copia.carregarDados(antes);assert copia.capitulo.noPrologo();
  render("casa-inicio",g->{casa.render(g);Rota.render(g,casa,p);m.renderAvisoMissao(g);});
  render("sem-missao",g->diario.render(g,true,true));
  pos(205,270);assert casa.interagirPorta(p);
  for(int i=0;i<250 && sm.estaEmTransicao();i++){Thread.sleep(10);sm.tickTransicao();}
  assert sm.getCurrentScene()==sm.getSobAPonte();
  var ponte=sm.getSobAPonte();
  var clima=new CicloDiaNoite();
  for(int seed=0;seed<200&&!clima.estaChovendo();seed++)clima.restaurarCalendario(CicloDiaNoite.TICKS_POR_DIA/2,0,seed);
  assert clima.estaChovendo();
  pos(540,384);ponte.tick();
  render("ponte-chuva",g->{ponte.render(g);clima.renderChuva(g,ponte);});
  var chuva=new BufferedImage(640,360,2);clima.renderChuva(chuva.getGraphics(),ponte);
  int gotas=0;for(int y=170;y<325;y++)for(int x=270;x<370;x++)if(chuva.getRGB(x,y)!=chuva.getRGB(0,359))gotas++;
  assert gotas>0;
  for(int x:new int[]{15,1009}){pos(x,384);for(int i=0;i<24;i++)ponte.tick();assert p.getHitbox().getMaxY()<=385;}

  sm.trocarCenaAgora(SceneType.WORLD_MAP);sm.getWorldMap().tick();
  assert p.getX()>140 && p.getX()<190 && p.getY()>120:p.getHitbox();
  render("mapa-ponte",sm.getWorldMap()::render);
  sm.trocarCenaAgora(SceneType.VILAREJO);var vila=sm.getCurrentScene();vila.tick();Rota.tick(vila,p);
  assert Math.abs(p.getHitbox().getCenterX()-64)<2;
  render("entrada-esquerda",vila::render);
  pos(1566,300);vila.tick();assert Rota.interagir(vila,p);
  var nico=inv.jornada();assert nico.falando() && c.noPrologo();
  nico.avancarFala();for(int i=0;i<12;i++)vila.tick();render("nicolas-menu",vila::render);
  assert nico.opcoes().size()==6;
  nico.moverOpcao(3);nico.avancarFala();assert nico.opcoes().size()==4;
  nico.voltarPergunta();nico.avancarFala();nico.avancarFala();
  for(int i=0;i<3;i++){nico.avancarFala();assert !c.novidade() && diario.visiveis().length==0;}
  for(int i=0;i<12;i++)vila.tick();
  render("nico-inicio",vila::render);
  nico.avancarFala();assert !nico.falando() && c.etapa()==1 && c.novidade();
  assert Rota.interagir(vila,p);nico.avancarFala();nico.moverOpcao(1);nico.avancarFala();
  assert m.estaComLojaVovoAberta();Thread.sleep(200);render("nico-venda",m::render);m.alternar();
  pos(1400,300);vila.tick();
  assert inv.getEconomia().saldo()==0;
  for(int i=0;i<40;i++)assert inv.pilhaEntrega(i)==null;
  render("abertura",g->{vila.render(g);Rota.render(g,vila,p);});
  sm.trocarCenaAgora(SceneType.WORLD_MAP);
  var mapa=sm.getWorldMap();mapa.tick();
  assert p.getX()>220 && p.getY()>130;
  mapa.restaurarPosicaoSave(0,0);assert p.getX()>220 && p.getY()>130;
  render("mapa-ok",g->{mapa.render(g);Rota.render(g,mapa,p);m.renderAvisoMissao(g);});
  assert diario.visiveis().length==1;
  m.alternarMissoes();m.receberTeclaMissoes(68);m.receberTeclaMissoes(83);Thread.sleep(160);render("missoes",m::render);m.alternarMissoes();assert !c.novidade();
  sm.trocarCenaAgora(SceneType.VILAREJO);
  pos(1080,300);vila.tick();assert Rota.interagir(vila,p);
  var j=inv.jornada();assert j.falando();
  j.avancarFala();assert j.falando() && j.letrasVisiveis()==j.resposta().length();
  for(int i=0;i<12;i++)vila.tick();
  render("fala-original",vila::render);j.avancarFala();assert !j.falando();
  pos(1445,300);vila.solicitarColeta();for(int i=0;i<100;i++)vila.tick();
  assert inv.contarMaterial(LATINHA)==0 && !vila.temItemColetavel(p);
  assert Rota.interagir(vila,p);j.avancarFala();render("carroca-nico",vila::render);j.fechar();
  assert b.capacidade()==1;var grade=inv.getCursor().getMochila();pos(1400,300);
  sm.trocarCenaAgora(SceneType.PIER);var pier=sm.getCurrentScene();Rota.tick(pier,p);pier.tick();
  pos(188,285);
  for(int i=0;i<8 && pier.temItemColetavel(p);i++){pier.solicitarColeta();for(int t=0;t<90;t++)pier.tick();}
  assert Rota.interagir(pier,p) && Rota.conversaExterna(pier):p.getHitbox()+" "+pier.temItemColetavel(p)+" "+c.tempo;
  j.avancarFala();for(int i=0;i<15;i++)j.atualizarFala();
  render("fala-pier",g->{pier.render(g);Rota.render(g,pier,p);});
  j.avancarFala();assert !j.falando();
  pos(253,285);pier.solicitarColeta();for(int i=0;i<100;i++)pier.tick();
  render("cais",g->{pier.render(g);Rota.render(g,pier,p);});
  assert inv.contarMaterial(GARRAFA_VIDRO)>0;
  assert save.DadosSave.tipoItemSalvo("SUCATA")==LATINHA;
  sm.trocarCenaAgora(SceneType.WORLD_MAP);mapa.tick();
  assert p.getX()>25 && p.getX()<150 && p.getY()>20:p.getX()+","+p.getY();
  sm.trocarCenaAgora(SceneType.PIER);
  for(int i=0;i<30;i++)grade.setItem(i,null);
  sm.trocarCenaAgora(SceneType.VILAREJO);vila.tick();
  render("inicio",g->{vila.render(g);Rota.render(g,vila,p);});
  assert !sm.changeScene(SceneType.FLORESTA_DA_MONTANHA);
  for(var t:new TipoItem[]{LATINHA,GARRAFA_VIDRO}){
    int n=t==LATINHA?5:3;
    grade.setItem(0,new ItemStack(t,n));
    for(int k=0;k<n;k++)inv.venderSlot(0,1,true);
  }
  assert !c.oferta(MACHADO);
  var original=new save.DadosSave();inv.salvarDados(original);
  pos(1566,300);c.tempo=0;assert Rota.interagir(vila,p);nico.avancarFala();nico.moverOpcao(5);nico.avancarFala();
  assert m.estaComLojaVovoAberta();Thread.sleep(180);render("mochila-compra",m::render);
  m.receberTeclaLojaVovo(74);m.alternar();assert inv.contarMaterial(MOCHILA)==1 && inv.getEconomia().saldo()==21;
  m.alternar();inv.getCursor().selecionarSlot(InventoryArea.MOCHILA,0,0);
  Thread.sleep(180);render("mochila-uso",m::render);
  assert m.usarMochila() && !m.usarMochila() && b.capacidade()==2;
  assert b.receberColeta(PEDRA) && b.getItem(1).getTipo()==PEDRA;
  m.alternar();var ampliado=new save.DadosSave();inv.salvarDados(ampliado);copia.carregarDados(ampliado);
  assert copia.getHotbar().capacidade()==2 && copia.contarMaterial(PEDRA)==1;
  inv.carregarDados(original);assert b.capacidade()==1;
  assert sm.negociarCarroca(true).contains("alugada") && sm.temAluguel();
  assert sm.negociarCarroca(false).contains("devolvida") && !sm.temAluguel();
  var antigo=new save.DadosSave();inv.salvarDados(antigo);
  antigo.inteiro("abertura.0",1);antigo.inteiro("economia.moedas",21);
  var migrado=new Inventory();migrado.carregarDados(antigo);
  assert migrado.capitulo.etapa()==2 && migrado.getEconomia().saldo()==31;
  migrado.salvarDados(antigo);migrado.carregarDados(antigo);
  assert migrado.getEconomia().saldo()==31;
  var cheio=new Inventory();
  var d2=new save.DadosSave();inv.salvarDados(d2);cheio.carregarDados(d2);
  for(int i=0;i<30;i++)assert cheio.getHotbar().receberPremio(new ItemStack(PEDRA,1));
  assert cheio.comprarNaLoja(MACHADO).destino()==null && cheio.getEconomia().saldo()==31 && cheio.capitulo.etapa()==2;
  assert diario.visiveis().length==2;
  assert c.etapa()==2 && inv.getEconomia().saldo()==31;
  sm.trocarCenaAgora(SceneType.VILAREJO);pos(1566,300);c.tempo=0;
  assert Rota.interagir(vila,p);nico.avancarFala();nico.moverOpcao(2);nico.avancarFala();
  assert m.estaComLojaVovoAberta();Thread.sleep(200);render("nico-aluguel",m::render);m.alternar();
  assert Rota.interagir(vila,p);nico.avancarFala();nico.moverOpcao(4);nico.avancarFala();
  assert m.estaComLojaVovoAberta();
  m.receberTeclaLojaVovo(74);m.alternar();
  assert inv.contarMaterial(MACHADO)==1;
  inv.vender(MACHADO,1);assert inv.contarMaterial(MACHADO)==1;
  assert inv.getEconomia().saldo()==7;
  sm.trocarCenaAgora(SceneType.FLORESTA_DO_RIO);var rio=sm.getCurrentScene();rio.tick();
  render("rio",g->{rio.render(g);Rota.render(g,rio,p);});
  sm.trocarCenaAgora(SceneType.WORLD_MAP);mapa.tick();
  assert p.getX()>300 && p.getY()>100:p.getX()+","+p.getY();
  sm.trocarCenaAgora(SceneType.FLORESTA_DO_RIO);
  sm.trocarCenaAgora(SceneType.VILAREJO);pos(608,300);c.tempo=0;
  assert Rota.interagir(vila,p);j.avancarFala();assert j.opcoes().size()==4;
  render("menu-madeira",vila::render);
  j.moverOpcao(1);j.avancarFala();assert j.opcoes().size()==5;j.voltarPergunta();j.avancarFala();
  j.moverOpcao(2);j.avancarFala();assert m.estaComLojaVovoAberta();
  var machado=grade.getItem(0);grade.setItem(0,new ItemStack(MADEIRA,1));int dinheiro=inv.getEconomia().saldo();
  m.receberTeclaLojaVovo(85);assert grade.getItem(0)==null && inv.getEconomia().saldo()==dinheiro+2;
  inv.getEconomia().debitar(2);grade.setItem(0,machado);m.alternar();
  var l=vila.encontrarLongarinaTocada(new java.awt.Rectangle(660,160,250,180));
  assert l!=null;
  assert vila.guardarCargaEmColocacao(l,objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(680,300));
  sm.trocarCenaAgora(SceneType.FLORESTA_DO_RIO);
  b.setItem(0,grade.getItem(0));grade.setItem(0,null);
  assert !c.golpeNaArvore(true,500,300);
  assert c.golpeNaArvore(false,500,300) && b.getItem(0)==null;
  var quebrado=new save.DadosSave();inv.salvarDados(quebrado);inv.carregarDados(quebrado);
  assert c.cabecaNoChao();pos(500,300);rio.tick();render("cabeca-rio",rio::render);assert Rota.interagir(rio,p);assert c.prioridade().equals("Bento");
  render("conserto",g->diario.render(g,true,true));
  var mundo=new save.DadosSave();sm.salvarMundo(mundo);sm.prepararRestauracaoMundo(mundo).run();
  assert c.etapa()==4 && c.bloqueada(MACHADO) && inv.getEconomia().saldo()==22;
  for(String n:new String[]{"Bento","Nico","Barqueiro","Caixa baixa","Nico","Bento"})assert c.agir(n):n;
  assert c.etapa()==7 && inv.getEconomia().saldo()==10;
  assert b.getItem(0).getTipo()==MACHADO;
  sm.trocarCenaAgora(SceneType.VILAREJO);
  l=vila.encontrarLongarinaTocada(new java.awt.Rectangle(660,160,250,180));
  for(int i=0;i<2;i++)assert vila.guardarCargaEmColocacao(l,objetos.arvores.ArvoreQuadrada.criarTroncoCarregavel(680,300));
  assert inv.getEconomia().saldo()==30;
  c.agir("Marceneiro");c.entregar();c.entregar();c.agir("Bancada");c.agir("Passarela");
  assert c.etapa()==9;
  pos(1760,300);rio.tick();render("ponte",rio::render);
  c.agir("Rochas");assert inv.comprarNaLoja(PICARRETA).destino()!=null;
  sm.trocarCenaAgora(SceneType.FLORESTA_DA_MONTANHA);var serra=sm.getCurrentScene();
  minerar(serra,false);
  assert c.etapa()==10 && inv.getEconomia().saldo()==8;
  c.agir("Nico");c.agir("Bento");assert c.etapa()==11 && inv.getEconomia().saldo()==0;
  minerar(serra,true);
  for(String n:new String[]{"Fissura","Alquimista","Cristal","Bancada","Fissura","Mago"})assert c.agir(n):n;
  assert c.etapa()==14;
  sm.trocarCenaAgora(SceneType.VILAREJO);pos(3808,140);vila.tick();c.tempo=150;
  render("selos",g->{vila.render(g);Rota.render(g,vila,p);});
  pos(1120,300);vila.tick();render("oficina",vila::render);
  m.alternar();inv.getCursor().voltarParaCategorias(InventoryCategory.PROFISSOES);m.confirmar();
  assert m.teclaProfissao(85);
  render("aba",m::render);m.soltarVenda();m.alternar();
  var prof=c.profissoes;prof.foco=true;prof.tecla(85);for(int i=0;i<9;i++)prof.tick(inv.getExperiencia());
  var d=new save.DadosSave();inv.salvarDados(d);var rec=new Inventory();rec.carregarDados(d);
  assert rec.capitulo.etapa()==14;
  var pr=rec.capitulo.profissoes;pr.foco=true;pr.tecla(85);for(int i=0;i<11;i++)pr.tick(rec.getExperiencia());
  assert pr.nivel(0)==2;
  render("prof",g->prof.render(g,inv.getExperiencia()));
  render("diario",g->new MenuMissoes(inv).render(g,true,true));
  c.agir("Marceneiro");c.ver(Capitulo.Marco.PLATAFORMA);c.agir("Marceneiro");
  grade.setItem(22,new ItemStack(MADEIRA,2));c.agir("Bancada");c.agir("Marceneiro");c.agir("Caixote alto");c.agir("Mirante");
  assert c.tem(Capitulo.Marco.BAU_ALTO) && c.tem(Capitulo.Marco.MIRANTE);
  c.agir("Gema");c.agir("Flor");c.agir("Alquimista");assert c.tem(Capitulo.Marco.ESSENCIA);
  for(int i=0;i<3;i++)c.entregar();
  assert inv.getEconomia().saldo()==15;
  grade.setItem(23,new ItemStack(MINERIO_FERRO,2));c.agir("Reforçar");assert c.tem(Capitulo.Marco.MACHADO_FORTE);
  assert inv.getEconomia().saldo()==5;
  b.setItem(0,new ItemStack(MACHADO,1));c.agir("Raiz");assert c.tem(Capitulo.Marco.RAIZ);
  b.setItem(0,null);
  for(int i=0;i<200;i++)c.impacto(MACHADO);assert c.bloqueada(MACHADO);
  c.agir("Bento");assert !c.bloqueada(MACHADO);
  if(Boolean.getBoolean("teste.save.isolado")){
    Game.saves.solicitarSalvar();Game.saves.processarSolicitacao();
    assert Game.saves.temSaveValido() && Game.saves.continuar();
    assert Game.inventoryMenuAtivo.getInventory().capitulo.etapa()==14;
  }
  System.out.println("P01-P13 OK, saldo 0 em P10, favores, save e XP OK");System.exit(0);
 }
}