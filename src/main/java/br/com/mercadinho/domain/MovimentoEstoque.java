package br.com.mercadinho.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "movimento_estoque")
public class MovimentoEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Produto produto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimento tipo;

    /** Positiva na entrada, negativa na saída: a soma dos movimentos é o saldo. */
    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantidade;

    private String referencia;

    @Column(nullable = false)
    private Instant criadoEm = Instant.now();

    protected MovimentoEstoque() {
    }

    public MovimentoEstoque(Produto produto, TipoMovimento tipo, BigDecimal quantidade, String referencia) {
        this.produto = produto;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.referencia = referencia;
    }

    public TipoMovimento getTipo() { return tipo; }
    public BigDecimal getQuantidade() { return quantidade; }
    public String getReferencia() { return referencia; }
    public Instant getCriadoEm() { return criadoEm; }
}
