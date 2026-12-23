# Grafo de dependências e waves

```mermaid
flowchart TD
 F01[F01 Identidade] --> F02[F02 Eventos]
 F01 --> F03[F03 Compras]
 F02 --> F03
 F03 --> F04[F04 Gateway]
 F02 --> F04
 F03 --> F05[F05 Check-in]
 F02 --> F05
 F03 --> F07[F07 API parceiros]
 F02 --> F07
 F03 --> F06[F06 Painel]
 F04 --> F06
 F05 --> F06
 F07 --> F06
```

## Waves
| Wave | Entrega | Condição |
|---|---|---|
| W0 | PRD, arquitetura, contratos compartilhados e harness | Define interfaces e convenções antes de implementar |
| W1 | F01 e F02 em paralelo | Interfaces de identidade, evento e persistência definidas |
| W2 | F03 | Depende de identidade e ciclo de vida/disponibilidade de eventos |
| W3 | F04, F05 e F07 em paralelo | Consomem contratos estáveis de tickets/eventos, sem duplicar regra de compra |
| W4 | F06 | Depende das semânticas finais de status, check-in, preço e estorno |

## Critérios cross-feature por aresta
| Aresta | Critério de integração |
|---|---|
| F01 → F02 | F01-A05: identidade do organizador é aplicada no servidor; acesso direto ao evento de outro organizador é negado |
| F01 → F03 | F03-A06: participante só consulta os próprios ingressos |
| F02 → F03 | F02-A06: somente published não cancelado aceita compra |
| F03 → F04 | F03-A08: ticket pending aciona gateway; recusa libera vaga |
| F02 → F04 | F04-A04: retorno tardio após cancelamento não altera status |
| F03 → F05 | F03-A09: código emitido na compra é validado no evento correto |
| F02 → F05 | F05-A02: evento cancelado prevalece na validação |
| F03 → F07 | F03-A10: compra API usa mesma reserva e capacidade da web |
| F02 → F07 | F02-A07: API lista apenas publicados não cancelados e disponibilidade coerente |
| F03 → F06 | F06-A05: tickets e compras refletem no painel |
| F04 → F06 | F04-A05: aprovação, recusa e estorno refletem em métricas/receita |
| F05 → F06 | F05-A07: check-in atualiza Check-ins sem remover Confirmados |
| F07 → F06 | F06-A05: compra API aparece no mesmo painel |

## Regras de paralelismo
- W1: F01 e F02 em branches/worktrees distintos, PRs separados.
- W2 inicia após contratos de W1 integrados.
- W3: F04, F05 e F07 iniciadas simultaneamente em branches/worktrees distintos e entregues por PRs separados.
- Cada agente altera somente sua feature e módulos explicitamente atribuídos. Alteração de contrato compartilhado exige coordenação.
- Integrar PRs um a um e executar gates após cada merge.
- Após W3/W4, executar fluxo integral do avaliador em clone limpo da main.
