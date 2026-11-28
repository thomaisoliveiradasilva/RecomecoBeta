# Unificação dos cenários e separação do motor — 15/10/2026

## Alterações

- `engine/GameLoop.java` concentra Runnable, thread, passo fixo de 60 Hz,
  espera entre atualizações, limite de recuperação de atrasos e encerramento.
- `main/Game.java` mantém inicialização, tick, desenho e a entrada do Eclipse.
  Os métodos públicos start/stop delegam ao motor.
- ForestBambu e Pier herdam a atualização de SceneRecursos, como as três praias.
- A base inclui coleta de baldes e caixas, recursos de bambus/caixas e entidades
  específicas do cenário. Ponte e barco não recebem gravidade.
- A renderização específica de cada cenário foi preservada. Os métodos comuns
  de objetos e carroças agora também são usados no bambu e no píer.

## Verificação

- Compilação de todos os fontes com `javac --release 21 -encoding UTF-8`.
- `SharedWorldCheck`: 100 verificações passaram. Incluem os cinco cenários,
  pulo normal e com escada, pegar/recolocar/subir/descer, apoio no topo,
  construção repetida e cancelamento, recursos de bambus/caixas, transporte
  de baldes/caixas, posições fixas da ponte e do barco e start/stop do motor.
- `WorldEngineCheck`: capturas iniciais dos cinco cenários com resolução
  1500 × 850 e NEAREST_NEIGHBOR. Os PNGs antes/depois têm hashes SHA-256 iguais.
- As capturas estão em `motor-images-before` e `motor-images-after`.
- Os fontes anteriores estão em `backup-motor-20261015/src`.

Os testes são executados sem janela. Não substituem uma sessão manual com
teclado/controle nem comprovam FPS estável em todo hardware. Sprites, coordenadas,
escala, câmera e interpolação não foram modificados nesta migração.
