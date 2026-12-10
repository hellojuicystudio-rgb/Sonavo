---
name: android-mobile-dev
description: "Use ao escrever ou alterar código do app Android Sonavo (Kotlin, Jetpack Compose, Material 3, Media3, Room): telas, ViewModels, player em segundo plano, módulos Gradle, desempenho e bateria."
---

# Desenvolvimento Android (Sonavo)

## Antes de codar
1. Leia `CLAUDE.md` e `docs/ARQUITETURA.md`.
2. Descubra em qual módulo a mudança pertence. Se não couber em nenhum, proponha um módulo novo.

## Regras
- Kotlin idiomático, coroutines e Flow. Sem `GlobalScope`.
- Compose: telas sem estado próprio de negócio; estado vem do ViewModel (`StateFlow` + `collectAsStateWithLifecycle`).
- Material 3 Expressive (ver `docs/DESIGN.md`). Cores, tipografia e movimento (`SonavoMotion`) vêm do `core:designsystem`, nunca valores fixos nas telas.
- Player: toda reprodução passa pelo `MediaSessionService` de `core:player`. Tratar audio focus, notificação e Bluetooth ali, nunca na UI.
- Dados: só por repositórios de `core:data`. Telas não acessam Room nem rede.
- Cover Flow: `HorizontalPager` + `graphicsLayer`, sem OpenGL; pausar animações em segundo plano e oferecer o modo simples.
- Desempenho: evitar recomposição desnecessária (`remember`, `key` em listas, estado estável), carregar imagens com tamanho adequado e paginar listas grandes.
- Bateria: nada de trabalho contínuo fora da reprodução; agendar com WorkManager.
- Permissões: pedir só no momento do uso e explicar o motivo.
- Strings em `strings.xml`, em português; acessibilidade com `contentDescription`.

## Entrega
- Código compila e segue as regras de dependência dos módulos.
- Testes de unidade para ViewModels e repositórios novos.
- Resumo curto do que mudou e o que testar no aparelho (tela apagada, Bluetooth, chamada recebida).
