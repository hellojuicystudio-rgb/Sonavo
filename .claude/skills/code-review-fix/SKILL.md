---
name: code-review-fix
description: "Use para analisar, depurar e corrigir código existente do Sonavo: bugs, crashes, logs do Logcat, vazamentos, problemas de desempenho ou revisão antes de publicar uma versão."
---

# Análise e correção de código

## Processo
1. **Entender:** ler o código afetado e o relato (erro, log, comportamento esperado vs. real). Se houver stack trace ou Logcat, começar por ele.
2. **Reproduzir:** descrever os passos que causam o problema. Se não der para reproduzir, dizer isso.
3. **Achar a causa raiz:** não corrigir só o sintoma. Dizer em uma frase onde e por quê acontece.
4. **Corrigir:** menor mudança que resolve, respeitando `docs/ARQUITETURA.md`. Sem refatorar o que não foi pedido.
5. **Verificar:** explicar como testar e adicionar teste quando houver lógica envolvida.

## Checklist de revisão
- Ciclo de vida: coroutines canceladas, listeners removidos, nada preso à Activity.
- Vazamentos de memória (Context, Bitmaps, Player não liberado).
- Threads: nada pesado na main; acesso a Room e rede em dispatchers corretos.
- Nulos, listas vazias e estados de erro tratados na UI.
- Player: audio focus, retomada após chamada, notificação coerente com o estado.
- Segurança: HTTPS, sem chaves no código, hash do APK conferido no updater.
- Licenças: faixa sem licença conhecida não pode ser oferecida para download.
- Regras de módulo: nenhum `feature` importando outro `feature`.

## Formato da resposta
1. Causa (1–2 frases)
2. Correção (trecho de código ou diff)
3. Como testar
4. Riscos ou itens que ainda merecem atenção
