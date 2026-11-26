package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "pagamento")
public class Pagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Venda venda;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormaPagamento forma;

    /** Quanto abateu da venda. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    /** Quanto o cliente entregou (maior que o valor só em dinheiro; a diferença é o troco). */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valorRecebido;

    protected Pagamento() {
    }

    public Pagamento(Venda venda, FormaPagamento forma, BigDecimal valor, BigDecimal valorRecebido) {
        this.venda = venda;
        this.forma = forma;
        this.valor = valor;
        this.valorRecebido = valorRecebido;
    }

    public FormaPagamento getForma() { return forma; }
    public BigDecimal getValor() { return valor; }
    public BigDecimal getValorRecebido() { return valorRecebido; }
    public BigDecimal troco() { return valorRecebido.subtract(valor); }
}
