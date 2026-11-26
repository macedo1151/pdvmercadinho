# PDV Mercadinho

[![CI](https://github.com/macedo1151/pdvmercadinho/actions/workflows/ci.yml/badge.svg)](https://github.com/macedo1151/pdvmercadinho/actions/workflows/ci.yml)
[![Licença MIT](https://img.shields.io/badge/licen%C3%A7a-MIT-blue.svg)](LICENSE)

Ponto de venda para mercadinho, com frente de caixa operada pelo teclado. API em Java 21 e Spring Boot 4, interface
em React e TypeScript no mesmo jar.

![Frente de caixa com uma venda em andamento](docs/img/frente-de-caixa.png)

**Stack:** Java 21 · Spring Boot 4 (Web, Data JPA, Security) · Flyway · H2 ou PostgreSQL · React 19 · TypeScript ·
Vite · Vitest · Maven · Docker

## O que faz

- Venda por código de barras, por busca de nome ou por etiqueta de balança.
- Produtos por unidade ou por quilo, com entrada de mercadoria, estoque mínimo e histórico de movimentos.
- Pagamento em várias formas, com troco no dinheiro.
- Abertura e fechamento de caixa com conferência da gaveta.
- Relatório de vendas por período.
- Perfis `OPERADOR` e `GERENTE`.

## Telas

**Pagamento dividido, com troco**

![Janela de pagamento com Pix e dinheiro](docs/img/pagamento.png)

**Produtos e estoque, com aviso de reposição**

![Lista de produtos com um item abaixo do estoque mínimo](docs/img/produtos.png)

**Relatório de vendas por período**

![Relatório com faturamento, ticket médio e produtos vendidos](docs/img/relatorios.png)

## Como rodar

Precisa de Java 21, com a variável `JAVA_HOME` definida. O Maven Wrapper baixa o Maven e o build baixa o Node,
então a primeira execução precisa de internet. No Linux ou macOS, use `./mvnw`.

```bash
.\mvnw.cmd spring-boot:run
```

Abra http://localhost:8080 e entre com `gerente` / `gerente123` ou `operador` / `operador123`. A API está
documentada em http://localhost:8080/swagger. O banco padrão é H2 em arquivo (`./data`), com produtos fictícios.

Com PostgreSQL e Docker: `docker compose up --build`.

Interface em modo de desenvolvimento: `cd frontend && npm install && npm run dev`.

## Frente de caixa

| Tecla | Ação |
|---|---|
| Enter | Lança o código digitado ou lido |
| `3*código` | Três unidades. `0,350*código` para peso |
| F2 | Busca por nome (setas e Enter) |
| F4 | Pagamento. Dentro dele: D dinheiro, P Pix, B débito, C crédito |
| F8 | Cancela um item pelo número |
| F9 | Cancela a venda |
| F10 | Fecha o caixa |
| Esc | Fecha a janela |

O leitor de código de barras funciona como um teclado: digita o código e envia Enter.

### Códigos para testar

| Produto | Código | Preço |
|---|---|---|
| Arroz 5 kg | `7890000000017` | R$ 27,90/un |
| Leite integral 1 L | `7890000000031` | R$ 5,29/un |
| Tomate (digitando o peso) | `00000001` | R$ 7,99/kg |
| Etiqueta de balança: tomate, R$ 7,99 | `2000010007998` | 1 kg |

## Perfis e permissões

| Operação | `OPERADOR` | `GERENTE` |
|---|:---:|:---:|
| Consultar produtos | sim | sim |
| Vender, cancelar item ou venda | sim | sim |
| Abrir e fechar o caixa | sim | sim |
| Cadastrar, editar e desativar produtos | não | sim |
| Entrada de mercadoria e histórico de estoque | não | sim |
| Relatório de vendas | não | sim |

## API

Autenticação HTTP Basic. A lista completa, com os corpos de cada requisição, está no Swagger (`/swagger`).

| Método e caminho | Função |
|---|---|
| `GET /api/produtos` | Lista os produtos |
| `POST /api/produtos` · `PUT` e `DELETE /api/produtos/{id}` | Cadastro de produtos |
| `POST /api/produtos/{id}/entrada` | Entrada de mercadoria |
| `GET /api/produtos/{id}/movimentos` | Histórico de estoque |
| `POST /api/caixa/abrir` · `GET /api/caixa/atual` · `POST /api/caixa/fechar` | Caixa |
| `POST /api/vendas` · `GET /api/vendas/atual` | Abre ou retoma a venda |
| `POST /api/vendas/{id}/itens` · `DELETE /api/vendas/{id}/itens/{itemId}` | Lança ou cancela item |
| `POST /api/vendas/{id}/finalizar` · `POST /api/vendas/{id}/cancelar` | Encerra a venda |
| `GET /api/relatorios/vendas?de=AAAA-MM-DD&ate=AAAA-MM-DD` | Relatório do período |

Erros seguem o formato `ProblemDetail`: 400 para dados inválidos, 401 sem credenciais, 403 sem permissão,
404 para registro inexistente e 409 para regra de negócio (estoque insuficiente, caixa fechado etc.).

### Exemplo: uma venda pela API

Comandos para Bash (no Windows, use o Git Bash), com o banco recém-criado, em que a primeira venda tem id 1:

```bash
API=http://localhost:8080/api
AUTH=gerente:gerente123
JSON='Content-Type: application/json'

curl -u $AUTH -H "$JSON" -X POST $API/caixa/abrir -d '{"valorAbertura":100}'
curl -u $AUTH -X POST $API/vendas
curl -u $AUTH -H "$JSON" -X POST $API/vendas/1/itens -d '{"codigo":"7890000000031","quantidade":2}'
curl -u $AUTH -H "$JSON" -X POST $API/vendas/1/finalizar \
  -d '{"pagamentos":[{"forma":"DINHEIRO","valor":10.58,"valorRecebido":20}]}'
```

A última resposta traz o troco de 9,42.

## Fluxo da venda

```mermaid
flowchart TD
    A["Abrir caixa"] --> B["Abrir venda"]
    B --> C["Lançar itens: código, nome ou etiqueta"]
    C --> D{"Finalizar?"}
    D -- "cancelar" --> X["Venda cancelada, estoque intacto"]
    D -- "pagar" --> E{"Pagamentos conferem e há estoque?"}
    E -- "não" --> F["Nada é gravado, venda continua aberta"]
    F --> C
    E -- "sim" --> G["Uma transação: pagamentos, baixa de estoque e encerramento"]
    G --> H["Fechar caixa e conferir a gaveta"]
```

## Estrutura do projeto

```text
src/main/java/br/com/mercadinho/
  config/       segurança, filtro de origem e dados de demonstração
  domain/       entidades, dinheiro, EAN-13 e etiqueta de balança
  dto/          objetos de entrada e saída da API
  repository/   Spring Data JPA, com as consultas que travam registros
  service/      regras de venda, caixa, estoque e relatório
  web/          controladores REST e tratamento de erros
src/main/resources/db/migration/   esquema do banco (Flyway)
src/test/java/                     testes do back-end
frontend/src/                      interface em React e TypeScript
```

## Testes

`.\mvnw.cmd test` roda os testes do back-end e do front-end. São 20:

- **Fluxo (7):** venda completa com fechamento de caixa, falta de estoque sem gravação parcial, item cancelado,
  validações de quantidade e pagamento, e finalizações simultâneas da mesma venda, em que só uma conclui.
- **Segurança (4):** acesso sem credenciais, limites de cada perfil, validação e escrita vinda de outro site.
- **Etiqueta (3):** dígito verificador e leitura de código e valor.
- **Interface (6):** leitura de `quantidade*código`, venda inteira pelo teclado, pagamento dividido e recusa do
  primeiro código sem deixar venda vazia.

Os testes do back-end usam H2 em memória.

## Etiqueta de balança

Formato adotado: `2 PPPPP VVVVVV D`, em que `PPPPP` é o código do produto na balança, `VVVVVV` o preço total em
centavos e `D` o dígito verificador EAN-13. Balanças reais permitem configurar o formato; para outro, altere
`EtiquetaBalanca`. O valor cobrado é o da etiqueta. O peso é calculado a partir do preço atual por quilo, então
uma etiqueta impressa antes de um reajuste mantém o valor, mas gera um peso aproximado.

## Decisões

- **Finalização atômica.** Pagamentos, baixa de estoque e encerramento acontecem numa transação. Se faltar
  estoque, nada é gravado.
- **Estoque baixa na finalização**, não ao lançar. O lançamento já avisa quando a quantidade passa do saldo.
- **Travas em ordem fixa** (venda, caixa, produtos por id) para evitar deadlock e finalização em dobro.
- **Um caixa e uma venda em andamento**, garantidos por restrição única no banco. Recarregar a página retoma a venda.
- **Dinheiro em `BigDecimal`** e total do item gravado.
- **Relatório no fuso da loja** (`pdv.fuso`).
- **Esquema versionado com Flyway**; o Hibernate só valida.
- **CSRF:** a API não usa token. Escritas que o navegador marca como vindas de outro site são recusadas.

## Limitações

- Um único ponto de venda por servidor.
- Sem emissão fiscal (NFC-e), TEF, Pix real ou impressora. Pagamentos são apenas registrados.
- Sem estorno de venda finalizada nem sangria ou suprimento de caixa.
- Cancelamento de item não pede autorização do gerente.
- Usuários vêm da configuração. As senhas padrão são só de demonstração.
- Não há teste de ponta a ponta automatizado no navegador.

## Licença

MIT. Veja [LICENSE](LICENSE).
