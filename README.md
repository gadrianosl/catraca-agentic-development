# Catraca — desenvolvimento em modo agente

MVP de venda e gestão de ingressos para eventos pequenos, construído a partir do brief do desafio e com desenvolvimento orientado por especificações (SDD).

> **Estado atual:** fundação documental. Produto e harness ainda não implementados.

## Como rodar
Pré-requisitos planejados: Git, Docker e Docker Compose; Node.js LTS para desenvolvimento frontend. Runtime Java será executado em container.

Comandos-alvo a implementar:
- Subir aplicação + banco + seed: `make up`
- Derrubar recursos do projeto: `make down`
- Executar gates e testes: `make gates`

## Endereços previstos
- Produto: `http://localhost:4200`
- API: `http://localhost:8080`
- API parceiros: `http://localhost:8080/api/partner`

## Credenciais
Serão criadas por seed idempotente na etapa de infraestrutura. Credenciais finais e chave de parceiro serão documentadas quando implementadas. O modo padrão usa gateway simulado, sem chave real.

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
| F07 — API parceiros | [spec](features/F07-partner-api/spec.md) · [plan](features/F07-partner-api/plan.md) · [contract](features/F07-partner-api/contract.md) · [evaluations](features/F07-partner-api/evaluations/) |

## Features
F01 Identidade; F02 Gestão de eventos; F03 Vitrine e compras; F04 Gateway; F05 Check-in; F06 Painel; F07 API de parceiros.

Cada feature terá `spec.md`, `plan.md`, `contract.md` e `evaluations/`. Esses artefatos serão criados antes da implementação da feature.

## Waves e PRs
Plano em [docs/dependency-graph.md](docs/dependency-graph.md). Os links dos PRs paralelos serão registrados aqui quando existirem.

## Decisões técnicas
- Stack proposta: Java 21 + Spring Boot, Angular, MySQL 8 e Docker Compose.
- Concorrência R07: reserva atômica/serializada no banco; não usar contagem seguida de inserção sem lock.
- Gateway: processamento assíncrono; resposta só altera ticket ainda pending e evento não cancelado.
- Avaliação: agente distinto do implementador, em sessão/contexto separado, com relatório imutável e evidências.
- Receita: preço capturado por ticket; somente confirmed compõe receita.
