import entidades.Player;
import inventario.*;
import items.*;
import plataformas.Plataforma;
import java.util.*;
import java.lang.reflect.Field;
public class ProtectedEquipmentDropCheck {
 static class TestPlayer extends Player {
  TestPlayer() { super(100,231,32,64,null); }
  public void animation() {}
  public void animationMap() {}
 }
 public static void main(String[] args) throws Exception {
  try {
   LGrid lateral = new LGrid();
   Hotbar hotbar = new Hotbar(lateral);
   ItemStack arma = new ItemStack(TipoItem.MACHADO,1);
   lateral.setItem(0,arma);
   TestPlayer player = new TestPlayer();
   ColetorItens coletor = new ColetorItens();
   var chao = List.of(new Plataforma(0,295,800,16));
   Field campo = ColetorItens.class.getDeclaredField("itens"); campo.setAccessible(true);
   coletor.solicitarDescarte(0); coletor.tick(player,hotbar,chao);
   coletor.setDescarteContinuo(true);
   for(int i=0;i<120;i++) coletor.tick(player,hotbar,chao);
   if(hotbar.getItem(0)!=arma || lateral.getItem(0)!=arma || arma.getQuantidade()!=1
       || !((List<?>)campo.get(coletor)).isEmpty()) throw new AssertionError("Equipamento descartado");
   hotbar.setItem(1,new ItemStack(TipoItem.PEDRA,5)); hotbar.selecionar(1);
   for(int i=0;i<12;i++) coletor.tick(player,hotbar,chao);
   if(((List<?>)campo.get(coletor)).isEmpty()) throw new AssertionError("Descarte comum bloqueado");
   int quantidade=((List<?>)campo.get(coletor)).size(); hotbar.selecionar(0);
   for(int i=0;i<120;i++) coletor.tick(player,hotbar,chao);
   if(((List<?>)campo.get(coletor)).size()!=quantidade || hotbar.getItem(0)!=arma)
       throw new AssertionError("Trocar para slot zero durante descarte remove arma");
   System.out.println("PASS: slot 0 protegido em descarte unico, continuo e troca de slot; demais slots funcionam.");
  } finally { audios.Audio.fechar(); }
 }
}
