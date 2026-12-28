# Recomeço Beta para Android 0.2

APK de teste para Android 8.0 ou superior. A compilação utiliza o código atual de `src`, os sprites PNG e os efeitos WAV do projeto. O protótipo antigo do píer em `android/src` fica fora da compilação.

## Jogar

- Toque em **Novo jogo** ou **Continuar**. No mapa, segure as setas até aparecer o nome da região e toque em **Entrar**.
- Nas regiões, combine movimento com **Correr**, **Pular**, **Usar** ou **Ação**. Para descer, segure a seta para baixo e toque em **Pular**.
- Use **Mochila** para acessar as abas e **Criar** para construção. Toque nos espaços ou use as setas e **OK**. **Voltar** recua uma etapa. **Sair** envia Esc.
- Nos menus, ‹ e › trocam páginas. Segure **½** com outro dedo ao tocar em um item para enviar o clique secundário onde houver suporte.
- **Salvar** grava a partida no armazenamento privado do aplicativo. Aguarde a mensagem de confirmação. Desinstalar apaga os dados locais. A versão não importa automaticamente o save do computador.

## Compilação no Windows

Use PowerShell 7, JDK 21 e o Android SDK com plataforma 35 e Build Tools 35.0.0.

```powershell
./android/build.ps1
```

Para outro SDK, use o parâmetro `-SdkRoot`. O APK sai em `build-check/android/RecomecoBeta-Android.apk`. Mantenha a chave de teste local para que as próximas versões sejam reconhecidas como atualizações.

O script prepare.ps1 adapta os fontes em uma pasta de compilação separada. A pasta full contém a integração com Canvas, áudio, ciclo de vida e controles por toque. O Android não usa a janela Swing nem o driver Xbox do Windows. Os controles e a renderização ainda precisam de testes em aparelhos físicos.