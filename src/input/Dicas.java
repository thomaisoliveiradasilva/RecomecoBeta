package input;

import java.util.regex.Pattern;

public final class Dicas {
    private Dicas() {}
    private static volatile boolean xbox;
    public static boolean xbox(){return xbox;}
    static void controle(){xbox=true;}
    static void teclado(){xbox=false;}
    private static final Pattern COMANDO=Pattern.compile("(?<![\\p{L}0-9])(?:J */ *A|K */ *B|B */ *K|U */ *Y|I */ *Y|W/S|WASD|Backspace|BACKSPACE|Space|SPACE|Setas|Tab|Esc|Enter|[QJKLMUI])(?![\\p{L}0-9])");
    public static String botao(String s){
        if(!xbox)return s;
        return switch(s.replace(" ","")){
            case "J","J/A","Enter" -> "A";
            case "K","K/B","B/K","Esc" -> "B";
            case "I","U","U/Y","I/Y" -> "Y";
            case "Q" -> "LB";
            case "O" -> "RB";
            case "M" -> "Back";
            case "L" -> "RT";
            case "Tab" -> "LT";
            case "Space","SPACE" -> "RS";
            case "Backspace","BACKSPACE" -> "Start";
            case "Setas","WASD","W/S" -> "D-pad";
            default -> s;
        };
    }
    public static String texto(String s) {
        if(s==null)return null;
        if(!xbox)return s.replace("J / A","J").replace("J/A","J").replace("K / B","K").replace("K/B","K")
                .replace("B / K","K").replace("U / Y","U").replace("U/Y","U").replace("I / Y","I");
        s=s.replace("I/U","Y").replace("W/S ou setas","D-pad").replace("A/D","←/→").replace("S + K","↓ + A")
                .replace("S desce","↓ desce").replace("W sobe","↑ sobe").replace("A / ←","←").replace("D / →","→")
                .replace("A  Rio","←  Rio").replace("D  Mar","→  Mar").replace("Esc: ou K","K");
        return COMANDO.matcher(s.replace("Mouse / WASD","WASD").replace(" / clique","").replace(" ou clique",""))
                .replaceAll(m->botao(m.group()));
    }
}
