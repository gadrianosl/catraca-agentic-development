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
| Specs/planos/contratos/avaliações | [features/](features/) |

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
