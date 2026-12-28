package save;
public class VidaCheck {
 public static void main(String[] args) {
  var d=new DadosSave();
  assert SaveManager.vidaSalva(d)==20;
  for(int n=0;n<=100;n++){ d.inteiro("jogador.vida",n); assert SaveManager.vidaSalva(d)==(n+4)/5; }
  d.inteiro("jogador.vidaMaxima",20);
  for(int n=0;n<=20;n++){ d.inteiro("jogador.vida",n); assert SaveManager.vidaSalva(d)==n; }
  System.out.println("OK vida");
 }
}
