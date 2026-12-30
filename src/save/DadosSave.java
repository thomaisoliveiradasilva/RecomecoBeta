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
        logico(chave + ".nova", item.ferramentaNova());
        if (!item.idProjeto().isEmpty()) texto(chave + ".projeto", item.idProjeto());
        if (item.getTipo().ehEquipamentoForjavel()) {
            inteiro(chave + ".impactosNaPedra", item.getImpactosNaPedra());
            logico(chave + ".afiado", item.estaAfiado());
        }
        if (item.tochaApagada()) logico(chave + ".tochaApagada", true);
        if (item.getMetaEstudo() > 0) {
            inteiro(chave + ".xpEstudo", item.getXpEstudo());
            logico(chave + ".estudoConcluido", item.isEstudoConcluido());
        }
    }

    public static TipoItem tipoItemSalvo(String nome) {
        return switch (nome) {
            case "SUCATA" -> TipoItem.LATINHA;
            case "PO_DE_BAMBU", "PO_DE_GRAVETOS", "PO_DE_LENHA", "PO_DE_BARROTE_PEQUENO",
                    "PO_DE_BARROTE", "PO_DE_BARROTE_GRANDE", "PO_DE_TABUA", "PO_DE_LINHA",
                    "PO_DE_COLUNA" -> TipoItem.SERRAGEM;
            case "RESIDUO_TRITURADO", "PO_DE_PICARETA", "PO_DE_MACHADO", "PO_DE_MARRETA", "PO_DE_ENXADA",
                    "PO_DE_SERROTE", "PO_DE_PEDERNEIRA", "PO_DE_ESPADA", "PO_DE_MACA_DE_GUERRA", "PO_DE_AMOLADOR",
                    "PO_DE_ESCADA", "PO_DE_BALDE_MADEIRA", "PO_DE_JANGADA", "PO_DE_TOCHA", "PO_DE_PAPEL",
                    "PO_DE_MOTOR_BARCO", "PO_DE_MOTOR_SERRA", "PO_DE_MOTOR_SERRA_REFORCADO", "PO_DE_MOTOR_SERRA_INDUSTRIAL",
                    "PO_DE_LAMPIAO", "PO_DE_BALDE_METAL", "PO_DE_ENGRENAGEM_PRINCIPAL", "PO_DE_CORREIA_DE_COMANDO",
                    "PO_DE_FILTRO_DE_OLEO", "PO_DE_ROUPA_MERGULHO", "PO_DE_SUBMARINO" -> null;
            default -> TipoItem.valueOf(nome);
        };
    }

    public ItemStack item(String chave) {
        String nome = texto(chave + ".tipo");

        if ("VAZIO".equals(nome)) {
            return null;
        }

        TipoItem tipo = tipoItemSalvo(nome);
        if (tipo == null) return null;

        ItemStack item = new ItemStack(
                tipo,
                inteiro(chave + ".quantidade"));

        int nivel = inteiro(chave + ".nivel");
        if (tipo.podeEquiparNaLateral() || tipo.ehPecaForjada()) {
            item.setNivelFerramenta(nivel);
        } else if (nivel != 1) {
            throw new IllegalArgumentException(
                    "Nível inválido para material: " + chave);
        }

        if (tipo == TipoItem.PROJETO_LENHADOR && contem(chave + ".projeto")) item.definirProjeto(texto(chave + ".projeto"));
        if (contem(chave + ".nova")) item.definirFerramentaNova(logico(chave + ".nova"));
        if (tipo.ehEquipamentoForjavel() && contem(chave + ".impactosNaPedra"))
            item.restaurarGume(inteiro(chave + ".impactosNaPedra"), logico(chave + ".afiado"));

        if (item.getMetaEstudo() > 0 && contem(chave + ".xpEstudo"))
            item.restaurarEstudo(inteiro(chave + ".xpEstudo"), logico(chave + ".estudoConcluido"));
        if (tipo == TipoItem.TOCHA && contem(chave + ".tochaApagada"))
            item.definirTochaApagada(logico(chave + ".tochaApagada"));
        // Nas partidas antigas, a ponta já custava o valor do equipamento atual.
        if (tipo.ehPecaForjada()) {
            if (tipo == TipoItem.CABO_FORJADO)
                return new ItemStack(inventario.LigaForja.paraNivel(nivel).produto(), nivel >= 3 ? 2 : 1);
            ItemStack equipamento = new ItemStack(tipo.ferramentaDaPonta(), 1);
            equipamento.setNivelFerramenta(nivel);
            return equipamento;
        }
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
