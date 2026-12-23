# F01 — Contrato de avaliação

## Pré-requisitos
- Ambiente iniciado pelo `make up`; seed executada.
- Credenciais de seed documentadas no README.
- URLs de aplicação e backend documentadas.

## Itens verificáveis
| ID | Verificação | Resultado esperado |
|---|---|---|
| F01-C01 | Criar participante com nome, e-mail e senha válidos | Conta criada e senha não armazenada em texto puro |
| F01-C02 | Repetir cadastro com e-mail já existente / dados inválidos | Rejeição apropriada, sem segunda conta |
| F01-C03 | Login e logout de participante | Login permite recursos próprios; logout invalida sessão |
| F01-C04 | Acessar área de organizador como visitante | Acesso negado/redirect sem dados protegidos |
| F01-C05 | Acessar área de organizador como participante | Acesso negado |
| F01-C06 | Organizador A consultar/alterar evento de B pela URL/API direta | Negado sem revelar dados do evento |
| F01-C07 | Organizador A operar próprio evento | Permitido conforme estado do evento |
| F01-C08 | Cadastro público de ORGANIZER | Não existe; somente seed provisiona esse papel |

## Mapeamento PRD
- F01-A01 → C01, C02
- F01-A02 → C03, C04, C05
- F01-A03 → C08
- F01-A04 → C06, C07
- F01-A05 cross F01→F02 → C06, C07

## Evidências exigidas
Registrar comandos/requisições HTTP e respostas (remover credenciais/tokens); screenshots apenas quando o comportamento for exclusivamente visual.

## Veredito
Cada item recebe PASS/FAIL/BLOCKED com evidência objetiva. Avaliador não pode ser o implementador.