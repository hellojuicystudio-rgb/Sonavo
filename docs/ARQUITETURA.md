# Arquitetura modular

Objetivo: adicionar recursos novos criando módulos, sem mexer no que já funciona.

## Mapa

```
Sonavo/
├─ app/                  Casca: MainActivity, navegação, injeção de dependências
├─ core/
│  ├─ model/             Classes de dados puras (Track, Album, Playlist)
│  ├─ common/            Utilitários, Result, dispatchers
│  ├─ designsystem/      Tema Material 3, componentes reutilizáveis
│  ├─ database/          Room: biblioteca, playlists, fila, downloads
│  ├─ network/           Clientes Audius, Jamendo, MusicBrainz
│  ├─ data/              Repositórios (juntam database + network)
│  ├─ player/            MediaSessionService (Media3), notificação, Bluetooth
│  └─ updater/           Verificação e instalação de atualizações
└─ feature/
   ├─ home/  search/  library/  playlists/
   ├─ nowplaying/  coverflow/  downloads/  settings/
```

## Regras de dependência

1. `app` conhece todos os módulos. Ninguém conhece o `app`.
2. `feature:*` depende só de `core:*`. Nunca de outro `feature:*`.
3. `core:model` não depende de nada.
4. `core:data` é a única porta de entrada para dados; as telas não falam com Room nem com a rede.
5. A navegação entre features passa pelo `app` (rotas declaradas lá).

## Como adicionar algo novo

- Nova tela: crie `feature:nome`, registre em `settings.gradle.kts` e ligue a rota no `app`.
- Nova fonte de áudio: nova classe em `core:network` e um repositório em `core:data`.
- Login e sincronização (futuro): `feature:auth` e `core:sync`, sem alterar os módulos existentes.

## Dentro de cada feature

```
feature/exemplo/
├─ ExemploScreen.kt      Composable
├─ ExemploViewModel.kt   Estado (StateFlow) e ações
└─ ExemploUiState.kt     Estado da tela
```

## Design: minimalismo Material 3

- Componentes padrão do Material 3, cores dinâmicas (Android 12+), tema claro e escuro.
- Poucas telas, bastante espaço, sem decoração extra.
- A lista awesome-material-apps é só referência de layout e comportamento (categorias Music Players e Music Streaming). Nenhum código dela é copiado por enquanto.
