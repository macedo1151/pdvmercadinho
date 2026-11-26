package br.com.mercadinho.dto;

import br.com.mercadinho.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Contratos da API. Entidades JPA não saem pelos controllers. */
public final class Dtos {

    private Dtos() {
    }

    // ---------- Produtos ----------

    public record ProdutoRequest(
            @NotBlank @Size(max = 255) String nome,
            @Pattern(regexp = "[0-9]{8,14}", message = "deve ter de 8 a 14 dígitos") String codigoBarras,
            @Pattern(regexp = "[0-9]{5}", message = "deve ter 5 dígitos") String codigoBalanca,
            @NotNull Unidade unidade,
            @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal preco,
            @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 3) BigDecimal estoqueMinimo,
            @PositiveOrZero @Digits(integer = 8, fraction = 3) BigDecimal estoqueInicial) {
    }

    public record EntradaRequest(@NotNull @Positive @Digits(integer = 8, fraction = 3) BigDecimal quantidade,
                                 @Size(max = 200) String motivo) {
    }

    public record ProdutoDto(Long id, String nome, String codigoBarras, String codigoBalanca, Unidade unidade,
                             BigDecimal preco, BigDecimal estoqueAtual, BigDecimal estoqueMinimo,
                             boolean abaixoDoMinimo) {
        public static ProdutoDto from(Produto p) {
            return new ProdutoDto(p.getId(), p.getNome(), p.getCodigoBarras(), p.getCodigoBalanca(), p.getUnidade(),
                    p.getPreco(), p.getEstoqueAtual(), p.getEstoqueMinimo(), p.abaixoDoMinimo());
        }
    }

    public record MovimentoDto(TipoMovimento tipo, BigDecimal quantidade, String referencia, Instant criadoEm) {
        public static MovimentoDto from(MovimentoEstoque m) {
            return new MovimentoDto(m.getTipo(), m.getQuantidade(), m.getReferencia(), m.getCriadoEm());
        }
    }

    // ---------- Venda ----------

    /** Informe o código lido (barras ou etiqueta de balança) ou o id do produto. */
    public record ItemRequest(@Size(max = 14) String codigo, Long produtoId,
                              @Positive @Digits(integer = 4, fraction = 3) BigDecimal quantidade) {
    }

    public record PagamentoRequest(@NotNull FormaPagamento forma,
                                   @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal valor,
                                   @Positive @Digits(integer = 8, fraction = 2) BigDecimal valorRecebido) {
    }

    public record FinalizarRequest(@NotEmpty List<@NotNull @Valid PagamentoRequest> pagamentos) {
    }

    public record ItemDto(Long id, String produto, Unidade unidade, BigDecimal quantidade, BigDecimal precoUnitario,
                          BigDecimal total, boolean cancelado) {
        public static ItemDto from(ItemVenda i) {
            return new ItemDto(i.getId(), i.getProduto().getNome(), i.getProduto().getUnidade(), i.getQuantidade(),
                    i.getPrecoUnitario(), i.getTotal(), i.isCancelado());
        }
    }

    public record VendaDto(Long id, StatusVenda status, String operador, List<ItemDto> itens, BigDecimal total,
                           BigDecimal troco) {
        public static VendaDto from(Venda v) {
            return new VendaDto(v.getId(), v.getStatus(), v.getOperador(),
                    v.getItens().stream().map(ItemDto::from).toList(), v.total(),
                    v.getPagamentos().stream().map(Pagamento::troco).reduce(Money.ZERO, BigDecimal::add));
        }
    }

    // ---------- Caixa ----------

    public record AbrirCaixaRequest(@NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal valorAbertura) {
    }

    public record FecharCaixaRequest(@NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal valorContado) {
    }

    public record CaixaDto(Long id, StatusCaixa status, String operador, Instant abertoEm, Instant fechadoEm,
                           BigDecimal valorAbertura, Map<FormaPagamento, BigDecimal> recebidoPorForma,
                           BigDecimal totalRecebido, BigDecimal dinheiroEsperado, BigDecimal valorContado,
                           BigDecimal diferenca) {
    }

    // ---------- Relatório ----------

    public record ProdutoVendidoDto(String produto, Unidade unidade, BigDecimal quantidade, BigDecimal receita) {
    }

    public record RelatorioDto(LocalDate de, LocalDate ate, int vendas, BigDecimal faturamento,
                               BigDecimal ticketMedio, Map<FormaPagamento, BigDecimal> porForma,
                               List<ProdutoVendidoDto> produtos) {
    }
}
