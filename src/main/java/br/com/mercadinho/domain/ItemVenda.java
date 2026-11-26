package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "item_venda")
public class ItemVenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Venda venda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Produto produto;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantidade;

    /** Preço no momento da venda. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    /** Gravado, e não recalculado: em item pesado vale o valor impresso na etiqueta. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private boolean cancelado;

    protected ItemVenda() {
    }

    public ItemVenda(Venda venda, Produto produto, BigDecimal quantidade, BigDecimal total) {
        this.venda = venda;
        this.produto = produto;
        this.quantidade = quantidade;
        this.precoUnitario = produto.getPreco();
        this.total = total;
    }

    public void cancelar() { cancelado = true; }

    public Long getId() { return id; }
    public Produto getProduto() { return produto; }
    public BigDecimal getQuantidade() { return quantidade; }
    public BigDecimal getPrecoUnitario() { return precoUnitario; }
    public BigDecimal getTotal() { return total; }
    public boolean isCancelado() { return cancelado; }
}
