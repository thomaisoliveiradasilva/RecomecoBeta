package save;

import java.util.Properties;

import inventario.ItemStack;
import items.TipoItem;

// CONVERTE OS DADOS DO JOGO PARA O FORMATO DO ARQUIVO.
public final class DadosSave {

    private final Properties propriedades = new Properties();

    public DadosSave() {
    }

    public DadosSave(Properties origem) {
        propriedades.putAll(origem);
    }

    public Properties copiarPropriedades() {
        Properties copia = new Properties();
        copia.putAll(propriedades);
        return copia;
    }

    public void texto(String chave, String valor) {
        propriedades.setProperty(chave, valor);
    }

    public String texto(String chave) {
        String valor = propriedades.getProperty(chave);

        if (valor == null) {
            throw new IllegalArgumentException(
                    "Dado ausente no save: " + chave);
        }

        return valor;
    }

    public void inteiro(String chave, int valor) {
        texto(chave, Integer.toString(valor));
    }

    public int inteiro(String chave) {
        return Integer.parseInt(texto(chave));
    }

    public void decimal(String chave, double valor) {
        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException(
                    "Valor inválido: " + chave);
        }

        texto(chave, Double.toString(valor));
    }

    public double decimal(String chave) {
        double valor = Double.parseDouble(texto(chave));

        if (!Double.isFinite(valor)) {
            throw new IllegalArgumentException(
                    "Valor inválido: " + chave);
        }

        return valor;
    }

    public void item(String chave, ItemStack item) {
        if (item == null) {
            texto(chave + ".tipo", "VAZIO");
            return;
        }

        texto(chave + ".tipo", item.getTipo().name());
        inteiro(chave + ".quantidade", item.getQuantidade());
        inteiro(chave + ".nivel", item.getNivelFerramenta());
        if (item.getTipo().temDurabilidade()) {
            inteiro(chave + ".durabilidade", item.getDurabilidade());
            inteiro(chave + ".impactosNaPedra", item.getImpactosNaPedra());
            logico(chave + ".afiado", item.estaAfiado());
        }
        if (item.tochaApagada()) logico(chave + ".tochaApagada", true);
        if (item.getMetaEstudo() > 0) {
            inteiro(chave + ".xpEstudo", item.getXpEstudo());
            logico(chave + ".estudoConcluido", item.isEstudoConcluido());
        }
    }

    public ItemStack item(String chave) {
        String nome = texto(chave + ".tipo");

        if ("VAZIO".equals(nome)) {
            return null;
        }

        TipoItem tipo = TipoItem.valueOf(nome);

        ItemStack item = new ItemStack(
                tipo,
                inteiro(chave + ".quantidade"));

        int nivel = inteiro(chave + ".nivel");
        if (tipo.temDurabilidade() && contem(chave + ".durabilidade"))
            item.restaurarDurabilidade(inteiro(chave + ".durabilidade"));
        if (tipo.temDurabilidade() && contem(chave + ".impactosNaPedra"))
            item.restaurarGume(inteiro(chave + ".impactosNaPedra"), logico(chave + ".afiado"));

        if (tipo.podeEquiparNaLateral()) {
            item.setNivelFerramenta(nivel);
        } else if (nivel != 1) {
            throw new IllegalArgumentException(
                    "Nível inválido para material: " + chave);
        }

        if (item.getMetaEstudo() > 0 && contem(chave + ".xpEstudo"))
            item.restaurarEstudo(inteiro(chave + ".xpEstudo"), logico(chave + ".estudoConcluido"));
        if (tipo == TipoItem.TOCHA && contem(chave + ".tochaApagada"))
            item.definirTochaApagada(logico(chave + ".tochaApagada"));
        return item;
    }


    // DIFERENCIA UM SAVE ANTIGO DE UM CAMPO OBRIGATÓRIO AUSENTE.
    public boolean contem(String chave) { return propriedades.containsKey(chave); }

    public void logico(String chave, boolean valor) { texto(chave, Boolean.toString(valor)); }
    public boolean logico(String chave) {
        String valor = texto(chave);
        if (!valor.equals("true") && !valor.equals("false"))
            throw new IllegalArgumentException("Valor lógico inválido: " + chave);
        return Boolean.parseBoolean(valor);
    }
    public int intervalo(String chave, int minimo, int maximo) {
        int valor = inteiro(chave);
        if (valor < minimo || valor > maximo)
            throw new IllegalArgumentException("Valor fora do limite: " + chave);
        return valor;
    }

}
