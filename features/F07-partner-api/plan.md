# F07 — Plano de implementação

1. Implementar filtro de X-Api-Key com chave configurável por ambiente.
2. Criar DTOs estritos para os três endpoints.
3. GET events usa consulta de F02 e disponibilidade compartilhada.
4. Validar payload com ordem de erros contratual.
5. POST invoca caso de uso de compra F03; não duplica reserva.
6. GET ticket consulta ingressos de qualquer canal.
7. Criar testes HTTP de contrato para status, campos e erros.
8. Executar script de carga concorrente com 30 requisições.
9. Documentar chave local de seed no README, sem chave real.
10. Gates e evidências independentes.