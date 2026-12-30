# Notefication

App Android simples para deixar um lembrete fixo nas notificações. O app abre com fundo transparente: só aparece uma caixa de texto e o botão **Salvar**.

## O que o app faz

- Salva um lembrete como notificação fixa. Ela não sai ao ser arrastada para o lado.
- Mantém o lembrete visível na tela de bloqueio e depois de reiniciar o celular.
- Permite editar ou remover o lembrete direto pela notificação.

## Baixar e instalar o APK no celular

Baixe o APK por um destes links:

- **Link direto:** [Notefication.apk](https://notefication-apk-9pluav-preview.freebuff.site/) (abre uma página com o botão de download)
- **GitHub:** [Releases — v1.0](https://github.com/jxrxsx/notefication-app/releases/tag/v1.0)

Depois de baixar:

1. Abra o arquivo `Notefication.apk` no celular. Se o Android pedir permissão, permita que o navegador ou o gerenciador de arquivos instale apps desconhecidos.
2. Toque em **Instalar**. Se aparecer o aviso do Play Protect, toque em **Instalar mesmo assim**.
3. Abra o **Notefication**. Na primeira vez, permita notificações quando o Android perguntar.

O app pede Android 8.0 ou mais novo.

Se a versão 1.0 do GitHub ainda não tiver o APK, rode o workflow manualmente: no GitHub, abra a aba **Actions**, clique em **Build e publicar APK** e depois em **Run workflow**. O APK será anexado à versão 1.0.

Para compilar por conta própria, use JDK 17, Android SDK 35 e Gradle 8.9:

```bash
gradle assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Como usar o lembrete fixo

1. Abra o **Notefication**.
2. Escreva o lembrete na caixa de texto.
3. Toque em **Salvar** (ou confirme no botão do teclado).
4. O lembrete aparece na barra de status e na lista de notificações.

Para **editar**, toque na notificação. O app abre com o texto atual.

Para **remover**, toque em **Remover** na notificação. Outra opção: abra o app, apague o texto e toque em **Salvar**.

Para **fechar sem salvar**, toque fora da caixa de texto.

Se as notificações estiverem desativadas, o app mostra um aviso e oferece abrir as configurações. Depois de ativá-las, o lembrete pendente é salvo quando você volta para o app.

## Tecnologia

- Kotlin nativo, sem bibliotecas externas.
- `minSdk` 26, `targetSdk` 35, versão 1.0.
- Pacote: `com.notefication.app`.
- Permissões: notificações (`POST_NOTIFICATIONS`) e início do celular (`RECEIVE_BOOT_COMPLETED`).
