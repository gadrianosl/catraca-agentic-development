# Catraca — desenvolvimento em modo agente

MVP de venda e gestão de ingressos para eventos pequenos, construído a partir do brief do desafio e com desenvolvimento orientado por especificações (SDD).

> **Estado atual:** F01–F07 implementadas e integradas na `main` por PRs independentes. A CI da F07 passou nos jobs backend, frontend e compose. As avaliações independentes das sete features e a validação do runtime Docker local ainda estão pendentes.

## Como rodar
Pré-requisitos planejados: Git, Docker e Docker Compose; Node.js LTS para desenvolvimento frontend. Runtime Java será executado em container.

Comandos disponíveis no harness inicial (Docker Compose v2, Docker e curl necessários):
- Subir aplicação + banco + seed: `make up`
- Derrubar recursos do projeto: `make down`
- Executar gates e testes: `make gates`

## Endereços previstos
- Produto: `http://localhost:4200`
- API: `http://localhost:8080`
- API parceiros: `http://localhost:8080/api/partner`

## Credenciais
São criadas por seed idempotente no Compose local. Credenciais locais (somente desenvolvimento, alteráveis em `.env`):
- Organizador A: `organizador.a@catraca.local` / `OrganizadorA123!`
- Organizador B: `organizador.b@catraca.local` / `OrganizadorB123!`
- Participante: `participante@catraca.local` / `Participante123!`

A seed é idempotente e habilitada explicitamente pelo Compose local. Não use essas credenciais em produção. O gateway permanece simulado.

### API de parceiros (desenvolvimento)

A chave local padrão é `catraca-partner-dev-key`, configurável por `PARTNER_API_KEY`. Envie-a no header `X-Api-Key`. O banco armazena somente o hash BCrypt. Essa chave é exclusiva para desenvolvimento; configure um segredo forte fora do ambiente local.

```bash
curl -H "X-Api-Key: catraca-partner-dev-key" http://localhost:8080/api/partner/events
```

## Mapa de artefatos
| Artefato | Caminho |
|---|---|
| PRD e critérios | [docs/PRD.md](docs/PRD.md) |
| Arquitetura | [docs/architecture.md](docs/architecture.md) |
| Dependências e waves | [docs/dependency-graph.md](docs/dependency-graph.md) |
| Estado | [docs/project-state.json](docs/project-state.json) |
| Instruções de agentes | [AGENTS.md](AGENTS.md) |
| F01 — Identidade | [spec](features/F01-auth/spec.md) · [plan](features/F01-auth/plan.md) · [contract](features/F01-auth/contract.md) · [evaluations](features/F01-auth/evaluations/) |
| F02 — Eventos | [spec](features/F02-events/spec.md) · [plan](features/F02-events/plan.md) · [contract](features/F02-events/contract.md) · [evaluations](features/F02-events/evaluations/) |
| F03 — Compras | [spec](features/F03-purchases/spec.md) · [plan](features/F03-purchases/plan.md) · [contract](features/F03-purchases/contract.md) · [evaluations](features/F03-purchases/evaluations/) |
| F04 — Gateway | [spec](features/F04-payment/spec.md) · [plan](features/F04-payment/plan.md) · [contract](features/F04-payment/contract.md) · [evaluations](features/F04-payment/evaluations/) |
| F05 — Check-in | [spec](features/F05-checkin/spec.md) · [plan](features/F05-checkin/plan.md) · [contract](features/F05-checkin/contract.md) · [evaluations](features/F05-checkin/evaluations/) |
| F06 — Painel | [spec](features/F06-dashboard/spec.md) · [plan](features/F06-dashboard/plan.md) · [contract](features/F06-dashboard/contract.md) · [evaluations](features/F06-dashboard/evaluations/) |
| F07 — API parceiros | [spec](features/F07-partner-api/spec.md) · [plan](features/F07-partner-api/plan.md) · [contract](features/F07-partner-api/contract.md) · [evaluations](features/F07-partner-api/evaluations/). |

## Harness local

1. Copie `.env.example` para `.env` (o comando `make up` faz isso automaticamente).
2. Execute `make up` para subir MySQL, API, frontend e seed.
3. Acesse `http://localhost:4200`; health da API em `http://localhost:8080/actuator/health`.
4. Execute `make gates` para validar configuração Compose, testes backend, build Angular e health da API.
5. Execute `make down` para parar os serviços. `make clean` também remove o volume do banco.

O harness é uma fundação de desenvolvimento, não uma implantação de produção. As features são entregues por branches e PRs independentes.

## Features
F01 Identidade; F02 Gestão de eventos; F03 Vitrine e compras; F04 Gateway; F05 Check-in; F06 Painel; F07 API de parceiros.

Cada feature mantém `spec.md`, `plan.md`, `contract.md` e `evaluations/`. As implementações estão integradas, mas os sete diretórios de avaliação ainda não contêm relatórios independentes. Não considerar o projeto concluído até concluir essas avaliações e a validação local do harness.

## Waves e PRs
Plano em [docs/dependency-graph.md](docs/dependency-graph.md). PRs integradas: [#1 F01](https://github.com/gadrianosl/catraca-agentic-development/pull/1), [#2 F02](https://github.com/gadrianosl/catraca-agentic-development/pull/2), [#3 F03](https://github.com/gadrianosl/catraca-agentic-development/pull/3), [#4 F04](https://github.com/gadrianosl/catraca-agentic-development/pull/4), [#5 F05](https://github.com/gadrianosl/catraca-agentic-development/pull/5), [#6 F06](https://github.com/gadrianosl/catraca-agentic-development/pull/6) e [#7 F07](https://github.com/gadrianosl/catraca-agentic-development/pull/7).

## Decisões técnicas
- Stack proposta: Java 21 + Spring Boot, Angular, MySQL 8 e Docker Compose.
- Concorrência R07: reserva atômica/serializada no banco; não usar contagem seguida de inserção sem lock.
- Gateway: processamento assíncrono; resposta só altera ticket ainda pending e evento não cancelado.
- Avaliação: agente distinto do implementador, em sessão/contexto separado, com relatório imutável e evidências.
- Receita: preço capturado por ticket; somente confirmed compõe receita.
