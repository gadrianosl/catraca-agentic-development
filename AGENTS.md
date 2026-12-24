# AGENTS.md — Catraca

Este arquivo é a porta de entrada para qualquer agente que trabalhe neste repositório.

## Objetivo
Construir o MVP Catraca conforme o brief original, preservando rastreabilidade das regras R01–R13 e contratos entre features. O brief é a fonte funcional de verdade.

## Regras de trabalho
1. Antes de implementar, leia `docs/PRD.md`, `docs/architecture.md` e os arquivos `spec.md`, `plan.md` e `contract.md` da feature.
2. Não invente comportamento que conflite com o brief. Registre decisões técnicas em documentação.
3. Não altere contratos compartilhados sem atualizar consumidores e critérios cross-feature.
4. Implementador não avalia sua própria feature. Avaliações devem ocorrer em contexto/sessão independente.
5. Cada relatório de avaliação é novo e imutável depois de commitado.
6. Mudanças devem ser entregues por branch e PR.
7. Testes unitários isolados não provam integração.
8. Nunca armazene segredos reais. O gateway padrão é simulado.

## Regras críticas
- Vagas ocupadas = tickets `pending` + `confirmed`.
- Reserva de vaga deve ser atômica no banco.
- Evento cancelado não aceita compra nem check-in e não pode ser editado/publicado novamente.
- Resposta tardia do gateway só pode transicionar ticket ainda `pending` e de evento não cancelado.
- Receita soma somente ingressos `confirmed`, pelo preço capturado na compra.
- Autorização do organizador deve ser verificada no servidor em toda operação/leitura por ID.
- Check-in é campo separado (`checkedIn`), não status.
- Contrato da API de parceiros é fixo conforme PRD.

## Harness obrigatório
Comandos implementados no harness inicial:
- Subir: `make up`
- Derrubar: `make down`
- Gates: `make gates`

`make up` inicia os serviços e carrega seed local idempotente.
`make down` encerra os serviços sem remover o volume de dados.
`make gates` valida Compose, executa testes backend, build Angular e health check.

## Mapa de artefatos
- PRD: `docs/PRD.md`
- Arquitetura: `docs/architecture.md`
- Grafo/waves: `docs/dependency-graph.md`
- Estado: `docs/project-state.json`
- Specs, planos, contratos e relatórios: `features/Fxx-*/`
- Harness: `Makefile`, `docker-compose.yml`, `scripts/`
- Instruções de execução: `README.md`

## Fluxo por feature
1. Confirmar dependências e contratos.
2. Implementar em branch/worktree própria.
3. Executar gates locais e abrir PR com evidências.
4. Agente avaliador independente executa o contrato.
5. Reprovação exige correção e novo relatório.
6. Integrar somente após aprovação.
7. Ao final de cada wave, executar testes integrados na main.

Atualize `docs/project-state.json` somente com evidência real. Status inicial é `planned`.
