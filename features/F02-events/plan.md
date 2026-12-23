# F02 — Plano de implementação

1. Definir entidade Event, status e migração.
2. Implementar criação com status inicial draft e validação de campos/data.
3. Implementar listagem/consulta de gestão filtrada por organizerId autenticado.
4. Implementar edição validando data futura, capacidade ocupada e bloqueio de evento cancelado.
5. Implementar publicação com transição draft → published.
6. Implementar cancelamento irreversível e integração transacional com tickets (contrato compartilhado com F03/F04).
7. Expor consultas para vitrine e API parceira filtrando published e não cancelados.
8. Criar testes de propriedade, validação, estados e interação com tickets.
9. Executar gates e preparar evidências independentes.