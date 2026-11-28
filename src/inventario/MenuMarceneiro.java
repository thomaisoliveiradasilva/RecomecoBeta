package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;

import audios.Audio;
import construcao.MesaMarceneiro;
import graficos.Spritsheet;
import main.Game;
import world.Scene;

/** Inventário de receitas da bancada; não usa a grade do inventário comum. */
public final class MenuMarceneiro {
    private static final int LARGURA = 560;
    private static final int ALTURA = 336;
    private static final int PASSO = 27;
    private final InventoryMenu dono;
    private final ConstructionGrid receitas = new ConstructionGrid();
    private final BufferedImage[] silhuetas = new BufferedImage[ConstructionGrid.TOTAL_SLOTS];
    private final BufferedImage[] previasBloqueadas = new BufferedImage[ConstructionGrid.TOTAL_SLOTS];
    private volatile long inicioRevelacao;
    private int nivelParaRevelar;
    private boolean tocouQuebra;
    private final BufferedImage fundo = new Spritsheet("/res/menus/inventario.png")
            .getSprite(560, 0, LARGURA, ALTURA);
    private MesaMarceneiro bancada;
    private Scene cena;
    private String aviso = "";

    public MenuMarceneiro(InventoryMenu dono) {
        this.dono = dono;
        receitas.carregarMarceneiro();
        for (int i = 0; i < ConstructionGrid.TOTAL_SLOTS; i++) {
            if (MenuInventarioEstudar.nivelReceita(receitas.getIdConstrutor(i)) == 0) continue;
            silhuetas[i] = ConstructionGrid.silhueta(receitas.getIcone(i));
            previasBloqueadas[i] = ConstructionGrid.silhueta(receitas.getPrevia(i));
        }
    }

    public boolean estaAberto() {
        return bancada != null;
    }

    public void abrir(Scene cena, MesaMarceneiro bancada) {
        this.cena = cena;
        tocouQuebra = false;
        Experiencia xp = dono.getInventory().getExperiencia();
        nivelParaRevelar = Math.min(3, xp.etapasMarcenaria());
        inicioRevelacao = MenuInventarioEstudar.EXIGIR_LEITURA_PARA_RECEITAS
                && nivelParaRevelar > xp.nivelMarcenariaRevelado()
                ? System.nanoTime() : 0;
        this.bancada = bancada;
        receitas.setColuna(0);
        receitas.setLinha(0);
        aviso = "";
        if (inicioRevelacao != 0) Audio.tocarConcluirEstudo();
    }

    public void fechar() {
        bancada = null;
        inicioRevelacao = 0;
        cena = null;
        aviso = "";
    }

    public void receberTecla(int tecla) {
        if (!estaAberto()) return;
        if (tecla == KeyEvent.VK_K || tecla == KeyEvent.VK_ESCAPE
                || tecla == KeyEvent.VK_BACK_SPACE || tecla == KeyEvent.VK_TAB) {
            dono.alternar();
            return;
        }
        if (tecla == KeyEvent.VK_J) {
            confirmar();
            return;
        }
        int anterior = receitas.getIndice();
        switch (tecla) {
            case KeyEvent.VK_W, KeyEvent.VK_UP -> receitas.setLinha(receitas.getLinha() - 1);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> receitas.setLinha(receitas.getLinha() + 1);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> receitas.setColuna(receitas.getColuna() - 1);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> receitas.setColuna(receitas.getColuna() + 1);
            default -> { }
        }
        if (receitas.getIndice() != anterior) {
            aviso = "";
            Audio.tocarDirecional();
        }
    }

    public void clicar(int mouseX, int mouseY) {
        if (!estaAberto()) return;
        for (int i = 0; i < ConstructionGrid.TOTAL_SLOTS; i++) {
            if (slot(i).contains(mouseX, mouseY)) {
                receitas.setColuna(i % ConstructionGrid.COLUNAS);
                receitas.setLinha(i / ConstructionGrid.COLUNAS);
                confirmar();
                return;
            }
        }
    }

    private void confirmar() {
        if (cena != Game.sceneManager.getCurrentScene()
                || !bancada.estaPronta() || bancada.estaDestruido()) {
            dono.alternar();
            return;
        }
        if (receitas.getReceitaSelecionada() == null) {
            aviso = "Esse espaço ainda está vazio.";
            return;
        }
        if (!MenuInventarioEstudar.receitaAprendida(receitas.getIdConstrutorSelecionado())) {
            int nivel = MenuInventarioEstudar.nivelReceita(receitas.getIdConstrutorSelecionado());
            aviso = nivel == Integer.MAX_VALUE ? "Receita ainda bloqueada."
                    : "Requer Marcenaria nível " + nivel + ".";
            return;
        }
        if (emRevelacao(receitas.getIndice(), dono.getInventory().getExperiencia())) return;
        if (receitas.getIdConstrutorSelecionado() == construcao.PortaInterior.RECEITA_CONSTRUTOR && !cena.ambienteFechado()) {
            aviso = "Portas de cômodos exigem um local fechado.";
            return;
        }
        if (receitas.getIdConstrutorSelecionado() != construcao.PortaInterior.RECEITA_CONSTRUTOR
                && receitas.getIdConstrutorSelecionado() != construcao.Alcapao.RECEITA_CONSTRUTOR
                && receitas.getIdConstrutorSelecionado() != plataformaTiles.BlocoMadeira.RECEITA_CONSTRUTOR
                && !dono.getInventory().temMateriais(receitas.getMateriaisSelecionados())) {
            aviso = "Materiais insuficientes na mochila e na hotbar.";
            return;
        }
        // Conserva os IDs existentes: 0 baú, 1 longarina, 2 serra, 3 carroça, 5 escada.
        if (Game.construtor.iniciar(cena, receitas.getIdConstrutorSelecionado())) {
            Audio.tocarConfirmar();
            dono.alternar();
        } else {
            aviso = "Não é possível construir aqui agora.";
        }
    }

    private int x() { return (Game.CANVASWIDTH - LARGURA) / 2; }
    private int y() { return (Game.CANVASHEIGHT - ALTURA) / 2; }

    private Rectangle slot(int indice) {
        return new Rectangle(x() + 204 + indice % ConstructionGrid.COLUNAS * PASSO,
                y() + 40 + indice / ConstructionGrid.COLUNAS * PASSO, 26, 26);
    }

    private void desenharPilha(Graphics g, ItemStack pilha, Rectangle slot) {
        if (pilha == null) return;
        BufferedImage sprite = pilha.getTipo().getSprite();
        double escala = Math.min(1, Math.min(20.0 / sprite.getWidth(), 20.0 / sprite.getHeight()));
        int largura = Math.max(1, (int) Math.round(sprite.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(sprite.getHeight() * escala));
        g.drawImage(sprite, slot.x + (slot.width - largura) / 2,
                slot.y + (slot.height - altura) / 2, largura, altura, null);
        graficos.NumerosPixel.desenharQuantidade(g, pilha.getQuantidade(),
                slot.x + slot.width - 1, slot.y + slot.height - 1);
    }

    private void desenharNomeCentralizado(Graphics g, String texto, int linhaY) {
        int inicioX = x() + 396;
        int larguraPainel = 140;
        int textoX = inicioX + (larguraPainel - g.getFontMetrics().stringWidth(texto)) / 2;
        g.drawString(texto, textoX, linhaY);
    }

    public void render(Graphics g) {
        if (!estaAberto()) return;
        Experiencia xp = dono.getInventory().getExperiencia();
        long inicio = inicioRevelacao;
        long fase = inicio == 0 ? -1 : (System.nanoTime() - inicio) / 1_000_000;
        if (fase >= RevelacaoReceita.VIBRACAO_MS && !tocouQuebra) {
            tocouQuebra = true;
            Audio.tocarAbrirPorta();
        }
        if (fase >= RevelacaoReceita.TOTAL_REVELACAO_MS) {
            xp.marcarReceitasMarcenariaReveladas(nivelParaRevelar);
            inicioRevelacao = 0;
            fase = -1;
        }
        int nivel = xp.etapasMarcenaria();
        Graphics desenho = g.create();
        try {
            desenho.setColor(new Color(0, 0, 0, 150));
            desenho.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);
            desenho.drawImage(fundo, x(), y(), null);
         
            desenho.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            desenho.setColor(new Color(60, 40, 25));
            desenharNomeCentralizado(desenho, "Marceneiro", y() + 30);
            
            for (int i = 0; i < Hotbar.TOTAL_SLOTS; i++) {
                desenharPilha(desenho, dono.getHotbar().getItem(i),
                        new Rectangle(x() + 33 + i * 31, y() + 223, 30, 29));
            }
            for (int i = 0; i < ConstructionGrid.TOTAL_SLOTS; i++) {
                BufferedImage icone = receitas.getIcone(i);
                if (icone != null) {
                    int exigido = MenuInventarioEstudar.nivelReceita(receitas.getIdConstrutor(i));
                    RevelacaoReceita.desenhar(desenho, slot(i), i, icone, silhuetas[i],
                            nivel >= exigido, emRevelacao(i, xp) ? fase : -1);
                }
            }
            graficos.SeletorAnimado.desenhar(desenho, slot(receitas.getIndice()), Color.YELLOW);
            String nome = receitas.getReceitaSelecionada();
            desenharNomeCentralizado(desenho, nome == null ? "Espaço reservado." : nome, y() + 54);
            BufferedImage previa = receitas.getPreviaSelecionada();
            int indice = receitas.getIndice();
            if (previasBloqueadas[indice] != null && (nivel < MenuInventarioEstudar.nivelReceita(receitas.getIdConstrutor(indice))
                    || RevelacaoReceita.vibrando(fase) && emRevelacao(indice, xp)))
                previa = previasBloqueadas[indice];
            if (previa != null) {
                double escala = Math.min(2, Math.min(130.0 / previa.getWidth(), 80.0 / previa.getHeight()));
                int largura = (int) (previa.getWidth() * escala);
                int altura = (int) (previa.getHeight() * escala);
                desenho.drawImage(previa, x() + 396 + (140 - largura) / 2,
                        y() + 70 + (80 - altura) / 2, largura, altura, null);
            }
            ItemStack[] custo = receitas.getMateriaisSelecionados();
            if (custo != null) {
                int py = y() + 162;
                for (ItemStack material : custo) {
                    int disponivel = dono.getInventory().contarMaterial(material.getTipo());
                    desenho.setColor(disponivel >= material.getQuantidade()
                            ? new Color(45, 100, 45) : new Color(150, 45, 35));
                    desenho.drawImage(material.getTipo().getSprite(), x() + 396, py, 16, 16, null);
                    desenho.drawString(material.getNome(), x() + 417, py + 9);
                    desenho.drawString(disponivel + "/" + material.getQuantidade(), x() + 417, py + 21);
                    py += 30;
                }
            }
            desenho.setColor(new Color(60, 40, 25));
            desenho.drawString(aviso.isEmpty()
                    ? "WASD: receitas | J: posicionar projeto | K: fechar" : aviso, x() + 20, y() + 310);
        } finally {
            desenho.dispose();
        }
    }

    private boolean emRevelacao(int indice, Experiencia xp) {
        int exigido = MenuInventarioEstudar.nivelReceita(receitas.getIdConstrutor(indice));
        return inicioRevelacao != 0 && exigido > xp.nivelMarcenariaRevelado() && exigido <= nivelParaRevelar;
    }

}

