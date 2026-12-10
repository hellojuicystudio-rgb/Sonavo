# Sonavo — instruções para o Claude

- App Android nativo: Kotlin, Jetpack Compose, Material 3, Media3.
- Estrutura modular em `docs/ARQUITETURA.md`: `feature:*` nunca depende de outro `feature:*`.
- Fora do escopo por enquanto: login, sincronização, Supabase, Google Play.
- Visual: Material 3 Expressive (Material You) com glassmorphism e blur, movimento por molas (`SonavoMotion`) e formas que se transformam. Detalhes em `docs/DESIGN.md`. O Cover Flow continua sendo o elemento visual próprio.
- Antes de reaproveitar código de outro app, conferir a licença. Não copiar projetos da lista awesome-material-apps; usar só como referência.
- Skills em `.claude/skills/`: `android-mobile-dev` e `code-review-fix`.
- Responder e comentar em português (pt-BR).
