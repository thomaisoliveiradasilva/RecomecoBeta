package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import audios.Audio;
import graficos.Spritsheet;
import main.Game;

final class MenuMissoes {
    static final int LARGURA = 560;
    static final int ALTURA = 336;
    static final Color TINTA = new Color(60, 40, 25);
    static final Color OURO = new Color(250, 217, 142);
    private static final long PERIODO_EXCLAMACAO = 800_000_000L;
    private static final BufferedImage EXCLAMACAO = new Spritsheet("/res/items/TODOS OS ITENS-.png")
            .getSprite(144, 96, 16, 16);
    static final BufferedImage FUNDO = Spritsheet.inventario()
            .getSprite(2304, 352, LARGURA, ALTURA);
    private static final BufferedImage ATALHO=new Spritsheet("/res/menus/missoes-atalho.png").getSprite(12,6,548,336);
    private long abertura;
    void abrir(){ abertura=System.nanoTime(); ferreiro=false; selecionada=0; }
    static void animar(Graphics g,long inicio) {
        if(inicio==0)return;
        long fase=(System.nanoTime()-inicio)/65000000L;
        if(fase>=2)return;
        var d=(java.awt.Graphics2D)g;
        double escala=fase==0?0.4:0.72;
        d.translate(Game.CANVASWIDTH*(1-escala)/2,Game.CANVASHEIGHT*(1-escala)/2);
        d.scale(escala,escala);
    }
    private final Inventory inventory;
    private int selecionada;
    private boolean ferreiro;
    private int linhas(){
        var j=inventory.jornada();
        return ferreiro?PedidosBento.LISTA.size():j.linhas();
    }
    private void trocarPagina(boolean nova){
        if(ferreiro==nova)return;
        ferreiro=nova;
        selecionada=nova?Math.min(inventory.jornada().bento.etapa,PedidosBento.LISTA.size()-1):0;
        Audio.tocarDirecional();
    }

    MenuMissoes(Inventory inventory) { this.inventory = inventory; }

    void receberTecla(int tecla) {
        int anterior = selecionada;
        switch (tecla) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> {trocarPagina(false);return;}
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> {trocarPagina(true);return;}
            case KeyEvent.VK_W, KeyEvent.VK_UP -> selecionada = Math.max(0, selecionada-1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> selecionada = Math.min(linhas()-1, selecionada+1);
        }
        if (anterior != selecionada) Audio.tocarDirecional();
    }

    double centroDaSelecao() { return slot(0).getCenterX(); }
    boolean estaNaPrimeiraLinha() { return selecionada == 0; }
    boolean clicar(int x, int y) {
        if(new Rectangle(x()+239,y()+202,115,19).contains(x,y)){trocarPagina(!ferreiro);return true;}
        for(int i=0;i<linhas();i++) {
            if (slot(i).contains(x,y)) { if(selecionada!=i)Audio.tocarDirecional(); selecionada=i; return true; }
        }
        return false;
    }

    static int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    static int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }

    private Rectangle slot(int indice) {
        return new Rectangle(x() + 35 + 171 * (indice / 5), y() + 34 + 33 * (indice % 5), 137, 32);
    }

    static void desenharFundo(Graphics g, String titulo) {
        desenharFundo(g, titulo, true);
    }

    private static void desenharFundo(Graphics g, String titulo, boolean escurecer) {
        if (escurecer) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
        }
        g.drawImage(FUNDO, x(), y(), null);
        g.setColor(TINTA);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.drawString(titulo, x() + 189 - g.getFontMetrics().stringWidth(titulo) / 2, y() + 215);
    }

    static void desenharSeta(Graphics g, int x, int y) {
        g.setColor(TINTA);
        g.fillPolygon(new int[] {x - 1, x + 8, x - 1}, new int[] {y - 6, y, y + 6}, 3);
        g.setColor(OURO);
        g.fillPolygon(new int[] {x, x + 6, x}, new int[] {y - 4, y, y + 4}, 3);
    }

    static void desenharExclamacao(Graphics g, int x, int y) {
        double fase = Math.floorMod(System.nanoTime(), PERIODO_EXCLAMACAO) / (double) PERIODO_EXCLAMACAO;
        int salto = (int) Math.round(2 * (1 - Math.cos(fase * 2 * Math.PI)));
        g.drawImage(EXCLAMACAO, x, y - salto, null);
    }

    static void desenharImagem(Graphics g, BufferedImage imagem, int x, int y, int largura, int altura) {
        double escala = Math.min(largura / (double) imagem.getWidth(), altura / (double) imagem.getHeight());
        if (escala >= 1) escala=Math.floor(escala);
        int w = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int h = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
        var icone=(java.awt.Graphics2D)g.create();
        try {
            if (escala<1) icone.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            icone.drawImage(imagem, x + (largura - w) / 2, y + (altura - h) / 2, w, h, null);
        } finally { icone.dispose(); }
    }

    private void tabelaBento(Graphics d,int painel){
        var b=inventory.jornada().bento;
        int escolha=Math.min(selecionada,PedidosBento.LISTA.size()-1);
        d.drawString("Bento • Ferreiro",painel,y()+31);
        d.setFont(d.getFont().deriveFont(10f));
        for(int i=0;i<PedidosBento.LISTA.size();i++){
            var pedido=PedidosBento.LISTA.get(i);
            var linha=slot(i);
            d.setColor(OURO);
            d.drawString(pedido.nome(),linha.x+6,linha.y+13);
            d.drawString(pedido.pagamento()+" moedas",linha.x+6,linha.y+25);
            if(i==escolha)graficos.SeletorAnimado.desenhar(d,linha,OURO);
            String estado=i<b.etapa?"Concluído":i>b.etapa?"Bloqueado":b.aceito?"Em andamento":"Disponível";
            d.drawString(estado,slot(i+5).x+7,linha.y+19);
        }
        var pedido=PedidosBento.LISTA.get(escolha);
        d.setColor(TINTA);
        d.drawString(pedido.nome(),painel,y()+57);
        for(int i=0;i<pedido.materiais().size();i++){
            var material=pedido.materiais().get(i);
            int qtd=escolha<b.etapa?material.meta():escolha==b.etapa?b.entregues[i]:0;
            int topo=y()+70+i*35;
            desenharImagem(d,material.tipo().getSprite(),painel,topo,21,21);
            d.drawString(material.tipo().getNome().replace("MINÉRIO DE ","")+"  "+qtd+"/"+material.meta(),painel+25,topo+15);
        }
        d.drawString("Pagamento  "+pedido.pagamento()+" moedas",painel,y()+227);
        d.drawString("Fale com Bento na bigorna para aceitar o pedido ou entregar materiais.",x()+14,y()+305);
    }

    void render(Graphics g, boolean janelaSeparada, boolean foco) {
        Graphics d = g.create();
        try {
            var jornada = inventory.jornada();
            var pedido = jornada.atual();
            if(janelaSeparada){
                d.setColor(new Color(0,0,0,150));
                d.fillRect(0,0,Game.CANVASWIDTH,Game.CANVASHEIGHT);
                animar(d,abertura);
                d.drawImage(ATALHO,x(),y(),null);
                d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,13));
                d.setColor(TINTA);
                d.drawString("Trabalhos da vila",x()+117,y()+216);
            } else desenharFundo(d,"Trabalhos da vila",false);
            d.setColor(TINTA);
            int painel = x()+400;
            for (int i=0;i<Hotbar.TOTAL_SLOTS;i++) {
                var pilha=inventory.getHotbar().getItem(i);
                if(pilha==null) continue;
                int px=x()+34+i*31;
                desenharImagem(d,pilha.getIcone(),px+3,y()+224,22,21);
                if(pilha.getQuantidade()>1) graficos.NumerosPixel.desenharQuantidade(d,pilha.getQuantidade(),px+27,y()+251);
            }
            d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,12));
            d.setFont(d.getFont().deriveFont(10f));
            d.drawString(ferreiro?"← Outros trabalhos":"Ferreiro →",x()+248,y()+215);
            d.setFont(d.getFont().deriveFont(12f));
            if(ferreiro){tabelaBento(d,painel);return;}
            d.drawString(jornada.procuraNico()?"Nico • Ferro-velho":"Velho lenhador",painel,y()+31);
            var extra=jornada.servico();
            if(extra!=null){
                d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,9));
                d.setColor(OURO);
                d.drawString("Serviço pago",slot(4).x+8,slot(4).y+13);
                d.drawString(extra.pagamento()+" moedas",slot(4).x+8,slot(4).y+25);
                d.drawString(extra.quantidade()+" × "+extra.item().getNome(),slot(9).x+4,slot(9).y+19);
                d.setColor(TINTA);
                d.setFont(d.getFont().deriveFont(11f));
            }
            if(jornada.agenda() || jornada.fogoAtivo()){
                boolean domingo=jornada.agenda();
                d.drawString("Missão principal",painel,y()+58);
                d.setFont(d.getFont().deriveFont(10f));
                d.setColor(OURO);
                d.drawString(domingo?"Casa do ferreiro":"Casa do lenhador",slot(0).x+8,slot(0).y+19);
                d.drawString(domingo?"Domingo · 10h":jornada.lareira()==1?"Acender lareira":"Concluído",slot(5).x+8,slot(5).y+19);
                if(!domingo){
                    d.drawString("Farol da vovó",slot(1).x+8,slot(1).y+19);
                    d.drawString(jornada.lareira()==2?"Acender lareira":"Em seguida",slot(6).x+8,slot(6).y+19);
                }
                d.setColor(TINTA);
                d.drawString(domingo?"Um velho amigo":"Duas lareiras",painel,y()+82);
                if(domingo && Game.cicloDiaNoite.getDiaSalvo()%7==6 && Game.cicloDiaNoite.getHora()>=10)
                    d.drawString("É hoje!",painel,y()+103);
                d.drawString(domingo?"Conheça o amigo do lenhador na casa do ferreiro.":"Equipe a pederneira e acenda as duas lareiras.",x()+14,y()+302);
                TeclasMenu.linha(d,domingo?"Vá no domingo de manhã, a partir das 10h.":"Segure U de frente para a lareira marcada no mapa.",x()+14,y()+320);
                return;
            }
            if (pedido == null) {
                d.drawString("Tudo entregue!",painel,y()+60);
                d.drawString("A vila agradece seu trabalho.",x()+15,y()+307);
                return;
            }
            if(jornada.faltaMachado()){
                d.drawString("Maré limpa!",painel,y()+65);
                d.drawString("+100 moedas",painel,y()+85);
                desenharImagem(d,items.TipoItem.MACHADO.getSprite(),painel+35,y()+100,52,52);
                d.drawString("Machado velho",painel,y()+174);
                d.drawString("50 moedas",painel,y()+194);
                d.drawString("Procure o lenhador na casa de telhado laranja.",x()+14,y()+302);
                return;
            }
            if (!jornada.temPedido()) {
                d.drawString("Sem missão ativa",painel,y()+60);
                d.drawString(jornada.procuraNico()?"Fale com Nico no ferro-velho, à esquerda da feira.":"Fale com o lenhador no Vilarejo para aceitar um pedido.",x()+15,y()+307);
                return;
            }
            selecionada=Math.min(selecionada,jornada.linhas()-1);
            d.drawString("Pedido "+jornada.numero()+" de "+jornada.total(),painel,y()+52);
            d.drawString(pedido.titulo,painel,y()+70);
            for(int i=0;i<jornada.linhas();i++) {
                var nome=pedido.troncos() ? "Tronco grande" : jornada.item(i).getNome();
                var icone=pedido.troncos() ? MenuSerraCircular.TRONCO_GRANDE : jornada.item(i).getSprite();
                var r=slot(i);
                int qtd=jornada.procuraNico()?jornada.entregue(i):jornada.progresso(i,Game.player);
                if(foco && i==selecionada) desenharSeta(d,r.x+5,r.y+16);
                desenharImagem(d,icone,r.x+15,r.y+5,20,22);
                d.setColor(qtd==pedido.meta ? new Color(166,248,162) : OURO);
                d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,10));
                String curto=nome.replace("GARRAFA DE ","GARRAFA ").replace("CAIXA DE ","CAIXA ");
                if (d.getFontMetrics().stringWidth(curto)>96) d.setFont(d.getFont().deriveFont(8f));
                d.drawString(curto,r.x+37,r.y+19);
                d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,10));
                var contador=slot(i+5);
                d.setFont(d.getFont().deriveFont(9f));
                d.drawString(qtd+" / "+pedido.meta+"   •   "+(jornada.procuraNico()?jornada.quantidade(i,Game.player)+" na bolsa":jornada.entregue(i)+" entregues"),contador.x+6,contador.y+19);
            }
            d.setColor(TINTA);
            d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));
            if(jornada.procuraNico()){
                d.drawString("Pagamento",painel,y()+99);
                d.drawString("1 ou 2 por peça",painel,y()+121);
                d.drawString("+100 moedas",painel,y()+143);
                d.drawString("ao concluir",painel,y()+159);
                TeclasMenu.linha(d,"U  Reciclar com Nico",painel,y()+201);
                d.drawString("no ferro-velho",painel,y()+218);
                d.drawString(jornada.dicaLimpeza(),x()+14,y()+300);
                d.drawString("A meta conta o que você vendeu ao Nico.",x()+14,y()+315);
                return;
            }
            d.drawString("Recompensa",painel,y()+99);
            desenharImagem(d,pedido.recompensa().getIcone(),painel+42,y()+108,40,40);
            if (d.getFontMetrics().stringWidth(pedido.premio)>140) d.setFont(d.getFont().deriveFont(9f));
            d.drawString(pedido.premio,painel,y()+164);
            if(pedido.pagamento()>0)d.drawString("+"+pedido.pagamento()+" moedas",painel,y()+179);
            d.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));
            TeclasMenu.linha(d,pedido.troncos()?"J na longarina":"Entregue com J",painel,y()+196);
            d.drawString(pedido.troncos()?"do velho lenhador":"ao lado do machado",painel,y()+212);
            d.drawString("no Vilarejo.",painel,y()+228);
            d.drawString(jornada.premioPendente() ? "Pegue o prêmio!" : jornada.pronta(Game.player) ? "Volte ao lenhador!" : "Em andamento",painel,y()+254);
            d.drawString(pedido.dica,x()+14,y()+298);
            d.drawString(pedido.troncos() ? "Leve os troncos no ombro até a longarina." : "O lenhador guarda as entregas parciais.",x()+14,y()+315);
        } finally { d.dispose(); }
    }
}
