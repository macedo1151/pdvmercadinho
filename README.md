# PDV Mercadinho

Ponto de venda para mercadinho, com frente de caixa operada pelo teclado. API em Java 21 e Spring Boot 4, interface
em React e TypeScript no mesmo jar.

![Frente de caixa com uma venda em andamento](docs/img/frente-de-caixa.png)

## O que faz

- Venda por código de barras, por busca de nome ou por etiqueta de balança.
- Produtos por unidade ou por quilo, com entrada de mercadoria, estoque mínimo e histórico de movimentos.
- Pagamento em várias formas, com troco no dinheiro.
- Abertura e fechamento de caixa com conferência da gaveta.
- Relatório de vendas por período.
- Perfis `OPERADOR` (vender e operar o caixa) e `GERENTE` (tudo).

## Como rodar

Precisa de Java 21 e Maven 3.9+. O Maven baixa o Node sozinho para montar a interface.

```bash
mvn spring-boot:run
```

Abra http://localhost:8080 e entre com `gerente` / `gerente123` ou `operador` / `operador123`. A API está
documentada em http://localhost:8080/swagger. O banco padrão é H2 em arquivo (`./data`), com produtos fictícios.

Com PostgreSQL e Docker: `docker compose up --build`.

Testes: `mvn test`. Interface em modo de desenvolvimento: `cd frontend && npm install && npm run dev`.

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
