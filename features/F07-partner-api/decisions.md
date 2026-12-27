# F07 — Decisões de implementação

- A API de parceiro é isolada em `/api/partner/**` e autenticada por filtro próprio de `X-Api-Key`; não cria sessão de usuário.
- Chaves persistidas somente como BCrypt hash na tabela `partner_api_key`. O valor configurado é provisionado pela seed local idempotente e pode ser sobrescrito por `PARTNER_API_KEY`.
- CSRF é ignorado apenas para `/api/partner/**`: a autenticação da API é por chave em header, não por cookie/sessão.
- A compra chama `TicketService.purchaseForPartner`, que compartilha o mesmo lock pessimista por evento, contagem de ocupação, snapshot de preço e evento assíncrono do gateway usados pelo canal web.
- A validação de payload ocorre antes de consultar evento e disponibilidade, preservando a precedência contratual.
- O endpoint de catálogo calcula vagas a partir dos tickets persistidos (`pending + confirmed`); não há contador separado por canal.
- IDs são strings e instantes são serializados como ISO-8601 pelo Jackson.
- Chave default documentada é exclusiva para desenvolvimento local; ambientes reais devem definir um segredo forte por variável de ambiente.
