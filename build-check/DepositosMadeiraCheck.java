import construcao.Longarina;
import entidades.Player;
import graficos.Spritsheet;
import inventario.Hotbar;
import items.TipoItem;
import main.Game;
import objetos.*;
import objetos.arvores.ArvoreQuadrada;
import save.*;
import veiculos.Carroca;
import world.*;

public class DepositosMadeiraCheck extends CargaOmbroCheck {
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        Game.player = jogador();
        Game.sceneManager = new SceneManager(Game.player, new Hotbar());
        for (TipoItem tipo : new TipoItem[]{TipoItem.TABUA, TipoItem.LINHA, TipoItem.COLUNA}) {
            Longarina l = Longarina.criarProntaParaTeste(300,200);
            Carroca c = new Carroca(300,200);
            Player p = jogador();
            PecaMadeira peca = new PecaMadeira(0,0,tipo);
            pegar(p,peca);
            check(p.guardarCargaNaLongarina(l)==peca,"Depósito perdeu peça do ombro");
            check(!p.transportaObjeto(peca) && l.getQuantidadeCargas()==1,"Duplicou transferência");
            check(l.entregarCarga(p)==peca,"Longarina não entregou corte"); animar(p,25);
            check(p.guardarCargaNaCarroca(c)==peca,"Carroça não recebeu corte");
            check(c.getQuantidadeCargas()==1 && c.getQuantidadeTroncos()==0,"Contagem incorreta");
            check(c.entregarCarga(p)==peca,"Carroça não devolveu corte"); animar(p,25);
            check(p.transportaObjeto(peca) && c.getQuantidadeCargas()==0,"Retirada duplicou/perdeu corte");
        }
        Longarina l = Longarina.criarProntaParaTeste(300,200);
        Carroca c = new Carroca(300,200);
        for (int i=0;i<28;i++) check(l.guardarCarga(new PecaMadeira(0,0,TipoItem.LINHA)),"Capacidade longarina");
        check(!l.guardarCarga(new PecaMadeira(0,0,TipoItem.COLUNA)),"Excedeu longarina");
        for (int i=0;i<12;i++) check(c.guardarCarga(new PecaMadeira(0,0,TipoItem.TABUA)),"Capacidade carroça");
        check(!c.guardarCarga(new PecaMadeira(0,0,TipoItem.TABUA)),"Excedeu carroça");
        check(!l.temTroncoParaCorte() && l.consumirTroncoParaCorte()==null,"Serra consumiu produto");
        Longarina m = Longarina.criarProntaParaTeste(300,200);
        ArvoreQuadrada bruto = ArvoreQuadrada.criarTroncoCarregavel(0,0);
        m.guardarTronco(bruto); m.guardarCarga(new PecaMadeira(0,0,TipoItem.COLUNA));
        check(m.getQuantidadeTroncos()==1 && m.consumirTroncoParaCorte()==bruto && m.getQuantidadeCargas()==1,"Consumo misto incorreto");
        DadosSave d = new DadosSave(); l.salvarEstado(d,"l"); c.salvarEstado(d,"c"); m.salvarEstado(d,"m");
        ContextoMundo ctx = new ContextoMundo(); Cena cena = new Cena(jogador(),new Hotbar());
        Longarina lr = new Longarina(0,0); Carroca cr = new Carroca(0,0); Longarina mr = new Longarina(0,0);
        lr.carregarEstado(d,"l",cena,ctx); cr.carregarEstado(d,"c",cena,ctx); mr.carregarEstado(d,"m",cena,ctx); ctx.resolver();
        check(lr.getQuantidadeCargas()==28 && cr.getQuantidadeCargas()==12,"Save perdeu cargas");
        check(((PecaMadeira)mr.entregarCarga(jogador())).getTipo()==TipoItem.COLUNA,"Save alterou tipo");
        Longarina antiga = Longarina.criarProntaParaTeste(300,200);
        antiga.guardarTronco(ArvoreQuadrada.criarTroncoCarregavel(0,0));
        antiga.salvarEstado(d,"antiga");
        Longarina antigaRestaurada = new Longarina(0,0);
        antigaRestaurada.carregarEstado(d,"antiga",cena,new ContextoMundo());
        check(antigaRestaurada.getQuantidadeTroncos()==1,"Save somente com troncos perdeu compatibilidade");
        Player cheio=jogador();
        for(int i=0;i<3;i++) pegar(cheio,new PecaMadeira(0,0,TipoItem.COLUNA));
        int antes=lr.getQuantidadeCargas();
        check(lr.entregarCarga(cheio)==null && lr.getQuantidadeCargas()==antes,"Retirada sem espaço perdeu carga");
        java.util.List<Objeto> pilha=new java.util.ArrayList<>();
        for(int i=0;i<7;i++) pilha.add(new PecaMadeira(0,0,i%2==0?TipoItem.COLUNA:TipoItem.TABUA));
        pilha.add(new PecaMadeira(0,0,TipoItem.LINHA));
        java.awt.Point acima=PilhaMadeira.posicao(pilha,7,7,12,0,160,200);
        for(int i=0;i<7;i++) check(acima.y+pilha.get(7).getHeight()<=PilhaMadeira.posicao(pilha,i,7,12,0,160,200).y,"Camadas mistas se sobrepõem");
        // Exercita a mesma entrada de transferência usada pelas cenas reais.
        java.lang.reflect.Method transferir = Scene.class.getDeclaredMethod("transferirTronco",Player.class,Objeto.class); transferir.setAccessible(true);
        Player p = jogador(); Cena s = new Cena(p,new Hotbar()); Longarina destino = Longarina.criarProntaParaTeste(300,200);
        PecaMadeira peca = new PecaMadeira(0,0,TipoItem.TABUA); pegar(p,peca);
        check((boolean)transferir.invoke(s,p,destino) && destino.getQuantidadeCargas()==1,"Interação real não depositou corte");
        transferir.invoke(s,p,destino); animar(p,25);
        check(p.transportaObjeto(peca) && destino.getQuantidadeCargas()==0,"Interação real não retirou corte");
        audios.Audio.fechar();
        System.out.println("OK: "+verificacoes+" verificações de depósitos de madeira");
    }
}
