package world;

import entidades.Player;
import inventario.Capitulo;
import inventario.DialogoLenhador;
import inventario.ItemStack;
import items.TipoItem;
import main.Game;
import objetos.Pedra;
import java.awt.*;
import static inventario.Capitulo.Marco.*;

public final class Rota {
    private Rota(){}
    private record Ponto(int x,String nome,TipoItem icone){}
    private static Ponto npc(int x,String nome){return new Ponto(x,nome,null);}
    private static final Ponto[] VILA={
        new Ponto(245,"Píer",TipoItem.GARRAFA_VIDRO),npc(608,"Lenhador"),
        new Ponto(970,"Cortes",TipoItem.LENHA),npc(1080,"Marceneiro"),new Ponto(1190,"Bancada",TipoItem.MADEIRA),
        new Ponto(1310,"Rio",TipoItem.MACHADO),npc(FerroVelho.NICO,"Nico"),
        npc(2670,"Alquimista"),npc(2860,"Alfaiate"),npc(3050,"Encanador"),
        npc(3240,"Eletricista"),npc(3808,"Mago"),npc(OficinaFerreiro.X,"Bento"),
        new Ponto(4440,"Reforçar",TipoItem.MACHADO),npc(4620,"Engenheiro"),
        new Ponto(4760,"Montanha",TipoItem.PICARRETA)};
    private static final Ponto[] CAIS={new Ponto(62,"Vilarejo",TipoItem.MADEIRA),
        npc(188,"Barqueiro"),new Ponto(318,"Caixa baixa",TipoItem.CAIXA_PAPELAO),
        new Ponto(490,"Caixote alto",TipoItem.CAIXA_PAPELAO)};
    private static final Ponto[] RIO={new Ponto(45,"Vilarejo",TipoItem.MADEIRA),npc(142,"Lenhador"),
        new Ponto(385,"Raiz",TipoItem.MACHADO),new Ponto(1440,"Flor",TipoItem.MADEIRA_FINA),
        new Ponto(1560,"Cristal",TipoItem.PO_DE_FERRO),new Ponto(1690,"Passarela",TipoItem.MADEIRA),
        new Ponto(2020,"Gema",TipoItem.PO_DE_FERRO),new Ponto(2190,"Montanha",TipoItem.PICARRETA)};
    private static final Ponto[] SERRA={new Ponto(40,"Vilarejo",TipoItem.MADEIRA),
        new Ponto(180,"Rochas",TipoItem.PEDRA),new Ponto(1020,"Mirante",TipoItem.PEDRA),
        new Ponto(1380,"Fissura",TipoItem.MINERIO_FERRO)};
    private static final Ponto[] NADA={};
    private static Ponto[] pontos(Scene s){
        if(s instanceof Pier)return CAIS;
        if(s instanceof RegiaoExploravel r)return switch(r.regiao){
            case VILAREJO -> VILA;
            case FLORESTA_DO_RIO -> RIO;
            case FLORESTA_DA_MONTANHA -> SERRA;
            default -> NADA;
        };
        return NADA;
    }
    private static Capitulo cap(){return Game.inventoryMenuAtivo.getInventory().capitulo;}
    public static boolean naVila(){return Game.sceneManager!=null && pontos(Game.sceneManager.getCurrentScene())==VILA;}
    private static int voo;
    static void quebrarCabo(){voo=42;}
    private static boolean pertoDaCabeca(Player p){
        return p.getHitbox().intersects(cap().quedaX()-42,cap().quedaY()-55,84,65);
    }
    static void desenharQuebra(Graphics g,Scene s,Player p){
        if(!ativa() || pontos(s)!=RIO || !cap().cabecaNoChao())return;
        var c=cap();
        int x=c.quedaX(), y=c.quedaY();
        double t=1-voo/42.0;
        if(voo>0){
            var cabo=(java.awt.Graphics2D)g.create();
            cabo.translate(x-22+105*t,y-45*(1-t)-168*t*(1-t)-10);
            cabo.rotate(4*Math.PI*t);
            cabo.drawImage(TipoItem.CABO_FORJADO.getSprite(),-16,-16,32,32,null);
            cabo.dispose();
        }
        double queda=Math.min(1,t*1.7);
        g.drawImage(TipoItem.PONTA_MACHADO.getSprite(),x-13,y-26-(int)(40*(1-queda*queda)),26,26,null);
        if(voo==0 && pertoDaCabeca(p)){
            g.setColor(new Color(44,26,34));g.fillRect(x-61,y-101,122,20);
            g.setColor(Color.WHITE);g.drawString("J  Pegar cabeça",x-55,y-86);
        }
    }
    public static boolean noRio(){return Game.sceneManager!=null && pontos(Game.sceneManager.getCurrentScene())==RIO;}
    public static boolean ativa(){return Game.inventoryMenuAtivo!=null && cap().ativo();}
    static boolean permite(SceneType tipo){
        if(ativa() && tipo==SceneType.FLORESTA_DA_MONTANHA && cap().etapa()<9){
            cap().avisar("Repare a passarela da Floresta do Rio primeiro.");return false;
        }
        return true;
    }
    private static int piso(Ponto[] a,int x){return a==CAIS?285:a==VILA?ArteVilarejo.SOLO.alturaEm(x):300;}
    private static Ponto perto(Scene s,Player p){
        var a=pontos(s);var h=p.getHitbox();
        for(var pt:a)if(visivel(pt) && Math.abs(h.getCenterX()-pt.x)<=45 && Math.abs(h.getMaxY()-piso(a,pt.x))<55)return pt;
        return null;
    }
    private static boolean visivel(Ponto pt){
        return switch(pt.nome){
            case "Passarela" -> cap().etapa()<9;
            case "Caixa baixa" -> !cap().tem(CAIXA);
            case "Cristal" -> !cap().tem(CRISTAL);
            case "Flor" -> !cap().tem(FLOR);
            case "Gema" -> !cap().tem(GEMA);
            default -> true;
        };
    }
    private static String nome(Ponto pt){
        return switch(pt.nome){
            case "Raiz" -> cap().tem(RAIZ)?"Vilarejo":"Raiz";
            case "Fissura" -> cap().etapa()>12?"Vilarejo":"Fissura";
            case "Passarela" -> "Passarela";
            default -> pt.nome;
        };
    }
    public static boolean interagir(Scene s,Player p){
        if(!ativa() || s instanceof WorldMap || Game.inventoryMenuAtivo.getInventory().jornada().falando())return false;
        var c=cap();
        if(pontos(s)==RIO && c.cabecaNoChao() && pertoDaCabeca(p)){
            if(voo==0)c.pegarCabeca();
            return true;
        }
        if(c.tempo>0){c.tempo=0;return true;}
        if(s instanceof RegiaoExploravel vila && vila.pertoDaCarroca(p) && !p.segurando && !p.temTransporteTroncos()){
            p.iniciarIdleAoEntrar();
            Game.inventoryMenuAtivo.getInventory().jornada().oferecerCarrocaNico();
            return true;
        }
        var pt=perto(s,p);
        if(pt==null || p.segurando || p.temTransporteTroncos() || p.estaPuxandoCarroca())return false;
        if(s instanceof Pier && s.temItemColetavel(p) && c.etapa()!=5)return false;
        String n=nome(pt);
        SceneType destino=switch(n){
            case "Píer" -> SceneType.PIER;
            case "Vilarejo" -> SceneType.VILAREJO;
            case "Rio" -> SceneType.FLORESTA_DO_RIO;
            case "Montanha" -> SceneType.FLORESTA_DA_MONTANHA;
            default -> null;
        };
        if(destino!=null){Game.sceneManager.changeScene(destino);return true;}
        if(n.equals("Lenhador") && pontos(s)==VILA && !c.noPrologo()){
            p.iniciarIdleAoEntrar();
            Game.inventoryMenuAtivo.getInventory().jornada().conversarLenhador();
            return true;
        }
        if(n.equals("Nico")){
            p.iniciarIdleAoEntrar();
            Game.inventoryMenuAtivo.getInventory().jornada().conversarNico();
            return true;
        }
        if(c.noPrologo() && pt.icone==null){
            p.iniciarIdleAoEntrar();
            String dica=switch(n){
                case "Lenhador" -> "Quer trabalho? Procure o Nicolas no ferro-velho, à direita da minha casa.";
                case "Barqueiro" -> "Nicolas paga pelo que a maré traz. Vá ao ferro-velho no vilarejo.";
                case "Bento" -> "Está atrás de serviço? Desça a ladeira e procure Nicolas junto às bombas de combustível.";
                default -> "Nicolas precisa de ajuda com a reciclagem. Fale com ele junto às bombas do ferro-velho.";
            };
            Game.inventoryMenuAtivo.getInventory().jornada().iniciarConversa(n,dica);return true;
        }
        if(c.agir(n)){
            if(pt.icone==null)conversar(p,n);
            return true;
        }

        if(n.equals("Bento")){
            if(c.tem(PICARETA_USADA) && Game.inventoryMenuAtivo.getInventory().recuperar(TipoItem.PICARRETA))return true;
            if(c.oferta(TipoItem.PICARRETA))return Game.inventoryMenuAtivo.abrirLojaFerreiro();
            return false;
        }
        c.avisar("Estude minhas técnicas na aba amarela de Profissões.");
        conversar(p,n);
        return true;
    }
    private static void conversar(Player p,String nome){
        var c=cap();
        String frase=c.fala;
        if(frase.startsWith(nome+" • "))frase=frase.substring(nome.length()+3);
        if(c.cena!=14)c.tempo=0;
        else c.fala="";
        p.iniciarIdleAoEntrar();
        Game.inventoryMenuAtivo.getInventory().jornada().iniciarConversa(nome,frase);
    }

    // A vila já atualiza e desenha o diálogo em RegiaoExploravel.
    public static boolean conversaExterna(Scene s){
        return ativa() && (pontos(s)==CAIS || pontos(s)==RIO)
                && Game.inventoryMenuAtivo.getInventory().jornada().falando();
    }

    private static void lixo(Scene s,TipoItem t,int x,int n,int piso){
        if(s.coletorItens.temNaFaixa(t,x,x+24*n))return;
        for(int i=0;i<n;i++){
            var item=new items.ItemColetavel(x+i*24,piso-24,new ItemStack(t,1));
            item.posicionarNaCosta(piso,false,0);s.coletorItens.adicionar(item);
        }
    }
    public static void tick(Scene s,Player p){
        if(!ativa())return;
        var c=cap();
        if(Game.inventoryMenuAtivo.getInventory().jornada().falando())return;
        if(c.tempo>0 && !Game.inventoryMenuAtivo.estaAberto()){
            if(pontos(s)==VILA && (c.fala.startsWith("Nico • ") || c.fala.startsWith("Bento • "))
                    || pontos(s)==RIO && c.fala.startsWith("Lenhador • ")){
                conversar(p,c.fala.substring(0,c.fala.indexOf(" • ")));
                return;
            }
            c.tempo--;
        }
        var a=pontos(s);
        int x=(int)p.getHitbox().getCenterX();
        if(a==VILA)c.ver(ABERTURA);
        if(a==CAIS && c.proximaMare--<=0){
            c.proximaMare=1200;
            if(!c.tem(CAIS_INICIAL)){
                int i=0;
                for(var item:s.coletorItens.lixoCosteiro()){
                    if(item.getX()>=550)continue;
                    item.setX(845+(i++*41)%610);
                    item.posicionarNaCosta(311,true,0);
                }
                c.ver(CAIS_INICIAL);
            }
            lixo(s,TipoItem.LATINHA,92,5,285);lixo(s,TipoItem.GARRAFA_VIDRO,248,3,285);


        }
        if(a==CAIS && x>190)c.ver(PLATAFORMA);
        if(a==RIO){
            if(voo>0)voo--;
            if(x>100)c.ver(VIU_RAIZ);
            c.ver(ARVORES);
            var bosque=((SceneRecursos)s).objetos;
            if(bosque.stream().noneMatch(o->o instanceof objetos.arvores.ArvoreQuadrada arv && arv.getEstado()==objetos.arvores.ArvoreQuadrada.Estado.EM_PE)){
                for(int i=0;i<5;i++)bosque.add(new objetos.arvores.ArvoreQuadrada(400+i*240,76,160,112,null));
            }
            if(x>1380)c.ver(PONTE);
            if(x>1720 && c.etapa()<9)p.setX(p.getX()+1720-x);
        }
        if(a==SERRA){
            if(x>550)c.ver(VEIO);
            if(x>780)c.ver(VIU_MIRANTE);
            if(x>1120)c.ver(VIU_FISSURA);
            boolean comum=c.etapa()==9;
            if((comum || c.etapa()==11) && ((SceneRecursos)s).objetos.stream().noneMatch(o->o instanceof Pedra pedra &&
                    !o.estaDestruido() && (comum?pedra.getMinerio()==null:pedra.getMinerio()==TipoItem.MINERIO_FERRO))){
                for(int i=0;i<3;i++)((SceneRecursos)s).objetos.add(new Pedra((comum?260:710)+110*i,268,comum?Pedra.Veio.COMUM:Pedra.Veio.FERRO));
            }
        }
    }
    static int minerar(Scene s,Pedra pedra){
        if(!ativa() || pontos(s)!=SERRA)return 0;
        return cap().reservar(pedra.getMinerio()!=null);
    }
    static boolean podeGolpear(objetos.Objeto obj,TipoItem t){
        if(!ativa())return true;
        if(cap().bloqueada(t))return false;
        if(t==TipoItem.MACHADO && cap().etapa()==3 && !noRio() && obj instanceof objetos.arvores.ArvoreQuadrada)return false;
        if(obj instanceof Pedra pedra && pedra.getMinerio()!=null && cap().etapa()<11){
            cap().avisar("Este veio exige uma picareta reforçada.");return false;
        }
        return true;
    }
    static void cenario(Graphics g,Scene s){
        if(!ativa())return;
        var a=pontos(s);var c=cap();
        if(a==RIO){
            g.setColor(new Color(32,87,115));g.fillRect(1740,300,220,140);
            for(int i=0;i<12;i++){
                g.setColor(new Color(47,139,155));
                g.fillRect(1744+(i*37)%201,322+(i*29)%44,16,3);
            }
            for(int x=1734;x<=1954;x+=55){
                if(x!=1734 && x!=1954 && c.etapa()<9)continue;
                g.setColor(new Color(60,39,37));g.fillRect(x,259,12,92);
                g.setColor(new Color(158,96,61));g.fillRect(x+2,261,6,86);
                g.setColor(new Color(225,170,96));g.fillRect(x,260,12,4);
                if(x<1954 && c.etapa()>8){
                    g.setColor(new Color(74,42,33));g.fillRect(x+10,269,46,8);
                    g.setColor(new Color(179,110,62));g.fillRect(x+10,270,46,4);
                }
            }
            for(int i=0;i<10;i++){
                g.setColor(new Color(89,193,194));g.fillRect(1740+i*22,302+(i%3)*5,16,3);
                if(c.etapa()>8){
                    g.setColor(new Color(69,40,34));g.fillRect(1740+i*22,300,22,16);
                    g.setColor(new Color(189,125,65));g.fillRect(1741+i*22,300,20,11);
                }
            }
        }

        String alvo=c.prioridade();
        for(var pt:a){
            int x=pt.x,y=piso(a,x);
            if(alvo.equals(pt.nome) && (a==VILA || a==CAIS))
                inventario.MenuMissoes.desenharExclamacao(g,x-6,y-119);
            if(pt.icone==null){
                switch(pt.nome){
                    case "Nico","Bento" -> {}
                    case "Lenhador" -> {if(a==RIO)DialogoLenhador.personagem(g,x,y);}
                    default -> artesao(g,x,y,pt.nome);
                }
                continue;
            }
            if(!visivel(pt))continue;
            if(pt.nome.equals("Bancada") || pt.nome.equals("Cortes")){
                g.setColor(new Color(50,27,25));g.fillRect(x-32,y-36,64,12);
                g.fillRect(x-28,y-24,10,24);g.fillRect(x+16,y-24,10,24);
                g.setColor(new Color(193,122,69));g.fillRect(x-30,y-34,60,5);
                g.drawImage(pt.icone.getSprite(),x-20,y-54,26,18,null);
                g.drawImage(TipoItem.SERROTE.getSprite(),x+3,y-56,27,22,null);
                continue;
            }
            boolean alto=pt.nome.equals("Caixote alto")||pt.nome.equals("Mirante");
            if(alto){
                g.setColor(new Color(71,42,38));g.fillRect(x-30,y-94,60,10);g.fillRect(x+21,y-90,8,90);
                if(c.tem(a==CAIS?BAU_ALTO:MIRANTE)){
                    g.setColor(new Color(193,133,75));
                    for(int i=-10;i<=10;i+=20)g.fillRect(x+i,y-94,4,94);
                    for(int i=0;i<8;i++)g.fillRect(x-10,y-91+i*12,24,4);
                }
                y-=94;
            }
            if(pt.nome.equals("Cristal") || pt.nome.equals("Gema")){
                g.setColor(new Color(36,54,78));
                g.fillPolygon(new int[]{x-14,x,x+14,x+8,x-9},new int[]{y-22,y-43,y-22,y,y},5);
                g.setColor(pt.nome.equals("Cristal")?Color.CYAN:new Color(216,142,255));
                g.fillPolygon(new int[]{x-10,x,x+10,x+5,x-5},new int[]{y-22,y-38,y-22,y-3,y-3},5);
                g.setColor(Color.WHITE);g.fillRect(x-5,y-26,4,12);continue;
            }
            if(pt.nome.equals("Flor")){
                g.setColor(new Color(36,105,61));g.fillRect(x-2,y-18,5,18);g.fillRect(x-9,y-9,16,4);
                g.setColor(Color.PINK);g.fillRect(x-9,y-24,18,7);g.fillRect(x-3,y-30,7,18);
                g.setColor(Color.YELLOW);g.fillRect(x-2,y-23,5,5);continue;
            }
            if(pt.nome.equals("Raiz") && !c.tem(RAIZ)){
                for(int i=0;i<7;i++){
                    g.setColor(new Color(61,36,26));g.fillRect(x-45+i*12,y-10-i*4,18,10+i*4);
                    g.setColor(new Color(129,71,39));g.fillRect(x-43+i*12,y-8-i*4,14,5+i*4);
                }
            }
            if(pt.nome.equals("Fissura")){
                g.setColor(new Color(46,39,59));g.fillRoundRect(x-43,y-110,86,110,30,28);
                g.setColor(c.etapa()>12?Color.CYAN:Color.GRAY);
                g.drawPolyline(new int[]{x,x+13,x-8,x+14,x},new int[]{y-109,y-80,y-65,y-42,y-4},5);
            }
            if(pt.nome.equals("Caixa baixa") || pt.nome.equals("Caixote alto")){
                if(alto && c.tem(BAU_ALTO))continue;
                g.setColor(new Color(61,37,34));g.fillRect(x-19,y-31,38,31);
                g.setColor(new Color(181,106,61));g.fillRect(x-16,y-28,32,25);
                g.setColor(new Color(101,61,42));g.fillRect(x-13,y-28,4,25);g.fillRect(x+9,y-28,4,25);
                g.fillRect(x-16,y-24,32,4);g.fillRect(x-16,y-9,32,4);continue;
            }
            g.setColor(new Color(55,32,28));g.fillRect(x-4,y-38,8,38);g.fillRect(x-18,y-58,36,34);
            g.setColor(new Color(178,108,60));g.fillRect(x-16,y-56,32,30);
            g.drawImage(pt.icone.getSprite(),x-12,y-53,24,24,null);
        }
    }
    private static void artesao(Graphics g,int x,int y,String n){
        Color tinta=new Color(Color.HSBtoRGB(Math.floorMod(n.hashCode(),360)/360f,.58f,.68f));
        g.setColor(new Color(49,29,35));g.fillRect(x-14,y-35,28,35);g.fillRect(x-12,y-60,24,27);
        g.setColor(new Color(235,157,106));g.fillRect(x-10,y-55,20,20);
        g.setColor(Color.BLACK);g.fillRect(x-7,y-49,2,7);g.fillRect(x+2,y-49,2,7);
        g.setColor(tinta.darker());g.fillRect(x-10,y-62,20,7);g.fillRect(x-16,y-56,29,4);
        g.setColor(tinta);g.fillRect(x-12,y-33,24,20);
        g.setColor(tinta.darker());g.fillRect(x-7,y-33,3,14);g.fillRect(x+6,y-33,3,14);
        g.setColor(new Color(235,157,106));g.fillRect(x-14,y-22,5,6);g.fillRect(x+9,y-22,5,6);
        if(n.equals("Mago") || n.equals("Alquimista")){
            g.setColor(n.equals("Mago")?new Color(72,47,112):new Color(20,112,97));
            for(int i=0;i<6;i++)g.fillRect(x-3-i*2,y-76+i*4,6+i*4,4);
            g.fillRect(x-17,y-55,34,4);g.fillRect(x-15,y-19,30,12);
            g.setColor(Color.YELLOW);g.fillRect(x-2,y-31,4,6);
            if(n.equals("Mago")){g.setColor(Color.LIGHT_GRAY);g.fillRect(x-10,y-39,18,10);g.fillRect(x-7,y-29,12,6);}
        }else if(n.equals("Barqueiro")){
            g.setColor(Color.WHITE);g.fillRect(x-10,y-61,20,6);g.fillRect(x-10,y-29,20,3);g.fillRect(x-10,y-23,20,3);
        }else{
            var ferramenta=switch(n){
                case "Engenheiro" -> TipoItem.ENGRENAGEM_PRINCIPAL;
                case "Eletricista" -> TipoItem.LAMPIAO;
                case "Alfaiate" -> TipoItem.CORREIA_DE_COMANDO;
                case "Encanador" -> TipoItem.BALDE_METAL;
                default -> TipoItem.SERROTE;
            };
            g.drawImage(ferramenta.getSprite(),x+6,y-26,18,18,null);
        }
        g.setColor(new Color(241,193,125));g.fillRect(x-12,y-17,24,3);
        g.setColor(new Color(92,60,50));g.fillRect(x-12,y-10,9,8);g.fillRect(x+3,y-10,9,8);
    }
    public static void render(Graphics g,Scene s,Player p){
        if(conversaExterna(s)){
            DialogoLenhador.desenhar(g,0,0,false,p,Game.inventoryMenuAtivo.getInventory().jornada());
            return;
        }
        if(!ativa() || s instanceof WorldMap || Game.inventoryMenuAtivo.getInventory().jornada().falando())return;
        var c=cap();var pt=perto(s,p);
        if(c.tem(INFUSAO) && Game.inventoryMenuAtivo.getHotbar().getItem(0)!=null && Game.inventoryMenuAtivo.getHotbar().getItem(0).getTipo()==TipoItem.MACHADO){
            var meio=s.getCentroPlayerNaTela(p);
            for(int r=12;r<=76;r+=8){g.setColor(new Color(255,219,115,8));g.fillOval(meio.x-r,meio.y-r,2*r,2*r);}
        }
        if(s instanceof Pier && s.temItemColetavel(p) && c.etapa()!=5)pt=null;
        if(pt!=null && c.tempo==0 && pt.icone==null && !pt.nome.equals("Bento")){
            if(!pt.nome.equals("Nico") && !(pt.nome.equals("Lenhador") && pontos(s)==VILA))
                DialogoLenhador.conversa(g,(int)((pt.x-s.getCameraRenderX())*s.getZoom()),(int)((piso(pontos(s),pt.x)-90-s.getCameraRenderY())*s.getZoom()));
        }else if(pt!=null && c.tempo==0){
            String dica=nome(pt);
            if(dica.equals("Bento")){
                if(c.etapa()==6)dica="Reparar machado   −12";
                else if(c.etapa()==10 && c.tem(REFORCO))dica="Reforçar picareta   −8";
                else if(c.etapa()>=7 && c.bloqueada(TipoItem.MACHADO) || c.etapa()>=11 && c.bloqueada(TipoItem.PICARRETA))dica="Reparar   −4";
                else return;
            }
            if(dica.equals("Reforçar"))dica="Reforçar machado   −10 e 2 minérios";
            texto(g,"J   "+dica,263);
        }
        if(c.tempo>0 && c.cena==14){
            int w=Math.min(180,(270-c.tempo)*3);
            Game.sceneManager.getWorldMap().mapaDosSelos(g);
            g.setColor(new Color(24,23,44,105));g.fillRect(195,104,250,105);
            g.setColor(Color.ORANGE);g.drawLine(230,175,230+w,175-w/4);
            for(int x:new int[]{230,410}){int y=x==230?175:130;g.drawOval(x-12,y-12,24,24);g.drawRect(x-6,y-6,12,12);}
        }
        if(c.tempo>0 && !c.fala.isEmpty())texto(g,c.fala+"   [J]",50);
    }
    private static void texto(Graphics g,String msg,int y){
        g.setFont(new Font("SansSerif",Font.BOLD,11));
        int w=g.getFontMetrics().stringWidth(msg);
        inventario.Hotbar.desenharFundoPainel(g,307-w/2,y-17,w+26,26);
        g.setColor(new Color(60,40,25));g.drawString(msg,320-w/2,y);
    }
}
