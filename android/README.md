# Linha Flutuante — Android nativo

## Controles no próprio aplicativo
- **Ativar linha**: mostra a linha por cima dos outros aplicativos.
- **Desativar linha**: remove a linha da tela.
- **Localização — travar posição**: impede alterações na posição pelo controle deslizante.
- **Unlock — liberar posição**: permite ajustar a posição vertical pelo controle deslizante.
- **Posição vertical**: move a linha para cima ou para baixo.

## Toques transparentes
A linha usa `FLAG_NOT_TOUCHABLE`, então ela não recebe toques. Tocar na região da linha continua acionando o aplicativo que estiver por baixo.

## Como compilar
Abra a pasta `android` no Android Studio e compile o módulo `app`, ou use a compilação automática pelo GitHub Actions.

O APK de depuração é gerado em `app/build/outputs/apk/debug/app-debug.apk`.
