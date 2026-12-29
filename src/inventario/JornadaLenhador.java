package inventario;

import entidades.Player;
import items.TipoItem;
import save.DadosSave;
import java.util.List;

public final class JornadaLenhador {
    static final String CHAVE = "lenhador.etapa";
    public static final List<TipoItem> LIXO = List.of(TipoItem.GARRAFA_VIDRO, TipoItem.LATINHA,
            TipoItem.GARRAFA_PLASTICA, TipoItem.CAIXA_PAPELAO);
    private Missao[] etapas = Missao.values();
    private boolean ordemAntiga;
    private int indice(Missao pedido) { return java.util.Arrays.asList(etapas).indexOf(pedido); }
    private final Inventory inventario;
    private final int[] entregues = new int[LIXO.size()];
    private int etapa;
    private boolean limpezaPaga;
    public boolean faltaMachado(){return etapa==0 && limpezaPaga;}
    public boolean temContratoDeLimpeza(){return procuraNico() && apresentado;}
    public boolean procuraNico(){return etapa==0 && !limpezaPaga;}
    public void falarComNico(){
        iniciarConversa("Nico • Ferro-velho","Quer trabalhar comigo? Venda aqui 100 latas, 100 caixas e 100 garrafas de cada tipo. Pago por peça e mais 100 moedas no fim.");
        opcoes=List.of(new Opcao("Aceitar trabalho",null),new Opcao("Só negociar",null));
        pagina=Pagina.NICO;
    }

    boolean pagarLimpeza(){
        if(!procuraNico() || !apresentado)return false;
        for(int n:entregues)if(n<Missao.LIMPEZA.meta)return false;
        inventario.getEconomia().creditar(Missao.LIMPEZA.pagamento());
        limpezaPaga=true;
        audios.Audio.tocarMoeda();
        return true;
    }

    void comprouMachado(){
        if(!faltaMachado())throw new IllegalStateException("Machado indisponível");
        etapa++;
        ensinarMachado=true;
        apresentado=false;
        java.util.Arrays.fill(entregues,0);
    }
    private String resposta = "";
    private long ate;
    private int tempoFala;
    private int letras;
    private boolean abrirEntrega;
    private boolean ensinarMachado;
    private enum Pagina { BENTO, BENTO_PEDIDOS, BENTO_PERGUNTAS, BENTO_RESPOSTA, NICO, LOJA, AGRADECER, FIM, AMIGO, CARROCA, ELOGIO, TRABALHOS, FALA, OFERTA, PRINCIPAL, PERGUNTAS, RESPOSTA }
    private Pagina pagina=Pagina.FALA;
    record Opcao(String nome,String explicacao,java.awt.image.BufferedImage icone) {
        Opcao(String nome,String explicacao) { this(nome,explicacao,null); }
    }
    private List<Opcao> opcoes=List.of();
    private int selecionada;
    List<Opcao> opcoes() { return opcoes; }
    int selecionada() { return selecionada; }

    private int lareiras; // 0 indisponível, 1 lenhador, 2 vovó, 3 concluído
    private boolean apresentarFogo, despedida, agenda;
    private int carroca; // 0 inédita, 1 pergunta, 2 recusada, 3 trabalhos liberados
    private int contrato=-1;
    record Servico(TipoItem item,int quantidade,int pagamento) {}
    static final List<Servico> SERVICOS=List.of(new Servico(TipoItem.LENHA,8,60),
            new Servico(TipoItem.MADEIRA,5,100),new Servico(TipoItem.TABUA,4,150));
    Servico servico(){return contrato<0?null:SERVICOS.get(contrato);}
    public boolean agenda(){return agenda;}
    public int lareira(){return lareiras;}
    public boolean fogoAtivo(){return lareiras==1 || lareiras==2;}
    public boolean acenderCasa(int casa){
        if(!fogoAtivo() || casa!=lareiras)return false;
        lareiras++;
        audios.Audio.tocarConcluirEstudo();
        return true;
    }
    public void chegadaComMadeira(){
        if(etapa==0 || carroca!=0)return;
        carroca=1;
        perguntarCarroca();
    }
    boolean cenaDaCarroca(){return pagina==Pagina.CARROCA || pagina==Pagina.ELOGIO;}
    private void perguntarCarroca(){
        falar("Como conseguiu tanta madeira? Que engenhosidade! Como fez uma carroça tão boa?",false);
        pagina=Pagina.CARROCA;
        opcoes=List.of(new Opcao("Dizer a verdade",null),new Opcao("Mentir",null));
    }
    private void trabalhos(){
        falar("Escolha um trabalho. Pago na entrega.",false);
        pagina=Pagina.TRABALHOS;
        var lista=new java.util.ArrayList<Opcao>();
        for(var s:SERVICOS) {
            String nome=s.item()==TipoItem.LENHA?"Lenha":s.item()==TipoItem.MADEIRA?"Troncos":"Tábuas";
            lista.add(new Opcao(s.quantidade()+" "+nome+" · "+s.pagamento()+" moedas",null,s.item().getSprite()));
        }
        lista.add(new Opcao("Voltar",null));
        opcoes=List.copyOf(lista);
    }
    private void atenderContrato(){
        var s=servico();
        if(s==null){trabalhos();return;}
        if(!inventario.consumirMateriais(new ItemStack[]{new ItemStack(s.item(),s.quantidade())})){
            falar("Ainda preciso de "+s.quantidade()+" unidades de "+s.item().getNome()+".",false);
            return;
        }
        contrato=-1;
        inventario.getEconomia().creditar(s.pagamento());
        audios.Audio.tocarMoeda();
        audios.Audio.tocarConcluirEstudo();
        falar("Excelente trabalho! Aqui estão suas "+s.pagamento()+" moedas.",false);
    }
    private void despedir(){
        falar("Bem, receio que não tenha mais serviços para você. Volte no domingo. Um velho amigo vem me visitar.",false);
        pagina=Pagina.FIM;
    }

    public void orientarAposPremio() {
        if(falando || menu!=null)return;
        if(etapa>0 && carroca==1){perguntarCarroca();return;}
        if(apresentarFogo){
            apresentarFogo=false;
            falar("Use a pederneira na minha lareira e depois na da vovó, no farol. Marquei o caminho no mapa.",false);
            return;
        }
        if(despedida){despedir();return;}
        if (!ensinarMachado) return;
        ensinarMachado=false;
        falar("Cuide bem desse machado! Fale comigo para aceitar o próximo pedido. Vou esperar você na entrada da Floresta Conífera, ao norte.",false);
    }

    private void principal() {
        falar(RETORNO,false);
        pagina=Pagina.PRINCIPAL;
        var lista=new java.util.ArrayList<Opcao>();
        if(etapa>0 && !fogoAtivo() && atual()!=null)lista.add(new Opcao(apresentado?"Entregar":"Novo pedido",null));
        lista.add(new Opcao("Perguntar",null));
        if(carroca==3 || concluiu(Missao.TRONCOS))lista.add(new Opcao(contrato<0?"Trabalhos":"Entregar serviço",null));
        lista.add(new Opcao("Sair",null));
        opcoes=List.copyOf(lista);
    }

    private void perguntas() {
        falar("O que você quer saber?",false);
        pagina=Pagina.PERGUNTAS;
        var lista=new java.util.ArrayList<Opcao>();
        for (int i=0;i<etapa;i++) {
            TipoItem tipo=etapas[i].ferramenta;
            if (tipo==null) continue;
            String uso=switch(tipo) {
                case MACHADO -> "Derrube a árvore com o machado. Cada árvore rende duas toras, uma no corpo e outra na copa.";
                case SERROTE -> "Serre uma tora inteira para obter 10 troncos cortados. Para derrubar a árvore, use o machado.";
                case MARRETA -> "A marreta serve para finalizar construções. Também quebra uma pedra inteira em cinco golpes.";
                case PICARRETA -> "Quebre as pedras com a picareta. Procure as que têm veios coloridos para conseguir minérios.";
                case PEDERNEIRA -> "Coloque combustível e minério na fornalha. Use a pederneira perto dela para acender o fogo.";
                case ENXADA -> "Use a enxada para preparar a terra do canteiro antes de plantar.";
                default -> tipo.getDescricao();
            };
            lista.add(new Opcao(tipo.getNome(),uso,etapas[i].recompensa().getIcone()));
        }
        if(fogoAtivo()) lista.add(new Opcao("Lareiras","Equipe a pederneira e segure U diante da lareira. Primeiro na minha casa, depois no farol da vovó.",TipoItem.PEDERNEIRA.getSprite()));
        else if (atual()!=null) {
            String detalhe=atual()==Missao.LIMPEZA
                    ? "Recolha 100 de cada tipo de lixo nas praias. Procure na areia, na superfície e no fundo do mar."
                    : atual().troncos() ? "Traga "+atual().meta+" troncos grandes no ombro. Use J na minha longarina à direita para entregá-los."
                    : "Preciso de "+atual().meta+" unidades de "+atual().material.getNome()+". "+atual().dica;
            lista.add(new Opcao("Missão atual",detalhe,atual().troncos()
                    ? MenuSerraCircular.TRONCO_GRANDE : item(0).getSprite()));
        }
        lista.add(new Opcao("Como entregar", "Escolha Entregar e selecione o item na mochila. Confirme no espaço do pedido com J.",TipoItem.CAIXA_PAPELAO.getSprite()));
        lista.add(new Opcao("Livros de projetos", "Abra a aba Ler no inventário. Ponha o livro no encaixe e pressione U para aprender a receita.",TipoItem.PROJETO_LENHADOR.getSprite()));
        lista.add(new Opcao("Voltar",null));
        opcoes=List.copyOf(lista);
    }

    public void moverVertical(int sentido) {
        int n=opcoes.size();
        if(n<=3) { moverOpcao(sentido); return; }
        int linhas=(n+1)/2;
        int linha=Math.floorMod(selecionada/2+sentido,linhas);
        int destino=Math.min(n-1,linha*2+selecionada%2);
        moverOpcao(destino-selecionada);
    }

    public void moverOpcao(int passo) {
        if (opcoes.isEmpty()) return;
        selecionada=Math.floorMod(selecionada+passo,opcoes.size());
        audios.Audio.tocarDirecional();
    }

    private volatile java.awt.Point clique;
    public void clicarOpcao(int x,int y) { clique=new java.awt.Point(x,y); }

    private void processarClique(int x,int y) {
        if (!falando || quadroBalao()<3) return;
        for(int i=0;i<opcoes.size();i++) {
            if (DialogoLenhador.areaOpcao(i,opcoes.size()).contains(x,y)) {
                if (selecionada!=i && pagina==Pagina.PRINCIPAL && i!=1) audios.Audio.tocarDirecional();
                selecionada=i;
                confirmarFala();
                return;
            }
        }
    }
    private static final String RETORNO = "Opa, você me trouxe algo?";
    private static final String AGRADECIMENTO = "Muito obrigado! Você está me ajudando muito. Com isso, todo o vilarejo sai ganhando.";

    int quadroBalao() { return Math.min(3,1+tempoFala/4); }
    int letrasVisiveis() { return letras; }
    int saltoBotao() { return (int)Math.round(2+2*Math.sin(tempoFala*0.16)); }

    public void atualizarFala() {
        var ponto=clique;
        if (ponto!=null) {
            clique=null;
            processarClique(ponto.x,ponto.y);
        }
        if (resposta().isEmpty()) return;
        tempoFala++;
        if (tempoFala<9 || tempoFala%2==0 || letras>=resposta.length()) return;
        if ((letras==0 || resposta.charAt(letras-1)==' ') && Character.isLetterOrDigit(resposta.charAt(letras)))
            audios.Audio.tocarPalavraLenhador();
        letras++;
    }

    final PedidosBento bento=new PedidosBento();

    public void conversarBento(){
        interlocutor="Bento • Ferreiro";
        falar("O que vai ser hoje?",false);
        pagina=Pagina.BENTO;
        opcoes=List.of(new Opcao("Pedidos",null),new Opcao("Perguntar",null),
                new Opcao("Comprar",null),new Opcao("Sair",null));
    }

    private void perguntasBento(){
        falar("Sobre o que quer saber?",false);
        pagina=Pagina.BENTO_PERGUNTAS;
        opcoes=List.of(new Opcao("Minérios","Na mina, procure veios de ferro e cobre. Use a picareta para quebrar a rocha.",TipoItem.MINERIO_FERRO.getSprite()),
                new Opcao("Carvão","Procure rochas com veios escuros na mina. Guarde carvão para alimentar a fornalha.",TipoItem.CARVAO.getSprite()),
                new Opcao("Entregas","Selecione uma pilha com J e confirme no espaço do pedido com J. Pode trazer o resto depois."),
                new Opcao("Voltar",null));
    }

    private void pedidosBento(){
        var p=bento.atual();
        if(p==null){
            falar("A oficina está em dia. Obrigado pela ajuda!",false);
            pagina=Pagina.BENTO_RESPOSTA;
            return;
        }
        falar(p.nome()+" • "+p.pagamento()+" moedas",false);
        pagina=Pagina.BENTO_PEDIDOS;
        var lista=new java.util.ArrayList<Opcao>();
        lista.add(new Opcao(bento.aceito?"Entregar":"Aceitar",null));
        lista.add(new Opcao("Voltar",null));
        for(int i=0;i<p.materiais().size();i++){
            var m=bento.material(i);
            lista.add(new Opcao(m.tipo().getNome().replace("MINÉRIO DE ","")+" "+bento.entregues[i]+"/"+m.meta(),
                    m.tipo().getDescricao(),m.tipo().getSprite()));
        }
        opcoes=List.copyOf(lista);
    }

    public void voltarPergunta() {
        if(pagina==Pagina.BENTO){fechar();return;}
        if(pagina==Pagina.BENTO_RESPOSTA || pagina==Pagina.BENTO_PERGUNTAS || pagina==Pagina.BENTO_PEDIDOS){
            conversarBento();return;
        }
        if(pagina==Pagina.TRABALHOS)principal();
        else if (pagina==Pagina.RESPOSTA) perguntas();
        else if (pagina==Pagina.PERGUNTAS) { principal(); selecionada=opcoes.get(0).nome().equals("Perguntar")?0:1; }
    }

    private void falar(String texto, boolean entrega) {
        audios.Audio.tocarDirecional();
        pagina=Pagina.FALA;
        opcoes=List.of();
        selecionada=0;
        responder(texto);
        abrirEntrega=entrega;
        falando=true;
    }

    private void oferecer() {
        var pedido=atual();
        String objetivo=pedido==Missao.TRONCOS ? "Deixe 3 toras na longarina da minha casa. Espero você na Floresta Conífera, ao norte."
                : pedido.troncos() ? "Deixe "+pedido.meta+" troncos grandes na longarina."
                : "Traga "+pedido.meta+" unidades de "+pedido.material.getNome()+".";
        falar(objetivo+" Recompensa: "+pedido.premio+(pedido.pagamento()>0?" e "+pedido.pagamento()+" moedas":"")+". Aceita?",false);
        pagina=Pagina.OFERTA;
        opcoes=List.of(new Opcao("Sim",null),new Opcao("Não",null));
    }

    public void avancarFala() {
        if (!falando) return;
        if (letras < resposta.length()) {
            tempoFala=Math.max(tempoFala,8);
            letras=resposta.length();
            return;
        }
        confirmarFala();
    }

    private String interlocutor;
    private final java.util.ArrayDeque<String> falas = new java.util.ArrayDeque<>();
    String nomeInterlocutor(){ return interlocutor==null?"Velho lenhador":interlocutor; }
    public boolean conversaLocal(){return interlocutor!=null;}
    public void iniciarConversa(String nome,String primeira,String... seguintes){
        fechar();
        interlocutor=nome;
        java.util.Collections.addAll(falas,seguintes);
        falar(primeira,false);
    }

    private void confirmarFala() {
        if(pagina==Pagina.BENTO){
            switch(selecionada){
                case 0 -> pedidosBento();
                case 1 -> perguntasBento();
                case 2 -> {fechar();main.Game.inventoryMenuAtivo.abrirLojaFerreiro();}
                default -> fechar();
            }
            return;
        }
        if(pagina==Pagina.BENTO_RESPOSTA){conversarBento();return;}
        if(pagina==Pagina.BENTO_PERGUNTAS || pagina==Pagina.BENTO_PEDIDOS){
            var opcao=opcoes.get(selecionada);
            if(opcao.explicacao()!=null){
                falar(opcao.explicacao(),false);
                pagina=Pagina.BENTO_RESPOSTA;
            }else if(pagina==Pagina.BENTO_PEDIDOS && selecionada==0){
                bento.aceito=true;
                fechar();
                menu=new MenuEntrega(this,inventario,bento);
            }else conversarBento();
            return;
        }
        if(pagina==Pagina.NICO){
            if(selecionada!=0){fechar();return;}
            apresentado=true;
            boolean pago=pagarLimpeza();
            falar(pago?"Já recebi tudo! Aqui estão as 100 moedas. Procure o lenhador para comprar o machado."
                    :"Combinado! Pago 2 moedas por lata ou vidro e 1 por plástico ou papelão. Acompanhe o trabalho em Missões.",false);
            return;
        }
        if(pagina==Pagina.LOJA){
            boolean abrir=selecionada==0;
            fechar();
            if(abrir)main.Game.inventoryMenuAtivo.abrirLojaLenhador();
            return;
        }
        if(conversaLocal()){
            if(falas.isEmpty()) fechar();
            else falar(falas.removeFirst(),false);
            return;
        }
        if(pagina==Pagina.AGRADECER){falar("Pegue sua recompensa! Você fez por merecer.",false);return;}
        if(pagina==Pagina.FIM){
            falar("Vou falar de você para ele. Com certeza, ele vai precisar de sua ajuda. Vou marcar na sua agenda.",false);
            pagina=Pagina.AMIGO;
            return;
        }
        if(pagina==Pagina.AMIGO){
            despedida=false; agenda=true;
            audios.Audio.tocarConcluirEstudo();
            falar("Domingo, a partir das 10h, vá à casa do ferreiro para conhecer meu amigo.",false);
            return;
        }
        if(pagina==Pagina.CARROCA){
            if(selecionada==1){
                carroca=2;
                falar("Não me engane! Fico muito zangado quando mentem para mim.",false);
            }else{
                carroca=3;
                falar("Você mesmo fez tudo isso? Que talento! Tenho trabalhos pagos para você.",false);
                pagina=Pagina.ELOGIO;
            }
            return;
        }
        if(pagina==Pagina.ELOGIO){trabalhos();return;}
        if(pagina==Pagina.TRABALHOS){
            if(selecionada>=SERVICOS.size()){fechar();return;}
            contrato=selecionada;
            var s=servico();
            falar("Traga "+s.quantidade()+" unidades de "+s.item().getNome()+". Pagarei "+s.pagamento()+" moedas.",false);
            return;
        }
        if (pagina==Pagina.OFERTA) {
            if (selecionada!=0) { fechar(); return; }
            apresentado=true;
            if(premioPendente()){concluirSePronta();return;}
            audios.Audio.tocarConcluirEstudo();
            abrirEntrega=true;
        }
        if (pagina==Pagina.RESPOSTA) { perguntas(); return; }
        if (pagina==Pagina.PERGUNTAS) {
            String texto=opcoes.get(selecionada).explicacao();
            if (texto==null) principal();
            else { falar(texto,false); pagina=Pagina.RESPOSTA; }
            return;
        }
        if (pagina==Pagina.PRINCIPAL) {
            switch(opcoes.get(selecionada).nome()){
                case "Perguntar" -> {perguntas();return;}
                case "Sair" -> {fechar();return;}
                case "Novo pedido" -> {oferecer();return;}
                case "Trabalhos","Entregar serviço" -> {atenderContrato();return;}
                default -> abrirEntrega=true;
            }
        }
        boolean entrega=abrirEntrega;
        fechar();
        if (entrega) menu=new MenuEntrega(this,inventario);
    }

    JornadaLenhador(Inventory inventario) { this.inventario = inventario; }
    Missao atual() { return etapa < etapas.length ? etapas[etapa] : null; }
    int numero() { return etapa + 1; }
    int total() { return etapas.length; }
    int linhas() { return atual() == Missao.LIMPEZA ? LIXO.size() : 1; }
    TipoItem item(int i) { return atual() == Missao.LIMPEZA ? LIXO.get(i) : atual().material; }
    int entregue(int i) { return entregues[i]; }
    int quantidade(int i, Player jogador) {
        return atual().troncos() ? 0
                : inventario.contarMaterial(item(i));
    }
    int progresso(int i, Player jogador) {
        return Math.min(atual().meta, entregue(i) + quantidade(i, jogador));
    }
    public boolean pronta(Player jogador) {
        if (!temPedido()) return false;
        for (int i = 0; i < linhas(); i++) if (progresso(i, jogador) < atual().meta) return false;
        return true;
    }

    private final java.util.EnumSet<Missao> livros = java.util.EnumSet.noneOf(Missao.class);
    Missao livroPendente() { return livros.isEmpty()?null:livros.iterator().next(); }
    boolean faltaLer(Missao livro) { return livros.contains(livro); }
    private final java.util.EnumSet<Missao> antigos = java.util.EnumSet.noneOf(Missao.class);
    void entregarLivrosAntigos(Hotbar barra) {
        antigos.removeIf(livro -> barra.receberPremio(livro.recompensa()));
    }
    boolean terminarLeitura(Missao livro) { return livros.remove(livro); }
    boolean concluiu(Missao missao) { return etapa > indice(missao) && !livros.contains(missao); }
    public boolean liberou(int projeto) {
        return switch (projeto) {
            case 0 -> concluiu(Missao.BAU);
            case 3 -> concluiu(Missao.CARROCA);
            case 2, 7 -> concluiu(Missao.SERRA);
            case 4, 5, 6, 10 -> concluiu(Missao.CASA);
            case 19 -> concluiu(Missao.HORTA);
            case 11, 12 -> concluiu(Missao.MINA);
            case 9 -> concluiu(Missao.FORNO);
            case 8, 15, 18 -> concluiu(Missao.METAL);
            case 1, 14 -> concluiu(Missao.DEPOSITO);
            default -> projeto >= 0 && concluiu(Missao.GALPAO);
        };
    }
    public boolean podeForjar() { return concluiu(Missao.METAL); }
    public boolean liberou(TipoItem produto) {
        return switch (produto) {
            case TOCHA, LAMPIAO -> concluiu(Missao.FOGO);
            case ESCADA -> concluiu(Missao.CASA);
            case BALDE_MADEIRA -> concluiu(Missao.HORTA);
            case ENGRENAGEM_PRINCIPAL, CORREIA_DE_COMANDO, FILTRO_DE_OLEO, MOTOR_SERRA,
                    MOTOR_SERRA_REFORCADO, MOTOR_SERRA_INDUSTRIAL, BALDE_METAL, AMOLADOR -> concluiu(Missao.METAL);
            default -> concluiu(Missao.GALPAO);
        };
    }

    private boolean apresentado;
    boolean temPedido() { return apresentado && atual()!=null; }
    private volatile boolean falando;
    private volatile MenuEntrega menu;
    public MenuEntrega menu() { return menu; }
    public void fechar() { interlocutor=null; falas.clear(); clique=null; menu=null; falando=false; ate=0; opcoes=List.of(); pagina=Pagina.FALA; }
    public void conversar() {
        if (falando) { avancarFala(); return; }
        if (premioPendente()) { responder("Pegue sua recompensa no chão com J!"); return; }
        if(etapa>0 && carroca==1){perguntarCarroca();return;}
        if(atual()==null && !agenda){despedir();return;}
        if(etapa>0 && (fogoAtivo() || carroca==3 || contrato>=0)){principal();return;}
        if (procuraNico()) {
            falar("Precisa de trabalho? Fale com o Nico no ferro-velho, antes da barraca de frutas. Quando terminar a limpeza, vendo meu machado velho por 50 moedas.",false);
        } else if(faltaMachado()){
            falar("Nico me contou da praia. Meu velho machado ainda tem muito corte pela frente. Quer dar uma olhada?",false);
            opcoes=List.of(new Opcao("Ver machado",null),new Opcao("Depois",null));
            pagina=Pagina.LOJA;
        } else if (!apresentado && atual()!=null) {
            oferecer();
        } else {
            principal();
        }
    }
    String dicaLimpeza() {
        for (int i = 0; i < linhas(); i++) {
            if (entregue(i) < atual().meta)
                return pronta(main.Game.player) ? "Venda os recicláveis ao Nico no ferro-velho."
                        : main.Game.sceneManager.proximaLimpeza();
        }
        return "Compre o machado usado com o lenhador.";
    }
    public boolean falando() { return falando; }
    public boolean aulaDisponivel() { return atual()==Missao.TRONCOS && !premioPendente(); }
    public void ensinarCorte() {
        falar("Use o machado no tronco até a árvore tombar. Leve até 3 toras no ombro. Na longarina ao lado da minha casa, use J para descarregar.",false);
    }

    public boolean pedeTronco() {
        return temPedido() && atual().troncos() && entregues[0]<atual().meta;
    }
    public void depositouTronco() {
        if(!pedeTronco())return;
        entregues[0]++;
        responder("Troncos na longarina: "+entregues[0]+" / "+atual().meta);
        concluirSePronta();
    }
    void entregar(int linha, int slot) {
        Missao pedido=atual();
        if(etapa==0 || !temPedido() || linha<0 || linha>=linhas()) return;
        int n=pedido.meta-entregues[linha];
        if(n>0) {
            if(pedido.troncos() || slot<0 || slot==30 || slot>=40)return;
            var p=inventario.pilhaEntrega(slot);
            if(p==null || p.getTipo()!=item(linha))return;
            n=Math.min(n,p.getQuantidade());
            inventario.retirarEntrega(slot,n);
            entregues[linha]+=n;
            audios.Audio.tocarConfirmarMaterial();
        }
        concluirSePronta();
    }
    private void concluirSePronta(){
        if(!premioPendente())return;
        fechar();
        falar(AGRADECIMENTO,false);
        pagina=Pagina.AGRADECER;

    }

    // O lixo costeiro é finito. A reciclagem também vale para a limpeza.
    boolean reciclar(TipoItem tipo,int n) {
        int i=LIXO.indexOf(tipo);
        if(procuraNico() && i>=0)
            entregues[i]=Math.min(atual().meta,entregues[i]+n);
        return pagarLimpeza();
    }

    public boolean premioPendente() {
        if(!apresentado || etapa==0)return false;
        var pedido=atual();
        if(pedido==null)return false;
        for(int i=0;i<linhas();i++)if(entregues[i]<pedido.meta)return false;
        return true;
    }
    public ItemStack premio(){ return atual().recompensa(); }
    public String nomePremio(){ return atual().premio+(atual().pagamento()>0?" + "+atual().pagamento()+" moedas":""); }
    public void recolherPremio(){
        if(!premioPendente())return;
        int valor=atual().pagamento();
        if(valor>0){
            inventario.getEconomia().creditar(valor);
            audios.Audio.tocarMoeda();
        }
        if(atual().ferramenta==null) livros.add(atual());
        if(atual()==Missao.FOGO){lareiras=1;apresentarFogo=true;}
                etapa++;
        despedida=atual()==null;
        apresentado=false;
        java.util.Arrays.fill(entregues, 0);
        ate=0;
        audios.Audio.tocarRecompensa();
    }

    private void responder(String texto) {
        tempoFala=letras=0;
        resposta = texto;
        ate = System.nanoTime() + 3_000_000_000L;
    }
    String resposta() { return falando || System.nanoTime() < ate ? resposta : ""; }

    void salvar(DadosSave d) {
        bento.salvar(d);
        d.inteiro(CHAVE, etapa);
        d.logico("nico.limpezaPaga",limpezaPaga);
        d.logico("lenhador.ordemAntiga",ordemAntiga);
        d.inteiro("lenhador.lareiras",lareiras);
        d.logico("lenhador.apresentarFogo",apresentarFogo);
        d.logico("lenhador.agenda",agenda);
        d.logico("lenhador.despedida",despedida);
        d.inteiro("lenhador.carroca",carroca);
        d.inteiro("lenhador.contrato",contrato+1);
        d.logico("lenhador.ensinarMachado",ensinarMachado);
        for (var livro : etapas) if (livro.ferramenta==null)
            d.logico("lenhador.impresso."+livro.name(), !antigos.contains(livro));
        for(var livro:etapas)if(livro.ferramenta==null)d.logico("lenhador.livro."+livro.name(),livros.contains(livro));
        d.logico("lenhador.apresentado",apresentado);
        for (int i = 0; i < entregues.length; i++) d.inteiro("lenhador.entregue." + i, entregues[i]);
    }
    void carregar(DadosSave d) {
        bento.carregar(d);
        fechar();
        ensinarMachado=d.contem("lenhador.ensinarMachado") && d.logico("lenhador.ensinarMachado");
        apresentado=d.contem("lenhador.apresentado") && d.logico("lenhador.apresentado");
        etapa = d.intervalo(CHAVE, 0, etapas.length);
        limpezaPaga=d.contem("nico.limpezaPaga") && d.logico("nico.limpezaPaga");
        // Preserve o pedido em curso e as recompensas de partidas anteriores.
        ordemAntiga=d.contem("lenhador.ordemAntiga") ? d.logico("lenhador.ordemAntiga") : etapa>=2 && etapa<7;
        etapas=Missao.values();
        if(ordemAntiga) java.util.Collections.rotate(java.util.Arrays.asList(etapas).subList(2,7),-1);
        lareiras=d.contem("lenhador.lareiras")?d.intervalo("lenhador.lareiras",0,3):etapa>indice(Missao.FOGO)?3:0;
        apresentarFogo=d.contem("lenhador.apresentarFogo")&&d.logico("lenhador.apresentarFogo");
        agenda=d.contem("lenhador.agenda")&&d.logico("lenhador.agenda");
        despedida=d.contem("lenhador.despedida")&&d.logico("lenhador.despedida");
        carroca=d.contem("lenhador.carroca")?d.intervalo("lenhador.carroca",0,3):0;
        contrato=d.contem("lenhador.contrato")?d.intervalo("lenhador.contrato",0,SERVICOS.size())-1:-1;
        livros.clear();
        antigos.clear();
        for(int i=0;i<etapa;i++){
            var chave="lenhador.livro."+etapas[i].name();
            if(d.contem(chave) && d.logico(chave)) {
                livros.add(etapas[i]);
                String impresso="lenhador.impresso."+etapas[i].name();
                if (!d.contem(impresso) || !d.logico(impresso)) antigos.add(etapas[i]);
            }
        }
        for (int i = 0; i < entregues.length; i++)
            if (atual() == Missao.LIMPEZA) {
                // Partidas anteriores aceitavam entregas de até 140 por tipo.
                entregues[i] = Math.min(atual().meta, d.intervalo("lenhador.entregue." + i, 0, 140));
            } else {
                int meta = atual() == null || i >= linhas() ? 0 : atual().meta;
                int limiteAnterior = meta>0 && atual().material==TipoItem.MADEIRA ? meta*2 : meta;
                entregues[i] = Math.min(meta, d.intervalo("lenhador.entregue." + i, 0, limiteAnterior));
            }
        ate = 0;
    }
}
