# Avaliações — F01 Identidade e autorização

Nenhuma avaliação foi realizada ainda.

## Regra
O avaliador deve ser um agente/sessão independente do implementador, com contexto separado. Cada execução gera um novo relatório Markdown, sem sobrescrever relatórios anteriores.

Nome recomendado: `YYYY-MM-DD-<commit-short-sha>-<verdict>.md`.

O relatório deve registrar:
- data;
- feature e commit SHA avaliado;
- ferramenta e modelo do agente avaliador;
- ambiente e comandos executados;
- veredito PASS/FAIL/BLOCKED para cada item do contrato;
- evidência objetiva para cada veredito (HTTP, comando, log ou screenshot);
- defeitos encontrados e IDs de contrato afetados.

Relatório commitado é imutável. Correções exigem um novo relatório.
