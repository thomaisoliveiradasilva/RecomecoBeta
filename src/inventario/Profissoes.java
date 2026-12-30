package inventario;

import java.awt.*;
import java.awt.event.KeyEvent;
import items.TipoItem;
import save.DadosSave;
import static items.TipoItem.*;
import static inventario.Capitulo.Marco.*;

public final class Profissoes {
    private static final String[] NOMES={"Marceneiro","Ferreiro","Alfaiate","Encanador","Eletricista","Engenheiro","Alquimista"};
    private static final String[][] RAMOS={
        {"Cortes de madeira","Tábuas","Encaixes"},{"Metalurgia","Fundição","Têmpera"},
        {"Costura","Remendos","Forro"},{"Hidráulica","Conexões","Vedação"},
        {"Circuitos","Fiação","Luz"},{"Mecânica","Eixos","Transmissão"},{"Extratos","Essência","Infusão"}};
    private static final TipoItem[] ICONES={MACHADO,PICARRETA,LINHA,BALDE_METAL,LAMPIAO,ENGRENAGEM_PRINCIPAL,PO_DE_FERRO};
    private final int[] xp=new int[21];
    private int oficio,ramo,brilho;
    boolean foco,segurando;
    private int indice(){return oficio*3+ramo;}
    private static int custo(int i){return i%3==0?20:30;}
    private boolean pronta(int i){return xp[i]==custo(i);}
    int bonus(TipoItem t){
        int oficio=switch(t){
            case TABUA,MADEIRA,BALDE_MADEIRA -> 0;
            case AMOLADOR, BARRA_FERRO, BARRA_COBRE -> 1;
            case CORREIA_DE_COMANDO -> 2;
            case BALDE_METAL -> 3;
            case TOCHA,LAMPIAO -> 4;
            case ENGRENAGEM_PRINCIPAL,MOTOR_SERRA,MOTOR_SERRA_REFORCADO,MOTOR_SERRA_INDUSTRIAL -> 5;
            case PO_DE_CARVAO,PO_DE_PEDRA -> 6;
            default -> -1;
        };
        return oficio<0?0:nivel(oficio);
    }
    public boolean cortes(){return pronta(0);}
    int nivel(int i){return (pronta(i*3)?(i==0?2:1):0)+(pronta(i*3+1)?1:0)+(pronta(i*3+2)?1:0);}
    void tecla(int t){
        if(brilho>0)return;
        segurando=false;
        switch(t){
            case KeyEvent.VK_K,KeyEvent.VK_ESCAPE -> foco=false;
            case KeyEvent.VK_W,KeyEvent.VK_UP -> oficio=(oficio+6)%7;
            case KeyEvent.VK_S,KeyEvent.VK_DOWN -> oficio=(oficio+1)%7;
            case KeyEvent.VK_A,KeyEvent.VK_LEFT -> ramo=Math.max(0,ramo-1);
            case KeyEvent.VK_D,KeyEvent.VK_RIGHT -> ramo=Math.min(2,ramo+1);
            case KeyEvent.VK_U -> segurando=true;
        }
    }
    void tick(Experiencia e){
        if(brilho>0)brilho--;
        int i=indice();
        if(!foco||!segurando||pronta(i)||ramo!=0&&!pronta(oficio*3))return;
        if(e.investir() && ++xp[i]==custo(i)){brilho=54;segurando=false;audios.Audio.tocarConcluirFabricacao();}
    }
    void salvar(DadosSave d){for(int i=0;i<xp.length;i++)d.inteiro("oficio."+i,xp[i]);}
    void carregar(DadosSave d){
        for(int i=0;i<xp.length;i++)xp[i]=d.contem("oficio."+i)?d.intervalo("oficio."+i,0,custo(i)):0;
        foco=segurando=false;brilho=0;
    }
    void render(Graphics g,Experiencia e){
        MenuMissoes.desenharFundo(g,"Profissões");
        Graphics d=g.create();
        d.translate(MenuMissoes.x(),MenuMissoes.y());
        d.setFont(new Font("SansSerif",1,11));
        for(int i=0;i<10;i++){
            int x=i<5?35:206,y=34+i%5*33;
            boolean ocupacao=i<7;
            int ramoAtual=i-7;
            boolean marcado=ocupacao?i==oficio:ramoAtual==ramo;
            if(marcado)graficos.SeletorAnimado.desenhar(d,new Rectangle(x,y,137,32),MenuMissoes.OURO);
            d.setColor(MenuMissoes.OURO);
            if(ocupacao){
                MenuMissoes.desenharImagem(d,ICONES[i].getSprite(),x+7,y+6,19,19);
                d.drawString(NOMES[i],x+31,y+20);
                d.drawString(""+nivel(i),x+118,y+20);
            }else{
                int k=oficio*3+ramoAtual;
                d.setFont(d.getFont().deriveFont(10f));
                d.drawString(RAMOS[oficio][ramoAtual],x+9,y+15);
                d.setColor(new Color(109,71,56));d.fillRect(x+9,y+21,117,4);
                d.setColor(MenuMissoes.OURO);d.fillRect(x+9,y+21,117*xp[k]/custo(k),4);
            }
        }
        d.setColor(MenuMissoes.TINTA);
        d.setFont(d.getFont().deriveFont(12f));
        d.drawString(NOMES[oficio],398,34);
        MenuMissoes.desenharImagem(d,ICONES[oficio].getSprite(),442,49,43,43);
        d.setFont(d.getFont().deriveFont(11f));
        int i=indice();
        MenuMissoes.paragrafo(d,RAMOS[oficio][ramo],398,116,132);
        d.drawString(pronta(i)?"Aprendida":ramo>0&&!pronta(oficio*3)?"Bloqueada":xp[i]+" / "+custo(i)+" XP",398,151);
        MenuMissoes.paragrafo(d,i==0?"Tronco cortado e lenha para fogo.":"Ganhe XP extra ao fabricar itens deste ofício.",398,176,132);
        d.drawString("Reserva   "+e.getTotal()+" XP",398,249);
        for(int j=0;j<7;j++){
            int cx=39+j*49;
            MenuMissoes.desenharImagem(d,ICONES[j].getSprite(),cx,285,22,22);
            d.drawString("Nv. "+nivel(j),cx-3,322);
        }
        d.setFont(d.getFont().deriveFont(10f));
        TeclasMenu.linha(d,foco?"U   Investir    K   Voltar":"J   Escolher profissão",399,267);
        if(foco){
            d.setColor(MenuMissoes.TINTA);
            d.drawString("W/S   Ofício",398,218);
            d.drawString("A/D   Técnica",398,231);
        }
        for(int j=0;j<7;j++){
            int cx=35+j*31;
            MenuMissoes.desenharImagem(d,ICONES[j].getSprite(),cx+2,225,22,22);
            if(j==oficio)graficos.SeletorAnimado.desenhar(d,new Rectangle(cx-1,223,29,29),MenuMissoes.OURO);
        }
        for(int j=0;j<3;j++){
            int cx=252+j*31;
            d.setColor(MenuMissoes.TINTA);
            d.drawString(pronta(oficio*3+j)?"✓":""+(1+j),cx+10,241);
            if(j==ramo)graficos.SeletorAnimado.desenhar(d,new Rectangle(cx-1,223,29,29),MenuMissoes.OURO);
        }
        if(brilho>0){
            double t=1-brilho/54.;
            d.setColor(new Color(255,248,197,Math.max(0,brilho-40)*12));d.fillRect(20,27,335,230);
            for(int j=0;j<(i==0?2:1);j++){
                double a=12*t+Math.PI*j;
                int cx=(int)(270*(1-t)+(50+49*oficio)*t+35*(1-t)*Math.cos(a));
                int cy=(int)((115+33*ramo)*(1-t)+296*t+35*(1-t)*Math.sin(a));
                d.drawImage((i==0?(j==0?MADEIRA:LENHA):ICONES[oficio]).getSprite(),cx-12,cy-12,24,24,null);
            }
        }
        d.dispose();
    }
}
