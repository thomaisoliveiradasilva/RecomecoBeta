package inventario;

import items.TipoItem;

import save.DadosSave;
import java.util.EnumSet;
import static items.TipoItem.*;
import static inventario.Capitulo.Marco.*;

public final class Capitulo {
    public enum Marco {
        ABERTURA, VENDA, BILHETE, BARQUEIRO, CAIXA, RECEITA, ROCHAS, PICARETA_USADA, REFORCO,
        FISSURA, CRISTAL, CARGA, PLATAFORMA, ESCADA_PRONTA, BAU_ALTO, MACHADO_FORTE,
        RAIZ, MIRANTE, FLOR, GEMA, ESSENCIA, VEIO, PONTE, ARVORES, CORDA, VIU_RAIZ, VIU_MIRANTE, VIU_FISSURA, INFUSAO, SERRA_ENTREGUE, CAIS_INICIAL, OFERTA_NICO, SERVICO_VILA, PRIMEIRA_ARVORE, CABO_PARTIDO
    }
    private final Inventory inv;
    private final EnumSet<Marco> feitos=EnumSet.noneOf(Marco.class);
    public int proximaMare;
    private int machado=160,picareta=200;
    private int p, latas, vidro, toras, pedras, minerio, tabuas, pedidos;
    public final Profissoes profissoes=new Profissoes();
    public String fala="";
    public int cena;
    private String consultado="";
    public boolean novidade(){return p>0 && !objetivo().equals(consultado);}
    public void consultar(){consultado=objetivo();}
    public int tempo;
    public Capitulo(Inventory inv){this.inv=inv;}
    private boolean prologo;
    public void iniciar(){if(!ativo()){prologo=true;inv.getHotbar().definirCapacidade(1);}}
    public boolean noPrologo(){return prologo;}
    void aceitarPrimeiroPedido(){
        if(!prologo)return;
        prologo=false;
        p=1;
    }
    public boolean ativo(){return prologo || p>0;}
    public int etapa(){return p;}
    public boolean tem(Marco m){return feitos.contains(m);}
    public void ver(Marco m){feitos.add(m);}
    public void avisar(String s){fala=s;tempo=270;cena=0;}
    private void avancar(String s){p++;avisar(s);cena=p;}
    private ItemStack machadoEmReparo;
    private int quedaX, quedaY;
    public int quedaX(){return quedaX;}
    public int quedaY(){return quedaY;}
    public boolean cabecaNoChao(){return p==3 && tem(CABO_PARTIDO);}
    public boolean golpeNaArvore(boolean tombou,int x,int y){
        if(p!=3 || !tem(SERVICO_VILA) || tem(CABO_PARTIDO))return false;
        if(!tem(PRIMEIRA_ARVORE)){
            if(tombou)ver(PRIMEIRA_ARVORE);
            return false;
        }
        var barra=inv.getHotbar();
        if(barra.getItem(0)==null || barra.getItem(0).getTipo()!=MACHADO)return false;
        machadoEmReparo=barra.getItem(0);
        barra.setItem(0,null);
        ver(CABO_PARTIDO);
        quedaX=x;quedaY=y;
        audios.Audio.tocarMadeiraQuebrando();
        return true;
    }
    public void pegarCabeca(){
        if(!cabecaNoChao())return;
        audios.Audio.tocarConfirmar();
        avancar("Cabeça recolhida! M • Conserte o machado.");
    }
    public String prioridade(){
        return switch(p){
            case 0,2 -> "Nico";
            case 1 -> inv.contarMaterial(LATINHA)+latas>=5 && inv.contarMaterial(GARRAFA_VIDRO)+vidro>=3?"Nico":"";
            case 3 -> tem(SERVICO_VILA)?"":"Lenhador";
            case 4,6 -> "Bento";
            case 5 -> !tem(BILHETE)||tem(CAIXA)?"Nico":!tem(BARQUEIRO)?"Barqueiro":"";
            case 8 -> tem(RECEITA)?"":"Marceneiro";
            case 9 -> oferta(PICARRETA)?"Bento":"";
            case 10 -> tem(REFORCO)?"Bento":"Nico";
            default -> "";
        };
    }
    public String objetivo(){
        return switch(p){
            case 1 -> "Píer → Nico [Tab / U]   Latas "+latas+"/5   Vidro "+vidro+"/3";
            case 2 -> !tem(OFERTA_NICO)?"Fale com Nicolas no ferro-velho.":"Nico • Compre o machado usado por 24 moedas.";
            case 3,7 -> cabecaNoChao()?"Pegue a cabeça do machado na Floresta do Rio com J.":p==3 && !tem(SERVICO_VILA)?"Fale com o lenhador na vila. Ele tem um serviço.":tem(SERVICO_VILA)?"Corte árvores no Rio. Deixe as toras na longarina ao lado do lenhador na vila. "+toras+"/3":"Rio • Longarina "+toras+"/5 troncos";
            case 4 -> "Leve a cabeça do machado a Bento, o ferreiro no alto da vila.";
            case 5 -> !tem(BILHETE)?"Peça as peças a Nico.":!tem(BARQUEIRO)?"Leve o bilhete ao barqueiro no píer.":!tem(CAIXA)?"Pegue a caixa baixa no píer.":"Devolva a caixa a Nico.";
            case 6 -> "Bento • Entregue cabo, cunha e 12 moedas.";
            case 8 -> !tem(RECEITA)?"Visite o marceneiro na vila.":tabuas>=2?"Rio • Repare a passarela.":toras>=2?"Vila • Faça tábuas na bancada pública.":"Rio • Leve mais "+(2-toras)+" tronco(s) à longarina.";
            case 9 -> !tem(ROCHAS)?"Examine as rochas da Floresta da Montanha.":!tem(PICARETA_USADA)?"Bento • Compre a picareta por 22 moedas.":"Montanha • Quebre pedras comuns   "+pedras+"/3";
            case 10 -> tem(REFORCO)?"Bento • Reforce a picareta por 8 moedas.":"Nico • Troque três pedras pelo reforço.";
            case 11 -> minerio<3?"Montanha • Extraia minério   "+minerio+"/3":!tem(FISSURA)?"Examine a fissura na montanha.":"Vila • Consulte a alquimista.";
            case 12 -> tem(CARGA)?"Montanha • Use a carga no selo.":tem(CRISTAL)?"Vila • Prepare a carga na bancada pública.":"Rio • Recolha o cristal da margem.";
            case 13 -> "Vila • Mostre o fragmento selado ao mago.";
            case 14 -> "Capítulo 2 • Descubra a origem dos selos.";
            default -> "";
        };
    }
    public boolean oferta(TipoItem t){
        return t==MACHADO && p==2 && tem(OFERTA_NICO) || t==PICARRETA && p==9 && tem(ROCHAS) && !tem(PICARETA_USADA);
    }
    void comprou(TipoItem t){
        if(t==MACHADO)avancar("Nico • O lenhador tem serviço para você. Procure-o na vila, ao lado da longarina.");
        else {ver(PICARETA_USADA);avisar("Bento • Cuidado com a ponta. Comece pelas pedras comuns.");}
    }
    void venda(TipoItem t,int n){
        if(p!=1)return;
        if(t==LATINHA)latas=Math.min(5,latas+n);
        if(t==GARRAFA_VIDRO)vidro=Math.min(3,vidro+n);

        if(feitos.add(VENDA))avisar("Nico • O que os outros jogam fora ainda tem valor.");
        concluirReciclagem();
    }
    boolean faltaTroncoNaPonte(){return p==8 && tem(RECEITA) && toras<2 && tabuas<2;}
    int latasVendidas(){return latas;}
    int garrafasVendidas(){return vidro;}
    void concluirReciclagem(){
        if(p!=1 || latas<5 || vidro<3)return;
        inv.getEconomia().creditar(10);
        avancar("Nico • Aqui estão as 10 moedas extras! Venha falar comigo.");
    }
    public String estado(TipoItem t){
        if(bloqueada(t))return "Quebrado";
        if(t==MACHADO)return p<7?"Usado · Nv. 0":(tem(MACHADO_FORTE)?"Nv. 2 · ":"Nv. 1 · ")+machado+"/"+(tem(MACHADO_FORTE)?200:160);
        return p<11?"Usada · Nv. 0":"Nv. 1 · "+picareta+"/200";
    }
    public void impacto(TipoItem t){
        int restante;
        if(t==MACHADO && p>=7 && machado>0)restante=--machado;
        else if(t==PICARRETA && p>=11 && picareta>0)restante=--picareta;
        else return;
        if(restante==20 || restante==0)avisar(t.getNome()+" • "+estado(t)+" • Procure Bento para reparar.");
    }
    public boolean bloqueada(TipoItem t){
        return ativo() && (t==MACHADO && (machado==0 || p==3 && (!tem(SERVICO_VILA)||cabecaNoChao()) || p<3 || p>=4 && p<=6) ||
                t==PICARRETA && (picareta==0 || !tem(PICARETA_USADA)||p==10));
    }
    public boolean pede(){return p==3 && tem(SERVICO_VILA) && !cabecaNoChao() && toras<2 || p==7 || p==8 && tem(RECEITA) && tabuas<2 && toras<2 || p>8;}
    public void entregar(){
        if(!pede())return;
        toras++;
        if(p==8 || p==3)return;
        if(toras<(p==7 && !tem(SERVICO_VILA)?5:3))return;
        toras=0;
        inv.getEconomia().creditar(p==7?20:15);
        audios.Audio.tocarMoeda();
        if(p==7)avancar("Lenhador • O marceneiro precisa de você.   +20");
        else {pedidos++;avisar("Encomenda entregue!   +15");}
    }
    public int reservar(boolean veio){
        if(p==9 && tem(PICARETA_USADA) && !veio){
            if(++pedras==3)avancar("A ponta partiu! Nico pode trocar as pedras por um reforço.");
            else avisar("Pedra reservada   "+pedras+"/3");
            return 1;
        }
        if(p==11 && veio && minerio<3){minerio++;avisar("Minério reservado   "+minerio+"/3");return 1;}
        return 0;
    }
    private boolean pagar(int valor){
        if(inv.getEconomia().saldo()<valor){avisar("Faltam moedas. Há mais recicláveis no píer.");return false;}
        inv.getEconomia().debitar(valor);audios.Audio.tocarMoeda();return true;
    }
    private void construir(String texto){Experiencia.conceder(20);avisar(texto);}
    public boolean agir(String local){
        switch(local){
            case "Nico" -> {
                if(p==2){ver(OFERTA_NICO);avisar("Nico • Tenho outro item à venda, um machado usado por 24 moedas. O lenhador tem serviço para você!");}
                else if(p==5 && tem(CAIXA))avancar("Nico • Aqui estão o cabo e a cunha. Obrigado!");
                else if(p==5 && feitos.add(BILHETE))avisar("Nico • Entregue este bilhete ao barqueiro.");
                else if(p==10 && feitos.add(REFORCO)){pedras=0;avisar("Nico • Três pedras pelo reforço. Negócio feito!");}
                else return false;
            }
            case "Bento" -> {
                if(p==4)avancar("Bento • A lâmina é boa! Peça cabo e cunha ao Nico.");
                else if(p==6){
                    var barra=inv.getHotbar();
                    if(machadoEmReparo!=null && barra.getItem(0)!=null)avisar("Bento • Libere o espaço da ferramenta para receber seu machado.");
                    else if(pagar(12)){
                        if(machadoEmReparo!=null)barra.setItem(0,machadoEmReparo);
                        machadoEmReparo=null;
                        avancar("Bento • Prontinho! Volte ao trabalho com o lenhador.");
                    }
                }
                else if(p==10 && tem(REFORCO)){if(pagar(8))avancar("Bento • Agora você pode quebrar os veios da montanha.");}
                else if(p>=7 && (machado==0 || picareta==0)){
                    if(pagar(4)){machado=tem(MACHADO_FORTE)?200:160;picareta=200;avisar("Bento • Ferramentas restauradas.   −4");}
                }else return false;
            }
            case "Barqueiro" -> {
                if(p==5 && tem(BILHETE) && !tem(CAIXA)){ver(BARQUEIRO);avisar("A caixa está ali embaixo. Repare nas marcas da montanha.");}
                else avisar(p<5?"A maré trouxe bastante coisa hoje. Dê uma olhada na areia.":"Repare na marca do caixote alto. Já vi outra igual…");
            }
            case "Caixa baixa" -> {
                if(p==5 && tem(BARQUEIRO) && !tem(CAIXA)){ver(CAIXA);avisar("Caixa de peças recolhida.");}
                else avisar("Encomenda reservada ao barqueiro.");
            }
            case "Lenhador" -> {
                if(p==3 && feitos.add(SERVICO_VILA)){
                    inv.getEconomia().creditar(15);
                    audios.Audio.tocarMoeda();
                    avisar("Adianto 15 moedas. Corte árvores na Floresta do Rio e deixe três toras na longarina aqui ao meu lado.");
                }else avisar(objetivo());
            }
            case "Marceneiro" -> {
                if(p<8)avisar("Estou trabalhando na oficina. Volte mais tarde!");
                else if(p==8){ver(RECEITA);avisar("Deixe dois troncos na longarina. Use a bancada ao lado.");}
                else if(p>8 && !tem(SERRA_ENTREGUE)){
                    if(inv.getHotbar().receberPremio(new ItemStack(SERROTE,1))){
                        ver(SERRA_ENTREGUE);avisar("Use este serrote nas toras para obter madeira cortada.");
                    }else avisar("Abra espaço na mochila para o serrote.");
                }
                else if(p>8 && tem(PLATAFORMA) && !tem(ESCADA_PRONTA)){
                    ver(CORDA);
                    if(tabuas<2)avisar("Leve esta corda. Traga duas tábuas da bancada.");
                    else {tabuas-=2;ver(ESCADA_PRONTA);construir("Escada portátil montada! Use no píer e no mirante.");}
                } else avisar("Já viu a plataforma do píer? Uma escada cairia bem.");
            }
            case "Cortes" -> {
                if(!profissoes.cortes())avisar("Aprenda Cortes de madeira na aba Profissões.");
                else if(p<=8)avisar("Termine a passarela primeiro.");
                else if(!inv.cortarMadeira())avisar("Traga madeira cortada e deixe dois espaços livres.");
                else avisar("Cortes • Uma tábua e lenha para fogo.");
            }
            case "Bancada" -> {
                if(p==12 && tem(CRISTAL) && !tem(CARGA)){minerio-=2;ver(CARGA);construir("O cristal e dois minérios formaram a carga de ruptura.");}
                else if(p==8 && toras==2){toras=0;tabuas=2;construir("Duas tábuas prontas para a passarela.");}
                else if(p>8 && tabuas<2 && (inv.consumirMateriais(new ItemStack[]{new ItemStack(TABUA,2)}) || inv.consumirMateriais(new ItemStack[]{new ItemStack(MADEIRA,2)}))){
                    tabuas=2;construir("Duas tábuas prontas para a escada.");
                } else avisar(p>8?"Tábuas • Use duas madeiras cortadas.":"Aprenda a receita e deposite dois troncos no rio.");
            }
            case "Passarela" -> {
                if(p==8 && tabuas>=2){tabuas-=2;Experiencia.conceder(30);avancar("Passarela restaurada! A marca do píer está na outra margem.");}
                else avisar("Faltam duas tábuas para atravessar.");
            }
            case "Rochas" -> {ver(ROCHAS);avisar("Pedra comum. Bento tem uma picareta usada.");}
            case "Fissura" -> {
                if(p==12 && tem(CARGA))avancar("O selo brilhou! Fragmento selado e atalho descobertos.");
                else {ver(FISSURA);avisar("A fissura pulsa. Talvez a alquimista saiba por quê.");}
            }
            case "Alquimista" -> {
                if(p==11 && minerio==3 && tem(FISSURA))avancar("O cristal do rio reage ao selo. Leve-o à bancada.");
                else if(p>=12 && tem(FLOR) && tem(GEMA) && feitos.add(ESSENCIA))avisar("Essência obtida! Guarde-a para uma futura infusão.");
                else if(tem(ESSENCIA) && feitos.add(INFUSAO))avisar("Infusão de luz • Seu machado agora ilumina os caminhos.");
                else if(p<12)avisar("Estudo as plantas e as pedras desta região.");
                else avisar("Para uma essência, procure a flor e a gema extra do rio.");
            }
            case "Cristal" -> {if(p==12)ver(CRISTAL);avisar("O cristal vibra como uma corda de violino.");}
            case "Mago" -> {
                if(p==13)avancar("Meu amuleto… O mesmo selo! Por que o esconderam?");
                else avisar("Há marcas que só aparecem à luz de outro selo.");
            }
            case "Caixote alto","Mirante" -> {
                boolean alto=local.equals("Caixote alto");
                if(!tem(ESCADA_PRONTA)||!alto && p<11)avisar("Monte uma escada com o marceneiro após a ponte.");
                else if(alto && !tem(BAU_ALTO) && !inv.entregarPeca())avisar("Abra espaço e volte para pegar a peça.");
                else if(feitos.add(alto?BAU_ALTO:MIRANTE)){
                    avisar(alto?"Peças antigas! A tampa traz o selo da montanha.":"Relíquia do mirante • Fragmento adicional encontrado.");
                }else avisar("Escada instalada.");
            }
            case "Reforçar" -> {
                if(p<7 || machado==0 || tem(MACHADO_FORTE))avisar("É preciso um machado comum reparado.");
                else if(inv.getEconomia().saldo()>=10 && inv.consumirMateriais(new ItemStack[]{new ItemStack(MINERIO_FERRO,2)})){
                    pagar(10);machado=200;ver(MACHADO_FORTE);avisar("Machado reforçado • +25% de resistência.");
                }else avisar("Reforço do machado • 2 minérios de ferro e 10 moedas.");
            }
            case "Raiz" -> {
                if(!tem(RAIZ) && machado>0 && tem(MACHADO_FORTE) && inv.getHotbar().getItem(0)!=null && inv.getHotbar().getItem(0).getTipo()==MACHADO){
                    ver(RAIZ);tabuas+=2;avisar("Atalho aberto! Duas tábuas entre as raízes.");
                }else avisar("Equipe o machado reforçado para cortar a raiz.");
            }
            case "Flor","Gema" -> {if(p>=12){ver(local.equals("Flor")?FLOR:GEMA);avisar(local+" reservada para a alquimista.");}else avisar("Aguarde a descoberta da receita de ruptura.");}
            default -> {return false;}
        }
        return true;
    }
    public String bolsa(){
        return switch(p){
            case 4 -> "Cabeça do machado";
            case 5 -> tem(CAIXA)?"Caixa de peças":tem(BILHETE)?"Bilhete de Nico":"Pedido de cabo e cunha";
            case 6 -> "Cabo de madeira e cunha";
            case 8 -> tem(RECEITA)?"Receita de tábuas":"—";
            case 9,10 -> tem(REFORCO)?"Peça de reforço":pedras+" pedras";
            case 11,12 -> tem(CARGA)?"Carga de ruptura":minerio+" minérios"+(tem(CRISTAL)?" e cristal do rio":"");
            case 13,14 -> "Fragmento selado"+(tem(MIRANTE)?" e relíquia":"");
            default -> "—";
        };
    }
    public String extras(){return "S02   "+pedidos+" pedidos   •   "+toras+" toras   •   "+tabuas+" tábuas";}
    void salvar(DadosSave d){
        d.item("reparo.machado",machadoEmReparo);
        d.inteiro("reparo.x",quedaX);d.inteiro("reparo.y",quedaY);
        d.logico("abertura.prologo",prologo);
        d.inteiro("integridade.machado",machado);d.inteiro("integridade.picareta",picareta);
        int[] v={p,latas,vidro,0,toras,pedras,minerio,tabuas,pedidos};
        for(int i=0;i<v.length;i++)d.inteiro("abertura."+i,v[i]);
        for(Marco m:Marco.values())d.logico("marco."+m,tem(m));
        d.texto("diario.lido",consultado);
        profissoes.salvar(d);
    }
    void carregar(DadosSave d){
        machadoEmReparo=null;feitos.clear();tempo=0;p=0;prologo=false;
        if(!d.contem("abertura.0"))return;
        machado=d.intervalo("integridade.machado",0,200);picareta=d.intervalo("integridade.picareta",0,200);
        int[] v=new int[9];
        for(int i=0;i<v.length;i++)v[i]=d.intervalo("abertura."+i,0,i==0?14:Integer.MAX_VALUE);
        p=v[0];prologo=p==0 && d.contem("abertura.prologo") && d.logico("abertura.prologo");latas=v[1];vidro=v[2];toras=v[4];pedras=v[5];minerio=v[6];tabuas=v[7];pedidos=v[8];
        for(Marco m:Marco.values())if(d.contem("marco."+m) && d.logico("marco."+m))ver(m);
        if(d.contem("reparo.x")){quedaX=d.inteiro("reparo.x");quedaY=d.inteiro("reparo.y");machadoEmReparo=d.item("reparo.machado");}
        consultado=d.contem("diario.lido")?d.texto("diario.lido"):"";
        profissoes.carregar(d);
    }
}
