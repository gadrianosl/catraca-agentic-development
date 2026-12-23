# F05 — Plano de implementação

1. Criar endpoint/serviço de check-in que recebe eventId e code.
2. Validar propriedade do evento com F01.
3. Buscar ticket pelo código e validar pertencimento ao evento.
4. Implementar ordem exata das condições R10.
5. Implementar compare-and-set/atualização atômica de checkedIn.
6. Expor formulário/resultado na gestão do evento.
7. Integrar atualização de painel para tickets confirmed checkedIn.
8. Criar testes para cada mensagem, precedência das condições, ticket de outro evento e chamadas simultâneas.
9. Executar gates e documentar evidências.