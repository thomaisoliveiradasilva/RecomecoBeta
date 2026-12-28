package inventario;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.ConcurrentLinkedQueue;

import audios.Audio;
import graficos.Spritsheet;
import main.Game;

public final class MenuInicial {

    public enum Acao {
        CONTINUAR, NOVO_JOGO, SAIR
    }

    private final BufferedImage fundo = Spritsheet.inventario().getSprite(576, 608, 64, 96); 

    // COORDENADAS RELATIVAS AO RECORTE DO MENU.
    private final Rectangle[] botoes = {
        new Rectangle(5, 14, 54, 12),
        new Rectangle(5, 26, 54, 12),
        new Rectangle(5, 63, 54, 12)
    };

    // O TECLADO ENVIA; A THREAD DO JOGO PROCESSA.
    private final ConcurrentLinkedQueue<Integer> comandos =
            new ConcurrentLinkedQueue<>();

    private volatile boolean aberto = true;
    private boolean continuarDisponivel;
    private int selecionado = 1;
    private Acao acao;
    private String aviso = "";

    public boolean estaAberto() {
        return aberto;
    }

    public void receberTecla(int tecla) {
        if (aberto) {
            comandos.add(tecla);
        }
    }

    public void mostrarAviso(String mensagem) {
        aviso = mensagem;
    }
    
    public void definirContinuarDisponivel(boolean disponivel) {
        continuarDisponivel = disponivel;
        selecionado = disponivel ? 0 : 1;
    }

    public void fechar() {
        aberto = false;
        comandos.clear();
        acao = null;
    }

    public void abrir(boolean saveDisponivel) {
        comandos.clear();
        acao = null;
        aviso = "";

        definirContinuarDisponivel(saveDisponivel);
        aberto = true;
    }
    
    public Acao consumirAcao() {
        Acao resultado = acao;
        acao = null;
        return resultado;
    }

    public void tick() {
        Integer tecla;

        while (aberto && (tecla = comandos.poll()) != null) {
            if (acao != null) {
                comandos.clear();
                break;
            }

            if (tecla == KeyEvent.VK_W || tecla == KeyEvent.VK_UP) {
                mover(-1);
            } else if (tecla == KeyEvent.VK_S
                    || tecla == KeyEvent.VK_DOWN) {
                mover(1);
            } else if (tecla == KeyEvent.VK_J) {
                confirmar();
            }
        }
    }

    private void mover(int direcao) {
        int anterior = selecionado;
        selecionado = Math.max(0, Math.min(2, selecionado + direcao));
        aviso = "";

        if (selecionado != anterior) {
            Audio.tocarDirecional();
        }
    }

    private void confirmar() {
        if (selecionado == 0 && !continuarDisponivel) {
            aviso = "Nenhum save completo disponível.";
            return;
        }

        acao = Acao.values()[selecionado];
        Audio.tocarConfirmar();
    }

    public void render(Graphics graphics) {
        if (!aberto) return;
        Graphics2D g = (Graphics2D) graphics.create();

        try {
            g.setColor(new Color(24, 18, 16));
            g.fillRect(0, 0, Game.CANVASWIDTH, Game.CANVASHEIGHT);

            // AMPLIA A ARTE EM 2X SEM MUDAR SUA PROPORÇÃO.
            int escala = 2;
            int x = (Game.CANVASWIDTH - 64 * escala) / 2;
            int y = (Game.CANVASHEIGHT - 96 * escala) / 2;

            Graphics2D painel = (Graphics2D) g.create();

            try {
                painel.translate(x, y);
                painel.scale(escala, escala);
                painel.drawImage(fundo, 0, 0, null);

                if (!continuarDisponivel) {
                    Rectangle continuar = botoes[0];
                    painel.setColor(new Color(0, 0, 0, 100));
                    painel.fillRect(
                            continuar.x, continuar.y,
                            continuar.width, continuar.height);
                }

                // Mesmo seletor animado usado na seleção de armas com Espaço.
                Rectangle cursor = botoes[selecionado];

                painel.setColor(Color.YELLOW);
                graficos.SeletorAnimado.desenhar(painel, cursor);
            } finally {
                painel.dispose();
            }

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            g.setColor(Color.WHITE);

            String mensagem = aviso.isEmpty()
                    ? "W/S ou setas: selecionar | J / A: confirmar"
                    : aviso;

            mensagem=input.Dicas.texto(mensagem);
            int textoX = (Game.CANVASWIDTH
                    - g.getFontMetrics().stringWidth(mensagem)) / 2;

            g.drawString(mensagem, textoX, y + 96 * escala + 18);
        } finally {
            g.dispose();
        }
    }
}
