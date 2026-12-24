# Arquitetura — decisões iniciais

**Status:** stack aplicada ao harness inicial; decisões de domínio e implementação das features permanecem sujeitas a ADR/PR sem alterar o brief.

## Stack proposta
- Backend: Java 21, Spring Boot, Spring Security, Spring Data JPA e Flyway.
- Frontend: Angular/TypeScript.
- Banco: MySQL 8.
- Ambiente: Docker Compose.
- Testes: JUnit 5, Spring Boot Test e testes HTTP de contrato; Testcontainers se adequado.
- CI: GitHub Actions.
- Node.js LTS para build do frontend. Runtime Java roda em container.

## Componentes
Identidade/autorização; gestão de eventos; catálogo público; compras/tickets; gateway simulado; check-in; painel; API de parceiros. Vitrine e API usam os mesmos serviços de domínio, sem duplicar regra de disponibilidade/compra.

## Consistência e decisões críticas

### Reserva concorrente (R07)
A reserva deve ser atômica no banco. Estratégias aceitáveis a validar:
- UPDATE condicional do evento, reservando capacidade somente quando ainda há vaga e coordenando criação do ticket na mesma transação; ou
- bloqueio pessimista da linha de evento durante verificação e criação do ticket.

Não usar somente contagem seguida de INSERT sem lock/serialização. O contrato exige 30 chamadas concorrentes em capacidade 5: exatamente 5 respostas 202 e 25 respostas 409, em ao menos duas rodadas novas. Repetir o teste diversas vezes durante desenvolvimento.

### Snapshot de preço
Persistir `price_cents` por ticket no instante da compra. Receita considera esse snapshot para tickets confirmed.

### Gateway assíncrono
A API cria ticket pending e agenda processamento em segundo plano. Resultado aplica transição condicional somente se ticket continua pending e evento não foi cancelado. Operação transacional e idempotente.

### Cancelamento
Bloquear imediatamente novas compras/check-ins. Alterar confirmados para refunded e pendentes para cancelled em até 10 segundos. Processo deve ser transacional ou idempotente. Retorno tardio do gateway não substitui estados de cancelamento.

### Check-in
Campo `checked_in` ou `checked_in_at` separado do status. Validar e marcar atomicamente para impedir dupla entrada.

### Autorização
Toda leitura/alteração de gestão por eventId valida no backend `event.organizer_id` contra organizador autenticado. Ocultar link no frontend não é autorização.

### Dinheiro
Persistir centavos inteiros. API expõe `priceCents` inteiro.

## Contratos de domínio sugeridos
- Event: id string, organizerId, name, startsAt, venue, capacity, priceCents, status (draft/published/cancelled).
- Ticket: id string, eventId, participantId opcional, buyerEmail, code único, status, priceCents, checkedIn/checkedInAt, createdAt.
- Payment job: ticketId, cardLastFour, resultado simulado e estado de processamento.
- Compra web/API chama o mesmo caso de uso.

## ADRs pendentes
- Estratégia concreta de lock/constraint e teste de concorrência.
- Execução/persistência do processamento assíncrono.
- Sessão/token e CSRF segundo arquitetura final.
- Política de data/hora e serialização ISO-8601.
