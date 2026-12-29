package inventario;

import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.concurrent.ConcurrentLinkedQueue;


public final class MenuEntrega {
    private static final Image FUNDO=new graficos.Spritsheet("/res/menus/entrega-lenhador.png").getSprite(0,0,560,336);
    private final JornadaLenhador jornada;
    private final Inventory inv;

    private final ConcurrentLinkedQueue<Runnable> comandos=new ConcurrentLinkedQueue<>();
    private int foco, origem=-1;
    private final long abertura=System.nanoTime();
    private String aviso="";

    private final PedidosBento bento;
    public boolean doBento(){return bento!=null;}
    private int linhas(){return doBento()?bento.atual().materiais().size():jornada.linhas();}
    private int meta(int i){return doBento()?bento.material(i).meta():jornada.atual().meta;}
    private int entregue(int i){return doBento()?bento.entregues[i]:jornada.entregue(i);}
    private items.TipoItem item(int i){return doBento()?bento.material(i).tipo():jornada.item(i);}
    private boolean troncos(){return !doBento() && jornada.atual().troncos();}

    MenuEntrega(JornadaLenhador j,Inventory inv){this(j,inv,null);}
    MenuEntrega(JornadaLenhador j,Inventory inv,PedidosBento bento){
        this.bento=bento;
        jornada=j; this.inv=inv;
        audios.Audio.tocarConfirmar();
        foco=primeiro();
    }
    private int destino(int slot){
        if(slot==30 || troncos())return -1;
        var p=inv.pilhaEntrega(slot);
        for(int i=0;p!=null && i<linhas();i++)
            if(p.getTipo()==item(i) && entregue(i)<meta(i))return 40+i;
        return -1;
    }
    private int primeiro(){
        for(int i=0;i<40;i++)if(destino(i)>=0)return i;
        return 40;
    }
    public void tick(){
        while(jornada.menu()==this){
            var acao=comandos.poll();
            if(acao==null)break;
            acao.run();
        }
    }
    private Rectangle area(int i){
        if(i<30)return new Rectangle(37+i%5*27,40+i/5*27,26,26);
        if(i<40)return new Rectangle(34+(i-30)*31,224,29,29);
        return new Rectangle(305,45+(i-40)*39,31,31);
    }
    public void clicar(int x,int y){
        comandos.add(()->{
            for(int i=0;i<40+linhas();i++)
                if(area(i).contains(x-MenuMissoes.x(),y-MenuMissoes.y())){int anterior=foco; foco=i; if(i<40) confirmar(); if(anterior!=i || foco!=i)audios.Audio.tocarDirecional(); return;}
        });
    }
    public void tecla(int k){
        comandos.add(()->{
            int antes=foco;
            switch(k){
                case KeyEvent.VK_K,KeyEvent.VK_ESCAPE -> {if(origem<0)jornada.fechar();else {foco=origem;origem=-1;}}
                case KeyEvent.VK_J -> confirmar();
                case KeyEvent.VK_ENTER -> { if(foco<40) confirmar(); }
                case KeyEvent.VK_A,KeyEvent.VK_LEFT -> foco=foco>=40?4+(foco-40)*5:Math.max(0,foco-1);
                case KeyEvent.VK_D,KeyEvent.VK_RIGHT -> {if(foco<40)foco=foco<30 && foco%5==4?40: foco+1;}
                case KeyEvent.VK_W,KeyEvent.VK_UP -> foco=foco>=40?Math.max(40,foco-1):foco>=30?25+(foco-30)/2:Math.max(0,foco-5);
                case KeyEvent.VK_S,KeyEvent.VK_DOWN -> foco=foco>=40?Math.min(39+linhas(),foco+1):foco<30?foco+5:foco;
            }
            if(antes!=foco)audios.Audio.tocarDirecional();
        });
    }
    private void confirmar(){
        aviso="";
        if(foco<40){
            int alvo=destino(foco);
            if(origem>=0){aviso="Coloque o item no espaço ao lado do pedido ou volte com K.";return;}
            if(alvo<0){aviso="Escolha um material que falta no pedido.";return;}
            origem=foco; foco=alvo; return;
        }
        int linha=foco-40;
        if(entregue(linha)==meta(linha)){
            for(int i=0;i<linhas();i++)if(entregue(i)<meta(i)){
                aviso="Esse espaço já está completo.";return;
            }
        }else{
            if(troncos()){
                aviso="Leve os troncos até a longarina e pressione J.";return;
            }else if(origem<0 || destino(origem)!=foco){
                aviso="Escolha primeiro o item correspondente na mochila ou na barra.";return;
            }
        }
        if(doBento()){
            int pago=bento.entregar(inv,linha,origem);
            if(pago>0){
                jornada.fechar();
                jornada.iniciarConversa("Bento • Ferreiro","Recebi tudo! Aqui estão suas "+pago+" moedas.");
                return;
            }
        }else jornada.entregar(linha,origem);
        origem=-1;
        if(jornada.menu()==this)foco=primeiro();
    }
    public void render(Graphics g){
        var d=g.create();
        try{
            d.setColor(new Color(0,0,0,110));d.fillRect(0,0,640,360);
            MenuMissoes.animar(d,abertura);
            d.translate(MenuMissoes.x(),MenuMissoes.y());
            d.drawImage(FUNDO,0,0,null);
            d.setFont(new Font("SansSerif",Font.BOLD,11));
            d.setColor(MenuMissoes.OURO);
            d.drawString("Mochila",82,37); d.drawString("Entrega",250,37);
            var m=jornada.atual();
            for(int i=0;i<40;i++){
                var p=inv.pilhaEntrega(i);
                if(p==null || i==origem)continue;
                var r=area(i);
                MenuMissoes.desenharImagem(d,p.getIcone(),r.x+2,r.y+1,r.width-4,r.height-6);
                if(p.getQuantidade()>1)graficos.NumerosPixel.desenharQuantidade(d,p.getQuantidade(),r.x+r.width-1,r.y+r.height-1);
            }
            for(int i=0;i<linhas();i++){
                var r=area(40+i);
                var t=item(i);
                var icone=troncos()?MenuSerraCircular.TRONCO_GRANDE:t.getSprite();
                int n=entregue(i);
                d.setColor(MenuMissoes.TINTA);
                d.fillRect(208,r.y,95,31);
                d.fillRect(r.x,r.y,31,31);
                d.setColor(new Color(0x93544b));
                d.fillRect(210,r.y+2,91,27);
                d.setColor(n==meta(i)?new Color(51,108,68):new Color(0x693f39));
                d.fillRect(r.x+2,r.y+2,27,27);
                MenuMissoes.desenharImagem(d,icone,211,r.y+3,24,24);
                d.setColor(Color.WHITE);
                String nome=troncos()?"TRONCO":t.getNome().replace("GARRAFA DE ","").replace("CAIXA DE ","");
                d.setFont(d.getFont().deriveFont(9f));
                nome=nome.replace("MINÉRIO DE ","");
                if(d.getFontMetrics().stringWidth(nome)>63)nome=nome.split(" ")[0];
                d.drawString(nome,237,r.y+12);
                d.drawString(n+" / "+meta(i),237,r.y+24);
                if(n>0)MenuMissoes.desenharImagem(d,icone,r.x+3,r.y+3,25,25);
            }
            var r=area(foco);
            if(origem>=0){
                var pilha=inv.pilhaEntrega(origem);
                if(pilha!=null){
                    d.setColor(new Color(255,224,108,80)); d.fillRect(r.x,r.y,r.width,r.height);
                    MenuMissoes.desenharImagem(d,pilha.getIcone(),r.x+r.width+5,r.y+(r.height-24)/2,24,24);
                    graficos.NumerosPixel.desenharQuantidade(d,pilha.getQuantidade(),r.x+r.width+30,r.y+28);
                }
            }
            d.setColor(Color.YELLOW);d.drawRect(r.x,r.y,r.width-1,r.height-1);
            d.drawRect(r.x+1,r.y+1,r.width-3,r.height-3);
            d.setColor(MenuMissoes.TINTA);
            if(doBento()){
                var p=bento.atual();
                d.drawString("Bento • Ferreiro",401,38);
                d.drawString("Pedido "+(bento.etapa+1)+" de "+PedidosBento.LISTA.size(),401,65);
                d.drawString(p.nome(),401,86);
                d.drawString("Pagamento",401,135);
                d.drawString(p.pagamento()+" moedas",401,153);
                TeclasMenu.linha(d,"J  Selecionar / entregar",401,239);
                TeclasMenu.linha(d,"K  Voltar",401,255);
                d.drawString(aviso.isEmpty()?"Pode entregar aos poucos. O pagamento sai ao completar o pedido.":aviso,13,306);
                return;
            }
            d.drawString("Velho lenhador",401,38);
            d.setFont(d.getFont().deriveFont(9f));
            d.drawString("Opa, você me trouxe algo?",401,59);
            d.setFont(d.getFont().deriveFont(11f));
            d.drawString("Pedido "+jornada.numero()+" de "+jornada.total(),401,94);
            d.drawString(m.titulo,401,111);
            d.drawString("Recompensa",401,143);
            MenuMissoes.desenharImagem(d,m.recompensa().getIcone(),445,151,38,38);
            d.setFont(d.getFont().deriveFont(10f));d.drawString(m.premio,401,205);
            if(m.pagamento()>0)d.drawString("+"+m.pagamento()+" moedas",401,220);
            TeclasMenu.linha(d,"J  Selecionar / entregar",401,239);
            TeclasMenu.linha(d,"K  Voltar",401,255);
            String dica=m==Missao.LIMPEZA?jornada.dicaLimpeza():m.dica;
            d.drawString(input.Dicas.texto(aviso.isEmpty()?dica:aviso),13,306);
            TeclasMenu.linha(d,troncos()?"K para fechar. Use J na longarina do lenhador.":origem<0?
                "Escolha uma pilha na mochila ou na barra.":"Confirme no espaço correspondente para entregar.",13,322);
        }finally{d.dispose();}
    }
}
