# Checklist de funcionalidades — Sonavo

Legenda: `[x]` pronto · `[ ]` pendente. Atualizado em 10/12/2026.

## Situação atual
Versão de teste 0.1.0 **compilada com sucesso, ainda não testada no aparelho** (as funcionalidades seguem desmarcadas até o teste).
- Fase 1: serviço Media3, audio focus, notificação, arquivos locais, aleatório, anterior/próxima
- Fase 2: lista e busca da biblioteca local, tema dinâmico claro/escuro
- Fase 3: busca e streaming no Audius, com nome do artista
- APK de teste: aba Actions, artefato `sonavo-debug-apk`

## Inventário do repositório
- Raiz: `README.md`, `CLAUDE.md`, `CHECKLIST.md`, `settings.gradle.kts`, `.gitignore`
- `docs/`: `DESCRICAO.md`, `ARQUITETURA.md`, `ATUALIZACAO.md`
- `.claude/skills/`: `android-mobile-dev`, `code-review-fix`
- `app/`: tela única (`MainActivity.kt`)
- `.github/workflows/apk.yml`: build do APK
- `core/`: `player` e `network` com código; `common`, `data`, `database`, `designsystem`, `model`, `updater` vazios
- `feature/` (vazios): `coverflow`, `downloads`, `home`, `library`, `nowplaying`, `playlists`, `search`, `settings`

## Base do projeto
- [x] Descrição completa do projeto (`docs/DESCRICAO.md`, v1.2)
- [x] Decisão: distribuição fora da Google Play
- [x] Decisão: autenticação e sincronização fora do escopo por enquanto
- [x] Estrutura modular definida (`docs/ARQUITETURA.md`, `settings.gradle.kts`)
- [x] Pastas dos módulos `app`, `core:*` e `feature:*` criadas (vazias)
- [x] Skills do Claude: `android-mobile-dev` e `code-review-fix`
- [x] `CLAUDE.md` com as regras do projeto
- [x] Projeto Android criado (Gradle, catálogo de versões, `build.gradle.kts` dos módulos)
- [ ] Identidade visual e ícone
- [ ] Verificação do nome no INPI (classes 9, 41, 42), domínio e redes sociais

## Fase 1 — Player
- [ ] Serviço de mídia em segundo plano (`core:player`, Media3)
- [ ] Reprodução com a tela apagada
- [ ] Controles na notificação e na tela de bloqueio
- [ ] Suporte a Bluetooth e fones
- [ ] Audio focus: pausa em chamadas e retomada
- [ ] Fila de reprodução editável
- [ ] Aleatório e repetir
- [ ] Mini player
- [ ] Now Playing em tela cheia
- [ ] Reprodução de arquivos locais

## Fase 2 — Biblioteca, playlists e atualização
- [ ] Biblioteca: álbuns, artistas e músicas (`feature:library`)
- [ ] Busca rápida (`feature:search`)
- [ ] Playlists: criar, editar, reordenar (`feature:playlists`)
- [ ] Músicas curtidas (local)
- [ ] Home (`feature:home`)
- [ ] Barra inferior: Home, Buscar, Biblioteca e Playlists
- [ ] Tema Material 3 com cores dinâmicas, claro e escuro (`core:designsystem`)
- [ ] Banco local com Room e preferências com DataStore
- [ ] Atualização dentro do app (`core:updater`): verificar `update.json`
- [ ] Atualização: checar ao abrir (máx. 1x por dia) e avisar com versão, notas e tamanho
- [ ] Atualização: baixar com progresso e opção só no Wi-Fi
- [ ] Atualização: conferir SHA-256 antes de instalar
- [ ] Atualização: instalar via PackageInstaller
- [ ] Tela de Configurações com "Buscar atualização" (`feature:settings`)

## Fase 3 — Streaming
- [ ] Cliente Audius (`core:network`)
- [ ] Cliente Jamendo
- [ ] Internet Archive como seção extra
- [ ] Capas e metadados via MusicBrainz e Cover Art Archive (User-Agent identificado)
- [ ] Licença e link de origem guardados por faixa
- [ ] Exibir artista, licença e crédito de cada faixa
- [ ] Tela Sobre com créditos e licenças
- [ ] Canal de contato para artistas pedirem remoção de faixas

## Fase 4 — Offline e extras
- [ ] Download apenas de faixas com licença permitida (`feature:downloads`)
- [ ] Armazenamento privado, limite de espaço e só no Wi-Fi
- [ ] Tela Downloads com espaço usado
- [ ] Revalidação de licença e disponibilidade
- [ ] Confirmar com a Audius o uso offline (api@audius.co)
- [ ] Cover Flow com HorizontalPager e graphicsLayer (`feature:coverflow`)
- [ ] Modo simples do Cover Flow
- [ ] Widgets
- [ ] Android Auto

## Distribuição
- [ ] Chave de assinatura gerada e guardada com segurança
- [ ] APK de release assinado
- [ ] Release no GitHub com APK e `update.json`
- [ ] Política de privacidade
- [ ] README de instalação com hash do APK

## Futuro
- [ ] `feature:auth` e `core:sync` (login e sincronização)
- [ ] Núcleo compartilhado com Kotlin Multiplatform
