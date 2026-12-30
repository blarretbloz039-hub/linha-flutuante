# Linha Flutuante — Android nativo

Projeto Android nativo da segunda versão. Usa a permissão especial Exibir sobre outros apps (SYSTEM_ALERT_WINDOW) e um serviço em primeiro plano para manter a linha visível enquanto o usuário usa outros aplicativos.

## Recursos
- Linha branca horizontal que pode ser arrastada verticalmente.
- Localização bloqueia a posição atual.
- Unlock libera o movimento.
- A posição vertical fica salva no aparelho.
- Notificação persistente enquanto o serviço está ativo.

## Como compilar
1. Abra a pasta android no Android Studio.
2. Aguarde a sincronização do Gradle.
3. Compile ou execute o módulo app.
4. No aparelho, abra o app, conceda Exibir sobre outros apps e toque em Iniciar linha flutuante.

## Observações
- O Android pode mostrar uma notificação enquanto o serviço está ativo.
- O sistema pode interromper serviços em determinadas condições de bateria ou fabricante.
- Usa Android Gradle Plugin 8.7.3, Kotlin 2.0.21 e compileSdk 35.
- A compilação ainda precisa ser testada no Android Studio; este repositório contém código-fonte, não um APK compilado.
