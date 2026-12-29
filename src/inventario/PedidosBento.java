package inventario;

import items.TipoItem;
import save.DadosSave;
import java.util.List;

final class PedidosBento {
    record Material(TipoItem tipo,int meta) {}
    record Pedido(String nome,int pagamento,List<Material> materiais) {}
    static final List<Pedido> LISTA=List.of(
        new Pedido("Reparo da fornalha",40,List.of(new Material(TipoItem.PEDRA,10),new Material(TipoItem.CARVAO,5))),
        new Pedido("Ferro para ferramentas",75,List.of(new Material(TipoItem.MINERIO_FERRO,8),new Material(TipoItem.CARVAO,6))),
        new Pedido("Peças de cobre",100,List.of(new Material(TipoItem.MINERIO_COBRE,10),new Material(TipoItem.CARVAO,8))),
        new Pedido("Reforço da oficina",150,List.of(new Material(TipoItem.PEDRA,15),new Material(TipoItem.MINERIO_FERRO,12),
            new Material(TipoItem.MINERIO_COBRE,6),new Material(TipoItem.CARVAO,10))));
    int etapa;
    boolean aceito;
    final int[] entregues=new int[4];

    Pedido atual(){return etapa<LISTA.size()?LISTA.get(etapa):null;}
    Material material(int linha){return atual().materiais().get(linha);}
    int entregar(Inventory inv,int linha,int slot){
        if(!aceito || atual()==null || slot<0 || slot>=40 || slot==30)return 0;
        var p=inv.pilhaEntrega(slot);
        var material=material(linha);
        if(p==null || p.getTipo()!=material.tipo())return 0;
        int n=Math.min(p.getQuantidade(),material.meta()-entregues[linha]);
        if(n<=0)return 0;
        inv.retirarEntrega(slot,n);
        entregues[linha]+=n;
        audios.Audio.tocarConfirmarMaterial();
        for(int i=0;i<atual().materiais().size();i++)if(entregues[i]<material(i).meta())return 0;
        int premio=atual().pagamento();
        inv.getEconomia().creditar(premio);
        etapa++;
        aceito=false;
        java.util.Arrays.fill(entregues,0);
        audios.Audio.tocarMoeda();
        return premio;
    }

    void salvar(DadosSave d){
        d.inteiro("bento.etapa",etapa);
        d.logico("bento.aceito",aceito);
        for(int i=0;i<entregues.length;i++)d.inteiro("bento.entregue."+i,entregues[i]);
    }

    void carregar(DadosSave d){
        etapa=d.contem("bento.etapa")?d.intervalo("bento.etapa",0,LISTA.size()):0;
        aceito=atual()!=null && d.contem("bento.aceito") && d.logico("bento.aceito");
        java.util.Arrays.fill(entregues,0);
        if(aceito)for(int i=0;i<atual().materiais().size();i++)
            entregues[i]=d.intervalo("bento.entregue."+i,0,material(i).meta());
    }
}
