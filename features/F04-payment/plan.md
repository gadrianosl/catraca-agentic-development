# F04 — Plano de implementação

1. Definir interface PaymentGateway e implementação simulada.
2. Definir executor assíncrono e configuração de delay por perfil/ambiente.
3. Implementar decisão por sufixo do cartão.
4. Implementar atualização condicional de ticket ainda pending e evento elegível.
5. Implementar idempotência e tratamento de duplicidade/falha.
6. Integrar cancelamento para transições em até 10 segundos.
7. Criar testes com gateway rápido e lento, inclusive resposta depois do cancelamento.
8. Verificar que resposta da compra não aguarda gateway.
9. Executar gates e fornecer logs/timestamps para avaliador independente.