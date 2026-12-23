# PRD — Catraca: do brief ao produto em modo agente

- **Status:** baseline para decomposição; implementação ainda não iniciada.
- **Fonte funcional:** brief da fundadora fornecido no desafio.
- **Objetivo:** permitir descoberta de eventos, compra unitária, operação do evento e venda via parceiros com consistência entre canais.

## 1. Usuários
| Ator | Capacidades |
|---|---|
| Visitante | Consultar vitrine pública |
| Participante | Criar conta, entrar/sair, comprar e consultar próprios ingressos |
| Organizador | Conta provisionada pela seed; gerir somente próprios eventos |
| Parceiro | Consultar eventos, comprar e consultar tickets pela API autenticada por chave |

Organizador não se cadastra pelo produto.

## 2. Vocabulário e estados
Status API: `pending` (aguardando gateway), `confirmed` (aprovado), `declined` (recusado), `cancelled` (pendente no cancelamento), `refunded` (confirmado no cancelamento).
Check-in é campo separado `checkedIn`, não status.
Vagas ocupadas = `pending + confirmed`. Disponíveis = lotação menos ocupadas; cancelado = zero.

## 3. Features, Provides e Consumes

### F01 — Identidade e autorização
**Provê:** autenticação, identidade, papéis e isolamento por organizador.
**Consome:** persistência/modelo de usuário.
**Regras:** R13 e pré-condições de R04.

### F02 — Ciclo de vida e gestão de eventos
**Provê:** CRUD permitido, estados draft/published/cancelled, validações e consulta de eventos publicáveis.
**Consome:** F01 e persistência.
**Regras:** R01, R02, R03, R04, R11, R13.

### F03 — Vitrine, disponibilidade e compras
**Provê:** vitrine, compra unitária, ticket pending, código único, reserva atômica, snapshot do preço e consulta de ingressos do participante.
**Consome:** F01, F02 e processamento de F04.
**Regras:** R02, R05, R06, R07, R08, R09.
**Decisão:** capacidade protegida por operação atômica no banco.

### F04 — Gateway simulado
**Provê:** processamento assíncrono e transições condicionais/idempotentes.
**Consome:** ticket pending, preço capturado e estado do evento.
**Regras:** R06, R08, R11.
**Simulação:** final 0001 aprovado 2–5 s; 0002 recusado 2–5 s; 0003 aprovado 30–40 s; 0004 recusado 30–40 s; outros recusados 2–5 s. Cartão deve ter 16 dígitos e ser validado antes de criar ticket.

### F05 — Check-in
**Provê:** validação de código, check-in de uso único e mensagens exatas.
**Consome:** tickets/status/códigos e estado do evento.
**Regras:** R09, R10, R11.

### F06 — Painel
**Provê:** indicadores e receita segundo o brief.
**Consome:** tickets, preço capturado, checkedIn e status.
**Regras:** R05, R12.

### F07 — API de parceiros
**Provê:** listagem de eventos, compra e consulta de ticket com X-Api-Key.
**Consome:** F02 e serviços compartilhados de F03/F04.
**Regras:** R02, R05, R06, R07, R08, R09, R11 e contrato fixo.

## 4. Critérios de aceite

### F01
- **F01-A01:** participante cria conta com nome, e-mail e senha; dados inválidos são rejeitados.
- **F01-A02:** participante entra/sai; visitante não acessa recursos privados.
- **F01-A03:** organizadores são provisionados pela seed, sem cadastro público.
- **F01-A04:** organizador A não lista, consulta, edita, publica, cancela ou opera evento de B, inclusive por URL direta; participante e visitante não acessam área de organizador (R13).
- **F01-A05 (cross F01→F02):** F02 aplica no servidor a identidade autenticada do organizador; trocar ID na URL não contorna autorização (R13).

### F02
- **F02-A01:** evento exige nome, início futuro, local, lotação inteira >= 1 e preço > 0; passado é rejeitado ao criar e editar (R01).
- **F02-A02:** evento nasce draft; draft não aparece na vitrine/API; published não cancelado aparece (R02).
- **F02-A03:** lotação não diminui abaixo de pending + confirmed; aumento é aceito; mudança de preço não altera compras anteriores (R03, R05).
- **F02-A04:** cada evento tem URL própria de gestão (R04).
- **F02-A05:** cancelamento de publicado é irreversível; remove vitrine/API, bloqueia compra, edição e republicação (R11).
- **F02-A06 (cross F02→F03):** somente published não cancelado aceita compra por F03 (R02, R06, R11).
- **F02-A07 (cross F02→F07):** F07 lista somente published não cancelados e calcula availableSeats segundo R05.

### F03
- **F03-A01:** compra válida cria um ticket pending imediatamente, ocupa vaga e não espera gateway (R05, R06).
- **F03-A02:** cartão que não tenha exatamente 16 dígitos é rejeitado antes de criar ticket.
- **F03-A03:** pending + confirmed ocupam vaga; declined libera; cancelado disponibiliza zero (R05, R08, R11).
- **F03-A04:** sem vaga, interface mostra “Ingressos esgotados” e serviço retorna erro sold_out (R07).
- **F03-A05:** 30 compras simultâneas em capacidade 5 resultam exatamente em 5 aceitas (202) e 25 recusadas (409), em pelo menos duas rodadas independentes (R07).
- **F03-A06:** participante vê evento, status e código dos próprios tickets; não vê tickets de outros (R09).
- **F03-A07:** cada ticket guarda preço vigente no instante da compra (R03, R12).
- **F03-A08 (cross F03→F04):** ticket pending é processado assincronamente; aprovação/recusa transiciona status e recusa libera vaga (R06, R08).
- **F03-A09 (cross F03→F05):** código emitido por F03 é reconhecido por F05 somente no evento correto (R09, R10).
- **F03-A10 (cross F03→F07):** compra API usa mesmo serviço de compra e mesma capacidade da vitrine (R05, R07).

### F04
- **F04-A01:** gateway segue resultados e atrasos exatos por sufixo descritos acima.
- **F04-A02:** aprovação muda pending para confirmed; recusa muda para declined e libera vaga (R08).
- **F04-A03:** processamento é idempotente; status terminal não é sobrescrito.
- **F04-A04 (cross F04→F02):** após cancelamento, confirmados tornam-se refunded e pendentes cancelled em até 10 s; resposta tardia não altera status (R11).
- **F04-A05 (cross F04→F06):** somente confirmed compõe receita; refunded aparece em Estornados (R12).

### F05
- **F05-A01:** código inexistente ou de outro evento: “Ingresso inválido para este evento”.
- **F05-A02:** evento cancelado: “Evento cancelado”.
- **F05-A03:** ticket não confirmed: “Ingresso não confirmado”.
- **F05-A04:** ticket já usado: “Ingresso já utilizado”.
- **F05-A05:** ticket confirmed ainda não usado: “Entrada liberada” e marca checkedIn; nova tentativa: “Ingresso já utilizado” (R10).
- **F05-A06:** ordem de validação segue exatamente R10; check-in não cria status.
- **F05-A07 (cross F05→F06):** check-in incrementa Check-ins sem remover ticket de Confirmados (R12).

### F06
- **F06-A01:** Confirmados conta confirmed inclusive check-in; Pendentes conta pending; Check-ins conta confirmed com checkedIn (R12).
- **F06-A02:** vagas = capacidade - pending - confirmed; cancelado = zero (R05, R12).
- **F06-A03:** receita soma preço capturado somente dos confirmed; pending/declined/cancelled/refunded não entram (R03, R12).
- **F06-A04:** Estornados conta refunded (R12).
- **F06-A05 (cross F06 com F03/F04/F05/F07):** compras dos dois canais, gateway e check-ins refletem nos mesmos indicadores, conferidos contra tickets persistidos.

### F07
- **F07-A01:** todas as rotas exigem X-Api-Key; ausente/inválida retorna 401 `{"error":"unauthorized"}`.
- **F07-A02:** GET /api/partner/events retorna somente eventos publicados não cancelados, com id, name, startsAt, priceCents e availableSeats (R02, R05).
- **F07-A03:** POST compra valida corpo antes de evento/vaga; inválido 422 invalid_request; evento indisponível 404 event_not_available; lotação cheia 409 sold_out.
- **F07-A04:** compra válida retorna 202 com ticketId, code e status pending, sem aguardar gateway (R06).
- **F07-A05:** GET ticket retorna ticketId, code, eventId, status e checkedIn; inexistente 404 ticket_not_found.
- **F07-A06:** compras API contam para lotação, painel, check-in e cancelamento como web (R05, R07, R10, R11, R12).
- **F07-A07:** IDs são strings e datas/dinheiro seguem contrato fixo.

## 5. Fora de escopo
- Deploy e ambiente remoto.
- Gateway real, e-mail e notificações.
- Aplicativo mobile e refinamento visual não avaliado.
- Cadastro de organizadores pelo produto.
- Compra de múltiplos ingressos, mapa de assentos, cancelamento/transferência pelo participante.
- Atualização em tempo real.
- Múltiplos fusos horários; documentar uma política única.

## 6. Rastreabilidade
As regras R01–R13 são citadas nos critérios acima. Grafo, waves e evidências de dependência: `docs/dependency-graph.md`. O fluxo integral do desafio deve ser executado na main; avaliações isoladas não substituem integração.
