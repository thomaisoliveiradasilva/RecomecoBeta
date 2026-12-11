# Recomeço Beta para Android

Esta versão de teste contém o Píer principal em modo paisagem. Usa os sprites,
o cenário, a cabine e o som de pulo do projeto para Windows. Inclui movimento,
pulo, flutuação, mergulho e uma mochila de teste com transferência para a barra.
A cabine pode ser visitada. Os demais cenários e sistemas da versão para PC
ainda não foram portados.

## Jogar

- Use as setas na tela para se mover. Use **Pular** para saltar.
- Segure **↓** e toque em **Pular** para descer da ponte ou mergulhar.
- Segure **↑** para voltar à superfície. Solte e pressione **↑** de novo
  perto da ponte ou da popa para subir.
- No convés, toque em **Usar** junto à porta para abrir a cabine.
- Toque em **Mochila** e selecione um espaço da barra para passar itens entre
  a mochila e a barra.

## Compilar no Windows

O script usa um JDK no PATH e o Android SDK com `platforms;android-35` e
`build-tools;35.0.0`. Aponte para o SDK se estiver em outra pasta.

```powershell
./android/build.ps1 -SdkRoot 'C:/Android/Sdk'
```

O APK de teste sai em `build-check/android/RecomecoBeta-Android-Pier.apk`.
O script assina o APK com uma chave local de desenvolvimento.
