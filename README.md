# Notefication

App Android simples para deixar lembretes fixos nas notificações. O app abre com fundo transparente: só aparece uma caixa de texto e o botão **Salvar**.

## O que o app faz

- Salva cada lembrete como uma notificação fixa. Você pode criar vários lembretes ao mesmo tempo.
- As notificações não somem ao serem arrastadas para o lado. Só saem quando você toca em **Remover**.
- Guarda os lembretes num banco SQLite do próprio celular. Eles continuam lá depois de reiniciar o aparelho e as notificações são recriadas.
- Toque numa notificação para editar o texto daquele lembrete.

## Baixar e instalar o APK no celular

Baixe o APK por um destes links:

- **Link direto:** [Notefication.apk](https://notefication-apk-9pluav-preview.freebuff.site/) (abre uma página com o botão de download)
- **GitHub:** [Releases — v1.1](https://github.com/jxrxsx/notefication-app/releases/tag/v1.1)

Depois de baixar:

1. Abra o arquivo `Notefication.apk` no celular. Se o Android pedir permissão, permita que o navegador ou o gerenciador de arquivos instale apps desconhecidos.
2. Toque em **Instalar**. Se aparecer o aviso do Play Protect, toque em **Instalar mesmo assim**.
3. Abra o **Notefication**. Na primeira vez, permita notificações quando o Android perguntar.

O app pede Android 8.0 ou mais novo.

Se a versão do GitHub ainda não tiver o APK, rode o workflow manualmente: no GitHub, abra a aba **Actions**, clique em **Build e publicar APK** e depois em **Run workflow**. O APK será anexado à versão mais recente.

Para compilar por conta própria, use JDK 17, Android SDK 35 e Gradle 8.9:

```bash
gradle assembleDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Como usar os lembretes fixos

1. Abra o **Notefication**.
2. Escreva o lembrete na caixa de texto.
3. Toque em **Salvar** (ou confirme no botão do teclado).
4. O lembrete aparece na barra de status e na lista de notificações.
5. Para criar outro lembrete, abra o app de novo, escreva o novo texto e toque em **Salvar**. O lembrete anterior continua nas notificações.

Para **editar**, toque na notificação. O app abre com o texto daquele lembrete.

Para **remover**, toque em **Remover** na notificação. Arrastar a notificação para o lado não apaga o lembrete.

Para **fechar sem salvar**, toque fora da caixa de texto.

Se as notificações estiverem desativadas, o app mostra um aviso e oferece abrir as configurações. Depois de ativá-las, o lembrete pendente é salvo quando você volta para o app.

## Novidades da versão 1.1

- Vários lembretes ao mesmo tempo, cada um com sua notificação.
- Lembretes guardados em SQLite, inclusive depois de reiniciar o celular.
- Arrastar a notificação não remove o lembrete; só o botão **Remover** apaga.

## Tecnologia

- Kotlin nativo, sem bibliotecas externas.
- SQLite do Android (`SQLiteOpenHelper`).
- `minSdk` 26, `targetSdk` 35, versão 1.1.
- Pacote: `com.notefication.app`.
- Permissões: notificações (`POST_NOTIFICATIONS`) e início do celular (`RECEIVE_BOOT_COMPLETED`).
