# Design — Sonavo

Direção: **Material 3 Expressive** com superfícies de vidro e blur. Agradável, fluido, sem ruído.

## Princípios
1. **Cor vem da música.** A capa da faixa tinge o fundo do player (capa ampliada e desfocada) e o dock.
2. **Forma conta o estado.** Elementos mudam de forma, não só de cor: botão de tocar passa de quadrado arredondado para círculo; a capa arredonda mais ao tocar; o item ativo do dock vira uma pílula.
3. **Movimento é mola.** Posição, tamanho e forma usam `SonavoMotion.spatial*()` (leve overshoot). Cor e alpha usam `SonavoMotion.effects()` (sem balanço).
4. **Blur com propósito.** Só onde há conteúdo atrás: mini player, dock e fundo do player. Blur nativo exige Android 12+; abaixo disso, cair para degradê sólido.
5. **Um destaque por tela.** O resto fica quieto (superfícies `surfaceContainer*`).

## Componentes
- Dock inferior: vidro com blur real (Haze, 24dp, Android 12+; abaixo disso, fundo quase opaco). Item ativo se expande com rótulo (`weight` animado), a forma do item muda (raio 20dp → 27dp), o toque encolhe o item (mola rápida) e a troca de aba dá resposta tátil.
- Mini player: vidro com haze, botão de tocar que muda de forma e barra de progresso fina.
- Player completo: fundo com a própria capa desfocada + véu da cor da superfície para manter contraste.

## Pendente de validação no aparelho
- Dock com blur reativado: o recorte (`clip`) agora vem antes do `hazeEffect` e a sombra fica fora do recorte, igual ao mini player. Confirmar no aparelho que não há tela branca na abertura.
- Relatório de crash: se o app fechar, a próxima abertura mostra o stack trace (copiável) e liga o modo seguro (dock sem blur).
- Desempenho do blur do player em aparelhos de entrada.
