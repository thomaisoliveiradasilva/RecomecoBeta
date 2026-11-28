import entidades.Player;
import graficos.Spritsheet;
import inventario.*;
import items.*;
import objetos.*;
import world.*;
import main.Game;
import java.util.*;

class ResourceDropCheck {
    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Game.sprite = new Spritsheet("/res/Spritesheetudo1.0.png");
        for (TipoItem tipo : new TipoItem[]{TipoItem.BAMBU, TipoItem.PEDRA, TipoItem.MADEIRA_FINA}) {
            Player p = new Player(100, 231, 16, 32, null);
            Hotbar h = new Hotbar(); p.setHotbar(h);
            ForestBambu cena = new ForestBambu(p, h);
            var campo = Scene.class.getDeclaredField("coletorItens"); campo.setAccessible(true);
            ColetorItens coletor = (ColetorItens) campo.get(cena);
            var lista = ColetorItens.class.getDeclaredField("itens"); lista.setAccessible(true);
            List<ItemColetavel> itens = (List<ItemColetavel>) lista.get(coletor);
            itens.clear(); cena.objetos.clear();
            Objeto alvo = tipo == TipoItem.BAMBU ? new Bambu(200,-121,16,208,null)
                    : tipo == TipoItem.PEDRA ? new Pedra(200,263,16,16,null)
                    : new Caixa(200,263,16,16,null);
            cena.objetos.add(alvo);
            ItemStack ferramenta = new ItemStack(tipo == TipoItem.PEDRA ? TipoItem.PICARRETA : TipoItem.MACHADO,1);
            alvo.receberGolpe(ferramenta); cena.tick();
            check(itens.isEmpty(), "Drop antes de destruir");
            for(int i=0;i<4;i++) alvo.receberGolpe(ferramenta);
            for(int i=0;i<30 && !cena.objetos.isEmpty();i++) cena.tick();
            int total = tipo == TipoItem.BAMBU ? 10 : 5;
            check(itens.size()==total, "Quantidade: " + tipo);
            check(itens.stream().allMatch(item -> item.getTipo()==tipo && item.estaEmLancamento()), "Tipo/arco");
            for(int i=0;i<40;i++) cena.tick();
            check(itens.size()==total, "Drop duplicado");
            check(itens.stream().map(ItemColetavel::getX).distinct().count()==total, "Destinos repetidos");
            check(itens.stream().allMatch(item -> item.getY()==263 && !item.estaEmLancamento()), "Pouso");
            while(!itens.isEmpty()) {
                ItemColetavel item = itens.get(0);
                p.setX(item.getX()-20); p.setY(231); p.direcaoAtual=p.direita;
                coletor.solicitarColeta();
                int antes=itens.size();
                for(int t=0;t<45;t++) cena.tick();
                check(itens.size()<antes, "Coleta falhou: " + tipo);
            }
            int recebido=0;
            for(int i=1;i<Hotbar.TOTAL_SLOTS;i++) {
                ItemStack pilha=h.getItem(i);
                if(pilha!=null && pilha.getTipo()==tipo) recebido+=pilha.getQuantidade();
            }
            check(recebido==total,"Quantidade no inventario");
        }
        audios.Audio.fechar();
        System.out.println("PASS: 10 bambus, 5 pedras, 5 madeiras; arcos, destinos distintos, pouso, coleta e nenhum drop duplicado.");
    }
}
