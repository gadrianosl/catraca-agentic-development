# F03 — Plano de implementação

1. Fechar modelo Ticket e contrato de compra compartilhado com F04/F05/F06/F07.
2. Implementar consulta pública de eventos elegíveis e disponibilidade.
3. Implementar validação de cartão e dados do comprador.
4. Implementar reserva atômica e criação de ticket pending na mesma fronteira transacional.
5. Gerar código único e persistir snapshot priceCents.
6. Publicar evento de domínio para processamento pelo gateway depois do commit (consumidor implementado em F04).
7. Implementar compra web e página Meus ingressos.
8. Expor serviço interno reutilizável pela API de parceiros.
9. Criar teste concorrente determinístico com MySQL real: duas rodadas independentes de 30 requisições e capacidade 5.
10. Validar cancelamento concorrente e recusa do gateway após integração F04.
11. Executar gates e entregar evidências ao avaliador independente.
