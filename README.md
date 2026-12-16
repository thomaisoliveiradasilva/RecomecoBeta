# Jogo em Java — Eclipse

Projeto Java com entrada em `src/main/Game.java` (classe `main.Game`).

## Executar no Eclipse

1. Use **File > Import > General > Existing Projects into Workspace**.
2. Selecione a pasta que contém este README, `.project`, `.classpath` e `src`.
   Se o Eclipse listar dois projetos, importe apenas `JogoDoCursoUdemy2`.
3. Se necessário, configure um JDK 21 em **Window > Preferences > Java > Installed JREs**.
4. No Windows, selecione **Jogar no Windows** em **Run > External Tools**.
   Essa configuração usa o mesmo inicializador de `Jogar.cmd` e compila fora
   da pasta de saída do Eclipse.
5. Para executar ou depurar com **Run As > Java Application**, abra
   `src/main/Game.java`. No Windows, o builder do projeto usa o
   `Jogar.ps1 -SomenteCompilar -SaidaEclipse` para gerar as classes e copiar
   os recursos para `bin`.

`src` contém o código e os recursos; `bin` recebe os arquivos compilados.

## Executar no Windows sem Eclipse

Com um JDK 21 ou superior no PATH ou em `JAVA_HOME`, abra `Jogar.cmd`.
O atalho compila o jogo antes de abrir a janela. A compilação fica em
`.build/windows`, separada da pasta que o Eclipse limpa.

Para conferir apenas a compilação no PowerShell, execute:

```powershell
.\Jogar.ps1 -SomenteCompilar
```

## Motor e cenários

`src/engine/GameLoop.java` implementa `Runnable` e controla uma única thread,
com lógica fixa a 60 atualizações por segundo. `Game.start()` e `Game.stop()`
delegam ao motor; a entrada do Eclipse continua sendo `main.Game`.
O motor limita a recuperação de atrasos e aguarda entre atualizações para
evitar ocupar a CPU em um loop contínuo. `stop()` pode ser chamado pela própria
thread do motor sem aguardar a si mesmo.

`Scene` é a base geral. `SceneRecursos` compartilha interação, combate, recursos,
gravidade e construções entre `PraiaPequena`, `PraiaCoqueiral`, `PontaDePedra`,
`ForestBambu` e `Pier`. O bambu preserva seus objetos e recursos; ponte e barco
permanecem fixos. Cada cenário mantém seu fundo e a ordem de suas camadas de
desenho. Mapa e interior da casa continuam com suas regras próprias.

As verificações da migração estão em `build-check/SharedWorldCheck.java` e
`build-check/WorldEngineCheck.java`: regras dos cinco cenários, transporte e
escalada, construção repetida, recursos e ciclo de vida do motor, além de
capturas sem janela para comparação visual. Não há alteração da escala,
dos sprites ou da interpolação `NEAREST_NEIGHBOR`.

## Controle Xbox 360 (Windows)

O suporte usa JXInput 1.0.0, incluído em `src/lib` e configurado no Eclipse.
Fonte da biblioteca: https://github.com/StrikerX3/JXInput (licença MIT).
Conecte o controle ou receptor e mantenha a janela do jogo em foco. O primeiro
controle conectado é detectado automaticamente, inclusive após reconectar.
Os comandos do teclado continuam disponíveis.
Se uma configuração de execução antiga iniciar apenas com `bin`, a entrada
`main.Game` inclui automaticamente a biblioteca de `src/lib` ao iniciar.

| Controle | Comando |
| --- | --- |
| Analógico esquerdo | W/S/A/D, inclusive nos menus |
| A | Pular no cenário; confirmar nos menus, construções e mapa; abrir baú/serra em contato |
| B | Cancelar/voltar |
| X | Pegar/soltar itens e objetos; pegar/colocar pilhas no inventário |
| Y | U: usar ferramentas |
| Start | Backspace: inventário |
| RT segurado | L: correr |
| LT segurado | Escape: seletor de ferramentas; solte para equipar |

Escape foi acrescentado como alternativa ao Espaço no seletor existente.
As ações respeitam as restrições atuais do jogo e dos cenários.
X prioriza pegar itens próximos do chão; sem item próximo, solta o material
selecionado na hotbar. O analógico para baixo navega/move, sem iniciar coleta.
A pasta superior `JogoDoCursoUdemy1.0` é o workspace e não é um projeto Java executável.



## Compatibilidade do Eclipse

O projeto usa linguagem e arquivos compilados Java 21, compatíveis com Eclipse 2025-06. O JDK 25 instalado também pode compilar o projeto com a opção --release 21 e executar o jogo. Mantenha Java Compiler e Java Build Path em Java 21 neste Eclipse.

