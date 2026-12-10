# Atualização dentro do app

O usuário nunca vai ao GitHub: o app verifica, baixa e instala sozinho. O módulo é `core:updater`.

## Fluxo

1. **Verificar:** ao abrir o app (no máximo 1x por dia) e em Configurações > Buscar atualização. O app lê um `update.json` publicado junto à release.
2. **Comparar:** `versionCode` do JSON contra o instalado.
3. **Avisar:** diálogo com versão, notas da versão e tamanho.
4. **Baixar:** com progresso, pausa e opção "só no Wi-Fi", para a pasta de cache do app.
5. **Conferir:** SHA-256 do arquivo contra o do JSON. Se não bater, apagar e avisar.
6. **Instalar:** via `PackageInstaller`. O Android só aceita se o APK tiver a mesma assinatura do app instalado.

## update.json

```json
{
  "versionCode": 12,
  "versionName": "1.3.0",
  "apkUrl": "https://github.com/USUARIO/sonavo/releases/download/v1.3.0/sonavo-1.3.0.apk",
  "sha256": "HASH_DO_APK",
  "sizeBytes": 18400000,
  "minSdk": 26,
  "notes": "Cover Flow mais fluido e correções no Bluetooth."
}
```

## Permissões e limites do Android

- `REQUEST_INSTALL_PACKAGES` no manifesto. Na primeira atualização, o usuário libera "Instalar apps desconhecidos" para o Sonavo.
- Na maioria dos aparelhos, o sistema ainda mostra a tela de confirmação de instalação (um toque). Em Android 12 ou superior, quando o próprio Sonavo foi o instalador, é possível reduzir isso, mas não dá para garantir.
- A chave de assinatura precisa ser sempre a mesma. Se for perdida, não há como atualizar por cima.
- Usar HTTPS e conferir o hash são obrigatórios; nunca instalar APK sem verificação.

## Publicar uma versão (resumo)

1. Aumentar `versionCode` e `versionName`.
2. Gerar o APK assinado de release.
3. Calcular o SHA-256 (`sha256sum app-release.apk`).
4. Criar a release no GitHub com o APK e o `update.json`.
