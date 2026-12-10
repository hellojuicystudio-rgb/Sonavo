# Sonavo — Descrição completa

Documento do projeto · Versão 1.2 · Distribuição própria (fora da Google Play)

## Visão geral

Sonavo é um aplicativo de música gratuito, livre e nativo para Android, feito para quem gosta de ouvir álbuns inteiros e de ver a própria coleção. O destaque é a navegação por capas em estilo Cover Flow, com o disco girando no álbum selecionado, combinada com um player completo e confiável: continua tocando com a tela apagada e pode ser controlado pela notificação, pela tela de bloqueio e por fones Bluetooth.

## Público-alvo

- Pessoas que mantêm uma biblioteca própria de músicas e querem uma experiência visual mais cuidada.
- Ouvintes que preferem álbuns a recomendações automáticas.
- Usuários de Android que valorizam um app leve, sem excesso de telas e sem distrações.

## Escopo atual

- **Dentro:** player, biblioteca, playlists locais, streaming de fontes livres, offline, Cover Flow, atualização no app.
- **Fora por enquanto:** autenticação (login e sincronização entre aparelhos) e Google Play.
- Playlists e curtidas ficam só no aparelho (Room). A estrutura modular deixa espaço para `feature:auth` e `core:sync` no futuro.

## Recursos principais

| Área | Recurso |
| --- | --- |
| Reprodução | Serviço de mídia em segundo plano, fila, aleatório, repetir, controle por notificação, tela de bloqueio e Bluetooth |
| Biblioteca | Álbuns, artistas, músicas, busca |
| Playlists | Criar, editar, reordenar, curtir faixas (locais) |
| Visual | Cover Flow, Now Playing em tela cheia, mini player, tema claro e escuro |
| Offline | Download de faixas cuja licença permite, para ouvir sem internet |
| Atualização | O app verifica, baixa e instala novas versões sozinho |

## Navegação

Barra inferior com Home, Buscar, Biblioteca e Playlists, mais o mini player fixo, que abre o Now Playing em tela cheia. O Cover Flow fica dentro da Biblioteca como uma visualização alternativa.

## Design: minimalismo Material 3

- Material 3 (Material You) no Jetpack Compose: cores dinâmicas no Android 12 ou superior, paleta fixa nos mais antigos, tema claro e escuro automáticos.
- Poucas telas, bastante espaço, componentes padrão.
- O Cover Flow é a parte visual própria; o resto segue o padrão Material.
- **Referência:** [Awesome Material Apps](https://github.com/asimawdah/awesome-material-apps), categorias Music Players e Music Streaming, só para layout e comportamento. Nenhum projeto da lista é modificado ou copiado por enquanto; o Sonavo é escrito do zero.
- **Licenças:** antes de reaproveitar código de qualquer app, conferir a licença. Apps que usam o YouTube como fonte servem só de referência visual.
- **Diretrizes oficiais:** [Material Design 3](https://m3.material.io/).

## Tecnologia

- **Linguagem e interface:** Kotlin e Jetpack Compose, Material 3.
- **Áudio:** Media3 (ExoPlayer) em um MediaSessionService.
- **Dados locais:** Room (biblioteca, playlists, fila, downloads) e DataStore (preferências).
- **Rede:** clientes diretos para Audius, Jamendo e MusicBrainz; sem backend próprio por enquanto.
- **Arquitetura:** MVVM e módulos separados (ver [ARQUITETURA.md](ARQUITETURA.md)).
- **Cover Flow:** HorizontalPager com graphicsLayer, sem OpenGL, com animação pausada em segundo plano.

## Estrutura modular

`app` + `core:*` (model, common, designsystem, database, network, data, player, updater) + `feature:*` (home, search, library, playlists, nowplaying, coverflow, downloads, settings). Telas nunca dependem de outras telas; novos recursos entram como módulos novos. Detalhes em [ARQUITETURA.md](ARQUITETURA.md).

## Fonte de áudio e direitos autorais

O Sonavo é público e livre, então só usa fontes que permitem esse uso. Cada faixa guarda a licença e o link da origem, e o app mostra artista, licença e crédito.

| Fonte | Papel no Sonavo | Observações |
| --- | --- | --- |
| [Audius](https://docs.audius.co) | Fonte principal de streaming | API gratuita; é preciso creditar os artistas. O artista pode tirar a faixa da API. |
| [Jamendo](https://developer.jamendo.com) | Streaming e download | Músicas Creative Commons, com licença por faixa. Uso comercial exige licença paga ([termos da API](https://devportal.jamendo.com/api_terms_of_use)). |
| [Internet Archive](https://archive.org) | Seção extra: gravações históricas e shows | Licença varia por item; metadados irregulares, com cache e filtro próprios. |
| [MusicBrainz e Cover Art Archive](https://wiki.musicbrainz.org/Cover_Art_Archive/API) | Capas, artistas e álbuns | Não tocam áudio. O MusicBrainz pede que o app se identifique no User-Agent. |

Ficam de fora: Freesound, Free Music Archive, Spotify e YouTube.

## Downloads e modo offline

O download só é oferecido para faixas cuja licença permite. Nas demais, o app só toca por streaming.

- **Jamendo:** faixas Creative Commons, com a licença lida na API por faixa.
- **Audius:** só faixas que o artista marcou como baixáveis. Confirmar com a Audius (api@audius.co) se apps de terceiros podem salvar faixas para uso offline.
- **Armazenamento:** Media3 com DownloadService e cache em disco, em pasta privada do app.
- **Metadados:** artista, licença, link e crédito salvos junto.
- **Revalidação:** com internet, o app confere se a faixa continua disponível e com a mesma licença; se foi removida, apaga a cópia.
- **Controles:** tela Downloads com espaço usado, opção de baixar só no Wi-Fi e limite de armazenamento.

## Distribuição e atualização

- **Fora da Google Play.** O APK assinado é publicado em GitHub Releases e/ou no site do projeto.
- **Atualização no app:** o módulo `core:updater` verifica uma nova versão, baixa, confere o SHA-256 e instala, sem o usuário sair do app. Detalhes em [ATUALIZACAO.md](ATUALIZACAO.md).
- **Chave de assinatura:** única e guardada com segurança; sem ela, não há como atualizar por cima.
- **Instalação inicial:** o usuário libera "Instalar apps desconhecidos" e confere o hash divulgado.

## Roadmap

1. **Fase 1:** player em serviço, fila, notificação e mini player, com arquivos locais.
2. **Fase 2:** biblioteca, busca, playlists e atualização no app.
3. **Fase 3:** streaming (Audius e Jamendo) com créditos e licenças.
4. **Fase 4:** offline, Cover Flow, widgets e Android Auto.
5. **Depois:** autenticação e sincronização (`feature:auth`, `core:sync`).

No futuro, o núcleo pode ser compartilhado com iOS e desktop por meio de Kotlin Multiplatform.

## Pendências

- Confirmar com a Audius se apps podem salvar faixas para uso offline.
- Verificar o nome Sonavo no INPI (classes 9, 41 e 42), domínio e redes sociais.
- Criar identidade visual e ícone.
- Redigir política de privacidade e tela Sobre com créditos e licenças.
- Canal de contato para artistas pedirem a remoção de faixas.
- Definir onde ficam as releases (repositório do GitHub) e gerar a chave de assinatura.
