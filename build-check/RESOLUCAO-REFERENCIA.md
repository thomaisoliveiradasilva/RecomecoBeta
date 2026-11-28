# Referência de resolução

Esta configuração prioriza medir a arte sem distorção. Não força o preenchimento do monitor.

- Canvas fixo: 640 × 360, proporção 16:9.
- Mundo: WORLD_SCALE = 2 e zoom = 1. Um pixel do sprite ocupa 2 × 2 pixels do canvas.
- Sprites e fontes em pixels: nearest-neighbor, sem antialiasing.
- Cenário, inventário, hotbar e relógio compartilham um único framebuffer e a mesma ampliação final.
- Apresentação: maior múltiplo inteiro que cabe na área física disponível, considerando o DPI do Windows.
- Fundos preservam a proporção original em 2x; repetem horizontalmente em vez de esticar pela largura do mapa.
- Início em tela cheia sem bordas no monitor atual, sem mudar sua resolução ou frequência. F11 volta à janela de 1x ou 2x que couber com título, bordas e barra de tarefas; mova essa janela para outro monitor e use F11 para ocupar aquele monitor.
- Contadores dos menus: dígitos de 5 × 7 pixels em escala 1, com sombra nos slots e sem fontes suavizadas. O mesmo desenho é usado na hotbar, mochila, baú, serra, receitas e descrições; palavras conservam a fonte do menu.
- Câmera de caminhada: segue a posição inteira desenhada do jogador, sem atraso ao parar ou inverter. A suavização fica no posicionamento de construções.
- PassoFixo agenda a lógica a 60 Hz e limita a recuperação de atrasos. ApresentadorQuadro limita a recuperação de superfícies perdidas a três tentativas.
- Cada camada de desenho recebe e descarta seu próprio Graphics, sem transmitir transformações da câmera ou configurações de texto às outras camadas.

## Resultados esperados em tela cheia

| Monitor | Imagem | Ampliação | Margens |
|---|---|---|---|
| 1280 × 720 | 1280 × 720 | 2x | nenhuma |
| 1449 × 900 | 1280 × 720 | 2x | 84/85 px laterais, 90 px verticais |
| 3840 × 2160 | 3840 × 2160 | 6x | nenhuma |

Em janela, os cálculos usam a área interna, excluindo as bordas. Redimensionar para medidas intermediárias cria margens, sem mudar a espessura dos pixels. Não diminuir a janela abaixo do mínimo.

## Conferência visual

1. Fechar a execução anterior e iniciar novamente.
2. Conferir o herói parado, andando e virando nos dois sentidos.
3. Comparar a nitidez de ferramentas, contadores e bordas da hotbar.
4. Abrir mochila, aba Criar e baú; conferir os limites e centralização.
5. Entrar e sair de uma casa e atravessar uma troca de cenário.
6. Usar F11 e repetir o teste em outro monitor, inclusive com DPI diferente.

As imagens resolucao-referencia-640x360.png e resolucao-referencia-1280x720.png são pranchas dos assets reais, não capturas da execução. Cada pixel da primeira ocupa exatamente um bloco 2 × 2 na segunda. Ao avaliar, usar o visualizador em 100%, sem ajuste automático à janela.

## Validação automatizada

Todos os fontes compilados com Java 21. Passaram PassoFixoCheck, ApresentadorQuadroCheck, PixelViewportCheck, PixelCameraCheck, SpritePixelCheck, NumerosPixelCheck, HotbarPixelCheck e ResolucaoReferenciaCheck. Os testes incluem início/parada do loop, limite de recuperação de atrasos, buffers permanentemente perdidos/restaurados, movimento nos dois sentidos e parada sem deriva da câmera. Não substituem a avaliação do movimento nos monitores reais, nem garantem ausência de travamentos em áudio, drivers ou acesso a disco.
